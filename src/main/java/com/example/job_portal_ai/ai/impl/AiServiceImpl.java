package com.example.job_portal_ai.ai.impl;

import com.example.job_portal_ai.ai.service.AiService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class AiServiceImpl implements AiService {

    // when true, we skip the real Gemini call and return a fake response
    // helps us avoid burning our free API quota while testing
    @Value("${ai.mock-enabled:false}")
    private boolean mockEnabled;

    @Value("${ai.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent";
    @Override
    public String analyzeResume(String resumeText) {

        if (mockEnabled) {
            return mockAnalysis();
        }

        return callGemini(resumeText);
    }

    private String mockAnalysis() {

        return """
                Resume Analysis (MOCK RESPONSE)

                ATS Score: 75/100

                Skills Found:
                - Java
                - Spring Boot
                - PostgreSQL

                Suggestions:
                - Learn Docker
                - Learn AWS
                - Add JUnit testing
                - Build more REST API projects
                """;
    }

    private String callGemini(String resumeText) {

        String url = GEMINI_URL + "?key=" + apiKey;

        String prompt = "Analyze this resume and give an ATS score out of 100, " +
                "list the skills found, and give 3-4 suggestions to improve it. " +
                "Resume text:\n\n" + resumeText;

        // build the request body the way Gemini expects it
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request =
                new HttpEntity<>(requestBody, headers);

        try {
            Map response = restTemplate.postForObject(url, request, Map.class);

            return extractTextFromResponse(response);

        } catch (Exception e) {
            // if Gemini call fails (quota, network, bad key, etc.)
            // fall back to mock so the app doesn't break
            System.out.println("Gemini call failed: " + e.getMessage());
            return mockAnalysis();
        }
    }

    @SuppressWarnings("unchecked")
    private String extractTextFromResponse(Map response) {

        try {
            List<Map> candidates = (List<Map>) response.get("candidates");
            Map content = (Map) candidates.get(0).get("content");
            List<Map> parts = (List<Map>) content.get("parts");
            return (String) parts.get(0).get("text");

        } catch (Exception e) {
            return "Could not read AI response.";
        }
    }
}