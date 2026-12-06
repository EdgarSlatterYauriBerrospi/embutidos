# Monitoreo de servicios

docker compose ps
docker stats --no-stream
docker logs --tail 50 embutidos-backend

# Regla manual de alerta HTTP
$estado = curl.exe -s -o NUL -w "%{http_code}" http://localhost:5173

if ($estado -ne "200") {
    Write-Host "ALERTA: Frontend no disponible. HTTP $estado" -ForegroundColor Red
} else {
    Write-Host "Frontend disponible. HTTP 200" -ForegroundColor Green
}
