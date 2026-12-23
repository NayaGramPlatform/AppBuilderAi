const fs = require("node:fs");
const fsp = require("node:fs/promises");
const os = require("node:os");
const path = require("node:path");
const crypto = require("node:crypto");
const { spawn, spawnSync } = require("node:child_process");

const ARTIFACT_DIR = path.resolve(process.env.ARTIFACT_DIR || path.join(os.tmpdir(), "nova-builder-artifacts"));
const MAX_EXTRACT_BYTES = 25 * 1024 * 1024;
const MAX_EXTRACT_FILES = 300;

function detectToolchain() {
  const sdkRoot = process.env.ANDROID_SDK_ROOT || process.env.ANDROID_HOME || "";
  const androidSdkAvailable = Boolean(sdkRoot && fs.existsSync(sdkRoot));

  const gradleCheck = spawnSync("gradle", ["--version"], {
    shell: false,
    timeout: 5000,
    stdio: "ignore",
  });
  const gradleAvailable = gradleCheck.status === 0;

  return {
    androidSdkAvailable,
    gradleAvailable,
    sdkRoot: androidSdkAvailable ? sdkRoot : null,
  };
}

function sha256File(filePath) {
  return new Promise((resolve, reject) => {
    const hash = crypto.createHash("sha256");
    const stream = fs.createReadStream(filePath);
    stream.on("data", (chunk) => hash.update(chunk));
    stream.on("end", () => resolve(hash.digest("hex")));
    stream.on("error", reject);
  });
}

function safeJoin(rootDir, entryName) {
  const normalized = entryName.replace(/\\/g, "/").replace(/^\/+/, "");
  if (!normalized || normalized.split("/").includes("..")) {
    throw new Error(`Unsafe archive path rejected: ${entryName}`);
  }
  const resolved = path.resolve(rootDir, normalized);
  if (!resolved.startsWith(path.resolve(rootDir) + path.sep)) {
    throw new Error(`Archive path escaped workspace: ${entryName}`);
  }
  return resolved;
}

function extractZipWithUnzip(zipPath, targetDir, signal) {
  return new Promise((resolve, reject) => {
    // List entries first to verify count and reject zip-slip before extracting.
    const listProc = spawn("unzip", ["-Z1", zipPath], { shell: false });
    let listOut = "";
    let listErr = "";
    listProc.stdout.on("data", (d) => {
      listOut += d.toString("utf8");
    });
    listProc.stderr.on("data", (d) => {
      listErr += d.toString("utf8");
    });
    listProc.on("error", () =>
      reject(Object.assign(new Error("Host utility 'unzip' is not installed on build worker."), { code: "TOOLCHAIN_UNAVAILABLE" }))
    );
    listProc.on("close", (code) => {
      if (code !== 0) {
        return reject(new Error(`Invalid ZIP archive: ${listErr.trim() || `exit ${code}`}`));
      }
      const entries = listOut.split(/\r?\n/).filter(Boolean);
      if (entries.length > MAX_EXTRACT_FILES) {
        return reject(new Error(`Archive contains too many entries (${entries.length} > ${MAX_EXTRACT_FILES}).`));
      }
      try {
        for (const entry of entries) {
          safeJoin(targetDir, entry);
        }
      } catch (err) {
        return reject(err);
      }

      const extProc = spawn("unzip", ["-o", "-q", zipPath, "-d", targetDir], { shell: false });
      const onAbort = () => extProc.kill("SIGTERM");
      signal.addEventListener("abort", onAbort, { once: true });
      extProc.on("close", (extCode) => {
        signal.removeEventListener("abort", onAbort);
        if (signal.aborted) return reject(new Error("Extraction cancelled."));
        if (extCode !== 0) return reject(new Error(`Archive extraction failed (exit ${extCode}).`));
        resolve(entries.length);
      });
    });
  });
}

function runCommand(cmd, args, { cwd, env, signal, onLog }) {
  return new Promise((resolve, reject) => {
    const child = spawn(cmd, args, {
      cwd,
      env,
      shell: false,
      stdio: ["ignore", "pipe", "pipe"],
    });
    const onAbort = () => child.kill("SIGTERM");
    signal.addEventListener("abort", onAbort, { once: true });

    child.stdout.on("data", (chunk) => {
      chunk.toString("utf8").split(/\r?\n/).forEach((line) => onLog(line));
    });
    child.stderr.on("data", (chunk) => {
      chunk.toString("utf8").split(/\r?\n/).forEach((line) => onLog(line));
    });
    child.on("error", (err) => {
      signal.removeEventListener("abort", onAbort);
      reject(err);
    });
    child.on("close", (code) => {
      signal.removeEventListener("abort", onAbort);
      resolve(code);
    });
  });
}

async function findFirstMatchingFile(dir, suffix) {
  if (!fs.existsSync(dir)) return null;
  const items = await fsp.readdir(dir, { withFileTypes: true });
  for (const item of items) {
    const full = path.join(dir, item.name);
    if (item.isDirectory()) {
      const found = await findFirstMatchingFile(full, suffix);
      if (found) return found;
    } else if (item.name.endsWith(suffix)) {
      return full;
    }
  }
  return null;
}

