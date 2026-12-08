package esprit.canditature.Repository;

import esprit.canditature.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidatureRepository
        extends JpaRepository<Application, Long> {

    List<Application> findByCandidateId(Long candidateId);

    List<Application> findByJobId(Long jobId);

    List<Application> findByCandidateIdAndJobId(
            Long candidateId, Long jobId);

    boolean existsByCandidateIdAndJobId(
            Long candidateId, Long jobId);
}