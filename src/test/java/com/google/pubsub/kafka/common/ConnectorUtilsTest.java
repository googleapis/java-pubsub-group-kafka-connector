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

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertThrows;

import java.util.Arrays;
import java.util.Objects;
import org.apache.kafka.common.config.ConfigException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class ConnectorUtilsTest {

  @Test
  public void testValidDefaultEndpoint() {
    ConnectorUtils.validateEndpoint(ConnectorUtils.CPS_DEFAULT_ENDPOINT);
  }

  @Test
  public void testIsAllowedCpsHost() {
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.googleapis.com")).isTrue();
    assertThat(ConnectorUtils.isAllowedCpsHost("asia-east1-pubsub.googleapis.com")).isTrue();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.asia-east1.rep.googleapis.com")).isTrue();

    // Uppercase / mixed case allowed (case-insensitive)
    assertThat(ConnectorUtils.isAllowedCpsHost("PUBSUB.GOOGLEAPIS.COM")).isTrue();
    assertThat(ConnectorUtils.isAllowedCpsHost("PubSub.GoogleApis.Com")).isTrue();
    assertThat(ConnectorUtils.isAllowedCpsHost("ASIA-EAST1-PUBSUB.GOOGLEAPIS.COM")).isTrue();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.asia-east1.REP.googleapis.com")).isTrue();

    // Hosts with ports or paths rejected by host matcher
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.googleapis.com:443")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.googleapis.com\\foo")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("evil.com")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("169.254.169.254")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost(null)).isFalse();
  }

  @Test
  public void testValidGlobalEndpoints() {
    ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.googleapis.com:80");
    ConnectorUtils.validateEndpoint("  pubsub.googleapis.com:443  ");
  }

  @Test
  public void testValidLocationalEndpoints() {
    ConnectorUtils.validateEndpoint("asia-east1-pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("us-central1-pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("europe-west1-pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("northamerica-northeast1-pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("southamerica-east1-pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("australia-southeast1-pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("me-central1-pubsub.googleapis.com:443");
    ConnectorUtils.validateEndpoint("africa-south1-pubsub.googleapis.com:443");
  }

  @Test
  public void testValidRegionalEndpoints() {
    ConnectorUtils.validateEndpoint("pubsub.asia-east1.rep.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.us-central1.rep.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.europe-west1.rep.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.northamerica-northeast1.rep.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.southamerica-east1.rep.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.australia-southeast1.rep.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.me-central1.rep.googleapis.com:443");
    ConnectorUtils.validateEndpoint("pubsub.africa-south1.rep.googleapis.com:443");
  }

  @Test
  public void testValidEndpoints_caseInsensitive() {
    ConnectorUtils.validateEndpoint("PUBSUB.GOOGLEAPIS.COM:443");
    ConnectorUtils.validateEndpoint("PubSub.GoogleApis.Com:443");
    ConnectorUtils.validateEndpoint("ASIA-EAST1-PUBSUB.GOOGLEAPIS.COM:443");
    ConnectorUtils.validateEndpoint("Asia-East1-Pubsub.Googleapis.com:443");
    ConnectorUtils.validateEndpoint("PUBSUB.ASIA-EAST1.REP.GOOGLEAPIS.COM:443");
    ConnectorUtils.validateEndpoint("pubsub.Asia-East1.rep.googleapis.com:443");
  }

  @Test
  public void testInvalidEndpoints_nullOrEmpty() {
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint(null));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint(""));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("   "));
  }

  @Test
  public void testInvalidEndpoints_missingPort() {
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("asia-east1-pubsub.googleapis.com"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.asia-east1.rep.googleapis.com"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:"));
  }

  @Test
  public void testInvalidEndpoints_ssrfMetadataAndIps() {
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("169.254.169.254"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("169.254.169.254:80"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("http://169.254.169.254/computeMetadata/v1/"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("http://169.254.169.254:80"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("127.0.0.1"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("127.0.0.1:8080"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("10.0.0.1:443"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("192.168.1.1:443"));
  }

  @Test
  public void testInvalidEndpoints_localhostAndArbitraryDomains() {
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("localhost"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("localhost:8080"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("evil.com:443"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("attacker.com:443"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.attacker.com:443"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("googleapis.com:443"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("google.com:443"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("storage.googleapis.com:443"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("compute.googleapis.com:443"));
  }

  @Test
  public void testInvalidEndpoints_subdomainSpoofing() {
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com.evil.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("PUBSUB.GOOGLEAPIS.COM.EVIL.COM:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("asia-east1-pubsub.googleapis.com.attacker.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.asia-east1.rep.googleapis.com.evil.com:443"));
  }

  @Test
  public void testInvalidEndpoints_malformedRegionNames() {
    // Missing region structure (no hyphen/numbers)
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("foo-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("evil-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.evil.rep.googleapis.com:443"));

    // Numbers before hyphen / pure numeric
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("123-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("123-456-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.123.rep.googleapis.com:443"));

    // Missing trailing region number
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("us-central-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.us-central.rep.googleapis.com:443"));

    // Malformed multi-hyphen region names (missing trailing number, double/leading hyphen,
    // hyphen before trailing number)
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("a-b-c-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("a--b1-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("-us-east1-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("us-central-1-pubsub.googleapis.com:443"));
  }

  @Test
  public void testValidMultiHyphenRegionEndpoints() {
    String customDomain = "my-universe.example.com";
    ConnectorUtils.validateEndpoint(
        "region-sub-east1-pubsub." + customDomain + ":443", customDomain);
    ConnectorUtils.validateEndpoint(
        "region-alt-east1-pubsub." + customDomain + ":443", customDomain);
    ConnectorUtils.validateEndpoint(
        "region-sub-west2-pubsub." + customDomain + ":443", customDomain);
    ConnectorUtils.validateEndpoint(
        "u-region-sub-east1-pubsub." + customDomain + ":443", customDomain);
    ConnectorUtils.validateEndpoint(
        "pubsub.region-sub-east1.rep." + customDomain + ":443", customDomain);
    ConnectorUtils.validateEndpoint(
        "pubsub.u-region-sub-east1.rep." + customDomain + ":443", customDomain);
  }

  @Test
  public void testInvalidEndpoints_userInfo() {
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("user:pass@pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443@evil.com"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("user@pubsub.googleapis.com:443"));
  }

  @Test
  public void testInvalidEndpoints_pathsQueryFragment() {
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443/"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443\\"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443/v1/projects"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443\\v1\\projects"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443/foo"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443\\foo"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com\\foo:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443?query=1"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443#frag"));
  }

  @Test
  public void testInvalidEndpoints_schemes() {
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("https://pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("https://pubsub.googleapis.com"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("http://pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("http://pubsub.googleapis.com"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("//pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("\\\\pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("ftp://pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("file:///etc/passwd"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("javascript:alert(1)"));
  }

  @Test
  public void testInvalidEndpoints_ports() {
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:0"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:65536"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:-5"));
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:abc"));
    assertThrows(
        ConfigException.class,
        () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:443:443"));
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint(":443"));
  }

  @Test
  public void testCpsEndpointValidatorToString() {
    ConnectorUtils.CpsEndpointValidator validator = new ConnectorUtils.CpsEndpointValidator();
    assertThat(validator.toString())
        .isEqualTo(
            "Official Cloud Pub/Sub endpoint in '<host>:<port>' format (e.g.,"
                + " 'pubsub.googleapis.com:443'), or empty to use the default for the universe"
                + " domain");
  }

  @Test
  public void testCpsEndpointValidator_disabledWhenUnset() {
    ConnectorUtils.CpsEndpointValidator validator =
        new ConnectorUtils.CpsEndpointValidator(() -> null);

    // Any endpoint is allowed when enforcement is unset / disabled
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.googleapis.com:443");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "evil.com:443");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "169.254.169.254:80");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "not-an-endpoint");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, null);
  }

  @Test
  public void testCpsEndpointValidator_disabledWhenFalseOrOtherValues() {
    for (String disabledVal : Arrays.asList("false", "FALSE", "0", "random", "")) {
      ConnectorUtils.CpsEndpointValidator validator =
          new ConnectorUtils.CpsEndpointValidator(() -> disabledVal);

      validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085");
      validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "evil.com:443");
      validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, null);
    }
  }

  @Test
  public void testCpsEndpointValidator_enabledWithTrue() {
    ConnectorUtils.CpsEndpointValidator validator =
        new ConnectorUtils.CpsEndpointValidator(() -> "true");

    // Official endpoints and unset/empty endpoints pass
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.googleapis.com:443");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "us-central1-pubsub.googleapis.com:443");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.us-central1.rep.googleapis.com:443");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "PUBSUB.GOOGLEAPIS.COM:443");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, null);
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "");
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "   ");

    // Unofficial or invalid endpoints fail
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085"));
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "evil.com:443"));
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "169.254.169.254:80"));
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.googleapis.com"));
  }

  @Test
  public void testCpsEndpointValidator_enabledWithOne() {
    ConnectorUtils.CpsEndpointValidator validator =
        new ConnectorUtils.CpsEndpointValidator(() -> "1");

    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.googleapis.com:443");
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085"));
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "evil.com:443"));
  }

  @Test
  public void testCpsEndpointValidator_defaultConstructor() {
    ConnectorUtils.CpsEndpointValidator validator = new ConnectorUtils.CpsEndpointValidator();
    // Official endpoint always passes
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.googleapis.com:443");

    String env = System.getenv(ConnectorUtils.CPS_ENFORCE_OFFICIAL_ENDPOINTS);
    if (!Boolean.parseBoolean(env) && !Objects.equals(env, "1")) {
      validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085");
    } else {
      assertThrows(
          ConfigException.class,
          () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085"));
    }
  }

  @Test
  public void testCpsEndpointValidator_ignoresSystemProperty() {
    String originalProp = System.getProperty(ConnectorUtils.CPS_ENFORCE_OFFICIAL_ENDPOINTS);
    try {
      String env = System.getenv(ConnectorUtils.CPS_ENFORCE_OFFICIAL_ENDPOINTS);
      boolean envEnabled = Boolean.parseBoolean(env) || Objects.equals(env, "1");
      if (envEnabled) {
        // Setting system property to false must be ignored; env var still enforces endpoints.
        System.setProperty(ConnectorUtils.CPS_ENFORCE_OFFICIAL_ENDPOINTS, "false");
        ConnectorUtils.CpsEndpointValidator validator = new ConnectorUtils.CpsEndpointValidator();
        assertThrows(
            ConfigException.class,
            () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085"));
      } else {
        // Setting system property to true must be ignored; env var is disabled so unofficial
        // passes.
        System.setProperty(ConnectorUtils.CPS_ENFORCE_OFFICIAL_ENDPOINTS, "true");
        ConnectorUtils.CpsEndpointValidator validator = new ConnectorUtils.CpsEndpointValidator();
        validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085");
      }
    } finally {
      if (originalProp != null) {
        System.setProperty(ConnectorUtils.CPS_ENFORCE_OFFICIAL_ENDPOINTS, originalProp);
      } else {
        System.clearProperty(ConnectorUtils.CPS_ENFORCE_OFFICIAL_ENDPOINTS);
      }
    }
  }

  @Test
  public void testErrorMessages() {
    ConfigException nullEx =
        assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint(null));
    assertThat(nullEx).hasMessageThat().contains("Endpoint cannot be null or empty.");

    ConfigException emptyEx =
        assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint(""));
    assertThat(emptyEx).hasMessageThat().contains("Endpoint cannot be null or empty.");

    ConfigException noPortEx =
        assertThrows(
            ConfigException.class, () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com"));
    assertThat(noPortEx)
        .hasMessageThat()
        .contains(
            "Endpoint must be in '<host>:<port>' format (e.g., 'pubsub.googleapis.com:443').");

    ConfigException colonPrefixEx =
        assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint(":443"));
    assertThat(colonPrefixEx)
        .hasMessageThat()
        .contains(
            "Endpoint must be in '<host>:<port>' format (e.g., 'pubsub.googleapis.com:443').");

    ConfigException backslashEx =
        assertThrows(
            ConfigException.class,
            () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com\\evil:443"));
    assertThat(backslashEx)
        .hasMessageThat()
        .contains(
            "Endpoint must be in '<host>:<port>' format (e.g., 'pubsub.googleapis.com:443').");

    ConfigException hostEx =
        assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint("evil.com:443"));
    assertThat(hostEx)
        .hasMessageThat()
        .endsWith(": Host is not an allowed Cloud Pub/Sub endpoint.");
    assertThat(hostEx).hasMessageThat().doesNotContain("Host 'evil.com'");

    ConfigException portEx =
        assertThrows(
            ConfigException.class,
            () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:0"));
    assertThat(portEx).hasMessageThat().contains("Port must be between 1 and 65535.");

    ConfigException portNotNumberEx =
        assertThrows(
            ConfigException.class,
            () -> ConnectorUtils.validateEndpoint("pubsub.googleapis.com:invalid"));
    assertThat(portNotNumberEx).hasMessageThat().contains("Port must be between 1 and 65535.");
  }

  @Test
  public void testIsAllowedCpsHost_customUniverseDomain() {
    String customDomain = "my-universe.example.com";
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.my-universe.example.com", customDomain))
        .isTrue();
    assertThat(
            ConnectorUtils.isAllowedCpsHost(
                "u-region-west1-pubsub.my-universe.example.com", customDomain))
        .isTrue();
    assertThat(
            ConnectorUtils.isAllowedCpsHost(
                "u-region-east1-pubsub.my-universe.example.com", customDomain))
        .isTrue();
    assertThat(
            ConnectorUtils.isAllowedCpsHost(
                "u-region-east1a-pubsub.my-universe.example.com", customDomain))
        .isTrue();
    assertThat(
            ConnectorUtils.isAllowedCpsHost(
                "pubsub.u-region-west1.rep.my-universe.example.com", customDomain))
        .isTrue();
    assertThat(
            ConnectorUtils.isAllowedCpsHost(
                "pubsub.u-region-east1a.rep.my-universe.example.com", customDomain))
        .isTrue();
    assertThat(
            ConnectorUtils.isAllowedCpsHost(
                "PUBSUB.MY-UNIVERSE.EXAMPLE.COM", "MY-UNIVERSE.EXAMPLE.COM"))
        .isTrue();

    // Cross-universe default hosts rejected when universe domain is custom
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.googleapis.com", customDomain)).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("us-central1-pubsub.googleapis.com", customDomain))
        .isFalse();
    assertThat(
            ConnectorUtils.isAllowedCpsHost("pubsub.us-central1.rep.googleapis.com", customDomain))
        .isFalse();

    // Cross-universe custom hosts rejected when universe domain is default
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.my-universe.example.com")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("u-region-west1-pubsub.my-universe.example.com"))
        .isFalse();

    // Malformed universe domains, IPv4 literals, and non-ASCII characters fail closed
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.googleapis.com", null)).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.googleapis.com", "")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.localhost", "localhost")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.evil.com", "evil.com/path")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.127.0.0.1", "127.0.0.1")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.169.254.169.254", "169.254.169.254"))
        .isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.example.\u212Aom", "example.kom")).isFalse();
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub.example.kom", "example.\u212Aom")).isFalse();
  }

  @Test
  public void testCpsEndpointValidator_customUniverseDomain() {
    ConnectorUtils.CpsEndpointValidator validator =
        new ConnectorUtils.CpsEndpointValidator(() -> "true", () -> "custom-universe.example");

    // Empty / unset endpoint allowed (GAX derives pubsub.custom-universe.example:443)
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, null);
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "");

    // Official endpoints for configured universe domain pass
    validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.custom-universe.example:443");
    validator.ensureValid(
        ConnectorUtils.CPS_ENDPOINT, "u-region-east1-pubsub.custom-universe.example:443");
    validator.ensureValid(
        ConnectorUtils.CPS_ENDPOINT, "u-region-east1a-pubsub.custom-universe.example:443");
    validator.ensureValid(
        ConnectorUtils.CPS_ENDPOINT, "pubsub.u-region-east1.rep.custom-universe.example:443");
    validator.ensureValid(
        ConnectorUtils.CPS_ENDPOINT, "pubsub.u-region-east1a.rep.custom-universe.example:443");

    // Default-universe endpoints and arbitrary endpoints are rejected
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () ->
            validator.ensureValid(
                ConnectorUtils.CPS_ENDPOINT, "us-central1-pubsub.googleapis.com:443"));
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "evil.com:443"));
    assertThrows(
        ConfigException.class,
        () -> validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "localhost:8085"));
  }

  @Test
  public void testCpsEndpointValidator_defaultsToDefaultDomainWhenUniverseEnvUnset() {
    for (String unsetUniverse : Arrays.asList(null, "", "   ")) {
      ConnectorUtils.CpsEndpointValidator validator =
          new ConnectorUtils.CpsEndpointValidator(() -> "true", () -> unsetUniverse);

      validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "");
      validator.ensureValid(ConnectorUtils.CPS_ENDPOINT, "pubsub.googleapis.com:443");
      assertThrows(
          ConfigException.class,
          () ->
              validator.ensureValid(
                  ConnectorUtils.CPS_ENDPOINT, "pubsub.custom-universe.example:443"));
    }
  }

  @Test
  public void testGetPubsubEndpoint() {
    assertThat(ConnectorUtils.getPubsubEndpoint(false, "", () -> null)).isEmpty();
    assertThat(ConnectorUtils.getPubsubEndpoint(false, null, () -> null)).isEmpty();
    assertThat(ConnectorUtils.getPubsubEndpoint(false, "  ", () -> null)).isEmpty();
    assertThat(
            ConnectorUtils.getPubsubEndpoint(
                false, " us-central1-pubsub.googleapis.com:443 ", () -> "localhost:8085"))
        .isEqualTo("us-central1-pubsub.googleapis.com:443");

    assertThat(ConnectorUtils.getPubsubEndpoint(true, "", () -> "localhost:8085"))
        .isEqualTo("localhost:8085");
    assertThat(ConnectorUtils.getPubsubEndpoint(true, "other:9999", () -> "localhost:8085"))
        .isEqualTo("localhost:8085");
    assertThat(ConnectorUtils.getPubsubEndpoint(true, "localhost:8085", () -> null))
        .isEqualTo("localhost:8085");
    assertThrows(
        ConfigException.class, () -> ConnectorUtils.getPubsubEndpoint(true, "", () -> null));
  }

  @Test
  public void testInvalidEndpoints_excessiveHostLength() {
    StringBuilder repeatedHyphens = new StringBuilder();
    for (int i = 0; i < 10000; i++) {
      repeatedHyphens.append("a-");
    }
    String longHost = repeatedHyphens + "a1-pubsub.googleapis.com";
    assertThat(ConnectorUtils.isAllowedCpsHost(longHost)).isFalse();
    assertThrows(ConfigException.class, () -> ConnectorUtils.validateEndpoint(longHost + ":443"));

    String longDomain = repeatedHyphens + "a.example.com";
    assertThat(ConnectorUtils.isAllowedCpsHost("pubsub." + longDomain, longDomain)).isFalse();
  }
}
