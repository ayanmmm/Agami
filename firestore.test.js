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

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Ayan",
    liquidGlassEnabled: true,
    alertsEnabled: true,
    hapticsEnabled: true,
    focusMinutesToday: 45,
    focusSessionsToday: 2,
    streakDays: 12,
    dockTabs: ["NOTE", "PLANNER", "FOCUS", "BUDGET"],
    seeded: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTask(ts) {
  return {
    title: "Finalize Q4 budget",
    quadrant: "Q1",
    dueDateLabel: "Today",
    timeLabel: "17:00",
    status: "TODO",
    completed: false,
    remindMe: false,
    repeatDaily: false,
    noteText: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validNote(ts) {
  return {
    title: "Weekend Trip",
    body: "",
    mode: "CHECKLIST",
    color: "SKY",
    tag: "Travel",
    dateLabel: "Today",
    pinned: true,
    checklistItems: [
      { text: "Passport & ID", done: true },
      { text: "Rain jacket", done: false },
    ],
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("t1")
      .set(validTask(ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );
});

test("Cross-user access is strictly denied", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, ts));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .set(validTask(ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .update({ completed: true, status: "DONE", updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Owner can create, list, update, and delete profile and tasks with valid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dockTabs: ["NOTE", "PLANNER", "ROUTINES", "OCCASIONS"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tasks subcollection CRUD (no @DocumentId `id` field in payload)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set(validTask(ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .update({
        completed: true,
        status: "DONE",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .delete()
  );
});

test("Schema validation rejects extra fields, future timestamps, and immutable field mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  // Reject ghost `id` field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_bad_id")
      .set({ ...validTask(ts), id: "task_bad_id" })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_future")
      .set(validTask(new Date(Date.now() + 60000)))
  );

  // Create valid note and reject immutable createdAt mutation on update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("note_1")
      .set(validNote(ts))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("note_1")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("note_1")
      .update({
        pinned: false,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Routines, occasions, budgets, and groceries enforce owner bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("r1")
      .set({
        title: "Hydration",
        timeLabel: "08:00",
        kind: "HABIT",
        doneToday: true,
        streakDays: 12,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("occasions")
      .doc("o1")
      .set({
        title: "Mom's Birthday",
        category: "BIRTHDAY",
        dateLabel: "20 Dec",
        daysAway: 5,
        reminderNote: "Reminder 1 day before",
        prepItems: [{ label: "Gift", done: true }],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("2026-12")
      .set({
        monthLabel: "December 2026",
        monthOrder: 202612,
        takeHome: 65000,
        spent: 28500,
        saved: 10000,
        categories: [
          {
            id: "rent",
            name: "Rent / Home EMI",
            subtitle: "Paid on 5th",
            spent: 18000,
            limit: 18000,
            iconKey: "HOME",
          },
        ],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("groceries")
      .doc("g1")
      .set({
        name: "Oat Milk",
        unit: "1 L",
        price: 240,
        store: "Nature's Basket",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});
