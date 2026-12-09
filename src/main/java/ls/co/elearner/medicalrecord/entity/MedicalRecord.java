package ls.co.elearner.medicalrecord.entity;

import jakarta.persistence.*;
import ls.co.elearner.learner.entity.Learner;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "medical_record", uniqueConstraints = {
        @UniqueConstraint(name = "uk_medical_record_learner", columnNames = "learner_id")
})
public class MedicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false, unique = true)
    private Learner learner;

    @Enumerated(EnumType.STRING)
    @Column(name = "blood_type")
    private BloodType bloodType;

    @Column(name = "allergies", length = 1000)
    private String allergies;

    @Column(name = "conditions", length = 1000)
    private String conditions;

    @Column(name = "medications", length = 1000)
    private String medications;

    @Column(name = "notes", length = 2000)
    private String notes;

    @Column(name = "doctor_name", length = 120)
    private String doctorName;

    @Column(name = "doctor_contact_number", length = 40)
    private String doctorContactNumber;

    @Column(name = "medical_aid_scheme", length = 120)
    private String medicalAidScheme;

    @Column(name = "medical_aid_number", length = 60)
    private String medicalAidNumber;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

}
