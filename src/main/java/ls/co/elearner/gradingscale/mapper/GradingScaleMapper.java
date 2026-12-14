package ls.co.elearner.gradingscale.mapper;

import java.time.Instant;
import ls.co.elearner.gradingscale.dto.GradeBandRequest;
import ls.co.elearner.gradingscale.dto.GradeBandResponse;
import ls.co.elearner.gradingscale.entity.GradingScale;

public final class GradingScaleMapper {

    private GradingScaleMapper() {
    }

    public static GradeBandResponse toResponse(GradingScale band) {
        return new GradeBandResponse(band.getId(), band.getLetter(), band.getMinPercent());
    }

    public static GradingScale toEntity(Long accountId, GradeBandRequest request, Instant now) {
        GradingScale band = new GradingScale();
        band.setAccountId(accountId);
        band.setLetter(request.letter().trim());
        band.setMinPercent(request.minPercent());
        band.setCreatedAt(now);
        band.setUpdatedAt(now);
        return band;
    }
}
