package com.geopoliticsdude.geointel_query_api;

import com.geopoliticsdude.geointel_query_api.config.StartupConfigDiagnostics;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GeointelQueryApiApplication {

	public static void main(String[] args) {
		SpringApplication app = new SpringApplication(GeointelQueryApiApplication.class);
		app.addListeners(new StartupConfigDiagnostics());
		app.run(args);
	}

}
