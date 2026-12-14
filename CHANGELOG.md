# Changelog

All notable changes to this project will be documented in this file.

## [7.2.0-SNAPSHOT] - [0000-00-00]

### Release Notes

#### Added
- **JMS queues** — Pending and dead-letter messages can now be listed for each JMS queue.
- **JMS message details** — The details of the messages held in a JMS queue can now be retrieved.
- **DLQ replay** — Messages in a JMS dead-letter queue can be replayed to their original destination (`ADMIN` role only).
- **DLQ message deletion** — Messages in a JMS dead-letter queue can be deleted (`ADMIN` role only).
- **Transport steps** — Transport steps now expose a `retryable` flag that tells whether a manual retry is currently possible.
- **Transport steps** — Retryable transport steps can be resent to the link partner with `POST /api/admin/transport-steps/{identifier}/retry`.
- **Transport steps** — A backend can list the identifiers of its pending transport steps, the messages it can pull, with `GET /api/v1/transport-steps/pending`.
- **Transport steps** — A backend can acknowledge a transport step it pulled, with `POST /api/v1/transport-steps/{identifier}/acknowledge`: `SUCCESS` with the identifier it assigned to the message, or `FAILURE` with its errors.
- **Link partners** — A backend link partner can set how the connector submits messages to it, with `connector.link.backend[n].link-partners[m].submission-method` (`SOAP` by default, the only method supported so far). The method is returned as `submissionMethod` by `/api/v1/link-partners` and by the configuration view of the administration API.
- **Monitoring** — The Actuator exposes the `liveness` and `readiness` probes, the storage and database pool health, and the metrics, also in the Prometheus format (`/actuator/prometheus`), all behind `Basic` authentication.

