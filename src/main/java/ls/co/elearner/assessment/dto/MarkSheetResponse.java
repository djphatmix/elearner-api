package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;
import java.util.List;

public record MarkSheetResponse(AssessmentResponse assessment, List<MarkRow> learners) {

    public record MarkRow(Long learnerId, String firstName, String lastName, BigDecimal score) {
    }
}
