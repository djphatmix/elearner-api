package ls.co.elearner.gradingscale.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.gradingscale.dto.GradeBandRequest;
import ls.co.elearner.gradingscale.entity.GradingScale;
import ls.co.elearner.gradingscale.mapper.GradingScaleMapper;
import ls.co.elearner.gradingscale.repository.GradingScaleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradingScaleServiceImpl implements GradingScaleService {

    private static final int MAX_LETTER_LENGTH = 3;

    private final GradingScaleRepository gradingScaleRepository;
    private final AccountService accountService;

    public GradingScaleServiceImpl(GradingScaleRepository gradingScaleRepository, AccountService accountService) {
        this.gradingScaleRepository = gradingScaleRepository;
        this.accountService = accountService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GradingScale> listGradingScale(Long accountId) {
        return gradingScaleRepository.findByAccountId(accountId, Sort.by(Sort.Direction.DESC, "minPercent"));
    }

    @Override
    @Transactional
    public List<GradingScale> replaceGradingScale(Long accountId, List<GradeBandRequest> bands) {
        accountService.getAccount(accountId);
        validate(bands);

        gradingScaleRepository.deleteByAccountId(accountId);
        gradingScaleRepository.flush();

        Instant now = Instant.now();
        List<GradingScale> saved = gradingScaleRepository.saveAll(
                bands.stream().map(band -> GradingScaleMapper.toEntity(accountId, band, now)).toList());
        return saved.stream()
                .sorted(Comparator.comparing(GradingScale::getMinPercent).reversed())
                .toList();
    }

    private void validate(List<GradeBandRequest> bands) {
        if (bands == null || bands.isEmpty()) {
            throw bad("Add at least one grade to the grading scale");
        }
        Set<String> letters = new HashSet<>();
        Set<Integer> percents = new HashSet<>();
        int lowest = Integer.MAX_VALUE;
        for (GradeBandRequest band : bands) {
            String letter = band.letter() == null ? "" : band.letter().trim();
            if (letter.isEmpty() || letter.length() > MAX_LETTER_LENGTH) {
                throw bad("Each grade needs a letter up to " + MAX_LETTER_LENGTH + " characters");
            }
            if (!letters.add(letter.toUpperCase(Locale.ROOT))) {
                throw bad("Grade letters must be unique");
            }
            if (!percents.add(band.minPercent())) {
                throw bad("Each grade must start at a different percentage");
            }
            lowest = Math.min(lowest, band.minPercent());
        }
        if (lowest != 0) {
            throw bad("The lowest grade must start at 0%");
        }
    }

    private static ApiException bad(String message) {
        return new ApiException(message, HttpStatus.BAD_REQUEST);
    }
}
