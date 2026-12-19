const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const ADMIN_UID = "admin_user_1";
const ADMIN_EMAIL = "pujakandpal48@gmail.com";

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

function validProfilePayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    fullName: "Aarav Sharma",
    email: "aarav@example.com",
    studentClass: 10,
    board: "CBSE",
    subjects: ["Mathematics", "Science", "English"],
    appLanguage: "en",
    tutorLanguage: "hinglish",
    conversationStyle: "Friendly",
    learningGoals: ["Prepare for examinations"],
    dailyStudyGoalMinutes: 60,
    onboardingCompleted: false,
    onboardingStep: 1,
    darkMode: false,
    notificationsEnabled: true,
    studyStreak: 0,
    totalStudyMinutes: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write student profiles or notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("notes").get());
  await assertFails(unauthDb.collection("quizzes").get());
  await assertFails(unauthDb.collection("reports").get());
});

test("Student can create, read, and partially update own profile without extra fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      studentClass: 11,
      onboardingCompleted: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost role escalation field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user profile read or list
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Private subcollections (tutorMessages, tasks, flashcards, quizResults, studyLogs) isolate users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Revise Photosynthesis",
      subject: "Science",
      dueDate: "2026-12-19",
      priority: "High",
      taskType: "Revision",
      completed: false,
      durationMinutes: 45,
      reminderEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").delete()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tutorMessages").doc("m1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Photosynthesis kya hota hai?",
      languageCode: "hinglish",
      subject: "Science",
      viaVoice: true,
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tutorMessages").doc("m1").update({
      text: "tampered",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("flashcards").doc("c1").set({
      userId: ALICE_UID,
      subject: "Mathematics",
      studentClass: 10,
      question: "What is the quadratic formula?",
      answer: "x = (-b +/- sqrt(b^2 - 4ac)) / 2a",
      cardType: "Formula",
      mastered: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Notes and quizzes are read-only for normal students, writable only for verified admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext(BOB_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  const notePayload = {
    authorUid: ADMIN_UID,
    title: "Quadratic Equations Summary",
    subject: "Mathematics",
    chapter: "Chapter 4",
    topic: "Discriminant",
    studentClass: 10,
    board: "CBSE",
    noteType: "Revision",
    content: "D = b^2 - 4ac determines the nature of roots.",
    verified: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(
    aliceDb.collection("notes").doc("n1").set({ ...notePayload, authorUid: ALICE_UID })
  );
  await assertFails(
    spoofedAdminDb.collection("notes").doc("n1").set({ ...notePayload, authorUid: BOB_UID })
  );
  await assertSucceeds(adminDb.collection("notes").doc("n1").set(notePayload));
  await assertSucceeds(aliceDb.collection("notes").get());
  await assertFails(aliceDb.collection("notes").doc("n1").delete());
});

test("Content reports: students submit Open reports and read only their own; admin moderates all", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("r1").set({
      reporterUid: ALICE_UID,
      targetType: "AI Tutor",
      reason: "Response was unclear for Class 5",
      status: "Open",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("reports").where("reporterUid", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(bobDb.collection("reports").doc("r1").get());

  // Admin can list and update status
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("r1").update({
      status: "Reviewed",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Future timestamp rejected on profile creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const future = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validProfilePayload(ALICE_UID, { createdAt: future, updatedAt: future })
    )
  );
});
