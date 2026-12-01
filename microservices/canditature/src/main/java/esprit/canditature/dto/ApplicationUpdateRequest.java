package esprit.canditature.dto;

import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record ApplicationUpdateRequest(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") String motivation,
        LocalDate applicationDate) {
}
