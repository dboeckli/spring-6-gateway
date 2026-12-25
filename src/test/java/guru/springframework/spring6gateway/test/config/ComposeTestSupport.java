package guru.springframework.spring6gateway.test.config;

import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.Ports;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.util.TestSocketUtils;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.ContainerState;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

public final class ComposeTestSupport {

    public static final String APP_PROFILE = "app";

    public static final String OBSERVABILITY_PROFILE = "observability";

    public static final String BUSYBOX_PROFILE = "busybox";

    public static final String MYSQL_SERVICE = "mysql";

    public static final int MYSQL_PORT = 3306;

    public static final String KAFKA_SERVICE = "kafka";

    public static final int KAFKA_PORT = 9092;

    public static final String MONGO_SERVICE = "mongo";

    public static final int MONGO_PORT = 27017;

    public static final String AUTH_SERVER_SERVICE = "auth-server";

    public static final int AUTH_SERVER_PORT = 9000;

    public static final String REST_MVC_SERVICE = "rest-mvc";

    public static final int REST_MVC_PORT = 8081;

    public static final String REACTIVE_SERVICE = "reactive";

    public static final int REACTIVE_PORT = 8082;

    public static final String REACTIVE_MONGO_SERVICE = "reactive-mongo";

    public static final int REACTIVE_MONGO_PORT = 8083;

    public static final String DATA_REST_SERVICE = "data-rest";

    public static final int DATA_REST_PORT = 8084;

    public static final String COLD_MICRO_SERVICE = "cold-micro-service";

    public static final String COOL_MICRO_SERVICE = "cool-micro-service";

    public static final String ICECOLD_MICRO_SERVICE = "icecold-micro-service";

    public static final String BUSYBOX_SERVICE = "busybox";

    public static final String OTEL_COLLECTOR_SERVICE = "otel-collector";

    public static final int OTEL_COLLECTOR_HTTP_PORT = 4318;

    public static final String ELASTICSEARCH_SERVICE = "elasticsearch";

    public static final int ELASTICSEARCH_PORT = 9200;

    public static final String KIBANA_SERVICE = "kibana";

    public static final int KIBANA_PORT = 5601;

    public static final String APM_SERVER_SERVICE = "apm-server";

    public static final int APM_SERVER_PORT = 8200;

    private static final String PROJECT_NAME = "spring-6-gateway";

    private static final String AUTH_SERVER_ISSUER_HOST = "host.docker.internal";

    private static final String[] HOST_PORT_ENV_NAMES = { "MYSQL_HOST_PORT", "KAFKA_HOST_PORT", "MONGO_HOST_PORT",
            "AUTH_SERVER_HOST_PORT", "REST_MVC_HOST_PORT", "COLD_MICRO_SERVICE_HOST_PORT",
            "COOL_MICRO_SERVICE_HOST_PORT", "ICECOLD_MICRO_SERVICE_HOST_PORT", "REACTIVE_MONGO_HOST_PORT",
            "REACTIVE_HOST_PORT", "DATA_REST_HOST_PORT", "OTEL_COLLECTOR_GRPC_HOST_PORT",
            "OTEL_COLLECTOR_HTTP_HOST_PORT", "ELASTICSEARCH_HOST_PORT", "KIBANA_HOST_PORT", "APM_SERVER_HOST_PORT" };

    private ComposeTestSupport() {
    }

    public static ComposeContainer composeContainer(Class<?> testClass, String... profiles) {
        ComposeContainer composeContainer = new ComposeContainer(projectName(testClass), new File("compose.yaml"));
        if (profiles.length > 0) {
            composeContainer.withEnv("COMPOSE_PROFILES", String.join(",", profiles));
        }
        Map<String, Integer> hostPorts = reserveHostPorts();
        hostPorts.forEach((name, port) -> composeContainer.withEnv(name, String.valueOf(port)));
        return composeContainer;
    }

