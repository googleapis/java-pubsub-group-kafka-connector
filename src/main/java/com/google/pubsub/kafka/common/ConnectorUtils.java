/*
 * Copyright 2016 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.google.pubsub.kafka.common;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.protobuf.ByteString;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.apache.kafka.common.config.ConfigDef;
import org.apache.kafka.common.config.ConfigException;

/** Utility methods and constants that are repeated across one or more classes. */
public final class ConnectorUtils {
  private ConnectorUtils() {}

  public static final String SCHEMA_NAME = ByteString.class.getName();
  public static final String CPS_SUBSCRIPTION_FORMAT = "projects/%s/subscriptions/%s";
  public static final String CPS_PROJECT_CONFIG = "cps.project";
  public static final String CPS_TOPIC_CONFIG = "cps.topic";
  public static final String CPS_ENDPOINT = "cps.endpoint";
  public static final String CPS_DEFAULT_ENDPOINT = "pubsub.googleapis.com:443";
  static final String GOOGLE_CLOUD_UNIVERSE_DOMAIN = "GOOGLE_CLOUD_UNIVERSE_DOMAIN";
  static final String DEFAULT_UNIVERSE_DOMAIN = "googleapis.com";
  public static final String CPS_USE_EMULATOR = "cps.useEmulator";
  public static final String PUBSUB_EMULATOR_HOST = "PUBSUB_EMULATOR_HOST";
  public static final String CPS_ENFORCE_OFFICIAL_ENDPOINTS = "CPS_ENFORCE_OFFICIAL_ENDPOINTS";
  public static final String CPS_MESSAGE_KEY_ATTRIBUTE = "key";
  public static final String CPS_ORDERING_KEY_ATTRIBUTE = "orderingKey";
  public static final String CPS_MESSAGE_ID_ATTRIBUTE = "messageId";
  public static final String GCP_CREDENTIALS_FILE_PATH_CONFIG = "gcp.credentials.file.path";
  public static final String GCP_CREDENTIALS_JSON_CONFIG = "gcp.credentials.json";
  public static final String GCP_SA_CREDENTIALS_FILE_PATH_CONFIG = "gcp.sa.credentials.file.path";
  public static final String GCP_SA_CREDENTIALS_JSON_CONFIG = "gcp.sa.credentials.json";
  public static final String KAFKA_MESSAGE_CPS_BODY_FIELD = "message";
  public static final String KAFKA_TOPIC_ATTRIBUTE = "kafka.topic";
  public static final String KAFKA_PARTITION_ATTRIBUTE = "kafka.partition";
  public static final String KAFKA_OFFSET_ATTRIBUTE = "kafka.offset";
  public static final String KAFKA_TIMESTAMP_ATTRIBUTE = "kafka.timestamp";

  /**
   * Pattern matching the global Google Cloud Pub/Sub endpoint for {@code googleapis.com}.
   *
   * @deprecated Use {@link #isAllowedCpsHost(String)} instead.
   */
  @Deprecated
  public static final Pattern GLOBAL_ENDPOINT_PATTERN =
      Pattern.compile("^pubsub\\.googleapis\\.com$");

  /**
   * Pattern matching locational Google Cloud Pub/Sub endpoints for {@code googleapis.com} (e.g.
   * {@code us-central1-pubsub.googleapis.com}).
   *
   * @deprecated Use {@link #isAllowedCpsHost(String)} instead.
   */
  @Deprecated
  public static final Pattern LOCATIONAL_ENDPOINT_PATTERN =
      Pattern.compile("^[a-z]+-[a-z]+[0-9]+-pubsub\\.googleapis\\.com$");

  /**
   * Pattern matching regional Google Cloud Pub/Sub endpoints for {@code googleapis.com} (e.g.
   * {@code pubsub.us-central1.rep.googleapis.com}).
   *
   * @deprecated Use {@link #isAllowedCpsHost(String)} instead.
   */
  @Deprecated
  public static final Pattern REGIONAL_REP_ENDPOINT_PATTERN =
      Pattern.compile("^pubsub\\.[a-z]+-[a-z]+[0-9]+\\.rep\\.googleapis\\.com$");

