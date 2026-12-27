package com.geopoliticsdude.geointel_query_api.dto;

import java.time.Instant;

/**
 * Feed / breaking-ticker item. {@code lat}/{@code lng} are {@code null} for events that were not geocoded;
 * {@code occurredAt} is the event date at 00:00 UTC (the source data carries no time of day).
 */
public record GeoEventFeedItemDto(
		String id,
		String title,
		String severity,
		String regionCode,
		String countryCode,
		String locationName,
		Double lat,
		Double lng,
		Double goldsteinScale,
		Integer numSources,
		String sourceUrl,
		Instant occurredAt) {
}
