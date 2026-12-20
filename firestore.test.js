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

  await t.test("inviteCodes enforce creator ownership and admin-only listing", async () => {
    await assertSucceeds(
      aliceDb.doc("inviteCodes/DARK2026").set({
        code: "DARK2026",
        targetType: "group",
        targetId: "g1",
        creatorUid: "alice_001",
        activeFlag: true,
      })
    );
    await assertSucceeds(charlieDb.doc("inviteCodes/DARK2026").get());
    await assertFails(charlieDb.collection("inviteCodes").get());
    await assertSucceeds(adminDb.collection("inviteCodes").get());
    await assertFails(
      charlieDb.doc("inviteCodes/DARK2026").update({ activeFlag: false })
    );
    await assertSucceeds(
      aliceDb.doc("inviteCodes/DARK2026").update({ activeFlag: false })
    );
    await assertFails(
      bobDb.doc("inviteCodes/FAKE1").set({
        code: "FAKE1",
        targetType: "group",
        targetId: "g1",
        creatorUid: "alice_001",
        activeFlag: true,
      })
    );
  });

  await t.test("self-join with invite code only allows adding self to memberUids", async () => {
    await assertSucceeds(
      aliceDb.doc("conversations/g1").set({
        conversationType: "group",
        title: "Alpha Group",
        creatorUid: "alice_001",
        memberUids: ["alice_001"],
        adminUids: ["alice_001"],
        inviteCode: "DARK2026",
        updatedAt: 1000,
      })
    );
    // Deny non-member reading before joining
    await assertFails(charlieDb.doc("conversations/g1").get());
    // Deny tampering with title while joining
    await assertFails(
      charlieDb.doc("conversations/g1").update({
        memberUids: ["alice_001", "charlie_003"],
        title: "Hacked",
        updatedAt: 2000,
      })
    );
    // Deny adding someone else instead of self
    await assertFails(
      charlieDb.doc("conversations/g1").update({
        memberUids: ["alice_001", "bob_002"],
        updatedAt: 2000,
      })
    );
    // Deny self-join on conversation without inviteCode
    await assertFails(
      charlieDb.doc("conversations/c1").update({
        memberUids: ["alice_001", "bob_002", "charlie_003"],
        updatedAt: 2000,
      })
    );
    // Allow valid self-join on group with matching inviteCode
    await assertSucceeds(
      charlieDb.doc("conversations/g1").update({
        memberUids: ["alice_001", "charlie_003"],
        updatedAt: 2000,
      })
    );
    await assertSucceeds(charlieDb.doc("conversations/g1").get());

    // Community self-join checks
    await assertSucceeds(
      aliceDb.doc("communities/com1").set({
        name: "Builders",
        creatorUid: "alice_001",
        memberUids: ["alice_001"],
        adminUids: ["alice_001"],
        inviteCode: "COMM7777",
        updatedAt: 1000,
      })
    );
    await assertFails(
      charlieDb.doc("communities/com1").update({
        memberUids: ["alice_001", "charlie_003"],
        adminUids: ["alice_001", "charlie_003"],
        updatedAt: 2000,
      })
    );
    await assertSucceeds(
      charlieDb.doc("communities/com1").update({
        memberUids: ["alice_001", "charlie_003"],
        updatedAt: 2000,
      })
    );
  });
});
