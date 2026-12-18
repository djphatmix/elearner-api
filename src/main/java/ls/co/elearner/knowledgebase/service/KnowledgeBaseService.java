package ls.co.elearner.knowledgebase.service;

import ls.co.elearner.note.dto.IngestNoteRequest;
import ls.co.elearner.note.dto.SearchRequest;
import ls.co.elearner.note.dto.TopicRename;

import java.util.List;
import java.util.Map;

public interface KnowledgeBaseService {

    List<String> ingestNote(IngestNoteRequest ingestNoteRequest);

    void deleteNote(String schoolId, String noteId);

    void renameTopics(String schoolId, String subjectId, List<TopicRename> renames);

    Map<String, Object> search(SearchRequest searchRequest);

    List<KnowledgeChunk> retrieveForQuiz(String schoolId, String gradeId, String subjectId, String topic, int maxChunks);

    List<String> listTopics(String schoolId, String gradeId, String subjectId);

    record KnowledgeChunk(String noteId, String title, String topic, String text) {
    }
}
