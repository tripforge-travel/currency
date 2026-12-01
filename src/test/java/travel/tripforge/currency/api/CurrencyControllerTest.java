package travel.tripforge.currency.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.currency.rates.RateService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CurrencyController.class)
class CurrencyControllerTest {

    private static final Instant NOW = Instant.parse("2027-03-01T10:00:00Z");

    @Autowired
    MockMvc mvc;
    @MockBean
    RateService rates;

    @Test
    void returnsRatesForABase() throws Exception {
        when(rates.rates("EUR")).thenReturn(new RateService.Rates("EUR",
                Map.of("EUR", BigDecimal.ONE, "USD", new BigDecimal("1.086957")), NOW));

        mvc.perform(get("/rates").param("base", "EUR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base").value("EUR"))
                .andExpect(jsonPath("$.rates.USD").value(1.086957))
                .andExpect(jsonPath("$.updatedAt").value("2027-03-01T10:00:00Z"));
    }

    @Test
    void baseDefaultsToUsd() throws Exception {
        when(rates.rates("USD")).thenReturn(new RateService.Rates("USD", Map.of("USD", BigDecimal.ONE), NOW));

        mvc.perform(get("/rates")).andExpect(status().isOk()).andExpect(jsonPath("$.base").value("USD"));
    }

    @Test
    void unknownBaseIsABadRequest() throws Exception {
        when(rates.rates("XYZ")).thenThrow(new RateService.UnknownCurrency("XYZ"));

        mvc.perform(get("/rates").param("base", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unknown currency XYZ"));
    }

    @Test
    void convertsAmounts() throws Exception {
        when(rates.convertAll(eq("EUR"), anyList())).thenReturn(new RateService.Conversions("EUR", List.of(
                new RateService.Conversion("USD", new BigDecimal("100.00"), new BigDecimal("0.92"), new BigDecimal("92.00"))),
                NOW));

        mvc.perform(post("/convert").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"to\":\"EUR\",\"amounts\":[{\"currency\":\"USD\",\"amount\":100.00}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.to").value("EUR"))
                .andExpect(jsonPath("$.results[0].converted").value(92.00))
                .andExpect(jsonPath("$.results[0].rate").value(0.92));
    }

    @Test
    void rejectsAnEmptyOrNegativeConversion() throws Exception {
        mvc.perform(post("/convert").contentType(MediaType.APPLICATION_JSON).content("{\"to\":\"EUR\",\"amounts\":[]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/convert").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"to\":\"EUR\",\"amounts\":[{\"currency\":\"USD\",\"amount\":-1}]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(rates);
    }
}
