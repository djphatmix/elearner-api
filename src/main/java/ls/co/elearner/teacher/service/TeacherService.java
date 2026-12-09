package ls.co.elearner.teacher.service;

import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.entity.Teacher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TeacherService {

    void addTeacher(CreateTeacherRequest createTeacherRequest);

    Page<Teacher> listTeachers(Long accountId, Pageable pageable);

    void updateTeacher(Long teacherId, UpdateTeacherRequest updateTeacherRequest);

    void deleteTeacher(Long teacherId);
}
