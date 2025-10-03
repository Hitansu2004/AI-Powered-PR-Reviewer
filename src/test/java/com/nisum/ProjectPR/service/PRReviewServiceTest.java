package com.nisum.ProjectPR.service;

import com.nisum.ProjectPR.config.AIConfig;
import com.nisum.ProjectPR.config.GitLabConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PR Review Service Tests")
class PRReviewServiceTest {

    @Mock
    private AIConfig aiConfig;

    @Mock
    private GitLabConfig gitLabConfig;

    @Mock
    private GitLabService gitLabService;

    @Mock
    private AIService aiService;

    @InjectMocks
    private PRReviewService prReviewService;

    private Map<String, Object> testPayload;

    @BeforeEach
    void setUp() {
        testPayload = createTestMergeRequestPayload();

        // Setup default mock behaviors with lenient stubbing to avoid UnnecessaryStubbingException
        lenient().when(gitLabService.getMergeRequestChanges(anyString(), anyString()))
                .thenReturn("test diff content");
        lenient().when(aiService.analyzeCodeChanges(anyString(), anyString(), anyString(), anyString()))
                .thenReturn("AI analysis response");
        lenient().when(aiConfig.hasValidApiKey()).thenReturn(false);
    }

    @Test
    @DisplayName("✅ Should successfully process complete merge request workflow")
    void shouldProcessCompleteMergeRequestWorkflow() {
        // Given
        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        // When
        assertDoesNotThrow(() -> prReviewService.processMergeRequest(testPayload));

        // Then
        verify(gitLabService, times(1)).getMergeRequestChanges("456", "38");
        verify(aiService, times(1)).analyzeCodeChanges(anyString(), eq("Test merge request"), eq("456"), eq("38"));
        verify(gitLabService, atLeastOnce()).postComment(eq("456"), eq("38"), anyString());
    }

    @Test
    @DisplayName("🔍 Should extract merge request details correctly")
    void shouldExtractMergeRequestDetailsCorrectly() {
        // Given
        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        // When
        prReviewService.processMergeRequest(testPayload);

        // Then
        verify(gitLabService).getMergeRequestChanges("456", "38");
        verify(aiService).analyzeCodeChanges(anyString(), eq("Test merge request"), eq("456"), eq("38"));
    }

    @Test
    @DisplayName("❌ Should handle missing merge request data gracefully")
    void shouldHandleMissingMergeRequestData() {
        // Given
        Map<String, Object> incompletePayload = new HashMap<>();
        incompletePayload.put("object_attributes", new HashMap<>());
        incompletePayload.put("project", new HashMap<>());

        // When & Then
        assertThrows(RuntimeException.class, () -> prReviewService.processMergeRequest(incompletePayload));
    }

    @Test
    @DisplayName("🔧 Should handle GitLab service failures")
    void shouldHandleGitLabServiceFailures() {
        // Given
        when(gitLabService.getMergeRequestChanges(anyString(), anyString()))
                .thenThrow(new RuntimeException("GitLab API error"));

        // When & Then
        assertThrows(RuntimeException.class, () -> prReviewService.processMergeRequest(testPayload));
    }

