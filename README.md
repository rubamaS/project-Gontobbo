# Gontobbo

## Verify. Bridge. Launch Your Career.

> A digital skill-verification and career-roadmap platform connecting Bangladeshi university students with real entry-level job requirements and structured weekly learning plans.

Gontobbo is an Edtech career-readiness platform built for **Aethermind 2026** (Track **2.6 Education (Edtech)**, aligned with **UN SDG Goal 4, Target 4.4**). It combines CV & portfolio intake, short skill verification checks, custom gap scoring against public Bangladeshi job postings, and week-by-week learning roadmaps using free resources.

## The Problem

Many university graduates in Bangladesh struggle to bridge the gap between classroom study and practical industry expectations. Students often do not know which exact skills their target roles require, how to prioritize what to learn first, or how to prove their actual capabilities beyond self-reported CV claims.

Gontobbo addresses this gap by verifying what a student can actually do and turning missing skills into a clear, step-by-step study plan.

## Our Solution

Gontobbo creates one structured flow where students can:

- Upload their CV and attach GitHub, portfolio, or project evidence links
- Choose a target job role (such as Junior Web Developer, Data Analyst, or Digital Marketer)
- Rate their own proficiency and complete a short 3–5 question skill check per listed skill
- Compare verified skills against requirements gathered from public Bangladeshi job postings
- Classify each skill as **Strong**, **Partial**, or **Missing** using custom scoring logic (preventing CV padding)
- Follow a week-by-week learning roadmap built around free learning resources
- Track closed skill gaps and ongoing progress over time

## Product Experience

### CV Upload & Role Selection
Students upload their CV, add portfolio or GitHub links, and select their target role to establish a baseline profile and role context.

### Skill Check & Verification
For each listed skill, students provide a self-rating and complete a concise 3–5 question check so claims are tested rather than taken at face value.

### Skill Gap Analysis
Results are benchmarked against job requirements from public Bangladeshi job postings and grouped into **Strong** (listed, passed check, backed by evidence), **Partial** (listed, but weak on check or missing evidence), and **Missing** (needed for the role, not listed).

### Weekly Roadmap & Progress
Students receive a week-by-week roadmap with free resources to close **Partial** and **Missing** skills, alongside a dashboard to track completed milestones.

```mermaid
flowchart LR
    A[Student / CV & Links] --> B[Frontend Web App]
    B --> C[Skill Check & Self-Rating Module]
    C --> D[Custom Gap Scoring Engine]
    E[(BD Job Postings Dataset)] --> D
    D --> F[Weekly Roadmap & Progress]
    D --> G[(Database & APIs - Dec 11+)]
```


## Submission & AI Disclosure

- **7-Slide Pitch Deck (PDF):** [View Pitch Deck (PDF)]()
- **3-Minute Pitch Video:** [Watch Pitch Video (YouTube)](https://www.youtube.com/watch?v=hB7CDrVnNCs)
- **Deployed Frontend Mockup:** [Open Live Prototype](https://animated-madeleine-5f1e2f.netlify.app/)
- **AI Tools & Third-Party Tools Used:** ChatGPT/Gemini (copy & strategy), Tailwind CSS CDN, Mermaid.js
- **License:** [MIT License](LICENSE)
