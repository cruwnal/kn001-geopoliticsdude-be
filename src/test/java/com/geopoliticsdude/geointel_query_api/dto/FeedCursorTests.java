package com.geopoliticsdude.geointel_query_api.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class FeedCursorTests {

	@Test
	void roundTripsThroughItsWireFormat() {
		FeedCursor cursor = new FeedCursor(LocalDate.of(2026, 1, 1), 42);

		assertThat(cursor).hasToString("2026-01-01:42");
		assertThat(FeedCursor.valueOf("2026-01-01:42")).isEqualTo(cursor);
	}

	@Test
	void rejectsMalformedCursors() {
		for (String bad : new String[] {"yesterday", "2026-01-01", "2026-01-01:", "2026-01-01:abc",
				"2026-13-45:1", "2026-01-01:-1", "2026-01-01:12345678901234567890", "2026-01-01T00:00:00Z"}) {
			assertThatIllegalArgumentException().as(bad).isThrownBy(() -> FeedCursor.valueOf(bad));
		}
	}
}