    public static String projectName(Class<?> testClass) {
        String className = testClass.getSimpleName().replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        return PROJECT_NAME + "-" + className;
    }

    public static String serviceUrl(ComposeContainer composeContainer, String serviceName, int servicePort) {
        return "http://" + composeContainer.getServiceHost(serviceName, servicePort) + ":"
                + mappedComposeHostPort(composeContainer, serviceName, servicePort);
    }

    public static String authServerIssuerUrl(ComposeContainer composeContainer) {
        return "http://" + AUTH_SERVER_ISSUER_HOST + ":"
                + mappedComposeHostPort(composeContainer, AUTH_SERVER_SERVICE, AUTH_SERVER_PORT);
    }

    public static void registerGatewayProperties(DynamicPropertyRegistry registry, ComposeContainer composeContainer) {
        registry.add("upstream.auth-server-url",
                () -> serviceUrl(composeContainer, AUTH_SERVER_SERVICE, AUTH_SERVER_PORT));
        registry.add("upstream.rest-mvc-url", () -> serviceUrl(composeContainer, REST_MVC_SERVICE, REST_MVC_PORT));
        registry.add("upstream.reactive-url", () -> serviceUrl(composeContainer, REACTIVE_SERVICE, REACTIVE_PORT));
        registry.add("upstream.reactive-mongo-url",
                () -> serviceUrl(composeContainer, REACTIVE_MONGO_SERVICE, REACTIVE_MONGO_PORT));
        registry.add("upstream.data-rest-url", () -> serviceUrl(composeContainer, DATA_REST_SERVICE, DATA_REST_PORT));

        registry.add("security.auth-server-health-url",
                () -> serviceUrl(composeContainer, AUTH_SERVER_SERVICE, AUTH_SERVER_PORT));
        registry.add("security.mvc-health-url", () -> serviceUrl(composeContainer, REST_MVC_SERVICE, REST_MVC_PORT));
        registry.add("security.reactive-health-url",
                () -> serviceUrl(composeContainer, REACTIVE_SERVICE, REACTIVE_PORT));
        registry.add("security.reactiveMongo-health-url",
                () -> serviceUrl(composeContainer, REACTIVE_MONGO_SERVICE, REACTIVE_MONGO_PORT));
        registry.add("security.dataRest-health-url",
                () -> serviceUrl(composeContainer, DATA_REST_SERVICE, DATA_REST_PORT));

        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
                () -> authServerIssuerUrl(composeContainer));
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> serviceUrl(composeContainer, AUTH_SERVER_SERVICE, AUTH_SERVER_PORT) + "/oauth2/jwks");
    }

    private static int mappedComposeHostPort(ComposeContainer composeContainer, String serviceName, int containerPort) {
        ContainerState container = composeContainer.getContainerByServiceName(serviceName)
            .orElseThrow(() -> new IllegalStateException("Compose service not found: " + serviceName));
        Ports.Binding[] bindings = container.getContainerInfo()
            .getNetworkSettings()
            .getPorts()
            .getBindings()
            .get(new ExposedPort(containerPort));
        if (bindings == null || bindings.length == 0 || bindings[0] == null) {
            throw new IllegalStateException(
                    "No host port binding found for service " + serviceName + " port " + containerPort);
        }
        return Integer.parseInt(bindings[0].getHostPortSpec());
    }

    private static Map<String, Integer> reserveHostPorts() {
        Set<Integer> reservedPorts = new HashSet<>();
        Map<String, Integer> hostPorts = new LinkedHashMap<>();
        for (String envName : HOST_PORT_ENV_NAMES) {
            hostPorts.put(envName, findAvailableTcpPort(reservedPorts));
        }
        return hostPorts;
    }

    private static int findAvailableTcpPort(Set<Integer> reservedPorts) {
        int port;
        do {
            port = TestSocketUtils.findAvailableTcpPort();
        }
        while (!reservedPorts.add(port));
        return port;
    }

}