async function executeAndroidBuild({ job, archiveBuffer, signal, updateStatus, appendLog }) {
  if (!archiveBuffer || archiveBuffer.length === 0) {
    return { ok: false, errorCode: "EMPTY_ARCHIVE", error: "Project archive is empty." };
  }
  if (archiveBuffer.length > MAX_EXTRACT_BYTES) {
    return { ok: false, errorCode: "ARCHIVE_TOO_LARGE", error: "Project archive exceeds 25 MB limit." };
  }

  const toolchain = detectToolchain();
  if (!toolchain.androidSdkAvailable || !toolchain.gradleAvailable) {
    const missing = [
      !toolchain.androidSdkAvailable ? "Android SDK (ANDROID_SDK_ROOT)" : null,
      !toolchain.gradleAvailable ? "Gradle CLI" : null,
    ].filter(Boolean);
    return {
      ok: false,
      errorCode: "TOOLCHAIN_UNAVAILABLE",
      error: `Real APK/AAB compilation requires ${missing.join(" and ")} on the build worker.`,
    };
  }

  const workspaceDir = await fsp.mkdtemp(path.join(os.tmpdir(), `nova-build-${job.id}-`));
  const zipPath = path.join(workspaceDir, "project.zip");
  const srcDir = path.join(workspaceDir, "src");

  try {
    await fsp.mkdir(srcDir, { recursive: true });
    await fsp.writeFile(zipPath, archiveBuffer);

    updateStatus("preparing", 25, "Validating and unpacking project archive.");
    const count = await extractZipWithUnzip(zipPath, srcDir, signal);
    appendLog(`Extracted ${count} file(s) into isolated workspace.`);

    const gradleFile = path.join(srcDir, "app", "build.gradle.kts");
    if (!fs.existsSync(gradleFile)) {
      return {
        ok: false,
        errorCode: "INVALID_PROJECT",
        error: "Exported archive is missing app/build.gradle.kts.",
      };
    }

    const gradleTask = job.target === "aab" ? "bundleRelease" : "assembleDebug";
    updateStatus("building", 50, `Running Gradle task: ${gradleTask}.`);
    appendLog(`Starting isolated gradle ${gradleTask} --no-daemon`);

    // Minimal allowlisted environment — never leak BUILD_API_TOKEN or unrelated host secrets.
    const isolatedEnv = {
      PATH: process.env.PATH || "/usr/bin:/bin",
      HOME: workspaceDir,
      GRADLE_USER_HOME: path.join(workspaceDir, ".gradle"),
      ANDROID_SDK_ROOT: toolchain.sdkRoot,
      ANDROID_HOME: toolchain.sdkRoot,
      JAVA_HOME: process.env.JAVA_HOME || "",
      KEYSTORE_PATH: process.env.KEYSTORE_PATH || "",
      STORE_PASSWORD: process.env.STORE_PASSWORD || "",
      KEY_ALIAS: process.env.KEY_ALIAS || "",
      KEY_PASSWORD: process.env.KEY_PASSWORD || "",
    };

    const exitCode = await runCommand("gradle", [gradleTask, "--no-daemon", "--stacktrace"], {
      cwd: srcDir,
      env: isolatedEnv,
      signal,
      onLog: appendLog,
    });

    if (signal.aborted) {
      return { ok: false, errorCode: "CANCELLED", error: "Build cancelled." };
    }
    if (exitCode !== 0) {
      return { ok: false, errorCode: "GRADLE_FAILED", error: `Gradle ${gradleTask} exited with code ${exitCode}.` };
    }

    updateStatus("building", 88, "Packaging and checksumming output artifact.");
    const outputRoot = job.target === "aab"
      ? path.join(srcDir, "app", "build", "outputs", "bundle", "release")
      : path.join(srcDir, "app", "build", "outputs", "apk", "debug");
    const suffix = job.target === "aab" ? ".aab" : ".apk";
    const builtPath = await findFirstMatchingFile(outputRoot, suffix);
    if (!builtPath) {
      return {
        ok: false,
        errorCode: "ARTIFACT_MISSING",
        error: `Gradle finished, but no ${suffix} artifact was found.`,
      };
    }

    await fsp.mkdir(ARTIFACT_DIR, { recursive: true });
    const artifactName = `${job.packageName.replace(/[^a-zA-Z0-9._-]/g, "_")}-${job.target}-${job.id}${suffix}`;
    const storedPath = path.join(ARTIFACT_DIR, artifactName);
    await fsp.copyFile(builtPath, storedPath);
    const sha256 = await sha256File(storedPath);

    return {
      ok: true,
      artifactName,
      artifactFilePath: storedPath,
      artifactSha256: sha256,
      message: `${job.target.toUpperCase()} compiled successfully (${artifactName}).`,
    };
  } finally {
    // Always clean up temporary project workspace so user code never lingers on worker disk.
    await fsp.rm(workspaceDir, { recursive: true, force: true }).catch(() => {});
  }
}

module.exports = {
  detectToolchain,
  executeAndroidBuild,
  safeJoin,
  ARTIFACT_DIR,
};
