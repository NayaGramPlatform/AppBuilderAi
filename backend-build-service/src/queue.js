const crypto = require("node:crypto");

const TERMINAL_STATUSES = new Set(["completed", "failed", "cancelled"]);

class BuildJobQueue {
  constructor({
    workerFn,
    maxConcurrent = 1,
    maxQueueSize = 25,
    jobTimeoutMs = 10 * 60 * 1000,
    maxHistory = 100,
  } = {}) {
    if (typeof workerFn !== "function") {
      throw new Error("workerFn is required");
    }
    this.workerFn = workerFn;
    this.maxConcurrent = Math.max(1, maxConcurrent);
    this.maxQueueSize = Math.max(1, maxQueueSize);
    this.jobTimeoutMs = Math.max(1000, jobTimeoutMs);
    this.maxHistory = Math.max(10, maxHistory);
    this.jobs = new Map();
    this.pendingIds = [];
    this.runningCount = 0;
    this.controllers = new Map();
  }

  enqueue({ projectName, packageName, target, archiveBuffer, cleanupArchive }) {
    const queuedCount = this.pendingIds.length;
    if (queuedCount >= this.maxQueueSize) {
      const err = new Error(`Build queue is full (${this.maxQueueSize} jobs pending). Try again later.`);
      err.code = "QUEUE_FULL";
      throw err;
    }

    const id = `job_${crypto.randomBytes(8).toString("hex")}`;
    const now = Date.now();
    const job = {
      id,
      projectName: String(projectName || "Nova App").slice(0, 60),
      packageName: String(packageName || "com.novabuilder.app").slice(0, 100),
      target: target === "aab" ? "aab" : "apk",
      status: "queued",
      progress: 0,
      createdAtMs: now,
      startedAtMs: null,
      finishedAtMs: null,
      durationMs: 0,
      message: "Waiting in isolated build queue.",
      logLines: [`[${new Date(now).toISOString()}] Enqueued ${target.toUpperCase()} build for ${packageName}`],
      artifactPath: null,
      artifactFilePath: null,
      artifactName: "",
      artifactSha256: "",
      errorCode: null,
      _archiveBuffer: archiveBuffer,
      _cleanupArchive: cleanupArchive || null,
    };

    this.jobs.set(id, job);
    this.pendingIds.push(id);
    this._pruneHistory();
    this._pump();
    return this.toPublicJob(job);
  }

  getJob(id) {
    const job = this.jobs.get(id);
    return job ? this.toPublicJob(job) : null;
  }

  getInternalJob(id) {
    return this.jobs.get(id) || null;
  }

  listJobs(limit = 20) {
    return Array.from(this.jobs.values())
      .sort((a, b) => b.createdAtMs - a.createdAtMs)
      .slice(0, Math.min(limit, 50))
      .map((j) => this.toPublicJob(j));
  }

  getQueueDepth() {
    return this.pendingIds.length;
  }

  cancel(id) {
    const job = this.jobs.get(id);
    if (!job) return null;
    if (TERMINAL_STATUSES.has(job.status)) {
      return this.toPublicJob(job);
    }

    const pendingIdx = this.pendingIds.indexOf(id);
    if (pendingIdx >= 0) {
      this.pendingIds.splice(pendingIdx, 1);
      job.status = "cancelled";
      job.finishedAtMs = Date.now();
      job.durationMs = Math.max(0, job.finishedAtMs - job.createdAtMs);
      job.message = "Cancelled while waiting in queue.";
      job._archiveBuffer = null;
      this._appendLog(job, "Job cancelled before execution.");
      return this.toPublicJob(job);
    }

    const controller = this.controllers.get(id);
    if (controller) {
      job.status = "cancelled";
      job.message = "Cancellation signal sent to build worker.";
      this._appendLog(job, "Cancellation requested.");
      controller.abort();
    }
    return this.toPublicJob(job);
  }

  _pump() {
    while (this.runningCount < this.maxConcurrent && this.pendingIds.length > 0) {
      const nextId = this.pendingIds.shift();
      const job = this.jobs.get(nextId);
      if (!job || job.status === "cancelled") continue;
      this._runJob(job);
    }
  }

