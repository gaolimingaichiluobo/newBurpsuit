@echo off
echo ========================================
echo    Burp Security Tool 构建脚本
echo ========================================
echo.

:menu
echo 请选择构建类型:
echo 1. 默认构建 (生成: burp-security-tool.jar)
echo 2. 版本构建 (生成: burp-security-tool-v1.0-SNAPSHOT.jar)
echo 3. 发布构建 (生成: burp-security-tool-日期.jar)
echo 4. 清理项目
echo 5. 退出
echo.
set /p choice=请输入选择 (1-5): 

if "%choice%"=="1" goto default_build
if "%choice%"=="2" goto versioned_build
if "%choice%"=="3" goto release_build
if "%choice%"=="4" goto clean
if "%choice%"=="5" goto exit
echo 无效选择，请重新输入
goto menu

:default_build
echo.
echo 开始默认构建...
mvn clean package -P default
goto build_complete

:versioned_build
echo.
echo 开始版本构建...
mvn clean package -P versioned
goto build_complete

:release_build
echo.
echo 开始发布构建...
mvn clean package -P release
goto build_complete

:clean
echo.
echo 清理项目...
mvn clean
echo 清理完成！
echo.
goto menu

:build_complete
echo.
if %ERRORLEVEL% EQU 0 (
    echo ========================================
    echo           构建成功完成！
    echo ========================================
    echo.
    echo JAR文件位置: target\
    dir target\*.jar /B 2>nul
    echo.
    echo 使用方法:
    echo 1. 打开 Burp Suite Professional
    echo 2. 转到 Extensions ^> Installed
    echo 3. 点击 Add 按钮
    echo 4. 选择生成的 JAR 文件
    echo 5. 点击 Next 完成安装
    echo.
) else (
    echo ========================================
    echo           构建失败！
    echo ========================================
    echo 请检查错误信息并重试
    echo.
)

echo 按任意键返回菜单...
pause >nul
goto menu

:exit
echo 退出构建脚本
exit /b 0
