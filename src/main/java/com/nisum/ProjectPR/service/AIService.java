package com.nisum.ProjectPR.service;

import com.nisum.ProjectPR.config.AIConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

@Service
public class AIService {

    private static final Logger logger = LoggerFactory.getLogger(AIService.class);

    @Autowired
    private AIConfig aiConfig;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Analyze code changes with AI and return review comments
     */
    public String analyzeCodeChanges(String changes, String mrTitle, String projectId, String mrIid) {
        logger.info("🧠 Starting AI analysis for MR #{}", mrIid);

        try {
            // Check if we have a valid API key
            if (!aiConfig.hasValidApiKey()) {
                logger.info("⚠️ No valid API key found, using mock/hardcoded response");
                return getHardcodedResponse();
            }

            // Load the prompt template
            String promptTemplate = loadPromptTemplate();

            // Create the full prompt with changes
            String fullPrompt = createFullPrompt(promptTemplate, changes, mrTitle);

            // Call the AI service based on provider
            String aiResponse = callAIService(fullPrompt);

            // Save the AI response for future reference
            saveAIResponse(aiResponse, mrIid);

            logger.info("✅ AI analysis completed successfully for MR #{}", mrIid);
            return aiResponse;

        } catch (Exception e) {
            logger.error("❌ Error during AI analysis, falling back to hardcoded response", e);
            return getHardcodedResponse();
        }
    }

    /**
     * Call the appropriate AI service based on configuration
     */
    private String callAIService(String prompt) throws Exception {
        // 🔥 FIX: Check if mock mode is enabled for testing
        if (aiConfig.isMockMode()) {
            logger.info("🧪 Mock mode enabled - returning hardcoded response");
            return getHardcodedResponse();
        }

        String provider = aiConfig.getProvider().toUpperCase();

        logger.info("🔗 Calling {} AI service...", provider);

        switch (provider) {
            case "CLAUDE":
                return callClaudeAPI(prompt);
            case "OPENAI":
                return callOpenAIAPI(prompt);
            case "GEMINI":
                return callGeminiAPI(prompt);
            default:
                throw new IllegalArgumentException("Unsupported AI provider: " + provider);
        }
    }

    /**
     * Call Claude API
     */
    private String callClaudeAPI(String prompt) throws Exception {
        String apiKey = aiConfig.getClaude().getApiKey();
        String endpoint = aiConfig.getClaude().getApiEndpoint();
        String model = aiConfig.getClaude().getModel();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", "2023-06-01");

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("max_tokens", aiConfig.getMaxTokens());

        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(endpoint, request, Map.class);

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();
            List<Map<String, Object>> content = (List<Map<String, Object>>) responseBody.get("content");
            if (content != null && !content.isEmpty()) {
                return (String) content.get(0).get("text");
            }
        }

