package esprit.canditature.feignClient;


import esprit.canditature.dto.Candidate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "CANDIDAT-SERVICE")
public interface CandidatClient {

    @GetMapping("/api/candidats/{id}")
    Candidate findById(@PathVariable("id") Long id);
}