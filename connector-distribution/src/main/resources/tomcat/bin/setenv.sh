#!/bin/bash

#
# Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
# in the Area of Freedom, Security and Justice (eu-LISA)
#
# Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
# European Commission - subsequent versions of the EUPL (the "Licence");
# You may not use this work except in compliance with the Licence.
# You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
#

# Tomcat reads this file at startup (CATALINA_BASE/bin/setenv.sh).
# CONNECTOR_HOME holds the config/ folder of the connector and its data/ folder (JTA log, DSS
# cache). It defaults to the connector/ folder of CATALINA_BASE.

CONNECTOR_HOME="${CONNECTOR_HOME:-${CATALINA_BASE:-$CATALINA_HOME}/connector}"

CATALINA_OPTS="$CATALINA_OPTS -Dconnector.home=$CONNECTOR_HOME"
CATALINA_OPTS="$CATALINA_OPTS -Dspring.config.location=file:$CONNECTOR_HOME/config/"
export CATALINA_OPTS
