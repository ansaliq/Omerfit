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

test("Unauthenticated user cannot read or write any Gym Tracker collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").set({
      userId: ALICE_UID,
      title: "Göğüs Günü",
      muscleGroups: ["CHEST"],
      durationSeconds: 3600,
      totalVolumeKg: 4200,
      totalSets: 12,
      exercises: [],
      completedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile: owner create, partial update, immutable guards, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ahmet Yılmaz",
      email: "ahmet@example.com",
      weeklyGoalDays: 4,
      preferredUnit: "kg",
      defaultRestSeconds: 90,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyGoalDays: 5,
      defaultRestSeconds: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyGoalDays: 6,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ weeklyGoalDays: 1 }));
});

test("Workouts: valid Kotlin-aligned payload, list query, immutable createdAt, and rejection of id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Empty subcollection list must succeed for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workouts").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("workout_01").set({
      userId: ALICE_UID,
      title: "Göğüs ve Triceps",
      notes: "Harika tempo",
      muscleGroups: ["CHEST", "BICEPS", "TRICEPS"],
      durationSeconds: 3420,
      totalVolumeKg: 5400.5,
      totalSets: 14,
      exercises: [
        {
          exerciseId: "bench_press",
          exerciseName: "Bench Press",
          muscleGroup: "CHEST",
          sets: [
            { setNumber: 1, weightKg: 80.0, reps: 10, completed: true, restSeconds: 90 },
          ],
        },
      ],
      completedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject unexpected @DocumentId 'id' field in body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("workout_02").set({
      id: "workout_02",
      userId: ALICE_UID,
      title: "Bad Workout",
      muscleGroups: ["BACK"],
      durationSeconds: 1800,
      totalVolumeKg: 2000,
      totalSets: 8,
      exercises: [],
      completedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("workout_01").update({
      title: "Göğüs ve Triceps (Güncel)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("workout_01").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").doc("workout_01").delete());
});

test("Personal records, measurements, custom exercises, and Huawei Health preferences enforce bounds and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  // Personal record doc id must match exerciseId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personal_records").doc("bench_press").set({
      userId: ALICE_UID,
      exerciseId: "bench_press",
      exerciseName: "Bench Press",
      muscleGroup: "CHEST",
      maxWeightKg: 100.0,
      repsAtMaxWeight: 5,
      estimatedOneRepMaxKg: 116.7,
      workoutId: "workout_01",
      previousMaxWeightKg: 95.0,
      maxTotalReps: 32,
      previousMaxTotalReps: 28,
      previousEstimatedOneRepMaxKg: 110.8,
      lastRecordKind: "BOTH",
      achievedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personal_records").doc("bench_press").update({
      maxWeightKg: 105.0,
      previousMaxWeightKg: 100.0,
      maxTotalReps: 36,
      previousMaxTotalReps: 32,
      lastRecordKind: "BOTH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("personal_records").doc("wrong_id").set({
      userId: ALICE_UID,
      exerciseId: "bench_press",
      exerciseName: "Bench Press",
      muscleGroup: "CHEST",
      maxWeightKg: 100.0,
      repsAtMaxWeight: 5,
      estimatedOneRepMaxKg: 116.7,
      achievedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Body measurement with valid bounds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("measurements").doc("m_1").set({
      userId: ALICE_UID,
      weightKg: 78.5,
      bodyFatPercent: 15.2,
      waistCm: 82.0,
      createdAt: past,
      updatedAt: past,
      measuredAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("measurements").doc("m_bad").set({
      userId: ALICE_UID,
      weightKg: 5.0, // Below min 20kg
      createdAt: past,
      updatedAt: past,
      measuredAt: past,
    })
  );

  // Custom exercise
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_exercises").doc("ce_1").set({
      userId: ALICE_UID,
      name: "Kablolu Göğüs Sıkıştırma",
      muscleGroup: "CHEST",
      equipment: "Kablo İstasyonu",
      description: "Göğüs iç hattını hedefleyen izolasyon hareketi.",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Huawei Health integration preferences — cannot fake CONNECTED status
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("integrations").doc("huawei_health").set({
      userId: ALICE_UID,
      connectionStatus: "AWAITING_APPROVAL",
      syncWorkoutsEnabled: true,
      syncActivityEnabled: false,
      syncBodyMetricsEnabled: true,
      syncHeartRateEnabled: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("integrations").doc("huawei_health").update({
      connectionStatus: "CONNECTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("integrations").doc("huawei_health").get());
});

test("Active workout draft: owner create, auto-save update, resume read, delete, and cross-user denial", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 8000);
  const startMillis = Date.now() - 120000;

  const draftRef = aliceDb.collection("users").doc(ALICE_UID).collection("active_workout").doc("current");

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("active_workout").doc("current").get());

  // Only doc id 'current' allowed
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("active_workout").doc("other_id").set({
      userId: ALICE_UID,
      title: "Göğüs",
      notes: "",
      startTimeMillis: startMillis,
      exercises: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Owner create valid Kotlin-aligned draft
  await assertSucceeds(
    draftRef.set({
      userId: ALICE_UID,
      sessionId: "sess_abc123",
      title: "Göğüs & Triceps",
      notes: "Isınma tamam",
      startTimeMillis: startMillis,
      exercises: [
        {
          localId: "ex_local_1",
          exerciseId: "bench_press",
          exerciseName: "Bench Press",
          muscleGroup: "CHEST",
          sets: [
            { localId: "s_1", setNumber: 1, weightText: "40", repsText: "12", completed: true, restSeconds: 90 },
            { localId: "s_2", setNumber: 2, weightText: "50", repsText: "10", completed: false, restSeconds: 90 },
          ],
        },
      ],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Owner resume read
  await assertSucceeds(draftRef.get());

  // Owner auto-save partial update (preserving createdAt)
  await assertSucceeds(
    draftRef.update({
      title: "Göğüs & Triceps",
      notes: "Tempo iyi",
      startTimeMillis: startMillis,
      exercises: [
        {
          localId: "ex_local_1",
          exerciseId: "bench_press",
          exerciseName: "Bench Press",
          muscleGroup: "CHEST",
          sets: [
            { localId: "s_1", setNumber: 1, weightText: "40", repsText: "12", completed: true, restSeconds: 90 },
            { localId: "s_2", setNumber: 2, weightText: "50", repsText: "10", completed: true, restSeconds: 90 },
            { localId: "s_3", setNumber: 3, weightText: "60", repsText: "8", completed: false, restSeconds: 90 },
          ],
        },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    draftRef.update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 500),
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("active_workout").doc("current").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("active_workout").doc("current").delete());

  // Owner delete after completion or discard
  await assertSucceeds(draftRef.delete());
  // Deleting again (idempotent batch delete on nonexistent doc) succeeds
  await assertSucceeds(draftRef.delete());
});

