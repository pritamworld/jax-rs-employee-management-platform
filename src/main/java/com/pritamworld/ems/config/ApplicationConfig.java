package com.pritamworld.ems.config;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.server.ResourceConfig;

@ApplicationPath("/api/v1")
public class ApplicationConfig extends ResourceConfig {
  public ApplicationConfig() {
    packages("com.pritamworld.ems");
    register(new DependencyBinder());
  }
}
