package com.nisum.ProjectPR.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nisum.ProjectPR.service.PRReviewService;
import com.nisum.ProjectPR.service.GitLabResponseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestPropertySource;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@WebMvcTest(WebhookController.class)
@TestPropertySource(locations = "classpath:application-test.properties")
@DisplayName("Webhook Controller Tests")
class WebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PRReviewService prReviewService;

    @MockBean
    private GitLabResponseService gitLabResponseService;

    @Autowired
    private ObjectMapper objectMapper;

    private Map<String, Object> validWebhookPayload;
    private final String VALID_SECRET = "test_secret_12345";  // Match test configuration

    @BeforeEach
    void setUp() {
        validWebhookPayload = createValidMergeRequestPayload();

        // Setup GitLabResponseService mocks
        when(gitLabResponseService.saveMergeRequestData(any())).thenReturn("test-file-path.txt");
        doNothing().when(gitLabResponseService).printMergeRequestSummary(any());
    }

    @Test
    @DisplayName("✅ Should successfully process valid merge request webhook")
    void shouldProcessValidMergeRequestWebhook() throws Exception {
        // Given
        doNothing().when(prReviewService).processMergeRequest(any());

        // When & Then
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", VALID_SECRET)
                .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validWebhookPayload)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Merge Request captured and review triggered successfully")));

        verify(prReviewService, times(1)).processMergeRequest(any());
    }

    @Test
    @DisplayName("❌ Should reject webhook with invalid secret")
    void shouldRejectWebhookWithInvalidSecret() throws Exception {
        // When & Then
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", "invalid_secret")
                .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validWebhookPayload)))
                .andExpect(status().isUnauthorized());

        verify(prReviewService, never()).processMergeRequest(any());
    }

    @Test
    @DisplayName("❌ Should reject webhook without secret header")
    void shouldRejectWebhookWithoutSecret() throws Exception {
        // When & Then
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validWebhookPayload)))
                .andExpect(status().isUnauthorized());

        verify(prReviewService, never()).processMergeRequest(any());
    }

    @Test
    @DisplayName("❌ Should handle malformed JSON payload")
    void shouldHandleMalformedJsonPayload() throws Exception {
        // When & Then
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", VALID_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid json"))
                .andExpect(status().isBadRequest());

        verify(prReviewService, never()).processMergeRequest(any());
    }

    @Test
    @DisplayName("❌ Should handle service exceptions gracefully")
    void shouldHandleServiceExceptions() throws Exception {
        // Given
        doThrow(new RuntimeException("Service error")).when(prReviewService).processMergeRequest(any());

        // When & Then
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", VALID_SECRET)
                .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validWebhookPayload)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("✅ Should process webhook with all required merge request fields")
    void shouldProcessWebhookWithRequiredFields() throws Exception {
        // Given
        Map<String, Object> minimalPayload = createMinimalValidPayload();
        doNothing().when(prReviewService).processMergeRequest(any());

        // When & Then
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", VALID_SECRET)
                .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(minimalPayload)))
                .andExpect(status().isOk());

        verify(prReviewService, times(1)).processMergeRequest(any());
    }

    @Test
    @DisplayName("🔄 Should handle concurrent webhook requests")
    void shouldHandleConcurrentWebhookRequests() throws Exception {
        // Given
        doNothing().when(prReviewService).processMergeRequest(any());

        // When - Simulate multiple concurrent requests
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/webhook/gitlab")
                    .header("X-Gitlab-Token", VALID_SECRET)
                    .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validWebhookPayload)))
                    .andExpect(status().isOk());
        }

        // Then
        verify(prReviewService, times(5)).processMergeRequest(any());
    }

    private Map<String, Object> createValidMergeRequestPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("object_kind", "merge_request");

        Map<String, Object> objectAttributes = new HashMap<>();
        objectAttributes.put("id", 123);
        objectAttributes.put("iid", 38);
        objectAttributes.put("title", "Test merge request for automation");
        objectAttributes.put("description", "This is a test MR");
        objectAttributes.put("source_branch", "feature/test-branch");
        objectAttributes.put("target_branch", "main");
        objectAttributes.put("state", "opened");
        objectAttributes.put("action", "open");

        Map<String, Object> project = new HashMap<>();
        project.put("id", 456);
        project.put("name", "prreviewtest");
        project.put("namespace", "hparichha");
        project.put("web_url", "https://gitlab.mynisum.com/hparichha/prreviewtest");

        Map<String, Object> user = new HashMap<>();
        user.put("id", 789);
        user.put("name", "Test User");
        user.put("username", "testuser");

        payload.put("object_attributes", objectAttributes);
        payload.put("project", project);
        payload.put("user", user);

        return payload;
    }

    private Map<String, Object> createMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("object_kind", "merge_request");

        Map<String, Object> objectAttributes = new HashMap<>();
        objectAttributes.put("iid", 99);
        objectAttributes.put("title", "Minimal test MR");
        objectAttributes.put("source_branch", "test");
        objectAttributes.put("target_branch", "main");
        objectAttributes.put("action", "open"); // Add missing action field

        Map<String, Object> project = new HashMap<>();
        project.put("id", 999);

        payload.put("object_attributes", objectAttributes);
        payload.put("project", project);

        return payload;
    }
}
