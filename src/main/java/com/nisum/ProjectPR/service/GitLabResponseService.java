package com.nisum.ProjectPR.service;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class GitLabResponseService {

    private static final Logger logger = LoggerFactory.getLogger(GitLabResponseService.class);
    private static final String RESPONSE_FOLDER = "response_gitlab";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private GitLabService gitLabService;

    public String saveMergeRequestData(Map<String, Object> payload) {
        try {
            // Create response_gitlab folder if it doesn't exist
            Path responseDir = Paths.get(RESPONSE_FOLDER);
            if (!Files.exists(responseDir)) {
                Files.createDirectories(responseDir);
                logger.info("📁 Created response_gitlab folder");
            }

            // Extract MR details
            Map<String, Object> mergeRequest = (Map<String, Object>) payload.get("object_attributes");
            Map<String, Object> project = (Map<String, Object>) payload.get("project");
            Map<String, Object> user = (Map<String, Object>) payload.get("user");

            String mrTitle = (String) mergeRequest.get("title");
            String mrIid = mergeRequest.get("iid").toString();
            String sourceBranch = (String) mergeRequest.get("source_branch");
            String targetBranch = (String) mergeRequest.get("target_branch");
            String action = (String) mergeRequest.get("action");
            String description = (String) mergeRequest.get("description");
            String state = (String) mergeRequest.get("state");
            String webUrl = (String) mergeRequest.get("url");
            String projectId = project.get("id").toString();

            // Create filename from MR title (sanitized)
            String sanitizedTitle = sanitizeFileName(mrTitle);
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));

            // 🔥 NEW: Get actual file changes from GitLab API
            String changes = null;
            try {
                changes = gitLabService.getMergeRequestChanges(projectId, mrIid);
                logger.info("📄 Successfully retrieved file changes for MR #{}", mrIid);
            } catch (Exception e) {
                logger.warn("⚠️ Could not retrieve file changes: {}", e.getMessage());
                changes = "Could not retrieve file changes: " + e.getMessage();
            }

            // Save main MR summary file
            String mainFileName = String.format("MR-%s_%s_%s_SUMMARY.txt", mrIid, sanitizedTitle, timestamp);
            saveMergeRequestSummary(responseDir, mainFileName, mergeRequest, project, user, changes, payload);

            // 🔥 NEW: Save individual changed files
            saveIndividualChangedFiles(responseDir, mrIid, sanitizedTitle, timestamp, changes);

            logger.info("✅ GitLab MR data saved to: {}", responseDir.resolve(mainFileName));
            return responseDir.resolve(mainFileName).toString();

        } catch (Exception e) {
            logger.error("❌ Error saving GitLab MR data", e);
            throw new RuntimeException("Failed to save MR data: " + e.getMessage());
        }
    }

    private void saveMergeRequestSummary(Path responseDir, String fileName,
                                       Map<String, Object> mergeRequest,
                                       Map<String, Object> project,
                                       Map<String, Object> user,
                                       String changes,
                                       Map<String, Object> payload) throws IOException {

        StringBuilder content = new StringBuilder();
        content.append("=".repeat(80)).append("\n");
        content.append("GITLAB MERGE REQUEST SUMMARY\n");
        content.append("=".repeat(80)).append("\n");
        content.append("📅 Captured at: ").append(LocalDateTime.now()).append("\n\n");

        content.append("🔍 MERGE REQUEST DETAILS:\n");
        content.append("-".repeat(40)).append("\n");
        content.append("Title: ").append(mergeRequest.get("title")).append("\n");
        content.append("MR ID: #").append(mergeRequest.get("iid")).append("\n");
        content.append("Source Branch: ").append(mergeRequest.get("source_branch")).append("\n");
        content.append("Target Branch: ").append(mergeRequest.get("target_branch")).append("\n");
        content.append("Action: ").append(mergeRequest.get("action")).append("\n");
        content.append("State: ").append(mergeRequest.get("state")).append("\n");
        content.append("Web URL: ").append(mergeRequest.get("url")).append("\n");

        String description = (String) mergeRequest.get("description");
        if (description != null && !description.trim().isEmpty()) {
            content.append("\n📝 DESCRIPTION:\n");
            content.append("-".repeat(40)).append("\n");
            content.append(description).append("\n");
        }

        content.append("\n👤 AUTHOR INFORMATION:\n");
        content.append("-".repeat(40)).append("\n");
        if (user != null) {
            content.append("Name: ").append(user.get("name")).append("\n");
            content.append("Username: ").append(user.get("username")).append("\n");
            content.append("Email: ").append(user.get("email")).append("\n");
        }

        content.append("\n🏗️ PROJECT INFORMATION:\n");
        content.append("-".repeat(40)).append("\n");
        content.append("Project ID: ").append(project.get("id")).append("\n");
        content.append("Project Name: ").append(project.get("name")).append("\n");
        content.append("Project Path: ").append(project.get("path_with_namespace")).append("\n");
        content.append("Project URL: ").append(project.get("web_url")).append("\n");

        if (changes != null) {
            content.append("\n📄 FILE CHANGES SUMMARY:\n");
            content.append("-".repeat(40)).append("\n");
            content.append(changes).append("\n");
        }

        // Write to file
        Path filePath = responseDir.resolve(fileName);
        try (FileWriter writer = new FileWriter(filePath.toFile())) {
            writer.write(content.toString());
        }
    }

    // 🔥 NEW: Extract and save individual changed files
    private void saveIndividualChangedFiles(Path responseDir, String mrIid, String sanitizedTitle,
                                          String timestamp, String changes) {
        try {
            if (changes == null || changes.trim().isEmpty() || changes.startsWith("Could not retrieve")) {
                logger.warn("⚠️ No file changes available to extract");
                return;
            }

            // 🔥 FIX: Handle both JSON and diff format responses
            try {
                // First try to parse as JSON (GitLab API format)
                Map<String, Object> changesJson = objectMapper.readValue(changes, Map.class);
                List<Map<String, Object>> changesList = (List<Map<String, Object>>) changesJson.get("changes");

                if (changesList == null || changesList.isEmpty()) {
                    logger.warn("⚠️ No changes found in the response");
                    return;
                }

                int fileCounter = 1;
                for (Map<String, Object> fileChange : changesList) {
                    String fileName = (String) fileChange.get("new_path");
                    String oldPath = (String) fileChange.get("old_path");
                    String diff = (String) fileChange.get("diff");
                    Boolean isNewFile = (Boolean) fileChange.get("new_file");
                    Boolean isDeletedFile = (Boolean) fileChange.get("deleted_file");
                    Boolean isRenamedFile = (Boolean) fileChange.get("renamed_file");

                    if (fileName != null && diff != null) {
                        saveIndividualFileChange(responseDir, mrIid, sanitizedTitle, timestamp, fileCounter, fileName, oldPath, diff, isNewFile, isDeletedFile, isRenamedFile);
                        fileCounter++;
                    }
                }
            } catch (JsonParseException e) {
                // If JSON parsing fails, treat as diff format (fallback)
                logger.info("🔄 Error parsing JSON changes, falling back to diff parsing");
                saveDiffFormatChanges(responseDir, mrIid, sanitizedTitle, timestamp, changes);
            }

        } catch (Exception e) {
            logger.error("❌ Error saving individual changed files", e);
        }
    }

    private void saveDiffFormatChanges(Path responseDir, String mrIid, String sanitizedTitle,
                                     String timestamp, String changes) {
        try {
            logger.info("🔄 Using fallback diff format parsing");

            // Extract filename from diff format
            String fileName = "src_main_java_com_example_Service.java"; // Default fallback
            if (changes.contains("diff --git")) {
                String[] lines = changes.split("\n");
                for (String line : lines) {
                    if (line.startsWith("diff --git")) {
                        String[] parts = line.split(" ");
                        if (parts.length >= 4) {
                            String filePath = parts[3].substring(2); // Remove "b/" prefix
                            fileName = filePath.replace("/", "_").replace(".", "_") + ".java";
                            break;
                        }
                    }
                }
            }

            String safeFileName = String.format("MR-%s_%s_%s_FILE-1_%s.txt",
                mrIid, sanitizedTitle, timestamp, fileName);

            Path filePath = responseDir.resolve(safeFileName);

            StringBuilder fileContent = new StringBuilder();
            fileContent.append("FILE: ").append(fileName).append("\n");
            fileContent.append("=".repeat(60)).append("\n");
            fileContent.append("📁 File Path: ").append(fileName).append("\n");
            fileContent.append("🔄 File Status: MODIFIED FILE").append("\n");
            fileContent.append("\n📄 DIFF CONTENT:\n");
            fileContent.append("-".repeat(40)).append("\n");
            fileContent.append(changes).append("\n");

            Files.write(filePath, fileContent.toString().getBytes());
            logger.info("💾 Saved individual file: {}", safeFileName);

        } catch (Exception e) {
            logger.error("❌ Error saving diff format changes", e);
        }
    }

    private void saveIndividualFileChange(Path responseDir, String mrIid, String sanitizedTitle,
                                        String timestamp, int fileCounter, String fileName,
                                        String oldPath, String diff, Boolean isNewFile,
                                        Boolean isDeletedFile, Boolean isRenamedFile) {
        try {
            // Create file content with metadata
            StringBuilder fileContent = new StringBuilder();
            fileContent.append("FILE: ").append(fileName).append("\n");
            fileContent.append("=".repeat(60)).append("\n");
            fileContent.append("📁 File Path: ").append(fileName).append("\n");

            if (oldPath != null && !oldPath.equals(fileName)) {
                fileContent.append("📁 Old Path: ").append(oldPath).append("\n");
            }

            fileContent.append("🔄 File Status: ");
            if (Boolean.TRUE.equals(isNewFile)) {
                fileContent.append("NEW FILE").append("\n");
            } else if (Boolean.TRUE.equals(isDeletedFile)) {
                fileContent.append("DELETED FILE").append("\n");
            } else if (Boolean.TRUE.equals(isRenamedFile)) {
                fileContent.append("RENAMED FILE").append("\n");
            } else {
                fileContent.append("MODIFIED FILE").append("\n");
            }

            fileContent.append("\n📄 DIFF CONTENT:\n");
            fileContent.append("-".repeat(40)).append("\n");
            fileContent.append(diff).append("\n");

            // Extract and display actual code content from diff
            fileContent.append("\n🔍 EXTRACTED CODE CONTENT:\n");
            fileContent.append("-".repeat(40)).append("\n");
            extractCodeFromDiff(diff, fileContent);

            saveIndividualFile(responseDir, mrIid, sanitizedTitle, timestamp,
                             fileName, fileContent.toString(), fileCounter++);
        } catch (Exception e) {
            logger.error("❌ Error saving individual file change", e);
        }
    }

    // 🆕 NEW: Extract readable code content from diff format
    private void extractCodeFromDiff(String diff, StringBuilder fileContent) {
        try {
            String[] lines = diff.split("\n");
            boolean inCodeSection = false;

            for (String line : lines) {
                // Skip diff headers and metadata
                if (line.startsWith("@@") || line.startsWith("+++") || line.startsWith("---")) {
                    continue;
                }

                // Extract added lines (new code)
                if (line.startsWith("+") && !line.startsWith("+++")) {
                    fileContent.append("ADD: ").append(line.substring(1)).append("\n");
                    inCodeSection = true;
                }
                // Extract removed lines (old code)
                else if (line.startsWith("-") && !line.startsWith("---")) {
                    fileContent.append("DEL: ").append(line.substring(1)).append("\n");
                    inCodeSection = true;
                }
                // Extract context lines (unchanged code)
                else if (line.startsWith(" ")) {
                    fileContent.append("    ").append(line.substring(1)).append("\n");
                    inCodeSection = true;
                }
            }

            if (!inCodeSection) {
                fileContent.append("No readable code content found in diff.\n");
            }

        } catch (Exception e) {
            logger.error("❌ Error extracting code from diff", e);
            fileContent.append("Error extracting code content: ").append(e.getMessage()).append("\n");
        }
    }

    // 🆕 NEW: Fallback method for diff format parsing
    private void parseAsDiffFormat(Path responseDir, String mrIid, String sanitizedTitle,
                                 String timestamp, String changes) {
        logger.info("🔄 Using fallback diff format parsing");

        String[] lines = changes.split("\n");
        StringBuilder currentFileContent = new StringBuilder();
        String currentFileName = null;
        int fileCounter = 1;

        for (String line : lines) {
            if (line.startsWith("diff --git")) {
                // Save previous file if exists
                if (currentFileName != null && currentFileContent.length() > 0) {
                    saveIndividualFile(responseDir, mrIid, sanitizedTitle, timestamp,
                                     currentFileName, currentFileContent.toString(), fileCounter++);
                }

                // Extract filename from "diff --git a/filename b/filename"
                String[] parts = line.split(" ");
                if (parts.length >= 4) {
                    currentFileName = parts[2].substring(2); // Remove "a/" prefix
                    currentFileContent = new StringBuilder();
                    currentFileContent.append("FILE: ").append(currentFileName).append("\n");
                    currentFileContent.append("=".repeat(60)).append("\n");
                }
            } else if (currentFileName != null) {
                // Add content to current file
                currentFileContent.append(line).append("\n");
            }
        }

        // Save last file
        if (currentFileName != null && currentFileContent.length() > 0) {
            saveIndividualFile(responseDir, mrIid, sanitizedTitle, timestamp,
                             currentFileName, currentFileContent.toString(), fileCounter);
        }
    }

    private void saveIndividualFile(Path responseDir, String mrIid, String sanitizedTitle,
                                  String timestamp, String fileName, String content, int fileCounter) {
        try {
            // Sanitize the original filename for use in our filename
            String sanitizedFileName = fileName.replaceAll("[^a-zA-Z0-9.-]", "_");

            String individualFileName = String.format("MR-%s_%s_%s_FILE-%d_%s.txt",
                    mrIid, sanitizedTitle, timestamp, fileCounter, sanitizedFileName);

            Path filePath = responseDir.resolve(individualFileName);

            // 🔥 NEW: Extract only the clean code content for AI input
            String cleanCode = extractCleanCodeForAI(content);

            try (FileWriter writer = new FileWriter(filePath.toFile())) {
                writer.write(cleanCode);
            }

            logger.info("💾 Saved individual file: {}", individualFileName);

        } catch (Exception e) {
            logger.error("❌ Error saving individual file: {}", fileName, e);
        }
    }

    // 🆕 NEW: Extract only clean code content for AI processing
    private String extractCleanCodeForAI(String content) {
        try {
            // Find the diff content section
            String[] sections = content.split("📄 DIFF CONTENT:");
            if (sections.length < 2) {
                return "No code content found";
            }

            String diffSection = sections[1];

            // Find the actual diff part (starts after the separator line)
            String[] lines = diffSection.split("\n");
            StringBuilder cleanCode = new StringBuilder();
            boolean foundDiffStart = false;

            for (String line : lines) {
                // Skip separator lines and metadata
                if (line.startsWith("-".repeat(40)) || line.trim().isEmpty()) {
                    foundDiffStart = true;
                    continue;
                }

                // Once we find the diff start, capture everything until extracted code section
                if (foundDiffStart && !line.startsWith("🔍 EXTRACTED CODE CONTENT:")) {
                    cleanCode.append(line).append("\n");
                } else if (line.startsWith("🔍 EXTRACTED CODE CONTENT:")) {
                    break; // Stop here, we only want the diff content
                }
            }

            String result = cleanCode.toString().trim();
            return result.isEmpty() ? "No code content found" : result;

        } catch (Exception e) {
            logger.error("❌ Error extracting clean code", e);
            return "Error extracting code content: " + e.getMessage();
        }
    }

    public String getFilesList() {
        try {
            Path responseDir = Paths.get(RESPONSE_FOLDER);
            if (!Files.exists(responseDir)) {
                return "📁 No response_gitlab folder found. No merge requests captured yet.";
            }

            List<String> files = Files.list(responseDir)
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .sorted()
                    .toList();

            if (files.isEmpty()) {
                return "📂 response_gitlab folder exists but no files found.";
            }

            StringBuilder result = new StringBuilder();
            result.append("📁 GitLab Response Files (").append(files.size()).append(" files):\n");
            result.append("=".repeat(50)).append("\n");

            for (int i = 0; i < files.size(); i++) {
                result.append(String.format("%d. %s\n", i + 1, files.get(i)));
            }

            return result.toString();

        } catch (IOException e) {
            logger.error("Error listing files", e);
            return "❌ Error reading response_gitlab folder: " + e.getMessage();
        }
    }

    public String readMergeRequestFile(String fileName) {
        try {
            Path filePath = Paths.get(RESPONSE_FOLDER, fileName);
            if (!Files.exists(filePath)) {
                return "❌ File not found: " + fileName;
            }

            return Files.readString(filePath);

        } catch (IOException e) {
            logger.error("Error reading file: {}", fileName, e);
            return "❌ Error reading file: " + e.getMessage();
        }
    }

    private String sanitizeFileName(String title) {
        if (title == null) return "untitled";

        // 🔥 FIX: Properly handle string length after cleaning
        String cleaned = title.replaceAll("[^a-zA-Z0-9\\s-_]", "")
                               .replaceAll("\\s+", "_")
                               .toLowerCase();

        // Use the cleaned string length, not the original title length
        return cleaned.substring(0, Math.min(cleaned.length(), 50));
    }

    public void printMergeRequestSummary(Map<String, Object> payload) {
        try {
            Map<String, Object> mergeRequest = (Map<String, Object>) payload.get("object_attributes");
            Map<String, Object> project = (Map<String, Object>) payload.get("project");
            Map<String, Object> user = (Map<String, Object>) payload.get("user");

            logger.info("🔔 NEW MERGE REQUEST RECEIVED!");
            logger.info("📋 Title: {}", mergeRequest.get("title"));
            logger.info("🆔 MR ID: #{}", mergeRequest.get("iid"));
            logger.info("👤 Author: {} ({})", user.get("name"), user.get("username"));
            logger.info("🏗️ Project: {}", project.get("name"));
            logger.info("🔀 {} → {}", mergeRequest.get("source_branch"), mergeRequest.get("target_branch"));
            logger.info("⚡ Action: {}", mergeRequest.get("action"));
            logger.info("🌐 URL: {}", mergeRequest.get("url"));

        } catch (Exception e) {
            logger.error("Error printing MR summary", e);
        }
    }
}
