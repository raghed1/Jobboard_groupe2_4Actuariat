package esprit.canditature.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;


@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApplicationResponse(Long id, Long candidateId, Long jobId,
                                  String motivation, LocalDate applicationDate,
                                  Candidate candidate, JobDto job) {
}
