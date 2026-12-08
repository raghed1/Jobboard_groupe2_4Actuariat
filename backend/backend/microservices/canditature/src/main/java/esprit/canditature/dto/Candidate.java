package esprit.canditature.dto;

import org.springframework.ws.soap.addressing.server.annotation.Address;

public record Candidate(Long id, String firstname, String lastname, String email,
                        Address address) {
}
