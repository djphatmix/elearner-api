package ls.co.elearner.teacher.entity;

import jakarta.persistence.*;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.subject.entity.Subject;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "teacher_class_assignment", uniqueConstraints = {
        @UniqueConstraint(name = "uk_teacher_class_assignment", columnNames = {"class_id", "subject_id"})
})
public class TeacherClassAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

}
