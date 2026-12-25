package guru.springframework.spring6gateway.config;

import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.OAuthFlow;
import io.swagger.v3.oas.annotations.security.OAuthFlows;
import io.swagger.v3.oas.annotations.security.OAuthScope;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.servers.Server;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springdoc.core.utils.Constants.DEFAULT_API_DOCS_URL;

@OpenAPIDefinition(info = @Info(title = "will be replaced with configured values", description = "Gateway API",
        version = "will be replaced with configured values",
        license = @License(name = "Apache 2.0", url = "https://www.apache.org/licenses/LICENSE-2.0")))
@SecurityScheme(name = OpenApiConfiguration.SECURITY_SCHEME_NAME, type = SecuritySchemeType.OAUTH2,
        bearerFormat = "JWT", scheme = "bearer",
        flows = @OAuthFlows(clientCredentials = @OAuthFlow(authorizationUrl = "will be replaced with configured values",
                tokenUrl = "will be replaced with configured values",
                refreshUrl = "will be replaced with configured values",
                scopes = { @OAuthScope(name = "message.read"), @OAuthScope(name = "message.write") })))
@Configuration
@Slf4j
public class OpenApiConfiguration {

    private final BuildProperties buildProperties;

    private final RestClient restClient;

    @Value("${security.authorization-url-for-openapi}")
    private String authorizationUrl;

    @Value("${security.token-url-for-openapi}")
    private String tokenUrl;

    @Value("${security.refresh-url-for-openapi}")
    private String refreshUrl;

    @Value("${security.mvc-health-url}")
    private String mvcUrl;

    @Value("${security.auth-server-health-url}")
    private String authServerUrl;

    @Value("${security.reactiveMongo-health-url}")
    private String reactiveMongoUrl;

    @Value("${security.reactive-health-url}")
    private String reactiveUrl;

    @Value("${security.dataRest-health-url}")
    private String dataRestUrl;

    @Value("${springdoc.api-docs.path:#{null}}")
    public String apiDocsPath;

    /**
     * External server URL written into the generated OpenAPI documents. When empty, the
     * runtime server URL is used.
     */
    @Value("${openapi.server-url:}")
    private String openApiServerUrl;

    public static final String SECURITY_SCHEME_NAME = "Bearer Authentication";

    public OpenApiConfiguration(BuildProperties buildProperties) {
        this.buildProperties = buildProperties;
        this.restClient = createRestClient();
    }

    @PostConstruct
    public void init() {
        if (apiDocsPath == null || apiDocsPath.trim().isEmpty()) {
            apiDocsPath = DEFAULT_API_DOCS_URL;
        }
    }

    @Bean
    public GlobalOpenApiCustomizer openApiServerCustomizer() {
        return openApi -> {
            if (StringUtils.hasText(openApiServerUrl)) {
                openApi.setServers(List.of(new Server().url(openApiServerUrl)));
            }
        };
    }

    @Bean
    public OpenApiCustomizer customGlobalHeaderOpenApiCustomizer() {
        log.info("### authorizationUrl: {}", authorizationUrl);
        log.info("### tokenUrl: {}", tokenUrl);
        log.info("### refreshUrl: {}", refreshUrl);

        log.info("### apiDocsPath: {}", apiDocsPath);

        log.info("### mvcUrl: {}", mvcUrl);
        log.info("### authServerUrl: {}", authServerUrl);
        log.info("### reactiveMongoUrl: {}", reactiveMongoUrl);
        log.info("### reactiveUrl: {}", reactiveUrl);
        log.info("### dataRestUrl: {}", dataRestUrl);

        return openApi -> {
            io.swagger.v3.oas.models.info.Info info = openApi.getInfo();
            info.setTitle(buildProperties.getName());
            info.setVersion(buildProperties.getVersion());
            updateOauth2Urls(openApi);
        };
    }

    @Bean
    public GroupedOpenApi mvcRestApi(
            @Qualifier("customGlobalHeaderOpenApiCustomizer") OpenApiCustomizer customGlobalHeaderOpenApiCustomizer) {
        return groupedOpenApi(new GroupedApiSpec("spring-6-rest-mvc", "Spring 6 Rest MVC Rest-API", "/api/v1", mvcUrl,
                "Rest MVC", "/api", true), customGlobalHeaderOpenApiCustomizer);
    }

    @Bean
    public GroupedOpenApi reactiveRestApi(
            @Qualifier("customGlobalHeaderOpenApiCustomizer") OpenApiCustomizer customGlobalHeaderOpenApiCustomizer) {
        return groupedOpenApi(new GroupedApiSpec("spring-6-reactive", "Spring 6 Reactive Rest-API", "/api/v2",
                reactiveUrl, "Rest Reactive", "/api", true), customGlobalHeaderOpenApiCustomizer);
    }

    @Bean
    public GroupedOpenApi reactiveMongoRestApi(
            @Qualifier("customGlobalHeaderOpenApiCustomizer") OpenApiCustomizer customGlobalHeaderOpenApiCustomizer) {
        return groupedOpenApi(new GroupedApiSpec("spring-6-reactive-mongo", "Spring 6 Reactive Mongo Rest-API",
                "/api/v3", reactiveMongoUrl, "Rest Reactive Mongo", "/api", true), customGlobalHeaderOpenApiCustomizer);
    }

    @Bean
    public GroupedOpenApi dataRestMongoRestApi(
            @Qualifier("customGlobalHeaderOpenApiCustomizer") OpenApiCustomizer customGlobalHeaderOpenApiCustomizer) {
        return groupedOpenApi(new GroupedApiSpec("spring-6-data-rest", "Spring 6 Data Rest Rest-API", "/api/v4",
                dataRestUrl, "Rest Data-Rest", "/api", true), customGlobalHeaderOpenApiCustomizer);
    }

