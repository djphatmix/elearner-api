package ls.co.elearner.teacher.mapper;

import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentResponse;
import ls.co.elearner.teacher.dto.TeacherDetailResponse;
import ls.co.elearner.teacher.dto.TeacherListItemResponse;
import ls.co.elearner.teacher.dto.TeacherQualificationDto;
import ls.co.elearner.teacher.dto.TeacherResponse;
import ls.co.elearner.teacher.dto.TeacherSpecialityDto;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.entity.TeacherClassAssignment;
import ls.co.elearner.teacher.dto.TeacherListItemResponse;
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
                teacher.getProfile().getContactNumber(),
                teacher.getCreatedAt(),
                teacher.getCreatedBy()
        );
    }

    public static TeacherDetailResponse toDetailResponse(Teacher teacher) {
        Profile profile = teacher.getProfile();
        List<TeacherQualificationDto> qualifications = teacher.getQualifications().stream()
                .map(q -> new TeacherQualificationDto(q.getQualification(), q.getInstitution(),
                        q.getFieldOfStudy(), q.getYearCompleted()))
                .toList();
        List<TeacherSpecialityDto> specialities = teacher.getSpecialities().stream()
                .map(s -> new TeacherSpecialityDto(s.getSubject().getId(),
                        s.getGrades().stream().map(Grade::getId).sorted().toList()))
                .toList();
        return new TeacherDetailResponse(
                teacher.getId(),
                profile.getId(),
                profile.getAccount().getId(),
                teacher.getTitle(),
                profile.getFirstName(),
                profile.getLastName(),
                teacher.getGender(),
                teacher.getDateOfBirth(),
                teacher.getEmployeeNumber(),
                teacher.getEmploymentDate(),
                profile.getEmailAddress(),
                profile.getContactNumber(),
                teacher.getAddress(),
                teacher.getPhoto(),
                qualifications,
                specialities,
                teacher.getCreatedAt(),
                teacher.getCreatedBy()
        );
    }

    public static TeacherClassAssignmentResponse toClassAssignmentResponse(TeacherClassAssignment assignment) {
        return new TeacherClassAssignmentResponse(
                assignment.getTeacher().getId(),
                assignment.getGroup().getId(),
                assignment.getGroup().getName(),
                assignment.getGroup().getGrade().getId(),
                assignment.getSubject().getId(),
                assignment.getSubject().getName()
        );
    }

    public static TeacherResponse toResponse(Page<Teacher> page) {
        List<TeacherListItemResponse> teachers = page.getContent().stream()
                .map(TeacherMapper::toListItemResponse)
                .toList();
        return new TeacherResponse(teachers, page.getTotalElements(), page.getNumber(), page.getSize());
    }
}
