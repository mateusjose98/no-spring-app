package com.playground.vacation.core.users.adapter.out;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Objects;
import java.util.UUID;

import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.core.users.domain.model.UserAccountStatus;
import com.playground.vacation.core.users.domain.model.UserPermission;

public final class JdbiUserRepository implements UserRepository {

  private final Jdbi jdbi;

  public JdbiUserRepository(Jdbi jdbi) {
    this.jdbi = Objects.requireNonNull(
        jdbi,
        "Jdbi is required");
  }

  @Override
  public void save(User user) {
    Objects.requireNonNull(user, "User is required");

    jdbi.inTransaction(handle -> {
      var insertedRows = handle.createUpdate("""
          INSERT INTO users (
              id, name, email, active,
              account_status, password_hash,
              last_password_changed_at, session_version,
              created_at
          )
          VALUES (
              :id, :name, :email, :active,
              :accountStatus, :passwordHash,
              :lastPasswordChangedAt, :sessionVersion,
              :createdAt
          )
          """)
          .bind("id", user.id())
          .bind("name", user.name())
          .bind("email", user.email())
          .bind("active", user.active())
          .bind("accountStatus", user.accountStatus().name())
          .bind("passwordHash", user.passwordHash().orElse(null))
          .bind("lastPasswordChangedAt", user.lastPasswordChangedAt().orElse(null))
          .bind("sessionVersion", user.sessionVersion())
          .bind("createdAt", user.createdAt())
          .execute();

      if (insertedRows != 1) {
        throw new IllegalStateException(
            "User insert affected an unexpected number of rows");
      }

      user.permissions().forEach(permission -> {
        var permissionRows = handle.createUpdate("""
            INSERT INTO user_permissions (
                user_id,
                permission
            )
            VALUES (
                :userId,
                :permission
            )
            """)
            .bind("userId", user.id())
            .bind("permission", permission.name())
            .execute();

        if (permissionRows != 1) {
          throw new IllegalStateException(
              "User permission insert affected an unexpected number of rows");
        }
      });
      return null;
    });
  }

  @Override
  public Optional<User> findById(UUID id) {
    return findBy("id", id);
  }

  @Override
  public Optional<User> findByEmail(String email) {
    return findBy("email", email);
  }

  private Optional<User> findBy(String field, Object value) {
    return jdbi.withHandle(handle -> handle.createQuery("""
        SELECT
            id,
            name,
            email,
            active,
            account_status,
            password_hash,
            last_password_changed_at,
            session_version,
            created_at
        FROM users
        WHERE %s = :value
        """.formatted(field))
        .bind("value", value)
        .map(new UserRowMapper())
        .findOne()
        .map(user -> restorePermissions(handle, user)));
  }

  private User restorePermissions(
      org.jdbi.v3.core.Handle handle,
      User user) {

    var permissions = EnumSet.noneOf(UserPermission.class);
    handle.createQuery("""
        SELECT permission
        FROM user_permissions
        WHERE user_id = :userId
        """)
        .bind("userId", user.id())
        .mapTo(String.class)
        .map(UserPermission::valueOf)
        .forEach(permissions::add);

    return User.restore(
        user.id(),
        user.name(),
        user.email(),
        user.accountStatus(),
        permissions,
        user.createdAt(),
        user.passwordHash().orElse(null),
        user.lastPasswordChangedAt().orElse(null),
        user.sessionVersion());
  }

  private static final class UserRowMapper
      implements RowMapper<User> {

    @Override
    public User map(
        ResultSet resultSet,
        StatementContext context)
        throws SQLException {

      UserAccountStatus accountStatus;
      var rawStatus = resultSet.getString("account_status");
      if (rawStatus != null) {
        accountStatus = UserAccountStatus.valueOf(rawStatus);
      } else {
        accountStatus = resultSet.getBoolean("active")
            ? UserAccountStatus.ACTIVE
            : UserAccountStatus.DISABLED;
      }

      var lastChangedCol = resultSet.getObject(
          "last_password_changed_at", OffsetDateTime.class);

      return User.restore(
          resultSet.getObject("id", UUID.class),
          resultSet.getString("name"),
          resultSet.getString("email"),
          accountStatus,
          java.util.Set.of(), // permissions loaded separately
          resultSet.getObject("created_at", OffsetDateTime.class).toInstant(),
          resultSet.getString("password_hash"),
          lastChangedCol != null ? lastChangedCol.toInstant() : null,
          resultSet.getInt("session_version"));
    }
  }
}
