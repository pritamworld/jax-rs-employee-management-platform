package com.pritamworld.ems.config;

import com.pritamworld.ems.auth.*;
import com.pritamworld.ems.repository.*;
import com.pritamworld.ems.service.*;
import javax.sql.DataSource;
import org.glassfish.hk2.utilities.binding.AbstractBinder;

public class DependencyBinder extends AbstractBinder {
  @Override
  protected void configure() {
    bind(DatabaseConfig.dataSource()).to(DataSource.class);
    bind(EmployeeRepositoryJdbc.class).to(EmployeeRepository.class);
    bind(EmployeeServiceImpl.class).to(EmployeeService.class);
    bind(AuthRepositoryJdbc.class).to(AuthRepository.class);
    bind(AuthRepositoryJdbc.class).to(AuthRepository.class);
    bind(AuthService.class).to(AuthService.class);
    bind(JwtService.class).to(JwtService.class);
  }
}
