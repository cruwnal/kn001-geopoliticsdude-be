package com.geopoliticsdude.geointel_query_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * Read-only view of the {@code geo_events} table, which is owned and written by the Ingestion Worker.
 * Only the columns this service reads are mapped ({@code geom} and {@code created_at} are not needed).
 */
@Entity
@Immutable
@Table(name = "geo_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GeoEventEntity {

	@Id
	@Column(length = 64)
	private String id;

	@Column(nullable = false)
	private String title;

	private String summary;

	@Column(nullable = false, length = 16)
	private String severity;

	@Column(name = "region_code", nullable = false, length = 16)
	private String regionCode;

	@Column(name = "location_name")
	private String locationName;

	@Column(nullable = false)
	private double lat;

	@Column(nullable = false)
	private double lng;

	@Column(name = "goldstein_scale")
	private Float goldsteinScale;

	@Column(name = "source_url")
	private String sourceUrl;

	@Column(name = "source_domain")
	private String sourceDomain;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;
}
