/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

INSERT INTO connector_message_transport_step_statuses (
    status,
    created_at,
    updated_at,
    transport_step_id
)
VALUES (
           'SUBMITTED',
           now(),
           now(),
           (SELECT id FROM connector_message_transport_steps WHERE identifier = '8af8af19-839a-4594-a19d-40d67868474c@connector.ecodex.eu_backend_alice')
       ),
       (
           'READY_FOR_PULL',
           now(),
           now(),
           (SELECT id FROM connector_message_transport_steps WHERE identifier = 'b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice')
       ),
       (
           'READY_FOR_PULL',
           now(),
           now(),
           (SELECT id FROM connector_message_transport_steps WHERE identifier = '6676c97f-7463-43af-a800-ee560e1c3ed0@connector.ecodex.eu_backend_alice')
       ),
       (
           'PULLED',
           now(),
           now(),
           (SELECT id FROM connector_message_transport_steps WHERE identifier = '6676c97f-7463-43af-a800-ee560e1c3ed0@connector.ecodex.eu_backend_alice')
       ),
       (
           'READY_FOR_PULL',
           now(),
           now(),
           (SELECT id FROM connector_message_transport_steps WHERE identifier = '6ddf5305-fc2f-4412-8b8e-e6862a4e87c0@connector.ecodex.eu_backend_other')
       );
