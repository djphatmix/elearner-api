package ls.co.elearner.grade.entity;

import jakarta.persistence.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "grade", uniqueConstraints = @UniqueConstraint(name = "uk_grade_account_name", columnNames = {"account_id", "name"}))
public class Grade extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "multi_grouped", nullable = false)
    private boolean multiGrouped;

    @Column(name = "grade_level")
    private Integer gradeLevel;

    @OneToMany(mappedBy = "grade", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Group> groups = new ArrayList<>();

}
