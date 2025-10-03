package com.nisum.ProjectPR;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
        System.out.println("🚀 AI-Powered PR Review System Started Successfully!");
        System.out.println("📡 Webhook endpoints ready:");
        System.out.println("   - GitHub: http://localhost:8081/webhook/github");
        System.out.println("   - GitLab: http://localhost:8081/webhook/gitlab");
        System.out.println("🤖 AI-powered code analysis will be posted directly to merge requests");
    }
}
