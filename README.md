# PrepGemini: AI Mock Interview Assistant

PrepGemini is a full-stack web application designed to help candidates prepare for technical and behavioral interviews. Powered by **Google Gemini AI**, the application generates role-specific interview questions, accepts candidate answers, and outputs structured evaluations grading both technical knowledge and communication capabilities.

---

## Features
1. **User Auth System**: Complete secure registration and login with session management. Password storage is secured using BCrypt hashing.
2. **Interactive Dashboard**: View candidate details and browse a complete log history of all past interview results.
3. **Role Selection**: Customize your experience by choosing your target career path:
   - **Java Developer** (Spring Boot, Hibernate, Concurrency, OOP)
   - **Python Developer** (FastAPI/Django, generators, GIL, copying)
   - **AI Engineer** (Transformers, neural nets, ML concepts, LLMs)
   - **Data Analyst** (SQL queries, statistics, data cleansing)
   - **HR / Behavioral** (Leadership, conflict management, STAR framework)
4. **AI-Powered Mock Generator**: Generates 5 distinct questions per role dynamically using Gemini AI.
5. **Interactive Q&A Session**: Multi-step wizard UI with a dynamic progress bar for candidate response entry.
6. **Detailed Scoreboard & Analysis**:
   - **Technical Score** (graded 0 to 100).
   - **Communication Score** (graded 0 to 100).
   - Core **Strengths** and **Weaknesses** bullet points.
   - Actionable **Improvement Suggestions** for target preparation.
   - **Accordion review** showing individual question grades (out of 10) and specific AI comments.
7. **MySQL Storage Persistence**: Automatically archives all completed mock evaluations.
8. **Demo Mode (Out-of-the-Box Validation)**: If no Gemini API Key is configured, the application falls back to a locally cached set of mock questions and performs evaluations based on reply lengths, meaning the app remains fully testable without any external setup.

---

## Technical Architecture
- **Frontend**: Vanilla HTML5, CSS3 (Glassmorphism layout, dark theme, responsive grids, Outfit Google Fonts), Vanilla JS (ES6+ REST API integrations).
- **Backend**: Spring Boot 3.x, Spring Data JPA, Spring Web.
- **Database**: MySQL 8.x.
- **AI Integrations**: Google Gemini API via REST (`RestTemplate` & Jackson parsing).

---

## Project Structure
```
AI Agent/
├── pom.xml                               # Maven project dependencies
├── README.md                             # Step-by-step setup documentation
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── interviewassistant/
        │           ├── InterviewAssistantApplication.java    # Application entry point
        │           ├── controller/
        │           │   ├── AuthController.java               # Registration, login, logout
        │           │   └── InterviewController.java          # Interviews start, submit, history
        │           ├── entity/
        │           │   ├── User.java                         # User entity
        │           │   ├── Interview.java                    # Interview session summary
        │           │   └── InterviewQnA.java                 # Question/Answer/Feedback detail
        │           ├── repository/
        │           │   ├── UserRepository.java               # Users DB access
        │           │   ├── InterviewRepository.java          # Sessions DB access
        │           │   └── InterviewQnARepository.java       # QnA DB access
        │           ├── service/
        │           │   ├── UserService.java                  # Auth & BCrypt service
        │           │   ├── InterviewService.java             # Interview database logic
        │           │   └── GeminiService.java                # Gemini API integration & fallback
        │           └── dto/
        │               ├── StartInterviewRequest.java        # Role payload
        │               └── SubmitAnswersRequest.java         # Answers list submission
        └── resources/
            ├── application.properties            # MySQL and Gemini Configurations
            └── static/                           # Single-deployable web frontend
                ├── index.html                    # Welcome screen & Auth forms
                ├── dashboard.html                # History log view
                ├── interview.html                # Setup, Live Q&A, and Result views
                ├── css/
                │   └── style.css                 # Premium dark-theme glassmorphism styling
                └── js/
                    ├── auth.js                   # Authenticates register/login APIs
                    ├── dashboard.js              # Renders log history tables
                    └── interview.js              # Coordinates active Q&A wizard & SVG scores
```

