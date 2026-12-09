package ls.co.elearner.nextofkin.service;

import ls.co.elearner.nextofkin.dto.CreateNextOfKinRequest;
import ls.co.elearner.nextofkin.dto.UpdateNextOfKinRequest;
import ls.co.elearner.nextofkin.entity.NextOfKin;

import java.util.List;

public interface NextOfKinService {

    void addNextOfKin(Long learnerId, CreateNextOfKinRequest createNextOfKinRequest);

    List<NextOfKin> listNextOfKin(Long learnerId);

    void updateNextOfKin(Long learnerId, Long nextOfKinId, UpdateNextOfKinRequest updateNextOfKinRequest);

    void deleteNextOfKin(Long learnerId, Long nextOfKinId);
}
