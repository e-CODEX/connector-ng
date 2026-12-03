/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

INSERT INTO connector_message_business_contents
(
    id,
    uuid,
    xml_content_attachment_id,
    message_id,
    created_at,
    updated_at
)
VALUES
    (
        1,
        'fb3ae502-2d92-4ff4-8cd8-b17c9cfc1e07',
        (SELECT id FROM connector_message_attachments WHERE identifier = '1875f1b7-5ea2-494d-8932-29966189f02c_messageContent'),
        (SELECT id FROM connector_messages WHERE identifier = 'fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu'),
        now(),
        now()
    ),
    (
        2,
        'c0a44547-b00e-4dd3-9a3f-6d6db95353c8',
        (SELECT id FROM connector_message_attachments WHERE identifier = '104ebc70-abd5-45da-8c74-940d687501b3_messageContent'),
        (SELECT id FROM connector_messages WHERE identifier = '7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu'),
        now(),
        now()
    ),
    (
        3,
        '77a31ea2-eec1-4e10-be4d-40481563cf9a',
        (SELECT id FROM connector_message_attachments WHERE identifier = 'b9bd63c7-5a5a-4701-a23c-e5e714436585_messageContent'),
        (SELECT id FROM connector_messages WHERE identifier = '7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu'),
        now(),
        now()
    ),
    (
        4,
        'c2becfdb-daa8-42a9-8b6e-4b980a25c6c0',
        (SELECT id FROM connector_message_attachments WHERE identifier = 'c8bb2032-22cc-411a-969d-68f1c526f0ad_messageContent'),
        (SELECT id FROM connector_messages WHERE identifier = '3fae4358-7cc9-4929-a17b-4432cbb8b9cc@connector.ecodex.eu'),
        now(),
        now()
    );
