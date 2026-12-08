package esprit.canditature.service;

import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.Repository.CandidatureRepository;
import esprit.canditature.dto.ApplicationRequest;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdateRequest;
import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.JobDto;
import esprit.canditature.entity.Application;
import esprit.canditature.exception.BadRequestException;
import esprit.canditature.exception.ConflictException;
import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.service.ICandidatureService;
import feign.FeignException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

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
    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long candidateId, Long jobId) {
        List<Application> applications;
        if (candidateId != null && jobId != null) {
            applications = repository.findByCandidateIdAndJobId(candidateId, jobId);
        } else if (candidateId != null) {
            applications = repository.findByCandidateId(candidateId);
        } else if (jobId != null) {
            applications = repository.findByJobId(jobId);
        } else {
            applications = repository.findAll();
        }
        return applications.stream().map(a -> toResponse(a, null, null)).toList();
    }


    @Override
    public ApplicationResponse findById(Long id) {
        Application application = getOrThrow(id);
        Candidate candidate = fetchCandidate(application.getCandidateId());
        JobDto job = fetchJob(application.getJobId());
        return toResponse(application, candidate, job);
    }

    @Override
    public ApplicationResponse create(ApplicationRequest request) {

        Candidate candidate = fetchCandidate(request.candidateId());


        JobDto job = fetchJob(request.jobId());


        if (!Boolean.TRUE.equals(job.available())) {
            throw new ConflictException("Le job " + job.id() + " n'est plus disponible");
        }


        if (repository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ConflictException("Le candidat " + request.candidateId()
                    + " a deja postule au job " + request.jobId());
        }


        checkNotInFuture(request.applicationDate());

        Application application = new Application();
        application.setCandidateId(request.candidateId());
        application.setJobId(request.jobId());
        application.setMotivation(request.motivation());
        application.setApplicationDate(request.applicationDate());

        try {
            Application saved = repository.saveAndFlush(application);
            return toResponse(saved, candidate, job);
        } catch (DataIntegrityViolationException e) {

            throw new ConflictException("Le candidat " + request.candidateId()
                    + " a deja postule au job " + request.jobId());
        }
    }

    @Override
    @Transactional
    public ApplicationResponse update(Long id, ApplicationUpdateRequest request) {
        Application application = getOrThrow(id);
        if (request.motivation() != null) {
            application.setMotivation(request.motivation());
        }
        if (request.applicationDate() != null) {
            checkNotInFuture(request.applicationDate());
            application.setApplicationDate(request.applicationDate());
        }
        return toResponse(repository.save(application), null, null);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private Application getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature " + id + " introuvable"));
    }

    private Candidate fetchCandidate(Long candidateId) {
        try {
            return candidatClient.findById(candidateId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Candidat " + candidateId + " introuvable");
        }
    }

    private JobDto fetchJob(Long jobId) {
        try {
            return jobClient.findById(jobId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Job " + jobId + " introuvable");
        }
    }

    private void checkNotInFuture(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new BadRequestException("applicationDate ne peut pas etre dans le futur");
        }
    }

    private ApplicationResponse toResponse(Application a, Candidate candidate, JobDto job) {
        return new ApplicationResponse(a.getId(), a.getCandidateId(), a.getJobId(),
                a.getMotivation(), a.getApplicationDate(), candidate, job);
    }
}
