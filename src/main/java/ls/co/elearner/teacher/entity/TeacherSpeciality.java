package ls.co.elearner.teacher.entity;

import jakarta.persistence.*;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.subject.entity.Subject;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "teacher_speciality", uniqueConstraints = {
        @UniqueConstraint(name = "uk_teacher_speciality", columnNames = {"teacher_id", "subject_id"})
})
public class TeacherSpeciality {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "teacher_speciality_grade",
            joinColumns = @JoinColumn(name = "speciality_id"),
            inverseJoinColumns = @JoinColumn(name = "grade_id"))
    private Set<Grade> grades = new HashSet<>();

}