    @Test
    @DisplayName("🤖 Should handle AI service failures gracefully")
    void shouldHandleAiServiceFailures() {
        // Given
        when(aiService.analyzeCodeChanges(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("AI service error"));

        // When & Then
        assertThrows(RuntimeException.class, () -> prReviewService.processMergeRequest(testPayload));
    }

    @Test
    @DisplayName("💬 Should post AI comments successfully")
    void shouldPostAiCommentsSuccessfully() {
        // Given
        String aiResponse = "**[HIGH] Issue 1**\n\nDescription 1\n\n---\n\n**[MEDIUM] Issue 2**\n\nDescription 2";
        when(aiService.analyzeCodeChanges(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(aiResponse);
        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        // When
        prReviewService.processMergeRequest(testPayload);

        // Then
        verify(gitLabService, times(2)).postComment(eq("456"), eq("38"), anyString());
    }

    @Test
    @DisplayName("⏱️ Should handle comment posting with delays")
    void shouldHandleCommentPostingWithDelays() {
        // Given
        String multipartResponse = "Comment 1\n---\nComment 2\n---\nComment 3";
        when(aiService.analyzeCodeChanges(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(multipartResponse);
        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        long startTime = System.currentTimeMillis();

        // When
        prReviewService.processMergeRequest(testPayload);

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // Then
        verify(gitLabService, times(3)).postComment(eq("456"), eq("38"), anyString());
        // Should take at least 2 seconds due to delays between comments (1 second each)
        assertTrue(duration >= 2000, "Should include delays between comment postings");
    }

    @Test
    @DisplayName("🔄 Should handle empty AI responses")
    void shouldHandleEmptyAiResponses() {
        // Given
        when(aiService.analyzeCodeChanges(anyString(), anyString(), anyString(), anyString()))
                .thenReturn("");

        // When
        prReviewService.processMergeRequest(testPayload);

        // Then
        verify(gitLabService, never()).postComment(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("🎯 Should work with different merge request types")
    @SuppressWarnings("unchecked")
    void shouldWorkWithDifferentMergeRequestTypes() {
        // Test with feature branch
        Map<String, Object> featurePayload = createTestMergeRequestPayload();
        ((Map<String, Object>) featurePayload.get("object_attributes")).put("source_branch", "feature/new-feature");
        ((Map<String, Object>) featurePayload.get("object_attributes")).put("target_branch", "develop");

        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        // When
        assertDoesNotThrow(() -> prReviewService.processMergeRequest(featurePayload));

        // Test with hotfix branch
        ((Map<String, Object>) featurePayload.get("object_attributes")).put("source_branch", "hotfix/critical-fix");
        ((Map<String, Object>) featurePayload.get("object_attributes")).put("target_branch", "main");

        // When
        assertDoesNotThrow(() -> prReviewService.processMergeRequest(featurePayload));
    }

    @Test
    @DisplayName("🔐 Should respect AI configuration settings")
    void shouldRespectAiConfigurationSettings() {
        // Test with valid API key
        when(aiConfig.hasValidApiKey()).thenReturn(true);
        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        prReviewService.processMergeRequest(testPayload);

        verify(aiService).analyzeCodeChanges(anyString(), anyString(), anyString(), anyString());

        // Test with no API key (mock mode)
        when(aiConfig.hasValidApiKey()).thenReturn(false);

        prReviewService.processMergeRequest(testPayload);

        verify(aiService, times(2)).analyzeCodeChanges(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("📝 Should handle special characters in merge request data")
    @SuppressWarnings("unchecked")
    void shouldHandleSpecialCharactersInMergeRequestData() {
        // Given
        Map<String, Object> specialPayload = createTestMergeRequestPayload();
        ((Map<String, Object>) specialPayload.get("object_attributes")).put("title", "Fix encoding issues with émojis 🚀 and spéciál chars");
        ((Map<String, Object>) specialPayload.get("object_attributes")).put("description", "This MR fixes issues with UTF-8 characters: éñüíóá");

        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        // When & Then
        assertDoesNotThrow(() -> prReviewService.processMergeRequest(specialPayload));
    }

    @Test
    @DisplayName("⚡ Should handle large merge requests efficiently")
    void shouldHandleLargeMergeRequestsEfficiently() {
        // Given
        String largeDiff = "diff --git a/large.java b/large.java\n" + "+".repeat(50000) + "large content";
        when(gitLabService.getMergeRequestChanges(anyString(), anyString())).thenReturn(largeDiff);
        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        // When
        long startTime = System.currentTimeMillis();
        prReviewService.processMergeRequest(testPayload);
        long endTime = System.currentTimeMillis();

        // Then
        assertTrue(endTime - startTime < 30000, "Should process large MRs within 30 seconds");
        verify(aiService).analyzeCodeChanges(eq(largeDiff), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("🏷️ Should handle null and missing fields gracefully")
    @SuppressWarnings("unchecked")
    void shouldHandleNullAndMissingFields() {
        // Test with null description
        Map<String, Object> nullFieldPayload = createTestMergeRequestPayload();
        ((Map<String, Object>) nullFieldPayload.get("object_attributes")).put("description", null);

        doNothing().when(gitLabService).postComment(anyString(), anyString(), anyString());

        // When & Then
        assertDoesNotThrow(() -> prReviewService.processMergeRequest(nullFieldPayload));
    }

    private Map<String, Object> createTestMergeRequestPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("object_kind", "merge_request");

        Map<String, Object> objectAttributes = new HashMap<>();
        objectAttributes.put("id", 123);
        objectAttributes.put("iid", 38);
        objectAttributes.put("title", "Test merge request");
        objectAttributes.put("description", "This is a test merge request for automated testing");
        objectAttributes.put("source_branch", "feature/test-automation");
        objectAttributes.put("target_branch", "main");
        objectAttributes.put("state", "opened");
        objectAttributes.put("action", "open");

        Map<String, Object> project = new HashMap<>();
        project.put("id", 456);
        project.put("name", "prreviewtest");
        project.put("namespace", "hparichha");

        Map<String, Object> user = new HashMap<>();
        user.put("id", 789);
        user.put("name", "Test User");
        user.put("username", "testuser");

        payload.put("object_attributes", objectAttributes);
        payload.put("project", project);
        payload.put("user", user);

        return payload;
    }
}
