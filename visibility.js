/* visibility.js - loads AFTER courses.js
   A course student is shown to companies only after passing every course exam. */

const vKey = () => "gontobbo-done-" + backendStudentId + "-" + roleKey;
const vDone = () => {
  try { return JSON.parse(localStorage.getItem(vKey()) || "{}"); } catch (e) { return {}; }
};
const vRequired = () => liveQuizResult.scores
  .filter(s => s.finalScore < 70 || gxMine().has(s.skill.toLowerCase()))
  .map(s => s.skill);

/* Course exams are graded with the normal exam, which does NOT make the student visible */
const vOldSubmit = gxSubmitFinal;
gxSubmitFinal = async function () {
  if (!gxFinal.skill) return vOldSubmit();     // passed everything in the first exam
  const { skill, role, student, exam } = gxFinal;
  const mcq = exam.sections.flatMap(s => s.mcq);
  const msg = gxEl("gxMsg");
  if (mcq.some(q => gxPicks[q.id] === undefined)) { msg.textContent = "Please answer every question."; return; }
  const mcqAnswers = mcq.map(q => ({ id: q.id, choice: gxPicks[q.id] }));
  const creativeAnswers = [...document.querySelectorAll("[data-gx]")].map(t => ({ id: t.dataset.gx, answer: t.value }));
  const btn = gxEl("gxSubmit");
  btn.disabled = true;
  msg.textContent = "Grading, please wait…";
  try {
    const r = await apiPost("/api/roles/" + ROLE_ID_BY_KEY[role] + "/exam/submit",
      { studentId: student, skills: [skill], mcqAnswers, creativeAnswers });
    const score = r.results[0].proficiencyPercent;
    if (score < 70) {
      msg.textContent = "You scored " + score + "%. You need 70% to complete this course.";
      btn.disabled = false;
      return;
    }
    const done = vDone();
    done[skill] = { mcqAnswers, creativeAnswers };
    localStorage.setItem(vKey(), JSON.stringify(done));
    gxFinal = null;
    gxRender();
    if (vRequired().every(s => done[s])) await vPublish();
  } catch (e) {
    msg.textContent = "Submit failed: " + e.message + ". Please try again.";
    btn.disabled = false;
  }
};

/* Sends all passed course exams as one final exam: this makes the student visible */
async function vPublish() {
  const done = vDone(), skills = vRequired();
  if (!skills.every(s => done[s])) return;
  const msg = gxEl("gxMsg");
  msg.textContent = "All courses done. Sending your final result…";
  try {
    const r = await apiPost("/api/roles/" + ROLE_ID_BY_KEY[roleKey] + "/finalexam/submit", {
      studentId: backendStudentId,
      skills,
      mcqAnswers: skills.flatMap(s => done[s].mcqAnswers),
      creativeAnswers: skills.flatMap(s => done[s].creativeAnswers)
    });
    msg.textContent = (r.passed ?? r.overallPercent >= 70)
      ? "Passed with " + r.overallPercent + "%. Companies can now see you."
      : "Final result was " + r.overallPercent + "%. Retake a course exam and try again.";
  } catch (e) {
    msg.textContent = "Could not send the final result: " + e.message + ". Press the send button to retry.";
  }
}

const vOldRender = gxRender;
gxRender = function () {
  vOldRender();
  if (!liveQuizResult || gxRole !== roleKey || !backendReady() || (liveExam && liveExam.sample)) return;
  const need = vRequired();
  if (!need.length) return;
  const done = vDone();
  const count = need.filter(s => done[s]).length;
  gxEl("gxMsg").insertAdjacentHTML("beforebegin",
    '<p class="text-sm font-bold">Courses completed: ' + count + ' of ' + need.length + '</p>' +
    '<p class="text-xs text-slate-500">Companies can see you only after you pass every course exam.</p>' +
    (count === need.length
      ? '<button class="' + gxBtn + '" onclick="vPublish()">Send my result to companies</button>' : ""));
};