#### Fixes
- **Test message** — The Connector-to-Connector test message was never stored: it was created without a status, so its insertion failed and the message was redelivered from the staging queue. It is now created with the status `CREATED`.
- **Test message** — A received Connector-to-Connector test message is now recognised by its service and action, as set in `connector.c2ctests`, and not only by the test backend it is routed to: the connector delivers it itself instead of pushing it to the backend it was routed to.
- **Test message** — The `DELIVERY` evidence of a received test message is now always triggered, as no backend confirms its delivery. It was only sent when `connector.message-processing.auto-trigger-delivery-evidences` was enabled.
- **Inbound messages** — A business message received from the gateway without a `SUBMISSION_ACCEPTANCE` evidence is now rejected.
- **Inbound messages** — A storage failure while reading the container of a received message no longer makes the connector reject the message with a `RELAY_REMMD_REJECTION`: the message is retried, and goes to the dead letter queue if the failure persists. Only an invalid container is rejected.
- **Inbound messages** — When the container of a received message could not be saved entirely, the files already uploaded to the storage are now removed. They were left in the bucket, and uploaded again at each retry of the message.
- **Inbound messages** — A received message is no longer rejected with a `RELAY_REMMD_REJECTION` when the signature validation of its container cannot be set up: a business domain without processing mode or truststore, a keystore or truststore which cannot be loaded, or unreadable validation constraints. It is a configuration error, so the message is retried, and goes to the dead letter queue if it persists.
- **JMS queues** — Fix how dead-letter messages are counted in the connector's JMS queue statistics.
- **Authentication** — A disabled user can no longer use its access token or refresh it, and its refresh tokens are revoked when it is disabled.
- **Authentication** — Changing a password revokes all the refresh tokens of the user, so a refresh token which leaked before the change can no longer be used.
- **Authentication** — A replaced refresh token that is presented again revokes all the refresh tokens of its user, as it may have been stolen. A client retrying right after the replacement is only refused: the grace period is set by `connector.auth.security.jwt.refresh-token.reuse-grace` (`10s` by default).
- **Authentication** — A failed login now gets the same `Invalid username or password` answer whether the account is unknown, disabled or the password is wrong, so the login no longer tells which accounts exist. The reason is only written to the connector log.
- **Authentication** — An access token whose user no longer exists, for instance because the account was deleted, is now refused with `401` instead of failing with `500`.
- **Authentication** — A user who has to change its password, such as the default administrator at its first login, can only change its password, log out and read its own profile until it has done so: every other request is refused with `403`, whatever the roles of the user.
- **Administrator** — The connector no longer ships a default administrator password (`123456`). `connector.admin.password` is read from the `ADMIN_PASSWORD` environment variable; when it is empty or not set, a random password is generated when the account is created and written once to the connector log. The account must change it at the first login.
- **User administration** — The last enabled administrator can no longer be deleted, disabled or stripped of the `ADMIN` role: the API answers `409`, so the administration API cannot be locked out.
- **Access control** — The whole administration API (`/api/v1/admin/**`) is now restricted to users with the `ADMIN` role. Before, many endpoints, such as the update of a processing mode truststore, the attachment and processing mode downloads, the configuration views and the test message, were open to every authenticated user. The other roles can only read the message statistics, the message reports and the list of the business domains. An account of another role that used them now gets `403`.
- **Access control** — The REST endpoints used by the backends (`/api/v1/messages/outbound`, `/api/v1/messages/evidence-trigger`, `/api/v1/attachments/upload`) are no longer anonymous: a backend authenticates with the API key of its link partner, sent in the `X-Api-Key` header. Configure the SHA-256 hash of the key in `connector.link.backend[n].link-partners[m].properties.api-key-sha256[k]`. A request without a valid key gets `401`; an administrator with a JWT can also upload an attachment. The backend of a message is the link partner owning the key. The reference data (the processing mode services, actions and parties, and `/api/v1/link-partners`) require a key or a JWT too.
- **CORS** — No origin is allowed by default: list the origin of the administration UI in `connector.cors.allowed-origins`. Credentials are off by default, the allowed request headers default to `Authorization`, `Content-Type` and `Accept`, and CORS applies to the REST API (`/api/**`) and the actuator (`/actuator/**`) only.
- **Configuration API** — `GET /api/v1/admin/configurations/evidence` and `GET /api/v1/admin/configurations/business-domains` no longer return passwords: the passwords of the evidence signature keystore and private key, and the truststore password of the default business domains' processing modes, were sent in clear to every administrator. They only expose the paths, types and aliases now, as the other configuration endpoints already did.
- **Evidences** — Downloading an evidence is restricted to users with the `ADMIN` role. The unused public `/api/v1/evidences/{uuid}/download` path is no longer open.
- **Evidences** — A backend can only trigger an evidence for the messages of its own, a message of another backend being reported as not found.
- **Evidences** — The evidence of a message (for instance `RELAY_REMMD_ACCEPTANCE` or `DELIVERY`) is now handed to the backend with the identifiers of that message, as the 6.x connector did: `backendMessageId` is the backend message identifier (it was empty) and `ebmsMessageId` the EBMS identifier of the message (it was the one of the evidence). `refToMessageId` is unchanged and `conversationId` is still set. The remote system identifier of the transport step of a message sent to a backend is no longer set at creation (it was the backend message identifier, shared by all the evidences of a message): it is set from the identifier the backend returns when it acknowledges the delivery, or when the connector pushes the message to it.
- **Backend messages** — The PDF and XML trust tokens of a message are now handed to the backend with the identifiers `tokenPDF` and `tokenXML`, as the 6.x connector did, instead of their storage identifiers.
- **Backend messages** — When a backend acknowledged the delivery of a message, the message was left with the status `SUBMITTED` instead of `DELIVERED`. It is now `DELIVERED`, as when the connector pushes the message to the backend.
- **Downloads** — The attachment and processing mode downloads build a well-formed `Content-Disposition` header from the file name, and an attachment with a missing or malformed content type is served as `application/octet-stream` instead of failing.
- **Statistics** — The CSV export of the message report no longer lets a party or service name starting with `=`, `+`, `-` or `@` run as a formula when the file is opened in a spreadsheet.
- **Logging** — A value containing line breaks, such as a username or an identifier sent by a client, can no longer forge log lines: the line breaks are written as `\r` and `\n` in the log message.
- **Error responses** — An unexpected error while receiving an attachment or a SOAP submission no longer returns the internal exception message (which can contain file paths or database details) to the client: the REST API answers with a fixed message and the SOAP `resultMessage` is generic, except for the messages of the connector's own errors, such as an unknown service. The cause is written to the connector log.
- **Error responses** — A SOAP submission without message details now gets a failure answer instead of a SOAP fault.
- **Error responses** — A failed SOAP submission no longer leaves uploaded files in the storage.
- **Error responses** — A SOAP submission with a missing part or an unusable file name now gets a clear failure message.
- **Containers** — The extraction of an ASiC-S container is now bounded: a container which expands beyond `connector.container.zip.max-entries` (`1000`), `max-entry-size` or `max-total-size` (`250MB` each) is refused instead of exhausting the memory. An entry name which is absolute or contains `..` is refused too.
- **Containers** — A container built for an outbound message is now refused, with a message naming the file, when two of its files have the same name (ignoring the case), including the business document, the detached signature, the attachments and the trust token, when a file name is absolute or climbs out of the container with `..`, or when the stored content of a file is missing. The business document keeps its own content type in the trust token instead of always being declared as a PDF.
- **Containers** — A received container is now rejected, instead of being retried until it reaches the dead letter queue, when a file of it has a name longer than 218 characters (the identifier of an attachment is limited to 255 characters, and starts with a UUID) or containing a control character, or when two of its files have the same name, ignoring the case. The connector refuses to build such a container too.
- **Link partners** — A disabled backend link partner can no longer submit messages through the SOAP backend interface: its requests are refused like those of an unknown certificate.
- **Outbound messages** — When an outbound message could not be submitted to the gateway, the `SUBMISSION_REJECTION` evidence was rolled back with the failed processing, so the backend was never told, and the message went to the dead letter queue. The rejection is now sent at the first failure, in a transaction of its own, and the message then goes to the dead letter queue as before. A rejected message is never processed again: its redeliveries and its replay from the dead letter queue are refused, so the backend cannot receive an acceptance after the rejection.
- **Outbound messages** — The container of an outbound message is uploaded to the storage before its attachment record is saved, so a failed upload no longer leaves a record without content, which made the processing of the message fail again at each retry.
- **Outbound messages** — A backend can submit a message without business document, through SOAP or REST: its XML content is the main document.
- **Outbound messages** — A REST outbound message without `aesType` is no longer rejected with `400`.
- **Transport steps** — The answer of a backend to a delivery that is not valid (no message identifier, a status a backend cannot give, or a failure without errors) is now refused with a dedicated error of the connector instead of a generic one.
- **Transport steps** — A backend which pulls its messages through the SOAP `requestMessages` operation only has the messages it was given marked as pulled. The connector used to mark every message pending for the backend when the answer was built, so a message which became pending meanwhile was marked as pulled without ever being sent to the backend.
- **XML parsing** — The signature validation report of a token is now parsed with the hardened XML parser (no DOCTYPE, no external entities) and no longer through a shared, non-thread-safe parser factory.
- **XML parsing** — The trust token (XML) of a received container is now parsed with the hardened XML parser (no DOCTYPE, no external entities) before its signature is checked, so a crafted token can no longer read local files or expand entities.
- **Message status** — A confirmed message is no longer moved back to `SUBMITTED` or `DELIVERED` when its acknowledgement is processed after its evidence.

