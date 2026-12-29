package ls.co.elearner.quiz.service;

import ls.co.elearner.quiz.dto.AttemptInProgressResponse;
import ls.co.elearner.quiz.dto.AttemptProgressRequest;
import ls.co.elearner.quiz.dto.AttemptResultResponse;
import ls.co.elearner.quiz.dto.AttemptStartResponse;
import ls.co.elearner.quiz.dto.PractiseQuizRowResponse;
import ls.co.elearner.quiz.dto.PractiseQuizSetupRequest;
import ls.co.elearner.quiz.dto.PractiseSubjectResponse;

import java.util.List;

public interface PractiseQuizService {

    List<PractiseSubjectResponse> listSubjects(Long profileId);

    List<String> listTopics(Long profileId, Long subjectId);

    AttemptStartResponse generate(Long profileId, PractiseQuizSetupRequest request);

    List<PractiseQuizRowResponse> listMine(Long profileId);

    Object getAttempt(Long profileId, Long practiseQuizId);

    AttemptStartResponse retake(Long profileId, Long practiseQuizId);


    void saveProgress(Long profileId, Long practiseQuizId, AttemptProgressRequest request);

    AttemptResultResponse submit(Long profileId, Long practiseQuizId, AttemptProgressRequest request);
}
