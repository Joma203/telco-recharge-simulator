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


# Nota técnica — Telco Recharge Simulator

## Qué se encontró y cómo se corrigió

Al revisar el código, las pruebas, la base de datos y el comportamiento de la aplicación, se detectaron varios problemas y se aplicaron sus correcciones (en parte a partir de la inspección directa del código y los errores observados al ejecutar, y en parte mediante pruebas y verificaciones):

* **Conversión de datos, precisión de dinero y estados de cuenta:** la conversión de GB a MB usaba `1000` en lugar de `1024`, y los cálculos o montos requerían consistencia en dinero para evitar redondeos o formatos incorrectos. Además, operar sobre clientes bloqueados (`BLOCKED`) o líneas suspendidas (`SUSPENDED`) debía rechazarse con una respuesta clara de conflicto (`409`) en vez de caer en un error interno (`500`). Se corrigió la equivalencia a `1024 MB = 1 GB`, el manejo preciso de montos y la validación previa del estado del cliente y la línea antes de recargar o simular consumo.
* **Líneas sin saldo inicial y tarifas activas:** al consultar líneas se ocultaban aquellas sin registro inicial de saldo (como `50370005555`), y al aplicar cobros o mostrar tarifas había que respetar la tarifa activa (`active = 1`). Se ajustó la consulta para conservar todas las líneas, se filtraron las tarifas activas y se habilitó la creación automática del saldo inicial (`0.00` USD y `0` MB) cuando una línea activa sin registro recibe una recarga o simulación.
* **Concurrencia, rechazos y entorno de ejecución:** se reforzó el manejo transaccional y la tolerancia a bloqueos de SQLite cuando llegan peticiones simultáneas, garantizando que las operaciones sin saldo suficiente queden registradas como rechazadas (`REJECTED`) sin alterar saldos. También se corrigieron detalles de valores nulos, permisos y saltos de línea en `mvnw` para construir sin problemas en Docker desde Windows, y se incorporaron pruebas de integración (29 pruebas pasando).

## Herramientas de IA utilizadas

* **Gemini:** utilizado como apoyo para inspeccionar código, interpretar mensajes de error en pruebas y Docker, proponer correcciones y redactar esta nota técnica.
