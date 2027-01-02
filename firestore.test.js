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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validPastDate() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("routines").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("targets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("study_plans").get());
});

test("UserProfile create, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = validPastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "রহিম উদ্দিন",
      examGoal: "বিসিএস (BCS)",
      dailyTargetMinutes: 240,
      reminderEnabled: true,
      reminderHour: 7,
      reminderMinute: 0,
      eveningReminderEnabled: true,
      eveningReminderHour: 21,
      eveningReminderMinute: 0,
      createdAt: now,
      updatedAt: now,
    }),
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      examGoal: "ব্যাংক জব",
      dailyTargetMinutes: 300,
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    }),
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Reject listing root /users collection
  await assertFails(aliceDb.collection("users").get());
});

test("StudyRoutine CRUD mirrors Kotlin payload and blocks invalid inputs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = validPastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r1").set({
      userId: ALICE_UID,
      subject: "বাংলা",
      topic: "ব্যাকরণ ও সাহিত্য",
      startHour: 6,
      startMinute: 30,
      durationMinutes: 60,
      daysOfWeek: [1, 2, 3, 4, 5, 6, 7],
      reminderEnabled: true,
      colorKey: "amber",
      active: true,
      createdAt: now,
      updatedAt: now,
    }),
  );

  // Reject @DocumentId 'id' inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r_bad").set({
      id: "r_bad",
      userId: ALICE_UID,
      subject: "বাংলা",
      topic: "ব্যাকরণ",
      startHour: 6,
      startMinute: 30,
      durationMinutes: 60,
      daysOfWeek: [1],
      reminderEnabled: true,
      colorKey: "teal",
      active: true,
      createdAt: now,
      updatedAt: now,
    }),
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r_future").set({
      userId: ALICE_UID,
      subject: "ইংরেজি",
      topic: "Grammar",
      startHour: 8,
      startMinute: 0,
      durationMinutes: 60,
      daysOfWeek: [1, 2],
      reminderEnabled: true,
      colorKey: "indigo",
      active: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    }),
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").get(),
  );

  // Toggle reminder update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r1").update({
      reminderEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Cross-user denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routines").get(),
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routines").doc("r1").delete(),
  );
});

test("StudyTarget, DailyStudyLog, and StudySession mirror Kotlin queries and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = validPastDate();

  // Target create & filtered query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("targets").doc("t1").set({
      userId: ALICE_UID,
      title: "শতকরার ২০টি অঙ্ক",
      subject: "গণিত",
      dateKey: "2026-12-22",
      targetMinutes: 45,
      completedMinutes: 0,
      completed: false,
      priority: "HIGH",
      createdAt: now,
      updatedAt: now,
    }),
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("targets")
      .where("dateKey", "==", "2026-12-22")
      .get(),
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("targets").doc("t1").update({
      completed: true,
      completedMinutes: 45,
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // DailyStudyLog create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc("2026-12-22").set({
      userId: ALICE_UID,
      dateKey: "2026-12-22",
      monthKey: "2026-12",
      totalMinutes: 60,
      targetMinutes: 240,
      completedRoutineIds: ["r1"],
      completedTargetsCount: 1,
      totalTargetsCount: 1,
      goalMet: false,
      createdAt: now,
      updatedAt: now,
    }),
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc("2026-12-22").update({
      totalMinutes: 240,
      goalMet: true,
      updatedAt: new Date(Date.now() - 500),
    }),
  );
  // Reject mismatched dateKey doc ID
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc("2026-12-23").set({
      userId: ALICE_UID,
      dateKey: "2026-12-22",
      monthKey: "2026-12",
      totalMinutes: 30,
      targetMinutes: 240,
      completedRoutineIds: [],
      completedTargetsCount: 0,
      totalTargetsCount: 0,
      goalMet: false,
      createdAt: now,
      updatedAt: now,
    }),
  );

  // StudySession create & month query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("s1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-22",
      monthKey: "2026-12",
      subject: "গণিত",
      topic: "শতকরা প্র্যাকটিস",
      durationMinutes: 45,
      source: "TIMER",
      createdAt: now,
      updatedAt: now,
    }),
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions")
      .where("monthKey", "==", "2026-12")
      .get(),
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions")
      .where("monthKey", "==", "2026-12")
      .get(),
  );
});

test("StudyPlanProgress create, update, immutability, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = validPastDate();
  const planRef = aliceDb.collection("users").doc(ALICE_UID).collection("study_plans").doc("ntrca_90_days");

  await assertSucceeds(
    planRef.set({
      userId: ALICE_UID,
      planId: "ntrca_90_days",
      active: true,
      startDateKey: "2026-12-22",
      completedItemKeys: [],
      createdAt: now,
      updatedAt: now,
    }),
  );

  // Partial update of completedItemKeys & startDateKey
  await assertSucceeds(
    planRef.update({
      completedItemKeys: ["d1_0", "d1_1"],
      startDateKey: "2026-12-21",
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Reject ghost field
  await assertFails(
    planRef.update({
      extraField: "bad",
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Reject immutable planId mutation
  await assertFails(
    planRef.update({
      planId: "other_plan",
      updatedAt: new Date(Date.now() - 500),
    }),
  );

  // Reject immutable createdAt mutation
  await assertFails(
    planRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    }),
  );

  // Reject @DocumentId 'id' inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("study_plans").doc("plan_with_id").set({
      id: "plan_with_id",
      userId: ALICE_UID,
      planId: "plan_with_id",
      active: true,
      startDateKey: "2026-12-22",
      completedItemKeys: [],
      createdAt: now,
      updatedAt: now,
    }),
  );

  // Reject cross-user read & write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("study_plans").doc("ntrca_90_days").get(),
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("study_plans").doc("ntrca_90_days").update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    }),
  );
});

test("SubjectTimer create, update, bounds, and cross-user isolation", async () => {
  const timers = (uid) =>
    testEnv.authenticatedContext(uid).firestore().collection("users").doc(ALICE_UID).collection("timers");
  const now = validPastDate();
  const valid = {
    userId: ALICE_UID,
    title: "আইন",
    colorKey: "plum",
    position: 7,
    hidden: false,
    createdAt: now,
    updatedAt: now,
  };
  const later = () => new Date(Date.now() - 500);

  await assertSucceeds(timers(ALICE_UID).doc("default_0").set(valid));
  await assertSucceeds(timers(ALICE_UID).get());
  await assertSucceeds(
    timers(ALICE_UID).doc("default_0").update({
      title: "আইন ও বিচার", colorKey: "teal", position: 0, hidden: true, updatedAt: later(),
    }),
  );

  await assertFails(timers(ALICE_UID).doc("t1").set({ ...valid, title: "" }));
  await assertFails(timers(ALICE_UID).doc("t1").set({ ...valid, title: "x".repeat(61) }));
  await assertFails(timers(ALICE_UID).doc("t1").set({ ...valid, colorKey: "neon" }));
  await assertFails(timers(ALICE_UID).doc("t1").set({ ...valid, position: -1 }));
  await assertFails(timers(ALICE_UID).doc("t1").set({ ...valid, extra: 1 }));
  await assertFails(timers(ALICE_UID).doc("default_0").update({ createdAt: later(), updatedAt: later() }));

  await assertFails(timers(BOB_UID).get());
  await assertFails(timers(BOB_UID).doc("t2").set({ ...valid, userId: BOB_UID }));
});
