package com.example.clueness.controller;

import com.example.clueness.exception.QuotaExceededException;
import com.example.clueness.model.Place;
import com.example.clueness.service.GooglePlacesService;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final GooglePlacesService googlePlacesService;

    public RestaurantController(GooglePlacesService googlePlacesService) {
        this.googlePlacesService = googlePlacesService;
    }

    /**
     * GET /api/restaurants/nearby?latitude=37.77&longitude=-122.41&radius=500&maxResults=20
     *
     * radius: search radius in metres (1–50 000, default 500)
     * maxResults: number of results to return (1–20, default 20)
     */
    @GetMapping("/nearby")
    public ResponseEntity<?> getNearbyRestaurants(
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(defaultValue = "500") double radius,
            @RequestParam(defaultValue = "20") int maxResults) {

        if (radius <= 0 || radius > 50_000) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "radius must be between 1 and 50000 metres"));
        }
        if (maxResults < 1 || maxResults > 20) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "maxResults must be between 1 and 20"));
        }

        try {
            List<Place> restaurants = googlePlacesService
                    .searchNearbyRestaurants(latitude, longitude, radius, maxResults);
            return ResponseEntity.ok(Map.of("count", restaurants.size(), "restaurants", restaurants));

        } catch (RequestNotPermitted e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many requests. Please slow down and try again."));

        } catch (QuotaExceededException e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Monthly API quota exceeded. Please try again later."));

        } catch (CallNotPermittedException e) {
            // Circuit breaker is open — Google service is considered unavailable
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Restaurant search is temporarily unavailable. Please try again shortly."));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Unable to reach restaurant search service."));
        }
    }
}
