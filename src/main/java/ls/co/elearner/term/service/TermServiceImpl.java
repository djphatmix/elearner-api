package ls.co.elearner.term.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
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

    private static final LocalTime END_OF_DAY = LocalTime.of(23, 59, 59, 999_000_000);

    private final TermRepository termRepository;

    public TermServiceImpl(TermRepository termRepository) {
        this.termRepository = termRepository;
    }

    @Override
    @Transactional
    public Term createTerm(CreateTermRequest request) {
        LocalDateTime endDateTime = request.endDate() != null
                ? request.endDate().atTime(END_OF_DAY)
                : request.startDate().atTime(END_OF_DAY);
        if (endDateTime.isBefore(request.startDate().atStartOfDay())) {
            throw new ApiException("Term end date cannot be before start date", HttpStatus.BAD_REQUEST);
        }
        if (termRepository.existsOverlapping(request.year(), request.startDate(), endDateTime)) {
            throw new ApiException("Term dates overlap with an existing term", HttpStatus.CONFLICT);
        }
        return termRepository.save(TermMapper.toEntity(request, endDateTime));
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
