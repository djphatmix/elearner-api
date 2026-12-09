package ls.co.elearner.term.service;

import java.util.List;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.entity.Term;

public interface TermService {

    Term createTerm(CreateTermRequest request);

    Term getTerm(Long id);

    List<Term> listTerms(Integer year);
}
