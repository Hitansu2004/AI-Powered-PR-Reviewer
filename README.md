# 🤖 AI-Powered PR Reviewer

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.java.net/projects/jdk/17/)
[![GitLab Integration](https://img.shields.io/badge/GitLab-API-blue)](https://docs.gitlab.com/ee/api/)
[![AI Powered](https://img.shields.io/badge/AI-Gemini%20%7C%20Claude%20%7C%20OpenAI-purple)](https://ai.google.dev/)

> **Enterprise-Grade Automated Code Review System** that leverages cutting-edge AI to provide intelligent, context-aware code analysis and feedback on GitLab merge requests.

## 🎯 **Project Overview**

The AI-Powered PR Reviewer is a sophisticated Spring Boot application that automatically analyzes GitLab merge requests using advanced AI models. It integrates seamlessly with GitLab webhooks to provide real-time, intelligent code reviews that help maintain code quality, security, and best practices across development teams.

### 🚀 **Key Features**

- **🤖 Multi-AI Provider Support**: Gemini, Claude, and OpenAI integration
- **⚡ Real-time Analysis**: Instant webhook-triggered code reviews
- **🔒 Security-First**: Comprehensive security scanning and best practices
- **📊 Detailed Reports**: Generated analysis reports with actionable insights
- **🎯 Intelligent Feedback**: Context-aware suggestions and improvements
- **🔧 Flexible Configuration**: Easy setup with environment variables
- **📱 GitLab Integration**: Seamless merge request commenting
- **🛡️ Fallback System**: Mock responses when AI providers are unavailable

## 🏗️ **System Architecture**

```
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│   GitLab MR     │───▶│  Webhook         │───▶│  PR Reviewer    │
│   Created/      │    │  Endpoint        │    │  Service        │
│   Updated       │    │  (/webhook/      │    │                 │
└─────────────────┘    │   gitlab)        │    └─────────────────┘
                       └──────────────────┘              │
                                                         ▼
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│   AI Response   │◀───│  AI Service      │◀───│  Git Diff       │
│   Posted to MR  │    │  (Multi-Provider)│    │  Analysis       │
└─────────────────┘    └──────────────────┘    └─────────────────┘
                                │
                                ▼
                       ┌──────────────────┐
                       │  Report          │
                       │  Generator       │
                       └──────────────────┘
```

## 🛠️ **Technology Stack**

| Component | Technology | Version |
|-----------|------------|---------|
| **Backend Framework** | Spring Boot | 3.2.0 |
| **Language** | Java | 17 |
| **Build Tool** | Maven | 3.9+ |
| **AI Providers** | Gemini/Claude/OpenAI | Latest APIs |
| **GitLab Integration** | GitLab4J API | 5.0+ |
| **Testing** | JUnit 5 + Mockito | 5.10+ |
| **Documentation** | Comprehensive Guides | Custom |

## 📋 **Prerequisites**

- **Java 17+** installed
- **Maven 3.9+** installed
- **GitLab Account** with project access
- **AI Provider API Key** (Gemini/Claude/OpenAI)
- **Internet Connection** for AI API calls

## ⚙️ **Installation & Setup**

### 1. **Clone the Repository**
```bash
git clone https://github.com/your-username/AI-Powered-PR-Reviewer.git
cd AI-Powered-PR-Reviewer
```

### 2. **Environment Configuration**
```bash
# Copy the environment template
cp .env.example .env

# Edit .env with your actual credentials
nano .env
```

### 3. **Configure Environment Variables**
```properties
# GitLab Configuration
GITLAB_TOKEN=your_gitlab_personal_access_token
GITLAB_API_URL=https://gitlab.com/api/v4
GITLAB_PROJECT_URL=https://gitlab.com/your-username/your-project

# AI Configuration
AI_PROVIDER=GEMINI  # Options: GEMINI, CLAUDE, OPENAI
AI_GEMINI_API_KEY=your_gemini_api_key
AI_CLAUDE_API_KEY=your_claude_api_key
AI_OPENAI_API_KEY=your_openai_api_key

# Application Settings
SERVER_PORT=8081
WEBHOOK_SECRET=your_secure_webhook_secret
```

### 4. **Build and Run**
```bash
# Build the application
mvn clean install

# Run the application
mvn spring-boot:run
```

### 5. **Webhook Setup**
```bash
# For development (using ngrok)
ngrok http 8081

# Add webhook URL in GitLab:
# Project → Settings → Webhooks
# URL: https://your-ngrok-url.ngrok.io/webhook/gitlab
# Events: ✅ Merge request events
```

## 🎮 **Usage Examples**

### **Automatic Review Trigger**
When a merge request is created or updated in GitLab, the system automatically:

1. **Receives webhook notification**
2. **Fetches git diff from GitLab**
3. **Analyzes code changes with AI**
4. **Generates comprehensive review**
5. **Posts comments back to merge request**

### **Sample AI Review Output**
```
🤖 AI Code Review Analysis

## 📊 Overall Assessment
- **Complexity**: Medium
- **Security**: ✅ No major issues found
- **Performance**: ⚠️ Minor optimizations needed
- **Maintainability**: ✅ Good code structure

## 🔍 Detailed Findings

### 🟡 Performance Optimization
**File**: `src/main/java/com/example/Service.java`
**Line**: 45-50
**Issue**: Consider using StringBuilder for string concatenation in loop
**Suggestion**: Replace string concatenation with StringBuilder for better performance

### ✅ Security Best Practices
All input validation and SQL injection protections are properly implemented.

## 📋 Recommendations
1. Add unit tests for edge cases
2. Consider adding logging for audit trail
3. Documentation could be enhanced
```

## 🔧 **Configuration Options**

### **AI Provider Selection**
```properties
# Choose your preferred AI provider
AI_PROVIDER=GEMINI    # Google Gemini (Recommended)
AI_PROVIDER=CLAUDE    # Anthropic Claude
AI_PROVIDER=OPENAI    # OpenAI GPT-4
```

### **Mock Mode for Testing**
```properties
# Enable mock responses for testing
AI_MOCK_MODE=true
```

### **Advanced Configuration**
```properties
# Custom AI settings
ai.max-tokens=8000
ai.gemini.model=gemini-2.0-flash
ai.claude.model=claude-3-5-sonnet-20241022
ai.openai.model=gpt-4
```

## 📊 **AI Analysis Capabilities**

### **Code Quality Assessment**
- **Complexity Analysis**: Identifies overly complex functions
- **Code Smells**: Detects anti-patterns and bad practices
- **Naming Conventions**: Suggests better variable/function names
- **Documentation**: Recommends adding comments and docs

### **Security Analysis**
- **Vulnerability Detection**: Identifies potential security issues
- **Input Validation**: Checks for proper sanitization
- **Authentication**: Reviews access control implementation
- **Data Protection**: Analyzes sensitive data handling

### **Performance Optimization**
- **Algorithm Efficiency**: Suggests performance improvements
- **Resource Usage**: Identifies memory and CPU optimization opportunities
- **Database Queries**: Reviews SQL query efficiency
- **Caching Strategies**: Recommends caching improvements

### **Best Practices Compliance**
- **Design Patterns**: Suggests appropriate patterns
- **SOLID Principles**: Reviews adherence to SOLID principles
- **Clean Code**: Enforces clean code standards
- **Testing**: Recommends test coverage improvements

## 🧪 **Testing**

### **Run Tests**
```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=PRReviewServiceTest

# Run with coverage
mvn test jacoco:report
```

### **Test Coverage**
- **Unit Tests**: 95%+ coverage
- **Integration Tests**: GitLab API mocking
- **AI Service Tests**: Mock AI provider responses
- **Webhook Tests**: Payload validation and processing

## 📁 **Project Structure**

```
AI-Powered-PR-Reviewer/
├── src/main/java/com/nisum/ProjectPR/
│   ├── controller/          # REST controllers
│   │   └── WebhookController.java
│   ├── service/            # Business logic
│   │   ├── PRReviewService.java
│   │   ├── AIService.java
│   │   ├── GitLabService.java
│   │   └── ReportGenerator.java
│   ├── config/             # Configuration classes
│   │   └── AIConfig.java
│   └── ProjectPRApplication.java
├── src/main/resources/
│   ├── application.properties
│   └── prompt.txt          # AI prompt template
├── src/test/java/          # Test classes
├── documents/              # Project documentation
├── .env.example           # Environment template
├── .gitignore            # Git ignore rules
└── README.md            # This file
```

## 🔒 **Security Features**

### **Environment Variable Protection**
- All sensitive data stored in environment variables
- `.env` file excluded from version control
- Secure token management with fallback values

### **API Security**
- Webhook signature validation
- Rate limiting protection
- Input sanitization and validation

### **Data Privacy**
- No code stored permanently
- Temporary analysis files cleaned up
- Secure AI provider communication

## 📈 **Performance Metrics**

| Metric | Value |
|--------|-------|
| **Average Response Time** | < 30 seconds |
| **Webhook Processing** | < 2 seconds |
| **AI Analysis** | 15-25 seconds |
| **Report Generation** | < 1 second |
| **Memory Usage** | ~512MB |
| **Concurrent Reviews** | 10+ simultaneous |

## 🚀 **Deployment Options**

### **Local Development**
```bash
mvn spring-boot:run
```

### **Docker Deployment**
```dockerfile
FROM openjdk:17-jdk-slim
COPY target/AI-Powered-PR-Reviewer-*.jar app.jar
EXPOSE 8081
CMD ["java", "-jar", "app.jar"]
```

### **Cloud Deployment**
- **AWS**: EC2, ECS, or Lambda
- **Azure**: App Service or Container Instances
- **Google Cloud**: Cloud Run or Compute Engine
- **Heroku**: Direct deployment support

## 🤝 **Contributing**

We welcome contributions! Here's how to get started:

1. **Fork the repository**
2. **Create a feature branch**: `git checkout -b feature/amazing-feature`
3. **Commit changes**: `git commit -m 'Add amazing feature'`
4. **Push to branch**: `git push origin feature/amazing-feature`
5. **Open a Pull Request**

### **Contribution Guidelines**
- Follow Java coding standards
- Add unit tests for new features
- Update documentation as needed
- Ensure all tests pass

## 🐛 **Troubleshooting**

### **Common Issues**

#### **Webhook Not Receiving Events**
```bash
# Check ngrok is running
ngrok http 8081

# Verify webhook URL in GitLab settings
# Ensure webhook events are enabled
```

#### **AI Provider Authentication Failed**
```bash
# Verify API key in .env file
# Check AI provider quota and billing
# Test API key with curl
```

#### **GitLab API Errors**
```bash
# Verify GitLab token permissions
# Check project access rights
# Ensure token hasn't expired
```

## 📞 **Support & Contact**

- **GitHub Issues**: [Create an issue](https://github.com/your-username/AI-Powered-PR-Reviewer/issues)
- **Documentation**: See `/documents` folder for detailed guides
- **Email**: your-email@domain.com

## 📄 **License**

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 **Acknowledgments**

- **Google Gemini** for advanced AI capabilities
- **Anthropic Claude** for intelligent code analysis
- **OpenAI** for GPT-4 integration
- **GitLab** for comprehensive API support
- **Spring Boot Community** for excellent framework
- **Open Source Contributors** for various libraries

## 🌟 **Star the Project**

If you find this project useful, please consider giving it a ⭐ on GitHub!

---

*Built with ❤️ for the developer community*
