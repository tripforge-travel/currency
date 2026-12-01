package travel.tripforge.currency.rates;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateServiceTest {

    private static final Instant NOW = Instant.parse("2027-03-01T10:00:00Z");
    private static final RateTable TABLE = new RateTable("USD", Map.of(
            "USD", BigDecimal.ONE,
            "EUR", new BigDecimal("0.92"),
            "GBP", new BigDecimal("0.79"),
            "JPY", new BigDecimal("150.20")), NOW);

    private final RateStore store = mock(RateStore.class);
    private RateRefresher refresher;
    private RateService service;

    @BeforeEach
    void setUp() {
        RateProperties props = new RateProperties("USD", Map.of("EUR", new BigDecimal("0.92")), Duration.ofMinutes(10));
        refresher = new RateRefresher(props, store, Clock.fixed(NOW, ZoneOffset.UTC));
        service = new RateService(store, refresher);
        when(store.load()).thenReturn(Optional.of(TABLE));
    }

    @Test
    void ratesForTheTableBase() {
        RateService.Rates rates = service.rates("usd");

        assertThat(rates.base()).isEqualTo("USD");
        assertThat(rates.rates().get("EUR")).isEqualByComparingTo("0.92");
        assertThat(rates.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void crossRatesForAnotherBase() {
        RateService.Rates rates = service.rates("GBP");

        assertThat(rates.rates().get("GBP")).isEqualByComparingTo("1");
        assertThat(rates.rates().get("USD")).isEqualByComparingTo("1.265823");
        assertThat(rates.rates().get("EUR")).isEqualByComparingTo("1.164557");
    }

    @Test
    void convertsManyAmountsIntoTheTargetCurrency() {
        RateService.Conversions result = service.convertAll("EUR", List.of(
                new RateService.Amount("USD", new BigDecimal("100.00")),
                new RateService.Amount("GBP", new BigDecimal("79.00"))));

        assertThat(result.to()).isEqualTo("EUR");
        assertThat(result.results()).extracting(RateService.Conversion::converted)
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(new BigDecimal("92.00"), new BigDecimal("92.00"));
        assertThat(result.ratesUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void roundsToTheTargetCurrencyMinorUnit() {
        RateService.Conversions result = service.convertAll("JPY",
                List.of(new RateService.Amount("USD", new BigDecimal("10.555"))));

        assertThat(result.results().get(0).converted()).isEqualTo(new BigDecimal("1585"));
    }

    @Test
    void unknownCurrencyIsRejected() {
        assertThatThrownBy(() -> service.rates("XYZ")).isInstanceOf(RateService.UnknownCurrency.class);
        assertThatThrownBy(() -> service.convertAll("EUR", List.of(new RateService.Amount("ABC", BigDecimal.ONE))))
                .isInstanceOf(RateService.UnknownCurrency.class);
        assertThatThrownBy(() -> service.rates("EURO")).isInstanceOf(RateService.UnknownCurrency.class);
    }

    @Test
    void loadsTheFixedTableWhenTheStoreIsEmpty() {
        when(store.load()).thenReturn(Optional.empty());

        RateService.Rates rates = service.rates("USD");

        assertThat(rates.rates()).containsOnlyKeys("USD", "EUR");
        verify(store).save(any(RateTable.class));
    }

    @Test
    void doesNotRefreshWhenTheStoreHasRates() {
        service.rates("USD");

        verify(store, never()).save(any());
    }
}
