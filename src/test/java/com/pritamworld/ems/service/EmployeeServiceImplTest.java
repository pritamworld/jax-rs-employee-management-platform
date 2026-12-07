package com.pritamworld.ems.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.pritamworld.ems.exception.EmployeeNotFoundException;
import com.pritamworld.ems.model.Employee;
import com.pritamworld.ems.repository.EmployeeRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {
  @Mock EmployeeRepository repo;
  @InjectMocks EmployeeServiceImpl service;

  @Test
  void getsEmployee() {
    Employee e = new Employee(7L, null, "Ava", null, null, null, null, null, null);
    when(repo.findById(7L)).thenReturn(Optional.of(e));
    assertEquals("Ava", service.get(7L).firstName());
  }

  @Test
  void missingEmployeeThrows() {
    when(repo.findById(999L)).thenReturn(Optional.empty());
    assertThrows(EmployeeNotFoundException.class, () -> service.get(999L));
  }

  @Test
  void rejectsInvalidPagination() {
    assertThrows(IllegalArgumentException.class, () -> service.list(0, 101));
  }
}
