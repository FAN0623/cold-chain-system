@echo off
cd /d D:\multi-category-cold-chain-transportation-system\backend
set JAVA_HOME=C:\Users\29839\.jdks\ms-17.0.17
set PATH=%JAVA_HOME%\bin;%PATH%
mvn spring-boot:run > target\boot2.log 2>&1
