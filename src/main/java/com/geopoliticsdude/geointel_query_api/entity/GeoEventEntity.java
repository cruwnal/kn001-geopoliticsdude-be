package com.geopoliticsdude.geointel_query_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.LocalDate;

/**
 * Read-only view of the {@code geo_events} table, which is owned and written by the Ingestion Worker
 * (see its {@code schema.sql}). Only the columns this service reads are mapped.
 * {@code latitude}/{@code longitude} are nullable because not every GDELT event is geocoded.
 */
@Entity
@Immutable
@Table(name = "geo_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GeoEventEntity {

	@Id
	private Long id;

	@Column(name = "event_date", nullable = false)
	private LocalDate eventDate;

	@Column(name = "event_code", length = 4)
	private String eventCode;

	@Column(name = "country_code", length = 2)
	private String countryCode;

	@Column(name = "region_code", nullable = false, length = 8)
	private String regionCode;

	@Column(nullable = false, length = 8)
	private String severity;

	@Column(name = "actor1_name")
	private String actor1Name;

	@Column(name = "actor2_name")
	private String actor2Name;

	@Column(name = "goldstein_scale")
	private Double goldsteinScale;

	@Column(name = "num_sources")
	private Integer numSources;

	private Double latitude;

	private Double longitude;

	@Column(name = "location_name")
	private String locationName;

	@Column(name = "source_url", length = 2048)
	private String sourceUrl;
}
