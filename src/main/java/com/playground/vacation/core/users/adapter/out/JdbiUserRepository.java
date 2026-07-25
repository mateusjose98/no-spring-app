package com.playground.vacation.core.users.adapter.out;

import java.util.Objects;
import java.util.UUID;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.domain.model.User;

public final class JdbiUserRepository implements UserRepository {

  private final Jdbi jdbi;

  public JdbiUserRepository(Jdbi jdbi) {
    this.jdbi = Objects.requireNonNull(
        jdbi,
        "Jdbi is required");
  }

  @Override
  public void save(User user) {
    jdbi.useHandle(handle -> handle.createUpdate("""
        INSERT INTO users (
            id,
            name,
            email,
            active,
            created_at
        )
        VALUES (
            :id,
            :name,
            :email,
            :active,
            :createdAt
        )
        """)
        .bind("id", user.id())
        .bind("name", user.name())
        .bind("email", user.email())
        .bind("active", user.active())
        .bind("createdAt", user.createdAt())
        .execute());
  }

  @Override
  public Optional<User> findById(UUID id) {
    return jdbi.withHandle(handle -> handle.createQuery("""
        SELECT
            id,
            name,
            email,
            active,
            created_at
        FROM users
        WHERE id = :id
        """)
        .bind("id", id)
        .map(new UserRowMapper())
        .findOne());
  }

  @Override
  public Optional<User> findByEmail(String email) {
    return jdbi.withHandle(handle -> handle.createQuery("""
        SELECT
            id,
            name,
            email,
            active,
            created_at
        FROM users
        WHERE email = :email
        """)
        .bind("email", email)
        .map(new UserRowMapper())
        .findOne());
  }

  private static final class UserRowMapper
      implements RowMapper<User> {

    @Override
    public User map(
        ResultSet resultSet,
        StatementContext context)
        throws SQLException {

      return User.restore(
          resultSet.getObject("id", UUID.class),
          resultSet.getString("name"),
          resultSet.getString("email"),
          resultSet.getBoolean("active"),
          resultSet.getObject(
              "created_at",
              java.time.OffsetDateTime.class)
              .toInstant());
    }
  }
}
