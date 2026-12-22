package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PATCH /api/listings/{id}: every field is optional. Omitted or explicit-null fields are
 * left unchanged. Send "tags": [] to clear tags. A supplied ownerId must exist (else 404).
 */
public record TutoringOfferPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 150) String title,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
        @Positive Long ownerId) {
}
