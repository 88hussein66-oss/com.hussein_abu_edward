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
const OWNER_UID = "owner_hussein";
const OWNER_EMAIL = "88hussein66@gmail.com";
const OTHER_UID = "other_user";
const OTHER_EMAIL = "someone_else@gmail.com";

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
      updatedBy: OWNER_UID,
    });
    await db.collection("admin_secrets").doc("master").set({
      passcodeSha256: sha256Hex("SamplePass1"),
      updatedBy: OWNER_UID,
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
      updatedBy: OWNER_UID,
    })
  );
});

test("Admin secrets are NEVER readable even by bootstrapped owner or verified admin", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admin_secrets").doc("master").set({
      passcodeSha256: sha256Hex("Secret1234"),
      updatedBy: OWNER_UID,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(ownerDb.collection("admin_secrets").doc("master").get());
  await assertFails(ownerDb.collection("admin_secrets").get());
});

test("Bootstrapped owner initializes remote password; non-owner cannot claim initial setup", async () => {
  const hash = sha256Hex("MyStrongPass99");
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(
    otherDb.collection("admin_secrets").doc("master").set({
      passcodeSha256: hash,
      updatedBy: OTHER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    ownerDb.collection("admin_secrets").doc("master").set({
      passcodeSha256: hash,
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("admin_sessions").doc(OWNER_UID).set({
      uid: OWNER_UID,
      email: OWNER_EMAIL,
      attemptSha256: hash,
      verifiedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("public_config").doc("admin_meta").set({
      hasPasswordConfigured: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-owner cannot overwrite admin_secrets/master without a verified session
  await assertSucceeds(ownerDb.collection("admin_sessions").doc(OWNER_UID).delete());
  await assertFails(
    otherDb.collection("admin_secrets").doc("master").set({
      passcodeSha256: sha256Hex("OverwriteAttempt"),
      updatedBy: OTHER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified owner email has direct admin access; non-owner requires SHA-256 session invalidated on rotation", async () => {
  const initialHash = sha256Hex("PassCode2026");
  const rotatedHash = sha256Hex("NewPassCode2027");

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admin_secrets").doc("master").set({
      passcodeSha256: initialHash,
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();

  // Approved verified owner can directly update social_settings and admin_meta even without an admin_sessions doc
  await assertSucceeds(
    ownerDb.collection("public_config").doc("social_settings").set({
      socialLinks: [
        { id: "tg", platform: "TELEGRAM", title: "تيليجرام", url: "https://t.me/test", isVisible: true },
      ],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "sky_quill",
      updatedAt: new Date(Date.now() - 1000),
      updatedBy: OWNER_UID,
    })
  );
  await assertSucceeds(
    ownerDb.collection("public_config").doc("admin_meta").set({
      hasPasswordConfigured: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid appIconId outside allowlist must still be rejected even for owner
  await assertFails(
    ownerDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "malicious_icon_id",
      updatedAt: new Date(Date.now() - 1000),
      updatedBy: OWNER_UID,
    })
  );

  // Non-owner with wrong password hash must fail
  await assertFails(
    otherDb.collection("admin_sessions").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: OTHER_EMAIL,
      attemptSha256: sha256Hex("WrongPassword"),
      verifiedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-owner cannot update social_settings without verified session
  await assertFails(
    otherDb.collection("public_config").doc("social_settings").update({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "default",
      updatedAt: new Date(Date.now() - 1000),
      updatedBy: OTHER_UID,
    })
  );

  // Correct password hash unlocks admin_sessions/{otherUid}
  await assertSucceeds(
    otherDb.collection("admin_sessions").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: OTHER_EMAIL,
      attemptSha256: initialHash,
      verifiedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-owner with verified session can update social_settings
  await assertSucceeds(
    otherDb.collection("public_config").doc("social_settings").update({
      socialLinks: [
        { id: "tg", platform: "TELEGRAM", title: "تيليجرام", url: "https://t.me/test", isVisible: true },
      ],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "emerald_book",
      updatedAt: new Date(Date.now() - 900),
      updatedBy: OTHER_UID,
    })
  );

  // Approved owner rotates password in admin_secrets/master directly
  await assertSucceeds(
    ownerDb.collection("admin_secrets").doc("master").update({
      passcodeSha256: rotatedHash,
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Non-owner's old session automatically becomes invalid after rotation!
  await assertFails(
    otherDb.collection("public_config").doc("social_settings").update({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "crimson_crest",
      updatedAt: new Date(Date.now() - 500),
      updatedBy: OTHER_UID,
    })
  );

  // Approved owner retains direct access even after password rotation
  await assertSucceeds(
    ownerDb.collection("public_config").doc("social_settings").update({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "royal_indigo",
      updatedAt: new Date(Date.now() - 400),
      updatedBy: OWNER_UID,
    })
  );
});

test("Cross-user session hijack and unverified email are rejected", async () => {
  const secretHash = sha256Hex("KnownSecret");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admin_secrets").doc("master").set({
      passcodeSha256: secretHash,
      updatedBy: OWNER_UID,
    });
  });

  const unverifiedOwnerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedOwnerDb.collection("admin_sessions").doc(OWNER_UID).set({
      uid: OWNER_UID,
      attemptSha256: secretHash,
    })
  );
  await assertFails(
    unverifiedOwnerDb.collection("public_config").doc("social_settings").set({
      socialLinks: [],
      githubRepo: "88hussein66-oss/com.hussein_abu_edward",
      appIconId: "default",
      updatedBy: OWNER_UID,
    })
  );

  const bobDb = testEnv.authenticatedContext(OTHER_UID, {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();
  // Bob cannot read or overwrite owner's session
  await assertFails(bobDb.collection("admin_sessions").doc(OWNER_UID).get());
  await assertFails(
    bobDb.collection("admin_sessions").doc(OWNER_UID).set({
      uid: OWNER_UID,
      attemptSha256: secretHash,
    })
  );
  // Arbitrary collection denied
  await assertFails(bobDb.collection("other_collection").doc("x").get());
});
