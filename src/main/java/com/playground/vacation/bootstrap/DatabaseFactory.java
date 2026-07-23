package com.playground.vacation.bootstrap;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.jdbi.v3.core.Jdbi;

public final class DatabaseFactory {

  private DatabaseFactory() {
  }

  public static DatabaseComponents create(
      ApplicationProperties properties) {
    var dataSource = createDataSource(properties);

    migrate(dataSource);

    var jdbi = Jdbi.create(dataSource);

    return new DatabaseComponents(dataSource, jdbi);
  }

  private static HikariDataSource createDataSource(
      ApplicationProperties properties) {
    var config = new HikariConfig();

    config.setJdbcUrl(
        properties.getRequired("database.url"));

    config.setUsername(
        properties.getRequired("database.username"));

    config.setPassword(
        properties.get("database.password", ""));

    config.setPoolName(
        properties.get(
            "database.pool.name",
            "application-pool"));

    config.setMinimumIdle(
        properties.getInt(
            "database.pool.minimum-idle",
            1));

    config.setMaximumPoolSize(
        properties.getInt(
            "database.pool.maximum-size",
            5));

    return new HikariDataSource(config);
  }

  private static void migrate(HikariDataSource dataSource) {
    Flyway.configure()
        .dataSource(dataSource)
        .locations("classpath:db/migration")
        .load()
        .migrate();
  }

  public record DatabaseComponents(
      HikariDataSource dataSource,
      Jdbi jdbi) implements AutoCloseable {

    @Override
    public void close() {
      dataSource.close();
    }
  }
}