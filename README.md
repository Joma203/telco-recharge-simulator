---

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


