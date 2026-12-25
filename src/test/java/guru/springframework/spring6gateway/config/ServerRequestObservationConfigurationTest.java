package guru.springframework.spring6gateway.config;

import guru.springframework.spring6gateway.config.ServerRequestObservationConfiguration.PathServerRequestObservationConvention;
import io.micrometer.common.KeyValue;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.reactive.observation.ServerRequestObservationContext;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ServerRequestObservationConfigurationTest {

    private final PathServerRequestObservationConvention convention = new PathServerRequestObservationConvention(
            "http.server.requests");

    @Test
    void appendsRawPathWhenPathPatternIsMissing() {
        ServerRequestObservationContext context = context(MockServerHttpRequest.get("/beer").build());

        assertThat(convention.getContextualName(context)).isEqualTo("http get /beer");
        assertThat(convention.uri(context)).isEqualTo(KeyValue.of("uri", "/beer"));
    }

    @Test
    void keepsPathPatternWhenAvailable() {
        ServerRequestObservationContext context = context(MockServerHttpRequest.get("/beer/1").build());
        context.setPathPattern("/beer/{id}");

        assertThat(convention.getContextualName(context)).isEqualTo("http get /beer/{id}");
        assertThat(convention.uri(context)).isEqualTo(KeyValue.of("uri", "/beer/{id}"));
    }

    @Test
    void fallsBackToDefaultBehaviourWithoutCarrier() {
        ServerRequestObservationContext context = new ServerRequestObservationContext(null, null, Map.of());

        assertThat(convention.getContextualName(context)).isNull();
        assertThat(convention.uri(context)).isEqualTo(KeyValue.of("uri", "UNKNOWN"));
    }

    private static ServerRequestObservationContext context(MockServerHttpRequest request) {
        return new ServerRequestObservationContext(request, null, Map.of());
    }

}
