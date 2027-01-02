ARG BASE_IMAGE=eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
ARG BUILD_IMAGE=alpine:3.25@sha256:deacde40308b959536d03736c06b3d40e090189155a25fe244ec5c606cf9dc2e

FROM ${BUILD_IMAGE} AS build

# renovate: datasource=github-releases depName=geoserver/geoserver
ARG GEOSERVER_VERSION=3.0.3

RUN apk add --no-cache curl unzip \
 && DOWNLOAD_URL="https://sourceforge.net/projects/geoserver/files/GeoServer/${GEOSERVER_VERSION}/geoserver-${GEOSERVER_VERSION}-bin.zip/download" \
 && curl -fSL -o /tmp/gs.zip "${DOWNLOAD_URL}" \
 && EXPECTED_MD5=$(curl -fsSL "https://sourceforge.net/projects/geoserver/rss?path=/GeoServer/${GEOSERVER_VERSION}" \
      | grep -F "url=\"${DOWNLOAD_URL}\"" \
      | grep -oE 'algo="md5">[0-9a-f]{32}' \
      | grep -oE '[0-9a-f]{32}') \
 && echo "${EXPECTED_MD5}  /tmp/gs.zip" | md5sum -c - \
 && unzip -q /tmp/gs.zip -d /opt/geoserver \
 && mv /opt/geoserver/data_dir /opt/geoserver_data

FROM ${BASE_IMAGE}

LABEL org.opencontainers.image.title="WPS GeoServer Base Image" \
      org.opencontainers.image.description="Minimal GeoServer base image on Alpine with bundled Jetty and Java 21 (musl)" \
      org.opencontainers.image.vendor="WPS" \
      org.opencontainers.image.source="https://github.com/WPS/geoserver"

RUN apk add --no-cache ttf-dejavu fontconfig tini tzdata ca-certificates gcompat

ENV TZ=Europe/Berlin \
    GEOSERVER_HOME=/opt/geoserver \
    GEOSERVER_DATA_DIR=/opt/geoserver_data \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"

RUN addgroup -S -g 1000 geoserver && adduser -S -u 1000 -G geoserver geoserver

COPY --from=build /opt/geoserver /opt/geoserver
COPY --from=build --chown=geoserver:geoserver /opt/geoserver_data /opt/geoserver_data

EXPOSE 8080
WORKDIR /opt/geoserver
ENTRYPOINT ["/sbin/tini", "--"]
USER geoserver
CMD ["/opt/geoserver/bin/startup.sh"]
