package ls.co.elearner.teacher.service;

import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentResponse;
import ls.co.elearner.teacher.dto.TeacherDetailResponse;
import ls.co.elearner.teacher.dto.UpdatePersonalDetailsRequest;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.entity.Teacher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TeacherService {

    Teacher addTeacher(CreateTeacherRequest createTeacherRequest);

    Page<Teacher> listTeachers(Long accountId, Pageable pageable);

    Teacher getTeacher(Long teacherId);

    TeacherDetailResponse getTeacherDetails(Long teacherId);

    TeacherDetailResponse updateTeacher(Long teacherId, UpdateTeacherRequest updateTeacherRequest);

    TeacherDetailResponse updatePersonalDetails(Long teacherId, UpdatePersonalDetailsRequest request);

    List<TeacherClassAssignmentResponse> getClassAssignments(Long teacherId);

    List<TeacherClassAssignmentResponse> replaceClassAssignments(Long teacherId,
                                                                 List<TeacherClassAssignmentRequest> requests);

    void deleteTeacher(Long teacherId);
}
