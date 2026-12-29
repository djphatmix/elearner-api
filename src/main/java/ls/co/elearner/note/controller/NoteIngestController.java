package ls.co.elearner.note.controller;

import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.note.dto.IngestNoteRequest;
import ls.co.elearner.note.dto.RenameTopicsRequest;
import ls.co.elearner.note.dto.SearchRequest;
import ls.co.elearner.note.service.NoteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Teacher notes for the shared knowledge base. Ingest is checked against the signed-in teacher's own note.
 * Delete, rename and search still take the school from the request.
 */
@RestController
@RequestMapping("/api/notes")
public class NoteIngestController {

    private final NoteService noteService;

    public NoteIngestController(NoteService noteService) {
        this.noteService = noteService;
    }

    /**
     * Adds or replaces a note's content. Send the text, an S3 object key of a txt/pdf/doc/docx file, or both.
     * The file is read from S3 in memory only.
     */
    @PostMapping(path = "/ingest", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> ingestNote(@RequestBody IngestNoteRequest ingestNoteRequest) {
        AuthenticatedUser caller = AuthContext.get();
        if (caller == null) {
            throw new ApiException("Sign in to ingest notes", HttpStatus.UNAUTHORIZED);
        }
        return noteService.ingestNoteIntoKnowledgeBase(caller, ingestNoteRequest);
    }

    /** Removes everything ingested for one note. */
    @DeleteMapping("/{noteId}")
    public Map<String, Object> deleteNote(@PathVariable String noteId, @RequestParam String schoolId) {
        return noteService.deleteNoteFromKnowledgeBase(schoolId, noteId);
    }

    /** Re-files what was ingested under a subject's topics under new names (an admin renamed or merged topics). */
    @PostMapping(path = "/topics/rename", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> renameSubjectTopics(@RequestBody RenameTopicsRequest renameTopicsRequest) {
        return noteService.renameSubjectTopicsInKnowledgeBase(renameTopicsRequest);
    }

    /** The chunks closest to a question that the asker may see: same school, their grade level or lower. */
    @PostMapping(path = "/search", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> searchKnowledgeBase(@RequestBody SearchRequest searchRequest) {
        return noteService.searchKnowledgeBaseForQuestion(searchRequest);
    }
}