#### Technical
- **API security** — Protect the auto-generated Swagger documentation and the Actuator endpoints with `Basic` authentication.
- **Swagger documentation** — Fix a bug that prevented the success response body from being displayed.
- **MySQL driver** — The MySQL JDBC driver is now `com.mysql:mysql-connector-j` 9.7.0, replacing the relocated and no longer updated `mysql:mysql-connector-java` 8.0.33. The driver class names do not change. If you copy your own driver into `lib/`, remove the old `mysql-connector-java-*.jar`.
- **Signature validation** — The keystore and the truststore used to validate the signatures of a received container are no longer loaded for each message: they are kept for 10 minutes, so a keystore replaced on the disk is picked up after that time at most, and an updated truststore is used at once.
- **Signature validation** — The signature validation policy (`constraints-xml`) is now parsed once and no longer opened for each document, and the certificate verifier used to validate the signature of the business document is kept for 10 minutes instead of being built, with its truststore, for each message.
- **Architecture** — The paging and filter models used by the list use cases moved from the domain to `application.port.query`. There is no change in behaviour.

## [7.1.0] - 2026-11-12

### Release Notes

#### Added
- **Delivery Evidence** — Support automatic `delivery evidence` submission.
- **Statistics** — Added statistics for the connector messages. Supported formats: `csv`, `json`, `xlsx`.
- **Search** — Filter messages by `business domain`.
- **Message** — Missing security validation for incoming business message containers.
- **Administration** — REST API endpoints to support the administration portal.
- **Authentication enabled** — REST API endpoints require a valid JWT bearer token unless explicitly listed public endpoints.
- ***An admin account is created by default*** — Check the deployment properties for its credentials.
- ***Admin-only endpoints*** — `/api/v1/admin/users/**` requires the caller to hold the `ADMIN` role, in addition to being authenticated.
- ***Public endpoints*** — require no authentication.
- **Message** — Support Connector-to-Connector test message.
- **Orphaned Attachments Cleanup** — Support automatic deletion of `orphaned attachment` files.
- **Unresolved Messages Cleanup** — Support automatic purge of `unresolved messages`: their attachment files are deleted from the storage, then the messages and their attachments are permanently removed.
- - **Resolved Messages Cleanup** — Support automatic deletion of attachment files when a message is `confirmed` or `rejected`.
- **S3 Bucket Auto-Creation** — Support automatic creation of the S3 bucket at startup via `connector.s3.auto-create-bucket` (enabled by default).

