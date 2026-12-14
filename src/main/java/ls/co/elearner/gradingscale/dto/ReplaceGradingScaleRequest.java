package ls.co.elearner.gradingscale.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ReplaceGradingScaleRequest(
        @NotNull Long accountId,
        @NotNull @Valid List<GradeBandRequest> bands
) {
}