    @Bean
    public GroupedOpenApi authRestApi(
            @Qualifier("customGlobalHeaderOpenApiCustomizer") OpenApiCustomizer customGlobalHeaderOpenApiCustomizer) {
        return groupedOpenApi(new GroupedApiSpec("spring-6-auth-server", "Spring 6 Auth Server Rest-API", "/oauth2/v3",
                authServerUrl, "Rest Auth Server", "/oauth2", false), customGlobalHeaderOpenApiCustomizer);
    }

    private GroupedOpenApi groupedOpenApi(GroupedApiSpec spec, OpenApiCustomizer customGlobalHeaderOpenApiCustomizer) {
        return GroupedOpenApi.builder()
            .group(spec.group())
            .addOpenApiCustomizer(customGlobalHeaderOpenApiCustomizer)
            .displayName(spec.displayName())
            .pathsToMatch(spec.pathPrefix() + apiDocsPath)
            .addOpenApiCustomizer(openApi -> {
                try {
                    String content = readExternalOpenApiContent(spec.upstreamUrl() + apiDocsPath);
                    setOpenApiServer(openApi, spec.serverDescription(), content);
                    correctActuatorPath(openApi, spec.actuatorPrefix());
                    if (spec.rewriteOauth2Urls()) {
                        updateOauth2Urls(openApi);
                    }
                }
                catch (Exception ex) {
                    throw new RuntimeException("Failed to load OpenAPI definition.", ex);
                }
            })
            .build();
    }

    private record GroupedApiSpec(String group, String displayName, String pathPrefix, String upstreamUrl,
            String serverDescription, String actuatorPrefix, boolean rewriteOauth2Urls) {
    }

    private void correctActuatorPath(OpenAPI openApi, String pathPrefix) {
        Paths updatedPaths = new Paths();
        boolean actuatorPathFound = false;

        for (Map.Entry<String, PathItem> entry : openApi.getPaths().entrySet()) {
            String path = entry.getKey();
            PathItem pathItem = entry.getValue();

            if (path.startsWith("/actuator")) {
                String newPath = pathPrefix + path;
                updatedPaths.addPathItem(newPath, pathItem);
                actuatorPathFound = true;
            }
            else {
                updatedPaths.addPathItem(path, pathItem);
            }
        }
        if (actuatorPathFound) {
            openApi.setPaths(updatedPaths);
            log.info("Actuator paths updated with prefix {}", pathPrefix);
        }
        else {
            log.info("No Actuator paths found, paths remain unchanged");
        }
    }

    private void setOpenApiServer(OpenAPI openApi, String description, String content) {
        OpenAPI externalOpenApi = Json.mapper().readValue(content, OpenAPI.class);

        // Set the correct server URL (configured external URL wins over the runtime port)
        if (externalOpenApi.getServers() != null) {
            externalOpenApi.getServers().clear();
        }
        String serverUrl = resolveServerUrl(openApi);
        if (StringUtils.hasText(serverUrl)) {
            Server server = new Server().url(serverUrl).description(description);
            log.info("Setting openapi server for rest service {}: {}", description, server);
            externalOpenApi.addServersItem(server);
        }
        log.info("set openapi server for rest service done");

        openApi.getPaths().putAll(externalOpenApi.getPaths());
        if (externalOpenApi.getComponents() != null) {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            if (externalOpenApi.getComponents().getSecuritySchemes() != null) {
                openApi.getComponents().setSecuritySchemes(externalOpenApi.getComponents().getSecuritySchemes());
            }
            if (externalOpenApi.getComponents().getSchemas() != null) {
                if (openApi.getComponents().getSchemas() == null) {
                    openApi.getComponents().setSchemas(new HashMap<>());
                }
                openApi.getComponents().getSchemas().putAll(externalOpenApi.getComponents().getSchemas());
            }
        }
        // Transfer global security requirements
        if (externalOpenApi.getSecurity() != null) {
            openApi.setSecurity(externalOpenApi.getSecurity());
        }

        openApi.setServers(externalOpenApi.getServers());
    }

    private String resolveServerUrl(OpenAPI openApi) {
        if (StringUtils.hasText(openApiServerUrl)) {
            return openApiServerUrl;
        }
        if (openApi.getServers() != null && !openApi.getServers().isEmpty()) {
            return openApi.getServers().getFirst().getUrl();
        }
        return null;
    }

    private String readExternalOpenApiContent(String externalUrl) {
        log.info("Reading openapi definition from rest service: {}", externalUrl);
        String content = restClient.get().uri(URI.create(externalUrl)).retrieve().body(String.class);
        if (content == null) {
            throw new IllegalStateException("No OpenAPI definition returned from " + externalUrl);
        }
        log.info("Reading openapi definition from rest service done");
        return content;
    }

    private void updateOauth2Urls(OpenAPI openApi) {
        openApi.getComponents()
            .getSecuritySchemes()
            .values()
            .stream()
            .filter(scheme -> scheme.getType() == io.swagger.v3.oas.models.security.SecurityScheme.Type.OAUTH2)
            .forEach(scheme -> {
                io.swagger.v3.oas.models.security.OAuthFlows flows = scheme.getFlows();
                if (flows.getClientCredentials() != null) {
                    flows.getClientCredentials()
                        .tokenUrl(tokenUrl)
                        .authorizationUrl(authorizationUrl)
                        .refreshUrl(refreshUrl);
                }
            });
    }

    private static RestClient createRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(requestFactory).build();
    }

}
