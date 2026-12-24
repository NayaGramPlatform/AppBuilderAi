package com.example.data.templates

/**
 * Additional ready-made responsive HTML/CSS/JS templates introduced in Phase 03
 * so Nova Builder ships all 11 required starter apps.
 */
object TemplateCatalogExtra {

    val phase03Templates: List<AppTemplate> = listOf(
        AppTemplate(
            id = "business_website",
            title = "Business Website",
            category = "Business",
            description = "Company landing page with services grid, client stats, and working contact form.",
            iconLabel = "BW",
            themeColorHex = "#1D4ED8",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Apex Digital</title>
</head>
<body>
  <header class="nav">
    <strong>Apex Digital</strong>
    <a href="#contact" class="cta-sm">Contact</a>
  </header>
  <main class="wrap">
    <section class="hero">
      <span class="tag">Trusted Partner</span>
      <h1>Modern Solutions for Growing Brands</h1>
      <p>Strategy, mobile engineering, and design crafted to ship fast.</p>
    </section>
    <section class="services">
      <article class="card"><h3>Brand Design</h3><p>Clean identities built for web and mobile.</p></article>
      <article class="card"><h3>App Engineering</h3><p>Fast, responsive digital products.</p></article>
      <article class="card"><h3>Growth Analytics</h3><p>Clear metrics that drive action.</p></article>
    </section>
    <section class="card" id="contact">
      <h2>Send a Message</h2>
      <form id="contactForm" class="form">
        <input id="cName" type="text" placeholder="Your name" required />
        <input id="cEmail" type="email" placeholder="Work email" required />
        <button type="submit">Request Consultation</button>
      </form>
      <p id="cMsg" class="msg"></p>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; background: #F4F7FC; color: #0F172A; }
.nav { display: flex; justify-content: space-between; align-items: center; padding: 14px 18px; background: #0F287A; color: #fff; }
.cta-sm { background: #06B6D4; color: #083344; text-decoration: none; font-weight: 700; padding: 7px 12px; border-radius: 999px; font-size: 13px; }
.wrap { max-width: 720px; margin: 0 auto; padding: 16px; display: grid; gap: 14px; }
.hero { background: linear-gradient(135deg, #1D4ED8, #0891B2); color: #fff; padding: 24px; border-radius: 20px; }
.tag { display: inline-block; background: rgba(255,255,255,0.2); padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; margin-bottom: 10px; }
.hero h1 { font-size: 24px; margin-bottom: 8px; }
.hero p { opacity: 0.92; font-size: 14px; }
.services { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 10px; }
.card { background: #fff; padding: 16px; border-radius: 16px; box-shadow: 0 6px 18px rgba(15,40,122,0.08); }
.card h3 { font-size: 16px; color: #0F287A; margin-bottom: 4px; }
.card p { font-size: 13px; color: #475569; }
.form { display: grid; gap: 10px; margin-top: 10px; }
.form input { padding: 12px; border-radius: 12px; border: 1px solid #CBD5E1; font-size: 14px; }
.form button { background: #1D4ED8; color: #fff; border: none; border-radius: 12px; padding: 12px; font-weight: 700; }
.msg { margin-top: 8px; font-size: 13px; color: #059669; font-weight: 600; }
            """.trimIndent(),
            jsCode = """
document.getElementById("contactForm").addEventListener("submit", (e) => {
  e.preventDefault();
  const name = document.getElementById("cName").value.trim();
  document.getElementById("cMsg").textContent = "Thank you, " + name + "! We received your inquiry.";
  e.target.reset();
});
            """.trimIndent()
        ),
        AppTemplate(
            id = "portfolio_website",
            title = "Portfolio Website",
            category = "Portfolio",
            description = "Personal developer portfolio with profile banner, skills chips, and filterable projects.",
            iconLabel = "PW",
            themeColorHex = "#7C3AED",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>My Portfolio</title>
</head>
<body>
  <main class="wrap">
    <section class="profile">
      <div class="avatar">AR</div>
      <h1>Amina Rahman</h1>
      <p>Mobile & Web UI Developer</p>
      <div class="chips"><span>HTML5</span><span>CSS3</span><span>JavaScript</span><span>Android</span></div>
    </section>
    <div class="filters">
      <button class="fbtn active" data-f="all">All</button>
      <button class="fbtn" data-f="web">Web</button>
      <button class="fbtn" data-f="app">Mobile</button>
    </div>
    <section class="grid" id="workGrid"></section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; background: #F5F3FF; color: #1E1B4B; padding: 16px; }
.wrap { max-width: 720px; margin: 0 auto; display: grid; gap: 14px; }
.profile { background: #fff; border-radius: 20px; padding: 22px; text-align: center; box-shadow: 0 8px 24px rgba(124,58,237,0.1); }
.avatar { width: 64px; height: 64px; border-radius: 999px; background: linear-gradient(135deg, #1D4ED8, #7C3AED); color: #fff; display: grid; place-items: center; font-weight: 800; font-size: 22px; margin: 0 auto 10px; }
.profile p { color: #475569; font-size: 14px; margin-top: 4px; }
.chips { display: flex; flex-wrap: wrap; gap: 6px; justify-content: center; margin-top: 12px; }
.chips span { background: #EDE9FE; color: #5B21B6; font-size: 12px; font-weight: 600; padding: 4px 10px; border-radius: 999px; }
.filters { display: flex; gap: 8px; }
.fbtn { flex: 1; padding: 10px; border: 1px solid #DDD6FE; background: #fff; border-radius: 12px; font-weight: 600; color: #4C1D95; }
.fbtn.active { background: #7C3AED; color: #fff; border-color: #7C3AED; }
.grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 10px; }
.work { background: #fff; padding: 16px; border-radius: 16px; box-shadow: 0 4px 14px rgba(15,23,42,0.06); }
.work small { color: #7C3AED; font-weight: 700; text-transform: uppercase; font-size: 11px; }
            """.trimIndent(),
            jsCode = """
const works = [
  { title: "ShopFlow UI", kind: "app", desc: "Fast mobile storefront layout." },
  { title: "Studio Docs", kind: "web", desc: "Clean documentation portal." },
  { title: "HabitPulse", kind: "app", desc: "Daily streak tracker screen." }
];
function renderWorks(filter) {
  const list = filter === "all" ? works : works.filter(w => w.kind === filter);
  document.getElementById("workGrid").innerHTML = list.map(w =>
    '<article class="work"><small>' + w.kind + '</small><h3>' + w.title + '</h3><p>' + w.desc + '</p></article>'
  ).join("");
}
document.querySelectorAll(".fbtn").forEach(btn => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".fbtn").forEach(b => b.classList.remove("active"));
    btn.classList.add("active");
    renderWorks(btn.dataset.f);
  });
});
renderWorks("all");
            """.trimIndent()
        ),
        AppTemplate(
            id = "educational_app",
            title = "Educational App",
            category = "Education",
            description = "Course module browser with lesson progress bar and mark-complete toggles.",
            iconLabel = "ED",
            themeColorHex = "#0891B2",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>LearnHub</title>
</head>
<body>
  <main class="wrap">
    <section class="banner">
      <p>Web Engineering Track</p>
      <h1>LearnHub Courses</h1>
      <div class="progress-track"><div class="progress-fill" id="pFill"></div></div>
      <small id="pText">0% complete</small>
    </section>
    <section id="lessons" class="list"></section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; background: #ECFEFF; color: #083344; padding: 16px; }
.wrap { max-width: 640px; margin: 0 auto; display: grid; gap: 14px; }
.banner { background: linear-gradient(135deg, #0891B2, #1D4ED8); color: #fff; border-radius: 20px; padding: 20px; }
.progress-track { height: 10px; background: rgba(255,255,255,0.28); border-radius: 999px; overflow: hidden; margin: 12px 0 6px; }
.progress-fill { height: 100%; width: 0%; background: #34D399; transition: width 0.25s ease; }
.list { display: grid; gap: 10px; }
.lesson { background: #fff; padding: 14px 16px; border-radius: 16px; display: flex; justify-content: space-between; align-items: center; gap: 10px; box-shadow: 0 4px 14px rgba(8,145,178,0.08); }
.lesson button { background: #0891B2; color: #fff; border: none; border-radius: 10px; padding: 8px 12px; font-weight: 600; }
.lesson button.done { background: #10B981; }
            """.trimIndent(),
            jsCode = """
const lessons = [
  { id: 1, title: "1. HTML5 Semantic Layout", mins: "8 min", done: true },
  { id: 2, title: "2. CSS Flexbox & Grid", mins: "12 min", done: false },
  { id: 3, title: "3. Interactive JavaScript", mins: "15 min", done: false },
  { id: 4, title: "4. Android WebView Export", mins: "6 min", done: false }
];
function renderLessons() {
  const el = document.getElementById("lessons");
  el.innerHTML = lessons.map(l =>
    '<div class="lesson"><div><strong>' + l.title + '</strong><br><small>' + l.mins + '</small></div>' +
    '<button class="' + (l.done ? 'done' : '') + '" data-id="' + l.id + '">' + (l.done ? 'Completed' : 'Complete') + '</button></div>'
  ).join("");
  const doneCount = lessons.filter(l => l.done).length;
  const pct = Math.round((doneCount / lessons.length) * 100);
  document.getElementById("pFill").style.width = pct + "%";
  document.getElementById("pText").textContent = pct + "% complete (" + doneCount + "/" + lessons.length + ")";
  el.querySelectorAll("button").forEach(b => b.addEventListener("click", () => {
    const item = lessons.find(x => x.id === Number(b.dataset.id));
    if (item) item.done = !item.done;
    renderLessons();
  }));
}
renderLessons();
            """.trimIndent()
        ),
        AppTemplate(
            id = "islamic_learning_app",
            title = "Islamic Learning App",
            category = "Islamic",
            description = "Clean Dua cards, daily reminder banner, and working digital Tasbih counter.",
            iconLabel = "IL",
            themeColorHex = "#059669",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Noor Learning</title>
</head>
<body>
  <main class="wrap">
    <section class="hero">
      <p class="eyebrow">Bismillah</p>
      <h1>Noor Daily Companion</h1>
      <p>Learn daily duas, track dhikr, and build peaceful habits.</p>
    </section>
    <section class="tasbih">
      <h2>Digital Tasbih</h2>
      <div class="phrase" id="dhikrName">SubhanAllah</div>
      <div class="count" id="dhikrCount">0</div>
      <div class="row">
        <button id="tapDhikr">Count +1</button>
        <button id="nextDhikr" class="ghost">Switch</button>
        <button id="resetDhikr" class="ghost">Reset</button>
      </div>
    </section>
    <section class="card">
      <h3>Daily Dua for Knowledge</h3>
      <p class="arabic">رَبِّ زِدْنِي عِلْمًا</p>
      <p class="meaning">"My Lord, increase me in knowledge." (Surah Taha 20:114)</p>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; background: #ECFDF5; color: #064E3B; padding: 16px; }
.wrap { max-width: 580px; margin: 0 auto; display: grid; gap: 14px; }
.hero { background: linear-gradient(135deg, #065F46, #059669); color: #fff; padding: 22px; border-radius: 20px; text-align: center; }
.eyebrow { font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #A7F3D0; margin-bottom: 4px; }
.tasbih, .card { background: #fff; border-radius: 18px; padding: 18px; text-align: center; box-shadow: 0 6px 20px rgba(5,150,105,0.1); }
.phrase { color: #047857; font-weight: 700; margin-top: 6px; }
.count { font-size: 46px; font-weight: 800; color: #065F46; margin: 8px 0; }
.row { display: flex; gap: 8px; }
.row button { flex: 1; padding: 12px; border-radius: 12px; border: none; background: #059669; color: #fff; font-weight: 700; }
.row button.ghost { background: #D1FAE5; color: #065F46; }
.arabic { font-size: 24px; margin: 12px 0 8px; color: #065F46; direction: rtl; }
.meaning { font-size: 14px; color: #475569; }
            """.trimIndent(),
            jsCode = """
const phrases = ["SubhanAllah", "Alhamdulillah", "Allahu Akbar"];
let pIdx = 0;
let count = 0;
function update() {
  document.getElementById("dhikrName").textContent = phrases[pIdx];
  document.getElementById("dhikrCount").textContent = String(count);
}
document.getElementById("tapDhikr").addEventListener("click", () => { count += 1; update(); });
document.getElementById("nextDhikr").addEventListener("click", () => { pIdx = (pIdx + 1) % phrases.length; count = 0; update(); });
document.getElementById("resetDhikr").addEventListener("click", () => { count = 0; update(); });
update();
            """.trimIndent()
        ),
        AppTemplate(
            id = "news_blog_app",
            title = "News & Blog App",
            category = "News",
            description = "Editorial reader layout with category tabs, bookmark toggle, and clean cards.",
            iconLabel = "NB",
            themeColorHex = "#0F287A",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Daily Pulse</title>
</head>
<body>
  <header class="top">
    <h1>Daily Pulse</h1>
    <span id="savedBadge">Saved: 0</span>
  </header>
  <main class="wrap">
    <div class="tabs">
      <button class="tab active" data-cat="All">All</button>
      <button class="tab" data-cat="Tech">Tech</button>
      <button class="tab" data-cat="Design">Design</button>
    </div>
    <section id="articles" class="feed"></section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; background: #F4F7FC; color: #0F172A; }
.top { display: flex; justify-content: space-between; align-items: center; padding: 14px 18px; background: #0F287A; color: #fff; }
.top span { background: rgba(255,255,255,0.2); padding: 4px 10px; border-radius: 999px; font-size: 12px; }
.wrap { max-width: 680px; margin: 0 auto; padding: 16px; display: grid; gap: 12px; }
.tabs { display: flex; gap: 8px; }
.tab { padding: 8px 14px; border-radius: 999px; border: 1px solid #CBD5E1; background: #fff; font-weight: 600; }
.tab.active { background: #1D4ED8; color: #fff; border-color: #1D4ED8; }
.feed { display: grid; gap: 10px; }
.post { background: #fff; border-radius: 16px; padding: 16px; box-shadow: 0 4px 16px rgba(15,23,42,0.06); display: grid; gap: 6px; }
.post-head { display: flex; justify-content: space-between; align-items: center; }
.cat { color: #0891B2; font-size: 11px; font-weight: 700; text-transform: uppercase; }
.bm { border: none; background: #E2E8F0; padding: 5px 10px; border-radius: 999px; font-size: 12px; font-weight: 600; }
.bm.saved { background: #10B981; color: #fff; }
            """.trimIndent(),
            jsCode = """
const articles = [
  { id: 1, cat: "Tech", title: "Building Fast Hybrid Android Apps", body: "Modern WebView tooling makes mobile publishing simple." },
  { id: 2, cat: "Design", title: "Spacing Rules for Clean UI", body: "Use generous padding and consistent 8dp rhythm." },
  { id: 3, cat: "Tech", title: "Offline-First Web Patterns", body: "Keep templates lightweight so apps open instantaneously." }
];
const saved = new Set();
let activeCat = "All";
function render() {
  const list = activeCat === "All" ? articles : articles.filter(a => a.cat === activeCat);
  document.getElementById("articles").innerHTML = list.map(a =>
    '<article class="post"><div class="post-head"><span class="cat">' + a.cat + '</span>' +
    '<button class="bm ' + (saved.has(a.id) ? 'saved' : '') + '" data-id="' + a.id + '">' + (saved.has(a.id) ? 'Saved' : 'Save') + '</button></div>' +
    '<h2>' + a.title + '</h2><p>' + a.body + '</p></article>'
  ).join("");
  document.getElementById("savedBadge").textContent = "Saved: " + saved.size;
  document.querySelectorAll(".bm").forEach(b => b.addEventListener("click", () => {
    const id = Number(b.dataset.id);
    if (saved.has(id)) saved.delete(id); else saved.add(id);
    render();
  }));
}
document.querySelectorAll(".tab").forEach(t => t.addEventListener("click", () => {
  document.querySelectorAll(".tab").forEach(x => x.classList.remove("active"));
  t.classList.add("active");
  activeCat = t.dataset.cat;
  render();
}));
render();
            """.trimIndent()
        ),
        AppTemplate(
            id = "calculator_app",
            title = "Calculator App",
            category = "Utility",
            description = "Responsive mobile calculator with clean keypad and safe arithmetic evaluation.",
            iconLabel = "CA",
            themeColorHex = "#2563EB",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Nova Calculator</title>
</head>
<body>
  <main class="calc">
    <div class="screen" id="display">0</div>
    <div class="keys" id="keypad"></div>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; min-height: 100vh; display: grid; place-items: center; background: #0F172A; padding: 16px; }
.calc { width: min(100%, 340px); background: #1E293B; border-radius: 24px; padding: 18px; box-shadow: 0 18px 40px rgba(0,0,0,0.4); }
.screen { background: #0F172A; color: #F8FAFC; font-size: 36px; font-weight: 700; text-align: right; padding: 18px 14px; border-radius: 16px; margin-bottom: 14px; overflow-x: auto; }
.keys { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.key { padding: 16px 0; border: none; border-radius: 14px; font-size: 18px; font-weight: 700; background: #334155; color: #F8FAFC; }
.key.op { background: #1D4ED8; }
.key.eq { background: #10B981; grid-column: span 2; }
.key.clr { background: #DC2626; }
            """.trimIndent(),
            jsCode = """
const buttons = [
  "C", "⌫", "%", "/",
  "7", "8", "9", "*",
  "4", "5", "6", "-",
  "1", "2", "3", "+",
  "0", ".", "="
];
let expr = "";
const display = document.getElementById("display");
const keypad = document.getElementById("keypad");

function safeCompute(raw) {
  const tokens = raw.match(/(\d+(?:\.\d+)?|[+\-*/])/g);
  if (!tokens || tokens.length === 0) return "0";
  let result = Number(tokens[0]);
  if (!Number.isFinite(result)) return "Error";
  for (let i = 1; i < tokens.length - 1; i += 2) {
    const op = tokens[i];
    const next = Number(tokens[i + 1]);
    if (!Number.isFinite(next)) continue;
    if (op === "+") result += next;
    if (op === "-") result -= next;
    if (op === "*") result *= next;
    if (op === "/") result = next === 0 ? NaN : result / next;
  }
  return Number.isFinite(result) ? String(Number(result.toFixed(6))) : "Error";
}

function handleKey(k) {
  if (k === "C") { expr = ""; }
  else if (k === "⌫") { expr = expr.slice(0, -1); }
  else if (k === "%") {
    const n = Number(expr);
    expr = Number.isFinite(n) ? String(n / 100) : expr;
  } else if (k === "=") {
    expr = safeCompute(expr);
  } else {
    expr += k;
  }
  display.textContent = expr || "0";
}

keypad.innerHTML = buttons.map(k => {
  const cls = k === "C" ? "clr" : k === "=" ? "eq" : ("/*-+%".includes(k) ? "op" : "");
  return '<button class="key ' + cls + '" data-k="' + k + '">' + k + '</button>';
}).join("");
keypad.querySelectorAll(".key").forEach(b => b.addEventListener("click", () => handleKey(b.dataset.k)));
            """.trimIndent()
        ),
        AppTemplate(
            id = "notes_app",
            title = "Notes App",
            category = "Productivity",
            description = "Quick note-taking app with search filter, color cards, and delete actions.",
            iconLabel = "NT",
            themeColorHex = "#0D9488",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Quick Notes</title>
</head>
<body>
  <main class="wrap">
    <h1>Quick Notes</h1>
    <form id="noteForm" class="box">
      <input id="nTitle" placeholder="Note title" required />
      <textarea id="nBody" rows="2" placeholder="Write your note..."></textarea>
      <button type="submit">Save Note</button>
    </form>
    <input id="nSearch" class="search" placeholder="Search notes..." />
    <section id="notesGrid" class="grid"></section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; background: #F0FDFA; color: #134E4A; padding: 16px; }
.wrap { max-width: 640px; margin: 0 auto; display: grid; gap: 12px; }
.box { background: #fff; padding: 14px; border-radius: 16px; display: grid; gap: 8px; box-shadow: 0 6px 18px rgba(13,148,136,0.1); }
input, textarea { width: 100%; padding: 10px 12px; border: 1px solid #99F6E4; border-radius: 12px; font-family: inherit; }
.search { background: #fff; }
.box button { background: #0D9488; color: #fff; border: none; border-radius: 12px; padding: 11px; font-weight: 700; }
.grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 10px; }
.note { background: #fff; padding: 14px; border-radius: 14px; border-left: 4px solid #0D9488; display: grid; gap: 6px; }
.note button { justify-self: end; border: none; background: #FEE2E2; color: #B91C1C; padding: 4px 10px; border-radius: 8px; font-size: 12px; font-weight: 600; }
            """.trimIndent(),
            jsCode = """
const notes = [
  { id: 1, title: "App Launch Plan", body: "Test APK build on Android phone." },
  { id: 2, title: "UI Ideas", body: "Add dark mode toggle and icons." }
];
let query = "";
function render() {
  const list = notes.filter(n => (n.title + " " + n.body).toLowerCase().includes(query));
  document.getElementById("notesGrid").innerHTML = list.map(n =>
    '<article class="note"><h3>' + n.title + '</h3><p>' + n.body + '</p><button data-del="' + n.id + '">Delete</button></article>'
  ).join("");
  document.querySelectorAll("[data-del]").forEach(b => b.addEventListener("click", () => {
    const idx = notes.findIndex(x => x.id === Number(b.dataset.del));
    if (idx >= 0) notes.splice(idx, 1);
    render();
  }));
}
document.getElementById("noteForm").addEventListener("submit", (e) => {
  e.preventDefault();
  notes.unshift({
    id: Date.now(),
    title: document.getElementById("nTitle").value.trim(),
    body: document.getElementById("nBody").value.trim()
  });
  e.target.reset();
  render();
});
document.getElementById("nSearch").addEventListener("input", (e) => {
  query = e.target.value.toLowerCase();
  render();
});
render();
            """.trimIndent()
        ),
        AppTemplate(
            id = "quiz_app",
            title = "Quiz App",
            category = "Education",
            description = "Multiple-choice quiz engine with score tracking, progress indicator, and replay.",
            iconLabel = "QZ",
            themeColorHex = "#7C3AED",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Quick Quiz</title>
</head>
<body>
  <main class="card">
    <div class="meta"><span id="qStep">Question 1/3</span><span id="qScore">Score: 0</span></div>
    <h1 id="qText">Loading...</h1>
    <div id="qOptions" class="opts"></div>
    <button id="restartBtn" hidden>Play Again</button>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; min-height: 100vh; display: grid; place-items: center; background: linear-gradient(135deg, #1D4ED8, #7C3AED); padding: 16px; }
.card { width: min(100%, 440px); background: #fff; border-radius: 22px; padding: 22px; display: grid; gap: 14px; box-shadow: 0 18px 36px rgba(0,0,0,0.2); }
.meta { display: flex; justify-content: space-between; font-size: 13px; font-weight: 700; color: #7C3AED; }
h1 { font-size: 20px; color: #0F172A; }
.opts { display: grid; gap: 8px; }
.opt { text-align: left; padding: 12px 14px; border-radius: 12px; border: 1px solid #CBD5E1; background: #F8FAFC; font-weight: 600; }
.opt.ok { background: #D1FAE5; border-color: #10B981; color: #065F46; }
.opt.no { background: #FEE2E2; border-color: #DC2626; color: #991B1B; }
#restartBtn { background: #1D4ED8; color: #fff; border: none; border-radius: 12px; padding: 12px; font-weight: 700; }
            """.trimIndent(),
            jsCode = """
const questions = [
  { q: "Which language styles web pages?", opts: ["HTML", "CSS", "SQL"], ans: 1 },
  { q: "What tag adds a clickable button?", opts: ["<btn>", "<button>", "<tap>"], ans: 1 },
  { q: "Which file holds Android app config?", opts: ["AndroidManifest.xml", "index.css", "readme.txt"], ans: 0 }
];
let idx = 0;
let score = 0;
function renderQ() {
  const qStep = document.getElementById("qStep");
  const qScore = document.getElementById("qScore");
  const qText = document.getElementById("qText");
  const qOpts = document.getElementById("qOptions");
  const restart = document.getElementById("restartBtn");
  qScore.textContent = "Score: " + score;
  if (idx >= questions.length) {
    qStep.textContent = "Finished";
    qText.textContent = "You scored " + score + " out of " + questions.length + "!";
    qOpts.innerHTML = "";
    restart.hidden = false;
    return;
  }
  restart.hidden = true;
  const item = questions[idx];
  qStep.textContent = "Question " + (idx + 1) + "/" + questions.length;
  qText.textContent = item.q;
  qOpts.innerHTML = item.opts.map((o, i) => '<button class="opt" data-i="' + i + '">' + o + '</button>').join("");
  qOpts.querySelectorAll(".opt").forEach(btn => btn.addEventListener("click", () => {
    const pick = Number(btn.dataset.i);
    if (pick === item.ans) { score += 1; btn.classList.add("ok"); } else { btn.classList.add("no"); }
    setTimeout(() => { idx += 1; renderQ(); }, 450);
  }));
}
document.getElementById("restartBtn").addEventListener("click", () => { idx = 0; score = 0; renderQ(); });
renderQ();
            """.trimIndent()
        )
    )
}
