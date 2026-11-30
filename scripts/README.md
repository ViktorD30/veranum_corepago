# CI/CD - Core Pago

Pipeline automatizado con GitHub Actions, Java 17, Maven,
Docker, Amazon ECR, AWS Systems Manager y Docker Swarm.

## Infraestructura

- Repositorio ECR: veranum-corepago
- Servicio Swarm: veranum-cloud_corepago
- Puerto: 8084
- Region AWS: us-east-1

## Instalacion del script en el Manager

    sudo install -o root -g root -m 0755 \
      scripts/veranum-deploy-corepago.sh \
      /usr/local/sbin/veranum-deploy-corepago.sh

## Pipeline

1. Compilacion y pruebas automatizadas.
2. Construccion de la imagen Docker.
3. Aprovisionamiento automatico del repositorio ECR si no existe.
4. Publicacion de la imagen mediante etiqueta y digest.
5. Preparacion de la imagen en Manager y Worker mediante SSM.
6. Actualizacion del servicio Docker Swarm.
7. Validacion HTTP y recuperacion ante fallos.

## Seguridad

Las credenciales AWS se almacenan en GitHub Secrets
del entorno aws-academy.

## Consideraciones

La estrategia stop-first puede provocar una interrupcion temporal.
El rollback no revierte cambios en la base de datos.
La instalacion inicial del script requiere configuracion del Manager.
