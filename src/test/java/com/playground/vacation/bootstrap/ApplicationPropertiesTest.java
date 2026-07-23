package com.playground.vacation.bootstrap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationPropertiesTest {

  @Test
  void shouldLoadApplicationProperties() {
    var properties = ApplicationProperties.load();

    assertFalse(
        properties.getRequired("application.name").isBlank());

    assertFalse(
        properties.getRequired("application.version").isBlank());

    assertEquals(
        "sa",
        properties.getRequired("database.username"));

    assertEquals(
        5,
        properties.getInt("database.pool.maximum-size", 10));
  }

  @Test
  void shouldReturnDefaultValueWhenPropertyDoesNotExist() {
    var properties = ApplicationProperties.load();

    var value = properties.get(
        "property.that.does.not.exist",
        "default-value");

    assertEquals("default-value", value);
  }

  @Test
  void shouldReturnDefaultIntegerWhenPropertyDoesNotExist() {
    var properties = ApplicationProperties.load();

    var value = properties.getInt(
        "integer.that.does.not.exist",
        10);

    assertEquals(10, value);
  }

  @Test
  void shouldThrowWhenRequiredPropertyDoesNotExist() {
    var properties = ApplicationProperties.load();

    var exception = assertThrows(
        IllegalStateException.class,
        () -> properties.getRequired(
            "required.property.that.does.not.exist"));

    assertTrue(
        exception.getMessage().contains(
            "Required property is missing"));
  }
}
