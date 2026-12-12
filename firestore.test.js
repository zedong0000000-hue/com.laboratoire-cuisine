const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRecipePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Rillettes de canard fermier",
    mode: "COMMERCIAL",
    category: "Bistro",
    servings: 12,
    prepMinutes: 90,
    targetTempC: 85,
    shelfLifeDays: 14,
    storageCondition: "Réfrigéré ≤ 4 °C",
    ingredientsSummary: "Cuisse de canard 1000g, Gras de canard 300g, Sel nitrité 12g, Poivre noir 4g",
    stepsSummary: "1. Cuire lentement à 85 °C à cœur.\n2. Effilocher à chaud.\n3. Refroidir rapidement sous 4 °C en moins de 2h.",
    allergens: ["Sulfites"],
    approvalStatus: "DRAFT",
    complianceScore: 0,
    complianceSummary: "",
    requiredFixes: [],
    labelPreview: "",
    chefNotes: "Lot pilote pour vente en bocal.",
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user: cannot read or write recipes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("recipes").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recipes")
      .doc("rec_1")
      .set(validRecipePayload(ALICE_UID))
  );
});

test("Authenticated owner: valid Kotlin create, list, and partial update payloads succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID).collection("recipes").doc("rec_1");

  await assertSucceeds(aliceRef.set(validRecipePayload(ALICE_UID)));

  // List query matching Kotlin repository: db.collection("users").document(uid).collection("recipes")
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recipes").get()
  );

  // Action 1: Full recipe edit partial update (preserving createdAt & userId)
  await assertSucceeds(
    aliceRef.update({
      title: "Rillettes de canard fermier (Format commercial)",
      servings: 24,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Health Canada compliance approval update
  await assertSucceeds(
    aliceRef.update({
      mode: "COMMERCIAL",
      approvalStatus: "APPROVED",
      complianceScore: 96,
      complianceSummary: "Conforme aux exigences ACIA et Santé Canada.",
      requiredFixes: [],
      labelPreview: "Ingrédients : Cuisse de canard, Gras de canard, Sel nitrité, Poivre noir. Contient : Sulfites.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Security & schema validation: reject ghost fields, @DocumentId `id`, future timestamps, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recipesCol = aliceDb.collection("users").doc(ALICE_UID).collection("recipes");

  // Reject `@DocumentId` id field stored inside body
  await assertFails(
    recipesCol.doc("rec_bad_id").set(validRecipePayload(ALICE_UID, { id: "rec_bad_id" }))
  );

  // Reject ghost field
  await assertFails(
    recipesCol.doc("rec_ghost").set(validRecipePayload(ALICE_UID, { isVerified: true }))
  );

  // Reject invalid mode enum
  await assertFails(
    recipesCol.doc("rec_bad_mode").set(validRecipePayload(ALICE_UID, { mode: "PUBLIC" }))
  );

  // Reject tampered future timestamp
  await assertFails(
    recipesCol
      .doc("rec_future")
      .set(validRecipePayload(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) }))
  );

  // Create valid doc, then verify immutable fields cannot change
  await assertSucceeds(recipesCol.doc("rec_valid").set(validRecipePayload(ALICE_UID)));
  await assertFails(
    recipesCol.doc("rec_valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    recipesCol.doc("rec_valid").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot access or modify Bob's recipes", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("recipes")
      .doc("bob_rec")
      .set(validRecipePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobRef = aliceDb.collection("users").doc(BOB_UID).collection("recipes").doc("bob_rec");

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("recipes").get());
  await assertFails(bobRef.get());
  await assertFails(bobRef.set(validRecipePayload(ALICE_UID)));
  await assertFails(bobRef.update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobRef.delete());
});
