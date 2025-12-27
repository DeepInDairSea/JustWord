@echo off
echo ====================================
echo 只言（JustWord）服务启动脚本
echo ====================================

echo.
echo [1/4] 启动基础设施服务...
docker-compose up -d nacos mysql redis rabbitmq

echo.
echo 等待服务启动（30秒）...
timeout /t 30 /nobreak

echo.
echo [2/4] 检查服务状态...
docker ps --filter "name=nacos" --filter "name=mysql" --filter "name=redis" --filter "name=rabbitmq"

echo.
echo [3/4] 构建后端服务...
call mvn clean package -DskipTests

if %ERRORLEVEL% NEQ 0 (
    echo 构建失败！请检查错误信息。
    pause
    exit /b 1
)

echo.
echo [4/4] 启动所有服务...
docker-compose up -d

echo.
echo ====================================
echo 服务启动完成！
echo ====================================
echo.
echo 前端服务需要单独启动：
echo   cd frontend
echo   npm install
echo   npm run dev
echo.
echo 访问地址：
echo   前端: http://localhost:3000
echo   API网关: http://localhost:8080
echo   Nacos: http://localhost:8848/nacos
echo.
pause




















