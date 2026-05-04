package com.example.clueness.service;

import com.example.clueness.exception.QuotaExceededException;
import com.example.clueness.model.NearbyRestaurantsResponse;
import com.example.clueness.model.Place;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class GooglePlacesService {

    private static final String NEARBY_SEARCH_URL = "https://places.googleapis.com/v1/places:searchNearby";
    private static final String FIELD_MASK =
            "places.id,places.displayName,places.formattedAddress,places.rating,places.priceLevel,places.location";

    private final RestTemplate restTemplate;
    private final String apiKey;

    public GooglePlacesService(RestTemplate restTemplate,
                               @Value("${google.places.api-key}") String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
    }

    // CircuitBreaker wraps Retry per aspect order config.
    // QuotaExceededException (429) skips retry and is counted as a failure by the breaker.
    // 5xx errors are retried up to 3 times before the breaker records the failure.
    @RateLimiter(name = "googlePlaces")
    @CircuitBreaker(name = "googlePlaces")
    @Retry(name = "googlePlaces")
    public List<Place> searchNearbyRestaurants(double latitude, double longitude,
                                               double radiusMeters, int maxResults) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Goog-Api-Key", apiKey);
        headers.set("X-Goog-FieldMask", FIELD_MASK);

        Map<String, Object> body = Map.of(
                "includedTypes", List.of("restaurant"),
                "maxResultCount", maxResults,
                "locationRestriction", Map.of(
                        "circle", Map.of(
                                "center", Map.of("latitude", latitude, "longitude", longitude),
                                "radius", radiusMeters
                        )
                )
        );

        try {
            ResponseEntity<NearbyRestaurantsResponse> response = restTemplate.exchange(
                    NEARBY_SEARCH_URL,
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    NearbyRestaurantsResponse.class
            );
            NearbyRestaurantsResponse result = response.getBody();
            return result != null && result.places() != null ? result.places() : List.of();
        } catch (HttpClientErrorException.TooManyRequests e) {
            // Monthly quota exhausted — retrying won't help, so we throw a dedicated
            // exception that the retry config is set to ignore.
            throw new QuotaExceededException("Google Places API quota exceeded", e);
        }
    }
}
