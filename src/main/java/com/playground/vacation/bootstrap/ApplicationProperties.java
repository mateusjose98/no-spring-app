package com.playground.vacation.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ApplicationProperties {

  private final Properties properties;

  private ApplicationProperties(Properties properties) {
    this.properties = properties;
  }

  public static ApplicationProperties load() {
    var properties = new Properties();

    try (InputStream input = ApplicationProperties.class
        .getClassLoader()
        .getResourceAsStream("application.properties")) {

      if (input == null) {
        throw new IllegalStateException(
            "application.properties was not found");
      }

      properties.load(input);

      return new ApplicationProperties(properties);

    } catch (IOException exception) {
      throw new IllegalStateException(
          "Could not load application.properties",
          exception);
    }
  }

  public String getRequired(String key) {
    String value = properties.getProperty(key);

    if (value == null || value.isBlank()) {
      throw new IllegalStateException(
          "Required property is missing: " + key);
    }

    return value.trim();
  }

  public String get(String key, String defaultValue) {
    return properties.getProperty(key, defaultValue).trim();
  }

  public int getInt(String key, int defaultValue) {
    String value = properties.getProperty(key);

    if (value == null || value.isBlank()) {
      return defaultValue;
    }

    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException exception) {
      throw new IllegalStateException(
          "Property must be an integer: " + key,
          exception);
    }
  }
}