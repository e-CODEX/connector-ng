/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

INSERT INTO connector_processing_mode_parties (
    id,
    identifier,
    identifier_type,
    is_home,
    name,
    role,
    role_type,
    uuid,
    processing_mode_id,
    created_at,
    updated_at
)
VALUES (
           1,
           'BL',
           'urn:oasis:names:tc:ebcore:partyid-type:ecodex',
           true,
           'service_blue_ecodex',
           'GW',
           'RESPONDER',
           '46e505d0-4703-48fb-8d09-3b7600b15caa',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           2,
           'RE',
           'urn:oasis:names:tc:ebcore:partyid-type:ecodex',
           false,
           'service_red_ecodex',
           'GW',
           'INITIATOR',
           'a719d231-1286-4e9c-a198-e8dd5fa269c4',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           3,
           'BL',
           'urn:oasis:names:tc:ebcore:partyid-type:ecodex',
           true,
           'service_blue_ecodex',
           'GW',
           'INITIATOR',
           'bc63341a-0667-47d7-a1e2-46a802663f06',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       ),
       (
           4,
           'RE',
           'urn:oasis:names:tc:ebcore:partyid-type:ecodex',
           false,
           'service_red_ecodex',
           'GW',
           'RESPONDER',
           '0b9d13eb-6b58-40ff-8feb-b881fc615e3c',
           (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'),
           now(),
           now()
       );
