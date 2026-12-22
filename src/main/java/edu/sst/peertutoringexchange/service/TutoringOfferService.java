package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TutoringOfferService {

    private final TutoringOfferRepository offers;
    private final TutorProfileService profileService;

    public TutoringOfferService(TutoringOfferRepository offers, TutorProfileService profileService) {
        this.offers = offers;
        this.profileService = profileService;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutorProfile owner = profileService.getEntity(request.ownerId());
        TutoringOffer offer = new TutoringOffer(
                request.title().trim(), request.description().trim(), Tags.normalize(request.tags()), owner);
        return toResponse(offers.save(offer));
    }

    public List<TutoringOfferResponse> findAll() {
        return offers.findAll().stream().map(TutoringOfferService::toResponse).toList();
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    /** PUT: overwrite every editable field (including the owner); the id never changes. */
    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getEntity(id);
        TutorProfile owner = profileService.getEntity(request.ownerId());
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setTags(Tags.normalize(request.tags()));
        offer.setOwner(owner);
        return toResponse(offers.save(offer));
    }

    /** PATCH: change only the fields that were supplied (null = not supplied). */
    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getEntity(id);
        if (request.title() != null) {
            offer.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            offer.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            offer.setTags(Tags.normalize(request.tags()));
        }
        if (request.ownerId() != null) {
            offer.setOwner(profileService.getEntity(request.ownerId()));
        }
        return toResponse(offers.save(offer));
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        return offers.findDistinctByTag(Tags.requireSearchTag(tag)).stream()
                .map(TutoringOfferService::toResponse).toList();
    }

    /** Lists an owner's offers; 404 if the profile does not exist (rather than an empty list). */
    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        if (!profileService.exists(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutor profile " + ownerId + " not found");
        }
        return offers.findByOwner_Id(ownerId).stream().map(TutoringOfferService::toResponse).toList();
    }

    private TutoringOffer getEntity(Long id) {
        return offers.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutoring offer " + id + " not found"));
    }

    private static TutoringOfferResponse toResponse(TutoringOffer o) {
        TutorProfile owner = o.getOwner();
        return new TutoringOfferResponse(o.getId(), o.getTitle(), o.getDescription(),
                Tags.sorted(o.getTags()), owner.getId(), owner.getName());
    }
}
