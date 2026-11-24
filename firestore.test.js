const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_ibrahim_uid";
const ADMIN_EMAIL = "ibrahim.abdo.9977799@gmail.com";
const OTHER_UID = "player_other_uid";
const OTHER_EMAIL = "player@example.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPromoPayload(overrides = {}) {
  const nowPast = new Date(Date.now() - 2000);
  return {
    code: "METRO2026",
    titleAr: "هدية الافتتاح",
    titleEn: "Launch Gift",
    active: true,
    coins: 5000,
    keys: 10,
    mysteryBoxes: 2,
    goldenBoxes: 1,
    diamondBoxes: 0,
    hoverboards: 15,
    scoreBoosters: 3,
    headstarts: 3,
    maxUses: 100,
    createdBy: ADMIN_UID,
    createdAt: nowPast,
    updatedAt: nowPast,
    ...overrides,
  };
}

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

test("Unauthenticated user cannot read or write promo_codes or redemptions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("promo_codes").get());
  await assertFails(
    unauthDb.collection("promo_codes").doc("METRO2026").set(validPromoPayload())
  );
  await assertFails(
    unauthDb.collection("promo_codes").doc("METRO2026").collection("redemptions").get()
  );
});

test("Non-admin authenticated user cannot read or write promo_codes", async () => {
  const otherDb = testEnv
    .authenticatedContext(OTHER_UID, {
      email: OTHER_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertFails(otherDb.collection("promo_codes").get());
  await assertFails(
    otherDb.collection("promo_codes").doc("METRO2026").set(validPromoPayload({ createdBy: OTHER_UID }))
  );
});

test("Spoofed admin email with email_verified=false is rejected", async () => {
  const spoofedDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofedDb.collection("promo_codes").get());
  await assertFails(
    spoofedDb.collection("promo_codes").doc("METRO2026").set(validPromoPayload())
  );
});

test("Verified admin can create, list, get, partially update, and delete promo codes", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const payload = validPromoPayload();
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("METRO2026").set(payload)
  );

  // Create with optional expiresAt timestamp
  const withExpiry = validPromoPayload({
    code: "VIP-7DAYS",
    expiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000),
  });
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("VIP-7DAYS").set(withExpiry)
  );

  // List & Get
  await assertSucceeds(adminDb.collection("promo_codes").get());
  await assertSucceeds(adminDb.collection("promo_codes").doc("METRO2026").get());

  // Partial toggle active update
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("METRO2026").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full editable field update preserving code, createdBy, createdAt
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("METRO2026").update({
      titleAr: "هدية محدثة",
      titleEn: "Updated Gift",
      coins: 10000,
      expiresAt: new Date(Date.now() + 86400000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("METRO2026").delete()
  );
});

test("Validation rejects invalid code IDs, ghost fields, immutable mutations, and future createdAt", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Lowercase or too short code ID rejected
  await assertFails(
    adminDb.collection("promo_codes").doc("ab").set(validPromoPayload({ code: "ab" }))
  );
  await assertFails(
    adminDb.collection("promo_codes").doc("metro2026").set(validPromoPayload({ code: "metro2026" }))
  );

  // Mismatched code field vs docId rejected
  await assertFails(
    adminDb.collection("promo_codes").doc("METRO2026").set(validPromoPayload({ code: "OTHER999" }))
  );

  // Shadow/ghost field rejected
  await assertFails(
    adminDb
      .collection("promo_codes")
      .doc("GHOST123")
      .set(validPromoPayload({ code: "GHOST123", isAdminOverride: true }))
  );

  // Negative coins rejected
  await assertFails(
    adminDb
      .collection("promo_codes")
      .doc("NEG123")
      .set(validPromoPayload({ code: "NEG123", coins: -10 }))
  );

  // Future createdAt timestamp rejected
  await assertFails(
    adminDb
      .collection("promo_codes")
      .doc("FUTURE123")
      .set(validPromoPayload({ code: "FUTURE123", createdAt: new Date(Date.now() + 60000) }))
  );

  // Setup valid doc to test immutable updates
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("LOCKED123").set(validPromoPayload({ code: "LOCKED123" }))
  );

  // Cannot mutate createdAt
  await assertFails(
    adminDb.collection("promo_codes").doc("LOCKED123").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate createdBy
  await assertFails(
    adminDb.collection("promo_codes").doc("LOCKED123").update({
      createdBy: OTHER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified admin can list and get redemptions subcollection; non-admin cannot", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("promo_codes").doc("METRO2026").set(validPromoPayload());
    await db
      .collection("promo_codes")
      .doc("METRO2026")
      .collection("redemptions")
      .doc("player_01")
      .set({
        uid: "player_01",
        playerName: "أحمد",
        redeemedAt: new Date(Date.now() - 5000),
      });
  });

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("promo_codes").doc("METRO2026").collection("redemptions").get()
  );
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("METRO2026").collection("redemptions").doc("player_01").get()
  );

  const otherDb = testEnv
    .authenticatedContext(OTHER_UID, {
      email: OTHER_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertFails(
    otherDb.collection("promo_codes").doc("METRO2026").collection("redemptions").get()
  );
});
