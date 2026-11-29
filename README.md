# Veranum Core Pago

Microservicio encargado de la gestión de pagos del sistema hotelero **Veranum Core**.

Este servicio permite registrar, consultar, actualizar y eliminar pagos asociados a las reservas del sistema. Antes de registrar un pago, se comunica mediante HTTP con el microservicio de reservas para verificar que la reserva exista, que no esté cancelada y que el monto ingresado corresponda al costo total de la reserva.

## Tecnologías utilizadas

- Java 17
- Spring Boot 4.1.2
- Spring Web
- Spring Data JPA
- Hibernate
- Bean Validation
- MySQL
- Maven
- RestClient
- Springdoc OpenAPI / Swagger UI
- Postman
- Git y GitHub

## Arquitectura

El microservicio utiliza una arquitectura por capas:

```text
controller
    ↓
service
    ↓
repository
    ↓
MySQL
```

Para validar las reservas utiliza comunicación REST entre microservicios:

```text
Cliente / Postman
        ↓
veranum_corepago :8084
        ↓
PagoController
        ↓
PagoService
        ↓
ReservaClient
        ↓ HTTP
veranum_corereserva :8082
```

El microservicio de pagos no accede directamente a la base de datos de reservas.

Cada microservicio mantiene su propia base de datos.

## Puerto

```text
8084
```

URL base:

```text
http://localhost:8084
```

## Base de datos

Base de datos utilizada:

```text
veranum_pago
```

