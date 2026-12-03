/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

INSERT INTO connector_processing_mode_actions (id, name, uuid, processing_mode_id, created_at, updated_at)
VALUES  (1, 'BD-009004-LegalConformance', 'c16ab63f-4ef5-45dc-bc18-95a890197e31', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (2, 'BD-009009-RequestForAdditionalInformation', 'e70c309b-fedc-4686-9740-4abe84b9206d', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (3, 'BD-009999-RegisterAssistance', '510ddf5d-7095-461f-acb4-63ae65c58240', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (4, 'RetrievalNonRetrievalToRecipient', '6d6d9f5d-3dc3-4bfc-b2ef-a1cf95ccba20', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (5, 'BD-009006-Status', '9785d735-2682-4b53-9602-1a9e425c239e', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (6, 'http://docs.oasis-open.org/ebxml-msg/ebms/v3.0/ns/core/200704/test', '6cdc32a0-cc9f-4ebc-b157-f63ce97f4b1e', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (7,  'SubmissionAcceptanceRejection', 'da6993da-c750-4359-a8f0-ecfbb99fdc1a', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (8, 'FP_Certificate', '4294cf9b-2d8c-4cce-8df0-00ecb0d8adc9', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (9, 'BD-009001-IssueAssistance', '57d98f73-b13f-4f4e-8fe4-60e62cb6f2e3', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (10,  'ConTest_Form', '3e7b8ce6-e441-4e25-8a9a-c3c8736fcd2d', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (11,  'Test_Form', '7818c4b7-ddd4-43cc-aab3-0ffa693e89df', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (12,  'FreeFormLetterOut', '3b18da8f-8a82-4992-9896-f62cae3907eb', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (13, 'FP_Receipt ', '4b47af64-9cb5-485f-a998-09cc68e37fde', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (14, 'Form_A', 'cc7c7461-5e2e-4443-8995-863e8f081429', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (15,  'Form_B', '3bde10e4-9653-4eb4-b571-0a6a795b90d7', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (16, 'FreeFormLetter', '4bfb7429-f9b4-4aee-a425-73f82a38f561', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (17, 'Withdraw', '1cfd0f75-b7a1-4a98-a744-b8cfef470d50', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (18,  'BD-009008-Outcome', '0aa4c996-963c-42d0-9908-a00e8fd7a46c', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (19,  'BD-009001-TakeMeasure', 'a0c1af26-7a8e-4f23-8cd1-36ed10c5ccb4', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (20,  'Form_G', '786e057d-00ba-49c9-b7ad-5cceb9883a70', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (21, 'FreeFormLetterIn', 'bd5b78e6-6ed3-4ca9-b885-e5d5a97c27ff', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (22, 'BD-009003-AdditionalInformation', '5433297b-a710-4f68-85b6-23420289630d', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (23,  'Form_C', 'fb52dcf8-7ef1-4a04-8a4a-114309c2a6fe', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (24, 'Form_D', 'ba7edc0d-76ca-4654-9baa-5ff4f01ed3b2', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (25, 'Form_E', '679412c3-5a08-4194-92fb-a7021a9ccd89', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (26,  'BD-009004-VerifyLegalBasis', '73c66515-f7fc-4d77-b9be-5af92b4e8cd0', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (27,  'Form_F', '90c53269-5ec5-4ed4-92ce-91ba6c54b080', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (28,  'DeliveryNonDeliveryToRecipient', 'a252110a-be1b-48df-8b5c-4df148278afa', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (29, 'BD-009007-WithdrawalLegalAssistance', '89e6550f-750e-44d9-9745-ac9e743d33ab', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (30, 'BD-009001-ChangeAssistance', 'f7613101-15c3-43b8-8e5e-6aed6a4f846d', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now()),
        (31,  'RelayREMMDAcceptanceRejection', '9d4319ab-ae14-4f09-9461-77888e1396e4', (SELECT id FROM connector_processing_modes WHERE uuid = '4f10aed9-2e5f-4780-87f7-5fe1070d5ccf'), now(), now());
