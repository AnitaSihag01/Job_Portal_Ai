package com.example.job_portal_ai.repository;

import com.example.job_portal_ai.entity.JobApplication;
import com.example.job_portal_ai.entity.RecruiterProfile;
import com.example.job_portal_ai.entity.User;
import com.example.job_portal_ai.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationRepository extends JpaRepository<JobApplication,Long> {

    List<JobApplication> findByJobRecruiterProfile(RecruiterProfile recruiterProfile); // find all the jobs belongs to this recruiter

    List<JobApplication> findByCandidate(User candidate); // find all applications this candidate has submitted

    boolean existsByCandidateAndJob(User candidate, Job job); // check if candidate already applied to this job
}