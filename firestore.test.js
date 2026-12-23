const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "NayaShop Demo",
    packageName: "com.nayagram.shop",
    versionName: "1.0.0",
    versionCode: 1,
    framework: "HTML_WEB",
    htmlCode: "<!DOCTYPE html><html><body><h1>Hello</h1></body></html>",
    cssCode: "body { font-family: sans-serif; }",
    jsCode: "console.log('ready');",
    themeColorHex: "#1D4ED8",
    orientation: "portrait",
    jsEnabled: true,
    zoomEnabled: false,
    fullscreenEnabled: false,
    githubRepo: "NayaGramPlatform/NovaBuilder",
    githubBranch: "main",
    splashColorHex: "#0F287A",
    secondaryColorHex: "#0891B2",
    statusBarColorHex: "#0F287A",
    navBarColorHex: "#FFFFFF",
    minSdk: 24,
    displayMode: "edge_to_edge",
    lightStatusBarIcons: false,
    signingAlias: "upload",
    signingConfigured: false,
    visualBlocksJson: "[]",
    requestedPermissions: "INTERNET,ACCESS_NETWORK_STATE",
    extraFolders: "assets,pages,components",
    status: "draft",
    iconLabel: "NB",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validBuildLogPayload(uid, projectId, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    projectId,
    buildType: "VALIDATION",
    status: "passed",
    summary: "All checks passed with 0 errors.",
    logText: "[OK] HTML structure valid\n[OK] Package name valid",
    errorCount: 0,
    warningCount: 0,
    createdAt: past,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write projects", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(
    db.collection(`users/${ALICE_UID}/projects`).doc("proj_1").set(validProjectPayload(ALICE_UID))
  );
});

test("Owner can create, list, update, and delete valid project", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection(`users/${ALICE_UID}/projects`);
  await assertSucceeds(col.doc("proj_1").set(validProjectPayload(ALICE_UID)));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("proj_1").update({
      name: "NayaShop Pro",
      status: "validated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(col.doc("proj_1").delete());
});

test("Rejects cross-user access, ghost fields, immutable mutation, and invalid payloads", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore()
      .collection(`users/${BOB_UID}/projects`).doc("bob_proj")
      .set(validProjectPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/projects`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/projects`).doc("bob_proj").get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/projects`).doc("bob_proj").update({ name: "Hijack" })
  );

  const aliceCol = aliceDb.collection(`users/${ALICE_UID}/projects`);
  // Ghost field / @DocumentId `id` injection rejected
  await assertFails(
    aliceCol.doc("proj_bad_1").set(validProjectPayload(ALICE_UID, { id: "proj_bad_1" }))
  );
  // Spoofed userId rejected
  await assertFails(
    aliceCol.doc("proj_bad_2").set(validProjectPayload(BOB_UID))
  );
  // Future timestamp rejected
  await assertFails(
    aliceCol.doc("proj_bad_3").set(validProjectPayload(ALICE_UID, {
      createdAt: new Date(Date.now() + 60000),
    }))
  );
  // Invalid hex color rejected
  await assertFails(
    aliceCol.doc("proj_bad_4").set(validProjectPayload(ALICE_UID, { themeColorHex: "blue" }))
  );
  // Invalid Phase 02 splashColorHex rejected
  await assertFails(
    aliceCol.doc("proj_bad_5").set(validProjectPayload(ALICE_UID, { splashColorHex: "navy" }))
  );
  // Invalid Phase 02 githubBranch rejected
  await assertFails(
    aliceCol.doc("proj_bad_6").set(validProjectPayload(ALICE_UID, { githubBranch: "bad branch name!!" }))
  );
  // Invalid Phase 03 secondaryColorHex rejected
  await assertFails(
    aliceCol.doc("proj_bad_7").set(validProjectPayload(ALICE_UID, { secondaryColorHex: "cyan" }))
  );
  // Invalid Phase 03 statusBarColorHex rejected
  await assertFails(
    aliceCol.doc("proj_bad_8").set(validProjectPayload(ALICE_UID, { statusBarColorHex: "#12345" }))
  );
  // Invalid Phase 03 navBarColorHex rejected
  await assertFails(
    aliceCol.doc("proj_bad_9").set(validProjectPayload(ALICE_UID, { navBarColorHex: "white" }))
  );
  // Invalid Prompt 04 minSdk rejected (below 24 or above 35)
  await assertFails(
    aliceCol.doc("proj_bad_10").set(validProjectPayload(ALICE_UID, { minSdk: 21 }))
  );
  await assertFails(
    aliceCol.doc("proj_bad_11").set(validProjectPayload(ALICE_UID, { minSdk: 40 }))
  );
  // Invalid Prompt 04 displayMode rejected
  await assertFails(
    aliceCol.doc("proj_bad_12").set(validProjectPayload(ALICE_UID, { displayMode: "floating_hack" }))
  );
  // Oversized signingAlias rejected
  await assertFails(
    aliceCol.doc("proj_bad_13").set(validProjectPayload(ALICE_UID, { signingAlias: "a".repeat(85) }))
  );

  await assertSucceeds(aliceCol.doc("proj_imm").set(validProjectPayload(ALICE_UID)));
  // Mutating createdAt rejected
  await assertFails(
    aliceCol.doc("proj_imm").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("BuildLogs are owner-only and append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const logsCol = aliceDb.collection(`users/${ALICE_UID}/projects/proj_1/buildLogs`);

  await assertSucceeds(logsCol.doc("log_1").set(validBuildLogPayload(ALICE_UID, "proj_1")));
  await assertSucceeds(
    logsCol.doc("log_apk_ok").set(
      validBuildLogPayload(ALICE_UID, "proj_1", {
        buildType: "APK_BUILD",
        status: "completed",
        buildDurationMs: 42000,
        artifactName: "app-debug.apk",
        jobId: "job_abc123",
      })
    )
  );
  await assertSucceeds(
    logsCol.doc("log_aab_cancel").set(
      validBuildLogPayload(ALICE_UID, "proj_1", {
        buildType: "AAB_BUILD",
        status: "cancelled",
        buildDurationMs: 5100,
        jobId: "job_cancel01",
      })
    )
  );
  // Negative or oversized buildDurationMs rejected
  await assertFails(
    logsCol.doc("log_bad_dur").set(validBuildLogPayload(ALICE_UID, "proj_1", { buildDurationMs: -10 }))
  );
  await assertFails(
    logsCol.doc("log_bad_dur2").set(validBuildLogPayload(ALICE_UID, "proj_1", { buildDurationMs: 9999999 }))
  );
  await assertSucceeds(logsCol.get());
  // Updates forbidden (append-only)
  await assertFails(logsCol.doc("log_1").update({ summary: "tampered" }));
  // Cross-user read forbidden
  await assertFails(bobDb.collection(`users/${ALICE_UID}/projects/proj_1/buildLogs`).get());
  // Delete allowed for owner
  await assertSucceeds(logsCol.doc("log_1").delete());
});