  // Maximum DNS hostname length per RFC 1035; also prevents regex recursion on pathological inputs.
  private static final int MAX_HOST_LENGTH = 253;

  private static final Pattern REGION_PATTERN = Pattern.compile("^[a-z]+(?:-[a-z]+)+[0-9]+[a-z]?$");

  private static final Pattern UNIVERSE_DOMAIN_PATTERN =
      Pattern.compile(
          "^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]*[a-z0-9])?)*\\.[a-z]{2,}$");

  private static boolean isAscii(String value) {
    for (int i = 0; i < value.length(); i++) {
      if (value.charAt(i) >= 128) {
        return false;
      }
    }
    return true;
  }

  private static boolean isValidUniverseDomain(String universeDomain) {
    if (universeDomain == null
        || universeDomain.length() > MAX_HOST_LENGTH
        || !isAscii(universeDomain)) {
      return false;
    }
    return UNIVERSE_DOMAIN_PATTERN.matcher(universeDomain.toLowerCase(Locale.ROOT)).matches();
  }

  public static boolean isAllowedCpsHost(String host) {
    return isAllowedCpsHost(host, DEFAULT_UNIVERSE_DOMAIN);
  }

  static boolean isAllowedCpsHost(String host, String universeDomain) {
    if (host == null || universeDomain == null || host.length() > MAX_HOST_LENGTH) {
      return false;
    }
    String trimmedDomain = universeDomain.trim();
    if (trimmedDomain.length() > MAX_HOST_LENGTH || !isAscii(host) || !isAscii(trimmedDomain)) {
      return false;
    }
    String normalizedDomain = trimmedDomain.toLowerCase(Locale.ROOT);
    if (!isValidUniverseDomain(normalizedDomain)) {
      return false;
    }
    String normalizedHost = host.toLowerCase(Locale.ROOT);
    if (normalizedHost.equals("pubsub." + normalizedDomain)) {
      return true;
    }

    String locationalSuffix = "-pubsub." + normalizedDomain;
    if (normalizedHost.endsWith(locationalSuffix)) {
      String region =
          normalizedHost.substring(0, normalizedHost.length() - locationalSuffix.length());
      return REGION_PATTERN.matcher(region).matches();
    }

    String regionalPrefix = "pubsub.";
    String regionalSuffix = ".rep." + normalizedDomain;
    if (normalizedHost.startsWith(regionalPrefix) && normalizedHost.endsWith(regionalSuffix)) {
      int start = regionalPrefix.length();
      int end = normalizedHost.length() - regionalSuffix.length();
      if (end > start) {
        return REGION_PATTERN.matcher(normalizedHost.substring(start, end)).matches();
      }
    }

    return false;
  }

  public static void validateEndpoint(String endpoint) {
    validateEndpoint(endpoint, DEFAULT_UNIVERSE_DOMAIN);
  }

  static void validateEndpoint(String endpoint, String universeDomain) {
    if (endpoint == null || endpoint.trim().isEmpty()) {
      throw new ConfigException(CPS_ENDPOINT, endpoint, "Endpoint cannot be null or empty.");
    }
    String trimmed = endpoint.trim();

    int colonIndex = trimmed.lastIndexOf(':');
    if (colonIndex <= 0
        || colonIndex != trimmed.indexOf(':')
        || colonIndex == trimmed.length() - 1
        || trimmed.contains("/")
        || trimmed.contains("\\")
        || trimmed.contains("?")
        || trimmed.contains("#")
        || trimmed.contains("@")) {
      throw new ConfigException(
          CPS_ENDPOINT,
          endpoint,
          "Endpoint must be in '<host>:<port>' format (e.g., 'pubsub.googleapis.com:443').");
    }

    String host = trimmed.substring(0, colonIndex);
    String portStr = trimmed.substring(colonIndex + 1);

    if (!isAllowedCpsHost(host, universeDomain)) {
      throw new ConfigException(
          CPS_ENDPOINT, endpoint, "Host is not an allowed Cloud Pub/Sub endpoint.");
    }

    int port;
    try {
      port = Integer.parseInt(portStr);
    } catch (NumberFormatException unused) {
      port = -1;
    }
    if (port < 1 || port > 65535) {
      throw new ConfigException(CPS_ENDPOINT, endpoint, "Port must be between 1 and 65535.");
    }
  }

