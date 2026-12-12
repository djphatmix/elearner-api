package ls.co.elearner.term.service;

import java.util.List;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.dto.UpdateTermRequest;
import ls.co.elearner.term.entity.Term;

public interface TermService {

    Term createTerm(CreateTermRequest request);

    Term getTerm(Long id);

    List<Term> listTerms(Long accountId, Integer year);

    Term updateTerm(Long id, UpdateTermRequest request);

    void deleteTerm(Long id, Long accountId);
}
