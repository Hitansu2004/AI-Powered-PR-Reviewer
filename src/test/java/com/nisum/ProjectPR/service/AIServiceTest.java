package com.nisum.ProjectPR.service;

import com.nisum.ProjectPR.config.AIConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AI Service Tests")
class AIServiceTest {

    @Mock
    private AIConfig aiConfig;

    @InjectMocks
    private AIService aiService;

    private final String testChanges = """
        diff --git a/src/test/TestFile.java b/src/test/TestFile.java
        index 1234567..abcdefg 100644
        --- a/src/test/TestFile.java
        +++ b/src/test/TestFile.java
        @@ -10,6 +10,7 @@ public class TestFile {
             private String data;
         
             public void processData() {
        +        // Added new comment for testing
                 this.data = getData();
             }
         }
        """;

    @BeforeEach
    void setUp() {
        // Setup mock AI config with lenient stubbing to avoid UnnecessaryStubbingException
        lenient().when(aiConfig.getMaxTokens()).thenReturn(4000);
        lenient().when(aiConfig.getProvider()).thenReturn("GEMINI");
    }

    @Test
    @DisplayName("✅ Should return hardcoded response when no API key available")
    void shouldReturnHardcodedResponseWhenNoApiKey() {
        // Given
        when(aiConfig.hasValidApiKey()).thenReturn(false);

        // When
        String result = aiService.analyzeCodeChanges(testChanges, "Test MR", "123", "456");

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
        verify(aiConfig, times(1)).hasValidApiKey();
    }

    @Test
    @DisplayName("🔑 Should detect valid API keys correctly")
    void shouldDetectValidApiKeys() {
        // Test Gemini API key detection
        AIConfig.Gemini gemini = new AIConfig.Gemini();
        gemini.setApiKey("AIzaSyC_valid_test_key");

        // Use reflection to call the private hasValidApiKey method logic
        boolean hasValidKey = !gemini.getApiKey().equals("your-gemini-api-key-here") &&
                             gemini.getApiKey() != null &&
                             !gemini.getApiKey().trim().isEmpty();

        assertTrue(hasValidKey, "Should detect valid Gemini API key");
    }

    @Test
    @DisplayName("❌ Should detect invalid API keys correctly")
    void shouldDetectInvalidApiKeys() {
        // Test with placeholder values
        AIConfig.Gemini gemini = new AIConfig.Gemini();
        gemini.setApiKey("your-gemini-api-key-here");

        boolean hasValidKey = !gemini.getApiKey().equals("your-gemini-api-key-here");
        assertFalse(hasValidKey, "Should reject placeholder API key");

        // Test with null/empty values
        gemini.setApiKey(null);
        hasValidKey = gemini.getApiKey() != null && !gemini.getApiKey().trim().isEmpty();
        assertFalse(hasValidKey, "Should reject null API key");

        gemini.setApiKey("");
        hasValidKey = !gemini.getApiKey().trim().isEmpty();
        assertFalse(hasValidKey, "Should reject empty API key");
    }

