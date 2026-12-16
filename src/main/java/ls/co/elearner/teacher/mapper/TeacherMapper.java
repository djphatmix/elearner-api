package ls.co.elearner.teacher.mapper;

import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentResponse;
import ls.co.elearner.teacher.dto.TeacherDetailResponse;
import ls.co.elearner.teacher.dto.TeacherListItemResponse;
import ls.co.elearner.teacher.dto.TeacherResponse;
import ls.co.elearner.teacher.dto.TeacherQualificationDto;
import ls.co.elearner.teacher.dto.TeacherSpecialityDto;
import ls.co.elearner.teacher.dto.TeacherSpecialitiesResponse;
import ls.co.elearner.teacher.dto.TimetableEntryResponse;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.entity.TeacherClassAssignment;
import ls.co.elearner.teacher.entity.TeacherQualification;
import ls.co.elearner.teacher.entity.TeacherSpeciality;
import ls.co.elearner.timetable.entity.TimetableEntry;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
                teacher.getCreatedAt(),
                teacher.getCreatedBy()
        );
    }

    public static TeacherQualificationDto toQualificationDto(TeacherQualification qualification) {
        return new TeacherQualificationDto(qualification.getQualification(), qualification.getInstitution(),
                qualification.getFieldOfStudy(), qualification.getYearCompleted());
    }

    public static TeacherSpecialityDto toSpecialityDto(TeacherSpeciality speciality) {
        Long subjectId = speciality.getSubject() == null ? null : speciality.getSubject().getId();
        return new TeacherSpecialityDto(subjectId,
                speciality.getGrades().stream().map(Grade::getId).sorted().toList());
    }

    public static TeacherSpecialitiesResponse toSpecialitiesResponse(Teacher teacher) {
        return new TeacherSpecialitiesResponse(teacher.getId(),
                teacher.getSpecialities().stream().map(TeacherMapper::toSpecialityDto).toList());
    }

    public static TeacherClassAssignmentResponse toClassAssignmentResponse(TeacherClassAssignment assignment, long learnerCount, boolean classTeacher) {
        Grade grade = assignment.getGroup().getGrade();
        return new TeacherClassAssignmentResponse(
                assignment.getTeacher().getId(),
                assignment.getGroup().getId(),
                assignment.getGroup().getName(),
                grade.getId(),
                grade.getName(),
                gradeLevelOf(grade.getName()),
                assignment.getSubject().getId(),
                assignment.getSubject().getName(),
                learnerCount,
                classTeacher
        );
    }

    /** The grade's numeric place in the school's order (e.g. 1 for "Grade 1"), parsed from its name, or 0 when the name has no number. */
    private static int gradeLevelOf(String gradeName) {
        Matcher matcher = Pattern.compile("\\d+").matcher(gradeName);
        return matcher.find() ? Integer.parseInt(matcher.group()) : 0;
    }

    public static TimetableEntryResponse toTimetableEntryResponse(TimetableEntry entry) {
        return new TimetableEntryResponse(
                entry.getId(),
                entry.getGroup().getId(),
                entry.getGroup().getName(),
                entry.getSubject().getId(),
                entry.getSubject().getName(),
                entry.getPeriod().getId(),
                entry.getPeriod().getName(),
                entry.getPeriod().getStartTime().toString(),
                entry.getPeriod().getEndTime().toString(),
                entry.getDayOfWeek(),
                entry.getRoom()
        );
    }

    public static TeacherResponse toResponse(Page<Teacher> page) {
        List<TeacherListItemResponse> teachers = page.getContent().stream()
                .map(TeacherMapper::toListItemResponse)
                .toList();
        return new TeacherResponse(teachers, page.getTotalElements(), page.getNumber(), page.getSize());
    }
}
