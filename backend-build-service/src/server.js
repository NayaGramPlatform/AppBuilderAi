const http = require("node:http");
const fs = require("node:fs");
const crypto = require("node:crypto");
const { BuildJobQueue } = require("./queue");
const { detectToolchain, executeAndroidBuild } = require("./worker");

const PORT = parseInt(process.env.PORT || "8787", 10);
const API_TOKEN = process.env.BUILD_API_TOKEN || "";
const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS || "")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);
const MAX_BODY_BYTES = 36 * 1024 * 1024; // base64 overhead for up to 25 MB zip

const queue = new BuildJobQueue({
  workerFn: executeAndroidBuild,
  maxConcurrent: parseInt(process.env.MAX_CONCURRENT_BUILDS || "1", 10),
  maxQueueSize: parseInt(process.env.MAX_QUEUE_SIZE || "20", 10),
  jobTimeoutMs: parseInt(process.env.BUILD_TIMEOUT_MS || String(10 * 60 * 1000), 10),
});

function setCorsHeaders(req, res) {
  const origin = req.headers.origin;
  if (origin && ALLOWED_ORIGINS.includes(origin)) {
    res.setHeader("Access-Control-Allow-Origin", origin);
    res.setHeader("Vary", "Origin");
  }
  res.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type");
  res.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("Cache-Control", "no-store");
}

function sendJson(res, statusCode, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(statusCode, { "Content-Type": "application/json; charset=utf-8" });
  res.end(body);
}

function isAuthorized(req) {
  if (!API_TOKEN) return false;
  const auth = String(req.headers.authorization || "");
  if (!auth.startsWith("Bearer ")) return false;
  const supplied = Buffer.from(auth.slice(7).trim(), "utf8");
  const expected = Buffer.from(API_TOKEN, "utf8");
  if (supplied.length !== expected.length) return false;
  return crypto.timingSafeEqual(supplied, expected);
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    let total = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      total += chunk.length;
      if (total > MAX_BODY_BYTES) {
        reject(Object.assign(new Error("Request payload exceeds size limit."), { statusCode: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      try {
        const raw = Buffer.concat(chunks).toString("utf8");
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        reject(Object.assign(new Error("Invalid JSON body."), { statusCode: 400 }));
      }
    });
    req.on("error", reject);
  });
}

function handleRequest(req, res) {
  setCorsHeaders(req, res);
  if (req.method === "OPTIONS") {
    res.writeHead(204);
    res.end();
    return;
  }

  const parsedUrl = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
  const pathname = parsedUrl.pathname;

  if (req.method === "GET" && pathname === "/health") {
    const tc = detectToolchain();
    const ready = tc.androidSdkAvailable && tc.gradleAvailable;
    sendJson(res, 200, {
      status: ready ? "ready" : "toolchain_missing",
      androidSdkAvailable: tc.androidSdkAvailable,
      gradleAvailable: tc.gradleAvailable,
      queuedJobs: queue.getQueueDepth(),
      authConfigured: Boolean(API_TOKEN),
      message: ready
        ? "Build worker ready for APK & AAB compilation."
        : "Server reachable, but Android SDK and/or Gradle CLI are not installed in this runtime.",
    });
    return;
  }

  if (!API_TOKEN) {
    sendJson(res, 503, {
      error: "Server missing BUILD_API_TOKEN environment variable. Refusing unauthenticated access.",
    });
    return;
  }

  if (!isAuthorized(req)) {
    sendJson(res, 401, { error: "Unauthorized. Provide a valid Bearer BUILD_API_TOKEN." });
    return;
  }

  if (req.method === "GET" && pathname === "/v1/builds") {
    sendJson(res, 200, { jobs: queue.listJobs(25) });
    return;
  }

  if (req.method === "POST" && pathname === "/v1/builds") {
    readJsonBody(req)
      .then((body) => {
        const target = body.target === "aab" ? "aab" : body.target === "apk" ? "apk" : null;
        if (!target) {
          return sendJson(res, 400, { error: "Invalid build target. Use 'apk' or 'aab'." });
        }
        const pkg = String(body.packageName || "").trim();
        if (!/^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/.test(pkg) || pkg === "org.nayagram.novabuilder") {
          return sendJson(res, 400, { error: "Invalid or reserved application packageName." });
        }
        if (typeof body.archiveBase64 !== "string" || body.archiveBase64.length < 16) {
          return sendJson(res, 400, { error: "Missing archiveBase64 project ZIP." });
        }
        const archiveBuffer = Buffer.from(body.archiveBase64, "base64");
        if (archiveBuffer.length === 0 || archiveBuffer.length > 25 * 1024 * 1024) {
          return sendJson(res, 400, { error: "Decoded archive must be between 1 byte and 25 MB." });
        }
        const job = queue.enqueue({
          projectName: body.projectName,
          packageName: pkg,
          target,
          archiveBuffer,
        });
        sendJson(res, 202, job);
      })
      .catch((err) => {
        const code = err.code === "QUEUE_FULL" ? 429 : err.statusCode || 500;
        sendJson(res, code, { error: err.message });
      });
    return;
  }

  const jobMatch = pathname.match(/^\/v1\/builds\/(job_[a-f0-9]+)$/);
  if (req.method === "GET" && jobMatch) {
    const job = queue.getJob(jobMatch[1]);
    if (!job) return sendJson(res, 404, { error: "Build job not found." });
    sendJson(res, 200, job);
    return;
  }

  const cancelMatch = pathname.match(/^\/v1\/builds\/(job_[a-f0-9]+)\/cancel$/);
  if (req.method === "POST" && cancelMatch) {
    const job = queue.cancel(cancelMatch[1]);
    if (!job) return sendJson(res, 404, { error: "Build job not found." });
    sendJson(res, 200, job);
    return;
  }

  const logsMatch = pathname.match(/^\/v1\/builds\/(job_[a-f0-9]+)\/logs$/);
  if (req.method === "GET" && logsMatch) {
    const internal = queue.getInternalJob(logsMatch[1]);
    if (!internal) return sendJson(res, 404, { error: "Build job not found." });
    sendJson(res, 200, { id: internal.id, status: internal.status, logs: internal.logLines });
    return;
  }

  const artifactMatch = pathname.match(/^\/v1\/builds\/(job_[a-f0-9]+)\/artifact$/);
  if (req.method === "GET" && artifactMatch) {
    const internal = queue.getInternalJob(artifactMatch[1]);
    if (!internal || internal.status !== "completed" || !internal.artifactFilePath) {
      return sendJson(res, 404, { error: "Build artifact is not available." });
    }
    if (!fs.existsSync(internal.artifactFilePath)) {
      return sendJson(res, 410, { error: "Build artifact has expired or been cleaned up." });
    }
    const contentType = internal.target === "aab"
      ? "application/octet-stream"
      : "application/vnd.android.package-archive";
    res.writeHead(200, {
      "Content-Type": contentType,
      "Content-Disposition": `attachment; filename="${internal.artifactName}"`,
      "X-Artifact-SHA256": internal.artifactSha256,
    });
    fs.createReadStream(internal.artifactFilePath).pipe(res);
    return;
  }

  sendJson(res, 404, { error: "Not found." });
}

const server = http.createServer(handleRequest);
if (require.main === module) {
  server.listen(PORT, "0.0.0.0", () => {
    const tc = detectToolchain();
    console.log(
      `Nova Builder Build Service listening on :${PORT} (sdk=${tc.androidSdkAvailable}, gradle=${tc.gradleAvailable}, auth=${Boolean(API_TOKEN)})`
    );
  });
}

module.exports = { server, queue };
