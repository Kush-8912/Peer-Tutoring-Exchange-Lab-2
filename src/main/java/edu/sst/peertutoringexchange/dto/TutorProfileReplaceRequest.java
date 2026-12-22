package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PUT /api/profiles/{id}: the full editable state. name, email and tags are required
 * (tags may be an empty list); an omitted or null bio clears the bio.
 */
public record TutorProfileReplaceRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 2000) String bio,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags) {
}
