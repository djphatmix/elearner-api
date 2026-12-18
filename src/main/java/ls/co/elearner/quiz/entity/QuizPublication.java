package ls.co.elearner.quiz.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ls.co.elearner.profile.entity.Profile;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * The publication record for a quiz: which classes it was published to, who published it and when. A quiz
 * with no {@code QuizPublication} is a draft, visible only to teachers. Publishing again replaces the row
 * (new classes, new timestamp); unpublishing deletes it.
 */
@Getter
@Setter
@Entity
@Table(name = "quiz_publication")
public class QuizPublication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false, unique = true)
    private Quiz quiz;

    @ElementCollection
    @CollectionTable(name = "quiz_publication_class", joinColumns = @JoinColumn(name = "quiz_publication_id"))
    @Column(name = "group_id", nullable = false)
    private Set<Long> groupIds = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "published_by_profile_id", nullable = false)
    private Profile publishedBy;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;
}
