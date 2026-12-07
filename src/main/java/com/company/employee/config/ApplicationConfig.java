package com.company.employee.config;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.server.ResourceConfig;

@ApplicationPath("/api/v1")
public class ApplicationConfig extends ResourceConfig {
  public ApplicationConfig() {
    packages("com.company.employee");
    register(new DependencyBinder());
  }
}
