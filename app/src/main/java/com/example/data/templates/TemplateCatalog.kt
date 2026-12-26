package com.example.data.templates

import com.example.R
import com.example.data.model.AppProject
import com.example.data.model.ProjectFramework

data class AppTemplate(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val iconLabel: String,
    val themeColorHex: String,
    val thumbnailRes: Int?,
    val htmlCode: String,
    val cssCode: String,
    val jsCode: String
)

data class UiComponentSnippet(
    val id: String,
    val title: String,
    val target: String, // "HTML", "CSS", "JS"
    val description: String,
    val code: String
)

data class RoadmapPhase(
    val phase: String,
    val title: String,
    val description: String,
    val status: String, // "Active", "Planned", "Future"
    val highlights: List<String>
)

object TemplateCatalog {

    val templates: List<AppTemplate> = listOf(
        AppTemplate(
            id = "nayashop_store",
            title = "E-commerce UI Template",
            category = "E-Commerce",
            description = "Modern mobile shop with product cards, live cart drawer, and instant checkout badge.",
            iconLabel = "NS",
            themeColorHex = "#1D4ED8",
            thumbnailRes = R.drawable.img_tpl_commerce,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>NayaShop</title>
</head>
<body>
  <header class="app-bar">
    <div>
      <p class="eyebrow">Nova Commerce</p>
      <h1>NovaShop</h1>
    </div>
    <button class="cart-btn" id="cartToggle">Cart (<span id="cartCount">0</span>)</button>
  </header>

  <main class="container">
    <section class="hero">
      <h2>Fresh Tech Picks</h2>
      <p>Clean, fast mobile shopping built right inside Nova Builder.</p>
    </section>

    <section class="grid" id="productGrid"></section>

    <section class="cart-panel" id="cartPanel" hidden>
      <h3>Your Cart</h3>
      <ul id="cartItems"></ul>
      <div class="cart-footer">
        <strong>Total: $<span id="cartTotal">0.00</span></strong>
        <button class="checkout-btn" id="checkoutBtn">Place Demo Order</button>
      </div>
    </section>
  </main>

  <div class="toast" id="toast" hidden></div>
</body>
</html>
            """.trimIndent(),
            cssCode = """
:root {
  --royal: #1D4ED8;
  --navy: #0F287A;
  --cyan: #06B6D4;
  --green: #10B981;
  --bg: #F4F7FC;
  --card: #FFFFFF;
  --ink: #0F172A;
  --muted: #475569;
}
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  background: var(--bg);
  color: var(--ink);
  padding-bottom: 40px;
}
.app-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18px 20px;
  background: linear-gradient(135deg, var(--navy), var(--royal));
  color: #fff;
  position: sticky;
  top: 0;
  z-index: 10;
}
.eyebrow { font-size: 11px; letter-spacing: 0.08em; text-transform: uppercase; color: #67E8F9; }
.app-bar h1 { font-size: 20px; font-weight: 700; }
.cart-btn {
  background: rgba(255,255,255,0.16);
  color: #fff;
  border: 1px solid rgba(255,255,255,0.35);
  border-radius: 999px;
  padding: 9px 14px;
  font-weight: 600;
  font-size: 13px;
}
.container { padding: 16px; max-width: 720px; margin: 0 auto; }
.hero {
  background: linear-gradient(120deg, var(--royal), var(--cyan));
  color: #fff;
  padding: 20px;
  border-radius: 18px;
  margin-bottom: 16px;
}
.hero h2 { font-size: 22px; margin-bottom: 6px; }
.hero p { font-size: 13px; opacity: 0.92; }
.grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.card {
  background: var(--card);
  border-radius: 16px;
  padding: 14px;
  box-shadow: 0 6px 18px rgba(15, 40, 122, 0.08);
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.badge {
  align-self: flex-start;
  background: #CFFAFE;
  color: #083344;
  font-size: 11px;
  font-weight: 700;
  padding: 3px 8px;
  border-radius: 999px;
}
.price { font-size: 16px; font-weight: 700; color: var(--royal); }
.add-btn {
  background: var(--green);
  color: #fff;
  border: none;
  border-radius: 12px;
  padding: 10px;
  font-weight: 600;
  margin-top: auto;
}
.cart-panel {
  margin-top: 18px;
  background: var(--card);
  border-radius: 18px;
  padding: 16px;
  box-shadow: 0 8px 24px rgba(15, 40, 122, 0.12);
}
.cart-panel ul { list-style: none; margin: 12px 0; display: grid; gap: 8px; }
.cart-panel li { display: flex; justify-content: space-between; font-size: 14px; color: var(--muted); }
.cart-footer { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.checkout-btn {
  background: var(--royal);
  color: #fff;
  border: none;
  border-radius: 12px;
  padding: 10px 14px;
  font-weight: 600;
}
.toast {
  position: fixed;
  bottom: 18px;
  left: 50%;
  transform: translateX(-50%);
  background: var(--navy);
  color: #fff;
  padding: 10px 16px;
  border-radius: 999px;
  font-size: 13px;
}
            """.trimIndent(),
            jsCode = """
const products = [
  { id: 1, tag: "Audio", name: "Pulse Pods", price: 49.00 },
  { id: 2, tag: "Wear", name: "Cyan Band", price: 35.50 },
  { id: 3, tag: "Desk", name: "Studio Dock", price: 64.00 },
  { id: 4, tag: "Power", name: "Swift Bank", price: 29.00 }
];
const cart = [];

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.hidden = false;
  setTimeout(() => { el.hidden = true; }, 1800);
}

function renderProducts() {
  const grid = document.getElementById("productGrid");
  grid.innerHTML = products.map(p => `
    <article class="card">
      <span class="badge">${'$'}{p.tag}</span>
      <h3>${'$'}{p.name}</h3>
      <p class="price">${'$'}${'$'}{p.price.toFixed(2)}</p>
      <button class="add-btn" data-id="${'$'}{p.id}">Add to Cart</button>
    </article>
  `).join("");
  grid.querySelectorAll(".add-btn").forEach(btn => {
    btn.addEventListener("click", () => addToCart(Number(btn.dataset.id)));
  });
}

function addToCart(id) {
  const item = products.find(p => p.id === id);
  if (!item) return;
  cart.push(item);
  updateCartUI();
  console.log("Added to cart:", item.name);
  showToast(item.name + " added");
}

function updateCartUI() {
  document.getElementById("cartCount").textContent = String(cart.length);
  const total = cart.reduce((sum, p) => sum + p.price, 0);
  document.getElementById("cartTotal").textContent = total.toFixed(2);
  const list = document.getElementById("cartItems");
  list.innerHTML = cart.map(p => `<li><span>${'$'}{p.name}</span><span>${'$'}${'$'}{p.price.toFixed(2)}</span></li>`).join("");
}

document.getElementById("cartToggle").addEventListener("click", () => {
  const panel = document.getElementById("cartPanel");
  panel.hidden = !panel.hidden;
});

document.getElementById("checkoutBtn").addEventListener("click", () => {
  if (cart.length === 0) {
    showToast("Add an item first");
    return;
  }
  cart.length = 0;
  updateCartUI();
  showToast("Order placed successfully!");
});

renderProducts();
console.log("NayaShop ready");
            """.trimIndent()
        ),
        AppTemplate(
            id = "creative_portfolio",
            title = "Dashboard Template",
            category = "Dashboard",
            description = "Sleek KPI metrics, interactive project filter tabs, and responsive analytics bars.",
            iconLabel = "DB",
            themeColorHex = "#0891B2",
            thumbnailRes = R.drawable.img_tpl_portfolio,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Creator Dashboard</title>
</head>
<body>
  <header class="top">
    <h1>Creator Studio</h1>
    <span class="pill">Live</span>
  </header>

  <section class="kpis">
    <div class="kpi"><small>Active Apps</small><strong>12</strong></div>
    <div class="kpi cyan"><small>Templates</small><strong>24</strong></div>
    <div class="kpi green"><small>Build Rate</small><strong>99%</strong></div>
  </section>

  <section class="card">
    <h2>Weekly Velocity</h2>
    <div class="bars" id="bars"></div>
  </section>

  <section class="card">
    <div class="row">
      <h2>Recent Builds</h2>
      <button class="refresh" id="boostBtn">+ Log Build</button>
    </div>
    <div id="buildList" class="list"></div>
  </section>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  background: #F4F7FC;
  color: #0F172A;
  padding: 18px;
  display: grid;
  gap: 14px;
}
.top { display: flex; justify-content: space-between; align-items: center; }
.top h1 { font-size: 22px; color: #0F287A; }
.pill {
  background: #D1FAE5; color: #064E3B; font-size: 12px; font-weight: 700;
  padding: 4px 10px; border-radius: 999px;
}
.kpis { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.kpi {
  background: #1D4ED8; color: #fff; border-radius: 14px; padding: 12px;
  display: grid; gap: 4px;
}
.kpi.cyan { background: #0891B2; }
.kpi.green { background: #059669; }
.kpi small { opacity: 0.85; font-size: 11px; }
.kpi strong { font-size: 20px; }
.card {
  background: #fff; border-radius: 16px; padding: 16px;
  box-shadow: 0 6px 18px rgba(15, 40, 122, 0.08);
}
.card h2 { font-size: 16px; margin-bottom: 12px; }
.bars { display: flex; align-items: flex-end; gap: 8px; height: 110px; }
.bar-wrap { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 6px; height: 100%; justify-content: flex-end; }
.bar { width: 100%; border-radius: 8px 8px 4px 4px; background: linear-gradient(180deg, #06B6D4, #1D4ED8); transition: height 0.3s ease; }
.row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.row h2 { margin-bottom: 0; }
.refresh { background: #1D4ED8; color: #fff; border: none; border-radius: 10px; padding: 7px 12px; font-weight: 600; font-size: 12px; }
.list { display: grid; gap: 8px; }
.item { display: flex; justify-content: space-between; background: #F4F7FC; padding: 10px 12px; border-radius: 12px; font-size: 13px; }
            """.trimIndent(),
            jsCode = """
const days = [
  { label: "M", val: 45 },
  { label: "T", val: 72 },
  { label: "W", val: 58 },
  { label: "T", val: 88 },
  { label: "F", val: 64 },
  { label: "S", val: 92 }
];
const builds = [
  { name: "WeatherCard v1.2", status: "Passed" },
  { name: "QuranReader UI", status: "Passed" }
];

function renderBars() {
  document.getElementById("bars").innerHTML = days.map(d => `
    <div class="bar-wrap">
      <div class="bar" style="height:${'$'}{d.val}%"></div>
      <small>${'$'}{d.label}</small>
    </div>
  `).join("");
}

function renderBuilds() {
  document.getElementById("buildList").innerHTML = builds.map(b => `
    <div class="item"><strong>${'$'}{b.name}</strong><span>${'$'}{b.status}</span></div>
  `).join("");
}

document.getElementById("boostBtn").addEventListener("click", () => {
  const num = builds.length + 1;
  builds.unshift({ name: "App Build #" + num, status: "Validated" });
  days[days.length - 1].val = Math.min(100, days[days.length - 1].val + 4);
  renderBars();
  renderBuilds();
  console.log("Logged build #" + num);
});

renderBars();
renderBuilds();
            """.trimIndent()
        ),
        AppTemplate(
            id = "habit_tracker",
            title = "Daily Task & Focus",
            category = "Productivity",
            description = "Interactive task checklist with live completion progress ring and add/remove controls.",
            iconLabel = "DF",
            themeColorHex = "#059669",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Daily Focus</title>
</head>
<body>
  <div class="wrap">
    <h1>Daily Focus</h1>
    <p class="sub" id="progressText">0 of 3 done</p>
    <div class="bar-bg"><div class="bar-fill" id="progressBar"></div></div>

    <form id="taskForm" class="input-row">
      <input id="taskInput" placeholder="Add a new task..." />
      <button type="submit">Add</button>
    </form>

    <ul id="taskList"></ul>
  </div>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: system-ui, sans-serif; background: #ECFDF5; color: #064E3B; padding: 20px; }
.wrap { max-width: 520px; margin: 0 auto; background: #fff; padding: 20px; border-radius: 20px; box-shadow: 0 10px 28px rgba(5,150,105,0.12); }
h1 { font-size: 24px; margin-bottom: 4px; }
.sub { color: #047857; font-size: 13px; margin-bottom: 10px; }
.bar-bg { height: 10px; background: #D1FAE5; border-radius: 999px; overflow: hidden; margin-bottom: 16px; }
.bar-fill { height: 100%; width: 0%; background: linear-gradient(90deg, #06B6D4, #10B981); transition: width 0.25s ease; }
.input-row { display: flex; gap: 8px; margin-bottom: 16px; }
.input-row input { flex: 1; padding: 11px 12px; border-radius: 12px; border: 1px solid #A7F3D0; outline: none; }
.input-row button { background: #059669; color: #fff; border: none; border-radius: 12px; padding: 0 16px; font-weight: 600; }
ul { list-style: none; display: grid; gap: 8px; }
li { display: flex; justify-content: space-between; align-items: center; background: #F0FDF4; padding: 12px; border-radius: 12px; gap: 8px; }
li.done span { text-decoration: line-through; opacity: 0.6; }
li button { background: transparent; border: none; color: #DC2626; font-weight: 700; }
            """.trimIndent(),
            jsCode = """
const tasks = [
  { id: 1, title: "Design splash screen", done: true },
  { id: 2, title: "Test live preview", done: false },
  { id: 3, title: "Export Android project", done: false }
];

function render() {
  const list = document.getElementById("taskList");
  list.innerHTML = tasks.map(t => `
    <li class="${'$'}{t.done ? 'done' : ''}">
      <label style="display:flex;align-items:center;gap:8px;flex:1;">
        <input type="checkbox" ${'$'}{t.done ? 'checked' : ''} data-toggle="${'$'}{t.id}" />
        <span>${'$'}{t.title}</span>
      </label>
      <button data-del="${'$'}{t.id}">x</button>
    </li>
  `).join("");
  const doneCount = tasks.filter(t => t.done).length;
  const pct = tasks.length ? Math.round((doneCount / tasks.length) * 100) : 0;
  document.getElementById("progressText").textContent = `${'$'}{doneCount} of ${'$'}{tasks.length} done (${'$'}{pct}%)`;
  document.getElementById("progressBar").style.width = pct + "%";

  list.querySelectorAll("[data-toggle]").forEach(cb => {
    cb.addEventListener("change", () => {
      const target = tasks.find(x => x.id === Number(cb.dataset.toggle));
      if (target) target.done = cb.checked;
      render();
    });
  });
  list.querySelectorAll("[data-del]").forEach(btn => {
    btn.addEventListener("click", () => {
      const idx = tasks.findIndex(x => x.id === Number(btn.dataset.del));
      if (idx >= 0) tasks.splice(idx, 1);
      render();
    });
  });
}

document.getElementById("taskForm").addEventListener("submit", (e) => {
  e.preventDefault();
  const input = document.getElementById("taskInput");
  const title = input.value.trim();
  if (!title) return;
  tasks.push({ id: Date.now(), title, done: false });
  input.value = "";
  render();
});

render();
            """.trimIndent()
        ),
        AppTemplate(
            id = "blank_starter",
            title = "Blank HTML Project",
            category = "Starter",
            description = "Clean responsive HTML5, CSS3, and ES6 scaffold ready for pasting your own code.",
            iconLabel = "BH",
            themeColorHex = "#0F287A",
            thumbnailRes = null,
            htmlCode = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Nova Builder App</title>
</head>
<body>
  <header class="app-bar">
    <div class="brand">
      <span class="dot"></span>
      <strong>Nova App</strong>
    </div>
    <span class="ver">LIVE</span>
  </header>

  <main class="content">
    <section class="hero">
      <span class="chip">Nova Builder</span>
      <h1>Hello, Android!</h1>
      <p>Edit HTML, CSS &amp; JavaScript to build real mobile experiences with instant preview.</p>
      <div class="actions">
        <button class="btn-primary" id="helloBtn">Tap Me</button>
        <button class="btn-ghost" id="resetBtn">Reset</button>
      </div>
      <div class="counter-pill" id="output">Ready to interact</div>
    </section>

    <section class="grid">
      <div class="tile">
        <span class="label">Status</span>
        <strong class="ok">Ready</strong>
      </div>
      <div class="tile">
        <span class="label">Taps</span>
        <strong id="tapMetric">0</strong>
      </div>
    </section>

    <section class="card">
      <h2>Next Steps</h2>
      <ul>
        <li>Customize colors in <code>styles.css</code></li>
        <li>Add interactivity in <code>app.js</code></li>
        <li>Export Gradle ZIP or build APK/AAB</li>
      </ul>
    </section>
  </main>
</body>
</html>
            """.trimIndent(),
            cssCode = """
* { box-sizing: border-box; margin: 0; padding: 0; }
html, body { height: 100%; }
body {
  min-height: 100vh;
  background: linear-gradient(160deg, #06132E 0%, #0B256B 48%, #0062FF 100%);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  color: #FFFFFF;
  display: flex;
  flex-direction: column;
}
.app-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 18px;
  background: rgba(6, 19, 46, 0.55);
  border-bottom: 1px solid rgba(255, 255, 255, 0.14);
}
.brand { display: flex; align-items: center; gap: 8px; font-size: 16px; }
.dot { width: 10px; height: 10px; border-radius: 999px; background: #10D088; box-shadow: 0 0 10px #10D088; }
.ver { font-size: 10px; font-weight: 800; letter-spacing: 0.08em; padding: 4px 9px; border-radius: 999px; background: rgba(0, 209, 255, 0.2); color: #79E5FF; }
.content { flex: 1; padding: 18px 16px 24px; display: flex; flex-direction: column; gap: 14px; }
.hero {
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 22px;
  padding: 22px 18px;
  text-align: center;
}
.chip {
  display: inline-block;
  background: #10B981;
  color: #FFFFFF;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  padding: 5px 12px;
  border-radius: 999px;
  margin-bottom: 12px;
}
.hero h1 { font-size: 26px; font-weight: 800; margin-bottom: 8px; }
.hero p { font-size: 13.5px; line-height: 1.45; color: rgba(255, 255, 255, 0.85); }
.actions { display: flex; gap: 10px; justify-content: center; margin-top: 16px; }
.btn-primary {
  background: #FFFFFF;
  color: #0B256B;
  border: none;
  border-radius: 14px;
  padding: 12px 22px;
  font-size: 14px;
  font-weight: 800;
}
.btn-ghost {
  background: rgba(255, 255, 255, 0.14);
  color: #FFFFFF;
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 14px;
  padding: 12px 16px;
  font-size: 14px;
  font-weight: 600;
}
.counter-pill {
  margin-top: 14px;
  display: inline-block;
  background: rgba(0, 209, 255, 0.18);
  color: #E0F7FF;
  border-radius: 999px;
  padding: 6px 14px;
  font-size: 12px;
  font-weight: 600;
}
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.tile {
  background: rgba(6, 19, 46, 0.45);
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 16px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.label { font-size: 11px; color: rgba(255, 255, 255, 0.72); text-transform: uppercase; letter-spacing: 0.05em; }
.tile strong { font-size: 20px; }
.ok { color: #34E39A; }
.card {
  background: rgba(255, 255, 255, 0.10);
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 18px;
  padding: 16px;
}
.card h2 { font-size: 15px; margin-bottom: 10px; }
.card ul { list-style: none; display: grid; gap: 8px; font-size: 13px; color: rgba(255, 255, 255, 0.88); }
.card code { background: rgba(0, 0, 0, 0.25); padding: 2px 6px; border-radius: 6px; font-size: 12px; }
            """.trimIndent(),
            jsCode = """
let taps = 0;
const outputEl = document.getElementById("output");
const metricEl = document.getElementById("tapMetric");

document.getElementById("helloBtn").addEventListener("click", () => {
  taps += 1;
  metricEl.textContent = String(taps);
  outputEl.textContent = "Button tapped " + taps + " time(s)!";
  console.log("Tap count:", taps);
});

document.getElementById("resetBtn").addEventListener("click", () => {
  taps = 0;
  metricEl.textContent = "0";
  outputEl.textContent = "Counter reset";
  console.log("Counter reset");
});
            """.trimIndent()
        )
    ) + TemplateCatalogIslamic.templates + TemplateCatalogExtra.phase03Templates

    val snippets: List<UiComponentSnippet> = listOf(
        UiComponentSnippet(
            id = "hero_card",
            title = "Royal Gradient Hero",
            target = "HTML",
            description = "Responsive hero banner with primary CTA button.",
            code = """
<section style="padding:20px;border-radius:18px;background:linear-gradient(135deg,#0F287A,#06B6D4);color:#fff;margin:12px 0;">
  <h2 style="margin:0 0 6px;">Build Faster</h2>
  <p style="margin:0 0 12px;opacity:.9;">Launch sleek mobile screens effortlessly.</p>
  <button style="background:#10B981;color:#fff;border:none;padding:10px 16px;border-radius:12px;font-weight:700;">Get Started</button>
</section>
            """.trimIndent()
        ),
        UiComponentSnippet(
            id = "bottom_nav",
            title = "Floating Bottom Bar",
            target = "HTML",
            description = "Sticky mobile navigation bar with 3 quick links.",
            code = """
<nav style="position:fixed;bottom:12px;left:12px;right:12px;background:#0F287A;color:#fff;border-radius:18px;padding:12px;display:flex;justify-content:space-around;">
  <span>Home</span><span>Explore</span><span>Profile</span>
</nav>
            """.trimIndent()
        ),
        UiComponentSnippet(
            id = "glass_card_css",
            title = "Glassmorphism Card CSS",
            target = "CSS",
            description = "Translucent card style with soft shadow.",
            code = """
.ng-glass {
  background: rgba(255, 255, 255, 0.14);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 18px;
  padding: 16px;
}
            """.trimIndent()
        ),
        UiComponentSnippet(
            id = "toast_js",
            title = "Toast Alert Helper JS",
            target = "JS",
            description = "Reusable floating toast notification function.",
            code = """
function ngToast(message) {
  const el = document.createElement("div");
  el.textContent = message;
  Object.assign(el.style, {
    position: "fixed", bottom: "20px", left: "50%", transform: "translateX(-50%)",
    background: "#0F287A", color: "#fff", padding: "10px 16px",
    borderRadius: "999px", fontSize: "13px", zIndex: "9999"
  });
  document.body.appendChild(el);
  setTimeout(() => el.remove(), 2200);
}
            """.trimIndent()
        )
    )

    val roadmap: List<RoadmapPhase> = listOf(
        RoadmapPhase(
            phase = "Phase 1",
            title = "Core Web-to-Android Studio",
            description = "Complete mobile studio for HTML, CSS, and JavaScript apps with live preview and cloud sync.",
            status = "Active",
            highlights = listOf(
                "HTML/CSS/JS editor with line numbers & snippets",
                "Sandboxed live WebView preview with console capture",
                "Cloud project save, duplicate, delete via Firestore"
            )
        ),
        RoadmapPhase(
            phase = "Phase 2",
            title = "Build Pipeline & GitHub CI/CD",
            description = "Generate real Gradle Kotlin DSL Android projects and build APK/AAB via GitHub Actions.",
            status = "Active",
            highlights = listOf(
                "Static code validator & Android manifest checks",
                "Real Android project ZIP export + GitHub Actions workflow",
                "Encrypted on-device GitHub token for repo import/export"
            )
        ),
        RoadmapPhase(
            phase = "Phase 3",
            title = "AI Smart Assistant",
            description = "Context-aware debugging and code explanation powered by Gemini via Firebase AI Logic.",
            status = "Active",
            highlights = listOf(
                "One-tap error & console log explanation",
                "Streaming code assistant chat with Bengali/English support"
            )
        ),
        RoadmapPhase(
            phase = "Phase 4",
            title = "Flutter & React Native Plugins",
            description = "Modular architecture ready for multi-framework build targets and custom cloud runners.",
            status = "Planned",
            highlights = listOf(
                "Pluggable FrameworkAdapter interface",
                "Dedicated Flutter & React Native workflow templates"
            )
        )
    )

    fun toProject(template: AppTemplate): AppProject {
        val slug = template.id.replace("_", "")
        return AppProject(
            name = template.title,
            packageName = "com.novabuilder.$slug",
            versionName = "1.0.0",
            versionCode = 1L,
            framework = ProjectFramework.HTML_WEB.name,
            htmlCode = template.htmlCode,
            cssCode = template.cssCode,
            jsCode = template.jsCode,
            themeColorHex = template.themeColorHex,
            orientation = "portrait",
            jsEnabled = true,
            zoomEnabled = false,
            fullscreenEnabled = false,
            githubRepo = "",
            status = "draft",
            iconLabel = template.iconLabel
        )
    }
}
