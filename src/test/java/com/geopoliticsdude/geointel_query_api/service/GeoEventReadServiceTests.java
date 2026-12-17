package com.geopoliticsdude.geointel_query_api.service;

import com.geopoliticsdude.geointel_query_api.dto.BoundingBox;
import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import com.geopoliticsdude.geointel_query_api.repository.GeoEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeoEventReadServiceTests {

	@Mock
	GeoEventRepository repository;

	@InjectMocks
	GeoEventReadService service;

	private static GeoEventFeedItemDto item(int i) {
		return new GeoEventFeedItemDto("id" + i, "t", null, "HIGH", "MENA", null, 0, 0, null, null, null,
				Instant.parse("2026-01-01T00:00:00Z").minusSeconds(i));
	}

	private static List<GeoEventFeedItemDto> items(int count) {
		return IntStream.range(0, count).mapToObj(GeoEventReadServiceTests::item).toList();
	}

	@Test
	void feedFetchesOneExtraRowAndReturnsCursorWhenMoreExist() {
		when(repository.findFeedItemsBefore(eq("MENA"), eq("ALL"), any(), eq(Limit.of(4)))).thenReturn(items(4));

		FeedResponseDto page = service.findFeed("MENA", "ALL", null, 3);

		assertThat(page.items()).hasSize(3);
		assertThat(page.hasMore()).isTrue();
		assertThat(page.nextCursor()).isEqualTo(item(2).occurredAt().toString());
	}

	@Test
	void feedLastPageHasNoCursor() {
		when(repository.findFeedItemsBefore(any(), any(), any(), any())).thenReturn(items(2));

		FeedResponseDto page = service.findFeed("GLOBAL", "ALL", Instant.parse("2026-01-01T00:00:00Z"), 3);

		assertThat(page.items()).hasSize(2);
		assertThat(page.hasMore()).isFalse();
		assertThat(page.nextCursor()).isNull();
	}

	@Test
	void breakingQueriesCriticalEventsFromTheLastTwelveHours() {
		Instant before = Instant.now();
		when(repository.findBySeveritySince(eq("CRITICAL"), any(), eq(Limit.of(10)))).thenReturn(items(1));

		assertThat(service.findBreaking()).hasSize(1);

		ArgumentCaptor<Instant> since = ArgumentCaptor.forClass(Instant.class);
		verify(repository).findBySeveritySince(eq("CRITICAL"), since.capture(), eq(Limit.of(10)));
		assertThat(Duration.between(since.getValue(), before)).isBetween(Duration.ofHours(12).minusSeconds(5), Duration.ofHours(12).plusSeconds(5));
	}

	@Test
	void clustersAreCappedAndUseTheBoundingBox() {
		List<EventClusterItemDto> expected = List.of(new EventClusterItemDto("1", 1, 2, "HIGH", "t", null, Instant.EPOCH));
		when(repository.findClusterItems("GLOBAL", "ALL", -180, -90, 180, 90, Limit.of(GeoEventReadService.MAX_CLUSTER_MARKERS)))
				.thenReturn(expected);

		assertThat(service.findClusters("GLOBAL", "ALL", BoundingBox.WORLD)).isEqualTo(expected);
	}
}
