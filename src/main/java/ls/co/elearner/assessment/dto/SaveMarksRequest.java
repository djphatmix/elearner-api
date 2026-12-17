package ls.co.elearner.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record SaveMarksRequest(@Valid @NotNull List<MarkEntryDto> entries) {

    public record MarkEntryDto(@NotNull Long learnerId, BigDecimal score) {
    }
}
