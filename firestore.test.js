const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_123";
const BOB_UID = "bob_student_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validWorkspacePayload(uid, createdAt, updatedAt) {
  return {
    userId: uid,
    personaMode: "FRESH",
    studentName: "Aarav Verma",
    collegeContext: "2nd Year CSE • IIIT Hyderabad",
    rawInterestsInput: "Python and cricket stats",
    targetRole: "Sports Data & Backend Engineer",
    roleTagline: "Python telemetry & backend APIs",
    claritySummary: "Focused backend path.",
    roadmap: [
      {
        id: "step_1",
        stepNumber: 1,
        title: "Learn Python",
        description: "Core Python",
        eta: "Week 1",
        status: "ACTIVE",
        linkedModule: "LEARN",
      },
    ],
    skills: [],
    projects: [],
    opportunities: [],
    internships: [],
    identity: {
      fullName: "Aarav Verma",
      collegeLine: "B.Tech CSE",
      linkedInHeadline: "Aspiring Backend Engineer",
      gitHubBio: "Building Python APIs",
      summary: "CS student",
      resumeSkills: ["Python", "Git"],
      resumeBullets: ["Built telemetry API"],
    },
    agentMessages: [],
    createdAt,
    updatedAt,
  };
}

function validStreakPayload(uid, createdAt, updatedAt) {
  return {
    userId: uid,
    streakCount: 1,
    lastCheckInDate: "2026-12-03",
    lastPromptTitle: "Complete 1 micro-skill quiz",
    totalCheckIns: 1,
    createdAt,
    updatedAt,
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

test("Unauthenticated user: cannot read or write workspace or streak", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workspace").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workspace")
      .doc("main")
      .set(validWorkspacePayload(ALICE_UID, past, past))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("streak")
      .doc("summary")
      .set(validStreakPayload(ALICE_UID, past, past))
  );
});

test("Authenticated owner: valid workspace create, partial update, and get succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const docRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("workspace")
    .doc("main");

  await assertSucceeds(docRef.set(validWorkspacePayload(ALICE_UID, created, created)));
  await assertSucceeds(docRef.get());
  await assertSucceeds(
    docRef.update({
      targetRole: "Backend Systems Engineer",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject arbitrary extra ghost field
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid daily streak create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const streakRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("streak")
    .doc("summary");

  await assertSucceeds(streakRef.set(validStreakPayload(ALICE_UID, created, created)));
  await assertSucceeds(
    streakRef.update({
      streakCount: 2,
      totalCheckIns: 2,
      lastCheckInDate: "2026-12-04",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp or out-of-bounds streakCount
  await assertFails(
    streakRef.update({
      streakCount: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    streakRef.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated user: cannot read, list, or write another user's workspace or streak", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("workspace")
      .doc("main")
      .set(validWorkspacePayload(BOB_UID, created, created));
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("streak")
      .doc("summary")
      .set(validStreakPayload(BOB_UID, created, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("workspace").doc("main").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("workspace").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("streak")
      .doc("summary")
      .update({ streakCount: 99, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Reject non-allowlisted docId or wrong personaMode", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workspace")
      .doc("other_doc")
      .set(validWorkspacePayload(ALICE_UID, created, created))
  );

  const badPayload = validWorkspacePayload(ALICE_UID, created, created);
  badPayload.personaMode = "ADMIN_MODE";
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workspace")
      .doc("main")
      .set(badPayload)
  );
});
