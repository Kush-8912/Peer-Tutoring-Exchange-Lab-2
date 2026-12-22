package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class TutorProfileService {

    private final TutorProfileRepository profiles;

    public TutorProfileService(TutorProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, null);
        TutorProfile profile = new TutorProfile(
                request.name().trim(), email, request.bio(), Tags.normalize(request.tags()));
        return toResponse(profiles.save(profile));
    }

    public List<TutorProfileResponse> findAll() {
        return profiles.findAll().stream().map(TutorProfileService::toResponse).toList();
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    /** PUT: overwrite every editable field; the generated id never changes. */
    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getEntity(id);
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, id);
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio());
        profile.setTags(Tags.normalize(request.tags()));
        return toResponse(profiles.save(profile));
    }

    /** PATCH: change only the fields that were supplied (null = not supplied). */
    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getEntity(id);
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.bio() != null) {
            profile.setBio(request.bio().isBlank() ? null : request.bio());
        }
        if (request.tags() != null) {
            profile.setTags(Tags.normalize(request.tags()));
        }
        return toResponse(profiles.save(profile));
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(Tags.requireSearchTag(tag)).stream()
                .map(TutorProfileService::toResponse).toList();
    }

    /** Used by the offer service to verify that an owner exists. */
    TutorProfile getEntity(Long id) {
        return profiles.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutor profile " + id + " not found"));
    }

    boolean exists(Long id) {
        return profiles.existsById(id);
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profiles.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Contact email " + email + " is already used by another profile");
                });
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static TutorProfileResponse toResponse(TutorProfile p) {
        return new TutorProfileResponse(p.getId(), p.getName(), p.getEmail(), p.getBio(), Tags.sorted(p.getTags()));
    }
}
