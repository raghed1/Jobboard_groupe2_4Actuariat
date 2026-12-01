package esprit.canditature.Service;

import esprit.canditature.FeignClient.CandidatClient;
import esprit.canditature.FeignClient.JobClient;
import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.dto.JobResponse;
import esprit.canditature.entity.Candidature;
import esprit.canditature.Repository.CandidatureRepository;
import org.springframework.stereotype.Service;

@Service
public class CandidatureService implements ICandidatureService {

    private final CandidatureRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public CandidatureService(CandidatureRepository repository,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    @Override
    public CandidatureResponse add(CandidatureRequest request) {

        Candidate candidate = CandidatClient.findById(request.candidateId());
        JobResponse job = jobClient.findById(request.jobId());

        Candidature candidature = new Candidature();
        candidature.setCandidateId(request.candidateId());
        candidature.setJobId(request.jobId());
        candidature.setMotivation(request.motivation());
        candidature.setApplicationDate(request.applicationDate());

        Candidature saved = repository.save(candidature);

        return toResponse(saved, candidate, job);
    }

    private CandidatureResponse toResponse(Candidature c, Candidate candidate, JobResponse job) {
        return new CandidatureResponse(
                c.getId(),
                c.getMotivation(),
                c.getApplicationDate(),
                candidate,
                job
        );
    }
}