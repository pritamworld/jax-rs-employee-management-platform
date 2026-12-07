package com.pritamworld.ems.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record EmployeeRequest(
    @NotBlank @Size(max = 30) String employeeNumber,
    @NotBlank @Size(max = 100) String firstName,
    @NotBlank @Size(max = 100) String lastName,
    @NotBlank @Email @Size(max = 150) String email,
    @Size(max = 100) String department,
    @NotNull @DecimalMin("0.00") BigDecimal salary,
    String status) {

  public EmployeeRequest {
    if (status == null) status = "ACTIVE";
  }
}
