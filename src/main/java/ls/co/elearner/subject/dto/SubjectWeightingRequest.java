package ls.co.elearner.subject.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

public record SubjectWeightingRequest(
        @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 1) BigDecimal assignment,
        @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 1) BigDecimal test,
        @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 1) BigDecimal exam,
        @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 1) BigDecimal quiz
) {
}
