package com.geopoliticsdude.geointel_query_api.dto;

/**
 * Map viewport. Parsed from {@code minLng,minLat,maxLng,maxLat}.
 * <p>
 * {@link #valueOf(String)} is picked up by Spring's conversion service, so an invalid value
 * surfaces as a 400 without any controller code. Antimeridian-crossing boxes are not supported.
 */
public record BoundingBox(double minLng, double minLat, double maxLng, double maxLat) {

	public static final BoundingBox WORLD = new BoundingBox(-180, -90, 180, 90);

	public BoundingBox {
		// Written as negated "in range" checks so NaN is rejected as well.
		if (!(minLng >= -180 && maxLng <= 180 && minLat >= -90 && maxLat <= 90
				&& minLng <= maxLng && minLat <= maxLat)) {
			throw new IllegalArgumentException("Invalid bounding box");
		}
	}

	public static BoundingBox valueOf(String value) {
		String[] parts = value.split(",", -1);
		if (parts.length != 4) {
			throw new IllegalArgumentException("Invalid bounding box");
		}
		return new BoundingBox(
				Double.parseDouble(parts[0].trim()),
				Double.parseDouble(parts[1].trim()),
				Double.parseDouble(parts[2].trim()),
				Double.parseDouble(parts[3].trim()));
	}

	/**
	 * Expands this box outward to the grid of {@code 360 / 2^zoom} degree cells, clamped to the world.
	 * {@code + 0.0} turns {@code -0.0} into {@code 0.0} so equal boxes always produce the same cache key.
	 */
	public BoundingBox snapOutward(int zoom) {
		double cell = 360.0 / (1L << zoom);
		return new BoundingBox(
				Math.max(-180, Math.floor(minLng / cell) * cell) + 0.0,
				Math.max(-90, Math.floor(minLat / cell) * cell) + 0.0,
				Math.min(180, Math.ceil(maxLng / cell) * cell) + 0.0,
				Math.min(90, Math.ceil(maxLat / cell) * cell) + 0.0);
	}
}
