package ls.co.elearner.note.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.note.dto.IngestNoteRequest;
import ls.co.elearner.note.dto.RenameTopicsRequest;
import ls.co.elearner.note.dto.SearchRequest;

import java.util.Map;

public interface NoteService {

    Map<String, Object> ingestNoteIntoKnowledgeBase(AuthenticatedUser caller, IngestNoteRequest ingestNoteRequest);

    Map<String, Object> deleteNoteFromKnowledgeBase(String schoolId, String noteId);

    Map<String, Object> renameSubjectTopicsInKnowledgeBase(RenameTopicsRequest renameTopicsRequest);

    Map<String, Object> searchKnowledgeBaseForQuestion(SearchRequest searchRequest);
}
