package ls.co.elearner.teacher.dto;

import java.util.List;

public record TeacherResponse(
        List<TeacherListItemResponse> teachers,
        long total,
        int pageNumber,
        int pageSize
) {
}
