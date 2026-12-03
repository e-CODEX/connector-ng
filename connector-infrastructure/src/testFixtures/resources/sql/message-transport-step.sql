/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

-- The transported_message column holds a placeholder: the TransportedMessageFixtureListener
-- replaces it with json/transport-step/<identifier>.json after this script has run.
INSERT INTO connector_message_transport_steps (
    id,
    identifier,
    number_of_attempts,
    status,
    created_at,
    updated_at,
    link_partner_name,
    remote_system_identifier,
    transported_message_identifier,
    transported_message
)
VALUES (
           1,
           '8af8af19-839a-4594-a19d-40d67868474c@connector.ecodex.eu_backend_alice',
           1,
           'SUBMITTED',
           now(),
           now(),
           'backend_alice',
           '6e3320bb-6724-4387-822c-a2914dba559a',
           '7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu',
           '{}'
       ),
       (
           2,
           'b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice',
           1,
           'READY_FOR_PULL',
           now(),
           now(),
           'backend_alice',
           '09607a43-dcf6-480e-86ac-5b8e60d53ef2',
           '7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu',
           '{}'
       ),
       (
           3,
           '6676c97f-7463-43af-a800-ee560e1c3ed0@connector.ecodex.eu_backend_alice',
           1,
           'PULLED',
           now(),
           now(),
           'backend_alice',
           'afbd0c90-4752-4d72-b3ea-f21b74f86a09',
           '3fae4358-7cc9-4929-a17b-4432cbb8b9cc@connector.ecodex.eu',
           '{}'
       ),
       (
           4,
           '6ddf5305-fc2f-4412-8b8e-e6862a4e87c0@connector.ecodex.eu_backend_other',
           1,
           'READY_FOR_PULL',
           now(),
           now(),
           'eu_backend_other',
           '92f3e0cc-ce50-4589-ae5d-4c292dad1525',
           'fe276502-739e-472c-85c6-cddff3c28d18@connector.ecodex.eu',
           '{}'
       );
