package com.geopoliticsdude.geointel_query_api.repository;

import com.geopoliticsdude.geointel_query_api.entity.GeoEventEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * Targeted read queries over the immutable {@link GeoEventEntity}.
 * The sentinels {@code 'GLOBAL'} (region) and {@code 'ALL'} (severity) disable the respective filter;
 * the service guarantees no parameter is ever {@code null}.
 */
public interface GeoEventRepository extends JpaRepository<GeoEventEntity, Long> {

	/** {@code between} also excludes events without coordinates (NULL never matches). */
	@Query("""
			select e from GeoEventEntity e
			where (:region = 'GLOBAL' or e.regionCode = :region)
			  and (:severity = 'ALL' or e.severity = :severity)
			  and e.longitude between :minLng and :maxLng
			  and e.latitude between :minLat and :maxLat
			order by e.eventDate desc, e.id desc
			""")
	List<GeoEventEntity> findGeocoded(
			@Param("region") String region,
			@Param("severity") String severity,
			@Param("minLng") double minLng,
			@Param("minLat") double minLat,
			@Param("maxLng") double maxLng,
			@Param("maxLat") double maxLat,
			Limit limit);

	/** Keyset page strictly after {@code (beforeDate, beforeId)} in {@code (event_date DESC, id DESC)} order. */
	@Query("""
			select e from GeoEventEntity e
			where (:region = 'GLOBAL' or e.regionCode = :region)
			  and (:severity = 'ALL' or e.severity = :severity)
			  and (e.eventDate < :beforeDate or (e.eventDate = :beforeDate and e.id < :beforeId))
			order by e.eventDate desc, e.id desc
			""")
	List<GeoEventEntity> findFeedBefore(
			@Param("region") String region,
			@Param("severity") String severity,
			@Param("beforeDate") LocalDate beforeDate,
			@Param("beforeId") long beforeId,
			Limit limit);

	/** Most widely reported first within the most recent days. */
	@Query("""
			select e from GeoEventEntity e
			where e.severity = :severity
			  and e.eventDate >= :since
			order by e.eventDate desc, e.numSources desc nulls last, e.id desc
			""")
	List<GeoEventEntity> findBySeveritySince(
			@Param("severity") String severity,
			@Param("since") LocalDate since,
			Limit limit);
}
