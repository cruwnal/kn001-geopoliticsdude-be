package com.geopoliticsdude.geointel_query_api.service;

import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.FeedCursor;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import com.geopoliticsdude.geointel_query_api.entity.GeoEventEntity;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Entity to DTO mapping. The source table has no headline, so one is derived from the actors
 * (falling back to the location, then the event code).
 */
final class GeoEventMapper {

	private GeoEventMapper() {
	}

	static EventClusterItemDto toCluster(GeoEventEntity e) {
		// The repository only returns geocoded rows, so unboxing cannot fail.
		return new EventClusterItemDto(String.valueOf(e.getId()), e.getLatitude(), e.getLongitude(),
				e.getSeverity(), title(e), e.getLocationName(), occurredAt(e));
	}

	static GeoEventFeedItemDto toFeedItem(GeoEventEntity e) {
		return new GeoEventFeedItemDto(String.valueOf(e.getId()), title(e), e.getSeverity(), e.getRegionCode(),
				e.getCountryCode(), e.getLocationName(), e.getLatitude(), e.getLongitude(),
				e.getGoldsteinScale(), e.getNumSources(), e.getSourceUrl(), occurredAt(e));
	}

	static FeedCursor toCursor(GeoEventEntity e) {
		return new FeedCursor(e.getEventDate(), e.getId());
	}

	static String title(GeoEventEntity e) {
		String actor1 = blankToNull(e.getActor1Name());
		String actor2 = blankToNull(e.getActor2Name());
		if (actor1 != null && actor2 != null) {
			return actor1 + " – " + actor2;
		}
		if (actor1 != null || actor2 != null) {
			return actor1 != null ? actor1 : actor2;
		}
		String location = blankToNull(e.getLocationName());
		if (location != null) {
			return location;
		}
		String code = blankToNull(e.getEventCode());
		return code != null ? "Event " + code : "Unreported event";
	}

	private static Instant occurredAt(GeoEventEntity e) {
		return e.getEventDate().atStartOfDay(ZoneOffset.UTC).toInstant();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}
}
