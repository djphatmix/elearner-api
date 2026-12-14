package ls.co.elearner.subject.dto;

import java.util.List;

public record SubjectTopicsResponse(SubjectResponse subject, List<SubjectTopicUsage> topics) {
}
