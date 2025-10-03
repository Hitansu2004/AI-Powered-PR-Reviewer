package com.nisum.ProjectPR.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nisum.ProjectPR.service.AIService;
import com.nisum.ProjectPR.service.GitLabService;
import com.nisum.ProjectPR.service.PRReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Integration Tests - End-to-End System Testing")
class SystemIntegrationTest {

    private MockMvc mockMvc;

    @MockBean
    private GitLabService gitLabService;

    @Autowired
    private AIService aiService;

    @Autowired
    private PRReviewService prReviewService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WebApplicationContext webApplicationContext;

    private Map<String, Object> completeWebhookPayload;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        completeWebhookPayload = createCompleteWebhookPayload();

        // Mock GitLab service to avoid actual API calls
        when(gitLabService.getMergeRequestChanges(anyString(), anyString()))
                .thenReturn(createSampleDiffContent());
    }

    @Test
    @DisplayName("🚀 Full System Integration Test - Complete Workflow")
    void shouldCompleteFullWorkflowSuccessfully() throws Exception {
        // This test simulates the complete workflow:
        // 1. Webhook received from GitLab
        // 2. MR data extracted
        // 3. Code changes retrieved
        // 4. AI analysis performed
        // 5. Comments posted back to GitLab
        // 6. Reports generated

        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", "test_secret_12345")  // Use correct test secret
                .header("X-Gitlab-Event", "Merge Request Hook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(completeWebhookPayload)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Merge Request captured and review triggered successfully")));
    }

    @Test
    @DisplayName("📊 System Performance Test - Response Time Validation")
    void shouldMeetPerformanceRequirements() throws Exception {
        long startTime = System.currentTimeMillis();

        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", "test_secret_12345")  // Use correct test secret
                .header("X-Gitlab-Event", "Merge Request Hook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(completeWebhookPayload)))
                .andExpect(status().isOk());

        long endTime = System.currentTimeMillis();
        long responseTime = endTime - startTime;

        // System should respond within 30 seconds
        assert responseTime < 30000 : "System response time should be under 30 seconds, was: " + responseTime + "ms";
    }

    @Test
    @DisplayName("🔄 Concurrent Request Handling Test")
    void shouldHandleConcurrentRequests() throws Exception {
        // Test system's ability to handle multiple simultaneous webhook requests
        Thread[] threads = new Thread[3];
        Exception[] exceptions = new Exception[3];

        for (int i = 0; i < 3; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                try {
                    Map<String, Object> payload = createUniqueWebhookPayload(index);
                    mockMvc.perform(post("/webhook/gitlab")
                            .header("X-Gitlab-Token", "test_secret_12345")  // Use correct test secret
                            .header("X-Gitlab-Event", "Merge Request Hook")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(payload)))
                            .andExpect(status().isOk());
                } catch (Exception e) {
                    exceptions[index] = e;
                }
            });
            threads[i].start();
        }

        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }

        // Verify no exceptions occurred
        for (int i = 0; i < exceptions.length; i++) {
            assert exceptions[i] == null : "Thread " + i + " failed with exception: " + exceptions[i];
        }
    }

    @Test
    @DisplayName("🛡️ Security Validation Test")
    void shouldEnforceSecurityRequirements() throws Exception {
        // Test webhook secret validation
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", "wrong_secret")
                .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(completeWebhookPayload)))
                .andExpect(status().isUnauthorized());

        // Test missing authentication
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Event", "Merge Request Hook")  // Add required header
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(completeWebhookPayload)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("📁 File System Integration Test")
    void shouldCreateAndManageFilesCorrectly() throws Exception {
        // Test that system creates necessary directories and files
        mockMvc.perform(post("/webhook/gitlab")
                .header("X-Gitlab-Token", "test_secret_12345")  // Use correct test secret
                .header("X-Gitlab-Event", "Merge Request Hook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(completeWebhookPayload)))
                .andExpect(status().isOk());

        // Verify directories exist
        assert new java.io.File("ai_response").exists() : "ai_response directory should be created";
        assert new java.io.File("response_gitlab").exists() : "response_gitlab directory should be created";
    }

    private Map<String, Object> createCompleteWebhookPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("object_kind", "merge_request");

        Map<String, Object> objectAttributes = new HashMap<>();
        objectAttributes.put("id", 12345);
        objectAttributes.put("iid", 100);
        objectAttributes.put("title", "Integration Test: Add new feature with comprehensive testing");
        objectAttributes.put("description", "This MR adds a new feature with full test coverage and documentation");
        objectAttributes.put("source_branch", "feature/integration-test");
        objectAttributes.put("target_branch", "main");
        objectAttributes.put("state", "opened");
        objectAttributes.put("action", "open");
        objectAttributes.put("created_at", "2025-08-05T12:00:00Z");
        objectAttributes.put("updated_at", "2025-08-05T12:00:00Z");

        Map<String, Object> project = new HashMap<>();
        project.put("id", 54321);
        project.put("name", "prreviewtest");
        project.put("namespace", "integration-test");
        project.put("web_url", "https://gitlab.example.com/integration-test/prreviewtest");
        project.put("git_http_url", "https://gitlab.example.com/integration-test/prreviewtest.git");

        Map<String, Object> user = new HashMap<>();
        user.put("id", 98765);
        user.put("name", "Integration Test User");
        user.put("username", "integration-tester");
        user.put("email", "integration@example.com");

        payload.put("object_attributes", objectAttributes);
        payload.put("project", project);
        payload.put("user", user);

        return payload;
    }

    private String createSampleDiffContent() {
        return "diff --git a/src/main/java/com/example/Service.java b/src/main/java/com/example/Service.java\n" +
                "index 1234567..abcdefg 100644\n" +
                "--- a/src/main/java/com/example/Service.java\n" +
                "+++ b/src/main/java/com/example/Service.java\n" +
                "@@ -15,6 +15,7 @@ public class Service {\n" +
                "     private String data;\n" +
                "\n" +
                "     public void processData() {\n" +
                "+        // TODO: Add input validation\n" +
                "         this.data = getData();\n" +
                "         if (data != null) {\n" +
                "             processValidData(data);\n" +
                "@@ -25,6 +26,10 @@ public class Service {\n" +
                "\n" +
                "     private void processValidData(String data) {\n" +
                "+        if (data.length() > 1000) {\n" +
                "+            throw new IllegalArgumentException(\"Data too long\");\n" +
                "+        }\n" +
                "+        \n" +
                "         // Process the data\n" +
                "         System.out.println(\"Processing: \" + data);\n" +
                "     }\n";
    }

    private Map<String, Object> createUniqueWebhookPayload(int index) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("object_kind", "merge_request");

        Map<String, Object> objectAttributes = new HashMap<>();
        objectAttributes.put("id", 12345 + index);
        objectAttributes.put("iid", 100 + index);
        objectAttributes.put("title", "Concurrent Test MR #" + index);
        objectAttributes.put("description", "This is a concurrent test MR " + index);
        objectAttributes.put("source_branch", "feature/concurrent-test-" + index);
        objectAttributes.put("target_branch", "main");
        objectAttributes.put("state", "opened");
        objectAttributes.put("action", "open");
        objectAttributes.put("created_at", "2025-08-05T12:00:00Z");
        objectAttributes.put("updated_at", "2025-08-05T12:00:00Z");

        Map<String, Object> project = new HashMap<>();
        project.put("id", 54321);
        project.put("name", "prreviewtest");
        project.put("namespace", "integration-test");
        project.put("web_url", "https://gitlab.example.com/integration-test/prreviewtest");
        project.put("git_http_url", "https://gitlab.example.com/integration-test/prreviewtest.git");

        Map<String, Object> user = new HashMap<>();
        user.put("id", 98765);
        user.put("name", "Integration Test User " + index);
        user.put("username", "integration-tester-" + index);
        user.put("email", "integration" + index + "@example.com");

        payload.put("object_attributes", objectAttributes);
        payload.put("project", project);
        payload.put("user", user);

        return payload;
    }
}
