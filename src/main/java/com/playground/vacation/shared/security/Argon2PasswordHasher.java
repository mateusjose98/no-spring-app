package com.playground.vacation.shared.security;

import de.mkammerer.argon2.Argon2Factory;

public final class Argon2PasswordHasher {
  private static final int ITERATIONS = 3;
  private static final int MEMORY_KIB = 65_536;
  private static final int PARALLELISM = 1;

  public String hash(char[] password) {
    var argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);
    try { return argon2.hash(ITERATIONS, MEMORY_KIB, PARALLELISM, password); }
    finally { argon2.wipeArray(password); }
  }

  public boolean matches(char[] password, String hash) {
    var argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);
    try { return hash != null && argon2.verify(hash, password); }
    finally { argon2.wipeArray(password); }
  }
}
