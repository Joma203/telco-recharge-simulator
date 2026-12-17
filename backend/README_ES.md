# telco-recharge-simulator

Prueba técnica — **Analista de Desarrollo de Sistemas**, sector telecomunicaciones.

Servicio REST en Spring Boot que simula líneas prepago: recargas de saldo en USD y de paquetes
de datos (MB / GB), y consumo de red (llamadas, SMS, navegación), cobrando cada operación contra
un tarifario configurable.

> English version: [`README.md`](README.md)

---

## Qué recibís

| Ítem | Detalle |
|------|---------|
| Lenguaje | Java 21 (LTS) |
| Framework | Spring Boot 4.1.x (Spring Framework 7, Jakarta EE 11, Jackson 3) |
| Build | Maven (`./mvnw`) |
| Persistencia | Archivo SQLite (`./data/telco.db` en local, `/app/data/telco.db` en Docker) |
| Empaquetado | `Dockerfile` multi-stage + `docker-compose.yml` con volumen nombrado |
| Alcance | Solo backend REST — el frontend lo hacés vos |

Los datos semilla están disponibles apenas arranca la aplicación.

## Tu trabajo

1. **Encontrar y corregir los defectos.** El servicio no está correcto. Tiene al menos cuatro
   defectos realistas y sutiles, distribuidos entre lógica de negocio, esquema/consultas SQLite,
   concurrencia/transacciones y validaciones. Reproducilos, corregilos y demostrá cada
   corrección.
2. **Dejarlo funcionando.** `docker compose up --build` debe levantar el servicio y
   `./mvnw test` debe pasar.
3. **Construir el frontend.** Una interfaz sobre esta API: búsqueda de cliente por id, número de
   documento o msisdn, formulario de recarga (USD / MB / GB) y simulación de consumo (minutos,
   SMS, MB), mostrando el saldo resultante.

Se evalúa la calidad del diagnóstico y de la corrección por encima del volumen de código: el
dinero tiene que estar bien calculado, dos peticiones simultáneas no pueden perder
actualizaciones y una operación rechazada debe quedar registrada de forma consistente.

## Levantarlo

```bash
./mvnw test                # suite de tests
./mvnw spring-boot:run     # http://localhost:8080
```

```bash
docker compose up --build  # http://localhost:8080
docker compose down -v     # además borra el volumen de SQLite
```

## API

| Método | Ruta | Para qué |
|--------|------|----------|
| `GET` | `/api/customers/{customerId}` | cliente con sus líneas y saldos |
| `GET` | `/api/customers?documentNumber=…` | búsqueda por número de documento |
| `GET` | `/api/customers?msisdn=…` | búsqueda por línea |
| `POST` | `/api/lines/{msisdn}/recharges` | recarga `BALANCE_USD`, `DATA_MB` o `DATA_GB` |
| `GET` | `/api/lines/{msisdn}/recharges` | historial de recargas |
| `POST` | `/api/lines/{msisdn}/transactions/simulate` | simula `CALL_MIN`, `SMS`, `NAVIGATION_MB` |
| `GET` | `/api/lines/{msisdn}/transactions` | historial de consumo |
| `GET` | `/api/tariffs` | tarifario configurado |

### Ejemplos con curl

```bash
# Cliente con sus líneas y saldos
curl -s localhost:8080/api/customers/1 | jq

# Búsqueda por documento o por línea
curl -s "localhost:8080/api/customers?documentNumber=04512345-7" | jq
curl -s "localhost:8080/api/customers?msisdn=50370001111" | jq

# Recargar 5 USD
curl -s -X POST localhost:8080/api/lines/50370001111/recharges \
  -H 'Content-Type: application/json' \
  -d '{"rechargeType":"BALANCE_USD","amountInput":5.00}' | jq

# Recargar 2 GB (1 GB = 1024 MB)
curl -s -X POST localhost:8080/api/lines/50370001111/recharges \
  -H 'Content-Type: application/json' \
  -d '{"rechargeType":"DATA_GB","amountInput":2}' | jq

# Simular 3 minutos de llamada
curl -s -X POST localhost:8080/api/lines/50370001111/transactions/simulate \
  -H 'Content-Type: application/json' \
  -d '{"transactionType":"CALL_MIN","quantity":3}' | jq

# Simular 1 SMS
curl -s -X POST localhost:8080/api/lines/50370001111/transactions/simulate \
  -H 'Content-Type: application/json' \
  -d '{"transactionType":"SMS","quantity":1}' | jq

# Simular 150 MB de navegación
curl -s -X POST localhost:8080/api/lines/50370001111/transactions/simulate \
  -H 'Content-Type: application/json' \
  -d '{"transactionType":"NAVIGATION_MB","quantity":150}' | jq

# Historiales
curl -s localhost:8080/api/lines/50370001111/recharges | jq
curl -s localhost:8080/api/lines/50370001111/transactions | jq
```

## Datos semilla

| msisdn | cliente | línea | balance_usd | data_mb |
|--------|---------|-------|-------------|---------|
| `50370001111` | Ana Rivera (`04512345-7`, ACTIVE) | ACTIVE, principal | 10.50 | 2048 |
| `50370002222` | Ana Rivera (`04512345-7`, ACTIVE) | SUSPENDED | 2.00 | 512 |
| `50370003333` | Carlos Mejia (`06123456-3`, ACTIVE) | ACTIVE, principal | 0.75 | 100 |
| `50370004444` | Lucia Pineda (`07234567-1`, BLOCKED) | ACTIVE, principal | 5.00 | 1024 |
| `50370005555` | Carlos Mejia (`06123456-3`, ACTIVE) | ACTIVE | sin registro de saldo | — |

