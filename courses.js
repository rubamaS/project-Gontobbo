/* courses.js - loads AFTER merge.js */

const GX_COURSE_PRICE = 500;
const GX_FINAL_PRICE = 500;

let gxRole = null;          // role the first exam was taken for
let gxFinal = null;         // open final exam
let gxPicks = {};
let gxBusy = false;
const gxOwned = {};         // studentId -> Set of course skills (lower case)
const gxPaidFinal = new Set();

const gxEl = id => document.getElementById(id);
const gxMine = () => gxOwned[backendStudentId] || (gxOwned[backendStudentId] = new Set());
const gxBtn = "px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-xs";

async function gxSync() {
  if (!backendStudentId) return;
  const mine = gxMine();
  try {
    const d = await apiGet("/api/students/" + backendStudentId + "/progress");
    const list = Array.isArray(d) ? d : (Object.values(d).find(Array.isArray) || []);
    list.forEach(c => {
      const name = typeof c === "string" ? c : (c.skill || c.skillName || c.courseName || c.name);
      if (name) mine.add(String(name).toLowerCase());
    });
  } catch (e) { console.warn("Progress failed:", e); }
}

function gxBox() {
  let box = gxEl("gxCourses");
  if (!box) {
    box = document.createElement("div");
    box.id = "gxCourses";
    box.className = "rounded-2xl bg-white border border-brand-200 p-6 space-y-3";
    gxEl("liveRoadmap").insertAdjacentElement("beforebegin", box);
  }
  return box;
}

function gxRender() {
  const box = gxBox();
  const say = (text, step, label) => box.innerHTML =
    '<h3 class="font-bold">Courses and final exam</h3><p class="text-sm text-slate-600">' + text + '</p>' +
    '<button class="' + gxBtn + '" onclick="goToStep(' + step + ')">' + label + '</button>';

  if (!liveQuizResult || gxRole !== roleKey) return say("Take the first exam for this role first.", 2, "Go to the exam");
  if (liveExam && liveExam.sample) return say("The server was down, so that was only a sample exam. Please take it again.", 2, "Go to the exam");
  if (!backendReady()) return say("Upload your CV (PDF) so we can save your courses to your account.", 1, "Upload CV");

  const scores = liveQuizResult.scores;
  const mine = gxMine();
  const passedAll = scores.every(s => s.finalScore >= 70);

  let html = '<h3 class="font-bold">Courses and final exam</h3>';
  if (passedAll && !mine.size) {
    const paid = gxPaidFinal.has(backendStudentId + "|" + roleKey);
    html += '<p class="text-sm text-slate-600">You passed every skill, so you need no course.</p>' +
      '<button class="' + gxBtn + '" onclick="gxStartFinal(-1)">' +
      (paid ? "Start final exam" : "Pay " + GX_FINAL_PRICE + " BDT for the final exam") + '</button>';
  } else {
    html += '<p class="text-sm text-slate-600">Each course includes the final exam for that skill.</p>' +
      scores.map((s, i) => {
        const owned = mine.has(s.skill.toLowerCase());
        const action = owned
          ? '<button class="' + gxBtn + '" onclick="gxStartFinal(' + i + ')">Take ' + esc(s.skill) + ' final exam</button>'
          : s.finalScore < 70
            ? '<button class="' + gxBtn + '" onclick="gxBuy(' + i + ')">Buy course: ' + GX_COURSE_PRICE + ' BDT</button>'
            : '<span class="text-xs text-emerald-700">Passed, no course needed</span>';
        return '<div class="flex flex-wrap items-center justify-between gap-2 p-3 rounded-xl bg-slate-50 border border-slate-200">' +
          '<span class="text-sm font-bold">' + esc(s.skill) + ' (' + esc(s.finalScore) + '%)</span>' + action + '</div>';
      }).join("");
  }
  box.innerHTML = html + '<p id="gxMsg" class="text-sm text-rose-700"></p><div id="gxExam" class="space-y-3"></div>';
  gxDrawExam();
}

async function gxBuy(i) {
  const skill = liveQuizResult.scores[i].skill;
  if (gxBusy) return;
  const method = await choosePayment(skill + " course", GX_COURSE_PRICE);
  if (!method) return;
  gxBusy = true;
  try {
    try { await apiPost("/api/pay", { item: skill + " course", amount: GX_COURSE_PRICE, method }); }
    catch (e) { console.warn("Demo pay failed, continuing:", e); }
    // plain fetch: works even if the server replies without JSON
    const res = await fetch(API_BASE + "/api/students/" + backendStudentId + "/courses/enroll", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ skills: [skill] })
    });
    if (!res.ok) throw new Error("HTTP " + res.status + " " + (await res.text()).slice(0, 150));
    gxMine().add(skill.toLowerCase());
    await loadLiveRoadmap();
  } catch (e) {
    gxEl("gxMsg").textContent = "Enroll failed: " + e.message;
  }
  gxBusy = false;
}

