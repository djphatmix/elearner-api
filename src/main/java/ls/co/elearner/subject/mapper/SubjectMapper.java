package ls.co.elearner.subject.mapper;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.subject.dto.SubjectResponse;
import ls.co.elearner.subject.dto.SubjectWeightingRequest;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.entity.SubjectTopic;

import java.util.Comparator;
import java.util.List;

public final class SubjectMapper {

    private SubjectMapper() {
    }

    public static Subject toSubject(Account account) {
        Subject subject = new Subject();
        subject.setAccount(account);
        return subject;
    }

    public static SubjectTopic toTopic(Subject subject, String name) {
        SubjectTopic topic = new SubjectTopic();
        topic.setSubject(subject);
        topic.setName(name);
        return topic;
    }

    public static SubjectResponse toSubjectResponse(Subject subject) {
        List<String> topics = subject.getTopics().stream()
                .sorted(Comparator.comparing(SubjectTopic::getName))
                .map(SubjectTopic::getName)
                .toList();
        List<Long> gradeIds = subject.getEligibleGrades().stream()
                .map(Grade::getId)
                .sorted()
                .toList();
        boolean hasWeighting = subject.getAssignmentWeight() != null || subject.getTestWeight() != null
                || subject.getExamWeight() != null || subject.getQuizWeight() != null;
        SubjectWeightingRequest weighting = hasWeighting
                ? new SubjectWeightingRequest(subject.getAssignmentWeight(), subject.getTestWeight(),
                        subject.getExamWeight(), subject.getQuizWeight())
                : null;
        return new SubjectResponse(subject.getId(), subject.getAccount().getId(), subject.getCode(),
                subject.getName(), subject.getDescription(), weighting, topics, gradeIds,
                subject.getCreatedAt(), subject.getCreatedBy());
    }
}
