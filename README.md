# WPS GeoServer Base Image

Minimal GeoServer base image on Alpine with bundled Jetty and Java 21.

## Usage

```bash
docker run --rm -p 8080:8080 -v geoserver-data:/opt/geoserver_data ghcr.io/wps/geoserver:3.0.3
```

Admin UI: <http://localhost:8080/geoserver/web/>, default login `admin` / `geoserver`.
Change the password before exposing the server.

## Tags

| Tag | Meaning |
|---|---|
| `:{version}` | Latest build of that GeoServer version, e.g. `:3.0.3` |
| `:{version}-{YYYYMMDD}-{n}` | Date-stamped build, e.g. `:3.0.3-20261228-1` |
| `:latest` | Latest build of the most recent supported GeoServer version |

Only the version in [`versions.json`](versions.json) is maintained.

## Runtime environment variables

| Env | Default | Description |
|---|---|---|
| `TZ` | `Europe/Berlin` | Container timezone; any zone works, e.g. `-e TZ=UTC` |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=75` | JVM flags passed to GeoServer, e.g. to limit the heap |
| `GEOSERVER_DATA_DIR` | `/opt/geoserver_data` | GeoServer data directory |

## Extending the image

The image runs as `USER geoserver` with UID 1000. To install packages or write files,
switch to `USER root` and reset it afterwards:

```dockerfile
FROM ghcr.io/wps/geoserver:3.0.3

USER root
RUN apk add --no-cache wget \
 && rm -rf /opt/geoserver_data/workspaces

COPY --chown=geoserver:geoserver workspaces/ /opt/geoserver_data/workspaces/

USER geoserver
```

## Local build and test

```bash
docker build --build-arg GEOSERVER_VERSION=3.0.3 -t geoserver-local .

./integration-tests/mvnw -f integration-tests/pom.xml verify \
  -Dgeoserver.image=geoserver-local \
  -Dgeoserver.version=3.0.3
```

| Build ARG | Default | Description |
|---|---|---|
| `GEOSERVER_VERSION` | *required, no default* | GeoServer version to download |
| `BUILD_IMAGE` | `alpine:3.24@sha256:…` | Build-stage base, e.g. a hardened internal image; must provide `apk` |
| `BASE_IMAGE` | `eclipse-temurin:21-jre-alpine@sha256:…` | Runtime base, e.g. a hardened internal image; must be Alpine/musl-compatible and include Java |

## Security

Each build is scanned with [Trivy](https://github.com/aquasecurity/trivy).
CVEs in GeoServer's own JARs are only resolved by GeoServer upgrades, not by switching the base image.

To report a vulnerability, see [SECURITY.md](SECURITY.md).
