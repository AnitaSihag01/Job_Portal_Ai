# AI Job Portal

AI Job Portal is a job recruitment platform developed using Java, Spring Boot, PostgreSQL, and JWT authentication. The platform is designed to connect candidates and recruiters while providing resume analysis and intelligent job-matching capabilities.

## Features

### Authentication

* User registration and login
* JWT-based authentication
* BCrypt password encryption
* Role-based authorization
* Candidate, Recruiter, and Admin roles

### Candidate

* Create and manage profile
* Upload resume
* Analyze resume
* Extract candidate information from resume
* Search and filter jobs
* View job details
* Apply for jobs
* Track application status
* Get job recommendations
* Identify skill gaps

### Recruiter

* Create and manage recruiter profile
* Add company information
* Create and manage job postings
* View posted jobs
* View applicants
* Review candidate profiles and resumes
* Shortlist or reject candidates
* Manage application status
* Schedule interviews

### Admin

* Manage users
* Manage job listings
* Manage recruiters and candidates
* Monitor applications
* View platform statistics

## Resume Analysis

The application uses Apache PDFBox to process PDF resumes and extract information such as:

* Candidate name
* Email
* Phone
* Location
* Skills
* Education
* Projects
* Experience
* GitHub URL

The extracted information can be used for comparing candidate skills with job requirements.

## Job Matching

The planned job-matching system follows this workflow:

```text
Resume
  |
Resume Analysis
  |
Extract Skills
  |
Compare with Job Requirements
  |
Matching Score
  |
Job Recommendations
```

The system can also identify skills required for a job that are missing from the candidate's resume.

## Application Workflow

```text
Recruiter creates a job
        |
Candidate searches for jobs
        |
Candidate views job details
        |
Candidate applies
        |
Recruiter reviews application
        |
Shortlist / Reject
        |
Interview
        |
Selected / Rejected
```

## Technology Stack

### Backend

* Java
* Spring Boot
* Spring Security
* Spring Data JPA
* Hibernate
* REST API
* JWT
* Lombok
* Bean Validation
* Apache PDFBox

### Database

* PostgreSQL

### Tools

* IntelliJ IDEA
* Postman
* Git
* GitHub

## Project Structure

```text
src/main/java/com/example/job_portal_ai
|
|-- controller
|-- service
|-- repository
|-- entity
|-- dto
|-- security
|-- exception
```

## Main Entities

```text
User
RecruiterProfile
Job
Application
Resume
ResumeAnalysis
Notification
Interview
```

## Security

The application uses JWT-based authentication and role-based authorization.

Passwords are encrypted using BCrypt before being stored in the database.

Protected APIs require a valid JWT token.

## Resume APIs

Current resume-related APIs include:

```text
POST /api/resume/upload
POST /api/resume/analyze
```

## Setup

### 1. Clone the repository

```bash
git clone https://github.com/AnitaSihag01/AI-Job-Portal.git
```

### 2. Create PostgreSQL database

Create a database named:

```text
job_portal_db
```

### 3. Configure database properties

Update the following properties in `application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/job_portal_db
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
```

Do not commit passwords or JWT secrets to GitHub.

### 4. Run the application

Using Maven:

```bash
mvn spring-boot:run
```

Or run the main Spring Boot application from IntelliJ IDEA.

## Project Status

This project is currently under development.

### Implemented

* User registration and login
* JWT authentication
* BCrypt password encryption
* Role-based authorization
* PostgreSQL integration
* Recruiter profile
* Recruiter APIs
* Resume upload
* PDF resume processing
* Resume analysis
* Resume information extraction
* Validation
* Custom exception handling

### Planned

* Job posting and management
* Job search and filtering
* Job applications
* Application tracking
* Candidate dashboard
* Recruiter dashboard
* Admin dashboard
* Resume-job matching
* AI job recommendations
* Skill-gap analysis
* Notifications
* Interview management

## Author

Anita Sihag

GitHub: https://github.com/AnitaSihag01
