# Vehicle Management Assistant Design

## Goal

Complete the comprehensive practice project "Vehicle Management Assistant" under an offline-friendly constraint:

- Do not create a new Maven project.
- Do not add dependencies that require network downloads.
- Keep the existing Spring Boot backend as the backend project.
- Make the frontend a separate project under `frontend/`.

The application must integrate these modules into one coherent system:

- License plate recognition.
- Vehicle entry record storage using H2 or MySQL.
- QR code generation.
- Email or SMS notification.
- A separated frontend that calls backend REST APIs.

## Chosen Approach

Use the existing Maven/Spring Boot code as the backend project, but do not create another Maven project and do not add new Maven dependencies.

The separated frontend will be a dependency-free static web project:

- `frontend/index.html`
- `frontend/js/config.js`
- `frontend/js/app.js`

It will call the backend through HTTP, using `http://localhost:8081/api/vehicle` as the default API base.

This is the lowest-risk approach because the current repository already contains working Spring Boot, H2/JPA, ZXing QR code generation, mail support, and Baidu OCR SDK wiring.

## Project Structure

Backend:

- `src/main/java/org/example/VehicleManagementApplication.java`: Spring Boot entry point.
- `src/main/java/org/example/controller`: REST controllers.
- `src/main/java/org/example/service`: business service interfaces.
- `src/main/java/org/example/service/impl`: service implementations.
- `src/main/java/org/example/entity`: JPA entities.
- `src/main/java/org/example/repository`: Spring Data repositories.
- `src/main/java/org/example/dto`: request and response DTOs.
- `src/main/java/org/example/exception`: business and global exception handling.
- `src/main/resources/application.yml`: backend configuration.

Frontend:

- `frontend/index.html`: main UI page.
- `frontend/js/config.js`: API base URL config.
- `frontend/js/app.js`: frontend behavior and API calls.

Generated/runtime data:

- `data/qrcodes`: generated QR code images.
- H2 in-memory database: current active record storage.
- `data/records.json`: legacy data from an older JSON-storage version, not part of the current runtime flow.

## Backend API

The backend exposes REST APIs under `/api/vehicle`:

- `POST /entry`: manual vehicle entry registration.
- `POST /entry/image`: vehicle entry by uploaded image recognition.
- `GET /records`: list all records ordered by entry time descending.
- `GET /recognize/local`: debug endpoint for local image recognition by file path.

All API responses use `Result<T>`:

- `code`: `"200"` for success, `"500"` or custom code for errors.
- `message`: user-facing status message.
- `data`: payload.

## Business Flow

Manual entry:

1. Frontend submits optional `plateNumber` and optional `email`.
2. Backend uses the submitted plate number when present.
3. If no plate number is submitted, backend generates or recognizes a simulated plate number through `PlateRecognitionService`.
4. Backend creates a `VehicleRecord` with a UUID, plate number, current entry time, QR code path, and `ACTIVE` status.
5. Backend generates a QR code using ZXing.
6. Backend saves the record through JPA/H2.
7. If an email is provided, backend attempts to send an email notification with the QR code attached.
8. Email failure is logged but does not fail the vehicle entry.

Image entry:

1. Frontend uploads an image and optional email.
2. Backend validates that the uploaded file exists and has an image content type.
3. Backend sends image bytes to Baidu OCR if the OCR client is configured.
4. If OCR fails or returns an error, backend falls back to simulated plate generation so the demo can continue offline.
5. Backend follows the same QR code, storage, and optional email flow as manual entry.

## Data Storage

Use the current H2/JPA implementation:

- Entity: `VehicleRecord`.
- Table: `vehicle_records`.
- Repository: `VehicleRecordRepository`.

The current configured H2 database is in-memory, so records are reset after backend restart. This is acceptable for a course demo unless persistence across restarts is required. MySQL support exists in dependencies but will not be configured unless explicitly requested later.

## QR Code

QR code generation stays in `QRCodeServiceImpl`.

Each QR code contains:

- Plate number.
- Entry time.
- Record ID.

The generated PNG is saved under `data/qrcodes`.

## Notification

Use email notification, not SMS.

Reason:

- Spring Mail is already present.
- SMS would require a third-party provider and likely new dependencies or network credentials.

Email content includes vehicle entry details and attaches the QR code when the file exists.

## Frontend Design

The frontend remains plain HTML/CSS/JavaScript, with no npm and no build step.

Required user-facing functions:

- Manual vehicle entry form.
- Image upload and preview.
- Submit image for recognition and registration.
- Display latest entry records.
- Basic statistics.

The frontend should not rely on Spring Boot static resource hosting. It should be able to run as an independent static frontend and call the backend API over CORS.

## Error Handling

Backend:

- Business errors throw `BusinessException`.
- `GlobalExceptionHandler` converts exceptions to `Result<?>`.
- Email failure is non-blocking.
- OCR failure falls back to simulated plate generation for demo continuity.

Frontend:

- Shows success and failure messages.
- Handles network/API errors.
- Prevents image submission when no file is selected.

## Implementation Scope

Make targeted updates only:

- Separate and align frontend files under `frontend/`.
- Ensure frontend API config points to backend port `8081`.
- Align README with the actual H2/JPA implementation and separated frontend structure.
- Keep backend modules intact unless a minimal change is required for separation.
- Do not create a new Maven project.
- Do not add dependencies.
- Do not perform network-dependent build commands.

## Verification

Because Maven/network operations are restricted, verification will be limited to:

- Static source review.
- Checking frontend references and API paths.
- Checking backend API mappings and configuration consistency.
- Optional offline command usage only if available and safe.

No claim will be made that Maven build passes unless it is actually run successfully in offline mode.
