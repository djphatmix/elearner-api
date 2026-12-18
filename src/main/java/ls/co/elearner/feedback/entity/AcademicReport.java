package ls.co.elearner.feedback.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ls.co.elearner.feedback.service.FeedbackReportType;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.subject.entity.Subject;

import java.time.Instant;

@Entity
@Table(name = "academic_report")
@Getter
@Setter
public class AcademicReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "author_profile_id", nullable = false)
    private Profile authorProfile;

    @Enumerated(EnumType.STRING)
    @Column(name = "report_type", nullable = false, length = 30)
    private FeedbackReportType reportType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