  /** Validator class for {@link ConnectorUtils#CPS_ENDPOINT}. */
  public static final class CpsEndpointValidator implements ConfigDef.Validator {
    private final Supplier<String> envLookup;
    private final Supplier<String> universeDomainLookup;

    public CpsEndpointValidator() {
      this(
          () -> System.getenv(CPS_ENFORCE_OFFICIAL_ENDPOINTS),
          () -> System.getenv(GOOGLE_CLOUD_UNIVERSE_DOMAIN));
    }

    CpsEndpointValidator(Supplier<String> envLookup) {
      this(envLookup, () -> DEFAULT_UNIVERSE_DOMAIN);
    }

    CpsEndpointValidator(Supplier<String> envLookup, Supplier<String> universeDomainLookup) {
      this.envLookup = envLookup;
      this.universeDomainLookup = universeDomainLookup;
    }

    @Override
    public void ensureValid(String name, Object o) {
      String enforceOfficialEndpoints = envLookup.get();
      if (!Boolean.parseBoolean(enforceOfficialEndpoints)
          && !Objects.equals(enforceOfficialEndpoints, "1")) {
        return;
      }
      if (o == null || o.toString().trim().isEmpty()) {
        return;
      }
      String universeDomain = universeDomainLookup.get();
      if (universeDomain == null || universeDomain.trim().isEmpty()) {
        universeDomain = DEFAULT_UNIVERSE_DOMAIN;
      }
      validateEndpoint(o.toString(), universeDomain);
    }

    @Override
    public String toString() {
      return "Official Cloud Pub/Sub endpoint in '<host>:<port>' format (e.g.,"
          + " 'pubsub.googleapis.com:443'), or empty to use the default for the universe domain";
    }
  }

  private static ScheduledExecutorService newDaemonExecutor(String prefix) {
    return Executors.newScheduledThreadPool(
        Math.max(4, Runtime.getRuntime().availableProcessors() * 5),
        new ThreadFactoryBuilder().setDaemon(true).setNameFormat(prefix + "-%d").build());
  }

  // A shared executor for Pub/Sub clients to use.
  private static Optional<ScheduledExecutorService> systemExecutor = Optional.empty();

  public static synchronized ScheduledExecutorService getSystemExecutor() {
    if (!systemExecutor.isPresent()) {
      systemExecutor = Optional.of(newDaemonExecutor("pubsub-connect-system"));
    }
    return systemExecutor.get();
  }

  // Resolve the endpoint. When using the emulator, prefer PUBSUB_EMULATOR_HOST and fall back to
  // the configured cps.endpoint.
  public static String getPubsubEndpoint(boolean useEmulator, String cpsEndpoint) {
    return getPubsubEndpoint(useEmulator, cpsEndpoint, () -> System.getenv(PUBSUB_EMULATOR_HOST));
  }

  static String getPubsubEndpoint(
      boolean useEmulator, String cpsEndpoint, Supplier<String> emulatorHostLookup) {
    String endpoint = cpsEndpoint == null ? "" : cpsEndpoint.trim();
    if (useEmulator) {
      String emulatorHost = emulatorHostLookup.get();
      if (emulatorHost != null && !emulatorHost.trim().isEmpty()) {
        return emulatorHost.trim();
      }
      if (!endpoint.isEmpty()) {
        return endpoint;
      }
      throw new ConfigException(
          CPS_ENDPOINT,
          cpsEndpoint,
          "When "
              + CPS_USE_EMULATOR
              + " is true, either "
              + PUBSUB_EMULATOR_HOST
              + " or "
              + CPS_ENDPOINT
              + " must be set.");
    }

    return endpoint;
  }
}
