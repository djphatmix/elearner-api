package ls.co.elearner.parentlearner.service;

import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.parentlearner.entity.ParentLearner;
import ls.co.elearner.parentlearner.repository.ParentLearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ParentLearnerServiceImpl implements ParentLearnerService {

    private final ParentLearnerRepository parentLearnerRepository;
    private final LearnerRepository learnerRepository;
    private final ProfileRepository profileRepository;

    public ParentLearnerServiceImpl(ParentLearnerRepository parentLearnerRepository,
                                    LearnerRepository learnerRepository,
                                    ProfileRepository profileRepository) {
        this.parentLearnerRepository = parentLearnerRepository;
        this.learnerRepository = learnerRepository;
        this.profileRepository = profileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Learner> listChildren(Long parentProfileId) {
        return parentLearnerRepository.findByProfileId(parentProfileId).stream()
                .map(ParentLearner::getLearner)
                .toList();
    }

    @Override
    @Transactional
    public void linkChild(Long parentProfileId, Long learnerId) {
        if (parentLearnerRepository.findByProfileIdAndLearnerId(parentProfileId, learnerId).isPresent()) {
            return;
        }
        Profile parent = profileRepository.findById(parentProfileId)
                .orElseThrow(() -> new ApiException("Profile " + parentProfileId + " not found", HttpStatus.NOT_FOUND));
        Learner learner = learnerRepository.findById(learnerId)
                .orElseThrow(() -> new ApiException("Learner with id " + learnerId + " not found", HttpStatus.NOT_FOUND));
        ParentLearner link = new ParentLearner();
        link.setProfile(parent);
        link.setLearner(learner);
        parentLearnerRepository.save(link);
    }

    @Override
    @Transactional
    public void unlinkChild(Long parentProfileId, Long learnerId) {
        ParentLearner link = parentLearnerRepository.findByProfileIdAndLearnerId(parentProfileId, learnerId)
                .orElseThrow(() -> new ApiException("Parent is not linked to learner " + learnerId, HttpStatus.NOT_FOUND));
        parentLearnerRepository.delete(link);
    }
}
