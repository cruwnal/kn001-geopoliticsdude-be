package com.geopoliticsdude.geointel_query_api.config;

import com.geopoliticsdude.geointel_query_api.dto.EventClusterItemDto;
import com.geopoliticsdude.geointel_query_api.dto.FeedResponseDto;
import com.geopoliticsdude.geointel_query_api.dto.GeoEventFeedItemDto;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.type.TypeFactory;

import java.time.Duration;

/**
 * One cache per endpoint, each with its own TTL and a serializer bound to the exact cached type.
 * Typed serializers keep the JSON free of {@code @class} metadata and avoid polymorphic deserialization.
 */
@Configuration
// Cache interceptor must wrap the @Transactional one so a cache hit never opens a transaction / takes a DB connection.
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
public class RedisCacheConfig {

	public static final String CLUSTERS = "clusters";
	public static final String FEED = "feed";
	public static final String BREAKING = "breaking";

	@Bean
	RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
		JsonMapper mapper = JsonMapper.builder().build();
		TypeFactory types = mapper.getTypeFactory();

		JavaType clusterList = types.constructCollectionType(java.util.List.class, EventClusterItemDto.class);
		JavaType feedItemList = types.constructCollectionType(java.util.List.class, GeoEventFeedItemDto.class);
		JavaType feedResponse = types.constructType(FeedResponseDto.class);

		return RedisCacheManager.builder(connectionFactory)
				.withCacheConfiguration(CLUSTERS, cacheConfig(Duration.ofSeconds(60), new JacksonJsonRedisSerializer<>(mapper, clusterList)))
				.withCacheConfiguration(FEED, cacheConfig(Duration.ofSeconds(30), new JacksonJsonRedisSerializer<>(mapper, feedResponse)))
				.withCacheConfiguration(BREAKING, cacheConfig(Duration.ofSeconds(60), new JacksonJsonRedisSerializer<>(mapper, feedItemList)))
				.disableCreateOnMissingCache()
				.build();
	}

	private static RedisCacheConfiguration cacheConfig(Duration ttl, JacksonJsonRedisSerializer<?> valueSerializer) {
		return RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl(ttl)
				.disableCachingNullValues()
				.serializeValuesWith(SerializationPair.fromSerializer(valueSerializer));
	}
}
