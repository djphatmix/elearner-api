package ls.co.elearner.quiz.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.quiz.dto.GenerateQuizRequest;
import ls.co.elearner.quiz.dto.GenerateQuizResponse;
import ls.co.elearner.quiz.dto.PublishQuizRequest;
import ls.co.elearner.quiz.dto.QuizResultsResponse;
import ls.co.elearner.quiz.dto.QuizRowResponse;
import ls.co.elearner.quiz.dto.QuizScopeResponse;
import ls.co.elearner.quiz.dto.SaveQuizRequest;
import ls.co.elearner.quiz.dto.UpdateQuizRequest;
import ls.co.elearner.quiz.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Quiz Setup, the teacher's side. See {@link QuizService} for the rules. */
@RestController
@RequestMapping("/api/teachers/{profileId}")
public class TeacherQuizController {

    private final QuizService quizService;

    public TeacherQuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping("/quiz-scopes")
    public List<QuizScopeResponse> listScopes(@PathVariable Long profileId) {
        return quizService.listScopes(profileId, AuthContext.get());
    }

    @GetMapping("/quiz-topics")
    public List<String> listTopics(@PathVariable Long profileId,
                                   @RequestParam Long gradeId,
                                   @RequestParam Long subjectId) {
        return quizService.listTopics(profileId, AuthContext.get(), gradeId, subjectId);
    }

    @GetMapping("/quizzes")
    public List<QuizRowResponse> listQuizzes(@PathVariable Long profileId) {
        return quizService.listQuizzes(profileId, AuthContext.get());
    }

    @GetMapping("/quizzes/{quizId}")
    public QuizRowResponse getQuiz(@PathVariable Long profileId, @PathVariable Long quizId) {
        return quizService.getQuiz(profileId, AuthContext.get(), quizId);
    }

    @PostMapping("/quizzes/generate")
    public GenerateQuizResponse generateQuestions(@PathVariable Long profileId,
                                                  @Valid @RequestBody GenerateQuizRequest request) {
        return quizService.generateQuestions(profileId, AuthContext.get(), request);
    }

    @PostMapping("/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizRowResponse saveQuiz(@PathVariable Long profileId, @Valid @RequestBody SaveQuizRequest request) {
        return quizService.saveQuiz(profileId, AuthContext.get(), request);
    }

    @PutMapping("/quizzes/{quizId}")
    public QuizRowResponse updateQuiz(@PathVariable Long profileId,
                                      @PathVariable Long quizId,
                                      @Valid @RequestBody UpdateQuizRequest request) {
        return quizService.updateQuiz(profileId, AuthContext.get(), quizId, request);
    }

    @DeleteMapping("/quizzes/{quizId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuiz(@PathVariable Long profileId, @PathVariable Long quizId) {
        quizService.deleteQuiz(profileId, AuthContext.get(), quizId);
    }

    @PutMapping("/quizzes/{quizId}/publication")
    public QuizRowResponse publishQuiz(@PathVariable Long profileId,
                                       @PathVariable Long quizId,
                                       @Valid @RequestBody PublishQuizRequest request) {
        return quizService.publishQuiz(profileId, AuthContext.get(), quizId, request);
    }

    @DeleteMapping("/quizzes/{quizId}/publication")
    public QuizRowResponse unpublishQuiz(@PathVariable Long profileId, @PathVariable Long quizId) {
        return quizService.unpublishQuiz(profileId, AuthContext.get(), quizId);
    }

    @GetMapping("/quizzes/{quizId}/results")
    public QuizResultsResponse getResults(@PathVariable Long profileId, @PathVariable Long quizId) {
        return quizService.getResults(profileId, AuthContext.get(), quizId);
    }
}
