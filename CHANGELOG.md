# Changelog

All notable changes to this project will be documented in this file.

## [7.2.0-SNAPSHOT] - [0000-00-00]

### Release Notes

#### Added
- **JMS queues** — List the pending and dead-letter messages of each JMS queue, and their details.
- **DLQ** — Replay or delete the messages of a dead-letter queue (`ADMIN` only).
- **Transport steps** — Expose a `retryable` flag and retry a step with `POST /api/admin/transport-steps/{identifier}/retry`.
- **Transport steps** — A backend can list its pending steps (`GET /api/v1/transport-steps/pending`) and acknowledge one (`POST /api/v1/transport-steps/{identifier}/acknowledge`).
- **Link partners** — Add `submission-method` (`SOAP` by default), returned as `submissionMethod` by the REST API.

#### Changes
- **Attachments** — A backend can download an attachment of its own messages with its API key (`GET /api/v1/attachments/{identifier}/download`).
- **Evidences** — The evidence download moved from `/api/v1/admin/evidences/{uuid}/download` to `GET /api/v1/evidences/{uuid}/download`: an administrator (JWT) or a backend (API key) can use it, a backend only for its own messages.

#### Fixes
- **Test message** — Store the C2C test message, recognise it by its service and action, and always trigger its `DELIVERY` evidence.
- **Inbound messages** — Reject a business message without `SUBMISSION_ACCEPTANCE` evidence.
- **Inbound messages** — Retry, instead of rejecting, a message hit by a storage failure or a signature validation configuration error.
- **Inbound messages** — Remove the files already uploaded when a container could not be saved entirely.
- **JMS queues** — Fix the count of dead-letter messages in the queue statistics.
- **Authentication** — A disabled user can no longer use or refresh its token, and its refresh tokens are revoked.
- **Authentication** — Changing a password revokes the user's refresh tokens.
- **Authentication** — Reusing a replaced refresh token revokes all the user's tokens (grace period: `connector.auth.security.jwt.refresh-token.reuse-grace`, `10s`).
- **Authentication** — A failed login always answers `Invalid username or password`.
- **Authentication** — A token of a deleted user gets `401` instead of `500`.
- **Authentication** — A user who must change its password can only change it, log out and read its profile; the rest gets `403`.
- **Administrator** — No default password anymore: `connector.admin.password` comes from `ADMIN_PASSWORD`, or a random one is logged once.
- **User administration** — The last enabled administrator can no longer be deleted, disabled or stripped of `ADMIN` (`409`).
- **Access control** — `/api/v1/admin/**` is restricted to `ADMIN`, except message statistics, reports and business domains.
- **Access control** — The backend endpoints require the link partner's API key in `X-Api-Key` (SHA-256 hash in `connector.link.backend[n].link-partners[m].properties.api-key-sha256[k]`); the reference data accept a key or a JWT.
- **CORS** — No origin is allowed by default: set `connector.cors.allowed-origins`.
- **Configuration API** — The evidence and business domain configuration views no longer return passwords.
- **Evidences** — Hand the backend the message's own `backendMessageId` and `ebmsMessageId`, as in 6.x.
- **Backend messages** — Hand the trust tokens to the backend as `tokenPDF` and `tokenXML`, as in 6.x.
- **Backend messages** — A message acknowledged by a backend is now `DELIVERED`, not `SUBMITTED`, and is never moved back by a late acknowledgement.
- **Downloads** — Build a well-formed `Content-Disposition` and serve an unknown content type as `application/octet-stream`.
- **Statistics** — The CSV export no longer lets a cell run as a spreadsheet formula.
- **Logging** — Line breaks in client values can no longer forge log lines.
- **Error responses** — Do not return internal exception messages to the client; the cause is only logged.
- **Error responses** — A SOAP submission without details, with a missing part or an unusable file name gets a clear failure answer, and leaves no file in the storage.
- **Containers** — Bound the ASiC-S extraction (`connector.container.zip.*`) and refuse absolute or `..` entry names.
- **Containers** — Refuse an outbound container with duplicate (case-insensitive), unsafe or missing files, and keep the business document's own content type.
- **Containers** — Reject a received container with a file name that is too long, has a control character or is duplicated, instead of retrying it.
- **Link partners** — A disabled backend can no longer submit through SOAP.
- **Outbound messages** — Send the `SUBMISSION_REJECTION` at the first submission failure, in its own transaction, and never process a rejected message again.
- **Outbound messages** — Upload the container before saving its attachment record, so a failed upload leaves no empty record.
- **Outbound messages** — Accept a message without business document, and a REST message without `aesType`.
- **Transport steps** — Refuse an invalid delivery answer from a backend with a dedicated error.
- **Transport steps** — Only mark as pulled the messages sent through the SOAP `requestMessages` answer.
- **XML parsing** — Parse the validation report and the received trust token with the hardened XML parser.

#### Technical
- **API security** — Protect the Swagger documentation and the Actuator with `Basic` authentication.
- **Swagger documentation** — Fix the display of the success response body.
- **MySQL driver** — Use `com.mysql:mysql-connector-j` 9.7.0; remove any old `mysql-connector-java-*.jar` from `lib/`.
- **Signature validation** — Cache the keystore, truststore and certificate verifier for 10 minutes, and parse the `constraints-xml` policy once.
- **Architecture** — Move the paging and filter models to `application.port.query`.
- **Monitoring** — The Actuator exposes the probes, the storage and database pool health, and the metrics, also as Prometheus (`/actuator/prometheus`), behind `Basic` authentication.
- **Distribution** — A WAR for Apache Tomcat 11 is added to the distribution package, with its configuration and `setenv` scripts.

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
