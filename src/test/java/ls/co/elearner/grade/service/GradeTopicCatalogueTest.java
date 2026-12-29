package ls.co.elearner.grade.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.grade.entity.Grade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class GradeTopicCatalogueTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void doesNothingWhenGradeLevelIsUnknown() {
        GradeTopicCatalogue catalogue = new GradeTopicCatalogue(jdbcTemplate);
        Grade grade = grade(10L, 20L, null);

        catalogue.apply(grade);

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void createsSubjectsEligibilityAndTopicsForLevelInOrder() {
        GradeTopicCatalogue catalogue = new GradeTopicCatalogue(jdbcTemplate);
        Grade grade = grade(10L, 20L, 6);

        catalogue.apply(grade);

        InOrder order = inOrder(jdbcTemplate);
        order.verify(jdbcTemplate).update(anyString(), eq(10L), any(), any(), eq(6));
        order.verify(jdbcTemplate).update(anyString(), eq(20L), eq(10L), eq(6));
        order.verify(jdbcTemplate).update(anyString(), eq(20L), any(), any(), eq(10L), eq(6));
    }

    private Grade grade(Long accountId, Long gradeId, Integer level) {
        Account account = new Account();
        account.setId(accountId);
        Grade grade = new Grade();
        grade.setId(gradeId);
        grade.setAccount(account);
        grade.setGradeLevel(level);
        return grade;
    }
}
