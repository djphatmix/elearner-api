package ls.co.elearner.term.service;

import java.util.List;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.mapper.TermMapper;
import ls.co.elearner.term.repository.TermRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TermServiceImpl implements TermService {

    private final TermRepository termRepository;

    public TermServiceImpl(TermRepository termRepository) {
        this.termRepository = termRepository;
    }

    @Override
    @Transactional
    public Term createTerm(CreateTermRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new ApiException("Term end date cannot be before start date", HttpStatus.BAD_REQUEST);
        }
        if (termRepository.existsOverlapping(request.year(), request.startDate(), request.endDate())) {
            throw new ApiException("Term dates overlap with an existing term", HttpStatus.CONFLICT);
        }
        return termRepository.save(TermMapper.toEntity(request));
    }

    @Override
    @Transactional(readOnly = true)
    public Term getTerm(Long id) {
        return termRepository.findById(id)
                .orElseThrow(() -> new ApiException("Term not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Term> listTerms(Integer year) {
        if (year == null) {
            return termRepository.findAll(Sort.by("startDate"));
        }
        return termRepository.findByYear(year, Sort.by("startDate"));
    }
}
