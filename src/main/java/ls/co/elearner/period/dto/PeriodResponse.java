package ls.co.elearner.period.dto;

import java.time.LocalTime;
import ls.co.elearner.period.entity.PeriodType;

public record PeriodResponse(
        Long id,
        Long accountId,
        String name,
        PeriodType periodType,
        LocalTime startTime,
        LocalTime endTime
) {
}
