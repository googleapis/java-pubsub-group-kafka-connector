/*
 * Copyright 2026 Google LLC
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

import com.google.pubsub.kafka.sink.CloudPubSubSinkConnector;
import com.google.pubsub.kafka.source.CloudPubSubSourceConnector;
import com.google.pubsublite.kafka.sink.PubSubLiteSinkConnector;
import com.google.pubsublite.kafka.source.PubSubLiteSourceConnector;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import org.apache.kafka.connect.sink.SinkConnector;
import org.apache.kafka.connect.source.SourceConnector;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public class ServiceLoaderManifestTest {

  @Test
  public void testSinkConnectorsRegistered() {
    List<Class<?>> discovered = new ArrayList<>();
    for (SinkConnector connector : ServiceLoader.load(SinkConnector.class)) {
      discovered.add(connector.getClass());
    }
    assertThat(discovered)
        .containsExactly(CloudPubSubSinkConnector.class, PubSubLiteSinkConnector.class);
  }

  @Test
  public void testSourceConnectorsRegistered() {
    List<Class<?>> discovered = new ArrayList<>();
    for (SourceConnector connector : ServiceLoader.load(SourceConnector.class)) {
      discovered.add(connector.getClass());
    }
    assertThat(discovered)
        .containsExactly(CloudPubSubSourceConnector.class, PubSubLiteSourceConnector.class);
  }
}
