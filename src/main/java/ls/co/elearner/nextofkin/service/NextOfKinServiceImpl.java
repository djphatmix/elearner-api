package ls.co.elearner.nextofkin.service;

import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.service.LearnerService;
import ls.co.elearner.nextofkin.dto.CreateNextOfKinRequest;
import ls.co.elearner.nextofkin.dto.UpdateNextOfKinRequest;
import ls.co.elearner.nextofkin.entity.NextOfKin;
import ls.co.elearner.nextofkin.repository.NextOfKinRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NextOfKinServiceImpl implements NextOfKinService {

    private final NextOfKinRepository nextOfKinRepository;
    private final LearnerService learnerService;

    public NextOfKinServiceImpl(NextOfKinRepository nextOfKinRepository,
                                 LearnerService learnerService) {
        this.nextOfKinRepository = nextOfKinRepository;
        this.learnerService = learnerService;
    }

    @Override
    @Transactional
    public void addNextOfKin(Long learnerId, CreateNextOfKinRequest createNextOfKinRequest) {
        Learner learner = learnerService.getLearner(learnerId);

        NextOfKin nextOfKin = new NextOfKin();
        nextOfKin.setLearner(learner);
        nextOfKin.setFullName(createNextOfKinRequest.fullName());
        nextOfKin.setRelationship(createNextOfKinRequest.relationship());
        nextOfKin.setContactNumber(createNextOfKinRequest.contactNumber());
        nextOfKin.setAlternateContactNumber(createNextOfKinRequest.alternateContactNumber());
        nextOfKin.setEmailAddress(createNextOfKinRequest.emailAddress());
        nextOfKin.setAddress(createNextOfKinRequest.address());

        nextOfKinRepository.save(nextOfKin);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NextOfKin> listNextOfKin(Long learnerId) {
        return nextOfKinRepository.findByLearnerId(learnerId);
    }

    @Override
    @Transactional
    public void updateNextOfKin(Long learnerId, Long nextOfKinId, UpdateNextOfKinRequest updateNextOfKinRequest) {
        NextOfKin nextOfKin = getNextOfKin(learnerId, nextOfKinId);

        if (updateNextOfKinRequest.fullName() != null) {
            nextOfKin.setFullName(updateNextOfKinRequest.fullName());
        }
        if (updateNextOfKinRequest.relationship() != null) {
            nextOfKin.setRelationship(updateNextOfKinRequest.relationship());
        }
        if (updateNextOfKinRequest.contactNumber() != null) {
            nextOfKin.setContactNumber(updateNextOfKinRequest.contactNumber());
        }
        if (updateNextOfKinRequest.alternateContactNumber() != null) {
            nextOfKin.setAlternateContactNumber(updateNextOfKinRequest.alternateContactNumber());
        }
        if (updateNextOfKinRequest.emailAddress() != null) {
            nextOfKin.setEmailAddress(updateNextOfKinRequest.emailAddress());
        }
        if (updateNextOfKinRequest.address() != null) {
            nextOfKin.setAddress(updateNextOfKinRequest.address());
        }

        nextOfKinRepository.save(nextOfKin);
    }

    @Override
    @Transactional
    public void deleteNextOfKin(Long learnerId, Long nextOfKinId) {
        NextOfKin nextOfKin = getNextOfKin(learnerId, nextOfKinId);
        nextOfKinRepository.delete(nextOfKin);
    }

    private NextOfKin getNextOfKin(Long learnerId, Long nextOfKinId) {
        NextOfKin nextOfKin = nextOfKinRepository.findById(nextOfKinId)
                .orElseThrow(() -> new ApiException("Next of kin with id " + nextOfKinId + " not found", HttpStatus.NOT_FOUND));

        if (!nextOfKin.getLearner().getId().equals(learnerId)) {
            throw new ApiException("Next of kin with id " + nextOfKinId + " not found", HttpStatus.NOT_FOUND);
        }

        return nextOfKin;
    }
}
