@echo off

rem
rem Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
rem in the Area of Freedom, Security and Justice (eu-LISA)
rem
rem Licensed under the EUPL, Version 1.2 or - as soon they will be approved by the
rem European Commission - subsequent versions of the EUPL (the "Licence");
rem You may not use this work except in compliance with the Licence.
rem You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
rem

rem Tomcat reads this file at startup (CATALINA_BASE\bin\setenv.bat).
rem CONNECTOR_HOME holds the config\ folder of the connector and its data\ folder (JTA log, DSS
rem cache). It defaults to the connector\ folder of CATALINA_BASE.

if "%CATALINA_BASE%"=="" set "CATALINA_BASE=%CATALINA_HOME%"
if "%CONNECTOR_HOME%"=="" set "CONNECTOR_HOME=%CATALINA_BASE%\connector"

rem forward slashes: the paths are used in file: URLs
set "CONNECTOR_HOME_URL=%CONNECTOR_HOME:\=/%"

set "CATALINA_OPTS=%CATALINA_OPTS% -Dconnector.home=%CONNECTOR_HOME_URL%"
set "CATALINA_OPTS=%CATALINA_OPTS% -Dspring.config.location=file:%CONNECTOR_HOME_URL%/config/"
