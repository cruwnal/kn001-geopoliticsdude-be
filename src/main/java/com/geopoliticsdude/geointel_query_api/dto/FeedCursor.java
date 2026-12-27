package com.geopoliticsdude.geointel_query_api.dto;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Keyset position in the feed, ordered by {@code (event_date DESC, id DESC)}.
 * <p>
 * {@code event_date} has day granularity, so thousands of rows share it; the id breaks ties and
 * guarantees no row is skipped or repeated between pages. Wire format: {@code yyyy-MM-dd:id}.
 * <p>
 * {@link #valueOf(String)} is picked up by Spring's conversion service, so a malformed cursor
 * surfaces as a 400 without any controller code.
 */
public record FeedCursor(LocalDate eventDate, long id) {

	private static final Pattern FORMAT = Pattern.compile("(\\d{4}-\\d{2}-\\d{2}):(\\d{1,18})");

	/** Sorts before every real event; used when the client sends no cursor. */
	public static final FeedCursor START = new FeedCursor(LocalDate.of(9999, 12, 31), Long.MAX_VALUE);

	public static FeedCursor valueOf(String value) {
		var matcher = FORMAT.matcher(value);
		if (!matcher.matches()) {
			throw new IllegalArgumentException("Invalid cursor");
		}
		try {
			return new FeedCursor(LocalDate.parse(matcher.group(1)), Long.parseLong(matcher.group(2)));
		}
		catch (DateTimeException ex) {
			throw new IllegalArgumentException("Invalid cursor", ex);
		}
	}

	@Override
	public String toString() {
		return eventDate + ":" + id;
	}
}
