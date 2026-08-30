package com.example.job_portal_ai.service;


import com.example.job_portal_ai.ai.service.AiService;
import com.example.job_portal_ai.dto.ResumeAnalysisDto;
import com.example.job_portal_ai.entity.CandidateProfile;
import com.example.job_portal_ai.entity.ResumeAnalysis;
import com.example.job_portal_ai.entity.User;
import com.example.job_portal_ai.repository.CandidateProfileRepository;
import com.example.job_portal_ai.repository.ResumeAnalysisRepository;
import com.example.job_portal_ai.repository.UserRepository;
import com.example.job_portal_ai.service.impl.ResumeAnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import  java .util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResumeAnalysisServiceImpl implements ResumeAnalysisService {
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final AiService aiService;

    @Override
    public ResumeAnalysisDto analyzeResume(String resumeText ,  String fileName) {

        ResumeAnalysisDto analysis = new ResumeAnalysisDto();
        User user = getCurrentUser();

        analysis.setCandidateName(user.getName());
        analysis.setEmail(user.getEmail());
        analysis.setResumeUrl(fileName);


        analysis.setPhone(extractPhone(resumeText));
        analysis.setSkills(extractSkills(resumeText));
        analysis.setEducation(extractEducation(resumeText));
        analysis.setExperience(extractExperience(resumeText));
        analysis.setGithubUrl(extractGithubUrl(resumeText));
        analysis.setLocation(extractLocation(resumeText));
        analysis.setProjects(extractProjects(resumeText));

        // real AI feedback from Gemini - separate from the regex fields above.
        // if the AI call fails for any reason, don't let that break the
        // whole upload - just leave feedback empty and keep going
        try {
            analysis.setAiFeedback(aiService.analyzeResume(resumeText));
        } catch (Exception e) {
            analysis.setAiFeedback("AI feedback unavailable right now.");
        }

        ResumeAnalysis savedAnalysis = saveAnalysis(analysis);

        analysis.setUploadedAt(savedAnalysis.getUploadedAt());

        return analysis;
    }


    private String extractName(String text){

        return text.split("\n")[0].trim();

    }


    private String extractEmail(String text){

        String[] words = text.split("\\s+");

        return Arrays.stream(words)
                .filter(word -> word.contains("@"))
                .findFirst()
                .orElse(null);
    }


    private List<String> extractSkills(String text) {

        List<String> skillList = Arrays.asList(
                "Java",
                "Spring Boot",
                "Hibernate",
                "SQL",
                "PostgreSQL",
                "MySQL",
                "Git",
                "Docker",
                "HTML",
                "CSS",
                "React"
        );

        return skillList.stream()
                .filter(skill -> text.toLowerCase().contains(skill.toLowerCase()))
                .collect(Collectors.toList());
    }

    private String extractPhone(String text){

        Pattern pattern = Pattern.compile(
                "(\\+91[-\\s]?)?[6-9]\\d{9}"
        );

        Matcher matcher = pattern.matcher(text);

        if(matcher.find()){
            return matcher.group();
        }

        return null;
    }

    private List<String> extractEducation(String text){

        List<String> educationList = Arrays.asList(
                "MCA",
                "BCA",
                "B.Tech",
                "M.Tech",
                "Bachelor",
                "Master",
                "MBA",
                "B.Sc",
                "M.Sc"
        );

        return educationList.stream()
                .filter(education -> text.toLowerCase().contains(education.toLowerCase()))
                .collect(Collectors.toList());
    }

    // phrases that mean "this is a future goal", not real experience -
    // e.g. "Seeking a Spring Boot internship" is NOT the same as having done one
    private static final List<String> FUTURE_INTENT_WORDS = Arrays.asList(
            "seeking", "looking for", "aspiring", "interested in",
            "want to", "applying for", "eager to"
    );

    // checks if "keyword" appears in a REAL sense - meaning the sentence
    // it's in doesn't also contain future-intent words like "seeking"
    private boolean hasRealMention(String lowerText, String keyword) {

        // PDFs break lines based on visual wrapping, not real sentences -
        // so "Seeking a Spring Boot / internship" might land on two
        // separate lines. Join everything into one block first, THEN
        // split into sentences by periods, so wrapping doesn't fool us.
        String joinedText = lowerText.replaceAll("\\n", " ");

        String[] sentences = joinedText.split("\\.");

        for (String sentence : sentences) {

            if (sentence.matches(".*\\b" + keyword + "\\b.*")) {

                boolean isFutureIntent = FUTURE_INTENT_WORDS.stream()
                        .anyMatch(sentence::contains);

                if (!isFutureIntent) {
                    return true;
                }
            }
        }

        return false;
    }

    private String extractExperience(String text){

        String lowerText = text.toLowerCase();

        // \\b means "word boundary" - this makes sure we match the whole
        // word "intern", not just those letters hiding inside a longer
        // word like "Internet" or "International"
        if(lowerText.matches("(?s).*\\bfresher\\b.*")){
            return "Fresher";
        }

        if(hasRealMention(lowerText, "internship") ||
                hasRealMention(lowerText, "intern")){
            return "Internship";
        }

        Pattern pattern = Pattern.compile(
                "(\\d+)\\+?\\s*(years|year)"
        );

        Matcher matcher = pattern.matcher(lowerText);

        if(matcher.find()){
            return matcher.group();
        }

        if(lowerText.matches("(?s).*\\bexperience\\b.*")){
            return "Experience Mentioned";
        }

        return "Not Mentioned";
    }

    private String extractGithubUrl(String text){

        // most resumes just write "github.com/username" as plain text,
        // without "https://" in front - so that part needs to be optional
        Pattern pattern = Pattern.compile(
                "(https?://)?(www\\.)?github\\.com/[\\w\\-./]+"
        );

        Matcher matcher = pattern.matcher(text);

        if(matcher.find()){

            String match = matcher.group();


            match = match.replaceAll("[.,;:|]+$", "");
            if(!match.startsWith("http")){
                match = "https://" + match;
            }

            return match;
        }

        return null;
    }

    private String extractLocation(String text){

        // location can appear BEFORE or AFTER the phone number depending on
        // resume format, so instead of guessing distance from the phone,
        // just search the whole header block (before the summary/objective
        // section starts) for a "City, Country" style pattern
        String headerBlock;

        Pattern summaryStart = Pattern.compile(
                "(?i)(professional summary|summary|objective|profile)"
        );

        Matcher summaryMatcher = summaryStart.matcher(text);

        if(summaryMatcher.find()){
            headerBlock = text.substring(0, summaryMatcher.start());
        } else {
            headerBlock = text.substring(0, Math.min(300, text.length()));
        }

        Pattern locationPattern = Pattern.compile(
                "([A-Za-z]+(?:\\s[A-Za-z]+)*,\\s*[A-Za-z]+)"
        );

        Matcher locationMatcher = locationPattern.matcher(headerBlock);

        while(locationMatcher.find()){

            String candidate = locationMatcher.group(1).trim();

            // skip false positives - a real location won't have digits or @ in it
            if(!candidate.matches(".*[0-9@].*")){
                return candidate;
            }
        }

        return null;
    }
    // section headers that mean "the projects list is over, a new section started"
    private static final List<String> PROJECT_SECTION_END_WORDS = Arrays.asList(
            "education", "skills", "certificates", "certifications",
            "achievements", "experience", "contact", "summary", "objective"
    );

    private List<String> extractProjects(String text){

        List<String> projects = new ArrayList<>();

        String[] lines = text.split("\n");

        boolean projectSection = false;

        for(String line : lines){

            line = line.trim();

            if(line.toLowerCase().contains("personal projects")
                    || line.toLowerCase().equals("projects")){

                projectSection = true;
                continue;
            }

            if(projectSection){

                String lowerLine = line.toLowerCase();

                boolean isSectionEnd = PROJECT_SECTION_END_WORDS.stream()
                        .anyMatch(lowerLine::contains);

                if(isSectionEnd){
                    break;
                }

                // bullet points (●, •, -, *) are description lines under a
                // project, never the project title itself - skip them
                if(line.matches("^[●•\\-*].*")){
                    continue;
                }

                // skip unwanted lines
                if(line.isEmpty()
                        || line.matches("^(React|Node.js|Express.js|PostgreSQL|MySQL|JDBC|SQL|API).*")
                        || line.endsWith(".")
                        || line.length() < 5
                        || line.startsWith("Built")
                        || line.startsWith("Implemented")
                        || line.startsWith("Developed")
                        || line.startsWith("Used")
                        || line.startsWith("Designed")
                        || line.toLowerCase().startsWith("tech:")
                        || line.toLowerCase().startsWith("tech stack")
                        || line.toLowerCase().startsWith("technologies")
                        || line.toLowerCase().startsWith("stack:")
                        || line.contains("·")){

                    continue;
                }

                // some resumes put the project's own GitHub link right at the
                // end of the title line (e.g. "PM Tool — ... — github.com/...")
                // instead of skipping the whole line, just cut off everything
                // from the link onwards and keep the title part
                String cleanedLine = line.split("\\|")[0];

                int cutIndex = cleanedLine.length();

                for(String marker : Arrays.asList("github.com", "http", "linkedin.com")){
                    int markerIndex = cleanedLine.toLowerCase().indexOf(marker);
                    if(markerIndex != -1 && markerIndex < cutIndex){
                        cutIndex = markerIndex;
                    }
                }

                cleanedLine = cleanedLine.substring(0, cutIndex).trim();

                // remove any trailing dash/pipe left over after cutting off the link
                cleanedLine = cleanedLine.replaceAll("[\\-—|]+$", "").trim();

                if(cleanedLine.length() < 5){
                    continue;
                }

                projects.add(cleanedLine);
            }
        }

        return projects;
    }

    private ResumeAnalysis saveAnalysis(ResumeAnalysisDto dto){

        User user = getCurrentUser();

        ResumeAnalysis analysis =
                resumeAnalysisRepository
                        .findByUser(user)
                        .orElse(new ResumeAnalysis());

        analysis.setUser(user);

        // resume extracted data
        analysis.setPhone(dto.getPhone());
        analysis.setLocation(dto.getLocation());
        analysis.setSkills(dto.getSkills());
        analysis.setEducation(dto.getEducation());
        analysis.setProjects(dto.getProjects());
        analysis.setExperience(dto.getExperience());
        analysis.setGithubUrl(dto.getGithubUrl());
        analysis.setAiFeedback(dto.getAiFeedback());

        System.out.println("Skills: " + analysis.getSkills());
        System.out.println("Education: " + analysis.getEducation());
        System.out.println("Projects: " + analysis.getProjects());

        ResumeAnalysis savedAnalysis =
                resumeAnalysisRepository.save(analysis);

        updateCandidateProfile(user, savedAnalysis,dto.getResumeUrl());

        return savedAnalysis;
    }
    private User getCurrentUser(){

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public ResumeAnalysisDto getMyAnalysis(){

        User user = getCurrentUser();

        ResumeAnalysis analysis = resumeAnalysisRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Resume analysis not found")
                );


        CandidateProfile profile = candidateProfileRepository
                .findByUser(user)
                .orElseThrow(() ->
                        new RuntimeException("Candidate profile not found")
                );


        ResumeAnalysisDto dto = new ResumeAnalysisDto();
        dto.setCandidateName(user.getName());
        dto.setEmail(user.getEmail());

        // From ResumeAnalysis table
        dto.setPhone(analysis.getPhone());
        dto.setLocation(analysis.getLocation());
        dto.setSkills(analysis.getSkills());
        dto.setEducation(analysis.getEducation());
        dto.setProjects(analysis.getProjects());
        dto.setExperience(analysis.getExperience());
        dto.setGithubUrl(analysis.getGithubUrl());
        dto.setAiFeedback(analysis.getAiFeedback());

        // From CandidateProfile table
        dto.setResumeUrl(profile.getResumeUrl());

        dto.setUploadedAt(analysis.getUploadedAt());

        return dto;
    }
    private void updateCandidateProfile(
            User user,
            ResumeAnalysis analysis,
           String resumeUrl)
    {

        CandidateProfile profile = candidateProfileRepository
                .findByUser(user)
                .orElse(
                        CandidateProfile.builder()
                                .user(user)
                                .build()
                );


        profile.setPhone(analysis.getPhone());
        profile.setResumeUrl(resumeUrl);

        // Resume location maps to candidate address
        profile.setAddress(analysis.getLocation());

        profile.setSkills(String.join(", ", analysis.getSkills()));

        profile.setEducation(String.join(", ", analysis.getEducation()));

        profile.setExperience(analysis.getExperience());

        profile.setGithubUrl(analysis.getGithubUrl());

        profile.setResumeUploaded(true);

        profile.setUploadedAt(LocalDateTime.now());
        System.out.println("---- Updating Candidate Profile ----");
        System.out.println("USER: " + user.getEmail());
        System.out.println("PHONE: " + analysis.getPhone());
        System.out.println("LOCATION: " + analysis.getLocation());
        System.out.println("SKILLS: " + analysis.getSkills());
        System.out.println("GITHUB: " + analysis.getGithubUrl());

        System.out.println("Candidate Profile ID: " + profile.getId());
        System.out.println("Address before save: " + profile.getAddress());
        System.out.println("Resume URL before save: " + profile.getResumeUrl());
        System.out.println("Phone before save: " + profile.getPhone());

        candidateProfileRepository.save(profile);

        //What this method does:
        //Finds the logged-in candidate profile
        //If profile does not exist → creates it
        //Copies extracted resume data
        //Marks resume as uploaded
        //Saves it
    }
}
