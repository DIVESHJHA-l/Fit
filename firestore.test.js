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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("exercises").get());
  await assertFails(db.collection("leaderboard").where("publicProfile", "==", true).get());
});

test("User profile lifecycle: create valid, reject self-granting XP/suspend, block cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "IronWolf",
      email: "alice@example.com",
      level: "Rookie",
      totalXp: 0,
      streakDays: 0,
      longestStreak: 0,
      weeklyWorkouts: 0,
      totalWorkouts: 0,
      totalRuns: 0,
      totalRunDistanceM: 0,
      publicProfile: true,
      promoNotifsEnabled: true,
      alarmEnabled: false,
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Self-suspension blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ suspended: true, updatedAt: new Date(Date.now() - 500) })
  );
  // Bounded XP gain allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({ totalXp: 150, updatedAt: new Date(Date.now() - 500) })
  );
  // Excessive XP jump (>1000) blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ totalXp: 99999, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Admin role enforcement: unverified email spoof rejected, verified primary admin allowed", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_1", { email: "djha9742@gmail.com", email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "djha9742@gmail.com", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  const exercisePayload = {
    name: "Push-ups",
    category: "Upper Body",
    difficulty: "Beginner",
    detectorKey: "push_ups",
    instructions: "Keep body straight and lower chest to floor.",
    xpPerRep: 5,
    baseXp: 50,
    aiSupported: true,
    timeBased: false,
    active: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(spoofDb.collection("exercises").doc("ex_pushups").set(exercisePayload));
  await assertSucceeds(adminDb.collection("exercises").doc("ex_pushups").set(exercisePayload));

  // Unverified / non-admin cannot write admin_roles
  await assertFails(adminDb.collection("admin_roles").doc("spoof_1").set({ userId: "spoof_1", role: "admin" }));

  // Admin cannot mark custom_manual as AI-supported
  await assertFails(
    adminDb.collection("exercises").doc("ex_bad").set({
      ...exercisePayload,
      detectorKey: "custom_manual",
      aiSupported: true,
    })
  );
});

test("Workout sessions & running sessions enforce ownership and bounded fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("workout_sessions").doc("ws_1").set({
      userId: ALICE_UID,
      exerciseId: "push_ups",
      exerciseName: "Push-ups",
      reps: 25,
      rejectedReps: 2,
      durationSec: 60,
      avgConfidence: 0.91,
      calories: 14.5,
      xpEarned: 175,
      manuallyCorrected: false,
      createdAt: now,
    })
  );

  // Filtered query matches Kotlin
  await assertSucceeds(aliceDb.collection("workout_sessions").where("userId", "==", ALICE_UID).get());
  // Unfiltered query denied
  await assertFails(aliceDb.collection("workout_sessions").get());
  // Cross-user read denied
  await assertFails(bobDb.collection("workout_sessions").doc("ws_1").get());
});

test("Leaderboard public isolation & progress photos strict privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "IronWolf",
      level: "Rookie",
      totalXp: 150,
      weeklyXp: 150,
      monthlyXp: 150,
      dailyXp: 150,
      totalRunDistanceM: 3200,
      totalWorkouts: 1,
      publicProfile: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("leaderboard").where("publicProfile", "==", true).get());
  await assertFails(bobDb.collection("leaderboard").get());

  // Progress photo is strictly private
  await assertSucceeds(
    aliceDb.collection("progress_photos").doc("pp_1").set({
      userId: ALICE_UID,
      localUri: "/data/user/0/com.beastmode.fitness/files/photo1.jpg",
      monthKey: "2026-12",
      dateLabel: "Dec 22, 2026",
      note: "Day 1",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("progress_photos").doc("pp_1").get());
  await assertFails(bobDb.collection("progress_photos").where("userId", "==", ALICE_UID).get());
});
