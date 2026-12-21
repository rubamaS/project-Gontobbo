/* course-ui.js - loads LAST (after visibility.js).
   1. Course viewer: lessons, key points, links, mini project, progress ticks.
      Content comes from the backend (/api/courses/{skill}); if that is not
      deployed yet it falls back to the static file data/courses.json.
   2. Role-switch fix: switching the target role clears the old exam results. */

const COURSE_PROGRESS_KEY = "gontobbo-course-progress";
let courseProgress = {};
try { courseProgress = JSON.parse(localStorage.getItem(COURSE_PROGRESS_KEY) || "{}") || {}; } catch (e) { courseProgress = {}; }
const courseCache = {};
let courseStatic = null;

function saveCourseProgress() { try { localStorage.setItem(COURSE_PROGRESS_KEY, JSON.stringify(courseProgress)); } catch (e) {} }

function courseModal() {
  let m = document.getElementById("courseModal");
  if (!m) {
    m = document.createElement("div");
    m.id = "courseModal";
    m.className = "fixed inset-0 z-50 hidden items-center justify-center bg-black/50 p-4";
    m.innerHTML = '<div class="bg-white rounded-2xl max-w-2xl w-full max-h-[85vh] overflow-y-auto p-6 space-y-4" id="courseBody"></div>';
    m.addEventListener("click", e => { if (e.target === m) closeCourse(); });
    document.body.appendChild(m);
  }
  return m;
}
function closeCourse() { const m = document.getElementById("courseModal"); if (m) { m.classList.add("hidden"); m.classList.remove("flex"); } }

async function loadCourseData(skill) {
  if (courseCache[skill]) return courseCache[skill];
  try {
    const d = await apiGet("/api/courses/" + encodeURIComponent(skill));
    if (d && d.course) return (courseCache[skill] = d.course);
  } catch (e) { /* backend has no course endpoint yet: use the static file */ }
  if (!courseStatic) {
    const res = await fetch("./data/courses.json");
    if (!res.ok) throw new Error("HTTP " + res.status);
    courseStatic = await res.json();
  }
  const key = Object.keys(courseStatic).find(k => k.toLowerCase() === String(skill).toLowerCase());
  if (!key) throw new Error("no course");
  return (courseCache[skill] = courseStatic[key]);
}

async function openCourse(skill) {
  const m = courseModal(), body = document.getElementById("courseBody");
  m.classList.remove("hidden"); m.classList.add("flex");
  body.innerHTML = '<p class="text-sm text-slate-500">Loading course…</p>';
  try {
    await loadCourseData(skill);
    renderCourse(skill);
  } catch (e) {
    console.warn("Course failed:", e);
    body.innerHTML = '<p class="text-sm text-slate-600">Course content for ' + esc(skill) + ' is coming soon.</p>' +
      '<button onclick="closeCourse()" class="px-4 py-2 rounded-xl bg-slate-100 text-sm">Close</button>';
  }
}

function courseDonePercent(skill) {
  const c = courseCache[skill]; if (!c) return 0;
  const done = c.lessons.filter(l => courseProgress[skill + "|" + l.id]).length;
  return Math.round(done * 100 / c.lessons.length);
}

function renderCourse(skill) {
  const c = courseCache[skill], body = document.getElementById("courseBody");
  const pct = courseDonePercent(skill);
  body.innerHTML = `
    <div class="flex items-start justify-between gap-3">
      <div><h3 class="text-lg font-bold text-slate-900">${esc(c.title)}</h3>
      <p class="text-xs text-slate-500">${esc(c.level)} · about ${esc(c.hours)} hours · ${c.lessons.length} lessons</p></div>
      <button onclick="closeCourse()" class="text-slate-400 hover:text-slate-700 text-xl leading-none" aria-label="Close">×</button>
    </div>
    <div>
      <div class="flex justify-between text-xs text-slate-600 mb-1"><span>Course progress</span><b>${pct}%</b></div>
      <div class="h-2.5 rounded-full bg-slate-100 overflow-hidden"><div class="h-full bg-brand-600" style="width:${pct}%"></div></div>
    </div>
    ${c.lessons.map((l, i) => {
      const id = skill + "|" + l.id, on = !!courseProgress[id];
      return `
      <div class="p-4 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
        <label class="flex items-start gap-3 cursor-pointer">
          <input type="checkbox" ${on ? "checked" : ""} data-skill="${esc(skill)}" data-lesson="${esc(l.id)}" onchange="toggleLesson(this.dataset.skill,this.dataset.lesson,this.checked)" class="mt-1 w-4 h-4 accent-brand-500" />
          <span class="text-sm font-bold ${on ? "line-through text-slate-400" : "text-slate-900"}">Lesson ${i + 1}: ${esc(l.title)} <span class="font-normal text-xs text-slate-500">· ${esc(l.minutes)} min</span></span>
        </label>
        <p class="text-xs text-slate-600">${esc(l.summary)}</p>
        <ul class="list-disc pl-5 text-xs text-slate-700 space-y-0.5">${l.points.map(p => "<li>" + esc(p) + "</li>").join("")}</ul>
        ${l.resource && /^https?:\/\//.test(l.resource.url)
          ? `<a href="${esc(l.resource.url)}" target="_blank" rel="noopener" class="text-xs text-brand-700 underline">${esc(l.resource.title)}</a>` : ""}
      </div>`;
    }).join("")}
    <div class="p-4 rounded-xl bg-brand-50 border border-brand-200 text-xs text-slate-700"><b>Mini project:</b> ${esc(c.project)}</div>`;
}

function toggleLesson(skill, lessonId, checked) {
  courseProgress[skill + "|" + lessonId] = checked;
  saveCourseProgress();
  renderCourse(skill);
}

/* ---------- Role-switch fix ---------- */
const _setRoleReset = setRole;
setRole = function (key) {
  if (key !== roleKey) {
    liveQuizResult = null; liveExam = null; liveRoadmapData = null;
    examCompare = null; realGap = null; roadmapLocked = false; gxFinal = null;
  }
  _setRoleReset(key);
};

/* ---------- Success-message fix ----------
   The exam says "roadmap is ready" before the server has answered. Once the roadmap
   request finishes, correct the message: locked -> tell the student to buy a course. */
const _loadRoadmapForMsg = loadLiveRoadmap;
loadLiveRoadmap = async function () {
  await _loadRoadmapForMsg.apply(this, arguments);
  const st = document.getElementById("liveQuizStatus");
  if (!st || !/^Done\./.test(st.textContent)) return;
  const saved = /Results saved to your profile ✓/.test(st.textContent) ? " Results saved to your profile ✓" : "";
  if (roadmapLocked) {
    st.textContent = "Done. Go to Step 4 and buy a course to unlock your roadmap." + saved;
  } else if (!liveRoadmapData) {
    st.textContent = "Done, but the roadmap could not be loaded. Please open Step 4 and try again." + saved;
  } else {
    st.textContent = "Done. Your roadmap is ready in Step 4." + saved;
  }
};
