# Development

- [Local development](#local-development)
- [Testing](#testing)
  - [Integration tests](#integration-tests)
- [Known limitations](#known-limitations)
- [Observability](#observability)
- [AI Agents](#ai-agents)
- [Building for production](#building-for-production)
  - [Executing jar file](#executing-jar-file)
- [Building and releasing Docker images](#building-and-releasing-docker-images)
  - [Prerequisites](#prerequisites-for-building)
  - [Locally building and testing image](#locally-building-and-testing-image)
  - [Releasing](#release-a-new-image-version)

## Local development

Project is written in Java and uses Gradle. Clone the project and import it
into your IDE.

### Requirements

- JDK 25 (as configured in `build.gradle` toolchain)
- `exiftool` for metadata extraction and metadata tests
- Running instances of:
  - RabbitMQ
  - Neo4j
- A media library to test scanner behavior
  - You can start with: `src/test/resources/galleries`

Neo4j stores gallery data; RabbitMQ carries scan and thumbnail requests.
JobRunr uses SQLite for scheduled jobs. Metrics export to an OTLP collector is
optional. See `src/main/resources/application.yml` for configuration.

### Set up application properties

Some properties are commonly overridden in IDE run configs:

```yaml
spring.rabbitmq.username: <value>
spring.rabbitmq.password: <value>
neo4j.username: <value>
neo4j.password: <value>

# Point to your local content root
galleries.scanner.content_dirs.root_path: /absolute/path/to/media/library
```

The default `GL_REMEMBER_ME_KEY` is for development only. Set a strong key in
non-development environments.

### Setup development users and seed data

1. (Optional) Generate a BCrypt hash for a custom development password:

```shell
./scripts/encrypt_password.sh <plain_password>
```

> If Python bcrypt is missing, install it first:

```shell
pip3 install bcrypt
```

> Put the generated hash into `scripts/dev_data_reset.cypher`.

2. Create `scripts/.env` from `scripts/template.env` and adjust values:

```shell
cp scripts/template.env scripts/.env
```

Example:
```dotenv
NEO4J_HOST=host.docker.internal
NEO4J_PORT=7687
NEO4J_USERNAME=neo4j
NEO4J_PASSWORD=<your_dev_password>
NEO4J_DATABASE=neo4j

DEV_SCAN_DIRS='
Wallpapers
galleries/custom/path
'
```

3. Run the reset script (drops existing data and reseeds):

```shell
./scripts/dev_data_reset.sh
```

Optional dry-run to inspect generated Cypher first:

```shell
./scripts/dev_data_reset.sh --dry-run
```

The default seed user in `scripts/dev_data_reset.cypher` is `dev`.

## Testing

Unit tests live in `src/test/java`; integration tests live in
`src/integrationTest/java`. Some metadata tests require `exiftool`.

Run tests from terminal:

```shell
./gradlew test
./gradlew integrationTest
```

Run a single unit test class with:

```shell
./gradlew test --tests \
  'me.giobyte8.galleries.scanner.services.FingerprintServiceTests'
```

If the JDK in `mise.toml` is installed but not active, run a task with
`mise exec -- ./gradlew <task>`.

From IntelliJ, run `testing.suites.test` and
`testing.suites.integrationTest` from `build.gradle`.

### Integration tests

Integration tests use Testcontainers (Neo4j + RabbitMQ) and require a running
Docker daemon; they are not included in `check` by default. Test base classes
`Neo4jTest` and `BaseIntegrationTest` delete all nodes after each test; their
connections must point to the isolated test container, not a development or
production database.

## Known limitations

- Directory creation has a path-validation TODO in `DirectoriesController`.
- Some graph queries use deep traversals that may be costly on large galleries.

## Observability

The API dashboard is in `observability/grafana/api.json`. Import it into
Grafana with **Dashboards > New > Import**, select the Prometheus datasource
used by the OpenTelemetry Collector, and save. The dashboard shows API latency, media query timings, result totals,
Neo4j query/result timing, and connection wait/use times.
Trace export is disabled; the current setup exports metrics only.

## AI Agents

### Neo4j MCP

The Neo4j MCP is configured read-only in `.github/mcp.json`. To access the dev
database, set the password in the agent's environment.

For copilot cli:
```shell
# Make sure `.env` file contains the `COPILOT_MCP_NEO4J_PASSWORD` variable.
#  Notice: `set -a` indicates all variables assigned in this shell will be
#          exported to the environment.

set -a; source .env; set +a
copilot
```

## Building for production

Update the `version` field in `build.gradle` and build the boot jar:

```shell
./gradlew bootJar
```

The jar is generated under `build/libs`.

### Executing jar file

Create a `.yml` file with environment-specific values (using
`src/main/resources/application.yml` as reference), then run:

```shell
java -jar build/libs/galleries-<version>.jar --spring.config.location=file:///<path_to_your_yml>
```

## Building and releasing Docker images

Multi-arch Docker images are released per service version.

### Prerequisites for building

#### 1. Dedicated builder with support for multiple architectures

Docker `buildx` lets you use dedicated builders for multi-arch images.

```shell
docker buildx create --name hservices --use

# Other useful commands:
docker buildx ls
docker buildx use hservices
docker context ls
```

#### 2. Login to Docker registry to push images

```shell
docker login
```

### Locally building and testing image
In some scenarios you may want to build and test the Docker image before
pushing it to a registry.

1. Build image without pushing it to registry:
   ```shell
   cd docker
   ./image_build.bash 0.0.1-testing
   ```
2. By default, the build script runs a smoke check (`image_verify.bash`)
   that starts ephemeral Neo4j and RabbitMQ containers, checks
   `/actuator/health`, and verifies `exiftool` is available.
3. If you only want to build locally, skip the smoke check:
   ```shell
   cd docker
   ./image_build.bash 0.0.1-testing --skip-check
   ```

### Release a new image version

1. Update `version` in `build.gradle`.
2. Ensure you are using the expected builder:

```shell
docker buildx ls
docker buildx use <builder-name>
```

3. Build and push:

```shell
cd docker
./image_build.bash <new_version> --push
```

The release flow builds locally first and runs the same smoke check before
pushing the multi-arch image.
