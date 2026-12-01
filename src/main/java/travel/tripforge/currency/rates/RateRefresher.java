package travel.tripforge.currency.rates;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

/**
 * Writes the rate table to the store on start and then every {@code currency.refresh-interval} (10 minutes).
 * In test environments the source is the fixed table in configuration.
 */
@Component
public class RateRefresher {

    private static final Logger log = LoggerFactory.getLogger(RateRefresher.class);

    private final RateProperties properties;
    private final RateStore store;
    private final Clock clock;

    public RateRefresher(RateProperties properties, RateStore store, Clock clock) {
        this.properties = properties;
        this.store = store;
        this.clock = clock;
    }

    @Scheduled(fixedRateString = "${currency.refresh-interval:PT10M}")
    public void scheduledRefresh() {
        refresh();
    }

    public RateTable refresh() {
        Map<String, BigDecimal> rates = new HashMap<>(properties.rates());
        rates.put(properties.base(), BigDecimal.ONE);
        RateTable table = new RateTable(properties.base(), rates, clock.instant());
        store.save(table);
        log.info("Refreshed {} exchange rates (base {})", rates.size(), table.base());
        return table;
    }
}
