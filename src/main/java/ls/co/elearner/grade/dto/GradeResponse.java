package ls.co.elearner.grade.dto;

import java.util.List;

public record GradeResponse(
        Long id,
        Long accountId,
        String name,
        List<GroupResponse> groups
) {
}
