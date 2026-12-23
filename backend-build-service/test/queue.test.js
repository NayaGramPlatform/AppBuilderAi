const { test } = require("node:test");
const assert = require("node:assert/strict");
const path = require("node:path");
const { BuildJobQueue } = require("../src/queue");
const { safeJoin } = require("../src/worker");

test("BuildJobQueue transitions queued -> preparing -> building -> completed", async () => {
  const queue = new BuildJobQueue({
    maxConcurrent: 1,
    workerFn: async ({ updateStatus, appendLog }) => {
      updateStatus("building", 55, "Running Gradle...");
      appendLog("Task :app:assembleDebug");
      await new Promise((r) => setTimeout(r, 20));
      return {
        ok: true,
        artifactName: "app-debug.apk",
        artifactSha256: "abc123",
        message: "Done",
      };
    },
  });

  const enqueued = queue.enqueue({
    projectName: "Shop",
    packageName: "com.novabuilder.shop",
    target: "apk",
    archiveBuffer: Buffer.from("zipdata"),
  });
  assert.ok(enqueued.id.startsWith("job_"));

  await new Promise((r) => setTimeout(r, 60));
  const done = queue.getJob(enqueued.id);
  assert.equal(done.status, "completed");
  assert.equal(done.progress, 100);
  assert.equal(done.artifactName, "app-debug.apk");
  assert.ok(done.logTail.includes("assembleDebug"));
});

test("BuildJobQueue cancels queued job before execution", async () => {
  let releaseFirst;
  const firstPromise = new Promise((r) => {
    releaseFirst = r;
  });

  const queue = new BuildJobQueue({
    maxConcurrent: 1,
    workerFn: async () => {
      await firstPromise;
      return { ok: true, artifactName: "first.apk" };
    },
  });

  queue.enqueue({
    projectName: "First",
    packageName: "com.novabuilder.first",
    target: "apk",
    archiveBuffer: Buffer.from("1"),
  });
  const second = queue.enqueue({
    projectName: "Second",
    packageName: "com.novabuilder.second",
    target: "aab",
    archiveBuffer: Buffer.from("2"),
  });

  const cancelled = queue.cancel(second.id);
  assert.equal(cancelled.status, "cancelled");
  releaseFirst();
  await new Promise((r) => setTimeout(r, 30));
  assert.equal(queue.getJob(second.id).status, "cancelled");
});

test("BuildJobQueue enforces timeout and marks job failed", async () => {
  const queue = new BuildJobQueue({
    maxConcurrent: 1,
    jobTimeoutMs: 1000,
    workerFn: async ({ signal }) =>
      new Promise((resolve) => {
        signal.addEventListener("abort", () => resolve({ ok: false, error: "Aborted" }), { once: true });
      }),
  });

  const job = queue.enqueue({
    projectName: "Slow",
    packageName: "com.novabuilder.slow",
    target: "apk",
    archiveBuffer: Buffer.from("slow"),
  });
  await new Promise((r) => setTimeout(r, 1150));
  const finished = queue.getJob(job.id);
  assert.equal(finished.status, "failed");
  assert.equal(finished.errorCode, "TIMEOUT");
});

test("safeJoin rejects zip-slip traversal paths", () => {
  const root = path.resolve("/tmp/nova-safe-test");
  assert.throws(() => safeJoin(root, "../../etc/passwd"));
  assert.throws(() => safeJoin(root, "app/../../../secret.key"));
  const ok = safeJoin(root, "app/src/main/AndroidManifest.xml");
  assert.ok(ok.startsWith(root + path.sep));
});
