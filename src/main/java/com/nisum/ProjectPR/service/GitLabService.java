package com.nisum.ProjectPR.service;

import com.nisum.ProjectPR.config.GitLabConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class GitLabService {

    private static final Logger logger = LoggerFactory.getLogger(GitLabService.class);

    @Autowired
    private GitLabConfig gitLabConfig;

    private final RestTemplate restTemplate = new RestTemplate();

    public String getMergeRequestChanges(String projectId, String mrIid) {
        try {
            String url = String.format("%s/projects/%s/merge_requests/%s/changes",
                                     gitLabConfig.getApiUrl(), projectId, mrIid);

            HttpHeaders headers = new HttpHeaders();
            headers.set("PRIVATE-TOKEN", gitLabConfig.getToken());
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(headers);

            logger.info("🔍 Fetching MR changes from: {}", url);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                logger.info("✅ Successfully fetched MR changes");
                return response.getBody();
            } else {
                logger.warn("⚠️ Unexpected response status: {}", response.getStatusCode());
                return "{}";
            }

        } catch (Exception e) {
            logger.error("❌ Error fetching MR changes", e);
            return "{}";
        }
    }

    public void postComment(String projectId, String mrIid, String comment) {
        try {
            String url = String.format("%s/projects/%s/merge_requests/%s/notes",
                                     gitLabConfig.getApiUrl(), projectId, mrIid);

            HttpHeaders headers = new HttpHeaders();
            headers.set("PRIVATE-TOKEN", gitLabConfig.getToken());
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, String> body = new HashMap<>();
            body.put("body", comment);

            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);

            logger.info("💬 Posting comment to MR #{}", mrIid);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() == HttpStatus.CREATED) {
                logger.info("✅ Comment posted successfully");
            } else {
                logger.warn("⚠️ Comment posting failed with status: {}", response.getStatusCode());
            }

        } catch (Exception e) {
            logger.error("❌ Error posting comment", e);
        }
    }
}
