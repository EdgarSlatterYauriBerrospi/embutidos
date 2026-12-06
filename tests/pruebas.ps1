# Pruebas de conectividad y seguridad

docker compose ps

docker exec embutidos-backend bash -c "echo > /dev/tcp/mysql/3306 && echo Conexion a MySQL exitosa"

curl.exe -s -o NUL -w "Frontend HTTP: %{http_code}\n" http://localhost:5173

curl.exe -s -o NUL -w "Seguridad HTTP: %{http_code}\n" http://localhost:8080/api/products
