package com.example.job_portal_ai.service;

import com.example.job_portal_ai.dto.JobApplicationRequestDto;
import com.example.job_portal_ai.dto.JobApplicationResponseDto;
import com.example.job_portal_ai.dto.RecruiterApplicationResponseDto;
import com.example.job_portal_ai.entity.Job;
import com.example.job_portal_ai.entity.JobApplication;
import com.example.job_portal_ai.entity.RecruiterProfile;
import com.example.job_portal_ai.entity.User;
import com.example.job_portal_ai.entity.type.ApplicationStatus;
import com.example.job_portal_ai.exception.UserNotFoundException;
import com.example.job_portal_ai.repository.JobApplicationRepository;
import com.example.job_portal_ai.repository.JobRepository;
import com.example.job_portal_ai.repository.RecruiterProfileRepository;
import com.example.job_portal_ai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import com.example.job_portal_ai.dto.ApplicationStatusRequestDto;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JobApplicationService {

    private final JobApplicationRepository jobApplicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;

    public JobApplicationResponseDto applyJob(JobApplicationRequestDto request){

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        User candidate = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("Candidate not found")
                );

        Job job = jobRepository.findById(request.getJobId())
                .orElseThrow(() ->
                        new RuntimeException("Job not found")
                );

        if (jobApplicationRepository.existsByCandidateAndJob(candidate, job)) {
            throw new RuntimeException("You have already applied to this job");
        }

        JobApplication application = JobApplication.builder()
                .candidate(candidate)
                .job(job)
                .status(ApplicationStatus.APPLIED)
                .appliedAt(LocalDateTime.now())
                .build();

        JobApplication savedApplication =
                jobApplicationRepository.save(application);

        return JobApplicationResponseDto.builder()
                .id(savedApplication.getId())
                .jobId(job.getId())
                .jobTitle(job.getTitle())
                .candidateName(candidate.getName())
                .candidateEmail(candidate.getEmail())
                .status(savedApplication.getStatus().name())
                .appliedAt(savedApplication.getAppliedAt())
                .build();
    }

    public List<JobApplicationResponseDto> getMyApplications(){

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        User candidate = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("Candidate not found")
                );

        List<JobApplication> applications =
                jobApplicationRepository.findByCandidate(candidate);

        return applications.stream()
                .map(application ->
                        JobApplicationResponseDto.builder()
                                .id(application.getId())
                                .jobId(application.getJob().getId())
                                .jobTitle(application.getJob().getTitle())
                                .candidateName(candidate.getName())
                                .candidateEmail(candidate.getEmail())
                                .status(application.getStatus().name())
                                .appliedAt(application.getAppliedAt())
                                .build()
                )
                .toList();
    }

    public List<RecruiterApplicationResponseDto> getRecruiterApplications(){

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        User recruiter = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("Recruiter not found")
                );

        RecruiterProfile recruiterProfile =
                recruiterProfileRepository.findByUser(recruiter)
                        .orElseThrow(() ->
                                new RuntimeException("Recruiter profile not found")
                        );

        List<JobApplication> applications =
                jobApplicationRepository.findByJobRecruiterProfile(recruiterProfile);

        return applications.stream()
                .map(application ->
                        RecruiterApplicationResponseDto.builder()
                                .applicationId(application.getId())
                                .jobTitle(application.getJob().getTitle())
                                .candidateName(application.getCandidate().getName())
                                .candidateEmail(application.getCandidate().getEmail())
                                .status(application.getStatus().name())
                                .build()
                )
                .toList();
    }

    public RecruiterApplicationResponseDto updateApplicationStatus(
            Long applicationId,
            ApplicationStatusRequestDto request
    ) {

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        User recruiter = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("Recruiter not found")
                );

        JobApplication application = jobApplicationRepository
                .findById(applicationId)
                .orElseThrow(() ->
                        new RuntimeException("Application not found")
                );

        if (!application.getJob().getRecruiterProfile().getId().equals(recruiter.getId())) {
            throw new RuntimeException(
                    "You are not authorized to update this application."
            );
        }

        application.setStatus(
                ApplicationStatus.valueOf(request.getStatus().toUpperCase())
        );

        JobApplication updatedApplication =
                jobApplicationRepository.save(application);

        return RecruiterApplicationResponseDto.builder()
                .applicationId(updatedApplication.getId())
                .jobTitle(updatedApplication.getJob().getTitle())
                .candidateName(updatedApplication.getCandidate().getName())
                .candidateEmail(updatedApplication.getCandidate().getEmail())
                .status(updatedApplication.getStatus().name())
                .build();
    }
}