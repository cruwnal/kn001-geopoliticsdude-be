package com.geopoliticsdude.geointel_query_api.service;

import com.geopoliticsdude.geointel_query_api.config.RedisCacheConfig;
import com.geopoliticsdude.geointel_query_api.dto.BoundingBox;
import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.FeedCursor;
import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import com.geopoliticsdude.geointel_query_api.entity.GeoEventEntity;
import com.geopoliticsdude.geointel_query_api.repository.GeoEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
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
	/**
	 * Events only carry a date, so "recent" means today and yesterday (UTC): the closest
	 * day-granular equivalent of "the last 12 hours" that never returns an empty ticker just after midnight.
	 */
	static final int BREAKING_WINDOW_DAYS = 1;
	private static final String CRITICAL = "CRITICAL";

	private final GeoEventRepository repository;

	@Cacheable(cacheNames = RedisCacheConfig.CLUSTERS, sync = true,
			key = "#region + ':' + #severity + ':' + #bbox")
	public List<EventClusterItemDto> findClusters(String region, String severity, BoundingBox bbox) {
		return repository.findGeocoded(region, severity,
						bbox.minLng(), bbox.minLat(), bbox.maxLng(), bbox.maxLat(),
						Limit.of(MAX_CLUSTER_MARKERS))
				.stream().map(GeoEventMapper::toCluster).toList();
	}

	@Cacheable(cacheNames = RedisCacheConfig.FEED, sync = true,
			key = "#region + ':' + #severity + ':' + #cursor + ':' + #limit")
	public FeedResponseDto findFeed(String region, String severity, FeedCursor cursor, int limit) {
		FeedCursor after = cursor == null ? FeedCursor.START : cursor;
		// Fetch one extra row to learn whether another page exists without a COUNT query.
		List<GeoEventEntity> rows = repository.findFeedBefore(
				region, severity, after.eventDate(), after.id(), Limit.of(limit + 1));

		boolean hasMore = rows.size() > limit;
		List<GeoEventEntity> page = hasMore ? rows.subList(0, limit) : rows;
		String nextCursor = hasMore ? GeoEventMapper.toCursor(page.getLast()).toString() : null;
		return new FeedResponseDto(page.stream().map(GeoEventMapper::toFeedItem).toList(), nextCursor, hasMore);
	}

	@Cacheable(cacheNames = RedisCacheConfig.BREAKING, sync = true, key = "'top10'")
	public List<GeoEventFeedItemDto> findBreaking() {
		LocalDate since = LocalDate.now(ZoneOffset.UTC).minusDays(BREAKING_WINDOW_DAYS);
		return repository.findBySeveritySince(CRITICAL, since, Limit.of(BREAKING_LIMIT))
				.stream().map(GeoEventMapper::toFeedItem).toList();
	}
}
