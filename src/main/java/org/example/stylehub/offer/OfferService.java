package org.example.stylehub.offer;

import org.example.stylehub.offer.dto.OfferRequest;
import org.example.stylehub.offer.dto.OfferResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Locale;

@Service
public class OfferService {

    private static final String DEFAULT_IMAGE_URL = "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=800&q=80";
    private static final String DEFAULT_BADGE_LABEL = "Featured";
    private static final String DEFAULT_BADGE_COLOR = "bg-indigo-50 text-indigo-600";

    private final OfferRepository offerRepository;

    public OfferService(OfferRepository offerRepository) {
        this.offerRepository = offerRepository;
    }

    public List<OfferResponse> findAll() {
        return offerRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public OfferResponse create(OfferRequest request) {
        Offer offer = new Offer();
        offer.setTitle(request.getTitle());
        offer.setCategory(request.getCategory());
        offer.setPrice(request.getPrice());
        offer.setOriginalPrice(request.getOriginalPrice());
        offer.setPromoCode(request.getPromoCode().toUpperCase(Locale.ROOT));
        offer.setDescription(request.getDescription());
        offer.setImageUrl(blankToDefault(request.getImageUrl(), DEFAULT_IMAGE_URL));
        offer.setBadgeLabel(blankToDefault(request.getBadgeLabel(), DEFAULT_BADGE_LABEL));
        offer.setBadgeColor(blankToDefault(request.getBadgeColor(), DEFAULT_BADGE_COLOR));
        Offer saved = offerRepository.save(offer);
        return toResponse(saved);
    }

    public OfferResponse update(Long id, OfferRequest request) {
        Offer offer = offerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer not found"));
        offer.setTitle(request.getTitle());
        offer.setCategory(request.getCategory());
        offer.setPrice(request.getPrice());
        offer.setOriginalPrice(request.getOriginalPrice());
        offer.setPromoCode(request.getPromoCode().toUpperCase(Locale.ROOT));
        offer.setDescription(request.getDescription());
        offer.setImageUrl(blankToDefault(request.getImageUrl(), DEFAULT_IMAGE_URL));
        offer.setBadgeLabel(blankToDefault(request.getBadgeLabel(), DEFAULT_BADGE_LABEL));
        offer.setBadgeColor(blankToDefault(request.getBadgeColor(), DEFAULT_BADGE_COLOR));
        Offer saved = offerRepository.save(offer);
        return toResponse(saved);
    }

    public void delete(Long id) {
        if (!offerRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer not found");
        }
        offerRepository.deleteById(id);
    }

    private OfferResponse toResponse(Offer offer) {
        OfferResponse response = new OfferResponse();
        response.setId(offer.getId());
        response.setTitle(offer.getTitle());
        response.setCategory(offer.getCategory());
        response.setPrice(offer.getPrice());
        response.setOriginalPrice(offer.getOriginalPrice());
        response.setPromoCode(offer.getPromoCode());
        response.setDescription(offer.getDescription());
        response.setImageUrl(offer.getImageUrl());
        response.setBadgeLabel(offer.getBadgeLabel());
        response.setBadgeColor(offer.getBadgeColor());
        response.setCreatedAt(offer.getCreatedAt());
        return response;
    }

    private String blankToDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value;
    }
}

