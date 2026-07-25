package com.playground.vacation.bootstrap;

import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.application.port.out.UserSessionRepository;
import com.playground.vacation.core.users.domain.model.UserAccountStatus;
import com.playground.vacation.core.users.domain.model.UserPermission;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.security.JwtTokenService;
import com.playground.vacation.shared.security.RevokedTokenCache;

import io.javalin.http.Context;

/**
 * Javalin {@code before}-handler chain that enforces authentication and
 * authorisation.
 * <p>
 * Order: public-route check → Bearer extraction → JWT validation →
 * JTI revocation check → session liveness → user active + session-version →
 * principal bound to context.
 */
public final class SecurityFilter {

  private static final Logger LOGGER = LoggerFactory.getLogger(SecurityFilter.class);

  /** Paths that do not require a Bearer token. */
  private static final Set<String> PUBLIC_PATHS = Set.of(
      "/health",
      "/auth/login",
      "/auth/refresh");

  private final JwtTokenService jwtTokenService;
  private final UserSessionRepository sessionRepository;
  private final UserRepository userRepository;
  private final RevokedTokenCache revokedTokenCache;

  public SecurityFilter(
      JwtTokenService jwtTokenService,
      UserSessionRepository sessionRepository,
      UserRepository userRepository,
      RevokedTokenCache revokedTokenCache) {

    this.jwtTokenService = jwtTokenService;
    this.sessionRepository = sessionRepository;
    this.userRepository = userRepository;
    this.revokedTokenCache = revokedTokenCache;
  }

  public void apply(Context ctx) {
    if (PUBLIC_PATHS.contains(ctx.path())) {
      return;
    }

    var authHeader = ctx.header("Authorization");
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      halt401(ctx, "MISSING_TOKEN", "Authorization header with Bearer token is required");
      return;
    }

    var token = authHeader.substring("Bearer ".length());

    JwtTokenService.Principal jwtPrincipal;
    try {
      jwtPrincipal = jwtTokenService.verify(token);
    } catch (JWTVerificationException exception) {
      LOGGER.debug("JWT verification failed: {}", exception.getMessage());
      halt401(ctx, "INVALID_TOKEN", "Token is invalid or has expired");
      return;
    }

    // JTI revocation (for immediately-logged-out tokens).
    if (revokedTokenCache.isRevoked(jwtPrincipal.tokenId())) {
      halt401(ctx, "TOKEN_REVOKED", "Token has been revoked");
      return;
    }

    // Session liveness.
    if (!sessionRepository.isActive(jwtPrincipal.sessionId())) {
      halt401(ctx, "SESSION_INACTIVE", "Session is no longer active");
      return;
    }

    // User state + session-version check.
    var userOpt = userRepository.findById(jwtPrincipal.userId());
    if (userOpt.isEmpty()) {
      halt401(ctx, "USER_NOT_FOUND", "Authenticated user not found");
      return;
    }

    var user = userOpt.get();

    if (user.accountStatus() != UserAccountStatus.ACTIVE) {
      halt401(ctx, "ACCOUNT_INACTIVE", "Account is not active");
      return;
    }

    // Session-version mismatch means the user did "logout from all devices".
    if (user.sessionVersion() != jwtPrincipal.sessionVersion()) {
      halt401(ctx, "SESSION_VERSION_MISMATCH",
          "Session was invalidated; please log in again");
      return;
    }

    // Bind the authenticated principal (with permissions) to this request.
    var principal = new AuthenticatedPrincipal(
        jwtPrincipal.userId(),
        jwtPrincipal.sessionId(),
        jwtPrincipal.tokenId(),
        jwtPrincipal.expiresAt(),
        jwtPrincipal.sessionVersion(),
        user.permissions());

    ctx.attribute("principal", principal.toJwtPrincipal());
    ctx.attribute("authenticatedPrincipal", principal);
  }

  private static void halt401(Context ctx, String code, String message) {
    ctx.status(401);
    ctx.json(ApiResponse.failure(
        List.of(ValidationError.global(code, message))));
    ctx.skipRemainingHandlers();
  }

  /**
   * Enriched principal stored in the request context under
   * {@code "authenticatedPrincipal"}.
   */
  public record AuthenticatedPrincipal(
      java.util.UUID userId,
      java.util.UUID sessionId,
      java.util.UUID tokenId,
      java.time.Instant expiresAt,
      int sessionVersion,
      Set<UserPermission> permissions) {

    public boolean hasPermission(UserPermission permission) {
      return permissions.contains(permission);
    }

    /** Returns the slim JWT-level principal for controllers that only need IDs. */
    public JwtTokenService.Principal toJwtPrincipal() {
      return new JwtTokenService.Principal(
          userId, sessionId, tokenId, expiresAt, sessionVersion);
    }
  }
}