  async _runJob(job) {
    this.runningCount += 1;
    const ac = new AbortController();
    this.controllers.set(job.id, ac);
    job.startedAtMs = Date.now();
    job.status = "preparing";
    job.progress = 10;
    job.message = "Preparing isolated temporary workspace.";
    this._appendLog(job, "Allocated isolated workspace.");

    const timeoutHandle = setTimeout(() => {
      if (!ac.signal.aborted) {
        job.errorCode = "TIMEOUT";
        job.message = `Build timed out after ${Math.round(this.jobTimeoutMs / 1000)}s.`;
        this._appendLog(job, job.message);
        ac.abort();
      }
    }, this.jobTimeoutMs);

    try {
      const archiveBuffer = job._archiveBuffer;
      job._archiveBuffer = null;

      const result = await this.workerFn({
        job,
        archiveBuffer,
        signal: ac.signal,
        updateStatus: (status, progress, message) => {
          if (job.status === "cancelled") return;
          job.status = status;
          job.progress = Math.max(0, Math.min(100, Number(progress) || 0));
          if (message) job.message = String(message).slice(0, 280);
        },
        appendLog: (line) => this._appendLog(job, line),
      });

      if (ac.signal.aborted || job.status === "cancelled") {
        if (job.errorCode === "TIMEOUT") {
          job.status = "failed";
        } else {
          job.status = "cancelled";
          job.message = "Build cancelled.";
        }
      } else if (result && result.ok) {
        job.status = "completed";
        job.progress = 100;
        job.artifactName = result.artifactName || "";
        job.artifactFilePath = result.artifactFilePath || null;
        job.artifactPath = result.artifactName ? `/v1/builds/${job.id}/artifact` : null;
        job.artifactSha256 = result.artifactSha256 || "";
        job.message = result.message || `${job.target.toUpperCase()} build completed.`;
        this._appendLog(job, `Build completed: ${job.artifactName}`);
      } else {
        job.status = "failed";
        job.errorCode = (result && result.errorCode) || "BUILD_FAILED";
        job.message = (result && result.error) || "Build failed.";
        this._appendLog(job, `ERROR (${job.errorCode}): ${job.message}`);
      }
    } catch (err) {
      if (job.status === "cancelled" && job.errorCode !== "TIMEOUT") {
        job.message = "Build cancelled.";
      } else {
        job.status = "failed";
        job.errorCode = job.errorCode || (err && err.code) || "WORKER_ERROR";
        job.message = String((err && err.message) || err).slice(0, 280);
        this._appendLog(job, `ERROR (${job.errorCode}): ${job.message}`);
      }
    } finally {
      clearTimeout(timeoutHandle);
      this.controllers.delete(job.id);
      job.finishedAtMs = Date.now();
      job.durationMs = Math.max(0, job.finishedAtMs - (job.startedAtMs || job.createdAtMs));
      job._archiveBuffer = null;
      this.runningCount -= 1;
      this._pump();
    }
  }

  _appendLog(job, line) {
    const clean = String(line || "").replace(/\r/g, "").trim();
    if (!clean) return;
    job.logLines.push(`[${new Date().toISOString()}] ${clean.slice(0, 500)}`);
    if (job.logLines.length > 400) {
      job.logLines.splice(0, job.logLines.length - 400);
    }
  }

  _pruneHistory() {
    if (this.jobs.size <= this.maxHistory) return;
    const finished = Array.from(this.jobs.values())
      .filter((j) => TERMINAL_STATUSES.has(j.status))
      .sort((a, b) => a.createdAtMs - b.createdAtMs);
    while (this.jobs.size > this.maxHistory && finished.length > 0) {
      const oldest = finished.shift();
      this.jobs.delete(oldest.id);
    }
  }

  toPublicJob(job) {
    return {
      id: job.id,
      projectName: job.projectName,
      packageName: job.packageName,
      target: job.target,
      status: job.status,
      progress: job.progress,
      createdAtMs: job.createdAtMs,
      startedAtMs: job.startedAtMs,
      finishedAtMs: job.finishedAtMs,
      durationMs: job.durationMs || (job.startedAtMs ? Date.now() - job.startedAtMs : 0),
      message: job.message,
      errorCode: job.errorCode,
      artifactName: job.artifactName,
      artifactSha256: job.artifactSha256,
      artifactPath: job.artifactPath,
      logTail: job.logLines.slice(-40).join("\n"),
    };
  }
}

module.exports = { BuildJobQueue, TERMINAL_STATUSES };
