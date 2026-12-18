# Career Portal Backend

Spring Boot 3 REST API using Java 17, PostgreSQL, Flyway migrations, and
JWT-based authentication. Runtime credentials are read from environment
variables; never commit production credentials.

## Run

The backend loads `backend/.env` when started from the repository root or
from the `backend` directory.
That file is ignored by Git. Fill in the Neon URL, username, and a newly
rotated database password before starting the API. Do not commit or share it.
Use plain `KEY=value` entries without shell-style quotes; Spring loads this
file as Java properties.

```powershell
Set-Location backend
mvn spring-boot:run
```

For local PostgreSQL instead, set `POSTGRES_PASSWORD` in the environment,
start the Compose database with `docker compose up -d postgres`, then set
`DATABASE_PASSWORD` to the same value before running the API.

Tests use the PostgreSQL connection configured by `DATABASE_URL`,
`DATABASE_USERNAME`, and `DATABASE_PASSWORD` in `backend/.env`. They run
database migrations and create test records, so use a disposable Neon branch
or test database rather than a production database.

```powershell
mvn test
```

The API listens on port 8080. File uploads are limited to 5 MB by default and
stored under `FILE_STORAGE_PATH` (default `./data/uploads`).

To store new resume uploads in Cloudinary, set these values in `backend/.env`:

```properties
FILE_STORAGE_PROVIDER=cloudinary
CLOUDINARY_CLOUD_NAME=your_cloud_name
CLOUDINARY_API_KEY=your_api_key
CLOUDINARY_API_SECRET=your_rotated_api_secret
```

Resume files are uploaded as private Cloudinary raw assets; downloads are
proxied through the authenticated API. Existing resumes stored locally remain
readable from the local storage directory and are not moved automatically.

## Email and administrator setup

Email verification and password reset use a one-time code delivered through
SMTP. Configure `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and
`MAIL_FROM` before using those endpoints. Codes expire after 10 minutes and
are rate-limited.

To create the first administrator, set `ADMIN_EMAIL` and `ADMIN_PASSWORD`
(minimum 12 characters) before starting the API. These values are only used to
create the account when that email does not already exist. Keep all credentials
in environment variables or a local secrets manager, never in source control.

Resume files use local disk storage by default. To use AWS S3, set
`FILE_STORAGE_PROVIDER=s3`, `S3_BUCKET`, and `AWS_REGION`; configure AWS
credentials through the standard AWS credential provider chain. Set
`S3_ENDPOINT` only for S3-compatible services such as a local test endpoint.

Set `AI_PROVIDER` to `local`, `ollama`, `openai`, `gemini`, or `anthropic`.
The default `local` provider keeps resume text on the server. Selecting a
hosted provider sends the resume text to that configured provider; set its API
key through the corresponding environment variable.

The API includes candidate profiles, recruiter jobs and applications, resume
upload/versioning/analysis/reporting, job alerts, in-app notifications,
dashboards, and admin user/job moderation endpoints. Email verification,
password reset, and notification email dispatch require SMTP. Firebase push
delivery is not included yet.

## Database

Schema changes are managed with Flyway. Hibernate validates the migrated
schema at startup; it does not modify production tables.

## Docker image

Build and run the backend container with:

```powershell
docker build -t careerportal-backend .
docker run --rm -p 8080:8080 `
 -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/careerportal `
 -e DATABASE_USERNAME=careerportal `
 -e DATABASE_PASSWORD="$env:POSTGRES_PASSWORD" `
 careerportal-backend
```

The database must be reachable at the supplied URL before starting the API.
