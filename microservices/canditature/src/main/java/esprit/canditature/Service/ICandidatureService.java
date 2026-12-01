package esprit.canditature.Service;

import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;

public interface ICandidatureService {


    CandidatureResponse add(CandidatureRequest request);
}
