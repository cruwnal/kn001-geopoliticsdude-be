package com.geopoliticsdude.geointel_query_api.dto;

import java.time.Instant;

/** Feed / breaking-ticker item. */
public record GeoEventFeedItemDto(
		String id,
		String title,
		String summary,
		String severity,
		String regionCode,
		String locationName,
		double lat,
		double lng,
		Float goldsteinScale,
		String sourceUrl,
		String sourceDomain,
		Instant occurredAt) {
}
