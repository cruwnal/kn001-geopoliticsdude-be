package com.geopoliticsdude.geointel_query_api.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

import java.util.regex.Pattern;

/**
 * Logs which URL <em>scheme</em> the database and Redis settings resolved to, before any bean is created,
 * so a wrongly-formed environment variable is visible in the deploy log. Only the scheme is ever logged:
 * never the host, user or password.
 */
@Slf4j
public class StartupConfigDiagnostics implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

	private static final Pattern SCHEME = Pattern.compile("^[A-Za-z][A-Za-z0-9+.:-]{0,30}$");

	@Override
	public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
		Environment env = event.getEnvironment();
		log.info("Config check: database URL scheme = {}, redis URL scheme = {}",
				schemeOf(env, "spring.datasource.url"), schemeOf(env, "spring.data.redis.url"));
	}

	private static String schemeOf(Environment env, String property) {
		try {
			return describe(env.getProperty(property));
		}
		catch (IllegalArgumentException unresolvedPlaceholder) {
			return "NOT SET (environment variable missing)";
		}
	}

	static String describe(String value) {
		if (value == null || value.isEmpty()) {
			return "NOT SET (empty)";
		}
		int end = value.indexOf("://");
		if (end < 0) {
			return "none (value has no '://')";
		}
		String scheme = value.substring(0, end);
		return SCHEME.matcher(scheme).matches() ? scheme : "unrecognised (check for quotes or whitespace)";
	}
}
