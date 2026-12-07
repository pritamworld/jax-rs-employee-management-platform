package com.pritamworld.ems.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Employee(
    Long employeeId,
    String employeeNumber,
    String firstName,
    String lastName,
    String email,
    String department,
    String status,
    BigDecimal salary,
    LocalDate hireDate) {

  public Employee withEmployeeId(Long id) {
    return new Employee(
        id, employeeNumber, firstName, lastName, email, department, status, salary, hireDate);
  }

  public Employee withStatus(String newStatus) {
    return new Employee(
        employeeId,
        employeeNumber,
        firstName,
        lastName,
        email,
        department,
        newStatus,
        salary,
        hireDate);
  }
}
