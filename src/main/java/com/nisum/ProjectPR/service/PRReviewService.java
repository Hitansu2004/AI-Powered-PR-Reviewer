package com.nisum.ProjectPR.service;

import com.nisum.ProjectPR.config.AIConfig;
import com.nisum.ProjectPR.config.GitLabConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class PRReviewService {

    private static final Logger logger = LoggerFactory.getLogger(PRReviewService.class);

    @Autowired
    private AIConfig aiConfig;

    @Autowired
    private GitLabConfig gitLabConfig;

    @Autowired
    private GitLabService gitLabService;

    @Autowired
    private AIService aiService;

    public void processMergeRequest(Map<String, Object> payload) {
        try {
            logger.info("🔍 Starting merge request analysis...");

            // Extract MR details
            Map<String, Object> mergeRequest = (Map<String, Object>) payload.get("object_attributes");
            Map<String, Object> project = (Map<String, Object>) payload.get("project");

            String projectId = project.get("id").toString();
            String mrIid = mergeRequest.get("iid").toString();
            String mrTitle = (String) mergeRequest.get("title");
            String sourceBranch = (String) mergeRequest.get("source_branch");
            String targetBranch = (String) mergeRequest.get("target_branch");

            logger.info("📋 Processing MR #{} - {}", mrIid, mrTitle);
            logger.info("🔀 {} → {}", sourceBranch, targetBranch);

            // Get MR changes from GitLab
            String changes = gitLabService.getMergeRequestChanges(projectId, mrIid);

            // Analyze with AI - Now automatically uses real AI when API keys are available
            String aiReviewComments = aiService.analyzeCodeChanges(changes, mrTitle, projectId, mrIid);

            logger.info("✅ Analysis complete!");

            // Post AI review comments (automatically uses real AI response or fallback)
            postAIReviewComments(projectId, mrIid, aiReviewComments);

        } catch (Exception e) {
            logger.error("❌ Error processing merge request", e);
            throw new RuntimeException("Failed to process merge request: " + e.getMessage());
        }
    }

    /**
     * Posts AI review comments to GitLab merge request
     * This method now works with both real AI responses and fallback responses
     */
    private void postAIReviewComments(String projectId, String mrIid, String aiReviewContent) {
        try {
            if (aiConfig.hasValidApiKey()) {
                logger.info("🤖 Posting AI-generated review comments for MR #{}", mrIid);
            } else {
                logger.info("🤖 Posting fallback review comments for MR #{} (no AI API key configured)", mrIid);
            }

            // Split the content into individual comments based on the "---" separator
            String[] comments = aiReviewContent.split("---");

            for (int i = 0; i < comments.length; i++) {
                String comment = comments[i].trim();
                if (!comment.isEmpty()) {
                    // Add a small delay between comments to avoid API rate limits
                    if (i > 0) {
                        Thread.sleep(1000); // 1 second delay
                    }

                    // Post each comment section
                    gitLabService.postComment(projectId, mrIid, comment);
                    logger.info("✅ Posted AI review comment {} of {}", i + 1, comments.length);
                }
            }

            if (aiConfig.hasValidApiKey()) {
                logger.info("🎉 All AI-generated review comments posted successfully to MR #{}", mrIid);
            } else {
                logger.info("🎉 All fallback review comments posted successfully to MR #{}", mrIid);
                logger.info("💡 To enable real AI analysis, configure API keys in application.properties");
            }

        } catch (Exception e) {
            logger.error("❌ Error posting AI review comments", e);
        }
    }

    /**
     * @deprecated This method is replaced by AIService.analyzeCodeChanges()
     * Keeping for backward compatibility only
     */
    @Deprecated
    private void postHardcodedAIReviewComments(String projectId, String mrIid) {
        // This method is now deprecated and replaced by postAIReviewComments
        logger.warn("⚠️ Using deprecated postHardcodedAIReviewComments method");
    }

    /**
     * @deprecated This method is replaced by AIService.analyzeCodeChanges()
     * Keeping for backward compatibility only
     */
    @Deprecated
    private String analyzeCodeWithAI(String changes, String mrTitle) {
        // This method is now deprecated and replaced by AIService
        logger.warn("⚠️ Using deprecated analyzeCodeWithAI method");
        return createMockAnalysis(changes, mrTitle);
    }

    /**
     * @deprecated This method is replaced by AIService fallback mechanism
     * Keeping for backward compatibility only
     */
    @Deprecated
    private String createMockAnalysis(String changes, String mrTitle) {
        return String.format("""
            {
              "pull_request_summary": "Mock analysis for MR: %s. This is a test run of the PR review system. The system successfully detected the merge request and processed the changes.",
              "performance_impact_score": 7,
              "security_risk_level": "LOW",
              "findings": [
                {
                  "file_path": "src/example/TestFile.java",
                  "line_range": "25-30",
                  "category": "PERFORMANCE",
                  "severity": "MEDIUM",
                  "title": "Linear search can be optimized",
                  "description": "Found a linear search operation that could be improved with HashMap lookup",
                  "impact_analysis": "Current O(n) operation could be reduced to O(1) with proper data structure",
                  "optimization_details": {
                    "current_complexity": "O(n)",
                    "optimized_complexity": "O(1)",
                    "performance_gain": "90%% faster for large datasets"
                  },
                  "fix_instructions": "Replace ArrayList with HashMap for constant-time lookups",
                  "code_before": "// Linear search through list\\nfor(Item item : itemList) { if(item.getId() == targetId) return item; }",
                  "code_after": "// Use HashMap for O(1) lookup\\nreturn itemMap.get(targetId);",
                  "additional_resources": ["https://docs.oracle.com/javase/8/docs/api/java/util/HashMap.html"]
                }
              ],
              "recommendations": {
                "immediate_actions": ["Review the mock analysis structure"],
                "performance_optimizations": ["Consider data structure improvements"],
                "security_enhancements": ["No critical security issues found in mock"],
                "technical_debt": ["System is ready for real AI integration"],
                "learning_opportunities": ["Explore algorithm optimization techniques"]
              },
              "metrics": {
                "files_analyzed": 1,
                "total_issues_found": 1,
                "critical_issues": 0,
                "performance_opportunities": 1,
                "security_vulnerabilities": 0
              }
            }
            """, mrTitle);
    }
}
