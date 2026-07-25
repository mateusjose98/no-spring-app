package com.playground.vacation.core.users.adapter.out;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import com.playground.vacation.core.users.application.port.out.UserSessionRepository;
import com.playground.vacation.core.users.domain.model.UserSession;

public final class JdbiUserSessionRepository implements UserSessionRepository {

  private final Jdbi jdbi;

  public JdbiUserSessionRepository(Jdbi jdbi) {
    this.jdbi = Objects.requireNonNull(jdbi, "Jdbi is required");
  }

  @Override
  public void save(UserSession session) {
    Objects.requireNonNull(session, "Session is required");

    jdbi.withHandle(handle -> handle.createUpdate("""
        INSERT INTO user_sessions (
            id, user_id, refresh_token_hash,
            expires_at, revoked_at, revocation_reason,
            created_at, last_used_at,
            device_info, ip_address
        )
        VALUES (
            :id, :userId, :refreshTokenHash,
            :expiresAt, :revokedAt, :revocationReason,
            :createdAt, :lastUsedAt,
            :deviceInfo, :ipAddress
        )
        """)
        .bind("id", session.id())
        .bind("userId", session.userId())
        .bind("refreshTokenHash", session.refreshTokenHash())
        .bind("expiresAt", session.expiresAt())
        .bind("revokedAt", session.revokedAt().orElse(null))
        .bind("revocationReason", session.revocationReason().orElse(null))
        .bind("createdAt", session.createdAt())
        .bind("lastUsedAt", session.lastUsedAt())
        .bind("deviceInfo", session.deviceInfo().orElse(null))
        .bind("ipAddress", session.ipAddress().orElse(null))
        .execute());
  }

  @Override
  public Optional<UserSession> findByRefreshTokenHash(String hash) {
    return jdbi.withHandle(handle -> handle.createQuery("""
        SELECT
            id, user_id, refresh_token_hash,
            expires_at, revoked_at, revocation_reason,
            created_at, last_used_at,
            device_info, ip_address
        FROM user_sessions
        WHERE refresh_token_hash = :hash
        """)
        .bind("hash", hash)
        .map(new SessionRowMapper())
        .findOne());
  }

  @Override
  public Optional<UserSession> findById(UUID id) {
    return jdbi.withHandle(handle -> handle.createQuery("""
        SELECT
            id, user_id, refresh_token_hash,
            expires_at, revoked_at, revocation_reason,
            created_at, last_used_at,
            device_info, ip_address
        FROM user_sessions
        WHERE id = :id
        """)
        .bind("id", id)
        .map(new SessionRowMapper())
        .findOne());
  }

  @Override
  public RefreshTokenRotationResult rotateRefreshToken(
      String currentRefreshTokenHash,
      UserSession replacementSession) {
    Objects.requireNonNull(currentRefreshTokenHash, "Current refresh token hash is required");
    Objects.requireNonNull(replacementSession, "Replacement session is required");

    return jdbi.inTransaction(handle -> {
      var current = handle.createQuery("""
          SELECT id, user_id, refresh_token_hash, expires_at, revoked_at, revocation_reason,
                 created_at, last_used_at, device_info, ip_address
          FROM user_sessions WHERE refresh_token_hash = :hash FOR UPDATE
          """)
          .bind("hash", currentRefreshTokenHash)
          .map(new SessionRowMapper())
          .findOne();
      if (current.isEmpty()) {
        return new RefreshTokenRotationResult(RefreshTokenRotationResult.Status.INVALID, null);
      }
      if (current.get().isRevoked()) {
        return new RefreshTokenRotationResult(RefreshTokenRotationResult.Status.REVOKED, current.get());
      }
      if (!current.get().isActive()) {
        return new RefreshTokenRotationResult(RefreshTokenRotationResult.Status.INVALID, current.get());
      }
      handle.createUpdate("""
          UPDATE user_sessions SET revoked_at = CURRENT_TIMESTAMP, revocation_reason = 'ROTATED'
          WHERE id = :id AND revoked_at IS NULL
          """).bind("id", current.get().id()).execute();
      handle.createUpdate("""
          INSERT INTO user_sessions (id, user_id, refresh_token_hash, expires_at, revoked_at,
            revocation_reason, created_at, last_used_at, device_info, ip_address)
          VALUES (:id, :userId, :refreshTokenHash, :expiresAt, :revokedAt, :revocationReason,
            :createdAt, :lastUsedAt, :deviceInfo, :ipAddress)
          """)
          .bind("id", replacementSession.id()).bind("userId", replacementSession.userId())
          .bind("refreshTokenHash", replacementSession.refreshTokenHash()).bind("expiresAt", replacementSession.expiresAt())
          .bindNull("revokedAt", Types.TIMESTAMP_WITH_TIMEZONE).bindNull("revocationReason", Types.VARCHAR).bind("createdAt", replacementSession.createdAt())
          .bind("lastUsedAt", replacementSession.lastUsedAt()).bind("deviceInfo", replacementSession.deviceInfo().orElse(null))
          .bind("ipAddress", replacementSession.ipAddress().orElse(null)).execute();
      return new RefreshTokenRotationResult(RefreshTokenRotationResult.Status.ROTATED, current.get());
    });
  }

  @Override
  public boolean isActive(UUID sessionId) {
    return jdbi.withHandle(handle -> handle.createQuery("""
        SELECT COUNT(*) > 0
        FROM user_sessions
        WHERE id = :id
          AND revoked_at IS NULL
          AND expires_at > CURRENT_TIMESTAMP
        """)
        .bind("id", sessionId)
        .mapTo(Boolean.class)
        .one());
  }

  @Override
  public void revoke(UUID sessionId, String reason) {
    jdbi.withHandle(handle -> handle.createUpdate("""
        UPDATE user_sessions
        SET revoked_at = CURRENT_TIMESTAMP,
            revocation_reason = :reason
        WHERE id = :id
          AND revoked_at IS NULL
        """)
        .bind("id", sessionId)
        .bind("reason", reason)
        .execute());
  }

  @Override
  public void revokeAll(UUID userId, String reason) {
    jdbi.withHandle(handle -> handle.createUpdate("""
        UPDATE user_sessions
        SET revoked_at = CURRENT_TIMESTAMP,
            revocation_reason = :reason
        WHERE user_id = :userId
          AND revoked_at IS NULL
        """)
        .bind("userId", userId)
        .bind("reason", reason)
        .execute());
  }

  private static Instant toInstant(OffsetDateTime odt) {
    return odt == null ? null : odt.toInstant();
  }

  private static final class SessionRowMapper implements RowMapper<UserSession> {

    @Override
    public UserSession map(ResultSet rs, StatementContext ctx) throws SQLException {
      return UserSession.restore(
          rs.getObject("id", UUID.class),
          rs.getObject("user_id", UUID.class),
          rs.getString("refresh_token_hash"),
          toInstant(rs.getObject("created_at", OffsetDateTime.class)),
          toInstant(rs.getObject("expires_at", OffsetDateTime.class)),
          toInstant(rs.getObject("last_used_at", OffsetDateTime.class)),
          toInstant(rs.getObject("revoked_at", OffsetDateTime.class)),
          rs.getString("revocation_reason"),
          rs.getString("device_info"),
          rs.getString("ip_address"));
    }

    private static java.time.Instant toInstant(OffsetDateTime odt) {
      return odt == null ? null : odt.toInstant();
    }
  }
}
