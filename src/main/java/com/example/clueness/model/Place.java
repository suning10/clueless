package com.example.clueness.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Place(
        String id,
        DisplayName displayName,
        String formattedAddress,
        Double rating,
        String priceLevel,
        Location location
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DisplayName(String text) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Location(double latitude, double longitude) {}
}
