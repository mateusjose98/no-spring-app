package com.playground.vacation.core.users.adapter.in;

import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.users.adapter.in.dto.LoginRequest;
import com.playground.vacation.core.users.application.port.in.LoginUseCase;
import com.playground.vacation.core.users.application.port.in.LoginUseCase.LoginInput;
import com.playground.vacation.core.users.application.port.in.LogoutAllDevicesUseCase;
import com.playground.vacation.core.users.application.port.in.LogoutAllDevicesUseCase.LogoutAllInput;
import com.playground.vacation.core.users.application.port.in.LogoutUseCase;
import com.playground.vacation.core.users.application.port.in.LogoutUseCase.LogoutInput;
import com.playground.vacation.core.users.application.port.in.RefreshTokenUseCase;
import com.playground.vacation.core.users.application.port.in.RefreshTokenUseCase.RefreshInput;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.security.JwtTokenService;
import com.playground.vacation.shared.security.RevokedTokenCache;

import io.javalin.http.Context;

public final class AuthController {

  private static final String REFRESH_TOKEN_COOKIE = "refresh_token";

  private final LoginUseCase loginUseCase;
  private final RefreshTokenUseCase refreshTokenUseCase;
  private final LogoutUseCase logoutUseCase;
  private final LogoutAllDevicesUseCase logoutAllDevicesUseCase;
  private final RevokedTokenCache revokedTokenCache;
  private final long refreshTokenDays;
  private final boolean secureCookie;

  public AuthController(
      LoginUseCase loginUseCase,
      RefreshTokenUseCase refreshTokenUseCase,
      LogoutUseCase logoutUseCase,
      LogoutAllDevicesUseCase logoutAllDevicesUseCase,
      RevokedTokenCache revokedTokenCache,
      long refreshTokenDays,
      boolean secureCookie) {

    this.loginUseCase = Objects.requireNonNull(loginUseCase, "Login use case is required");
    this.refreshTokenUseCase = Objects.requireNonNull(
        refreshTokenUseCase, "Refresh token use case is required");
    this.logoutUseCase = Objects.requireNonNull(logoutUseCase, "Logout use case is required");
    this.logoutAllDevicesUseCase = Objects.requireNonNull(
        logoutAllDevicesUseCase, "Logout-all use case is required");
    this.revokedTokenCache = Objects.requireNonNull(
        revokedTokenCache, "Revoked token cache is required");
    this.refreshTokenDays = refreshTokenDays;
    this.secureCookie = secureCookie;
  }

  /** POST /auth/login — public endpoint. */
  public void login(Context ctx) {
    var request = ctx.bodyAsClass(LoginRequest.class);

    var result = loginUseCase.execute(new LoginInput(
        request.email(),
        request.password(),
        ctx.ip(),
        ctx.userAgent()));

    if (result.isSuccess()) {
      var data = result.requiredData();
      setRefreshTokenCookie(ctx, data.refreshToken(), data.refreshTokenExpiresInSeconds());
      ctx.status(200);
      ctx.json(ApiResponse.success(new LoginResponseData(
          data.accessToken(),
          "Bearer",
          data.accessTokenExpiresInSeconds())));
      return;
    }

    ctx.status(toHttpStatus(result.type()));
    ctx.json(ApiResponse.failure(result.errors()));
  }

  /** POST /auth/refresh — public endpoint; reads refresh token from cookie. */
  public void refresh(Context ctx) {
    var rawToken = ctx.cookie(REFRESH_TOKEN_COOKIE);

    if (rawToken == null || rawToken.isBlank()) {
      ctx.status(401);
      ctx.json(ApiResponse.failure(
          List.of(ValidationError.global(
              "REFRESH_TOKEN_MISSING",
              "Refresh token cookie is missing"))));
      return;
    }

    var result = refreshTokenUseCase.execute(new RefreshInput(
        rawToken, ctx.ip(), ctx.userAgent()));

    if (result.isSuccess()) {
      var data = result.requiredData();
      setRefreshTokenCookie(ctx, data.newRefreshToken(), data.refreshTokenExpiresInSeconds());
      ctx.status(200);
      ctx.json(ApiResponse.success(new LoginResponseData(
          data.accessToken(),
          "Bearer",
          data.accessTokenExpiresInSeconds())));
      return;
    }

    clearRefreshTokenCookie(ctx);
    ctx.status(toHttpStatus(result.type()));
    ctx.json(ApiResponse.failure(result.errors()));
  }

  /** POST /auth/logout — protected endpoint; requires valid JWT. */
  public void logout(Context ctx) {
    var principal = (JwtTokenService.Principal) ctx.attribute("principal");

    var result = logoutUseCase.execute(new LogoutInput(principal.sessionId()));

    if (result.isSuccess()) {
      revokedTokenCache.revoke(principal.tokenId(), principal.expiresAt());
      clearRefreshTokenCookie(ctx);
      ctx.status(200);
      ctx.json(ApiResponse.success(null));
      return;
    }

    ctx.status(toHttpStatus(result.type()));
    ctx.json(ApiResponse.failure(result.errors()));
  }

  /** POST /auth/logout/all — protected endpoint; invalidates all sessions. */
  public void logoutAll(Context ctx) {
    var principal = (JwtTokenService.Principal) ctx.attribute("principal");

    var result = logoutAllDevicesUseCase.execute(
        new LogoutAllInput(principal.userId()));

    if (result.isSuccess()) {
      revokedTokenCache.revoke(principal.tokenId(), principal.expiresAt());
      clearRefreshTokenCookie(ctx);
      ctx.status(200);
      ctx.json(ApiResponse.success(null));
      return;
    }

    ctx.status(toHttpStatus(result.type()));
    ctx.json(ApiResponse.failure(result.errors()));
  }

  // --- helpers ---

  private void setRefreshTokenCookie(Context ctx, String token, long maxAgeSeconds) {
    var cookie = new io.javalin.http.Cookie(REFRESH_TOKEN_COOKIE, token);
    cookie.setHttpOnly(true);
    cookie.setSecure(secureCookie);
    cookie.setSameSite(io.javalin.http.SameSite.STRICT);
    cookie.setPath("/auth/refresh");
    cookie.setMaxAge((int) maxAgeSeconds);
    ctx.cookie(cookie);
  }

  private void clearRefreshTokenCookie(Context ctx) {
    var cookie = new io.javalin.http.Cookie(REFRESH_TOKEN_COOKIE, "");
    cookie.setHttpOnly(true);
    cookie.setSecure(secureCookie);
    cookie.setSameSite(io.javalin.http.SameSite.STRICT);
    cookie.setPath("/auth/refresh");
    cookie.setMaxAge(0);
    ctx.cookie(cookie);
  }

  private int toHttpStatus(ResultType type) {
    return switch (type) {
      case VALIDATION_ERROR -> 422;
      case CONFLICT -> 409;
      case NOT_FOUND -> 404;
      case UNAUTHORIZED -> 401;
      case FORBIDDEN -> 403;
      case SUCCESS -> 200;
    };
  }

  public record LoginResponseData(
      String accessToken,
      String tokenType,
      long expiresIn) {
  }
}
