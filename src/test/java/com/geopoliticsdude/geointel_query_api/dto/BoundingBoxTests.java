package com.geopoliticsdude.geointel_query_api.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoundingBoxTests {

	@Test
	void parsesCommaSeparatedValues() {
		assertThat(BoundingBox.valueOf("-10.5, 20,30.25,40"))
				.isEqualTo(new BoundingBox(-10.5, 20, 30.25, 40));
	}

	@Test
	void rejectsMalformedOrOutOfRangeValues() {
		assertThatThrownBy(() -> BoundingBox.valueOf("1,2,3")).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> BoundingBox.valueOf("a,b,c,d")).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> BoundingBox.valueOf("0,0,181,10")).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> BoundingBox.valueOf("10,0,5,10")).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> BoundingBox.valueOf("NaN,0,5,10")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void snapOutwardAlignsToZoomGridAndStaysInsideTheWorld() {
		// zoom 2 => 90 degree cells
		assertThat(new BoundingBox(10, 5, 100, 50).snapOutward(2))
				.isEqualTo(new BoundingBox(0, 0, 180, 90));
		// zoom 0 => 360 degree cells anchored at 0, upper bounds clamped to the world
		assertThat(new BoundingBox(10, 5, 20, 6).snapOutward(0)).isEqualTo(new BoundingBox(0, 0, 180, 90));
		// negative coordinates snap down, lower bounds clamped to the world
		assertThat(new BoundingBox(-170, -80, -100, -10).snapOutward(0)).isEqualTo(new BoundingBox(-180, -90, 0, 0));
	}

	@Test
	void nearbyViewportsShareOneSnappedBox() {
		assertThat(new BoundingBox(10.1, 5.1, 80.2, 40.3).snapOutward(2))
				.isEqualTo(new BoundingBox(10.4, 5.9, 79.9, 41.0).snapOutward(2));
	}
}
