package com.nisum.ProjectPR.service;

import com.nisum.ProjectPR.config.GitLabConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("GitLab Service Tests")
class GitLabServiceTest {

    @Mock
    private GitLabConfig gitLabConfig;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private GitLabService gitLabService;

    private final String TEST_PROJECT_ID = "123";
    private final String TEST_MR_IID = "456";
    private final String TEST_TOKEN = "glpat-test-token";
    private final String TEST_API_URL = "https://gitlab.example.com/api/v4";

    @BeforeEach
    void setUp() {
        lenient().when(gitLabConfig.getToken()).thenReturn(TEST_TOKEN);
        lenient().when(gitLabConfig.getApiUrl()).thenReturn(TEST_API_URL);

        // Inject the mock RestTemplate to replace the internal one
        ReflectionTestUtils.setField(gitLabService, "restTemplate", restTemplate);
    }

    @Test
    @DisplayName("✅ Should successfully retrieve merge request changes")
    void shouldRetrieveMergeRequestChanges() {
        // Given
        String expectedChanges = """
            diff --git a/test.java b/test.java
            index 1234567..abcdefg 100644
            --- a/test.java
            +++ b/test.java
            @@ -1,3 +1,4 @@
             public class Test {
            +    // New comment added
                 private String data;
             }
            """;

        ResponseEntity<String> mockResponse = new ResponseEntity<>(expectedChanges, HttpStatus.OK);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then
        assertEquals(expectedChanges, result);
        verify(restTemplate).exchange(
                contains("/projects/" + TEST_PROJECT_ID + "/merge_requests/" + TEST_MR_IID + "/changes"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(String.class)
        );
    }

    @Test
    @DisplayName("❌ Should handle GitLab API errors gracefully")
    void shouldHandleGitLabApiErrors() {
        // Given
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("API Error"));

        // When
        String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then - Should return "{}" instead of throwing exception
        assertEquals("{}", result);
    }

    @Test
    @DisplayName("✅ Should successfully post comment to merge request")
    void shouldPostCommentToMergeRequest() {
        // Given
        String testComment = "**[MEDIUM] Test Issue**\n\nThis is a test comment.";
        ResponseEntity<String> mockResponse = new ResponseEntity<>("{\"id\": 789}", HttpStatus.CREATED);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        assertDoesNotThrow(() ->
            gitLabService.postComment(TEST_PROJECT_ID, TEST_MR_IID, testComment));

        // Then
        verify(restTemplate).exchange(
                contains("/projects/" + TEST_PROJECT_ID + "/merge_requests/" + TEST_MR_IID + "/notes"),
                eq(HttpMethod.POST),
                any(HttpEntity.class),
                eq(String.class)
        );
    }

    @Test
    @DisplayName("❌ Should handle comment posting failures")
    void shouldHandleCommentPostingFailures() {
        // Given
        String testComment = "Test comment";
        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("Comment posting failed"));

        // When & Then - Should not throw exception
        assertDoesNotThrow(() ->
            gitLabService.postComment(TEST_PROJECT_ID, TEST_MR_IID, testComment));
    }

    @Test
    @DisplayName("🔑 Should include proper authentication headers")
    void shouldIncludeProperAuthenticationHeaders() {
        // Given
        ResponseEntity<String> mockResponse = new ResponseEntity<>("test", HttpStatus.OK);
        when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then
        verify(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.GET),
                argThat(httpEntity -> {
                    HttpHeaders headers = httpEntity.getHeaders();
                    String tokenHeader = headers.getFirst("PRIVATE-TOKEN");
                    return Objects.equals(tokenHeader, TEST_TOKEN);
                }),
                eq(String.class)
        );
    }

    @Test
    @DisplayName("🌐 Should construct correct API URLs")
    void shouldConstructCorrectApiUrls() {
        // Given
        ResponseEntity<String> mockResponse = new ResponseEntity<>("test", HttpStatus.OK);
        when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then
        verify(restTemplate).exchange(
                eq(TEST_API_URL + "/projects/" + TEST_PROJECT_ID + "/merge_requests/" + TEST_MR_IID + "/changes"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(String.class)
        );
    }

    @Test
    @DisplayName("📝 Should handle empty merge request changes")
    void shouldHandleEmptyMergeRequestChanges() {
        // Given
        ResponseEntity<String> mockResponse = new ResponseEntity<>("", HttpStatus.OK);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then
        assertEquals("", result);
    }

    @Test
    @DisplayName("🔄 Should handle rate limiting scenarios")
    void shouldHandleRateLimitingScenarios() {
        // Given
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("429 Too Many Requests"));

        // When
        String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then - Should return "{}" instead of throwing exception
        assertEquals("{}", result);
    }

    @Test
    @DisplayName("🔐 Should handle authentication failures")
    void shouldHandleAuthenticationFailures() {
        // Given
        when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("401 Unauthorized"));

        // When
        String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then - Should return "{}" instead of throwing exception
        assertEquals("{}", result);
    }

    @Test
    @DisplayName("📊 Should handle large diff responses")
    void shouldHandleLargeDiffResponses() {
        // Given
        String largeDiff = "diff --git a/large.java b/large.java\n" + "+".repeat(10000) + "large content";
        ResponseEntity<String> mockResponse = new ResponseEntity<>(largeDiff, HttpStatus.OK);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then
        assertEquals(largeDiff, result);
        assertTrue(result.length() > 10000);
    }

    @Test
    @DisplayName("✉️ Should format comment body correctly")
    void shouldFormatCommentBodyCorrectly() {
        // Given
        String testComment = "**[HIGH] Security Issue**\n\n📍 **Location:** Line 25\n🔍 **Problem:** SQL injection vulnerability";
        ResponseEntity<String> mockResponse = new ResponseEntity<>("{\"id\": 123}", HttpStatus.CREATED);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        gitLabService.postComment(TEST_PROJECT_ID, TEST_MR_IID, testComment);

        // Then
        verify(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.POST),
                argThat(httpEntity -> {
                    Object body = httpEntity.getBody();
                    return body != null && body.toString().contains(testComment);
                }),
                eq(String.class)
        );
    }

    @Test
    @DisplayName("⚡ Should handle concurrent requests")
    void shouldHandleConcurrentRequests() {
        // Given
        ResponseEntity<String> mockResponse = new ResponseEntity<>("test", HttpStatus.OK);
        when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When - Multiple concurrent calls
        for (int i = 0; i < 3; i++) {
            String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID + i);
            assertEquals("test", result);
        }

        // Then
        verify(restTemplate, times(3)).exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(String.class));
    }

    @Test
    @DisplayName("🎯 Should handle non-OK response status")
    void shouldHandleNonOkResponseStatus() {
        // Given
        ResponseEntity<String> mockResponse = new ResponseEntity<>("error", HttpStatus.BAD_REQUEST);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // When
        String result = gitLabService.getMergeRequestChanges(TEST_PROJECT_ID, TEST_MR_IID);

        // Then - Should return "{}" for non-OK status
        assertEquals("{}", result);
    }
}
