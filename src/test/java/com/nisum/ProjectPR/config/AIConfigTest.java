package com.nisum.ProjectPR.config;

import com.nisum.ProjectPR.config.AIConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
    "ai.provider=GEMINI",
    "ai.mock-mode=true",
    "ai.gemini.api-key=test-gemini-key",
    "ai.claude.api-key=test-claude-key",
    "ai.openai.api-key=test-openai-key"
})
@DisplayName("AI Configuration Tests")
class AIConfigTest {

    private AIConfig aiConfig;

    @BeforeEach
    void setUp() {
        aiConfig = new AIConfig();

        // Setup test configurations
        AIConfig.Gemini gemini = new AIConfig.Gemini();
        gemini.setApiKey("test-gemini-key");
        aiConfig.setGemini(gemini);

        AIConfig.Claude claude = new AIConfig.Claude();
        claude.setApiKey("test-claude-key");
        aiConfig.setClaude(claude);

        AIConfig.Openai openai = new AIConfig.Openai();
        openai.setApiKey("test-openai-key");
        aiConfig.setOpenai(openai);
    }

    @Test
    @DisplayName("✅ Should detect valid API keys correctly")
    void shouldDetectValidApiKeys() {
        // Test Gemini
        aiConfig.setProvider("GEMINI");
        assertTrue(aiConfig.hasValidApiKey(), "Should detect valid Gemini API key");

        // Test Claude
        aiConfig.setProvider("CLAUDE");
        assertTrue(aiConfig.hasValidApiKey(), "Should detect valid Claude API key");

        // Test OpenAI
        aiConfig.setProvider("OPENAI");
        assertTrue(aiConfig.hasValidApiKey(), "Should detect valid OpenAI API key");
    }

    @Test
    @DisplayName("❌ Should reject placeholder API keys")
    void shouldRejectPlaceholderApiKeys() {
        // Test with placeholder keys
        AIConfig.Gemini gemini = new AIConfig.Gemini();
        gemini.setApiKey("your-gemini-api-key-here");
        aiConfig.setGemini(gemini);
        aiConfig.setProvider("GEMINI");

        assertFalse(aiConfig.hasValidApiKey(), "Should reject placeholder API key");
    }

    @Test
    @DisplayName("🔄 Should automatically switch from mock mode with valid keys")
    void shouldAutoSwitchFromMockMode() {
        aiConfig.setMockMode(true);
        aiConfig.setProvider("GEMINI");

        // With valid key, should not be in mock mode
        assertFalse(aiConfig.isMockMode(), "Should automatically disable mock mode with valid API key");
    }

    @Test
    @DisplayName("🔧 Should return correct API endpoints for each provider")
    void shouldReturnCorrectApiEndpoints() {
        // Test Gemini endpoint
        aiConfig.setProvider("GEMINI");
        String geminiEndpoint = aiConfig.getCurrentApiEndpoint();
        assertTrue(geminiEndpoint.contains("generativelanguage.googleapis.com"),
                   "Should return correct Gemini endpoint");

        // Test Claude endpoint
        aiConfig.setProvider("CLAUDE");
        String claudeEndpoint = aiConfig.getCurrentApiEndpoint();
        assertTrue(claudeEndpoint.contains("api.anthropic.com"),
                   "Should return correct Claude endpoint");

        // Test OpenAI endpoint
        aiConfig.setProvider("OPENAI");
        String openaiEndpoint = aiConfig.getCurrentApiEndpoint();
        assertTrue(openaiEndpoint.contains("api.openai.com"),
                   "Should return correct OpenAI endpoint");
    }

    @Test
    @DisplayName("🎛️ Should handle provider switching correctly")
    void shouldHandleProviderSwitching() {
        // Switch between providers and verify correct keys are returned
        aiConfig.setProvider("GEMINI");
        assertEquals("test-gemini-key", aiConfig.getCurrentApiKey());

        aiConfig.setProvider("CLAUDE");
        assertEquals("test-claude-key", aiConfig.getCurrentApiKey());

        aiConfig.setProvider("OPENAI");
        assertEquals("test-openai-key", aiConfig.getCurrentApiKey());
    }

    @Test
    @DisplayName("⚙️ Should handle invalid provider names")
    void shouldHandleInvalidProviderNames() {
        aiConfig.setProvider("INVALID_PROVIDER");

        assertFalse(aiConfig.hasValidApiKey(), "Should return false for invalid provider");
        assertNull(aiConfig.getCurrentApiKey(), "Should return null for invalid provider");
        assertNull(aiConfig.getCurrentApiEndpoint(), "Should return null endpoint for invalid provider");
    }

    @Test
    @DisplayName("🔒 Should validate nested configuration objects")
    void shouldValidateNestedConfigurationObjects() {
        // Test Claude configuration
        AIConfig.Claude claude = aiConfig.getClaude();
        assertNotNull(claude);
        assertEquals("claude-3-5-sonnet-20241022", claude.getModel());
        assertEquals("https://api.anthropic.com/v1/messages", claude.getApiEndpoint());

        // Test OpenAI configuration
        AIConfig.Openai openai = aiConfig.getOpenai();
        assertNotNull(openai);
        assertEquals("gpt-4", openai.getModel());
        assertEquals("https://api.openai.com/v1/chat/completions", openai.getApiEndpoint());

        // Test Gemini configuration
        AIConfig.Gemini gemini = aiConfig.getGemini();
        assertNotNull(gemini);
        assertEquals("gemini-1.5-pro", gemini.getModel());
    }

    @Test
    @DisplayName("📊 Should maintain configuration consistency")
    void shouldMaintainConfigurationConsistency() {
        // Test that changing one provider doesn't affect others
        String originalClaudeKey = aiConfig.getClaude().getApiKey();
        String originalOpenAIKey = aiConfig.getOpenai().getApiKey();

        // Modify Gemini key
        aiConfig.getGemini().setApiKey("new-gemini-key");

        // Verify other keys unchanged
        assertEquals(originalClaudeKey, aiConfig.getClaude().getApiKey());
        assertEquals(originalOpenAIKey, aiConfig.getOpenai().getApiKey());
    }
}
