package ls.co.elearner.subject.entity;

import jakarta.persistence.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.common.entity.AuditableEntity;
import ls.co.elearner.grade.entity.Grade;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "subject", uniqueConstraints = @UniqueConstraint(name = "uk_subject_account_code", columnNames = {"account_id", "code"}))
public class Subject extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "assignment_weight", precision = 5, scale = 1)
    private BigDecimal assignmentWeight;

    @Column(name = "test_weight", precision = 5, scale = 1)
    private BigDecimal testWeight;

    @Column(name = "exam_weight", precision = 5, scale = 1)
    private BigDecimal examWeight;

    @Column(name = "quiz_weight", precision = 5, scale = 1)
    private BigDecimal quizWeight;

    @OneToMany(mappedBy = "subject", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubjectTopic> topics = new ArrayList<>();

    @ManyToMany
    @JoinTable(
            name = "subject_eligible_grade",
            joinColumns = @JoinColumn(name = "subject_id"),
            inverseJoinColumns = @JoinColumn(name = "grade_id")
    )
    private List<Grade> eligibleGrades = new ArrayList<>();

}
