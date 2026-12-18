package com.geopoliticsdude.geointel_query_api.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.server.ConfigurableWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;

import java.net.InetAddress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ContainerIpBindingConfigTests {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(ContainerIpBindingConfig.class);

	@Test
	void isOffByDefault() {
		runner.run(ctx -> assertThat(ctx).doesNotHaveBean(WebServerFactoryCustomizer.class));
	}

	@Test
	void foundAddressIsNeverLoopbackOrWildcard() {
		// A host with no network may legitimately return empty, so only assert on a present value.
		ContainerIpBindingConfig.findContainerAddress().ifPresent(a -> {
			assertThat(a.isLoopbackAddress()).isFalse();
			assertThat(a.isAnyLocalAddress()).isFalse();
		});
	}

	@Test
	@SuppressWarnings("unchecked")
	void whenEnabledBindsFactoryToTheContainerAddress() {
		InetAddress expected = ContainerIpBindingConfig.findContainerAddress().orElse(null);
		if (expected == null) {
			return; // no non-loopback IPv4 on this host (e.g. offline CI runner)
		}
		runner.withPropertyValues("geointel.bind-container-ip=true").run(ctx -> {
			var customizer = (WebServerFactoryCustomizer<ConfigurableWebServerFactory>) ctx.getBean(WebServerFactoryCustomizer.class);
			ConfigurableWebServerFactory factory = mock(ConfigurableWebServerFactory.class);
			customizer.customize(factory);
			verify(factory).setAddress(expected);
		});
	}
}
