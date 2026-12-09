package ls.co.elearner.academichistory.entity;

import jakarta.persistence.*;
import ls.co.elearner.learner.entity.Learner;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "academic_history", uniqueConstraints = {
        @UniqueConstraint(name = "uk_academic_history_learner", columnNames = "learner_id")
})
public class AcademicHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false, unique = true)
    private Learner learner;

    @Column(name = "previous_school_name", length = 120)
    private String previousSchoolName;

    @Column(name = "previous_school_address", length = 300)
    private String previousSchoolAddress;

    @Column(name = "previous_school_contact_number", length = 40)
    private String previousSchoolContactNumber;

    @Column(name = "last_grade_attended", length = 60)
    private String lastGradeAttended;

    @Column(name = "academic_average")
    private Double academicAverage;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

}
