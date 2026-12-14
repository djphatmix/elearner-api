package ls.co.elearner.grade.dto;

import java.util.List;

public record CreateGradesBulkResponse(
        List<GradeResponse> created,
        List<String> skipped
) {
}
