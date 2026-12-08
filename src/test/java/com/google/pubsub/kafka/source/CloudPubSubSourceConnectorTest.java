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
package com.google.pubsub.kafka.source;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.google.api.gax.core.NoCredentialsProvider;
import com.google.cloud.pubsub.v1.stub.SubscriberStubSettings;
import com.google.pubsub.kafka.common.ConnectorCredentialsProvider;
import com.google.pubsub.kafka.common.ConnectorUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.common.config.ConfigException;
import org.apache.kafka.connect.errors.ConnectException;
import org.junit.Before;
import org.junit.Test;

/** Tests for {@link CloudPubSubSourceConnector}. */
public class CloudPubSubSourceConnectorTest {

  private static final int NUM_TASKS = 10;
  private static final String CPS_PROJECT = "hello";
  private static final String CPS_SUBSCRIPTION = "big";
  private static final String KAFKA_TOPIC = "world";

  private CloudPubSubSourceConnector connector;
  private Map<String, String> props;

  @Before
  public void setup() {
    connector = spy(new CloudPubSubSourceConnector());
    props = new HashMap<>();
    props.put(CloudPubSubSourceConnector.CPS_SUBSCRIPTION_CONFIG, CPS_SUBSCRIPTION);
    props.put(ConnectorUtils.CPS_PROJECT_CONFIG, CPS_PROJECT);
    props.put(CloudPubSubSourceConnector.KAFKA_TOPIC_CONFIG, KAFKA_TOPIC);
  }

  @Test(expected = ConnectException.class)
  public void testStartWhenSubscriptionNonexistant() {
    doThrow(new ConnectException(""))
        .when(connector)
        .verifySubscription(
            anyString(),
            anyString(),
            any(ConnectorCredentialsProvider.class),
            anyString(),
            anyBoolean());
    connector.start(props);
  }

  @Test(expected = ConfigException.class)
  public void testStartWhenRequiredConfigMissing() {
    connector.start(new HashMap<String, String>());
  }

  @Test
  public void testTaskConfigs() {
    doNothing()
        .when(connector)
        .verifySubscription(
            anyString(),
            anyString(),
            any(ConnectorCredentialsProvider.class),
            anyString(),
            anyBoolean());
    connector.start(props);
    verify(connector)
        .verifySubscription(
            eq(CPS_PROJECT),
            eq(CPS_SUBSCRIPTION),
            any(ConnectorCredentialsProvider.class),
            eq(""),
            eq(false));
    List<Map<String, String>> taskConfigs = connector.taskConfigs(NUM_TASKS);
    assertEquals(taskConfigs.size(), NUM_TASKS);
    for (int i = 0; i < taskConfigs.size(); ++i) {
      assertEquals(taskConfigs.get(i), props);
    }
  }

  @Test
  public void testConfigDefaultsEndpointToEmpty() {
    Map<String, Object> parsed = connector.config().parse(props);
    assertEquals("", parsed.get(ConnectorUtils.CPS_ENDPOINT));
  }

  @Test
  public void testBuildSubscriberStubSettings_usesEnvUniverseDomainWhenUnset() throws Exception {
    SubscriberStubSettings settings =
        CloudPubSubGRPCSubscriber.buildSubscriberStubSettings(
            NoCredentialsProvider.create(), "", false);
    String envUniverse = System.getenv("GOOGLE_CLOUD_UNIVERSE_DOMAIN");
    String expectedUniverse = envUniverse == null ? "googleapis.com" : envUniverse;
    assertEquals(expectedUniverse, settings.getUniverseDomain());
    assertEquals("pubsub." + expectedUniverse + ":443", settings.getEndpoint());
  }

  @Test
  public void testBuildSubscriberStubSettings_explicitEndpointOverridesDefault() throws Exception {
    SubscriberStubSettings settings =
        CloudPubSubGRPCSubscriber.buildSubscriberStubSettings(
            NoCredentialsProvider.create(), "us-central1-pubsub.googleapis.com:443", false);
    assertEquals("us-central1-pubsub.googleapis.com:443", settings.getEndpoint());
  }

  @Test
  public void testBuildSubscriberStubSettings_emulatorMode() throws Exception {
    SubscriberStubSettings settings =
        CloudPubSubGRPCSubscriber.buildSubscriberStubSettings(
            NoCredentialsProvider.create(), "localhost:8085", true);
    assertEquals("localhost:8085", settings.getEndpoint());
  }

  @Test
  public void testSourceConnectorTaskClass() {
    assertEquals(CloudPubSubSourceTask.class, connector.taskClass());
  }
}
