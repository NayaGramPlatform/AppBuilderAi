package com.example.data.templates

/**
 * Six polished, responsive, Bengali-friendly Islamic app templates
 * with safe try/catch localStorage persistence and zero external dependencies.
 */
object TemplateCatalogIslamic {

    val templates: List<AppTemplate> = listOf(
        AppTemplate(
            id = "ajker_namaz_tracker",
            title = "আজকের নামাজ ট্র্যাকার",
            category = "Islamic",
            description = "৫ ওয়াক্ত নামাজ ট্র্যাকার, বাংলা তারিখ, অটো-সেভ ও নামাজ-পরবর্তী তাসবিহ (৩৩-৩৩-৩৪)।",
            iconLabel = "নম",
            themeColorHex = "#0F2A5C",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="bn">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>আজকের নামাজ</title>
</head>
<body>
  <main class="wrap">
    <div class="sun">🌅</div>
    <h1>আজকের নামাজ</h1>
    <p class="sub">এক ওয়াক্তও যেন ছুটে না যায় ইনশাআল্লাহ</p>
    <div class="date-pill" id="todayDate">আজ</div>

    <section class="card">
      <p id="score">০/৫ ওয়াক্ত শেষ</p>
      <div class="bar"><div class="fill" id="fill"></div></div>
      <div id="prayerList"></div>
      <p id="msg">ফজর দিয়ে শুরু করি</p>
      <button class="reset" type="button" id="resetPrayersBtn">নতুন দিন শুরু</button>
    </section>

    <section class="card">
      <h2 class="tasbih-title">📿 নামাজ-পরবর্তী তাসবিহ</h2>
      <div class="dhikr-name" id="dhikrName">সুবহানাল্লাহ</div>
      <div class="dhikr-count" id="dhikrCount">০ / ৩৩</div>
      <div class="tasbih-actions">
        <button class="btn-tap" type="button" id="tasbihTapBtn">জিকির +১</button>
        <button class="btn-sec" type="button" id="tasbihNextBtn">পরেরটি</button>
        <button class="btn-sec" type="button" id="tasbihResetBtn">রিসেট</button>
      </div>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; -webkit-tap-highlight-color: transparent; margin: 0; padding: 0; }
body { font-family: sans-serif; background: linear-gradient(180deg, #0f2a5c 0%, #1d4ed8 42%, #f59e0b 100%); min-height: 100vh; padding: 20px 14px 32px; color: #0f2a5c; }
.wrap { max-width: 440px; margin: 0 auto; }
.sun { text-align: center; font-size: 50px; }
h1 { text-align: center; color: #fff; font-size: 28px; margin: 4px 0; }
.sub { text-align: center; color: #ffe9c2; font-size: 14px; }
.date-pill { display: table; margin: 10px auto 14px; padding: 6px 14px; border-radius: 999px; background: rgba(255,255,255,0.2); color: #fff; font-size: 13px; font-weight: 700; }
.card { background: rgba(255,255,255,0.97); border-radius: 22px; padding: 18px; margin-bottom: 14px; box-shadow: 0 10px 26px rgba(0,0,0,0.2); }
#score { text-align: center; font-size: 18px; font-weight: 700; color: #0f2a5c; }
.bar { background: #e5e7eb; height: 14px; border-radius: 999px; overflow: hidden; margin: 8px 0 12px; }
.fill { background: linear-gradient(90deg, #2563eb, #16a34a); height: 100%; width: 0%; transition: width 0.35s ease; }
.row { display: flex; align-items: center; gap: 12px; width: 100%; text-align: left; background: #f3f7ff; border: 2px solid #dbeafe; border-radius: 16px; padding: 14px; margin: 8px 0; cursor: pointer; }
.icon { font-size: 26px; }
.name { flex: 1; font-size: 18px; font-weight: 700; color: #0f2a5c; }
.time { display: block; color: #64748b; font-size: 13px; font-weight: 400; margin-top: 2px; }
.tick { width: 32px; height: 32px; border-radius: 50%; border: 3px solid #cbd5e1; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 18px; flex-shrink: 0; }
.done { background: #dcfce7; border-color: #86efac; }
.done .tick { background: #16a34a; border-color: #16a34a; }
.done .name { color: #14532d; }
#msg { text-align: center; font-size: 15px; font-weight: 700; color: #b45309; margin: 12px 0 8px; }
.reset { display: block; margin: 0 auto; background: #0f2a5c; color: #fff; border: 0; padding: 11px 22px; border-radius: 999px; font-size: 14px; font-weight: 700; cursor: pointer; }
.tasbih-title { text-align: center; font-size: 16px; margin-bottom: 6px; }
.dhikr-name { text-align: center; font-size: 20px; font-weight: 700; color: #1d4ed8; }
.dhikr-count { text-align: center; font-size: 36px; font-weight: 700; margin: 6px 0 12px; }
.tasbih-actions { display: flex; gap: 8px; }
.btn-tap { flex: 2; background: linear-gradient(90deg, #0f2a5c, #2563eb); color: #fff; border: 0; padding: 13px; border-radius: 14px; font-size: 15px; font-weight: 700; cursor: pointer; }
.btn-sec { flex: 1; background: #e2e8f0; color: #0f2a5c; border: 0; padding: 13px 8px; border-radius: 14px; font-size: 14px; font-weight: 700; cursor: pointer; }
            """.trimIndent(),
            jsCode = """
const prayers = [
  { icon: "🌄", name: "ফজর", time: "ভোরে, সূর্য ওঠার আগে" },
  { icon: "☀️", name: "যোহর", time: "দুপুরে" },
  { icon: "🌤️", name: "আসর", time: "বিকালে" },
  { icon: "🌇", name: "মাগরিব", time: "সূর্য ডুবলেই" },
  { icon: "🌙", name: "এশা", time: "রাতে" }
];
const dhikrList = [
  { text: "সুবহানাল্লাহ", target: 33 },
  { text: "আলহামদুলিল্লাহ", target: 33 },
  { text: "আল্লাহু আকবার", target: 34 }
];
const bn = n => String(n).replace(/\d/g, d => "০১২৩৪৫৬৭৮৯"[d]);
const dNow = new Date();
const key = "ajker_namaz_" + dNow.getFullYear() + "-" + (dNow.getMonth() + 1) + "-" + dNow.getDate();
function loadDone() {
  try {
    const arr = JSON.parse(localStorage.getItem(key) || "null");
    if (Array.isArray(arr) && arr.length === 5) return arr.map(Boolean);
  } catch (e) {}
  return [false, false, false, false, false];
}
function saveDone() {
  try { localStorage.setItem(key, JSON.stringify(done)); } catch (e) {}
}
let done = loadDone();
let dIdx = 0, dCount = 0;
const dateEl = document.getElementById("todayDate");
if (dateEl) {
  try { dateEl.textContent = "আজ • " + dNow.toLocaleDateString("bn-BD", { day: "numeric", month: "long", year: "numeric" }); } catch (e) {}
}
function drawPrayers() {
  const box = document.getElementById("prayerList");
  if (!box) return;
  box.innerHTML = "";
  prayers.forEach((p, i) => {
    const b = document.createElement("button");
    b.type = "button";
    b.className = "row" + (done[i] ? " done" : "");
    b.innerHTML = "<span class='icon'>" + p.icon + "</span><span class='name'>" + p.name + "<span class='time'>" + p.time + "</span></span><span class='tick'>" + (done[i] ? "✓" : "") + "</span>";
    b.onclick = () => { done[i] = !done[i]; saveDone(); if (navigator.vibrate) navigator.vibrate(20); drawPrayers(); };
    box.appendChild(b);
  });
  const n = done.filter(Boolean).length;
  document.getElementById("score").textContent = bn(n) + "/৫ ওয়াক্ত শেষ";
  document.getElementById("fill").style.width = (n / 5 * 100) + "%";
  document.getElementById("msg").textContent =
    n === 5 ? "আলহামদুলিল্লাহ! আজকের সব নামাজ শেষ 🤲" :
    n === 0 ? "ফজর দিয়ে শুরু করি" :
    "মাশাআল্লাহ! আর " + bn(5 - n) + " ওয়াক্ত বাকি";
}
function drawTasbih() {
  const item = dhikrList[dIdx];
  document.getElementById("dhikrName").textContent = item.text;
  document.getElementById("dhikrCount").textContent = bn(dCount) + " / " + bn(item.target) + (dCount >= item.target ? " ✓" : "");
}
document.getElementById("resetPrayersBtn")?.addEventListener("click", () => { done = [false, false, false, false, false]; saveDone(); drawPrayers(); });
document.getElementById("tasbihTapBtn")?.addEventListener("click", () => {
  const item = dhikrList[dIdx];
  if (dCount < item.target) { dCount++; } else { dIdx = (dIdx + 1) % dhikrList.length; dCount = 0; }
  if (navigator.vibrate) navigator.vibrate(15);
  drawTasbih();
});
document.getElementById("tasbihNextBtn")?.addEventListener("click", () => { dIdx = (dIdx + 1) % dhikrList.length; dCount = 0; drawTasbih(); });
document.getElementById("tasbihResetBtn")?.addEventListener("click", () => { dCount = 0; drawTasbih(); });
drawPrayers();
drawTasbih();
            """.trimIndent()
        ),
        AppTemplate(
            id = "zakat_calculator_bn",
            title = "যাকাত ক্যালকুলেটর",
            category = "Islamic",
            description = "নগদ টাকা, স্বর্ণ-রূপা, বিনিয়োগ ও ঋণ বাদ দিয়ে সহজ ২.৫% যাকাত হিসাব করুন।",
            iconLabel = "যক",
            themeColorHex = "#047857",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="bn">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>যাকাত ক্যালকুলেটর</title>
</head>
<body>
  <main class="wrap">
    <section class="hero">
      <div class="emoji">🪙</div>
      <h1>যাকাত ক্যালকুলেটর</h1>
      <p>সহজ ও পরিষ্কার ২.৫% যাকাত হিসাব</p>
    </section>

    <section class="card">
      <label>নগদ ও ব্যাংক ব্যালেন্স (৳)</label>
      <input id="cash" type="number" inputmode="decimal" placeholder="0" />
      <label>স্বর্ণ ও রূপার মূল্য (৳)</label>
      <input id="gold" type="number" inputmode="decimal" placeholder="0" />
      <label>ব্যবসা ও বিনিয়োগ (৳)</label>
      <input id="biz" type="number" inputmode="decimal" placeholder="0" />
      <label>বাদ যাবে: বর্তমান ঋণ (৳)</label>
      <input id="debt" type="number" inputmode="decimal" placeholder="0" />
      <label>নিসাব পরিমাণ (৳, রূপার হিসাবে আনুমানিক)</label>
      <input id="nisab" type="number" inputmode="decimal" value="120000" />
      <button id="calcBtn" type="button">হিসাব করুন</button>
    </section>

    <section class="result" id="resultBox">
      <div class="label">যাকাতযোগ্য নিট সম্পদ</div>
      <div class="big" id="netVal">৳ ০</div>
      <div class="label">মোট প্রদেয় যাকাত (২.৫%)</div>
      <div class="zakat" id="zakatVal">৳ ০</div>
      <p class="note" id="noteText">আপনার সম্পদের পরিমাণ লিখে হিসাব করুন বাটনে ট্যাপ করুন।</p>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: sans-serif; background: #ecfdf5; color: #064e3b; padding: 16px 14px 32px; }
.wrap { max-width: 440px; margin: 0 auto; display: grid; gap: 14px; }
.hero { background: linear-gradient(135deg, #065f46, #0d9488); color: #fff; padding: 22px 18px; border-radius: 22px; text-align: center; }
.emoji { font-size: 40px; margin-bottom: 4px; }
.hero h1 { font-size: 25px; margin-bottom: 4px; }
.hero p { font-size: 14px; opacity: 0.92; }
.card, .result { background: #fff; border-radius: 20px; padding: 18px; box-shadow: 0 8px 20px rgba(6,95,70,0.1); }
label { display: block; font-size: 13px; font-weight: 700; margin: 10px 0 5px; color: #065f46; }
input { width: 100%; padding: 12px; border-radius: 12px; border: 1.5px solid #a7f3d0; font-size: 16px; outline: none; background: #f8fafc; color: #0f172a; }
input:focus { border-color: #059669; background: #fff; }
button { width: 100%; margin-top: 16px; padding: 14px; border: 0; border-radius: 14px; background: #059669; color: #fff; font-size: 16px; font-weight: 700; cursor: pointer; }
.result { text-align: center; border: 2px solid #6ee7b7; }
.label { font-size: 13px; color: #475569; margin-top: 8px; }
.big { font-size: 22px; font-weight: 700; color: #0f172a; }
.zakat { font-size: 34px; font-weight: 800; color: #059669; margin: 4px 0 8px; }
.note { font-size: 13px; color: #334155; background: #d1fae5; padding: 10px 12px; border-radius: 12px; }
            """.trimIndent(),
            jsCode = """
const bn = n => String(n).replace(/\d/g, d => "০১২৩৪৫৬৭৮৯"[d]);
const val = id => Math.max(0, Number(document.getElementById(id)?.value) || 0);
function calculate() {
  const net = Math.max(0, (val("cash") + val("gold") + val("biz")) - val("debt"));
  const nisab = val("nisab");
  const eligible = net >= nisab && nisab > 0;
  const zakat = eligible ? Math.round(net * 0.025) : 0;
  document.getElementById("netVal").textContent = "৳ " + bn(Math.round(net));
  document.getElementById("zakatVal").textContent = "৳ " + bn(zakat);
  document.getElementById("noteText").textContent = eligible
    ? "মাশাআল্লাহ! আপনার সম্পদ নিসাব অতিক্রম করেছে। এক বছর পূর্ণ হলে উপরের যাকাত আদায় ফরজ।"
    : "আপনার নিট সম্পদ নিসাবের কম হওয়ায় এই হিসাবে যাকাত ফরজ নয়।";
}
document.getElementById("calcBtn")?.addEventListener("click", calculate);
            """.trimIndent()
        ),
        AppTemplate(
            id = "morning_evening_dua",
            title = "সকাল-সন্ধ্যার দোয়া ও যিকির",
            category = "Islamic",
            description = "আরবি, বাংলা উচ্চারণ ও অর্থসহ সকাল, সন্ধ্যা ও ঘুমের আগের মাসনুন দোয়া এবং ট্যাপ কাউন্টার।",
            iconLabel = "দো",
            themeColorHex = "#1E3A8A",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="bn">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>সকাল-সন্ধ্যার দোয়া</title>
</head>
<body>
  <main class="wrap">
    <header class="hero">
      <div class="moon">🤲</div>
      <h1>সকাল-সন্ধ্যার দোয়া</h1>
      <p>প্রশান্তির মাসনুন যিকির ও দোয়ার সাথী</p>
    </header>
    <div class="tabs">
      <button class="tab active" data-cat="morning" type="button">সকাল</button>
      <button class="tab" data-cat="evening" type="button">সন্ধ্যা</button>
      <button class="tab" data-cat="sleep" type="button">ঘুমের আগে</button>
    </div>
    <section id="duaList"></section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: sans-serif; background: #eff6ff; color: #0f172a; padding: 16px 14px 32px; }
.wrap { max-width: 460px; margin: 0 auto; display: grid; gap: 12px; }
.hero { background: linear-gradient(135deg, #1e3a8a, #0284c7); color: #fff; border-radius: 22px; padding: 20px; text-align: center; }
.moon { font-size: 38px; }
.hero h1 { font-size: 24px; margin: 4px 0; }
.hero p { font-size: 13px; color: #dbeafe; }
.tabs { display: flex; gap: 8px; }
.tab { flex: 1; padding: 11px; border: 0; border-radius: 12px; background: #dbeafe; color: #1e3a8a; font-weight: 700; font-size: 14px; cursor: pointer; }
.tab.active { background: #1e3a8a; color: #fff; }
.card { background: #fff; border-radius: 18px; padding: 16px; margin-bottom: 10px; box-shadow: 0 6px 16px rgba(30,58,138,0.08); }
.title { font-size: 15px; font-weight: 700; color: #1e3a8a; margin-bottom: 8px; }
.ar { font-size: 22px; line-height: 1.7; text-align: right; direction: rtl; color: #0f172a; background: #f8fafc; padding: 12px; border-radius: 12px; margin-bottom: 8px; }
.bn { font-size: 14px; line-height: 1.5; color: #334155; margin-bottom: 10px; }
.tap { width: 100%; padding: 11px; border: 0; border-radius: 12px; background: #0284c7; color: #fff; font-weight: 700; font-size: 14px; cursor: pointer; }
.tap.done { background: #16a34a; }
            """.trimIndent(),
            jsCode = """
const bn = n => String(n).replace(/\d/g, d => "০১২৩৪৫৬৭৮৯"[d]);
const duas = {
  morning: [
    { id: "m1", title: "সকালের কৃতজ্ঞতা", ar: "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ", meaning: "আমরা ও সমগ্র সৃষ্টি আল্লাহর জন্য সকালে উপনীত হয়েছি।", target: 1 },
    { id: "m2", title: "রিজিক ও উপকারী ইলমের দোয়া", ar: "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا", meaning: "হে আল্লাহ! আমি আপনার কাছে উপকারী জ্ঞান ও পবিত্র রিজিক চাই।", target: 3 }
  ],
  evening: [
    { id: "e1", title: "সন্ধ্যার নিরাপত্তা দোয়া", ar: "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ", meaning: "আমরা ও সমগ্র সৃষ্টি আল্লাহর জন্য সন্ধ্যায় উপনীত হয়েছি।", target: 1 },
    { id: "e2", title: "হৃদয়ের প্রশান্তি", ar: "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ", meaning: "আমার জন্য আল্লাহই যথেষ্ট; তিনি ছাড়া কোনো উপাস্য নেই।", target: 7 }
  ],
  sleep: [
    { id: "s1", title: "ঘুমানোর দোয়া", ar: "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", meaning: "হে আল্লাহ! আপনার নামেই আমি ঘুমাচ্ছি ও জাগ্রত হই।", target: 1 },
    { id: "s2", title: "ইস্তিগফার", ar: "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ", meaning: "আমি মহান আল্লাহর কাছে ক্ষমা প্রার্থনা করছি।", target: 3 }
  ]
};
let activeCat = "morning";
const counts = {};
function render() {
  const list = document.getElementById("duaList");
  if (!list) return;
  list.innerHTML = "";
  duas[activeCat].forEach(d => {
    const c = counts[d.id] || 0;
    const isDone = c >= d.target;
    const card = document.createElement("div");
    card.className = "card";
    card.innerHTML = "<div class='title'>" + d.title + "</div><div class='ar'>" + d.ar + "</div><div class='bn'>" + d.meaning + "</div>";
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "tap" + (isDone ? " done" : "");
    btn.textContent = isDone ? "আলহামদুলিল্লাহ সম্পন্ন ✓ (" + bn(c) + "/" + bn(d.target) + ")" : "পড়েছি • " + bn(c) + "/" + bn(d.target);
    btn.onclick = () => { counts[d.id] = isDone ? 0 : c + 1; if (navigator.vibrate) navigator.vibrate(15); render(); };
    card.appendChild(btn);
    list.appendChild(card);
  });
}
document.querySelectorAll(".tab").forEach(tab => {
  tab.addEventListener("click", () => {
    document.querySelectorAll(".tab").forEach(t => t.classList.remove("active"));
    tab.classList.add("active");
    activeCat = tab.dataset.cat;
    render();
  });
});
render();
            """.trimIndent()
        ),
        AppTemplate(
            id = "ramadan_amal_planner",
            title = "রমজান ও রোজার প্ল্যানার",
            category = "Islamic",
            description = "সেহরি, ইফতার, তারাবীহ, তিলাওয়াত ও সদাকার দৈনিক আমল চেকলিস্ট এবং প্রগ্রেস বার।",
            iconLabel = "রম",
            themeColorHex = "#4C1D95",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="bn">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>রমজান প্ল্যানার</title>
</head>
<body>
  <main class="wrap">
    <section class="hero">
      <div class="moon">🌙</div>
      <h1>রমজান আমল প্ল্যানার</h1>
      <p>প্রতিদিনের বরকতময় আমলগুলো টিক করে রাখুন</p>
    </section>
    <section class="card">
      <div class="stats"><span id="pct">০% সম্পন্ন</span><span id="cnt">০/৬ আমল</span></div>
      <div class="bar"><div class="fill" id="fill"></div></div>
      <div id="items"></div>
      <button class="reset" type="button" id="resetBtn">নতুন রোজার দিন শুরু</button>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: sans-serif; background: linear-gradient(180deg, #2e1065, #4c1d95 50%, #0f172a); min-height: 100vh; padding: 18px 14px 32px; color: #f8fafc; }
.wrap { max-width: 440px; margin: 0 auto; display: grid; gap: 14px; }
.hero { text-align: center; padding: 12px 6px; }
.moon { font-size: 46px; }
.hero h1 { font-size: 26px; color: #fde68a; margin: 6px 0; }
.hero p { font-size: 14px; color: #e9d5ff; }
.card { background: #fff; color: #0f172a; border-radius: 22px; padding: 18px; box-shadow: 0 10px 28px rgba(0,0,0,0.28); }
.stats { display: flex; justify-content: space-between; font-size: 14px; font-weight: 700; color: #4c1d95; margin-bottom: 8px; }
.bar { height: 14px; border-radius: 999px; background: #ede9fe; overflow: hidden; margin-bottom: 14px; }
.fill { height: 100%; width: 0%; background: linear-gradient(90deg, #7c3aed, #f59e0b); transition: width 0.3s ease; }
.row { display: flex; align-items: center; gap: 12px; width: 100%; padding: 13px; margin: 8px 0; border-radius: 14px; border: 2px solid #e9d5ff; background: #faf5ff; text-align: left; cursor: pointer; }
.row.done { background: #dcfce7; border-color: #86efac; }
.ico { font-size: 24px; }
.txt { flex: 1; font-size: 16px; font-weight: 700; color: #1e1b4b; }
.chk { width: 28px; height: 28px; border-radius: 50%; border: 2.5px solid #a78bfa; display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 700; }
.row.done .chk { background: #16a34a; border-color: #16a34a; }
.reset { width: 100%; margin-top: 12px; padding: 12px; border: 0; border-radius: 12px; background: #4c1d95; color: #fff; font-size: 15px; font-weight: 700; cursor: pointer; }
            """.trimIndent(),
            jsCode = """
const bn = n => String(n).replace(/\d/g, d => "০১২৩৪৫৬৭৮৯"[d]);
const goals = [
  { icon: "🍲", title: "সেহরি ও ফজরের নামাজ" },
  { icon: "📖", title: "কোরআন তিলাওয়াত (কমপক্ষে ১ পারা)" },
  { icon: "🤲", title: "সকাল-সন্ধ্যার দোয়া ও যিকির" },
  { icon: "💛", title: "ছোট্ট সদাকা বা অন্যকে সাহায্য" },
  { icon: "🌅", title: "ইফতারের আগে দোয়া ও রোজা খোলা" },
  { icon: "🕌", title: "এশা ও তারাবীহর নামাজ" }
];
const key = "ramadan_amal_" + new Date().toDateString();
let state = goals.map(() => false);
try {
  const s = JSON.parse(localStorage.getItem(key) || "null");
  if (Array.isArray(s) && s.length === goals.length) state = s.map(Boolean);
} catch (e) {}
function save() { try { localStorage.setItem(key, JSON.stringify(state)); } catch (e) {} }
function draw() {
  const box = document.getElementById("items");
  if (!box) return;
  box.innerHTML = "";
  goals.forEach((g, i) => {
    const b = document.createElement("button");
    b.type = "button";
    b.className = "row" + (state[i] ? " done" : "");
    b.innerHTML = "<span class='ico'>" + g.icon + "</span><span class='txt'>" + g.title + "</span><span class='chk'>" + (state[i] ? "✓" : "") + "</span>";
    b.onclick = () => { state[i] = !state[i]; save(); if (navigator.vibrate) navigator.vibrate(15); draw(); };
    box.appendChild(b);
  });
  const doneCount = state.filter(Boolean).length;
  const pct = Math.round((doneCount / goals.length) * 100);
  document.getElementById("pct").textContent = bn(pct) + "% সম্পন্ন";
  document.getElementById("cnt").textContent = bn(doneCount) + "/" + bn(goals.length) + " আমল";
  document.getElementById("fill").style.width = pct + "%";
}
document.getElementById("resetBtn")?.addEventListener("click", () => { state = goals.map(() => false); save(); draw(); });
draw();
            """.trimIndent()
        ),
        AppTemplate(
            id = "quran_khatam_diary",
            title = "কোরআন খতম ডায়েরি",
            category = "Islamic",
            description = "৩০ পারা কোরআন খতম করার ইন্টারেক্টিভ গ্রিড ট্র্যাকার, শতাংশ ও অটো-সেভ সুবিধাসহ।",
            iconLabel = "কোর",
            themeColorHex = "#065F46",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="bn">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>কোরআন খতম ডায়েরি</title>
</head>
<body>
  <main class="wrap">
    <header class="hero">
      <div class="ico">📖</div>
      <h1>কোরআন খতম ডায়েরি</h1>
      <p id="progressText">০ / ৩০ পারা সম্পন্ন (০%)</p>
      <div class="bar"><div class="fill" id="fill"></div></div>
    </header>
    <section class="card">
      <p class="hint">যে পারা পড়া শেষ হয়েছে সেটিতে ট্যাপ করুন:</p>
      <div class="grid" id="juzGrid"></div>
      <p class="dua" id="duaMsg">বিসমিল্লাহ বলে আজকের তিলাওয়াত শুরু করুন।</p>
      <button class="reset" type="button" id="resetBtn">নতুন খতম শুরু করুন</button>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: sans-serif; background: #f0fdf4; color: #064e3b; padding: 16px 14px 32px; }
.wrap { max-width: 440px; margin: 0 auto; display: grid; gap: 14px; }
.hero { background: linear-gradient(135deg, #064e3b, #059669); color: #fff; border-radius: 22px; padding: 20px; text-align: center; }
.ico { font-size: 40px; }
.hero h1 { font-size: 24px; margin: 4px 0; }
#progressText { font-size: 14px; color: #d1fae5; margin-bottom: 10px; font-weight: 700; }
.bar { height: 12px; background: rgba(255,255,255,0.22); border-radius: 999px; overflow: hidden; }
.fill { height: 100%; width: 0%; background: #fde047; transition: width 0.3s; }
.card { background: #fff; border-radius: 22px; padding: 16px; box-shadow: 0 8px 22px rgba(6,78,59,0.1); }
.hint { text-align: center; font-size: 13px; color: #475569; margin-bottom: 12px; }
.grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 8px; }
.juz { height: 50px; border-radius: 12px; border: 1.5px solid #a7f3d0; background: #ecfdf5; color: #065f46; font-size: 15px; font-weight: 700; cursor: pointer; }
.juz.done { background: #059669; border-color: #059669; color: #fff; }
.dua { text-align: center; font-size: 14px; font-weight: 700; color: #047857; margin: 14px 0 10px; }
.reset { width: 100%; padding: 12px; border: 0; border-radius: 12px; background: #064e3b; color: #fff; font-weight: 700; font-size: 14px; cursor: pointer; }
            """.trimIndent(),
            jsCode = """
const bn = n => String(n).replace(/\d/g, d => "০১২৩৪৫৬৭৮৯"[d]);
const KEY = "quran_khatam_30";
let done = new Array(30).fill(false);
try {
  const s = JSON.parse(localStorage.getItem(KEY) || "null");
  if (Array.isArray(s) && s.length === 30) done = s.map(Boolean);
} catch (e) {}
function save() { try { localStorage.setItem(KEY, JSON.stringify(done)); } catch (e) {} }
function render() {
  const grid = document.getElementById("juzGrid");
  if (!grid) return;
  grid.innerHTML = "";
  for (let i = 0; i < 30; i++) {
    const b = document.createElement("button");
    b.type = "button";
    b.className = "juz" + (done[i] ? " done" : "");
    b.textContent = done[i] ? bn(i + 1) + "✓" : bn(i + 1);
    b.onclick = () => { done[i] = !done[i]; save(); if (navigator.vibrate) navigator.vibrate(15); render(); };
    grid.appendChild(b);
  }
  const n = done.filter(Boolean).length;
  const pct = Math.round((n / 30) * 100);
  document.getElementById("progressText").textContent = bn(n) + " / ৩০ পারা সম্পন্ন (" + bn(pct) + "%)";
  document.getElementById("fill").style.width = pct + "%";
  document.getElementById("duaMsg").textContent =
    n === 30 ? "আলহামদুলিল্লাহ! পূর্ণ ১ খতম সম্পন্ন হয়েছে 🤲" :
    n === 0 ? "বিসমিল্লাহ বলে আজকের তিলাওয়াত শুরু করুন।" :
    "মাশাআল্লাহ! আর " + bn(30 - n) + " পারা বাকি।";
}
document.getElementById("resetBtn")?.addEventListener("click", () => { done = new Array(30).fill(false); save(); render(); });
render();
            """.trimIndent()
        ),
        AppTemplate(
            id = "islamic_quiz_bn",
            title = "ইসলামিক কুইজ চ্যালেঞ্জ",
            category = "Islamic",
            description = "বাংলায় মজার ও শিক্ষণীয় ইসলামিক কুইজ, সঠিক উত্তরের ব্যাখ্যা ও স্কোর বোর্ড।",
            iconLabel = "কুই",
            themeColorHex = "#B45309",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="bn">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>ইসলামিক কুইজ</title>
</head>
<body>
  <main class="wrap">
    <header class="hero">
      <h1>✨ ইসলামিক কুইজ</h1>
      <div class="meta"><span id="step">প্রশ্ন ১/৬</span><span id="score">স্কোর: ০</span></div>
    </header>
    <section class="card">
      <h2 id="qText">প্রশ্ন লোড হচ্ছে...</h2>
      <div id="opts" class="opts"></div>
      <p id="explain" class="explain"></p>
      <button id="nextBtn" class="next" type="button" hidden>পরের প্রশ্ন</button>
      <button id="restartBtn" class="next" type="button" hidden>আবার খেলুন</button>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: sans-serif; background: linear-gradient(180deg, #0f172a, #1e3a8a); min-height: 100vh; padding: 20px 14px 32px; color: #0f172a; }
.wrap { max-width: 440px; margin: 0 auto; display: grid; gap: 14px; }
.hero { color: #fff; text-align: center; padding: 8px 4px; }
.hero h1 { font-size: 26px; color: #fde68a; margin-bottom: 10px; }
.meta { display: flex; justify-content: space-between; background: rgba(255,255,255,0.14); padding: 8px 14px; border-radius: 999px; font-size: 14px; font-weight: 700; }
.card { background: #fff; border-radius: 22px; padding: 20px; box-shadow: 0 12px 28px rgba(0,0,0,0.28); }
#qText { font-size: 19px; line-height: 1.45; margin-bottom: 16px; color: #0f172a; }
.opts { display: grid; gap: 10px; }
.opt { width: 100%; padding: 13px 14px; border-radius: 14px; border: 2px solid #cbd5e1; background: #f8fafc; font-size: 15px; font-weight: 700; text-align: left; color: #0f172a; cursor: pointer; }
.opt.ok { background: #dcfce7; border-color: #16a34a; color: #14532d; }
.opt.no { background: #fee2e2; border-color: #dc2626; color: #7f1d1d; }
.explain { margin-top: 12px; font-size: 14px; line-height: 1.45; color: #334155; background: #f1f5f9; padding: 10px 12px; border-radius: 12px; min-height: 20px; }
.next { width: 100%; margin-top: 14px; padding: 13px; border: 0; border-radius: 14px; background: #1d4ed8; color: #fff; font-size: 16px; font-weight: 700; cursor: pointer; }
            """.trimIndent(),
            jsCode = """
const bn = n => String(n).replace(/\d/g, d => "০১২৩৪৫৬৭৮৯"[d]);
const quiz = [
  { q: "ইসলামের প্রথম স্তম্ভ কোনটি?", opts: ["কালিমা / শাহাদাত", "যাকাত", "হজ", "রোজা"], ans: 0, note: "ইসলামের ৫টি স্তম্ভের প্রথমটি হলো ঈমান ও শাহাদাত।" },
  { q: "পবিত্র কোরআনে মোট কয়টি সূরা আছে?", opts: ["১১০টি", "১১৪টি", "১২৪টি", "৯৯টি"], ans: 1, note: "পবিত্র কোরআনে মোট ১১৪টি সূরা ও ৩০টি পারা রয়েছে।" },
  { q: "মহাগ্রন্থ আল-কোরআন কোন মাসে নাযিল হয়েছে?", opts: ["শাবান", "মহররম", "রমজান", "শাওয়াল"], ans: 2, note: "পবিত্র রমজান মাসের লাইলাতুল কদরে কোরআন নাযিল শুরু হয়।" },
  { q: "দৈনিক কত ওয়াক্ত ফরজ নামাজ রয়েছে?", opts: ["৩ ওয়াক্ত", "৪ ওয়াক্ত", "৫ ওয়াক্ত", "৬ ওয়াক্ত"], ans: 2, note: "ফজর, যোহর, আসর, মাগরিব ও এশা—এই ৫ ওয়াক্ত ফরজ।" },
  { q: "কোন সূরাকে কোরআনের হৃদয় বলা হয়?", opts: ["সূরা ফাতিহা", "সূরা ইয়াসিন", "সূরা মুলক", "সূরা ইখলাস"], ans: 1, note: "হাদিসে সূরা ইয়াসিনকে কোরআনের হৃদয় বলা হয়েছে।" },
  { q: "পবিত্র কোরআনের প্রথম সূরা কোনটি?", opts: ["সূরা বাকারা", "সূরা নাস", "সূরা ফাতিহা", "সূরা কাওসার"], ans: 2, note: "সূরা আল-ফাতিহা কোরআনের প্রথম এবং অত্যন্ত ফজিলতপূর্ণ সূরা।" }
];
let idx = 0, score = 0, locked = false;
const stepEl = document.getElementById("step");
const scoreEl = document.getElementById("score");
const qText = document.getElementById("qText");
const optsEl = document.getElementById("opts");
const expEl = document.getElementById("explain");
const nextBtn = document.getElementById("nextBtn");
const restartBtn = document.getElementById("restartBtn");

function render() {
  locked = false;
  scoreEl.textContent = "স্কোর: " + bn(score);
  nextBtn.hidden = true;
  if (idx >= quiz.length) {
    stepEl.textContent = "সমাপ্ত";
    qText.textContent = "মাশাআল্লাহ! আপনার স্কোর " + bn(score) + " / " + bn(quiz.length);
    optsEl.innerHTML = "";
    expEl.textContent = score === quiz.length ? "অসাধারণ! সবগুলো উত্তর সঠিক হয়েছে!" : "আবার চেষ্টা করে আরও ভালো স্কোর করুন ইনশাআল্লাহ।";
    restartBtn.hidden = false;
    return;
  }
  restartBtn.hidden = true;
  const item = quiz[idx];
  stepEl.textContent = "প্রশ্ন " + bn(idx + 1) + "/" + bn(quiz.length);
  qText.textContent = item.q;
  expEl.textContent = "সঠিক উত্তরটি নির্বাচন করুন।";
  optsEl.innerHTML = "";
  item.opts.forEach((label, i) => {
    const b = document.createElement("button");
    b.type = "button";
    b.className = "opt";
    b.textContent = label;
    b.onclick = () => {
      if (locked) return;
      locked = true;
      const all = optsEl.querySelectorAll(".opt");
      all[item.ans].classList.add("ok");
      if (i === item.ans) { score++; } else { b.classList.add("no"); }
      scoreEl.textContent = "স্কোর: " + bn(score);
      expEl.textContent = (i === item.ans ? "সঠিক! " : "সঠিক উত্তর: " + item.opts[item.ans] + "। ") + item.note;
      nextBtn.hidden = false;
    };
    optsEl.appendChild(b);
  });
}
nextBtn?.addEventListener("click", () => { idx++; render(); });
restartBtn?.addEventListener("click", () => { idx = 0; score = 0; render(); });
render();
            """.trimIndent()
        )
    )
}
