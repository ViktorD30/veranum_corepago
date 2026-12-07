#!/usr/bin/env bash

set -euo pipefail
umask 077

export AWS_DEFAULT_REGION=us-east-1
export AWS_PAGER=""

SERVICE="veranum-cloud_corepago"
REGISTRY="639736476479.dkr.ecr.us-east-1.amazonaws.com"
REPOSITORY="veranum-corepago"
ENDPOINT="http://127.0.0.1:8084/v3/api-docs"

DIGEST="${1:-}"

if [[ ! "$DIGEST" =~ ^sha256:[a-f0-9]{64}$ ]]; then
    echo "ERROR: Debe proporcionar un digest SHA256 valido"
    exit 1
fi

if [ "$(id -u)" -ne 0 ]; then
    echo "ERROR: Ejecutar mediante sudo"
    exit 1
fi

IMAGE="${REGISTRY}/${REPOSITORY}@${DIGEST}"

# Evitar despliegues simultaneos de corepago.
exec 9>/run/lock/veranum-corepago-deploy.lock

if ! flock -n 9; then
    echo "ERROR: Existe otro despliegue en ejecucion"
    exit 1
fi

current_image() {
    docker service inspect "$SERVICE" \
        --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}'
}

update_state() {
    docker service inspect "$SERVICE" \
        --format '{{if .UpdateStatus}}{{.UpdateStatus.State}}{{else}}none{{end}}'
}

wait_ready() {
    local expected="$1"
    local mode="$2"
    local deadline=$((SECONDS + 180))
    local stable=0
    local replicas http state actual

    while (( SECONDS < deadline )); do

        replicas=$(docker service ls \
            --filter name="$SERVICE" \
            --format '{{.Replicas}}') || return 1

        actual=$(current_image) || return 1
        state=$(update_state) || return 1

        http=$(curl -s \
            --max-time 5 \
            -o /dev/null \
            -w '%{http_code}' \
            "$ENDPOINT" || true)

        echo "Replicas: $replicas | HTTP: $http | Update: $state"

        if [[ "$mode" == "deploy" &&
              "$state" == rollback_* ]]; then
            return 1
        fi

        if [[ "$state" == "paused" ||
              "$state" == "rollback_paused" ]]; then
            return 1
        fi

        if [[ "$actual" == "$expected" &&
              "$replicas" == "1/1" &&
              "$http" == "200" ]] &&
           [[ "$state" == "completed" ||
              "$state" == "rollback_completed" ||
              "$state" == "none" ]]; then
            stable=$((stable + 1))
        else
            stable=0
        fi

        if (( stable >= 3 )); then
            return 0
        fi

        sleep 5
    done

    return 1
}

echo "=== VALIDAR NODO MANAGER ==="

if [ "$(docker info --format '{{.Swarm.ControlAvailable}}')" != "true" ]; then
    echo "ERROR: Este nodo no es un Manager"
    exit 1
fi

echo "=== VALIDAR CUENTA AWS ==="

ACCOUNT=$(aws sts get-caller-identity \
    --query Account \
    --output text)

if [ "$ACCOUNT" != "639736476479" ]; then
    echo "ERROR: Cuenta AWS incorrecta"
    exit 1
fi

echo "=== IDENTIFICAR VERSION ANTERIOR ==="

PREVIOUS_IMAGE=$(current_image)

echo "VERSION ANTERIOR: $PREVIOUS_IMAGE"
echo "VERSION NUEVA: $IMAGE"

if [ "$PREVIOUS_IMAGE" = "$IMAGE" ]; then
    echo "La imagen solicitada ya esta desplegada"
    wait_ready "$IMAGE" verify
    exit $?
fi

echo "=== VERIFICAR DISPONIBILIDAD INICIAL ==="

if ! wait_ready "$PREVIOUS_IMAGE" verify; then
    echo "ERROR: El servicio inicial no esta operativo"
    exit 1
fi

echo "=== AUTENTICAR EN AMAZON ECR ==="

export DOCKER_CONFIG="$(mktemp -d)"

cleanup() {
    docker logout "$REGISTRY" >/dev/null 2>&1 || true
    rm -rf -- "$DOCKER_CONFIG"
}

trap cleanup EXIT

aws ecr get-login-password --region us-east-1 \
    | docker login \
        --username AWS \
        --password-stdin "$REGISTRY"

echo "=== VERIFICAR NUEVA IMAGEN ==="

docker pull "$IMAGE"

docker image inspect "$IMAGE" \
    --format '{{json .RepoDigests}}'

echo "=== INICIAR DESPLIEGUE ==="

if docker service update \
    --image "$IMAGE" \
    --with-registry-auth \
    --no-resolve-image \
    --update-parallelism 1 \
    --update-order stop-first \
    --update-monitor 60s \
    --update-failure-action rollback \
    --update-max-failure-ratio 0 \
    --rollback-monitor 60s \
    --rollback-failure-action pause \
    --detach=true \
    "$SERVICE"
then
    echo "=== VALIDAR NUEVA VERSION ==="

    if wait_ready "$IMAGE" deploy; then

        echo "=== DESPLIEGUE EXITOSO ==="
        echo "IMAGEN DESPLEGADA: $IMAGE"

        docker service ps "$SERVICE" \
            --filter desired-state=running

        exit 0
    fi
fi

echo "=== FALLO EN EL DESPLIEGUE ==="

STATE=$(update_state)
CURRENT=$(current_image)

if [[ "$STATE" == "rollback_paused" ]]; then
    echo "ERROR: Rollback pausado. Requiere revision."
    exit 1

elif [[ "$STATE" == "rollback_started" ||
        "$STATE" == "rollback_completed" ]]; then

    echo "Docker Swarm ha iniciado la recuperacion"

elif [ "$CURRENT" = "$IMAGE" ]; then

    echo "=== EJECUTAR ROLLBACK ==="

    docker service rollback \
        --detach=true \
        "$SERVICE"

fi

echo "=== VERIFICAR VERSION ANTERIOR ==="

if wait_ready "$PREVIOUS_IMAGE" verify; then
    echo "ROLLBACK COMPLETADO CORRECTAMENTE"
else
    echo "ERROR: No se pudo verificar la recuperacion"
fi

docker service ps "$SERVICE" --no-trunc

# El pipeline debe fallar aunque el rollback sea exitoso.
exit 1
