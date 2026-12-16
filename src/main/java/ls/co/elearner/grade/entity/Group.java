package ls.co.elearner.grade.entity;

import ls.co.elearner.common.entity.AuditableEntity;
import ls.co.elearner.teacher.entity.Teacher;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "\"group\"", uniqueConstraints = @UniqueConstraint(name = "uk_group_grade_name", columnNames = {"grade_id", "name"}))
public class Group extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;

    @Column(nullable = false, length = 80)
    private String name;

    /** The teacher responsible for this class overall, as opposed to one subject taught to it. Optional. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_teacher_id")
    private Teacher classTeacher;

}