Tarifas: `CALL_MIN` **$0.15** por minuto, `SMS` **$0.05** cada uno, `NAVIGATION_MB` **$0.01**
por megabyte consumido fuera del paquete de datos.

## Estructura del proyecto

```
src/main/java/com/telco/recharge
├── config/      DataSource de SQLite y configuración
├── domain/      records y enums del modelo
├── repository/  repositorios JDBC
├── service/     reglas de recarga y simulación de consumo
├── support/     helpers chicos
└── web/         controllers, DTOs y manejo de errores
src/main/resources/db
├── schema.sql   tablas e índices
└── data.sql     datos semilla idempotentes
```

## Entregables

- Correcciones aplicadas en tu fork, con los tests que las demuestran.
- El frontend, con instrucciones para levantarlo junto a este servicio.
- Una nota corta: qué encontraste, cómo reproduciste cada defecto y qué cambiaste.

No reescribas el proyecto desde cero: trabajá sobre lo que hay, manteniendo el contrato de la API.


## Nota Técnica — Diagnóstico, Correcciones y Herramientas de IA

### Qué se encontró, cómo se reprodujo y qué se corrigió

* **Lógica de negocio, estados de cuenta y precisión monetaria:**
  * La conversión de datos aplicaba factor `1000` en lugar de `1024` (`1 GB = 1024 MB`), y los cálculos/montos requerían consistencia en `BigDecimal` con escala `2` y redondeo `HALF_UP`. Asimismo, los clientes en estado `BLOCKED` o líneas `SUSPENDED` requerían bloqueo explícito (`OperationNotAllowedException`) antes de recargar o simular consumo, y `GlobalExceptionHandler` necesitaba mapear esa excepción a `409 Conflict` (`ApiError`) en vez de devolver `500`.
  * Se corrigió la conversión binaria a `1024 MB/GB`, se estandarizó el uso de `BigDecimal` (`HALF_UP`, escala `2`) y comparaciones numéricas con `compareTo(...) == 0`, se añadió la validación de estado activo (`customers.status` y `phone_lines.line_status`) en `RechargeService` y `UsageSimulationService`, y se mapeó `OperationNotAllowedException` a `409 Conflict` con cuerpo `ApiError`.

* **Consultas SQLite, inicialización de saldo y tarifario:**
  * `PhoneLineRepository` usaba `INNER JOIN` con `line_balances` y ocultaba líneas sin saldo inicial (como `50370005555`), mientras que `RateTariffRepository` no filtraba por tarifa activa (`active = 1`). Además, operar sobre líneas activas sin registro previo en `line_balances` requería crear su saldo base de forma segura.
  * Se cambió a `LEFT JOIN` para conservar todas las líneas, se filtró por tarifas activas (`active = 1`), y se implementó la auto-inicialización de `line_balances` en `0.00` USD / `0` MB (`LineBalanceRepository.insert(...)`) al intentar recargar o simular consumo sobre una línea activa sin registro previo.

* **Transacciones, rechazos y concurrencia en SQLite:**
  * Las operaciones críticas requerían atomicidad transaccional (`TransactionTemplate` / `@Transactional`), registro persistente de transacciones `REJECTED` (por ejemplo `INSUFFICIENT_BALANCE`) en `usage_transactions` sin modificar saldos, y mitigación de bloqueos (`[SQLITE_BUSY]` / `database is locked`) en escrituras concurrentes (mientras que operaciones sobre cuentas `BLOCKED` o líneas `SUSPENDED` se rechazan antes de registrar consumo).
  * Se configuró `SqliteDataSourceConfig` (pool con `maximumPoolSize=1`, `WAL`, `busy_timeout = 5000`, `synchronous = NORMAL`, `foreign_keys = ON`) y reintentos con *backoff* ante `SQLITE_BUSY` / `database is locked` en las transacciones de recarga y simulación, respetando las restricciones `NOT NULL` del esquema (`created_at` en `customers` y `activated_at` en `phone_lines`).

* **Validaciones, manejo de nulos, pruebas y Docker:**
  * Se contempló `balance == null` en `CustomerResponse`, se validaron cantidades positivas y se normalizaron finales de línea `CRLF` a `LF` más permisos (`chmod +x`) en `mvnw` dentro del `Dockerfile` para que `docker compose up --build` funcione desde Windows.
  * Se agregaron pruebas de integración (`AccountStateAndInitialBalanceTest`) para saldo inicial (`0.00` USD / `0` MB en recarga y rechazo por saldo insuficiente en simulación) y bloqueo por línea `SUSPENDED` o cliente `BLOCKED`, verificando toda la suite (`./mvnw test`: 29 pruebas ejecutadas, 0 fallos, 0 errores).

### Herramientas de IA utilizadas

* **Asistente de IA (Gemini):** Utilizado para diagnosticar fallos a partir de logs de `./mvnw test` y Docker, identificar causas raíz (escala/notación científica de `BigDecimal`, `connectionInitSql` en `HikariConfig`, columnas y restricciones `NOT NULL` en SQLite como `line_status` y `created_at`, bloqueo de archivos en `@TempDir` en Windows y finales de línea `CRLF` en `mvnw`), ajustar pruebas y estructurar esta nota.
