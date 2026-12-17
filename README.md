## Cómo ejecutar el proyecto

### 1. Levantar todo con Docker Compose (recomendado)

Desde la raíz del proyecto (`telco-recharge-simulator`), construye las imágenes y levanta el backend (Spring Boot + SQLite persistente) y el frontend (Vite/React servido con Nginx y proxy `/api/`):

```powershell
docker compose up --build
```

* **Frontend:** disponible en `http://localhost:5173` (ajusta el puerto si configuraste otro en `docker-compose.yml`).
* **Backend API:** disponible en `http://localhost:8080`.
* **Persistencia SQLite:** se conserva en el volumen Docker configurado para la base de datos al detener o recrear los contenedores.
* **Detener servicios:** usa `Ctrl + C` o ejecuta:

```powershell
docker compose down
```

*(Si necesitas reiniciar limpiando el volumen de la base de datos: `docker compose down -v`).*

---

### 2. Ejecución en desarrollo local (sin Docker)

#### Backend (Spring Boot)
```powershell
./mvnw spring-boot:run
```

Para ejecutar la suite de pruebas del backend:
```powershell
./mvnw test
```

#### Frontend (Vite + React)
Dentro de la carpeta del frontend:
```powershell
npm install
npm run build
npm run dev
```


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
