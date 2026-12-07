package com.pritamworld.ems.service;

import com.pritamworld.ems.exception.EmployeeNotFoundException;
import com.pritamworld.ems.model.Employee;
import com.pritamworld.ems.repository.EmployeeRepository;
import jakarta.inject.Inject;
import java.util.List;
import java.util.stream.Stream;

public class EmployeeServiceImpl implements EmployeeService {
  private final EmployeeRepository repo;

  @Inject
  public EmployeeServiceImpl(EmployeeRepository repo) {
    this.repo = repo;
  }

  @Override
  public Employee create(Employee e) {
    validate(e);
    if (repo.emailExists(e.email(), null))
      throw new IllegalStateException("Employee email already exists");
    boolean noStatus = e.status() == null || e.status().isBlank();
    return repo.create(noStatus ? e.withStatus("ACTIVE") : e);
  }

  @Override
  public Employee get(long id) {
    return repo.findById(id)
        .orElseThrow(() -> new EmployeeNotFoundException("Employee not found: " + id));
  }

  @Override
  public List<Employee> list(int page, int size) {
    if (page < 0 || size < 1 || size > 100)
      throw new IllegalArgumentException("page must be >= 0 and size must be 1..100");
    return repo.findAll(Math.multiplyExact(page, size), size);
  }

  @Override
  public Employee update(long id, Employee e) {
    get(id);
    validate(e);
    if (repo.emailExists(e.email(), id))
      throw new IllegalStateException("Employee email already exists");
    Employee updated = repo.update(id, e);
    if (updated == null) throw new EmployeeNotFoundException("Employee not found: " + id);
    return updated;
  }

  @Override
  public void delete(long id) {
    if (!repo.delete(id)) throw new EmployeeNotFoundException("Employee not found: " + id);
  }

  private void validate(Employee e) {
    if (e == null) throw new IllegalArgumentException("Request body is required");
    if (Stream.of(e.employeeNumber(), e.firstName(), e.lastName(), e.email()).anyMatch(this::blank))
      throw new IllegalArgumentException(
          "employeeNumber, firstName, lastName and email are required");
    if (!e.email().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
      throw new IllegalArgumentException("email format is invalid");
    if (e.salary() == null || e.salary().signum() < 0)
      throw new IllegalArgumentException("salary must be zero or greater");
    if (e.status() != null
        && !List.of("ACTIVE", "INACTIVE").contains(e.status().toUpperCase()))
      throw new IllegalArgumentException("status must be ACTIVE or INACTIVE");
  }

  private boolean blank(String s) {
    return s == null || s.isBlank();
  }
}
