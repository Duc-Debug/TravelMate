package vn.travelmate.adapter.in.web.dto;

import java.util.List;

public record ItineraryGenerateRequest(ItineraryCheckRequest.Fixture fixture, List<String> rankedAttractionIds) {}
