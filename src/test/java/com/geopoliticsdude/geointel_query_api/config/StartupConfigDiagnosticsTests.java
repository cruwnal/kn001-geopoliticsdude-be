package com.geopoliticsdude.geointel_query_api.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StartupConfigDiagnosticsTests {

	@Test
	void reportsOnlyTheScheme() {
		assertThat(StartupConfigDiagnostics.describe("jdbc:postgresql://host:5432/db?user=u&password=SECRET"))
				.isEqualTo("jdbc:postgresql");
		assertThat(StartupConfigDiagnostics.describe("postgresql://u:SECRET@host/db")).isEqualTo("postgresql");
		assertThat(StartupConfigDiagnostics.describe("rediss://:SECRET@host:6380")).isEqualTo("rediss");
	}

	@Test
	void neverEchoesSecretsFromMalformedValues() {
		assertThat(StartupConfigDiagnostics.describe("u:SECRET@host/db")).doesNotContain("SECRET");
		assertThat(StartupConfigDiagnostics.describe("SECRET pass://host")).doesNotContain("SECRET");
		assertThat(StartupConfigDiagnostics.describe("\"jdbc:postgresql://h/d?password=SECRET\""))
				.doesNotContain("SECRET").contains("quotes or whitespace");
	}

	@Test
	void flagsMissingValues() {
		assertThat(StartupConfigDiagnostics.describe(null)).startsWith("NOT SET");
		assertThat(StartupConfigDiagnostics.describe("")).startsWith("NOT SET");
	}
}
