package com.pritamworld.ems.repository;

import com.pritamworld.ems.model.Employee;
import com.pritamworld.ems.util.QueryUtils;
import jakarta.inject.Inject;
import java.sql.*;
import java.util.*;
import javax.sql.DataSource;

public class EmployeeRepositoryJdbc implements EmployeeRepository {
  private static final String Q = "employee";
  private final DataSource ds;

  @Inject
  public EmployeeRepositoryJdbc(DataSource ds) {
    this.ds = ds;
  }

  @Override
  public Employee create(Employee e) {
    String sql = QueryUtils.get(Q, "create");
    try (Connection c = ds.getConnection();
        PreparedStatement p = c.prepareStatement(sql, new String[] {"EMPLOYEE_ID"})) {
      bind(p, e);
      p.executeUpdate();
      try (ResultSet r = p.getGeneratedKeys()) {
        if (!r.next()) throw new SQLException("No generated employee id");
        return findById(r.getLong(1)).orElseThrow();
      }
    } catch (SQLException x) {
      throw translate(x);
    }
  }

  @Override
  public Optional<Employee> findById(long id) {
    try (Connection c = ds.getConnection();
        PreparedStatement p = c.prepareStatement(QueryUtils.get(Q, "findById"))) {
      p.setLong(1, id);
      try (ResultSet r = p.executeQuery()) {
        return r.next() ? Optional.of(map(r)) : Optional.empty();
      }
    } catch (SQLException x) {
      throw translate(x);
    }
  }

  @Override
  public List<Employee> findAll(int offset, int limit) {
    String sql = QueryUtils.get(Q, "findAll");
    try (Connection c = ds.getConnection();
        PreparedStatement p = c.prepareStatement(sql)) {
      p.setInt(1, offset);
      p.setInt(2, offset + limit);
      try (ResultSet r = p.executeQuery()) {
        List<Employee> out = new ArrayList<>();
        while (r.next()) out.add(map(r));
        return out;
      }
    } catch (SQLException x) {
      throw translate(x);
    }
  }

  @Override
  public Employee update(long id, Employee e) {
    String sql = QueryUtils.get(Q, "update");
    try (Connection c = ds.getConnection();
        PreparedStatement p = c.prepareStatement(sql)) {
      bind(p, e);
      p.setLong(8, id);
      if (p.executeUpdate() == 0) return null;
      return findById(id).orElse(null);
    } catch (SQLException x) {
      throw translate(x);
    }
  }

  @Override
  public boolean delete(long id) {
    try (Connection c = ds.getConnection();
        PreparedStatement p = c.prepareStatement(QueryUtils.get(Q, "delete"))) {
      p.setLong(1, id);
      return p.executeUpdate() == 1;
    } catch (SQLException x) {
      throw translate(x);
    }
  }

  @Override
  public boolean emailExists(String email, Long excludingId) {
    String sql =
        QueryUtils.get(Q, excludingId == null ? "emailExists" : "emailExistsExcludingId");
    try (Connection c = ds.getConnection();
        PreparedStatement p = c.prepareStatement(sql)) {
      p.setString(1, email);
      if (excludingId != null) p.setLong(2, excludingId);
      try (ResultSet r = p.executeQuery()) {
        return r.next();
      }
    } catch (SQLException x) {
      throw translate(x);
    }
  }

  private void bind(PreparedStatement p, Employee e) throws SQLException {
    p.setString(1, e.employeeNumber());
    p.setString(2, e.firstName());
    p.setString(3, e.lastName());
    p.setString(4, e.email());
    p.setString(5, e.department());
    p.setBigDecimal(6, e.salary());
    p.setString(7, e.status() == null || e.status().isBlank() ? "ACTIVE" : e.status());
  }

  private Employee map(ResultSet r) throws SQLException {
    Date d = r.getDate("hire_date");
    return new Employee(
        r.getLong("employee_id"),
        r.getString("employee_number"),
        r.getString("first_name"),
        r.getString("last_name"),
        r.getString("email"),
        r.getString("department"),
        r.getString("status"),
        r.getBigDecimal("salary"),
        d == null ? null : d.toLocalDate());
  }

  private RuntimeException translate(SQLException x) {
    if (x.getErrorCode() == 1 || "23505".equals(x.getSQLState()))
      return new IllegalStateException("A unique employee field already exists");
    return new RuntimeException("Database operation failed", x);
  }
}
