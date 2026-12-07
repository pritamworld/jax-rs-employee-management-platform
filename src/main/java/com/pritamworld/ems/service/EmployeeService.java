package com.pritamworld.ems.service;

import com.pritamworld.ems.model.Employee;
import java.util.List;

public interface EmployeeService {
  Employee create(Employee e);

  Employee get(long id);

  List<Employee> list(int page, int size);

  Employee update(long id, Employee e);

  void delete(long id);
}
