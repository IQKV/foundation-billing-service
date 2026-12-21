package com.iqkv.foundation.billingservice.usage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.iqkv.foundation.usage.spi.SubjectType;
import com.iqkv.foundation.usage.spi.UsageEventKind;
import com.iqkv.foundation.usage.spi.UsageReportedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Security test for the internal usage ingest fallback.
 *
 * <p>Proves the endpoint is reachable without authentication and without a tenant context, mirroring
 * the trust model of the message-bus path: the internal network and the producer are the boundary.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UsageInternalRestResourceSecurityTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private UsageIngestService usageIngestService;

  @Test
  @DisplayName("Accepts a usage report without authentication or tenant context")
  void acceptsReportWithoutAuthenticationOrTenantContext() throws Exception {
    // Act
    mockMvc.perform(post("/api/v1/billing/internal/usage/report")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "eventId": "evt-1",
                  "subjectType": "TENANT",
                  "subjectKey": "tenant-abc",
                  "metric": "platform.members",
                  "kind": "DELTA",
                  "value": 1,
                  "unit": "COUNT",
                  "occurredAt": "2026-12-04T00:00:00Z",
                  "source": "iam-service",
                  "metadata": {"correlationId": "abc"}
                }
                """))
        .andExpect(status().isAccepted());

    // Assert
    final ArgumentCaptor<UsageReportedEvent> captor = ArgumentCaptor.forClass(UsageReportedEvent.class);
    verify(usageIngestService).ingest(captor.capture());
    final UsageReportedEvent event = captor.getValue();
    assertThat(event.eventId()).isEqualTo("evt-1");
    assertThat(event.subjectType()).isEqualTo(SubjectType.TENANT);
    assertThat(event.subjectKey()).isEqualTo("tenant-abc");
    assertThat(event.metric()).isEqualTo("platform.members");
    assertThat(event.kind()).isEqualTo(UsageEventKind.DELTA);
    assertThat(event.value()).isEqualTo(1L);
    assertThat(event.source()).isEqualTo("iam-service");
  }
}
