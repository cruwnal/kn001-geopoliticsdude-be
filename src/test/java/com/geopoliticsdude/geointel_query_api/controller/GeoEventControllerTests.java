package com.geopoliticsdude.geointel_query_api.controller;

import com.geopoliticsdude.geointel_query_api.dto.BoundingBox;
import com.geopoliticsdude.geointel_query_api.dto.FeedCursor;
import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.service.GeoEventReadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GeoEventController.class)
class GeoEventControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	GeoEventReadService service;

	@Test
	void feedAppliesDefaultsAndReturnsPage() throws Exception {
		when(service.findFeed("GLOBAL", "ALL", null, 50)).thenReturn(new FeedResponseDto(List.of(), null, false));

		mvc.perform(get("/api/v1/events/feed"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty())
				.andExpect(jsonPath("$.hasMore").value(false));
	}

	@Test
	void feedParsesCompositeCursor() throws Exception {
		when(service.findFeed(any(), any(), any(), eq(10))).thenReturn(new FeedResponseDto(List.of(), null, false));

		mvc.perform(get("/api/v1/events/feed").param("cursor", "2026-01-01:42").param("limit", "10"))
				.andExpect(status().isOk());

		verify(service).findFeed("GLOBAL", "ALL", new FeedCursor(LocalDate.of(2026, 1, 1), 42), 10);
	}

	@Test
	void invalidInputIsRejectedBeforeReachingTheService() throws Exception {
		mvc.perform(get("/api/v1/events/feed").param("limit", "101")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/events/feed").param("limit", "0")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/events/feed").param("cursor", "yesterday")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/events/feed").param("region", "MARS")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/events/clusters").param("severity", "x' or '1'='1")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/events/clusters").param("bbox", "1,2,3")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/events/clusters").param("zoom", "99")).andExpect(status().isBadRequest());

		verifyNoInteractions(service);
	}

	@Test
	void clustersWithoutBboxUseTheWholeWorld() throws Exception {
		when(service.findClusters("GLOBAL", "ALL", BoundingBox.WORLD)).thenReturn(List.of());

		mvc.perform(get("/api/v1/events/clusters")).andExpect(status().isOk());
	}

	@Test
	void clustersSnapBboxToZoomGrid() throws Exception {
		when(service.findClusters("MENA", "HIGH", new BoundingBox(0, 0, 90, 90))).thenReturn(List.of());

		mvc.perform(get("/api/v1/events/clusters")
						.param("region", "MENA").param("severity", "HIGH")
						.param("bbox", "10,5,80,40").param("zoom", "2"))
				.andExpect(status().isOk());
	}

	@Test
	void breakingReturnsList() throws Exception {
		when(service.findBreaking()).thenReturn(List.of());

		mvc.perform(get("/api/v1/events/breaking")).andExpect(status().isOk());
	}

	@Test
	void corsAllowsOnlyTheFrontendOrigins() throws Exception {
		when(service.findBreaking()).thenReturn(List.of());

		mvc.perform(get("/api/v1/events/breaking").header("Origin", "http://localhost:3000"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
		mvc.perform(get("/api/v1/events/breaking").header("Origin", "http://127.0.0.1:3000"))
				.andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:3000"));
		mvc.perform(get("/api/v1/events/breaking").header("Origin", "http://evil.example"))
				.andExpect(status().isForbidden());

		verify(service, never()).findClusters(any(), any(), any());
	}
}
