package com.nisum.ProjectPR.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@ConfigurationProperties(prefix = "ai")
public class AIConfig {
    private String provider = "GEMINI";
    private boolean mockMode = true;
    private String model = "gemini-1.5-pro";
    private int maxTokens = 8000;

    // API Keys
    private Claude claude = new Claude();
    private Openai openai = new Openai();
    private Gemini gemini = new Gemini();

    // Getters and setters
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public boolean isMockMode() {
        // Auto-detect if we should use mock mode based on API key availability
        return mockMode && !hasValidApiKey();
    }
    public void setMockMode(boolean mockMode) { this.mockMode = mockMode; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }

    public Claude getClaude() { return claude; }
    public void setClaude(Claude claude) { this.claude = claude; }

    public Openai getOpenai() { return openai; }
    public void setOpenai(Openai openai) { this.openai = openai; }

    public Gemini getGemini() { return gemini; }
    public void setGemini(Gemini gemini) { this.gemini = gemini; }

    /**
     * Check if we have a valid API key for the current provider
     */
    public boolean hasValidApiKey() {
        switch (provider.toUpperCase()) {
            case "CLAUDE":
                return StringUtils.hasText(claude.getApiKey()) &&
                       !claude.getApiKey().equals("your-claude-api-key-here");
            case "OPENAI":
                return StringUtils.hasText(openai.getApiKey()) &&
                       !openai.getApiKey().equals("your-openai-api-key-here");
            case "GEMINI":
                return StringUtils.hasText(gemini.getApiKey()) &&
                       !gemini.getApiKey().equals("your-gemini-api-key-here");
            default:
                return false;
        }
    }

    /**
     * Get the API key for the current provider
     */
    public String getCurrentApiKey() {
        switch (provider.toUpperCase()) {
            case "CLAUDE":
                return claude.getApiKey();
            case "OPENAI":
                return openai.getApiKey();
            case "GEMINI":
                return gemini.getApiKey();
            default:
                return null;
        }
    }

    /**
     * Get the API endpoint for the current provider
     */
    public String getCurrentApiEndpoint() {
        switch (provider.toUpperCase()) {
            case "CLAUDE":
                return claude.getApiEndpoint();
            case "OPENAI":
                return openai.getApiEndpoint();
            case "GEMINI":
                return gemini.getApiEndpoint();
            default:
                return null;
        }
    }

    // Nested configuration classes
    public static class Claude {
        private String apiKey = "your-claude-api-key-here";
        private String apiEndpoint = "https://api.anthropic.com/v1/messages";
        private String model = "claude-3-5-sonnet-20241022";

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getApiEndpoint() { return apiEndpoint; }
        public void setApiEndpoint(String apiEndpoint) { this.apiEndpoint = apiEndpoint; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
    }

    public static class Openai {
        private String apiKey = "your-openai-api-key-here";
        private String apiEndpoint = "https://api.openai.com/v1/chat/completions";
        private String model = "gpt-4";

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getApiEndpoint() { return apiEndpoint; }
        public void setApiEndpoint(String apiEndpoint) { this.apiEndpoint = apiEndpoint; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
    }

    public static class Gemini {
        private String apiKey = "your-gemini-api-key-here";
        private String apiEndpoint = "https://generativelanguage.googleapis.com/v1beta/models";
        private String model = "gemini-1.5-pro";

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getApiEndpoint() { return apiEndpoint; }
        public void setApiEndpoint(String apiEndpoint) { this.apiEndpoint = apiEndpoint; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
    }
}
