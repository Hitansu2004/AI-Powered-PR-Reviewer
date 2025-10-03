package com.nisum.ProjectPR.controller;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomErrorController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<String> handleError() {
        return ResponseEntity.ok("""
            🤖 AI-Powered PR Review System
            
            ✅ System Status: Running
            📡 Available Endpoints:
            
            🔗 GET  /webhook/gitlab - Webhook status check
            🔗 POST /webhook/gitlab - GitLab webhook receiver
            🔗 GET  /webhook/test   - System test endpoint
            
            💡 How to use:
            1. Configure GitLab webhook to POST to /webhook/gitlab
            2. Create merge requests to trigger automated reviews
            3. AI will analyze code and post review comments directly to the MR
            
            🤖 AI-powered analysis posted directly to merge requests
            🔧 Powered by Gemini AI for code analysis
            """);
    }
}
