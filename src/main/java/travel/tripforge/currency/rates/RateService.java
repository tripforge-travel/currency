package travel.tripforge.currency.rates;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/** Rates and conversions from the rate table in the store. */
@Service
public class RateService {

    private static final int RATE_SCALE = 6;

    private final RateStore store;
    private final RateRefresher refresher;
    /**
     * Conversions already worked out, per rate table: searches convert the same fares over and over. The
     * table's {@code updatedAt} is part of the key, so a refreshed table is never answered from an older one.
     */
    private final Map<ConversionKey, Conversion> conversions = new ConcurrentHashMap<>();

    private record ConversionKey(Instant ratesUpdatedAt, String from, String to, BigDecimal amount) {
    }

    public RateService(RateStore store, RateRefresher refresher) {
        this.store = store;
        this.refresher = refresher;
    }

    public static class UnknownCurrency extends RuntimeException {
        public UnknownCurrency(String code) {
            super("Unknown currency " + code);
        }
    }

    public record Rates(String base, Map<String, BigDecimal> rates, Instant updatedAt) {
    }

    public record Conversion(String currency, BigDecimal amount, BigDecimal rate, BigDecimal converted) {
    }

    /** Units of every currency per one unit of {@code base}. */
    public Rates rates(String base) {
        RateTable table = table();
        String b = normalise(base);
        BigDecimal baseRate = rateOf(table, b);
        Map<String, BigDecimal> cross = new TreeMap<>();
        table.rates().forEach((code, rate) -> cross.put(code, divide(rate, baseRate)));
        return new Rates(b, cross, table.updatedAt());
    }

    public record Amount(String currency, BigDecimal amount) {
    }

    public record Conversions(String to, List<Conversion> results, Instant ratesUpdatedAt) {
    }

    /** Converts every amount into {@code to}, all against the same rate table. */
    public Conversions convertAll(String to, List<Amount> amounts) {
        RateTable table = table();
        String target = normalise(to);
        rateOf(table, target);
        List<Conversion> results = amounts.stream()
                .map(a -> {
                    String from = normalise(a.currency());
                    return conversions.computeIfAbsent(new ConversionKey(table.updatedAt(), from, target, a.amount()),
                            k -> convert(table, k.from(), k.to(), k.amount()));
                })
                .toList();
        return new Conversions(target, results, table.updatedAt());
    }

    private Conversion convert(RateTable table, String from, String to, BigDecimal amount) {
        BigDecimal rate = divide(rateOf(table, to), rateOf(table, from));
        BigDecimal converted = amount.multiply(rate).setScale(fractionDigits(to), RoundingMode.HALF_UP);
        return new Conversion(from, amount, rate, converted);
    }

    private RateTable table() {
        return store.load().orElseGet(refresher::refresh);
    }

    private static BigDecimal rateOf(RateTable table, String code) {
        BigDecimal rate = table.rates().get(code);
        if (rate == null) {
            throw new UnknownCurrency(code);
        }
        return rate;
    }

    private static BigDecimal divide(BigDecimal a, BigDecimal b) {
        return a.divide(b, MathContext.DECIMAL64).setScale(RATE_SCALE, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    private static int fractionDigits(String code) {
        try {
            return Math.max(0, Currency.getInstance(code).getDefaultFractionDigits());
        } catch (IllegalArgumentException e) {
            return 2;
        }
    }

    private static String normalise(String code) {
        if (code == null || !code.matches("[A-Za-z]{3}")) {
            throw new UnknownCurrency(String.valueOf(code));
        }
        return code.toUpperCase(Locale.ROOT);
    }
}
