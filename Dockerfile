  query-api:
    image: ${QUERY_API_IMAGE:-ghcr.io/cruwnal/kn001-geopoliticsdude-be:latest}
    restart: unless-stopped
    depends_on:
      postgis:
        condition: service_healthy
      redis:
        condition: service_healthy
    environment:
      GEOINTEL_DB_URL: jdbc:postgresql://geointel-postgis:5432/${POSTGRES_DB:-geointel}
      DB_USERNAME: ${POSTGRES_USER}
      DB_PASSWORD: ${POSTGRES_PASSWORD}
      REDIS_URL: redis://geointel-redis:6379
      SERVER_ADDRESS: 0.0.0.0
      SERVER_PORT: 8080
      GEOINTEL_BIND_CONTAINER_IP: "false"
      JAVA_TOOL_OPTIONS: "-XX:+UseZGC -Xmx512m"
    ports:
      - "127.0.0.1:8081:8080"