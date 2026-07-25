package com.playground.vacation.shared.security;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manages an EC P-256 key pair for JWT signing (ECDSA256).
 * <p>
 * Loads the key pair from Base64-encoded DER properties
 * ({@code security.jwt.private-key-base64} and
 * {@code security.jwt.public-key-base64}). If either property is absent or
 * blank, an ephemeral key pair is generated and a warning is logged.
 * This is only acceptable in development environments.
 */
public final class JwtKeyProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(JwtKeyProvider.class);

  private final ECPrivateKey privateKey;
  private final ECPublicKey publicKey;
  private final String keyId;

  private JwtKeyProvider(
      ECPrivateKey privateKey,
      ECPublicKey publicKey,
      String keyId) {
    this.privateKey = Objects.requireNonNull(privateKey, "Private key is required");
    this.publicKey = Objects.requireNonNull(publicKey, "Public key is required");
    this.keyId = Objects.requireNonNull(keyId, "Key id is required");
  }

  /**
   * Creates a provider from Base64-encoded DER strings. If blank, generates an
   * ephemeral key pair with a startup warning.
   */
  public static JwtKeyProvider fromBase64(
      String privateKeyBase64,
      String publicKeyBase64) {

    if (privateKeyBase64 == null || privateKeyBase64.isBlank()
        || publicKeyBase64 == null || publicKeyBase64.isBlank()) {

      LOGGER.warn(
          "JWT signing keys not configured -- generating an EPHEMERAL EC P-256 key pair. "
              + "All tokens will be invalidated on restart. "
              + "Set security.jwt.private-key-base64 and security.jwt.public-key-base64 for production.");

      return generate();
    }

    try {
      var kf = KeyFactory.getInstance("EC");
      var priv = (ECPrivateKey) kf.generatePrivate(
          new PKCS8EncodedKeySpec(Base64.getDecoder().decode(privateKeyBase64)));
      var pub = (ECPublicKey) kf.generatePublic(
          new X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64)));
      return new JwtKeyProvider(priv, pub, deriveKid(pub));
    } catch (Exception exception) {
      throw new IllegalStateException(
          "Failed to load JWT signing keys from configuration", exception);
    }
  }

  /** Generates a fresh EC P-256 key pair and logs the Base64-encoded values. */
  public static JwtKeyProvider generate() {
    try {
      var kpg = KeyPairGenerator.getInstance("EC");
      kpg.initialize(new ECGenParameterSpec("secp256r1"));
      KeyPair kp = kpg.generateKeyPair();
      var priv = (ECPrivateKey) kp.getPrivate();
      var pub = (ECPublicKey) kp.getPublic();
      var kid = deriveKid(pub);

      LOGGER.info(
          "Generated ephemeral EC P-256 key pair (kid={}). "
              + "Add the following to application.properties to make it persistent:%n"
              + "  security.jwt.private-key-base64={}%n"
              + "  security.jwt.public-key-base64={}",
          kid,
          Base64.getEncoder().encodeToString(priv.getEncoded()),
          Base64.getEncoder().encodeToString(pub.getEncoded()));

      return new JwtKeyProvider(priv, pub, kid);
    } catch (NoSuchAlgorithmException | java.security.InvalidAlgorithmParameterException exception) {
      throw new IllegalStateException(
          "EC algorithm not available in this JVM", exception);
    }
  }

  private static String deriveKid(ECPublicKey pub) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(pub.getEncoded());
      return HexFormat.of().formatHex(hash).substring(0, 16);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 not available", exception);
    }
  }

  public ECPrivateKey privateKey() {
    return privateKey;
  }

  public ECPublicKey publicKey() {
    return publicKey;
  }

  public String keyId() {
    return keyId;
  }
}