#### Fixes
- **Ebms** — Set the correct message description for `ebms:description` for outbound messages.
- **Pmode** — Party roles in a processing mode are now resolved from the definition's `<roles>` and
  `<process>` declarations instead of a fixed value.
- **Stream Management** — Fixed improper stream closure that could lead to resource leaks.
- **Message** — Inbound message payload parsing.
- **Message** — Restore backward compatibility between the 7.x and 4.x/6.x series.
- **Message** — Fix an issue that sometimes prevented the `business content` from being submitted to the backend via `SOAP`.

### Technical
- **Database** — Support Oracle DBMS.
- **Transaction Management** — Replaced **Narayana** with **Atomikos** for JTA transaction management.
- **Spring Boot** — Bump to Spring Boot 4.1.0
- **Open Telemetry** — Support for Open Telemetry.
- **Spring Boot** — Enable Spring Boot Actuator.
- **Web** — Support Cross-Origin Resource Sharing (CORS).

## [7.0.0] - 2026-06-30

### Release Notes

#### Added

- **Business message sending** — Added support for sending business messages.
- **Reception acknowledgment** — Added support for backend confirmation of business message reception.
- **ASiC-S container compatibility** — Generated ASiC-S containers remain fully backward-compatible with the existing connector.
- **Message processing performance** — Improved overall message processing performance.
- **S3 storage support** — Added support for S3-based file storage.
- **REST/JMS backend integration** — Laid the foundation for future REST and JMS backend integration.

### Technical

- **Docker-friendly deployment** — The new connector is designed to run smoothly in containerized environments.
- **Shared JMS broker** — The connector now shares the same JMS broker as the gateway.
- **Dependency Updates** — Bump libraries to their latest versions.