Configuración principal:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/veranum_pago?useSSL=false&serverTimezone=America/Santiago&allowPublicKeyRetrieval=true
spring.datasource.username=${DB_USER:root}
spring.datasource.password=${DB_PASSWORD:}
```

Hibernate administra automáticamente las tablas mediante:

```properties
spring.jpa.hibernate.ddl-auto=update
```

## Entidad Pago

La tabla principal es:

```text
pagos
```

Campos:

| Campo | Descripción |
|---|---|
| id | Identificador único del pago |
| reserva_id | Identificador de la reserva asociada |
| monto | Monto total del pago |
| metodo_pago | Método utilizado para pagar |
| estado | Estado actual del pago |
| fecha_pago | Fecha y hora de registro |

### Métodos de pago permitidos

```text
CREDITO
DEBITO
TRANSFERENCIA
```

### Estados permitidos

```text
PENDIENTE
PAGADO
RECHAZADO
```

## Comunicación con Reserva

El servicio de Pago se comunica con:

```text
http://localhost:8082
```

Configuración:

```properties
reserva.service.base-url=${RESERVA_SERVICE_BASE_URL:http://localhost:8082}
```

Para consultar una reserva utiliza:

```http
GET /api/v1/reservas/{id}
```

Antes de crear un pago se comprueba:

1. Que la reserva exista.
2. Que todavía no exista un pago asociado.
3. Que la reserva no esté cancelada.
4. Que posea un costo total válido.
5. Que el monto enviado coincida con el costo total de la reserva.

## Endpoints

### Registrar pago

```http
POST /api/v1/pagos
```

Ejemplo:

```json
{
  "reservaId": 1,
  "monto": 90000,
  "metodoPago": "DEBITO"
}
```

Respuesta correcta:

```text
201 Created
```

### Listar pagos

```http
GET /api/v1/pagos
```

Respuesta:

```text
200 OK
```

### Obtener pago por ID

```http
GET /api/v1/pagos/{id}
```

Ejemplo:

```http
GET /api/v1/pagos/1
```

### Obtener pagos por reserva

```http
GET /api/v1/pagos/reserva/{reservaId}
```

Ejemplo:

```http
GET /api/v1/pagos/reserva/1
```

### Actualizar estado

```http
PUT /api/v1/pagos/{id}/estado
```

Ejemplo:

```json
{
  "estado": "RECHAZADO"
}
```

### Eliminar pago

```http
DELETE /api/v1/pagos/{id}
```

Ejemplo:

```http
DELETE /api/v1/pagos/2
```

## Formato estándar de respuestas

Ejemplo exitoso:

```json
{
  "codigo": 200,
  "mensaje": "Pago encontrado",
  "error": false,
  "data": {}
}
```

Ejemplo de error:

```json
{
  "codigo": 404,
  "mensaje": "Pago no encontrado con ID: 999",
  "error": true,
  "data": null
}
```

## Validaciones implementadas

El microservicio valida:

- ID de reserva obligatorio.
- Monto obligatorio.
- Monto mayor que cero.
- Método de pago obligatorio.
- Método de pago válido.
- Existencia de la reserva.
- Reserva no cancelada.
- Coincidencia entre monto y costo total.
- Prevención de pagos duplicados.
- Estados de pago válidos.

## Pruebas realizadas en Postman

Se comprobaron los siguientes casos:

| Prueba | Resultado |
|---|---|
| Registrar pago correcto | 201 Created |
| Listar pagos | 200 OK |
| Buscar pago por ID | 200 OK |
| Buscar pagos por reserva | 200 OK |
| Pago duplicado | 400 Bad Request |
| Método CHEQUE no permitido | 400 Bad Request |
| Pago inexistente | 404 Not Found |
| Monto distinto al costo de reserva | 400 Bad Request |
| Actualización de estado | 200 OK |
| Eliminación de pago | 200 OK |
| Consultar pago eliminado | 404 Not Found |

## Swagger / OpenAPI

Swagger UI:

```text
http://localhost:8084/swagger-ui.html
```

OpenAPI JSON:

```text
http://localhost:8084/v3/api-docs
```

Swagger documenta los endpoints correspondientes a:

- Registrar un pago.
- Listar todos los pagos.
- Buscar pago por ID.
- Buscar pagos por reserva.
- Actualizar estado.
- Eliminar pago.

## Requisitos

Antes de ejecutar el proyecto se requiere:

- Java 17.
- MySQL.
- Maven Wrapper incluido en el proyecto.
- Base de datos `veranum_pago`.
- Microservicio de reservas disponible en el puerto 8082 para registrar pagos.

Comprobar Java:

```powershell
java -version
```

Si es necesario configurar Java 17 en PowerShell:

```powershell
$env:JAVA_HOME = "C:\Users\Usuario\.jdks\ms-17.0.19"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
```

## Crear base de datos

En MySQL:

```sql
CREATE DATABASE veranum_pago;
```

No es necesario crear manualmente la tabla `pagos`, ya que Hibernate la genera automáticamente.

## Compilar

```powershell
.\mvnw.cmd clean compile
```

## Ejecutar pruebas

```powershell
.\mvnw.cmd test
```

Resultado comprobado:

```text
Tests run: 1
Failures: 0
Errors: 0
Skipped: 0
BUILD SUCCESS
```

## Generar JAR

```powershell
.\mvnw.cmd clean package
```

Artefacto generado:

```text
target\veranum_corepago-0.0.1-SNAPSHOT.jar
```

## Instalar con Maven

```powershell
.\mvnw.cmd install
```

## Ejecutar mediante Spring Boot

```powershell
.\mvnw.cmd spring-boot:run
```

## Ejecutar el JAR

```powershell
java -jar .\target\veranum_corepago-0.0.1-SNAPSHOT.jar
```

El servicio debe iniciar en:

```text
http://localhost:8084
```

## Clonar proyecto

```powershell
git clone https://github.com/ViktorD30/veranum_corepago.git
cd veranum_corepago
```

Crear previamente la base:

```sql
CREATE DATABASE veranum_pago;
```

Luego:

```powershell
.\mvnw.cmd clean package
```

y ejecutar:

```powershell
java -jar .\target\veranum_corepago-0.0.1-SNAPSHOT.jar
```

## Estrategia Git

El proyecto utiliza las ramas:

```text
main
develop
feature/corepago
```

Flujo de desarrollo:

```text
feature/corepago
        ↓
develop
        ↓
main
```

## Microservicios de Veranum Core

La solución está compuesta por:

```text
veranum_coreusuario      → puerto 8081
veranum_corereserva      → puerto 8082
veranum_corehabitacion   → puerto 8083
veranum_corepago         → puerto 8084
```

Cada microservicio mantiene su propia responsabilidad, puerto y base de datos.

## Estado del microservicio

```text
CRUD de Pago                 COMPLETADO
MySQL                        COMPLETADO
JPA / Hibernate              COMPLETADO
Validaciones                 COMPLETADO
Manejo de excepciones        COMPLETADO
Integración Pago → Reserva   COMPLETADO
Postman                      COMPLETADO
Maven                        COMPLETADO
JAR ejecutable               COMPLETADO
Swagger / OpenAPI            COMPLETADO
```

Proyecto desarrollado para el sistema **Veranum Core**.


## Seguridad JWT y autorización RBAC

Actualización verificada el 29 de noviembre de 2026.

Core Pago incorpora autenticación JWT, autorización por roles,
control de propiedad y comunicación segura mediante tokens
con Core Reserva.

Los ejemplos anteriores del README deben utilizar autenticación
Bearer JWT y respetar la siguiente matriz de permisos.

### Tecnologías incorporadas

- Spring Boot 4.1.2.
- Java 17.
- Spring Security.
- OAuth2 Resource Server.
- JWT HS256.
- NimbusJwtDecoder.
- RestClient.
- JUnit Jupiter.
- Mockito.
- MockMvc.
- Spring Security Test.

### Configuración JWT

| Elemento | Configuración |
|---|---|
| Algoritmo | HS256 |
| Emisor | veranum-coreusuario |
| Clave compartida | JWT_SECRET |
| Longitud mínima | 32 bytes UTF-8 |
| Sesiones | STATELESS |
| Identidad | Claim sub |
| Autorización | Claim rol |
| Vigencia habitual | 3600 segundos |

La vigencia del token es configurada por Core Usuario.

Configuración de application.properties:

```properties
jwt.secret=${JWT_SECRET}
reserva.service.base-url=${RESERVA_SERVICE_BASE_URL:http://localhost:8082}
springdoc.swagger-ui.persistAuthorization=false
```

Recuperar la clave compartida en PowerShell:

```powershell
$env:JWT_SECRET = [Environment]::GetEnvironmentVariable("JWT_SECRET", "User")
Test-Path Env:JWT_SECRET
```

Todos los microservicios deben utilizar la misma clave
en la configuración HS256 actual.

No publicar la clave real ni los tokens JWT.

### Arquitectura de integración

```mermaid
flowchart LR
    U[Core Usuario 8081] -->|Emite JWT| C[Cliente]
    C -->|Bearer JWT| P[Core Pago 8084]
    P -->|RestClient + JWT| R[Core Reserva 8082]
    R -->|RestClient + JWT| U
    R -->|RestClient + JWT| H[Core Habitacion 8083]
    P --> D[(MySQL veranum_pago)]
```

Core Pago valida localmente el JWT y propaga el token
hacia Core Reserva cuando necesita consultar una reserva.

### Archivos incorporados o actualizados

| Archivo | Responsabilidad |
|---|---|
| JwtConfig.java | Validación criptográfica JWT |
| SecurityConfig.java | Autorización por roles |
| RestClientConfig.java | Propagación JWT |
| ReservaClient.java | Comunicación con Core Reserva |
| PagoController.java | Recepción de identidad autenticada |
| PagoService.java | Reglas de negocio y propiedad |
| MicroservicioException.java | Errores de comunicación |
| GlobalExceptionHandler.java | Respuestas de error |
| OpenApiConfig.java | Swagger Bearer JWT |
| JwtConfigTest.java | Pruebas criptográficas |
| SecurityConfigTest.java | Pruebas HTTP |
| PagoServiceTest.java | Pruebas de negocio y propiedad |

### Matriz de permisos

| Método | Endpoint | ADMIN | RECEPCIONISTA | CLIENTE |
|---|---|---|---|---|
| GET | /api/v1/pagos | Sí | Sí | No |
| GET | /api/v1/pagos/{id} | Sí | Sí | Solo propios |
| GET | /api/v1/pagos/reserva/{reservaId} | Sí | Sí | Solo propios |
| POST | /api/v1/pagos | Sí | Sí | Solo propios |
| PUT | /api/v1/pagos/{id}/estado | Sí | Sí | No |
| DELETE | /api/v1/pagos/{id} | Sí | No | No |

Swagger UI y OpenAPI permanecen accesibles sin autenticación.

### Control de propiedad

El RUT autenticado se obtiene desde el claim sub del JWT.

Para las operaciones realizadas por CLIENTE, Core Pago
consulta la reserva correspondiente y verifica su propietario.

No se permite consultar ni registrar pagos asociados
a reservas de otros usuarios.

La propiedad se valida antes de comprobar pagos duplicados
durante el registro.

### Estados del pago

| Estado | Descripción |
|---|---|
| PENDIENTE | Pago pendiente de confirmación |
| PAGADO | Pago confirmado internamente |
| RECHAZADO | Pago rechazado |

Estado inicial según el rol que registra el pago:

| Rol | Estado inicial |
|---|---|
| CLIENTE | PENDIENTE |
| ADMIN | PAGADO |
| RECEPCIONISTA | PAGADO |

CLIENTE no puede confirmar su propio pago.

ADMIN y RECEPCIONISTA pueden modificar el estado.

El proyecto utiliza una simulación académica de pagos.
No existe una pasarela bancaria real.

### Reglas de negocio

- Validar existencia y propiedad de la reserva.
- Impedir pagos asociados a reservas canceladas.
- Verificar que el monto coincida con el costo de la reserva.
- Impedir pagos duplicados según la comprobación actual.
- Validar el método de pago.
- Controlar el estado inicial según el rol autenticado.
- Restringir la actualización y eliminación por roles.

### Comunicación entre microservicios

Core Pago consulta:

```http
GET http://localhost:8082/api/v1/reservas/{id}
Authorization: Bearer <JWT>
```

RestClientConfig recupera el JWT desde SecurityContextHolder.

El interceptor verifica el esquema, host y puerto de destino,
deshabilita redirecciones automáticas y propaga el token.

### Respuestas HTTP

| Código | Descripción |
|---|---|
| 200 | Operación exitosa |
| 201 | Pago registrado |
| 400 | Regla de negocio o validación incumplida |
| 401 | Autenticación inválida o ausente |
| 403 | Permisos insuficientes |
| 404 | Recurso no encontrado |
| 500 | Error interno |
| 502 | Respuesta incorrecta de una dependencia |
| 503 | Microservicio dependiente no disponible |

### Swagger con JWT

Swagger UI:

http://localhost:8084/swagger-ui.html

OpenAPI:

http://localhost:8084/v3/api-docs

Obtener el JWT mediante Core Usuario:

```http
POST http://localhost:8081/api/v1/auth/login
Content-Type: application/json
```

Seleccionar Authorize en Swagger e ingresar únicamente el JWT,
sin incluir el prefijo Bearer.

### Pruebas automatizadas

| Clase | Pruebas | Fallos | Errores |
|---|---:|---:|---:|
| JwtConfigTest | 4 | 0 | 0 |
| SecurityConfigTest | 6 | 0 | 0 |
| PagoServiceTest | 4 | 0 | 0 |
| VeranumCorepagoApplicationTests | 1 | 0 | 0 |
| TOTAL | 15 | 0 | 0 |

Las pruebas JWT comprueban:

- Token válido.
- Firma incorrecta.
- Token expirado.
- Emisor incorrecto.

Las pruebas de seguridad HTTP comprueban:

- Solicitud sin JWT.
- Listado permitido para ADMIN.
- Listado denegado para CLIENTE.
- Consulta individual habilitada para CLIENTE.
- Confirmación de pago denegada para CLIENTE.
- Eliminación denegada para RECEPCIONISTA.

Las pruebas de servicio comprueban:

- Registro de pago propio como PENDIENTE.
- Rechazo de registro de pago ajeno.
- Rechazo de consulta de pago ajeno.
- Rechazo de monto incorrecto.

### Configuración de Mockito

Archivo:

```text
src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker
```

Contenido:

```text
mock-maker-subclass
```

Esta configuración evita depender del mecanismo inline
de Mockito para las clases simuladas actualmente.

### Compilación y ejecución

Debido a errores de asignación de memoria nativa observados
durante las pruebas, se ejecutaron las clases de pruebas
en procesos JVM independientes.

Comando utilizado exitosamente:

```powershell
.\mvnw.cmd install "-DforkCount=1" "-DreuseForks=false"
```

Para una construcción limpia con la misma estrategia:

```powershell
.\mvnw.cmd clean install "-DforkCount=1" "-DreuseForks=false"
```

Detener Core Pago antes de ejecutar clean si el JAR
se encuentra en ejecución.

Resultado comprobado:

```text
Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Tiempo de construcción verificado: 30,261 segundos.

Ejecutar JAR:

```powershell
java -jar .\target\veranum_corepago-0.0.1-SNAPSHOT.jar
```

Puerto:

```text
8084
```

### Pruebas funcionales verificadas

| Prueba | Resultado |
|---|---|
| Solicitud sin JWT | 401 |
| Listado ADMIN | 200 |
| Listado CLIENTE | 403 |
| Consulta de pagos de reserva propia | 200 |
| Consulta de pago propio | 200 |
| Consulta de reserva ajena | 403 |
| Registro de pago ajeno | 403 |
| Confirmación CLIENTE | 403 |
| Eliminación CLIENTE | 403 |
| Swagger Bearer JWT | Correcto |
| Propagación JWT Pago - Reserva | Verificada |

Pago existente recuperado durante las pruebas:

| ID | Reserva | Monto | Método | Estado |
|---|---|---:|---|---|
| 1 | 1 | 90000 | DEBITO | PAGADO |

El registro exitoso de un pago CLIENTE como PENDIENTE
fue verificado mediante pruebas unitarias con Mockito,
no mediante una escritura real en MySQL en esta etapa.

### Integración general de Veranum Core

| Microservicio | Puerto | Pruebas aprobadas |
|---|---:|---:|
| Core Usuario | 8081 | 4 |
| Core Reserva | 8082 | 18 |
| Core Habitación | 8083 | 11 |
| Core Pago | 8084 | 15 |
| TOTAL | | 48 |

Los cuatro microservicios se encontraron activos
durante la verificación funcional de Core Pago.

### Estrategia Git

```text
feature/jwt-security
        |
        v
     develop
        |
        v
       main
```

### Consideraciones de seguridad

- No publicar claves secretas, tokens ni credenciales.
- Utilizar HTTPS en producción.
- Considerar rotación de claves y firma asimétrica.
- Incorporar revocación y validación de audiencia JWT.
- Evaluar restricciones de concurrencia para pagos duplicados.
- Evaluar integridad distribuida entre Pago y Reserva.
- El control de propiedad depende del propietario actual
  de la reserva.
- Las pruebas aprobadas no representan cobertura total.
- La implementación corresponde a un entorno académico local.

### Estado final

```text
SPRING SECURITY              COMPLETADO
AUTENTICACION JWT            COMPLETADO
AUTORIZACION RBAC            COMPLETADO
CONTROL DE PROPIEDAD         COMPLETADO
PROPAGACION JWT              COMPLETADO
SWAGGER BEARER JWT           COMPLETADO
PRUEBAS AUTOMATIZADAS        15/15
MAVEN INSTALL                BUILD SUCCESS
INTEGRACION CON RESERVA      VERIFICADA
```
