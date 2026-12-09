package ls.co.elearner.teacher.entity;

import jakarta.persistence.*;
import ls.co.elearner.profile.entity.Profile;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "teacher", uniqueConstraints = {
        @UniqueConstraint(name = "uk_teacher_profile", columnNames = "profile_id")
})
public class Teacher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE})
    @JoinColumn(name = "profile_id", nullable = false, unique = true)
    private Profile profile;

}
