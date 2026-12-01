package travel.tripforge.currency.rates;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

/**
 * The fixed rate table (test environments): units of each currency per one unit of {@code base}.
 *
 * @param refreshInterval how often the table is written to the rate store
 */
@ConfigurationProperties("currency")
public record RateProperties(
        @DefaultValue("USD") String base,
        Map<String, BigDecimal> rates,
        @DefaultValue("PT10M") Duration refreshInterval) {

    public RateProperties {
        rates = rates == null ? Map.of() : Map.copyOf(rates);
    }
}
