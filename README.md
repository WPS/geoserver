# WPS GeoServer Base Image

Minimal GeoServer base image on Alpine with bundled Jetty and Java 21.

## Usage

```bash
docker run --rm -p 8080:8080 -v geoserver-data:/opt/geoserver_data ghcr.io/wps/geoserver:latest
```

Admin UI: <http://localhost:8080/geoserver/web/>, default login `admin` / `geoserver`.
Change the password before exposing the server.

Published for `linux/amd64` only.

## Tags

| Tag | Meaning |
|---|---|
| `:{version}` | Latest build of that GeoServer version, e.g. `:3.0.3` |
| `:{version}-{YYYYMMDD}-{build}` | One specific build, e.g. `:3.0.3-20261229-207` |
| `:latest` | Latest build of the maintained version, see [Dockerfile](Dockerfile) |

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
FROM ghcr.io/wps/geoserver:{version}

USER root
RUN apk add --no-cache wget \
 && rm -rf /opt/geoserver_data/workspaces

COPY --chown=geoserver:geoserver workspaces/ /opt/geoserver_data/workspaces/

USER geoserver
```

An existing volume hides files added to `/opt/geoserver_data` in the image.

## Local build and test

Requires Docker and JDK 21 or newer.

```bash
docker build -t geoserver-local .

./integration-tests/mvnw -f integration-tests/pom.xml verify \
  -Dgeoserver.image=geoserver-local \
  -Dgeoserver.version={version}
```

| Build ARG | Description |
|---|---|
| `GEOSERVER_VERSION` | GeoServer version to download, defaults to the maintained version |
| `BUILD_IMAGE` | Build-stage base, e.g. a hardened internal image; must provide `apk` |
| `BASE_IMAGE` | Runtime base, e.g. a hardened internal image; must be Alpine-based and include Java 21 |

## Security

See [SECURITY.md](SECURITY.md) for supported versions, scope and how to report a vulnerability.

## Contributing

Issues and pull requests are welcome. Design decisions are documented in German in
[docs/architecture/decision](docs/architecture/decision).

## License

This repository is licensed under [GPL-3.0](LICENSE). The image contains GeoServer and other software
under their own licenses. This is not an official GeoServer project.
