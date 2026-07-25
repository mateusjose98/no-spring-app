package com.playground.vacation.bootstrap;

import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.playground.vacation.core.users.application.port.in.CreateUserUseCase;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase.CreateUserInput;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.domain.model.UserPermission;
import com.playground.vacation.shared.application.security.SystemActor;

/**
 * Provisions the first administrator account on startup if it does not already
 * exist. Credentials are read from {@code security.bootstrap-admin.email} and
 * {@code security.bootstrap-admin.password}.
 * <p>
 * This is a system-level call (no caller permission required). In production,
 * set the admin email and a strong password and then rotate or remove the
 * property before deployment.
 */
public final class AdminBootstrapper {

  private static final Logger LOGGER = LoggerFactory.getLogger(AdminBootstrapper.class);

  private AdminBootstrapper() {
  }

  public static void provision(
      ApplicationProperties properties,
      UserRepository userRepository,
      CreateUserUseCase createUserUseCase) {

    var email = properties.get("security.bootstrap-admin.email", "");
    var password = properties.get("security.bootstrap-admin.password", "");

    if (email.isBlank() || password.isBlank()) {
      LOGGER.info("Bootstrap admin not configured — skipping admin provisioning");
      return;
    }

    var normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);

    if (userRepository.findByEmail(normalizedEmail).isPresent()) {
      LOGGER.debug("Bootstrap admin already exists, skipping");
      return;
    }

    var allPermissions = Set.of(UserPermission.values());

    // callerId == null → system call, bypasses USER_WRITE permission check.
    var input = new CreateUserInput(
        "Administrator",
        normalizedEmail,
        password,
        allPermissions,
        SystemActor.BOOTSTRAP);

    var result = createUserUseCase.execute(input);

    if (result.isSuccess()) {
      LOGGER.info(
          "Bootstrap admin provisioned (email={}). "
              + "Change the password and update or remove the bootstrap properties.",
          normalizedEmail);
    } else {
      LOGGER.error(
          "Failed to provision bootstrap admin: {}",
          result.errors());
    }
  }
}
