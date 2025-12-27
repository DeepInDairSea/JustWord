@echo off
echo ====================================
echo 检查服务状态
echo ====================================

echo.
echo Docker 容器状态：
docker ps --filter "name=justword" --filter "name=nacos" --filter "name=mysql" --filter "name=redis" --filter "name=rabbitmq"

echo.
echo 服务端口检查：
echo.
netstat -an | findstr ":8080" >nul && echo [OK] Gateway (8080) || echo [FAIL] Gateway (8080)
netstat -an | findstr ":8081" >nul && echo [OK] Auth (8081) || echo [FAIL] Auth (8081)
netstat -an | findstr ":8082" >nul && echo [OK] User (8082) || echo [FAIL] User (8082)
netstat -an | findstr ":8083" >nul && echo [OK] Content (8083) || echo [FAIL] Content (8083)
netstat -an | findstr ":8848" >nul && echo [OK] Nacos (8848) || echo [FAIL] Nacos (8848)
netstat -an | findstr ":3306" >nul && echo [OK] MySQL (3306) || echo [FAIL] MySQL (3306)
netstat -an | findstr ":6379" >nul && echo [OK] Redis (6379) || echo [FAIL] Redis (6379)
netstat -an | findstr ":5672" >nul && echo [OK] RabbitMQ (5672) || echo [FAIL] RabbitMQ (5672)

echo.
pause




















