package com.geopoliticsdude.geointel_query_api.service;

import com.geopoliticsdude.geointel_query_api.config.RedisCacheConfig;
import com.geopoliticsdude.geointel_query_api.dto.BoundingBox;
import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import com.geopoliticsdude.geointel_query_api.repository.GeoEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Read use-cases. Inputs are already validated by the web layer; {@code region}/{@code severity}
 * use the {@code GLOBAL}/{@code ALL} sentinels understood by {@link GeoEventRepository}.
 * <p>
 * {@code sync = true} makes concurrent misses on the same key load once (cache-stampede protection).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GeoEventReadService {

	/** Hard cap so a world-wide viewport can never pull the whole table. */
	static final int MAX_CLUSTER_MARKERS = 2_000;
	static final int BREAKING_LIMIT = 10;
	static final Duration BREAKING_WINDOW = Duration.ofHours(12);
	private static final String CRITICAL = "CRITICAL";
	/** Stands in for "no cursor" so the first page uses the same query as every other page. */
	private static final Instant FAR_FUTURE = Instant.parse("9999-12-31T00:00:00Z");

	private final GeoEventRepository repository;

	@Cacheable(cacheNames = RedisCacheConfig.CLUSTERS, sync = true,
			key = "#region + ':' + #severity + ':' + #bbox")
	public List<EventClusterItemDto> findClusters(String region, String severity, BoundingBox bbox) {
		return repository.findClusterItems(region, severity,
				bbox.minLng(), bbox.minLat(), bbox.maxLng(), bbox.maxLat(),
				Limit.of(MAX_CLUSTER_MARKERS));
	}

	@Cacheable(cacheNames = RedisCacheConfig.FEED, sync = true,
			key = "#region + ':' + #severity + ':' + #cursor + ':' + #limit")
	public FeedResponseDto findFeed(String region, String severity, Instant cursor, int limit) {
		// Fetch one extra row to learn whether another page exists without a COUNT query.
		List<GeoEventFeedItemDto> rows = repository.findFeedItemsBefore(
				region, severity, cursor == null ? FAR_FUTURE : cursor, Limit.of(limit + 1));

		boolean hasMore = rows.size() > limit;
		List<GeoEventFeedItemDto> items = hasMore ? rows.subList(0, limit) : rows;
		String nextCursor = hasMore ? items.getLast().occurredAt().toString() : null;
		return new FeedResponseDto(items, nextCursor, hasMore);
	}

	@Cacheable(cacheNames = RedisCacheConfig.BREAKING, sync = true, key = "'top10'")
	public List<GeoEventFeedItemDto> findBreaking() {
		return repository.findBySeveritySince(CRITICAL, Instant.now().minus(BREAKING_WINDOW), Limit.of(BREAKING_LIMIT));
	}
}
