package ls.co.elearner.parentlearner.service;

import ls.co.elearner.learner.entity.Learner;

import java.util.List;

public interface ParentLearnerService {

    List<Learner> listChildren(Long parentProfileId);

    void linkChild(Long parentProfileId, Long learnerId);

    void unlinkChild(Long parentProfileId, Long learnerId);
}