async function gxStartFinal(i) {
  if (gxBusy) return;
  const skill = i < 0 ? null : liveQuizResult.scores[i].skill;
  const key = backendStudentId + "|" + roleKey;
  if (!skill && !gxPaidFinal.has(key)) {
    const method = await choosePayment("Final exam", GX_FINAL_PRICE);
    if (!method) return;
    try { await apiPost("/api/pay", { item: "Final exam", amount: GX_FINAL_PRICE, method }); }
    catch (e) { gxEl("gxMsg").textContent = "Payment failed. Please try again."; return; }
    gxPaidFinal.add(key);
    gxRender();
  }
  gxEl("gxMsg").textContent = "Loading exam…";
  try {
    const exam = await apiGet("/api/roles/" + ROLE_ID_BY_KEY[roleKey] + "/exam" +
      (skill ? "?skills=" + encodeURIComponent(skill) : ""));
    gxFinal = { exam, skill, role: roleKey, student: backendStudentId };
    gxPicks = {};
    gxEl("gxMsg").textContent = "";
    gxDrawExam();
  } catch (e) {
    gxEl("gxMsg").textContent = "Could not load the exam: " + e.message;
  }
}

function gxDrawExam() {
  const box = gxEl("gxExam");
  if (!box || !gxFinal || gxFinal.role !== roleKey || gxFinal.student !== backendStudentId) return;
  box.innerHTML = gxFinal.exam.sections.map((sec, si) =>
    '<div class="p-4 rounded-xl bg-slate-50 border border-slate-200 space-y-3">' +
    '<b class="text-brand-700">Final exam: ' + esc(sec.skill) + '</b>' +
    sec.mcq.map((q, qi) => '<p class="text-sm font-medium">' + esc(q.question) + '</p>' +
      q.options.map((o, oi) =>
        '<label class="flex items-center gap-2 text-sm"><input type="radio" name="gx' + si + '_' + qi + '" ' +
        (gxPicks[q.id] === oi ? "checked " : "") +
        'onchange="gxPicks[gxFinal.exam.sections[' + si + '].mcq[' + qi + '].id]=' + oi + '"> ' + esc(o) + '</label>'
      ).join("")).join("") +
    '<p class="text-sm font-medium">' + esc(sec.creative.question) + '</p>' +
    '<textarea data-gx="' + esc(sec.creative.id) + '" rows="5" class="up-input"></textarea></div>'
  ).join("") + '<button id="gxSubmit" class="' + gxBtn + '" onclick="gxSubmitFinal()">Submit final exam</button>';
}

async function gxSubmitFinal() {
  const mcq = gxFinal.exam.sections.flatMap(s => s.mcq);
  const msg = gxEl("gxMsg");
  if (mcq.some(q => gxPicks[q.id] === undefined)) { msg.textContent = "Please answer every question."; return; }
  const body = {
    studentId: gxFinal.student,
    mcqAnswers: mcq.map(q => ({ id: q.id, choice: gxPicks[q.id] })),
    creativeAnswers: [...document.querySelectorAll("[data-gx]")].map(t => ({ id: t.dataset.gx, answer: t.value }))
  };
  if (gxFinal.skill) body.skills = [gxFinal.skill];
  const btn = gxEl("gxSubmit");
  btn.disabled = true;
  msg.textContent = "Grading, please wait…";
  try {
    const r = await apiPost("/api/roles/" + ROLE_ID_BY_KEY[gxFinal.role] + "/finalexam/submit", body);
    const ok = r.passed ?? r.overallPercent >= 70;
    gxEl("gxExam").innerHTML = '<p class="font-bold">Score: ' + esc(r.overallPercent) + '%. ' +
      (ok ? "Passed. Companies can now see you." : "Not passed. You need 70%.") + '</p>';
    msg.textContent = "";
    gxFinal = null;
  } catch (e) {
    msg.textContent = "Submit failed: " + e.message + ". Please try again.";
    btn.disabled = false;
  }
}

/* ---------- Hook into the existing page ---------- */
const gxOldSubmitExam = submitExam;
submitExam = async function (force) {
  const before = liveQuizResult, role = roleKey;
  await gxOldSubmitExam(force);
  if (liveQuizResult !== before) gxRole = role;
};

const gxOldRoadmap = renderLiveRoadmap;
renderLiveRoadmap = function () {
  gxOldRoadmap();
  gxRender();
};

lockedRoadmapHtml = () =>
  '<p class="text-sm text-slate-600">🔒 Buy a course above to unlock your roadmap.</p>';

const gxOldStep = goToStep;
goToStep = function (step) {
  gxOldStep(step);
  if (step === 4) { gxRender(); gxSync().then(gxRender); }
};
