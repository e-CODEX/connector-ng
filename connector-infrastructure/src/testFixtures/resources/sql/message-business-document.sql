/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

INSERT INTO connector_message_business_documents
(
    uuid,
    aes_type,
    business_content_id,
    content_attachment_id,
    created_at,
    updated_at
)
VALUES
    (
        'e9ccd4ef-9e51-4ad2-b37a-40b74a2dd93e',
        'SIGNATURE_BASED',
        (SELECT id FROM connector_message_business_contents WHERE uuid = 'fb3ae502-2d92-4ff4-8cd8-b17c9cfc1e07'),
        (SELECT id FROM connector_message_attachments WHERE identifier = 'dd5a7178-c1aa-4723-bc7b-d3f007ccd7ac_messageContent'),
        now(),
        now()
    ),
    (
        '48e22010-fd0f-409f-a67a-2113a08b91cf',
        'SIGNATURE_BASED',
        (SELECT id FROM connector_message_business_contents WHERE uuid = 'c0a44547-b00e-4dd3-9a3f-6d6db95353c8'),
        (SELECT id FROM connector_message_attachments WHERE identifier = 'd0b094c0-3058-4800-af91-96f89c60c9c0_messageContent'),
        now(),
        now()
    ),
    (
        'ddd654ca-afd2-4aef-8115-30dfa97fff60',
        'SIGNATURE_BASED',
        (SELECT id
         FROM connector_message_business_contents
         WHERE uuid = '77a31ea2-eec1-4e10-be4d-40481563cf9a'),
        (SELECT id
         FROM connector_message_attachments
         WHERE identifier = '99969b4f-ed87-489b-aa77-9525ad9d1b42_messageContent'),
        now(),
        now()
    ),
    (
        '9eb72622-7007-4978-a072-dfa8efb42cbc',
        'SIGNATURE_BASED',
        (SELECT id FROM connector_message_business_contents WHERE uuid = 'c2becfdb-daa8-42a9-8b6e-4b980a25c6c0'),
        (SELECT id FROM connector_message_attachments WHERE identifier = '890a990c-1ce9-4b96-8c07-5836f8f0da33_messageContent'),
        now(),
        now()
    );
