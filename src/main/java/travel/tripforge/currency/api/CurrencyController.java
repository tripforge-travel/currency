package travel.tripforge.currency.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.currency.rates.RateService;

import java.math.BigDecimal;
import java.util.List;

@RestController
public class CurrencyController {

    private final RateService rates;

    public CurrencyController(RateService rates) {
        this.rates = rates;
    }

    /** Units of every supported currency per one unit of {@code base}. */
    @GetMapping("/rates")
    public RateService.Rates rates(@RequestParam(defaultValue = "USD") String base) {
        return rates.rates(base);
    }

    public record ConvertRequest(
            @NotBlank String to,
            @NotEmpty @Size(max = 1000) List<@Valid @NotNull AmountIn> amounts) {
    }

    public record AmountIn(@NotBlank String currency, @NotNull @PositiveOrZero BigDecimal amount) {
    }

    /** Converts one or many amounts (each in its own currency) into {@code to}. */
    @PostMapping("/convert")
    public RateService.Conversions convert(@Valid @RequestBody ConvertRequest request) {
        return rates.convertAll(request.to(),
                request.amounts().stream().map(a -> new RateService.Amount(a.currency(), a.amount())).toList());
    }
}
