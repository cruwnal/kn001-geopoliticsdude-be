package com.geopoliticsdude.geointel_query_api.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.server.ConfigurableWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Optional;

/**
 * For PaaS platforms (e.g. Render) that route traffic to the container's own IP, where loopback is
 * unreachable but binding to every interface ({@code 0.0.0.0}) is not allowed by our security policy.
 * Enabled with {@code GEOINTEL_BIND_CONTAINER_IP=true}; otherwise {@code server.address} applies unchanged.
 */
@Configuration
@ConditionalOnProperty(name = "geointel.bind-container-ip", havingValue = "true")
public class ContainerIpBindingConfig {

	@Bean
	WebServerFactoryCustomizer<ConfigurableWebServerFactory> containerIpCustomizer() {
		InetAddress address = findContainerAddress().orElseThrow(
				() -> new IllegalStateException("geointel.bind-container-ip is set but no non-loopback IPv4 address was found"));
		return factory -> factory.setAddress(address);
	}

	static Optional<InetAddress> findContainerAddress() {
		try {
			return Collections.list(NetworkInterface.getNetworkInterfaces()).stream()
					.filter(ContainerIpBindingConfig::isUsable)
					.flatMap(nic -> Collections.list(nic.getInetAddresses()).stream())
					.filter(a -> a instanceof Inet4Address && !a.isLoopbackAddress() && !a.isLinkLocalAddress())
					.findFirst();
		}
		catch (SocketException e) {
			return Optional.empty();
		}
	}

	private static boolean isUsable(NetworkInterface nic) {
		try {
			return nic.isUp() && !nic.isLoopback();
		}
		catch (SocketException e) {
			return false;
		}
	}
}
