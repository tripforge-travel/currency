package travel.tripforge.currency.rates;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateStoreTest {

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Test
    void roundTripsTheTableAsJson() {
        when(redis.opsForValue()).thenReturn(values);
        RateStore store = new RateStore(redis, mapper);
        RateTable table = new RateTable("USD", Map.of("EUR", new BigDecimal("0.92")), Instant.parse("2027-03-01T10:00:00Z"));

        store.save(table);
        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(values).set(eq(RateStore.KEY), json.capture());
        when(values.get(RateStore.KEY)).thenReturn(json.getValue());

        assertThat(store.load()).contains(table);
    }

    @Test
    void emptyStoreHasNoTable() {
        when(redis.opsForValue()).thenReturn(values);

        assertThat(new RateStore(redis, mapper).load()).isEmpty();
    }
}
