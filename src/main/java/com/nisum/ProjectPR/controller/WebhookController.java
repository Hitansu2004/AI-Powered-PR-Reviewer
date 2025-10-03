package com.nisum.ProjectPR.controller;

import com.nisum.ProjectPR.service.PRReviewService;
import com.nisum.ProjectPR.service.GitLabResponseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private static final Logger logger = LoggerFactory.getLogger(WebhookController.class);

    @Autowired
    private PRReviewService prReviewService;

    @Autowired
    private GitLabResponseService gitLabResponseService;

    @Value("${webhook.secret}")
    private String expectedSecret;

    // Add GET endpoint for testing/status check
    @GetMapping("/gitlab")
    public ResponseEntity<String> gitlabWebhookStatus() {
        return ResponseEntity.ok("""
            🤖 AI-Powered PR Review System - GitLab Webhook Endpoint
            
            ✅ Status: Active and Ready
            📡 Endpoint: /webhook/gitlab
            🔧 Method: POST (for GitLab webhooks)
            
            This endpoint receives GitLab merge request webhooks automatically.
            When you create a merge request, it will trigger AI code review.
            
            📊 Supported Events:
            - Merge Request opened
            - Merge Request updated
            
            🛠️ To test: Create a merge request in your GitLab project.
            """);
    }

    @PostMapping("/gitlab")
    public ResponseEntity<String> handleGitLabWebhook(
            @RequestHeader("X-Gitlab-Event") String eventType,
            @RequestHeader(value = "X-Gitlab-Token", required = false) String token,
            @RequestBody Map<String, Object> payload) {

        logger.info("Received GitLab webhook - Event: {}", eventType);

        // Validate secret token for security
        if (token == null || !expectedSecret.equals(token)) {
            logger.warn("Unauthorized webhook request - invalid or missing token. Expected: {}, Received: {}",
                       expectedSecret, token != null ? "***" + token.substring(Math.max(0, token.length() - 4)) : "null");
            return ResponseEntity.status(401).body("❌ Unauthorized: Invalid or missing webhook secret");
        }

        logger.info("✅ Webhook secret validation successful");

        try {
            // Check if it's a merge request event
            if ("Merge Request Hook".equals(eventType)) {
                Map<String, Object> mergeRequest = (Map<String, Object>) payload.get("object_attributes");
                String action = (String) mergeRequest.get("action");

                logger.info("Merge Request Action: {}", action);

                // 🔥 NEW: Save MR data to response_gitlab folder
                gitLabResponseService.printMergeRequestSummary(payload);
                String savedFilePath = gitLabResponseService.saveMergeRequestData(payload);
                logger.info("📁 MR data saved to: {}", savedFilePath);

                // Trigger review on opened or updated MR
                if ("open".equals(action) || "update".equals(action)) {
                    prReviewService.processMergeRequest(payload);
                    return ResponseEntity.ok("✅ Merge Request captured and review triggered successfully!\n📁 Data saved to: " + savedFilePath);
                }

                return ResponseEntity.ok("✅ Merge Request data captured successfully!\n📁 Data saved to: " + savedFilePath);
            }

            return ResponseEntity.ok("ℹ️ Event received but no action needed");

        } catch (Exception e) {
            logger.error("Error processing GitLab webhook", e);
            return ResponseEntity.status(500).body("❌ Error processing webhook: " + e.getMessage());
        }
    }

    // 🆕 NEW: Endpoint to list all captured MR files
    @GetMapping("/mr-files")
    public ResponseEntity<String> listMergeRequestFiles() {
        try {
            String filesList = gitLabResponseService.getFilesList();
            return ResponseEntity.ok(filesList);
        } catch (Exception e) {
            logger.error("Error listing MR files", e);
            return ResponseEntity.status(500).body("❌ Error: " + e.getMessage());
        }
    }

    // 🆕 NEW: Endpoint to read specific MR file content
    @GetMapping("/mr-content/{fileName}")
    public ResponseEntity<String> getMergeRequestContent(@PathVariable String fileName) {
        try {
            String content = gitLabResponseService.readMergeRequestFile(fileName);
            return ResponseEntity.ok(content);
        } catch (Exception e) {
            logger.error("Error reading MR file: {}", fileName, e);
            return ResponseEntity.status(500).body("❌ Error: " + e.getMessage());
        }
    }

    @GetMapping("/test")
    public ResponseEntity<String> testEndpoint() {
        return ResponseEntity.ok("🚀 PR Review System is running! Ready to receive webhooks.");
    }
}
