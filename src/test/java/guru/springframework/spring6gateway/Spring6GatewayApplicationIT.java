package guru.springframework.spring6gateway;

import guru.springframework.spring6gateway.test.config.ComposeTestSupport;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.ContainerState;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

@Testcontainers
class Spring6GatewayApplicationIT {

    @Container
    static final ComposeContainer COMPOSE_CONTAINER = ComposeTestSupport
        .composeContainer(Spring6GatewayApplicationIT.class, ComposeTestSupport.APP_PROFILE,
                ComposeTestSupport.OBSERVABILITY_PROFILE, ComposeTestSupport.BUSYBOX_PROFILE)
        .withExposedService(ComposeTestSupport.AUTH_SERVER_SERVICE, ComposeTestSupport.AUTH_SERVER_PORT,
                Wait.forHttp("/actuator/health/readiness")
                    .forPort(ComposeTestSupport.AUTH_SERVER_PORT)
                    .forStatusCode(200)
                    .withStartupTimeout(Duration.ofMinutes(6)))
        .withExposedService(ComposeTestSupport.OTEL_COLLECTOR_SERVICE, ComposeTestSupport.OTEL_COLLECTOR_HTTP_PORT,
                Wait.forListeningPort().withStartupTimeout(Duration.ofMinutes(6)))
        .waitingFor(ComposeTestSupport.BUSYBOX_SERVICE, Wait.forHealthcheck().withStartupTimeout(Duration.ofMinutes(6)))
        .withStartupTimeout(Duration.ofMinutes(6));

    private static final List<String> APP_SERVICES = List.of(ComposeTestSupport.MYSQL_SERVICE,
            ComposeTestSupport.KAFKA_SERVICE, ComposeTestSupport.MONGO_SERVICE, ComposeTestSupport.AUTH_SERVER_SERVICE,
            ComposeTestSupport.REST_MVC_SERVICE, ComposeTestSupport.COLD_MICRO_SERVICE,
            ComposeTestSupport.COOL_MICRO_SERVICE, ComposeTestSupport.ICECOLD_MICRO_SERVICE,
            ComposeTestSupport.REACTIVE_MONGO_SERVICE, ComposeTestSupport.REACTIVE_SERVICE,
            ComposeTestSupport.DATA_REST_SERVICE, ComposeTestSupport.BUSYBOX_SERVICE);

    private static final List<String> OBSERVABILITY_SERVICES = List.of(ComposeTestSupport.OTEL_COLLECTOR_SERVICE,
            ComposeTestSupport.ELASTICSEARCH_SERVICE, ComposeTestSupport.KIBANA_SERVICE,
            ComposeTestSupport.APM_SERVER_SERVICE);

    @Test
    void startsAppAndObservabilityProfiles() {
        List<String> allServices = new ArrayList<>();
        allServices.addAll(APP_SERVICES);
        allServices.addAll(OBSERVABILITY_SERVICES);
        allServices.forEach(Spring6GatewayApplicationIT::assertServiceRunning);
    }

    private static void assertServiceRunning(String serviceName) {
        ContainerState container = COMPOSE_CONTAINER.getContainerByServiceName(serviceName)
            .orElseGet(() -> fail("Compose service not started: " + serviceName));
        assertTrue(container.isRunning(), "Compose service is not running: " + serviceName);
    }

}
