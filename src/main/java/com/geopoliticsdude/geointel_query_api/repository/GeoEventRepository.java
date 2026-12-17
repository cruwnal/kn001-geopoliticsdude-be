package com.geopoliticsdude.geointel_query_api.repository;

import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import com.geopoliticsdude.geointel_query_api.entity.GeoEventEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

/**
 * Targeted read queries that project straight into DTOs (no entity hydration).
 * The sentinels {@code 'GLOBAL'} (region) and {@code 'ALL'} (severity) disable the respective filter;
 * the service guarantees no parameter is ever {@code null}.
 */
public interface GeoEventRepository extends JpaRepository<GeoEventEntity, String> {

	@Query("""
			select new com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto(
			    e.id, e.lat, e.lng, e.severity, e.title, e.locationName, e.occurredAt)
			from GeoEventEntity e
			where (:region = 'GLOBAL' or e.regionCode = :region)
			  and (:severity = 'ALL' or e.severity = :severity)
			  and e.lng between :minLng and :maxLng
			  and e.lat between :minLat and :maxLat
			order by e.occurredAt desc
			""")
	List<EventClusterItemDto> findClusterItems(
			@Param("region") String region,
			@Param("severity") String severity,
			@Param("minLng") double minLng,
			@Param("minLat") double minLat,
			@Param("maxLng") double maxLng,
			@Param("maxLat") double maxLat,
			Limit limit);

	@Query("""
			select new com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto(
			    e.id, e.title, e.summary, e.severity, e.regionCode, e.locationName,
			    e.lat, e.lng, e.goldsteinScale, e.sourceUrl, e.sourceDomain, e.occurredAt)
			from GeoEventEntity e
			where (:region = 'GLOBAL' or e.regionCode = :region)
			  and (:severity = 'ALL' or e.severity = :severity)
			  and e.occurredAt < :before
			order by e.occurredAt desc
			""")
	List<GeoEventFeedItemDto> findFeedItemsBefore(
			@Param("region") String region,
			@Param("severity") String severity,
			@Param("before") Instant before,
			Limit limit);

	@Query("""
			select new com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto(
			    e.id, e.title, e.summary, e.severity, e.regionCode, e.locationName,
			    e.lat, e.lng, e.goldsteinScale, e.sourceUrl, e.sourceDomain, e.occurredAt)
			from GeoEventEntity e
			where e.severity = :severity
			  and e.occurredAt >= :since
			order by e.occurredAt desc
			""")
	List<GeoEventFeedItemDto> findBySeveritySince(
			@Param("severity") String severity,
			@Param("since") Instant since,
			Limit limit);
}
