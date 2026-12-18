# Gontobbo: The Destination

## Verify. Bridge. Launch Your Career.

> A skill-verification and career-roadmap platform connecting Bangladeshi university students with entry-level job requirements and weekly learning plans.

Built by **Team BuildNext, BRAC University** for **Aethermind 2026**, category **2.6 Education (Edtech)**, aligned with **UN SDG Target 4.4**.

> **Round 1 status:** This is a static frontend mockup using sample data. It has no backend, database or AI model. CV parsing, task grading and job-data matching are planned for the build phase.

## The Problem

Many university graduates in Bangladesh struggle to bridge the gap between classroom study and industry expectations. They often don't know which skills their target roles require, what to learn first, or how to prove their abilities beyond claims on a CV.

## Our Solution

The planned product lets students:

- Upload a CV and add GitHub or portfolio links
- Choose a target role
- Rate their skills and prove them through short quizzes and practical tasks
- Compare results with requirements from public Bangladeshi job postings
- See each skill as **Strong**, **Partial** or **Missing**
- Follow a weekly roadmap built on free resources
- Track progress as gaps close

## What the Mockup Shows

- Three sample roles: Junior Web Developer, Data Analyst and Digital Marketer
- CV upload screen with sample "Skills found in your CV"
- A ready screen, then 4 questions and 3 practical tasks (20-minute timer)
- Skill gap view, weekly roadmap and progress dashboard
- English and Bangla interface

Task results are placeholders. Answers to tasks are not checked.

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
- Tailwind CSS (CDN)
- Google Fonts
- Netlify: hosting
- Java 17 (Eclipse Temurin JDK)
- Spring Boot (Spring Web), project generated with Spring Initializr (start.spring.io)
- Apache Maven
## Our Dataset

- `data/jobs.csv`: public Bangladeshi job ads (BDJobs, LinkedIn) for Junior Web Developer, Data Analyst and Digital Marketer with the skills each requires. Currently 10 ads for each catagory. In total 30 job ads.
- `data/skills.json`: skill frequency by role, used for the Strong / Partial / Missing comparison

Collected manually by the team in December 2026.

## License

[MIT License](LICENSE)
