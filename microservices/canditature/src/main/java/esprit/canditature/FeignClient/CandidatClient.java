package esprit.canditature.FeignClient;

import esprit.canditature.dto.Candidate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name="CANDIDAT")

public interface CandidatClient {
    static Candidate findById(Long aLong) {
    }

    @GetMapping("/mic1/candidates/{id}")
    Candidate findByID(@PathVariable("id") long id);
}
