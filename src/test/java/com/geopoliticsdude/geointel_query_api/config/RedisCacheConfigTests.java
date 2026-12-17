package com.geopoliticsdude.geointel_query_api.config;

import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RedisCacheConfigTests {

	private final RedisCacheManager manager = createManager();

	private static RedisCacheManager createManager() {
		RedisCacheManager manager = new RedisCacheConfig().cacheManager(mock(RedisConnectionFactory.class));
		manager.afterPropertiesSet();
		return manager;
	}

	private RedisCacheConfiguration config(String cache) {
		return ((RedisCache) manager.getCache(cache)).getCacheConfiguration();
	}

	@Test
	void perCacheTtls() {
		assertThat(config(RedisCacheConfig.CLUSTERS).getTtlFunction().getTimeToLive(null, null)).isEqualTo(Duration.ofSeconds(60));
		assertThat(config(RedisCacheConfig.FEED).getTtlFunction().getTimeToLive(null, null)).isEqualTo(Duration.ofSeconds(30));
		assertThat(config(RedisCacheConfig.BREAKING).getTtlFunction().getTimeToLive(null, null)).isEqualTo(Duration.ofSeconds(60));
	}

	@Test
	void unknownCachesAreNotCreatedOnTheFly() {
		assertThat(manager.getCache("other")).isNull();
	}

	@Test
	void feedResponseSurvivesJsonRoundTripWithoutTypeMetadata() {
		GeoEventFeedItemDto item = new GeoEventFeedItemDto("1", "t", "s", "HIGH", "MENA", "Cairo", 1.5, 2.5, 3.5f,
				"https://x", "x", Instant.parse("2026-01-01T00:00:00Z"));
		FeedResponseDto original = new FeedResponseDto(List.of(item), "2026-01-01T00:00:00Z", true);
		SerializationPair<Object> pair = config(RedisCacheConfig.FEED).getValueSerializationPair();

		ByteBuffer bytes = pair.write(original);
		String json = new String(bytes.array(), bytes.position(), bytes.remaining());

		assertThat(json).doesNotContain("@class").contains("\"hasMore\":true");
		assertThat(pair.read(ByteBuffer.wrap(json.getBytes()))).isEqualTo(original);
	}
}
