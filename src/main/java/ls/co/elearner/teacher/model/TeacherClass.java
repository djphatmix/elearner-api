package ls.co.elearner.teacher.model;

import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.teacher.entity.Teacher;

public record TeacherClass(Teacher teacher, Group group, Subject subject) {
}
