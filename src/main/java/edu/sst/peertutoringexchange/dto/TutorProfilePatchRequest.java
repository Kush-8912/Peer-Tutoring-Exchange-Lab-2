package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PATCH /api/profiles/{id}: every field is optional. A field that is omitted or sent as
 * explicit null is left unchanged. Supplied values must still be valid (no blank name/email).
 * To clear the bio send "bio": ""; to clear tags send "tags": [].
 */
public record TutorProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 120) String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 254) String email,
        @Size(max = 2000) String bio,
        @Size(max = 20) List<@jakarta.validation.constraints.NotBlank @Size(max = 50) String> tags) {
}
