const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_user";
const ADMIN_EMAIL = "88hussein66@gmail.com";
const OTHER_UID = "other_user";
const OTHER_EMAIL = "someone_else@gmail.com";
const DEFAULT_PASSWORD_HASH = sha256Hex("h1986ssein");

function sha256Hex(raw) {
  return crypto.createHash("sha256").update(raw, "utf8").digest("hex");
}

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: can get social_settings, cannot list or read admin_meta/secrets, cannot write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      updatedAt: new Date(Date.now() - 1000),
      updatedBy: ADMIN_UID,
    });
    await db.collection("admin_secrets").doc("master").set({
      passcodeSha256: sha256Hex("SamplePass1"),
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("public_config").doc("social_settings").get());
  await assertFails(unauthDb.collection("public_config").get());
  await assertFails(unauthDb.collection("public_config").doc("admin_meta").get());
  await assertFails(unauthDb.collection("admin_secrets").doc("master").get());
  await assertFails(
    unauthDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "hacked/repo",
      updatedBy: ADMIN_UID,
    })
  );
});

test("Admin secrets are NEVER readable even with a verified password session", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("admin_sessions").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      attemptSha256: DEFAULT_PASSWORD_HASH,
      verifiedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(adminDb.collection("admin_secrets").doc("master").get());
  await assertFails(adminDb.collection("admin_secrets").get());
});

test("Password-only auth: email alone grants NO access; default password unlocks session for any verified user", async () => {
  const emailUserDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();

  // Even the former owner email cannot write social_settings, admin_meta, or admin_secrets without a valid password session
  await assertFails(
    emailUserDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "sky_quill",
      updatedBy: ADMIN_UID,
    })
  );
  await assertFails(
    emailUserDb.collection("admin_secrets").doc("master").set({
      passcodeSha256: sha256Hex("BypassAttempt"),
      updatedBy: ADMIN_UID,
    })
  );

  // Wrong password fails
  await assertFails(
    otherDb.collection("admin_sessions").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: OTHER_EMAIL,
      attemptSha256: sha256Hex("WrongPassword"),
      verifiedAt: new Date(Date.now() - 1000),
    })
  );

  // Correct default password hash unlocks admin_sessions/{uid} when admin_secrets/master doesn't exist yet
  await assertSucceeds(
    otherDb.collection("admin_sessions").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: OTHER_EMAIL,
      attemptSha256: DEFAULT_PASSWORD_HASH,
      verifiedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified session can publish valid social_settings and admin_meta
  await assertSucceeds(
    otherDb.collection("public_config").doc("social_settings").set({
      socialLinks: [
        { id: "tg", platform: "TELEGRAM", title: "تيليجرام", url: "https://t.me/test", isVisible: true },
      ],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "sky_quill",
      updatedAt: new Date(Date.now() - 1000),
      updatedBy: OTHER_UID,
    })
  );
  await assertSucceeds(
    otherDb.collection("public_config").doc("admin_meta").set({
      hasPasswordConfigured: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid appIconId outside allowlist must still be rejected
  await assertFails(
    otherDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "malicious_icon_id",
      updatedAt: new Date(Date.now() - 1000),
      updatedBy: OTHER_UID,
    })
  );
});

test("Rotating password into admin_secrets/master overrides default hash and invalidates old sessions", async () => {
  const rotatedHash = sha256Hex("NewPassCode2027");

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();

  // Both start with default password sessions
  await assertSucceeds(
    adminDb.collection("admin_sessions").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      attemptSha256: DEFAULT_PASSWORD_HASH,
      verifiedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    otherDb.collection("admin_sessions").doc(OTHER_UID).set({
      uid: OTHER_UID,
      attemptSha256: DEFAULT_PASSWORD_HASH,
      verifiedAt: new Date(Date.now() - 2000),
    })
  );

  // Verified admin creates admin_secrets/master with rotated hash
  await assertSucceeds(
    adminDb.collection("admin_secrets").doc("master").set({
      passcodeSha256: rotatedHash,
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Old default password hash can NO longer create a session
  await assertFails(
    otherDb.collection("admin_sessions").doc(OTHER_UID).set({
      uid: OTHER_UID,
      attemptSha256: DEFAULT_PASSWORD_HASH,
      verifiedAt: new Date(Date.now() - 500),
    })
  );

  // Old session can NO longer write social_settings
  await assertFails(
    otherDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "crimson_crest",
      updatedAt: new Date(Date.now() - 500),
      updatedBy: OTHER_UID,
    })
  );

  // Refreshing session with rotated hash succeeds and restores access
  await assertSucceeds(
    adminDb.collection("admin_sessions").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      attemptSha256: rotatedHash,
      verifiedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "royal_indigo",
      updatedAt: new Date(Date.now() - 300),
      updatedBy: ADMIN_UID,
    })
  );
});

test("Cross-user session hijack, unverified email, and legacy admin_access probe are rejected", async () => {
  const unverifiedDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedDb.collection("admin_sessions").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      attemptSha256: DEFAULT_PASSWORD_HASH,
    })
  );
  await assertFails(
    unverifiedDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "default",
      updatedBy: ADMIN_UID,
    })
  );

  const bobDb = testEnv.authenticatedContext(OTHER_UID, {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();
  // Bob cannot read or overwrite another user's session
  await assertFails(bobDb.collection("admin_sessions").doc(ADMIN_UID).get());
  await assertFails(
    bobDb.collection("admin_sessions").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      attemptSha256: DEFAULT_PASSWORD_HASH,
    })
  );

  // Removed legacy admin_access probe is strictly denied
  const verifiedDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(verifiedDb.collection("admin_access").doc("status").get());
  await assertFails(bobDb.collection("admin_access").doc("status").get());

  // Arbitrary collection denied
  await assertFails(bobDb.collection("other_collection").doc("x").get());
});
