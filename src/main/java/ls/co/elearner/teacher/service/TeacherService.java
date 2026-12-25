package ls.co.elearner.teacher.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.dto.SubjectTopicUsage;
import ls.co.elearner.subject.dto.SubjectTopicsResponse;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.SlowLearnerFlagResponse;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentRequest;
import ls.co.elearner.teacher.dto.TeacherQualificationDto;
import ls.co.elearner.teacher.dto.TeacherSpecialityDto;
import ls.co.elearner.teacher.dto.UpdatePersonalDetailsRequest;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.entity.TeacherClassAssignment;
import ls.co.elearner.teacher.entity.TeacherQualification;
import ls.co.elearner.teacher.entity.TeacherSpeciality;
import ls.co.elearner.timetable.entity.TimetableEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TeacherService {

    Teacher addTeacher(CreateTeacherRequest createTeacherRequest);

    Page<Teacher> listTeachers(Long accountId, Pageable pageable);

    Teacher getTeacher(Long teacherId);

    Teacher getTeacherDetails(Long teacherId);

    Teacher updateTeacher(Long teacherId, UpdateTeacherRequest updateTeacherRequest);

    Teacher updatePersonalDetails(Long teacherId, UpdatePersonalDetailsRequest request);

    List<TeacherQualification> getQualifications(Long teacherId);

    TeacherQualification addQualification(Long teacherId, TeacherQualificationDto request);

    List<TeacherQualification> replaceQualifications(Long teacherId, List<TeacherQualificationDto> requests);

    List<TeacherSpeciality> getSpecialities(Long teacherId);

    List<Teacher> getSpecialitiesForAccount(Long accountId);

    List<TeacherSpeciality> replaceSpecialities(Long teacherId, List<TeacherSpecialityDto> requests);

    List<TeacherClassAssignment> getClassAssignments(Long teacherId);

    List<TeacherClassAssignment> getOwnClassAssignments(Long profileId, AuthenticatedUser caller);

    List<TimetableEntry> getOwnTimetable(Long profileId, AuthenticatedUser caller);

    List<SlowLearnerFlagResponse> getOwnSlowLearnerFlags(Long profileId, AuthenticatedUser caller);

    Teacher getTeacherByProfile(Long profileId, AuthenticatedUser caller);

    SubjectTopicsResponse getClassSubjectTopics(Long profileId, AuthenticatedUser caller, Long groupId, Long subjectId);

    Group requireTaughtGroup(Long profileId, AuthenticatedUser caller, Long groupId, Long subjectId);

    List<Subject> getTaughtSubjects(Long profileId, AuthenticatedUser caller, Long groupId);

    SubjectTopicUsage addClassSubjectTopic(Long profileId, AuthenticatedUser caller, Long groupId, Long subjectId,
                                           String name);

    List<TeacherClassAssignment> replaceClassAssignments(Long teacherId,
                                                         List<TeacherClassAssignmentRequest> requests);

    void deleteTeacher(Long teacherId);
}
