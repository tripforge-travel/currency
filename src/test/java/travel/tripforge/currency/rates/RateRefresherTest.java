package travel.tripforge.currency.rates;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.scheduling.annotation.Scheduled;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RateRefresherTest {

    private static final Instant NOW = Instant.parse("2027-03-01T10:00:00Z");

    @Test
    void writesTheFixedTableWithTheBaseAtOne() {
        RateStore store = mock(RateStore.class);
        RateProperties props = new RateProperties("USD", Map.of("EUR", new BigDecimal("0.92")), Duration.ofMinutes(10));

        new RateRefresher(props, store, Clock.fixed(NOW, ZoneOffset.UTC)).scheduledRefresh();

        ArgumentCaptor<RateTable> saved = ArgumentCaptor.forClass(RateTable.class);
        verify(store).save(saved.capture());
        assertThat(saved.getValue().base()).isEqualTo("USD");
        assertThat(saved.getValue().rates()).containsEntry("USD", BigDecimal.ONE).containsKey("EUR");
        assertThat(saved.getValue().updatedAt()).isEqualTo(NOW);
    }

    @Test
    void refreshesEveryTenMinutesByDefault() throws Exception {
        Scheduled scheduled = RateRefresher.class.getMethod("scheduledRefresh").getAnnotation(Scheduled.class);

        assertThat(scheduled.fixedRateString()).isEqualTo("${currency.refresh-interval:PT10M}");
    }

    @Test
    void bindsTheRateTableFromConfiguration() {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(Map.of(
                "currency.base", "USD",
                "currency.rates.EUR", "0.92",
                "currency.rates.JPY", "150.20"));

        RateProperties props = new Binder(source).bind("currency", RateProperties.class).get();

        assertThat(props.rates()).containsOnlyKeys("EUR", "JPY");
        assertThat(props.refreshInterval()).isEqualTo(Duration.ofMinutes(10));
    }
}
