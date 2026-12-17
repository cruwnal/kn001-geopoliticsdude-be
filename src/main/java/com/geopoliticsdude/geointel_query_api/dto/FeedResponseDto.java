package com.geopoliticsdude.geointel_query_api.dto;

import java.util.List;

/** One page of the cursor-paginated feed. {@code nextCursor} is {@code null} when {@code hasMore} is false. */
public record FeedResponseDto(List<GeoEventFeedItemDto> items, String nextCursor, boolean hasMore) {

	public FeedResponseDto {
		items = List.copyOf(items);
	}
}
