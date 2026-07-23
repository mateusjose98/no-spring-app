package com.playground.vacation.bootstrap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseFactoryTest {

  @Test
  void shouldCreateDatabaseComponents() {
    var properties = ApplicationProperties.load();

    try (var database = DatabaseFactory.create(properties)) {
      assertNotNull(database.dataSource());
      assertNotNull(database.jdbi());
      assertFalse(database.dataSource().isClosed());
    }
  }
}
