const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farmer_123";
const BOB_UID = "bob_farmer_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    farmerName: "Ramesh Patel",
    email: "ramesh@farm.org",
    phone: "+91-9876543210",
    locationName: "Anand, Gujarat",
    latitude: 22.5645,
    longitude: 72.9289,
    farmSize: 4.5,
    farmSizeUnit: "acres",
    primarySoilType: "loamy",
    irrigationType: "Drip Irrigation",
    farmingFocus: "Mixed Farming",
    experienceYears: 12,
    profileCompleted: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSoilAnalysisPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    plotName: "North Creek Plot",
    plotArea: 2.5,
    areaUnit: "acres",
    soilType: "loamy",
    ph: 6.6,
    nitrogen: 68.0,
    phosphorus: 40.0,
    potassium: 52.0,
    moisture: 48.0,
    organicCarbon: 0.85,
    season: "Kharif",
    locationName: "Anand, Gujarat",
    weatherTempC: 28.4,
    weatherHumidity: 64,
    weatherRainMm: 14.5,
    topCrop: "Maize (Corn)",
    topCropScore: 92,
    recommendedCrops: ["Maize (Corn)", "Soybean", "Cotton"],
    fertilizerSummary: "Urea 62 kg, DAP 34 kg, MOP 18 kg for 2.5 acres",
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

test("Unauthenticated user: cannot read or write profiles or soil analyses", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("soilAnalyses").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("soilAnalyses")
      .doc("analysis_1")
      .set(validSoilAnalysisPayload(ALICE_UID))
  );
});

test("Owner: can create, read, and partially update FarmerProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Partial update mirroring FarmerProfile.toUpdateMap()
  await assertSucceeds(
    profileRef.update({
      farmerName: "Ramesh K. Patel",
      locationName: "Vadodara, Gujarat",
      farmSize: 6.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field injection ("Shadow Update")
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject tampering with immutable createdAt
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      farmerName: "Future Farmer",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner: can create, list on empty/populated subcollection, and delete SoilAnalysisRecord", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const analysesCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("soilAnalyses");

  // Empty subcollection list must succeed
  await assertSucceeds(analysesCol.get());

  // Create valid analysis record (no "id" key in payload)
  await assertSucceeds(
    analysesCol.doc("analysis_1").set(validSoilAnalysisPayload(ALICE_UID))
  );

  await assertSucceeds(analysesCol.get());
  await assertSucceeds(analysesCol.doc("analysis_1").get());
  await assertSucceeds(analysesCol.doc("analysis_1").delete());

  // Reject payload containing @DocumentId "id" key
  await assertFails(
    analysesCol
      .doc("analysis_2")
      .set(validSoilAnalysisPayload(ALICE_UID, { id: "analysis_2" }))
  );

  // Reject out-of-range pH
  await assertFails(
    analysesCol
      .doc("analysis_3")
      .set(validSoilAnalysisPayload(ALICE_UID, { ph: 12.5 }))
  );
});

test("Cross-user isolation: Alice cannot access or mutate Bob's profile or soil analyses", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .set(validProfilePayload(BOB_UID, { farmerName: "Bob Farmer" }));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("soilAnalyses")
      .doc("bob_log_1")
      .set(validSoilAnalysisPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ farmerName: "Hijacked" })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("soilAnalyses").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("soilAnalyses")
      .doc("bob_log_1")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("soilAnalyses")
      .doc("bob_log_1")
      .delete()
  );
});
