package com.geopoliticsdude.geointel_query_api.controller;

import com.geopoliticsdude.geointel_query_api.dto.BoundingBox;
import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.FeedCursor;
import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import com.geopoliticsdude.geointel_query_api.service.GeoEventReadService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP adapter only: allow-list validation and request normalisation, no business logic.
 * Constraint violations and unparsable values are turned into 400s by Spring MVC.
 */
@RestController
@RequestMapping("/api/v1/events")
@CrossOrigin(origins = {"http://127.0.0.1:3000", "http://localhost:3000"}, methods = RequestMethod.GET)
@RequiredArgsConstructor
public class GeoEventController {

	private static final String REGION = "GLOBAL|EEUR|MENA|SSA|INDO-PAC|AMER|CSA";
	private static final String SEVERITY = "ALL|CRITICAL|HIGH|ELEVATED|LOW";

	private final GeoEventReadService service;

	@GetMapping("/clusters")
	public List<EventClusterItemDto> clusters(
			@RequestParam(defaultValue = "GLOBAL") @Pattern(regexp = REGION) String region,
			@RequestParam(defaultValue = "ALL") @Pattern(regexp = SEVERITY) String severity,
			@RequestParam(required = false) BoundingBox bbox,
			@RequestParam(required = false) @Min(0) @Max(22) Integer zoom) {
		return service.findClusters(region, severity, viewport(bbox, zoom));
	}

	@GetMapping("/feed")
	public FeedResponseDto feed(
			@RequestParam(defaultValue = "GLOBAL") @Pattern(regexp = REGION) String region,
			@RequestParam(defaultValue = "ALL") @Pattern(regexp = SEVERITY) String severity,
			@RequestParam(required = false) FeedCursor cursor,
			@RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit) {
		return service.findFeed(region, severity, cursor, limit);
	}

	@GetMapping("/breaking")
	public List<GeoEventFeedItemDto> breaking() {
		return service.findBreaking();
	}

	/**
	 * Map panning produces a nearly unique bbox per request, which would defeat the cache.
	 * When the client sends a zoom level, the bbox is snapped outward to that zoom's grid so
	 * nearby viewports share one cache entry (the client may receive a few markers just outside its view).
	 */
	private static BoundingBox viewport(BoundingBox bbox, Integer zoom) {
		if (bbox == null) {
			return BoundingBox.WORLD;
		}
		return zoom == null ? bbox : bbox.snapOutward(zoom);
	}
}