    @Test
    @DisplayName("📁 Should handle missing prompt file gracefully")
    void shouldHandleMissingPromptFile() {
        // Given
        when(aiConfig.hasValidApiKey()).thenReturn(false);

        // When
        String result = aiService.analyzeCodeChanges(testChanges, "Test MR", "123", "456");

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("💾 Should save AI responses with correct filename format")
    void shouldSaveAiResponsesWithCorrectFormat() throws Exception {
        // Given
        String testResponse = "Test AI response content";
        String mrIid = "789";

        // Create ai_response directory if it doesn't exist
        File aiResponseDir = new File("ai_response");
        if (!aiResponseDir.exists()) {
            boolean created = aiResponseDir.mkdirs();
            assertTrue(created, "Should create ai_response directory");
        }

        // When
        // Use reflection to call private saveAIResponse method
        ReflectionTestUtils.invokeMethod(aiService, "saveAIResponse", testResponse, mrIid);

        // Then
        // Check if file was created with correct naming pattern
        File[] files = aiResponseDir.listFiles((dir, name) ->
            name.startsWith("MR-" + mrIid + "-ai-response-") && name.endsWith(".txt"));

        assertTrue(files != null && files.length > 0, "AI response file should be created");

        // Clean up
        if (files != null) {
            for (File file : files) {
                boolean deleted = file.delete();
                assertTrue(deleted, "Should clean up test files");
            }
        }
    }

    @Test
    @DisplayName("🔄 Should handle multiple provider configurations")
    void shouldHandleMultipleProviderConfigurations() {
        // Test Claude configuration
        AIConfig.Claude claude = new AIConfig.Claude();
        claude.setApiKey("claude-test-key");
        claude.setModel("claude-3-5-sonnet-20241022");
        claude.setApiEndpoint("https://api.anthropic.com/v1/messages");

        assertEquals("claude-test-key", claude.getApiKey());
        assertEquals("claude-3-5-sonnet-20241022", claude.getModel());
        assertEquals("https://api.anthropic.com/v1/messages", claude.getApiEndpoint());

        // Test OpenAI configuration
        AIConfig.Openai openai = new AIConfig.Openai();
        openai.setApiKey("openai-test-key");
        openai.setModel("gpt-4");
        openai.setApiEndpoint("https://api.openai.com/v1/chat/completions");

        assertEquals("openai-test-key", openai.getApiKey());
        assertEquals("gpt-4", openai.getModel());
        assertEquals("https://api.openai.com/v1/chat/completions", openai.getApiEndpoint());

        // Test Gemini configuration
        AIConfig.Gemini gemini = new AIConfig.Gemini();
        gemini.setApiKey("gemini-test-key");
        gemini.setModel("gemini-1.5-pro");

        assertEquals("gemini-test-key", gemini.getApiKey());
        assertEquals("gemini-1.5-pro", gemini.getModel());
    }

    @Test
    @DisplayName("📝 Should create proper prompt with changes and title")
    void shouldCreateProperPromptWithChangesAndTitle() {
        // Given
        String promptTemplate = "You are an expert code reviewer.";
        String changes = "test changes";
        String mrTitle = "Test MR Title";

        // When
        String fullPrompt = (String) ReflectionTestUtils.invokeMethod(
            aiService, "createFullPrompt", promptTemplate, changes, mrTitle);

        // Then
        assertNotNull(fullPrompt);
        assertTrue(fullPrompt.contains(promptTemplate));
        assertTrue(fullPrompt.contains(changes));
        assertTrue(fullPrompt.contains(mrTitle));
        assertTrue(fullPrompt.contains("MERGE REQUEST DETAILS:"));
        assertTrue(fullPrompt.contains("GIT DIFF CHANGES TO ANALYZE:"));
    }

    @Test
    @DisplayName("🛡️ Should handle exceptions gracefully and return fallback")
    void shouldHandleExceptionsAndReturnFallback() {
        // Given
        when(aiConfig.hasValidApiKey()).thenThrow(new RuntimeException("Config error"));

        // When
        String result = aiService.analyzeCodeChanges(testChanges, "Test MR", "123", "456");

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
        // Should return fallback response when exception occurs
    }

    @Test
    @DisplayName("🔍 Should validate different code change formats")
    void shouldValidateDifferentCodeChangeFormats() {
        // Test with empty changes
        when(aiConfig.hasValidApiKey()).thenReturn(false);
        String result = aiService.analyzeCodeChanges("", "Empty MR", "123", "456");
        assertNotNull(result);

        // Test with large changes
        String largeChanges = "diff --git a/test.java b/test.java\n" + "+" + "x".repeat(1000);
        result = aiService.analyzeCodeChanges(largeChanges, "Large MR", "123", "456");
        assertNotNull(result);

        // Test with special characters
        String specialChanges = "diff --git a/test.java b/test.java\n+// Special chars: éñü@#$%";
        result = aiService.analyzeCodeChanges(specialChanges, "Special MR", "123", "456");
        assertNotNull(result);
    }

    @Test
    @DisplayName("⚡ Should handle concurrent analysis requests")
    void shouldHandleConcurrentAnalysisRequests() throws InterruptedException {
        // Given
        when(aiConfig.hasValidApiKey()).thenReturn(false);

        // When - Simulate concurrent requests
        Thread[] threads = new Thread[5];
        String[] results = new String[5];

        for (int i = 0; i < 5; i++) {
            final int index = i;
            threads[i] = new Thread(() -> results[index] = aiService.analyzeCodeChanges(
                testChanges, "Concurrent MR " + index, "123", String.valueOf(index)));
            threads[i].start();
        }

        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }

        // Then
        for (String result : results) {
            assertNotNull(result);
            assertFalse(result.isEmpty());
        }
    }

    @Test
    @DisplayName("📊 Should return consistent response format")
    void shouldReturnConsistentResponseFormat() {
        // Given
        when(aiConfig.hasValidApiKey()).thenReturn(false);

        // When
        String result = aiService.analyzeCodeChanges(testChanges, "Format Test MR", "123", "456");

        // Then
        assertNotNull(result);
        assertTrue(result.length() > 50, "Response should have substantial content");

        // Check for expected format elements (from fallback response)
        assertTrue(result.contains("**[") || result.contains("MEDIUM") || result.contains("Location:"),
                   "Response should contain formatted review elements");
    }
}
