package ls.co.elearner.period.service;

import java.util.List;
import ls.co.elearner.period.dto.CreatePeriodRequest;
import ls.co.elearner.period.dto.UpdatePeriodRequest;
import ls.co.elearner.period.entity.Period;

public interface PeriodService {

    Period createPeriod(CreatePeriodRequest request);

    Period getPeriod(Long id);

    Period updatePeriod(Long id, UpdatePeriodRequest request);

    List<Period> listPeriods(Long accountId);

    void deletePeriod(Long id, Long accountId);
}
