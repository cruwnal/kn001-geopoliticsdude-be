package com.geopoliticsdude.geointel_query_api.dto;

import java.time.Instant;

/** Lightweight map marker payload. Only geocoded events are ever returned, so lat/lng are never null. */
public record EventClusterItemDto(
		String id,
		double lat,
		double lng,
		String severity,
		String title,
		String locationName,
		Instant occurredAt) {
}
