/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

INSERT INTO connector_message_as4_properties (
    conversation_identifier,
    ebms_message_identifier,
    reference_to_identifier,
    final_recipient,
    original_sender,
    created_at,
    updated_at,
    action_id,
    from_party_id,
    message_id,
    service_id,
    to_party_id
)
VALUES
    (
        '5abe51ce-e94a-4df6-8b77-41b10bc47da7',
        NULL,
        NULL,
        'bob',
        'alice',
        now(),
        now(),
        (SELECT id FROM connector_processing_mode_actions WHERE uuid = '7818c4b7-ddd4-43cc-aab3-0ffa693e89df'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = 'bc63341a-0667-47d7-a1e2-46a802663f06'),
        (SELECT id FROM connector_messages WHERE identifier = 'fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu'),
        (SELECT id FROM connector_processing_mode_services WHERE uuid = '4a36d7a7-c7cb-4c45-a3de-f8b7d798ada7'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = '0b9d13eb-6b58-40ff-8feb-b881fc615e3c')
    ),
    (
        '9085a015-06f3-4631-96e6-55a216e900ff',
        '25873d6d-cfa8-4983-b39a-ffe38860872e@connector.ecodex.eu',
        NULL,
        'alice',
        'bob',
        now(),
        now(),
        (SELECT id FROM connector_processing_mode_actions WHERE uuid = '7818c4b7-ddd4-43cc-aab3-0ffa693e89df'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = 'bc63341a-0667-47d7-a1e2-46a802663f06'),
        (SELECT id FROM connector_messages WHERE identifier = '7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu'),
        (SELECT id FROM connector_processing_mode_services WHERE uuid = '4a36d7a7-c7cb-4c45-a3de-f8b7d798ada7'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = '0b9d13eb-6b58-40ff-8feb-b881fc615e3c')
    ),
    (
        '9a3f6d38-6235-4f63-a9c6-9f6c63b89463',
        '6e769521-74f0-48e5-ac9c-b97e75d17ca7@connector.ecodex.eu',
        NULL,
        'alice',
        'bob',
        now(),
        now(),
        (SELECT id FROM connector_processing_mode_actions WHERE uuid = '7818c4b7-ddd4-43cc-aab3-0ffa693e89df'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = 'bc63341a-0667-47d7-a1e2-46a802663f06'),
        (SELECT id FROM connector_messages WHERE identifier = '7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu'),
        (SELECT id FROM connector_processing_mode_services WHERE uuid = '4a36d7a7-c7cb-4c45-a3de-f8b7d798ada7'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = '0b9d13eb-6b58-40ff-8feb-b881fc615e3c')
    ),
    (
        '7b62367e-bd12-42ea-baba-b7f62288f1ab',
        '0e5ed776-98f5-4219-a6d3-349730e8c653@connector.ecodex.eu',
        NULL,
        'alice',
        'bob',
        now(),
        now(),
        (SELECT id FROM connector_processing_mode_actions WHERE uuid = '7818c4b7-ddd4-43cc-aab3-0ffa693e89df'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = 'bc63341a-0667-47d7-a1e2-46a802663f06'),
        (SELECT id FROM connector_messages WHERE identifier = '3fae4358-7cc9-4929-a17b-4432cbb8b9cc@connector.ecodex.eu'),
        (SELECT id FROM connector_processing_mode_services WHERE uuid = '4a36d7a7-c7cb-4c45-a3de-f8b7d798ada7'),
        (SELECT id FROM connector_processing_mode_parties WHERE uuid = '0b9d13eb-6b58-40ff-8feb-b881fc615e3c')
    );
