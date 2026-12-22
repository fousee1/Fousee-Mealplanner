const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid";
const BOB = "bob_uid";
const EVE = "eve_uid";
const HH_ID = "hh_alice_123";
const INVITE = "K7M3P9";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated users cannot read or write profiles, invites, or households", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("invites").doc(INVITE).get());
  await assertFails(db.collection("households").doc(HH_ID).get());
  await assertFails(db.collection("households").doc(HH_ID).collection("data").doc("plan").get());
});

test("User profile is private to owner and blocks cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Alice",
      email: "alice@example.com",
      householdId: HH_ID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ householdId: "evil" }));
});

test("Household create, invite lookup, spouse join with code, and data doc sync", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const eveDb = testEnv.authenticatedContext(EVE).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("households").doc(HH_ID).set({
      ownerId: ALICE,
      name: "Our Kitchen",
      inviteCode: INVITE,
      memberUids: [ALICE],
      energy: 6,
      weekStart: "2026-12-21",
      stores: ["Superstore", "Walmart"],
      priceMatchStores: ["Food Basics", "FreshCo", "No Frills"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("invites").doc(INVITE).set({
      ownerId: ALICE,
      householdId: HH_ID,
      createdAt: now,
    })
  );

  // Eve cannot read household or data docs
  await assertFails(eveDb.collection("households").doc(HH_ID).get());
  await assertFails(eveDb.collection("households").doc(HH_ID).collection("data").doc("plan").get());

  // Eve cannot join with wrong invite code
  await assertFails(
    eveDb.collection("households").doc(HH_ID).update({
      memberUids: [ALICE, EVE],
      lastJoinCode: "WRONG1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob looks up exact invite code and joins
  await assertSucceeds(bobDb.collection("invites").doc(INVITE).get());
  await assertFails(bobDb.collection("invites").get()); // list blocked
  await assertSucceeds(
    bobDb.collection("households").doc(HH_ID).update({
      memberUids: [ALICE, BOB],
      lastJoinCode: INVITE,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Both Alice and Bob can read/write household data docs
  await assertSucceeds(
    aliceDb.collection("households").doc(HH_ID).collection("data").doc("plan").set({
      updatedBy: ALICE,
      updatedAt: new Date(Date.now() - 1000),
      weekStart: "2026-12-21",
      energy: 7,
      lastEnergyPromptWeek: "2026-12-21",
      items: [{ day: "Sun", mealId: "s1", servings: 4, cooked: false, whoIsOut: "HOME" }],
    })
  );
  await assertSucceeds(bobDb.collection("households").doc(HH_ID).collection("data").doc("plan").get());

  // Invalid docId blocked
  await assertFails(
    bobDb.collection("households").doc(HH_ID).collection("data").doc("unknown").set({
      updatedBy: BOB,
      updatedAt: new Date(Date.now() - 1000),
      items: [],
    })
  );

  // Future timestamp blocked
  await assertFails(
    bobDb.collection("households").doc(HH_ID).collection("data").doc("shopping").set({
      updatedBy: BOB,
      updatedAt: new Date(Date.now() + 60000),
      items: [],
    })
  );
});
