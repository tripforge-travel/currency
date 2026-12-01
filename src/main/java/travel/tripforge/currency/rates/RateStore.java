package travel.tripforge.currency.rates;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** The current rate table in Redis, as one JSON value under {@code currency:rates}. */
@Component
public class RateStore {

    static final String KEY = "currency:rates";

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public RateStore(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    public void save(RateTable table) {
        try {
            redis.opsForValue().set(KEY, mapper.writeValueAsString(table));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialise rate table", e);
        }
    }

    public Optional<RateTable> load() {
        String json = redis.opsForValue().get(KEY);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(mapper.readValue(json, RateTable.class));
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }
}
