package com.example.job_portal_ai.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ResumeAnalysisDto {

    private String candidateName;
    private String email;

    private String phone;
    private String location;

    private List<String> skills;
    private List<String> education;
    private List<String> projects;

    private String experience;
    private String githubUrl;

    // real AI-generated feedback (from Gemini), separate from the
    // regex-based fields above
    private String aiFeedback;

    private LocalDateTime uploadedAt;

    private String resumeUrl;
}
