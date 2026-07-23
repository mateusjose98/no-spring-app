package com.playground.vacation.bootstrap;

public record ApplicationInfo(
    String name,
    String version) {

  public static ApplicationInfo from(
      ApplicationProperties properties) {
    return new ApplicationInfo(
        properties.getRequired("application.name"),
        properties.getRequired("application.version"));
  }
}