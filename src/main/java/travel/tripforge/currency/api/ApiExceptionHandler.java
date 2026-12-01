package travel.tripforge.currency.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import travel.tripforge.currency.rates.RateService;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RateService.UnknownCurrency.class)
    ProblemDetail unknownCurrency(RateService.UnknownCurrency e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
