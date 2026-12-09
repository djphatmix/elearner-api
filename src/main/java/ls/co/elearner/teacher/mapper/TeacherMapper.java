package ls.co.elearner.teacher.mapper;

import ls.co.elearner.teacher.dto.TeacherListItemResponse;
import ls.co.elearner.teacher.dto.TeacherResponse;
import ls.co.elearner.teacher.entity.Teacher;
import org.springframework.data.domain.Page;

import java.util.List;

public final class TeacherMapper {

    private TeacherMapper() {
    }

    public static TeacherListItemResponse toListItemResponse(Teacher teacher) {
        return new TeacherListItemResponse(
                teacher.getId(),
                teacher.getProfile().getId(),
                teacher.getProfile().getAccount().getId(),
                teacher.getProfile().getFirstName(),
                teacher.getProfile().getLastName(),
                teacher.getProfile().getEmailAddress(),
                teacher.getProfile().getContactNumber()
        );
    }

    public static TeacherResponse toResponse(Page<Teacher> page) {
        List<TeacherListItemResponse> teachers = page.getContent().stream()
                .map(TeacherMapper::toListItemResponse)
                .toList();
        return new TeacherResponse(teachers, page.getTotalElements(), page.getNumber(), page.getSize());
    }
}
