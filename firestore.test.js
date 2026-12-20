const test = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

test("Dark Chat Firestore security rules parity", async (t) => {
  const testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: emulatorHost,
      port: emulatorPort,
    },
  });

  t.after(async () => {
    await testEnv.cleanup();
  });

  await testEnv.clearFirestore();

  const aliceDb = testEnv
    .authenticatedContext("alice_001", {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext("bob_002", {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const charlieDb = testEnv
    .authenticatedContext("charlie_003", {
      email: "charlie@example.com",
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_001", {
      email: "darkshinra154@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await t.test("unauthenticated read/write is denied", async () => {
    await assertFails(unauthDb.collection("conversations").get());
    await assertFails(unauthDb.doc("publicProfiles/alice_001").get());
  });

  await t.test("users can create own profile and cannot self-suspend or read others", async () => {
    await assertSucceeds(
      aliceDb.doc("users/alice_001").set({
        userId: "alice_001",
        displayName: "Alice",
        accountStatus: "active",
      })
    );
    await assertFails(bobDb.doc("users/alice_001").get());
    await assertFails(
      aliceDb.doc("users/alice_001").update({ accountStatus: "banned" })
    );
    await assertSucceeds(
      adminDb.doc("users/alice_001").update({ accountStatus: "suspended" })
    );
  });

  await t.test("conversations isolate members", async () => {
    await assertSucceeds(
      aliceDb.doc("conversations/c1").set({
        conversationType: "direct",
        title: "Alice & Bob",
        creatorUid: "alice_001",
        memberUids: ["alice_001", "bob_002"],
        adminUids: ["alice_001"],
      })
    );
    await assertFails(charlieDb.doc("conversations/c1").get());
    await assertSucceeds(
      bobDb
        .collection("conversations")
        .where("memberUids", "array-contains", "bob_002")
        .get()
    );
  });

  await t.test("adminLogs are immutable and admin-only", async () => {
    await assertSucceeds(
      adminDb.doc("adminLogs/l1").set({
        actorUid: "admin_001",
        action: "user_status_suspended",
      })
    );
    await assertFails(aliceDb.doc("adminLogs/l1").get());
    await assertFails(
      adminDb.doc("adminLogs/l1").update({ action: "tampered" })
    );
  });
});
