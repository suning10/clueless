package com.example.clueness.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NearbyRestaurantsResponse(List<Place> places) {}
