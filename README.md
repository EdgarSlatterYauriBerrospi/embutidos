
# Sistema de Gestión de Ventas de Embutidos

Proyecto Final del curso Servicios Cloud - Universidad Tecnológica del Perú (UTP), ciclo 2026-2.

## 1. Organización

Embutidos Cáceres.

## 2. Descripción del proyecto

Sistema web empresarial orientado a la gestión de ventas, productos, inventario, compras, proveedores, usuarios y reportes. Permite optimizar los procesos comerciales y mantener un control centralizado de la información.

## 3. Tecnologías utilizadas

- Frontend: React y Vite.
- Backend: Spring Boot y Java 21.
- Base de datos: MySQL 8.4.
- Servidor web y proxy inverso: Nginx.
- Seguridad: Spring Security y JWT.
- Contenerización: Docker.
- Orquestación local: Docker Compose.
- Control de versiones: Git y GitHub.
- Arquitectura cloud propuesta: AWS.

## 4. Estructura del repositorio

- `frontend/`: aplicación web y Dockerfile.
- `backend/`: API REST y Dockerfile.
- `compose.yaml`: definición de los servicios.
- `docs/`: documentación, diagramas y evidencias.
- `monitoring/`: documentación y reglas de monitoreo.
- `tests/`: procedimientos de pruebas.
- `config/`: configuración de ejemplo sin secretos.
- `.gitignore`: exclusión de archivos sensibles y temporales.

## 5. Requisitos previos

- Git.
- Docker Desktop.
- Docker Compose.
- Navegador web.
- Conexión a Internet para descargar las imágenes y dependencias.

## 6. Instalación

Clonar el repositorio:

```bash
git clone https://github.com/EdgarSlatterYauriBerrospi/embutidos.git
cd embutidos
```

## 7. Configuración

Copiar el archivo de ejemplo desde PowerShell:

```powershell
Copy-Item config/.env.example .env
```

Configurar las siguientes variables en el archivo `.env`:

- `MYSQL_ROOT_PASSWORD`: contraseña de MySQL.
- `JWT_SECRET`: clave secreta segura codificada en Base64, generada a partir de al menos 32 bytes aleatorios.

Reemplazar los valores de ejemplo antes de iniciar la aplicación.

El archivo `.env` no debe publicarse en GitHub.

## 8. Construcción y ejecución

Iniciar Docker Desktop y ejecutar:

```bash
docker compose up -d --build
```

Verificar el estado de los contenedores:

```bash
docker compose ps
```

## 9. Acceso a los servicios

| Servicio | Dirección |
|---|---|
| Frontend | http://localhost:5173 |
| Backend | http://localhost:8080 |
| MySQL | localhost:3306 |

El frontend se comunica con el backend mediante Nginx. El backend accede a MySQL utilizando la red interna de Docker Compose.

## 10. Persistencia de datos

MySQL utiliza el volumen `mysql_data` para conservar la información independientemente del ciclo de vida del contenedor.

La persistencia fue verificada mediante el reinicio del contenedor y la comparación de los registros almacenados.

También se realizaron pruebas de backup y restauración de la base de datos.

## 11. Monitoreo y observabilidad

Se realizaron verificaciones de los siguientes indicadores:

- Disponibilidad de los servicios.
- Latencia de respuesta HTTP.
- Tasa de errores HTTP.
- Consumo de CPU y memoria.
- Registros del backend.
- Regla manual de detección de indisponibilidad.

Comandos de monitoreo:

```bash
docker compose ps
docker stats --no-stream
docker logs --tail 50 embutidos-backend
```

## 12. Pruebas realizadas

| ID | Prueba | Resultado |
|---|---|---|
| T-01 | Flujo funcional de ventas | Exitoso |
| T-02 | Conectividad entre servicios | Exitoso |
| T-03 | Persistencia de datos | Exitoso |
| T-04 | Carga controlada | Parcial: latencia medida, sin escalado de instancias |
| T-05 | Falla y recuperación | Respuesta HTTP recuperada en 10.52 segundos |
| T-06 | Seguridad básica | Acceso sin autenticación rechazado mediante HTTP 401 |

Verificación de seguridad desde PowerShell:

```powershell
curl.exe -s -o NUL -w "Codigo HTTP: %{http_code}" http://localhost:8080/api/products
```

## 13. Resiliencia y recuperación

- Health check del contenedor MySQL.
- Política de reinicio de contenedores.
- Backup y restauración manual de la base de datos.
- Recuperación controlada del backend.
- Rollback mediante imágenes Docker versionadas.

Objetivos de recuperación:

- RTO objetivo: 30 segundos.
- RPO objetivo: 24 horas.

Estos objetivos requieren validación adicional antes de un despliegue en producción.

## 14. Arquitectura cloud propuesta

La arquitectura propuesta para AWS contempla:

- Amazon CloudFront.
- Amazon S3.
- Application Load Balancer.
- Amazon ECS con AWS Fargate.
- Amazon RDS MySQL Multi-AZ.
- Amazon VPC.
- Amazon CloudWatch.
- IAM y Security Groups.

La arquitectura AWS corresponde al diseño propuesto para producción y no a un despliegue cloud ejecutado.

## 15. Solución de problemas

Verificar el estado de los servicios:

```bash
docker compose ps
```

Consultar los registros:

```bash
docker compose logs --tail 50
```

Reiniciar los servicios:

```bash
docker compose restart
```

Reconstruir la aplicación:

```bash
docker compose up -d --build
```

Detener la aplicación conservando los datos:

```bash
docker compose down
```

No utilizar `docker compose down -v` si se desea conservar la información almacenada.

## 16. Estado y limitaciones

- Aplicación funcional en entorno local: IMPLEMENTADO.
- Contenerización y persistencia: IMPLEMENTADO.
- Monitoreo y resiliencia: PARCIAL.
- Escalabilidad: PARCIAL.
- Arquitectura AWS: PROPUESTA, no desplegada.

El entorno actual utiliza un único equipo físico y no proporciona alta disponibilidad real. La evolución hacia producción requiere segmentación adicional, monitoreo continuo, backups automatizados y redundancia de servicios.

## 17. Autor

Proyecto académico individual desarrollado por Edgar Slatter Yauri Berrospi.

Universidad Tecnológica del Perú - Servicios Cloud - 2026-2.
