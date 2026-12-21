/* merge.js - loads after the main script in index.html */

/* ---------- 1. Fix URLs and enroll body ---------- */
const _apiPostOriginal = apiPost;
apiPost = async function (path, body) {
  path = path.replace("/final-exam/submit", "/finalexam/submit");
  if (/\/courses\/enroll$/.test(path) && body && Array.isArray(body.skills)) {
    try { return await _apiPostOriginal(path, body.skills); }
    catch (e) { return _apiPostOriginal(path, body); }
  }
  return _apiPostOriginal(path, body);
};

/* ---------- 2. Payment method picker ---------- */
const COURSE_PRICE = 500;

function choosePayment(title, amount) {
  return new Promise(resolve => {
    const old = document.getElementById("payModal");
    if (old) old.remove();
    const wrap = document.createElement("div");
    wrap.id = "payModal";
    wrap.style.cssText = "position:fixed;inset:0;z-index:200;background:rgba(30,28,58,.6);display:grid;place-items:center;padding:16px";
    wrap.innerHTML = `
      <div class="rounded-2xl bg-white border border-slate-200 p-6 w-full max-w-sm space-y-4">
        <div class="text-base font-bold text-slate-900">Choose payment method</div>
        <div class="text-xs text-slate-500">${esc(title)}</div>
        <div class="space-y-2 text-sm">
          <label class="flex items-center gap-2 p-2.5 rounded-lg border border-slate-200 cursor-pointer"><input type="radio" name="pmx" value="bKash" checked class="accent-brand-500" /> bKash</label>
          <label class="flex items-center gap-2 p-2.5 rounded-lg border border-slate-200 cursor-pointer"><input type="radio" name="pmx" value="Nagad" class="accent-brand-500" /> Nagad</label>
          <label class="flex items-center gap-2 p-2.5 rounded-lg border border-slate-200 cursor-pointer"><input type="radio" name="pmx" value="Card" class="accent-brand-500" /> Card</label>
        </div>
        <input id="pmxNum" type="text" placeholder="Demo number (any digits)" class="up-input" />
        <div class="text-sm">Total: <b>${esc(amount)} BDT</b> <span class="text-xs text-slate-500">(demo, nothing is charged)</span></div>
        <div class="flex gap-2">
          <button id="pmxOk" class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-sm">Pay</button>
          <button id="pmxNo" class="px-4 py-2.5 rounded-xl bg-slate-100 hover:bg-slate-200 text-slate-700 text-sm">Cancel</button>
        </div>
      </div>`;
    document.body.appendChild(wrap);
    const done = v => { wrap.remove(); resolve(v); };
    wrap.querySelector("#pmxNo").onclick = () => done(null);
    wrap.querySelector("#pmxOk").onclick = () => {
      const m = wrap.querySelector('input[name="pmx"]:checked').value;
      done(m);
    };
  });
}

buyCourses = async function () {
  const skills = skillsToBuy();
  const msg = document.getElementById("buyCoursesMsg"), btn = document.getElementById("buyCoursesBtn");
  if (!backendReady() || !skills.length) return;
  const amount = skills.length * COURSE_PRICE;
  const item = "Courses: " + skills.join(", ");
  const method = await choosePayment(item, amount);
  if (!method) return;
  if (btn) { btn.disabled = true; btn.textContent = "Processing demo payment…"; }
  try {
    try { await apiPost("/api/pay", { item: item + " (" + method + ")", amount, method }); }
    catch (e) { console.warn("Demo pay failed, continuing:", e); }
    await apiPost("/api/students/" + backendStudentId + "/courses/enroll", { skills });
    await loadLiveRoadmap();
  } catch (e) {
    console.warn("Enroll failed:", e);
    if (msg) msg.textContent = "Enroll failed: " + e.message;
    if (btn) { btn.disabled = false; btn.textContent = "Buy courses (demo payment)"; }
  }
};

payFinalExam = async function () {
  const key = ecKey(), btn = document.getElementById("ecPayBtn");
  const method = await choosePayment("Final exam", FINAL_FEE);
  if (!method) return;
  if (btn) btn.disabled = true;
  try {
    await apiPost("/api/pay", { item: "Final exam (" + method + ")", amount: FINAL_FEE, method });
    ecPaid.add(key);
    await renderExamCenter();
  } catch (e) {
    console.warn("Final exam payment failed:", e);
    document.getElementById("ecStatus").textContent = "The demo payment did not work. Please try again.";
    if (btn) btn.disabled = false;
  }
};

/* ---------- 3. Company view with the real endpoints ---------- */
let coSkill = "";
let coList = [];

