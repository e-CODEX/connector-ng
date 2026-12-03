/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

INSERT INTO connector_processing_mode_services (
    id,
    name,
    type,
    uuid,
    processing_mode_id,
    created_at,
    updated_at
)
VALUES (
           1,
           'GW-TEST',
           'urn:e-codex:services:',
           '77f546e0-dced-4819-b48c-96aba23cebd3',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           2,
           'http://docs.oasis-open.org/ebxml-msg/ebms/v3.0/ns/core/200704/service',
           'test',
           'e5479b46-f001-43f6-bdaa-2942ae120c76',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           3,
           'FP',
           'urn:e-codex:services:',
           '59693230-f84a-4765-9926-c944c43d6b1b',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           4,
           'Connector-TEST',
           'urn:e-codex:services:',
           '4a36d7a7-c7cb-4c45-a3de-f8b7d798ada7',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           5,
           'EPO',
           'urn:e-codex:services:',
           '00d766b5-93d8-4ec2-b579-ef14ce3ccc82',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           6,
           'BC-009MLA',
           'urn:e-codex:services:',
           '67ac227d-fc71-4bb7-aa76-bba1a022bdaa',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           7,
           'SmallClaims',
           'urn:e-codex:services:',
           '5dcae24f-2508-4eb8-bce9-55927340b484',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       );
