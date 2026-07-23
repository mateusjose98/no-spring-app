package com.playground.vacation.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public record ApplicationInfo(
    String name,
    String version) {

  public static ApplicationInfo load() {
    Properties properties = new Properties();

    try (InputStream input = ApplicationInfo.class
        .getClassLoader()
        .getResourceAsStream("application.properties")) {

      if (input == null) {
        throw new IllegalStateException(
            "application.properties was not found");
      }

      properties.load(input);

      return new ApplicationInfo(
          properties.getProperty("application.name", "unknown"),
          properties.getProperty("application.version", "unknown"));

    } catch (IOException exception) {
      throw new IllegalStateException(
          "Could not load application information",
          exception);
    }
  }
}