const coNorm = c => {
  let skills = c.skills || c.latestSkillScores || c.skillScores || [];
  if (!Array.isArray(skills)) skills = Object.entries(skills).map(([skill, score]) => ({ skill, score }));
  return {
    id: c.studentId ?? c.id,
    name: c.name ?? c.shortName ?? c.displayName ?? "Student",
    role: c.role ?? c.roleName ?? "",
    pct: c.overallPercent ?? c.overall ?? c.finalPercent ?? "",
    skills: skills.map(s => typeof s === "string" ? s : (s.skill + (s.score != null ? " " + Math.round(s.score) + "%" : "")))
  };
};

renderCompany = function () {
  const box = document.getElementById("companyBox");
  if (!box) return;
  box.innerHTML =
    '<h3 class="text-sm font-bold text-slate-900">Company view: verified candidates <span class="font-normal text-xs text-slate-500">(demo payment)</span></h3>' +
    '<div class="grid grid-cols-1 sm:grid-cols-3 gap-2">' +
      '<input id="coSkill" type="text" value="' + esc(coSkill) + '" placeholder="Filter by skill, e.g. SQL" class="up-input" />' +
      '<input id="coSalary" type="number" min="1" placeholder="Monthly salary (BDT)" oninput="coFees()" class="up-input" />' +
      '<button onclick="coLoad()" class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-sm">Search</button>' +
    '</div>' +
    '<p id="coFee" class="text-xs text-slate-600">Enter a monthly salary. Contact fee: 15% of one month. Hiring fee: one full month.</p>' +
    '<div id="coList" class="space-y-3"></div><div id="coMsg" class="text-sm"></div>';
  coLoad();
};

async function coLoad() {
  const el = document.getElementById("coList");
  if (!el) return;
  const skillEl = document.getElementById("coSkill");
  coSkill = skillEl ? skillEl.value.trim() : coSkill;
  el.innerHTML = '<p class="text-xs text-slate-500">Loading candidates…</p>';
  try {
    const d = await apiGet("/api/companies/candidates" + (coSkill ? "?skill=" + encodeURIComponent(coSkill) : ""));
    const arr = Array.isArray(d) ? d : (d.candidates || []);
    coList = arr.map(coNorm);
    el.innerHTML = coList.length ? coList.map(c => `
      <div class="p-3 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
        <div>
          <div class="font-bold text-slate-900 text-sm">${esc(c.name)}${c.pct !== "" ? " · " + esc(c.pct) + "%" : ""}</div>
          <div class="text-xs text-slate-500">${esc(c.role)}${c.skills.length ? " · " + c.skills.map(esc).join(", ") : ""}</div>
        </div>
        <div class="flex flex-wrap gap-2">
          <button onclick="coAct('contact', ${JSON.stringify(c.id)})" class="px-3 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-xs">Contact (15%)</button>
          <button onclick="coAct('hire', ${JSON.stringify(c.id)})" class="px-3 py-2 rounded-xl bg-slate-800 hover:bg-slate-900 text-white font-bold text-xs">Hire (1 month)</button>
        </div>
      </div>`).join("") : '<p class="text-xs text-slate-500">No candidates found.</p>';
  } catch (e) {
    el.innerHTML = '<p class="text-xs text-rose-700">Could not load candidates: ' + esc(e.message) + '</p>';
  }
}

function coFees() {
  const s = Number(document.getElementById("coSalary").value);
  const el = document.getElementById("coFee");
  el.textContent = s > 0
    ? "Contact fee (15%): " + Math.round(s * 0.15) + " BDT · Hiring fee: " + Math.round(s) + " BDT"
    : "Enter a monthly salary. Contact fee: 15% of one month. Hiring fee: one full month.";
}

async function coAct(kind, studentId) {
  const msg = document.getElementById("coMsg");
  const salary = Number(document.getElementById("coSalary").value);
  if (!(salary > 0)) { msg.innerHTML = '<span class="text-rose-700">Enter a monthly salary above 0 first.</span>'; return; }
  const fee = kind === "contact" ? Math.round(salary * 0.15) : Math.round(salary);
  const method = await choosePayment((kind === "contact" ? "Contact fee" : "Hiring fee"), fee);
  if (!method) return;
  msg.innerHTML = '<span class="text-slate-500">Processing demo payment…</span>';
  try {
    const r = await apiPost("/api/companies/" + kind, { monthlySalary: salary, studentId, company: "Demo Company" });
    const email = r.email ?? r.studentEmail ?? (r.student && r.student.email) ?? "";
    msg.innerHTML = '<div class="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-700 text-sm">' +
      (kind === "contact" ? "Contact unlocked." : "Hire recorded.") +
      (email ? " Student email: <b>" + esc(email) + "</b>." : "") +
      '<pre class="text-xs mt-2 overflow-x-auto">' + esc(JSON.stringify(r, null, 2)) + '</pre></div>';
  } catch (e) {
    const why = /403/.test(e.message) ? "This student has not passed the final exam." :
                /404/.test(e.message) ? "Student not found." :
                /400/.test(e.message) ? "Salary or student id is missing." : e.message;
    msg.innerHTML = '<span class="text-rose-700">Failed: ' + esc(why) + '</span>';
  }
}