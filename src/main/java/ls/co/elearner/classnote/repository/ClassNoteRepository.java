package ls.co.elearner.classnote.repository;

import ls.co.elearner.classnote.entity.ClassNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClassNoteRepository extends JpaRepository<ClassNote, Long> {

    List<ClassNote> findByGroupIdOrderByCreatedAtDesc(Long groupId);
}
