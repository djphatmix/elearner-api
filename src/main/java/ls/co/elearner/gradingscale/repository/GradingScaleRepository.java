package ls.co.elearner.gradingscale.repository;

import java.util.List;
import ls.co.elearner.gradingscale.entity.GradingScale;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GradingScaleRepository extends JpaRepository<GradingScale, Long> {

    List<GradingScale> findByAccountId(Long accountId, Sort sort);

    void deleteByAccountId(Long accountId);
}
