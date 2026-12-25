package guru.springframework.spring6gateway.config;

import io.opentelemetry.api.OpenTelemetry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenTelemetryAppenderInitializerTest {

    @Test
    void skipsInstallationWhenNoOpenTelemetryIsAvailable() {
        ObjectProvider<OpenTelemetry> provider = mockProvider(null);

        OpenTelemetryAppenderInitializer initializer = new OpenTelemetryAppenderInitializer(provider);

        assertThatNoException().isThrownBy(initializer::afterPropertiesSet);
    }

    @Test
    void installsOpenTelemetryWhenAvailable() {
        ObjectProvider<OpenTelemetry> provider = mockProvider(OpenTelemetry.noop());

        OpenTelemetryAppenderInitializer initializer = new OpenTelemetryAppenderInitializer(provider);

        assertThatNoException().isThrownBy(initializer::afterPropertiesSet);
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<OpenTelemetry> mockProvider(OpenTelemetry openTelemetry) {
        ObjectProvider<OpenTelemetry> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(openTelemetry);
        return provider;
    }

}
