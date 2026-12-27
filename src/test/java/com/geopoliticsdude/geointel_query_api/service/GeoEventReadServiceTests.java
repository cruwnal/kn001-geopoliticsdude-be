package com.geopoliticsdude.geointel_query_api.service;

import com.geopoliticsdude.geointel_query_api.dto.BoundingBox;
import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.FeedCursor;
import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.entity.GeoEventEntity;
import com.geopoliticsdude.geointel_query_api.repository.GeoEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeoEventReadServiceTests {

	private static final LocalDate DAY = LocalDate.of(2026, 1, 1);

	@Mock
	GeoEventRepository repository;

	@InjectMocks
	GeoEventReadService service;

	private static GeoEventEntity entity(long id, String actor1, String actor2, Double lat, Double lng) {
		GeoEventEntity e = newEntity();
		ReflectionTestUtils.setField(e, "id", id);
		ReflectionTestUtils.setField(e, "eventDate", DAY);
		ReflectionTestUtils.setField(e, "eventCode", "190");
		ReflectionTestUtils.setField(e, "countryCode", "UA");
		ReflectionTestUtils.setField(e, "regionCode", "EEUR");
		ReflectionTestUtils.setField(e, "severity", "CRITICAL");
		ReflectionTestUtils.setField(e, "actor1Name", actor1);
		ReflectionTestUtils.setField(e, "actor2Name", actor2);
		ReflectionTestUtils.setField(e, "latitude", lat);
		ReflectionTestUtils.setField(e, "longitude", lng);
		ReflectionTestUtils.setField(e, "locationName", "Kyiv");
		return e;
	}

	private static GeoEventEntity newEntity() {
		try {
			var constructor = GeoEventEntity.class.getDeclaredConstructor();
			constructor.setAccessible(true);
			return constructor.newInstance();
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}

	/** Ids descend, matching the repository's {@code id DESC} order within one day. */
	private static List<GeoEventEntity> rows(int count) {
		return IntStream.range(0, count).mapToObj(i -> entity(100L - i, "Russia", "Ukraine", 50.4, 30.5)).toList();
	}

	@Test
	void feedFetchesOneExtraRowAndReturnsCompositeCursorWhenMoreExist() {
		when(repository.findFeedBefore(eq("MENA"), eq("ALL"), any(), anyLong(), eq(Limit.of(4)))).thenReturn(rows(4));

		FeedResponseDto page = service.findFeed("MENA", "ALL", null, 3);

		assertThat(page.items()).hasSize(3);
		assertThat(page.hasMore()).isTrue();
		assertThat(page.nextCursor()).isEqualTo("2026-01-01:98");
		assertThat(page.items().getFirst().id()).isEqualTo("100");
		assertThat(page.items().getFirst().occurredAt()).isEqualTo(DAY.atStartOfDay(ZoneOffset.UTC).toInstant());
	}

	@Test
	void feedWithoutCursorStartsAtTheEndOfTime() {
		when(repository.findFeedBefore(any(), any(), any(), anyLong(), any())).thenReturn(List.of());

		service.findFeed("GLOBAL", "ALL", null, 3);

		verify(repository).findFeedBefore("GLOBAL", "ALL", FeedCursor.START.eventDate(), Long.MAX_VALUE, Limit.of(4));
	}

	@Test
	void feedPassesBothPartsOfTheCursorToTheQuery() {
		when(repository.findFeedBefore(any(), any(), any(), anyLong(), any())).thenReturn(rows(2));

		FeedResponseDto page = service.findFeed("GLOBAL", "ALL", new FeedCursor(DAY, 99), 3);

		verify(repository).findFeedBefore("GLOBAL", "ALL", DAY, 99L, Limit.of(4));
		assertThat(page.items()).hasSize(2);
		assertThat(page.hasMore()).isFalse();
		assertThat(page.nextCursor()).isNull();
	}

	@Test
	void breakingQueriesCriticalEventsFromTodayAndYesterday() {
		when(repository.findBySeveritySince(eq("CRITICAL"), any(), eq(Limit.of(10)))).thenReturn(rows(1));

		assertThat(service.findBreaking()).hasSize(1);

		ArgumentCaptor<LocalDate> since = ArgumentCaptor.forClass(LocalDate.class);
		verify(repository).findBySeveritySince(eq("CRITICAL"), since.capture(), eq(Limit.of(10)));
		LocalDate yesterday = LocalDate.now(ZoneOffset.UTC).minusDays(1);
		// Tolerates the test running across UTC midnight.
		assertThat(since.getValue()).isBetween(yesterday.minusDays(1), yesterday.plusDays(1));
	}

	@Test
	void clustersAreCappedMappedAndUseTheBoundingBox() {
		when(repository.findGeocoded("GLOBAL", "ALL", -180, -90, 180, 90, Limit.of(GeoEventReadService.MAX_CLUSTER_MARKERS)))
				.thenReturn(List.of(entity(7, "Russia", "Ukraine", 50.4, 30.5)));

		List<EventClusterItemDto> result = service.findClusters("GLOBAL", "ALL", BoundingBox.WORLD);

		assertThat(result).containsExactly(new EventClusterItemDto("7", 50.4, 30.5, "CRITICAL", "Russia – Ukraine",
				"Kyiv", Instant.parse("2026-01-01T00:00:00Z")));
	}

	@Test
	void titleFallsBackFromActorsToLocationToEventCode() {
		assertThat(GeoEventMapper.title(entity(1, "Russia", null, 0.0, 0.0))).isEqualTo("Russia");
		assertThat(GeoEventMapper.title(entity(1, null, "Ukraine", 0.0, 0.0))).isEqualTo("Ukraine");
		assertThat(GeoEventMapper.title(entity(1, " ", null, 0.0, 0.0))).isEqualTo("Kyiv");

		GeoEventEntity noLocation = entity(1, null, null, 0.0, 0.0);
		ReflectionTestUtils.setField(noLocation, "locationName", null);
		assertThat(GeoEventMapper.title(noLocation)).isEqualTo("Event 190");
		ReflectionTestUtils.setField(noLocation, "eventCode", null);
		assertThat(GeoEventMapper.title(noLocation)).isEqualTo("Unreported event");
	}
}
