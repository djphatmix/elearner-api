package ls.co.elearner.period.mapper;

import java.time.Instant;
import ls.co.elearner.period.dto.CreatePeriodRequest;
import ls.co.elearner.period.dto.PeriodResponse;
import ls.co.elearner.period.dto.UpdatePeriodRequest;
import ls.co.elearner.period.entity.Period;

public final class PeriodMapper {

    private PeriodMapper() {
    }

    public static PeriodResponse toResponse(Period period) {
        return new PeriodResponse(
                period.getId(), period.getAccountId(), period.getName(),
                period.getPeriodType(), period.getStartTime(), period.getEndTime());
    }

    public static Period toEntity(CreatePeriodRequest request) {
        Instant now = Instant.now();
        Period period = new Period();
        period.setAccountId(request.accountId());
        period.setName(request.name());
        period.setPeriodType(request.periodType());
        period.setStartTime(request.startTime());
        period.setEndTime(request.endTime());
        period.setCreatedAt(now);
        period.setUpdatedAt(now);
        return period;
    }

    public static void applyUpdate(Period period, UpdatePeriodRequest request) {
        period.setName(request.name());
        period.setPeriodType(request.periodType());
        period.setStartTime(request.startTime());
        period.setEndTime(request.endTime());
        period.setUpdatedAt(Instant.now());
    }
}