---

## Setup & Running Guide

Follow these steps to configure, build, and run the project locally on your machine:

### Prerequisites
1. **Java Development Kit (JDK) 17** or higher installed. Check with:
   ```bash
   java -version
   ```
2. **Apache Maven** installed. Check with:
   ```bash
   mvn -version
   ```
3. **MySQL Server** installed and running locally.

### Step 1: Set Up MySQL Database
1. Open your MySQL client (MySQL Workbench, Command Line, DBeaver, etc.).
2. Create a database named `interview_db`:
   ```sql
   CREATE DATABASE interview_db;
   ```
   *(Note: The Spring Boot configuration is set to automatically create tables on startup using `spring.jpa.hibernate.ddl-auto=update`)*.

### Step 2: Configure Database Credentials
Open the file [application.properties](file:///c:/Users/KAVIYA/OneDrive/Desktop/AI%20Agent/src/main/resources/application.properties) and update the MySQL connection string and credentials:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/interview_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=YOUR_MYSQL_USERNAME (e.g., root)
spring.datasource.password=YOUR_MYSQL_PASSWORD
```

### Step 3: Configure Google Gemini API Key
To fetch real-time interview evaluations using Google Gemini AI, configure your Gemini API Key. You can get an API key from [Google AI Studio](https://aistudio.google.com/).

#### Option A: Set as Environment Variable (Recommended)
Set a system environment variable named `GEMINI_API_KEY` before starting the application:
- **Windows (PowerShell)**:
  ```powershell
  $env:GEMINI_API_KEY="AIzaSyYourKeyHere..."
  ```
- **Linux/macOS**:
  ```bash
  export GEMINI_API_KEY="AIzaSyYourKeyHere..."
  ```

#### Option B: Insert Directly in Properties
Open [application.properties](file:///c:/Users/KAVIYA/OneDrive/Desktop/AI%20Agent/src/main/resources/application.properties) and set the property value directly:
```properties
gemini.api.key=AIzaSyYourKeyHere...
```

*Note: If no API key is specified (remains as default `YOUR_GEMINI_API_KEY`), PrepGemini will enter **Demo Fallback Mode** and return realistic preset mock questions and answers evaluation metrics automatically.*

### Step 4: Build and Compile
From the project root directory (`AI Agent/`), run Maven to clean and compile:
```bash
mvn clean compile
```

### Step 5: Run the Application
Start the Spring Boot server using Maven:
```bash
mvn spring-boot:run
```
The application server will start on port `8080` (log trace: `Tomcat initialized with port 8080 (http)`).

### Step 6: Access the App
Open your web browser and navigate to:
```
http://localhost:8080
```

---

## Validation / Manual Verification Flow
To test the entire user workflow, follow these steps in your browser:
1. **Registration**: Click **Sign Up**, choose a new username (e.g. `testuser`), enter email, choose a password (min. 6 characters), and submit.
2. **Login**: Sign in with the registered username and password. You will be redirected to the dashboard.
3. **Explore Dashboard**: Verify that the history log table shows the empty state: "No interview history found."
4. **Launch Interview**: Click **Start New Interview**. You will be presented with target career roles.
5. **Role Selection**: Select a role (e.g., **Java Developer**).
6. **Active Q&A Wizard**: Answer the 5 questions generated by Gemini (or preset mock questions if in Demo Mode) sequentially.
7. **Submit & Review**: Click **Submit Interview** on the final question. Watch the loader evaluate the answers.
8. **Analyze Report**: Examine the dynamic radial scores, lists of strengths/weaknesses/suggestions, and toggle the accordions to read individual question reviews.
9. **Dashboard Archiving**: Click **Return to Dashboard**. Verify that the history log now shows your mock session with the job role, date, and final scores. Click **View Details** next to it to reload the full evaluation dashboard at any time.
