package ls.co.elearner.gradingscale.service;

import java.util.List;
import ls.co.elearner.gradingscale.dto.GradeBandRequest;
import ls.co.elearner.gradingscale.entity.GradingScale;

public interface GradingScaleService {

    List<GradingScale> listGradingScale(Long accountId);

    List<GradingScale> replaceGradingScale(Long accountId, List<GradeBandRequest> bands);
}
