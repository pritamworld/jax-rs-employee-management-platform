package com.pritamworld.ems.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads SQL from classpath files under {@code db/sql/}. Each file holds named queries introduced by
 * a {@code -- name: <key>} line and terminated by a trailing semicolon. Usage: {@code
 * QueryUtils.get("employee", "findById")}.
 */
public final class QueryUtils {
  private static final String BASE = "db/sql/";
  private static final String MARKER = "-- name:";
  private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();

  private QueryUtils() {}

  public static String get(String file, String name) {
    String sql = CACHE.computeIfAbsent(file, QueryUtils::load).get(name);
    if (sql == null) throw new IllegalArgumentException("Query not found: " + file + "." + name);
    return sql;
  }

  private static Map<String, String> load(String file) {
    String path = BASE + file + ".sql";
    ClassLoader cl = Thread.currentThread().getContextClassLoader();
    if (cl == null) cl = QueryUtils.class.getClassLoader();
    try (InputStream in = cl.getResourceAsStream(path)) {
      if (in == null) throw new IllegalStateException("SQL file not found: " + path);
      String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      Map<String, String> queries = new HashMap<>();
      String name = null;
      StringBuilder body = new StringBuilder();
      for (String line : content.split("\\R")) {
        if (line.trim().startsWith(MARKER)) {
          put(queries, name, body);
          name = line.trim().substring(MARKER.length()).trim();
          body.setLength(0);
        } else if (name != null) {
          body.append(line).append('\n');
        }
      }
      put(queries, name, body);
      return queries;
    } catch (IOException e) {
      throw new IllegalStateException("Unable to read SQL file: " + path, e);
    }
  }

  private static void put(Map<String, String> queries, String name, StringBuilder body) {
    if (name == null) return;
    String sql = body.toString().trim();
    if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1).trim();
    queries.put(name, sql);
  }
}
