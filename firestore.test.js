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

  // Partial update allowed fields including optional training profile fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyGoalDays: 5,
      defaultRestSeconds: 120,
      age: 28,
      heightCm: 180.5,
      weightKg: 78.0,
      experienceLevel: "INTERMEDIATE",
      availableDaysPerWeek: 4,
      workoutDurationMinutes: 60,
      trainingGoals: ["HYPERTROPHY", "STRENGTH"],
      availableEquipment: ["BARBELL", "DUMBBELL", "CABLE"],
      injuriesNotes: "Sağ omuzda hafif hassasiyet",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range training profile values
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      age: 10,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      experienceLevel: "SUPERHUMAN",
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      workoutDurationMinutes: 250,
      updatedAt: new Date(Date.now() - 800),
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

test("AI reports: owner create, partial update, reportId allowlist, and cross-user denial", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  const reportRef = aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("WEEKLY");

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("WEEKLY").get());

  // Disallow unknown report id
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("UNKNOWN").set({
      userId: ALICE_UID,
      reportType: "UNKNOWN",
      dataFingerprint: "fp_123",
      workoutCount: 3,
      headline: "Özet",
      summary: "Deneme",
      positiveTrends: [],
      negativeTrends: [],
      trainingAdjustments: [],
      focusMuscles: [],
      generatedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid create
  await assertSucceeds(
    reportRef.set({
      userId: ALICE_UID,
      reportType: "WEEKLY",
      dataFingerprint: "fp_v1_abc",
      workoutCount: 4,
      headline: "Haftalık hacim istikrarlı ilerliyor",
      summary: "Bu hafta 4 antrenman tamamlandı.",
      dataQualityNote: "",
      positiveTrends: ["Düzenli frekans korundu"],
      negativeTrends: ["Baldır çalışılmadı"],
      trainingAdjustments: ["Bacak gününe kalf hareketi eklenebilir"],
      recoveryAdvice: "Haftada 2 tam dinlenme günü planlayın.",
      focusMuscles: ["Baldır (Kalf)"],
      sourceModel: "gemini-4-hydrogen",
      generatedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Owner read and list
  await assertSucceeds(reportRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").get());

  // Valid update preserving createdAt and reportType
  await assertSucceeds(
    reportRef.update({
      dataFingerprint: "fp_v2_def",
      workoutCount: 5,
      headline: "Güncellenmiş haftalık özet",
      updatedAt: new Date(Date.now() - 1000),
      generatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating reportType
  await assertFails(
    reportRef.update({
      reportType: "MONTHLY",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("WEEKLY").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("WEEKLY").delete());

  // CONSISTENCY report type allowed
  const consistencyRef = aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("CONSISTENCY");
  await assertSucceeds(
    consistencyRef.set({
      userId: ALICE_UID,
      reportType: "CONSISTENCY",
      dataFingerprint: "fp_cons_1",
      workoutCount: 6,
      headline: "Haftalık istikrar puanı yüksek",
      summary: "Son 4 haftada düzenli antrenman yapıldı.",
      dataQualityNote: "",
      positiveTrends: ["3 hafta kesintisiz seri"],
      negativeTrends: [],
      trainingAdjustments: ["Mevcut ritmi koruyun"],
      recoveryAdvice: "Araya en az bir aktif dinlenme günü koyun.",
      focusMuscles: [],
      sourceModel: "gemini-4-hydrogen",
      generatedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(consistencyRef.delete());

  // Owner delete
  await assertSucceeds(reportRef.delete());
});

test("Smart programs: owner CRUD, status transitions, immutable guards, and cross-user denial", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 6000);

  const programsCol = aliceDb.collection("users").doc(ALICE_UID).collection("smart_programs");
  const progRef = programsCol.doc("prog_upper_lower");

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("smart_programs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("smart_programs").doc("prog_upper_lower").get());

  // Empty list allowed for owner
  await assertSucceeds(programsCol.get());

  const validDays = [
    {
      dayIndex: 0,
      dayName: "Pazartesi",
      title: "Üst Vücut A",
      isRestDay: false,
      muscleGroups: ["CHEST", "UPPER_BACK"],
      estimatedMinutes: 60,
      completed: false,
      exercises: [
        {
          id: "ex_1",
          exerciseId: "bench_press",
          exerciseName: "Bench Press",
          muscleGroup: "CHEST",
          sets: 4,
          repRange: "8-10",
          restSeconds: 90,
          suggestedWeightKg: 60.0,
          alternatives: ["Dumbbell Bench Press", "Push-up"],
          notes: "Kontrollü iniş",
        },
      ],
    },
    {
      dayIndex: 1,
      dayName: "Salı",
      title: "Dinlenme",
      isRestDay: true,
      muscleGroups: [],
      estimatedMinutes: 0,
      completed: false,
      exercises: [],
    },
  ];

  // Valid create
  await assertSucceeds(
    progRef.set({
      userId: ALICE_UID,
      name: "Hipertrofi 4 Gün",
      goalSummary: "Kas kütlesi ve kuvvet dengesi",
      experienceLevel: "INTERMEDIATE",
      daysPerWeek: 4,
      sessionDurationMinutes: 60,
      status: "ACTIVE",
      coachNotes: "İlk hafta kontrollü tempo.",
      recoveryNotes: "Haftada 3 dinlenme günü.",
      progressionGuidance: "Tüm setler rahat çıkarsa +2.5 kg önerilir.",
      days: validDays,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid status
  await assertFails(
    programsCol.doc("prog_bad_status").set({
      userId: ALICE_UID,
      name: "Bozuk Program",
      daysPerWeek: 4,
      sessionDurationMinutes: 60,
      status: "DELETED",
      days: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid experienceLevel
  await assertFails(
    programsCol.doc("prog_bad_exp").set({
      userId: ALICE_UID,
      name: "Bozuk Seviye",
      experienceLevel: "PRO_ULTRA",
      daysPerWeek: 4,
      sessionDurationMinutes: 60,
      status: "ACTIVE",
      days: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost field
  await assertFails(
    programsCol.doc("prog_ghost").set({
      userId: ALICE_UID,
      name: "Ghost Field",
      daysPerWeek: 4,
      sessionDurationMinutes: 60,
      status: "ACTIVE",
      isOfficial: true,
      days: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Owner read & list
  await assertSucceeds(progRef.get());
  await assertSucceeds(programsCol.get());

  // Valid update: pause program & update days
  await assertSucceeds(
    progRef.update({
      status: "PAUSED",
      name: "Hipertrofi 4 Gün (Duraklatıldı)",
      days: validDays,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid update: resume program
  await assertSucceeds(
    progRef.update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    progRef.update({
      name: "Tampered",
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("smart_programs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("smart_programs").doc("prog_upper_lower").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("smart_programs").doc("prog_upper_lower").update({ status: "PAUSED" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("smart_programs").doc("prog_upper_lower").delete());

  // Owner delete
  await assertSucceeds(progRef.delete());
});

test("Daily readiness logs: owner CRUD, dateKey/bounds validation, immutable guards, and cross-user denial", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const dateKey = "2026-12-20";

  const logsCol = aliceDb.collection("users").doc(ALICE_UID).collection("readiness_logs");
  const entryRef = logsCol.doc(dateKey);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("readiness_logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("readiness_logs").doc(dateKey).get());

  // Empty list allowed for owner
  await assertSucceeds(logsCol.get());

  // Invalid dateKey rejected
  await assertFails(
    logsCol.doc("not-a-date").set({
      userId: ALICE_UID,
      dateKey: "not-a-date",
      sleepHours: 7.5,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid create
  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      dateKey,
      sleepHours: 7.5,
      sleepSource: "MANUAL",
      fatigueLevel: 2,
      sorenessLevel: 3,
      energyLevel: 4,
      soreMuscles: ["CHEST", "TRICEPS"],
      notes: "Sabah dinç uyandım",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Out-of-range sleepHours and fatigueLevel rejected
  await assertFails(
    logsCol.doc("2026-12-19").set({
      userId: ALICE_UID,
      dateKey: "2026-12-19",
      sleepHours: 30.0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    entryRef.update({
      fatigueLevel: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner read & partial update preserving createdAt and dateKey
  await assertSucceeds(entryRef.get());
  await assertSucceeds(
    entryRef.update({
      sleepHours: 8.0,
      energyLevel: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating dateKey
  await assertFails(
    entryRef.update({
      dateKey: "2026-12-21",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("readiness_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("readiness_logs").doc(dateKey).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("readiness_logs").doc(dateKey).delete());

  // Owner delete
  await assertSucceeds(entryRef.delete());
});

test("Nutrition subcollections enforce owner isolation, allowlists, bounds, and immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const dateKey = "2026-12-20";

  // 1) nutrition_entries
  const entryRef = aliceDb.collection("users").doc(ALICE_UID).collection("nutrition_entries").doc("req_01");
  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      dateKey,
      mealCategory: "BREAKFAST",
      foodId: "oats_dry",
      foodName: "Yulaf Ezmesi (Kuru)",
      servingGrams: 50,
      kcal: 194.5,
      proteinG: 8.5,
      carbsG: 33.2,
      fatG: 3.5,
      fiberG: 5.3,
      sourceType: "REFERENCE_DB",
      clientRequestId: "req_01",
      notes: "Sütle",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("nutrition_entries").doc("bad_01").set({
      userId: ALICE_UID,
      dateKey,
      mealCategory: "MIDNIGHT",
      foodId: "oats_dry",
      foodName: "Yulaf",
      servingGrams: 50,
      kcal: 194.5,
      proteinG: 8.5,
      carbsG: 33.2,
      fatG: 3.5,
      fiberG: 5.3,
      sourceType: "REFERENCE_DB",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(entryRef.update({ servingGrams: 60, kcal: 233.4, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("nutrition_entries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("nutrition_entries").doc("req_01").delete());

  // 2) nutrition_days
  const dayRef = aliceDb.collection("users").doc(ALICE_UID).collection("nutrition_days").doc(dateKey);
  await assertSucceeds(
    dayRef.set({
      userId: ALICE_UID,
      dateKey,
      totalKcal: 233.4,
      totalProteinG: 10.1,
      totalCarbsG: 39.8,
      totalFatG: 4.1,
      totalFiberG: 6.4,
      waterMl: 500,
      entryCount: 1,
      waterLogs: [{ id: "wt_1", amountMl: 500, loggedAtMillis: Date.now() - 3000 }],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(dayRef.update({ dateKey: "2026-12-21", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("nutrition_days").doc(dateKey).get());

  // 3) custom_foods
  const foodRef = aliceDb.collection("users").doc(ALICE_UID).collection("custom_foods").doc("cf_ev_yemegi");
  await assertSucceeds(
    foodRef.set({
      userId: ALICE_UID,
      name: "Ev Yapımı Granola",
      category: "Özel",
      kcalPer100g: 420,
      proteinPer100g: 12,
      carbsPer100g: 55,
      fatPer100g: 16,
      fiberPer100g: 8,
      servingHintGrams: 50,
      sourceType: "USER_ESTIMATE",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_foods").doc("cf_bad").set({
      userId: ALICE_UID,
      name: "Bad",
      kcalPer100g: 2500,
      proteinPer100g: 10,
      carbsPer100g: 10,
      fatPer100g: 10,
      fiberPer100g: 1,
      sourceType: "USER_ESTIMATE",
      createdAt: past,
      updatedAt: past,
    })
  );

  // 4) saved_meals
  const mealRef = aliceDb.collection("users").doc(ALICE_UID).collection("saved_meals").doc("sm_01");
  await assertSucceeds(
    mealRef.set({
      userId: ALICE_UID,
      name: "Spor Sonrası Tabak",
      defaultCategory: "DINNER",
      items: [{ foodId: "chicken_breast_cooked", foodName: "Tavuk Göğsü", servingGrams: 150, kcalPer100g: 165, proteinPer100g: 31, carbsPer100g: 0, fatPer100g: 3.6, fiberPer100g: 0, sourceType: "REFERENCE_DB" }],
      totalKcal: 247.5,
      totalProteinG: 46.5,
      totalCarbsG: 0,
      totalFatG: 5.4,
      totalFiberG: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // 5) nutrition_settings/preferences
  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("nutrition_settings").doc("preferences");
  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      targetKcal: 2300,
      targetProteinG: 160,
      targetCarbsG: 240,
      targetFatG: 70,
      targetFiberG: 32,
      targetWaterMl: 2800,
      dietaryPreferences: ["HIGH_PROTEIN"],
      foodAllergies: "laktoz",
      mealPreferences: "3 ana + 1 ara öğün",
      createdAt: past,
      updatedAt: past,
    })
  );
  // Reject extreme unsafe targetKcal < 1200
  await assertFails(prefRef.update({ targetKcal: 600, updatedAt: new Date(Date.now() - 500) }));
  // Reject arbitrary settingId other than 'preferences'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("nutrition_settings").doc("other").set({
      userId: ALICE_UID,
      targetKcal: 2000,
      targetProteinG: 140,
      targetCarbsG: 200,
      targetFatG: 65,
      targetFiberG: 30,
      targetWaterMl: 2500,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("nutrition_settings").doc("preferences").get());
});

test("AI meal analyses subcollection enforces owner isolation, bounds, and immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const analysisRef = aliceDb.collection("users").doc(ALICE_UID).collection("ai_meal_analyses").doc("sub_01");

  await assertSucceeds(
    analysisRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-20",
      mealCategory: "LUNCH",
      mealTitle: "Izgara Tavuk ve Pilav",
      items: [
        { name: "Izgara Tavuk", estimatedGrams: 180, kcal: 297, proteinG: 55.8, carbsG: 0, fatG: 6.5, fiberG: 0, confidence: "HIGH", notes: "" },
        { name: "Pilav", estimatedGrams: 150, kcal: 195, proteinG: 4.1, carbsG: 42.3, fatG: 0.5, fiberG: 0.6, confidence: "MEDIUM", notes: "Yağ belirsiz" },
      ],
      totalKcal: 492,
      totalProteinG: 59.9,
      totalCarbsG: 42.3,
      totalFatG: 7.0,
      totalFiberG: 0.6,
      overallConfidence: "MEDIUM",
      transparencyNote: "AI tahminidir.",
      hasLocalPhoto: false,
      localPhotoKey: "",
      sourceModel: "gemini-4-hydrogen",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid confidence enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_meal_analyses").doc("sub_bad").set({
      userId: ALICE_UID,
      dateKey: "2026-12-20",
      mealCategory: "LUNCH",
      mealTitle: "Bad",
      items: [],
      totalKcal: 100,
      totalProteinG: 10,
      totalCarbsG: 10,
      totalFatG: 2,
      totalFiberG: 1,
      overallConfidence: "EXACT",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Allowed metadata update
  await assertSucceeds(
    analysisRef.update({ mealTitle: "Tavuk Pilav (Doğrulandı)", mealCategory: "DINNER", updatedAt: new Date(Date.now() - 1000) })
  );

  // Reject mutating totalKcal after save
  await assertFails(
    analysisRef.update({ totalKcal: 999, updatedAt: new Date(Date.now() - 500) })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_meal_analyses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_meal_analyses").doc("sub_01").delete());

  // Owner delete
  await assertSucceeds(analysisRef.delete());
});

test("Achievements subcollection enforces owner isolation, immutable unlock metadata, and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const badgeRef = aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("first_workout");

  await assertSucceeds(
    badgeRef.set({
      userId: ALICE_UID,
      badgeId: "first_workout",
      category: "WORKOUT_COUNT",
      progressCurrent: 1,
      progressTarget: 1,
      triggerWorkoutId: "w_001",
      unlockedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject mismatched badgeId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("workouts_10").set({
      userId: ALICE_UID,
      badgeId: "wrong_id",
      category: "WORKOUT_COUNT",
      progressCurrent: 10,
      progressTarget: 10,
      unlockedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("bad_cat").set({
      userId: ALICE_UID,
      badgeId: "bad_cat",
      category: "UNKNOWN_CAT",
      progressCurrent: 1,
      progressTarget: 1,
      unlockedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Allowed progress update
  await assertSucceeds(
    badgeRef.update({ progressCurrent: 1, updatedAt: new Date(Date.now() - 500) })
  );

  // Reject mutating unlockedAt after creation
  await assertFails(
    badgeRef.update({ unlockedAt: new Date(Date.now() - 500), updatedAt: new Date(Date.now() - 200) })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("achievements").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("achievements").doc("first_workout").delete());

  // Owner delete
  await assertSucceeds(badgeRef.delete());
});

test("Custom workout programs enforce owner isolation, immutability, and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const progRef = aliceDb.collection("users").doc(ALICE_UID).collection("custom_programs").doc("cp_ppl_01");

  await assertSucceeds(
    progRef.set({
      userId: ALICE_UID,
      name: "Push Pull Legs",
      description: "Kendi haftalık split programım",
      isActive: true,
      archived: false,
      days: [
        {
          dayIndex: 0,
          title: "Push",
          isRestDay: false,
          exercises: [
            { id: "e1", exerciseId: "bench_press", exerciseName: "Bench Press", muscleGroup: "CHEST", secondaryMuscleGroups: ["TRICEPS"], equipment: "Barbell", sets: 4, targetReps: "8-10", restSeconds: 120, notes: "", supersetGroup: "A" }
          ]
        }
      ],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Extended custom_exercises optional fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_exercises").doc("ce_ext_1").set({
      userId: ALICE_UID,
      name: "Incline Cable Fly",
      muscleGroup: "CHEST",
      secondaryMuscleGroups: ["SHOULDERS"],
      equipment: "Kablo",
      description: "Üst göğüs izolasyon",
      defaultSets: 3,
      targetReps: "12-15",
      restSeconds: 60,
      notes: "Tepe noktada 1 sn sık",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject > 7 days
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_programs").doc("cp_bad").set({
      userId: ALICE_UID,
      name: "Invalid",
      isActive: false,
      archived: false,
      days: [{}, {}, {}, {}, {}, {}, {}, {}],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Allowed update (archive/rename)
  await assertSucceeds(progRef.update({ name: "PPL v2", archived: true, isActive: false, updatedAt: new Date(Date.now() - 500) }));

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_programs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_programs").doc("cp_ppl_01").delete());

  // Owner delete
  await assertSucceeds(progRef.delete());
});

test("AI assistant conversations and messages enforce owner isolation, immutability, and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("assistant_conversations").doc("conv_01");
  const msgRef = convRef.collection("messages").doc("msg_01");

  // Create conversation + message
  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Kas haritası yardımı",
      lastMessagePreview: "Kas haritası nerede?",
      messageCount: 1,
      lastScreenRoute: "dashboard",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "assistant",
      text: "Kas Haritası sekmesini alt çubuktan açabilirsiniz.",
      actions: [{ id: "a1", type: "NAVIGATE", label: "Kas Haritasını Aç", route: "muscle_map", detail: "", payloadJson: "", requiresConfirmation: false, status: "PENDING" }],
      sourceModel: "gemini-4-hydrogen",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid role
  await assertFails(
    convRef.collection("messages").doc("msg_bad").set({
      userId: ALICE_UID,
      role: "system",
      text: "hack",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Allowed update of action status only
  await assertSucceeds(
    msgRef.update({
      actions: [{ id: "a1", type: "NAVIGATE", label: "Kas Haritasını Aç", route: "muscle_map", detail: "", payloadJson: "", requiresConfirmation: false, status: "EXECUTED" }],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating message text
  await assertFails(
    msgRef.update({
      text: "tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("assistant_conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("assistant_conversations").doc("conv_01").collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("assistant_conversations").doc("conv_01").delete());

  // Owner delete
  await assertSucceeds(msgRef.delete());
  await assertSucceeds(convRef.delete());
});


