package de.wps.geoserver;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class GeoserverBaseImageIntegrationTest {

    private static final String DEFAULT_IMAGE = "ghcr.io/wps/geoserver:latest";

    @Container
    static GenericContainer<?> geoserver = new GenericContainer<>(
            DockerImageName.parse(System.getProperty("geoserver.image", DEFAULT_IMAGE)))
            .withExposedPorts(8080)
            .waitingFor(Wait.forHttp("/geoserver/ows?service=WMS&version=1.3.0&request=GetCapabilities")
                    .forPort(8080)
                    .withStartupTimeout(Duration.ofMinutes(2)));

    private static GeoserverHttpClient client;

    @BeforeAll
    static void setUp() {
        client = new GeoserverHttpClient("http://" + geoserver.getHost() + ":" + geoserver.getMappedPort(8080));
        var authCheck = client.get("/geoserver/rest/about/version.json");
        assertThat(authCheck.statusCode())
                .as("GeoServer-Authentifizierung fehlgeschlagen (HTTP %d) — "
                        + "GeoServer 3.x erzwingt beim ersten Start ggf. eine Passwortänderung; "
                        + "default credentials admin:geoserver gelten dann nicht mehr", authCheck.statusCode())
                .isEqualTo(200);
    }

    @Test
    void webUi_isReachable() {
        var response = client.get("/geoserver/web/");

        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.body()).contains("GeoServer");
    }

    @Test
    void restVersionEndpoint_returnsExpectedVersion() {
        // arrange
        String expectedVersion = System.getProperty("geoserver.version");
        assertThat(expectedVersion)
                .as("System-Property geoserver.version muss gesetzt sein (z.B. -Dgeoserver.version=3.0.1)")
                .isNotNull().isNotEmpty();

        // act
        var response = client.get("/geoserver/rest/about/version.json");

        // assert
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.body()).contains(expectedVersion);
    }

    @Test
    void wmsGetCapabilities_respondsSuccessfully() {
        var response = client.get("/geoserver/ows?service=WMS&version=1.3.0&request=GetCapabilities");

        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.body()).containsAnyOf("WMS_Capabilities", "WMT_MS_Capabilities");
    }

    @Test
    void wfsGetCapabilities_respondsSuccessfully() {
        var response = client.get("/geoserver/ows?service=WFS&version=2.0.0&request=GetCapabilities");

        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.body()).contains("WFS_Capabilities");
    }

    @Test
    void wmsGetMap_rendersGeoTiffAsJpeg() throws IOException {
        assertRendersMap("sf:sfdem", "EPSG:26713", "589980,4913700,609000,4928010", "image/jpeg");
    }

    @Test
    void wmsGetMap_rendersLabeledVectorLayerAsPng() throws IOException {
        assertRendersMap("topp:states", "EPSG:4326", "-125,24,-66,50", "image/png");
    }

    @Test
    void container_runsAsNonRootUser1000() throws IOException, InterruptedException {
        var result = geoserver.execInContainer("id", "-u");

        assertThat(result.getExitCode()).isZero();
        assertThat(result.getStdout().trim()).isEqualTo("1000");
    }

    private static void assertRendersMap(String layer, String srs, String bbox, String format) throws IOException {
        var response = client.getBytes("/geoserver/ows?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap&STYLES="
                + "&LAYERS=" + layer + "&SRS=" + srs + "&BBOX=" + bbox
                + "&WIDTH=256&HEIGHT=256&FORMAT=" + format);

        assertThat(response.headers().firstValue("Content-Type").orElse(""))
                .as(new String(response.body(), StandardCharsets.UTF_8))
                .startsWith(format);
        BufferedImage map = ImageIO.read(new ByteArrayInputStream(response.body()));
        assertThat(map).isNotNull();
        assertThat(Arrays.stream(map.getRGB(0, 0, 256, 256, null, 0, 256)).distinct().count())
                .as("Karte ist leer")
                .isGreaterThan(1);
    }
}
