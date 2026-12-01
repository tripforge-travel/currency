package travel.tripforge.currency.rates;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** Units of each currency per one unit of {@code base}, as of {@code updatedAt}. */
public record RateTable(String base, Map<String, BigDecimal> rates, Instant updatedAt) {
}
