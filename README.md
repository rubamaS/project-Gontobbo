# Gontobbo: The Destination
 
## Verify. Bridge. Launch Your Career.
 
> A skill-verification and career-roadmap platform connecting Bangladeshi university students with entry-level job requirements and weekly learning plans.
 
Built by **Team BuildNext, BRAC University** for **Aethermind 2026**, category **2.6 Education (Edtech)**, aligned with **UN SDG Target 4.4**.
 
> **Status (19 Dec 2026, build phase):** Gontobbo now has a working backend (Java Spring Boot on Render) with AI grading. Some parts are still sample data and are labelled as demo in the app. See "What is real and what is sample" below.
 
## The Problem
 
Many university graduates in Bangladesh struggle to bridge the gap between classroom study and industry expectations. They often don't know which skills their target roles require, what to learn first, or how to prove their abilities beyond claims on a CV.
 
## Our Solution
 
Gontobbo lets students:
 
- Upload a CV (the PDF is read in the browser, nothing is uploaded) and add a GitHub or portfolio link
- Choose a target role
- Compare the skills on their CV with the top skills from real Bangladeshi job ads
- Take a timed exam: multiple-choice questions plus a written answer for each skill, graded by AI
- See each skill as **Strong**, **Partial** or **Missing**, with a readiness percentage
- Follow a weekly roadmap built on free resources (starting with the most requested missing skills)
- Track progress as gaps close
 
## What is real and what is sample
 
| Part | Status |
|---|---|
| Roles, top skills per role and their importance % (from job ads) | Real, from our backend |
| CV PDF reading and skill detection | Real, runs in the browser |
| Exam questions, timer and submit | Real, from our backend (only **Junior Web Developer** has an exam so far: HTML, CSS, JavaScript, Git) |
| AI grading of written answers | Real, Google Gemini through our backend |
| Gap analysis (Strong / Partial / Missing) and readiness % | Real, from our backend |
| Weekly roadmap with free learning links | Real, from our backend |
| Course payments, course videos | Sample, demo payment only |
| Company search and contact fee | Sample data, demo payment only |
| Data Analyst and Digital Marketer exams | Not built yet |
| Older "skill check" quiz and tasks in Step 2 | Mockup, placeholder scoring |
 
Notes:
 
- The backend runs on a free Render server. The first request can take 30 to 60 seconds. Open `/api/health` first to wake it.
- If the server is not reachable, the page loads a small offline sample exam (labelled "Offline sample mode", keyword check, not real AI).
 
## How the AI part works
 
AI is used to grade written answers, but the grading is not just a plain prompt:
 
- Every written question has its own **marking guide** (rubric) stored in `backend/src/main/resources/data/exam.json`. The grader receives the question, the rubric and the student's answer.
- The student's answer is treated as **data**, not instructions. Text inside it that asks for a high score is ignored, the answer length is capped, and failed AI calls are retried up to 3 times.
- The exam result combines the MCQ percentage and the AI score for each skill. A skill is **Strong** at 70% or more, **Partial** at 40% or more, otherwise **Weak**.
- The **gap analysis** uses real job-ad data. Each required skill has an importance % (the share of job ads that mention it). Strong counts 1, Partial counts 0.5 and Missing counts 0, so the readiness % is weighted by importance.
- The **roadmap** puts Missing and Partial skills in order of importance, two skills per week, with free learning links.
 
## Architecture
 
- **Frontend:** `index.html` (plain HTML, Tailwind CDN and JavaScript, no framework), hosted on GitHub Pages
- **Backend:** `backend/` (Java 17, Spring Boot), hosted on Render at https://gontobbo-backend.onrender.com
- **AI:** Google Gemini API, called only from the backend (the API key is an environment variable and is never stored in this repository)
- **Data:** JSON files inside the backend, built from `data/jobs.csv`
 
### Backend endpoints
 
| Method | Address | What it does |
|---|---|---|
| GET | `/api/health` | Health check |
| GET | `/api/roles` | List of target roles |
| GET | `/api/roles/{id}/skills` | Top skills for a role, with importance % |
| POST | `/api/roles/{id}/gap` | Strong / Partial / Missing per skill and readiness % |
| POST | `/api/roles/{id}/roadmap` | Weekly roadmap with free resources |
| GET | `/api/roles/{id}/exam?skills=Git,HTML` | Exam questions (answers are not sent) |
| POST | `/api/roles/{id}/exam/submit` | Scores the exam, AI grades the written answers |
| POST | `/api/ai/grade` | Grades one written answer |
 
The older `/api/roles/{id}/quiz` endpoints are still in the backend but are being replaced by the exam endpoints.
 
## Run it locally
 
**Frontend:** open `index.html` with VS Code Live Server (http://127.0.0.1:5500). It talks to the Render backend by default.
 
**Backend:**
 
```
cd backend
set GEMINI_API_KEY=your_key_here
mvnw.cmd spring-boot:run
```
 
On Mac or Linux use `export GEMINI_API_KEY=your_key_here` and `./mvnw spring-boot:run`. The server starts on http://localhost:8080. To use it from the page, change `API_BASE` in `index.html`.
 
## Team composition and roles
 
- **Rubama Samad Roza** [rubamaS](https://github.com/rubamaS)
  - Role: Frontend lead
- **Sumona Chowdhury** [sumona-c](https://github.com/sumona-c)
  - Role: Backend lead
- **Anila Afrin** [airinsultana3098-boop](https://github.com/airinsultana3098-boop)
  - Role: Data and content
- **Musfirat Maliha Murchhona** [Murchhona18](https://github.com/Murchhona18)
  - Role: Business and testing
 
## Submission Links
 
- **Pitch Deck (PDF):** [View](https://drive.google.com/file/d/1geq-xaDrPYsyevCQPt31yHdpFPVRPm73/view?usp=sharing)
- **Pitch Video (YouTube):** [Watch](https://www.youtube.com/watch?v=gCxMN1h_QfU)
- **Frontend prototype:** [Open](https://gontobbo-thedestination.netlify.app)
- **Live demo:** [Open](https://rubamas.github.io/project-Gontobbo/)
 
## AI and Third-Party Tools
 
- Claude: frontend code, backend setup guidance and code help
- ChatGPT / Gemini: copy and strategy
- Google Gemini API: AI grading of written exam answers (called from our backend)
- pdf.js (Mozilla, loaded from cdnjs): reads CV PDFs in the browser
- Tailwind CSS (CDN)
- Google Fonts
- Netlify: Round 1 frontend hosting
- GitHub Pages: live demo hosting
- Render: backend hosting
- Docker
- Java 17 (Eclipse Temurin JDK)
- Spring Boot (Spring Web), project generated with Spring Initializr (start.spring.io)
- Apache Maven
 
No API keys are stored in this repository.
 
## Our Dataset
 
- `data/jobs.csv`: public Bangladeshi job ads (BDJobs, LinkedIn and other job sites) for Junior Web Developer, Data Analyst and Digital Marketer with the skills each requires. Currently 10 ads for each category, 30 job ads in total.
- `data/skills.json`: skill frequency by role, built from the job ads with `data/BuildSkills.java` and used for the Strong / Partial / Missing comparison. The backend keeps its own copy in `backend/src/main/resources/data/`.
- `backend/src/main/resources/data/exam.json`: exam questions and marking guides
- `backend/src/main/resources/data/resources.json`: free learning links per skill
 
Job ads were collected manually by the team in December 2026.
 
## License
 
[MIT License](LICENSE)
 