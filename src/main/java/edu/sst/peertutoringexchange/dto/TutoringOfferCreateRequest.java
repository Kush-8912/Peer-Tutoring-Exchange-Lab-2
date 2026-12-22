package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** POST /api/listings. ownerId must reference an existing tutor profile (else 404). */
public record TutoringOfferCreateRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
        @NotNull @Positive Long ownerId) {
}
