package ls.co.elearner.teacher.dto;

import java.util.List;

public record TeacherSpecialitiesResponse(
        Long teacherId,
        List<TeacherSpecialityDto> specialities
) {
}
