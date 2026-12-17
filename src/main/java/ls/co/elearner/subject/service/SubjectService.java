package ls.co.elearner.subject.service;

import ls.co.elearner.subject.dto.CreateSubjectRequest;
import ls.co.elearner.subject.dto.SubjectResponse;
import ls.co.elearner.subject.dto.SubjectTopicUsage;
import ls.co.elearner.subject.dto.SubjectTopicsResponse;
import ls.co.elearner.subject.dto.SubjectWeightingRequest;
import ls.co.elearner.subject.dto.UpdateSubjectRequest;

import java.util.List;

public interface SubjectService {

    SubjectResponse createSubject(CreateSubjectRequest request);

    List<SubjectResponse> listSubjects(Long accountId);

    SubjectResponse getSubject(Long accountId, Long subjectId);

    SubjectResponse updateSubject(Long accountId, Long subjectId, UpdateSubjectRequest request);

    SubjectResponse updateWeighting(Long accountId, Long subjectId, SubjectWeightingRequest request);

    void deleteSubject(Long accountId, Long subjectId);

    SubjectTopicsResponse getSubjectTopics(Long accountId, Long subjectId, Long gradeId);

    SubjectTopicUsage addGradeTopic(Long accountId, Long subjectId, Long gradeId, String name);
}
