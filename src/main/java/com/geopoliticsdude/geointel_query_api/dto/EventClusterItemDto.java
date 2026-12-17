package com.geopoliticsdude.geointel_query_api.dto;

import java.time.Instant;

/** Lightweight map marker payload. */
public record EventClusterItemDto(
		String id,
		double lat,
		double lng,
		String severity,
		String title,
		String locationName,
		Instant occurredAt) {
}
