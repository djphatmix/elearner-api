package ls.co.elearner.quiz.service;

import ls.co.elearner.quiz.dto.QuizRequest;

import java.util.Map;

public interface QuizService {

    Map<String, Object> generateQuizQuestionsFromKnowledgeBase(QuizRequest quizRequest);
}