        throw new RuntimeException("Failed to get response from Claude API");
    }

    /**
     * Call OpenAI API
     */
    private String callOpenAIAPI(String prompt) throws Exception {
        String apiKey = aiConfig.getOpenai().getApiKey();
        String endpoint = aiConfig.getOpenai().getApiEndpoint();
        String model = aiConfig.getOpenai().getModel();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("max_tokens", aiConfig.getMaxTokens());

        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", prompt);
        messages.add(userMessage);
        requestBody.put("messages", messages);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(endpoint, request, Map.class);

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseBody.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> choice = choices.get(0);
                Map<String, Object> responseMessage = (Map<String, Object>) choice.get("message");
                return (String) responseMessage.get("content");
            }
        }

        throw new RuntimeException("Failed to get response from OpenAI API");
    }

    /**
     * Call Gemini API
     */
    private String callGeminiAPI(String prompt) throws Exception {
        String apiKey = aiConfig.getGemini().getApiKey();
        String model = aiConfig.getGemini().getModel();
        String endpoint = aiConfig.getGemini().getApiEndpoint() + "/" + model + ":generateContent";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-goog-api-key", apiKey);

        Map<String, Object> requestBody = new HashMap<>();

        List<Map<String, Object>> contents = new ArrayList<>();
        Map<String, Object> contentItem = new HashMap<>();

        List<Map<String, String>> partsList = new ArrayList<>();
        Map<String, String> textPart = new HashMap<>();
        textPart.put("text", prompt);
        partsList.add(textPart);

        contentItem.put("parts", partsList);
        contents.add(contentItem);
        requestBody.put("contents", contents);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(endpoint, request, Map.class);

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) responseBody.get("candidates");
            if (candidates != null && !candidates.isEmpty()) {
                Map<String, Object> candidate = candidates.get(0);
                Map<String, Object> responseContent = (Map<String, Object>) candidate.get("content");
                List<Map<String, Object>> responseParts = (List<Map<String, Object>>) responseContent.get("parts");
                if (responseParts != null && !responseParts.isEmpty()) {
                    return (String) responseParts.get(0).get("text");
                }
            }
        }

        throw new RuntimeException("Failed to get response from Gemini API");
    }

    /**
     * Load the prompt template from file
     */
    private String loadPromptTemplate() throws Exception {
        String promptPath = "src/main/java/com/nisum/ProjectPR/prompt.txt";
        File promptFile = new File(promptPath);

        if (!promptFile.exists()) {
            logger.warn("⚠️ Prompt template file not found: {}", promptPath);
            return getDefaultPrompt();
        }

        return Files.readString(Paths.get(promptPath));
    }

    /**
     * Create the full prompt by combining template with actual changes
     */
    private String createFullPrompt(String promptTemplate, String changes, String mrTitle) {
        return promptTemplate + "\n\n" +
               "**MERGE REQUEST DETAILS:**\n" +
               "Title: " + mrTitle + "\n\n" +
               "**GIT DIFF CHANGES TO ANALYZE:**\n" +
               "```\n" + changes + "\n```\n\n" +
               "Please analyze these changes and provide specific, actionable feedback in the format specified above.";
    }

    /**
     * Save AI response to file for future reference
     */
    private void saveAIResponse(String response, String mrIid) {
        try {
            File aiResponseDir = new File("ai_response");
            if (!aiResponseDir.exists()) {
                aiResponseDir.mkdirs();
            }

            String filename = String.format("MR-%s-ai-response-%s.txt",
                mrIid,
                java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"))
            );

            String filePath = "ai_response/" + filename;
            Files.writeString(Paths.get(filePath), response);

            logger.info("💾 AI response saved to: {}", filePath);
        } catch (Exception e) {
            logger.error("⚠️ Failed to save AI response", e);
        }
    }

    /**
     * Get hardcoded response as fallback
     */
    private String getHardcodedResponse() {
        try {
            String hardcodedPath = "ai_response/hardcoded_answer_adding_as_comment.txt";
            File responseFile = new File(hardcodedPath);

            if (responseFile.exists()) {
                return Files.readString(Paths.get(hardcodedPath));
            } else {
                logger.warn("⚠️ Hardcoded response file not found: {}", hardcodedPath);
                return getDefaultResponse();
            }
        } catch (Exception e) {
            logger.error("❌ Error reading hardcoded response", e);
            return getDefaultResponse();
        }
    }

    /**
     * Default prompt template if file is not found
     */
    private String getDefaultPrompt() {
        return "You are an expert code reviewer. Please analyze the following code changes and provide detailed feedback.";
    }

    /**
     * Default response if everything fails
     */
    private String getDefaultResponse() {
        return "**[📋 MEDIUM] Automated Code Review**\n\n" +
               "📍 **Location:** General\n" +
               "🔍 **Problem:** Unable to perform detailed AI analysis\n" +
               "💥 **Impact:** Limited code review feedback available\n" +
               "🔧 **Solution:** Please configure AI API keys or review code manually\n" +
               "📚 **Note:** This is a fallback message when AI services are unavailable";
    }
}
