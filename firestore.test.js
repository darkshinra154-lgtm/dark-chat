const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_003";
const ADMIN_EMAIL = "darkshinra154@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (ms = 5000) => new Date(Date.now() - ms);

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

test("Unauthenticated users cannot read or write any Dark Chat collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(db.collection("channels").where("publicFlag", "==", true).get());
  await assertFails(db.collection("statuses").where("activeFlag", "==", true).get());
  await assertFails(db.collection("reports").doc("rep_1").get());
  await assertFails(db.collection("adminLogs").get());
});

test("User profile enforces ownership, PII isolation, and blocks self-suspension/role tamper", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أليس",
      username: "alice_chat",
      bio: "مرحباً",
      email: "alice@example.com",
      avatarColorHex: "#00D4AA",
      accountStatus: "active",
      privacyLastSeen: "contacts",
      privacyPhoto: "everyone",
      privacyAbout: "everyone",
      privacyReadReceipts: true,
      privacyGroups: "everyone",
      silenceUnknownCalls: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "أليس المطورة",
      privacyReadReceipts: false,
      updatedAt: pastDate(1000),
    })
  );

  // Owner cannot mutate accountStatus or createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "banned",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  // Owner cannot create admin doc
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({ userId: ALICE_UID })
  );
});

test("Public directory query requires discoverable filter and avoids PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_dir",
      bio: "Hi",
      avatarColorHex: "#00D4AA",
      onlineState: "online",
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("publicProfiles").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("publicProfiles").get());
});

test("Conversations and messages enforce memberUids isolation and Kotlin-aligned queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_004").firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      conversationType: "direct",
      title: "محادثة مع بوب",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      creatorUid: ALICE_UID,
      lastMessageText: "أهلاً",
      lastMessageSenderUid: ALICE_UID,
      lastMessageKind: "text",
      pinnedFlag: false,
      mutedFlag: false,
      archivedFlag: false,
      favoriteFlag: false,
      unreadCount: 0,
      onlyAdminsPost: false,
      disappearingHours: 0,
      avatarColorHex: "#00D4AA",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("conversations").get());
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());

  // Send message inside conversation
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderUid: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      body: "مرحباً يا أليس",
      kind: "text",
      deliveryState: "sent",
      editedFlag: false,
      deletedForAll: false,
      pinnedFlag: false,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Member query succeeds; outsider denied from reading Alice's messages or unfiltered list
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").get()
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_bad").set({
      conversationId: "conv_1",
      senderUid: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      body: "Future",
      kind: "text",
      deliveryState: "sent",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // DocumentId `id` key rejected
  await assertFails(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_id").set({
      id: "msg_id",
      conversationId: "conv_1",
      senderUid: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      body: "Bad key",
      kind: "text",
      deliveryState: "sent",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

test("Channels block self-verification; reports & adminLogs enforce verified Admin access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Cannot create pre-verified channel
  await assertFails(
    bobDb.collection("channels").doc("ch_1").set({
      name: "أخبار",
      creatorUid: BOB_UID,
      adminUids: [BOB_UID],
      followerUids: [BOB_UID],
      followerCount: 1,
      publicFlag: true,
      verifiedFlag: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("channels").doc("ch_1").set({
      name: "أخبار التقنية",
      description: "قناة تقنية",
      creatorUid: BOB_UID,
      adminUids: [BOB_UID],
      followerUids: [BOB_UID],
      followerCount: 1,
      publicFlag: true,
      verifiedFlag: false,
      category: "Tech",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Submit report
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      reporterUid: BOB_UID,
      reporterName: "Bob",
      targetType: "channel",
      targetId: "ch_1",
      targetLabel: "أخبار التقنية",
      reason: "spam",
      details: "رسائل متكررة",
      reviewStatus: "open",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Email spoofing (unverified) denied from admin access
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(aliceDb.collection("adminLogs").get());

  // Reporter can read own report with filter, cannot resolve it
  await assertSucceeds(bobDb.collection("reports").where("reporterUid", "==", BOB_UID).get());
  await assertFails(
    bobDb.collection("reports").doc("rep_1").update({
      reviewStatus: "resolved",
      updatedAt: pastDate(500),
    })
  );

  // Verified admin can list all reports, resolve them, and append immutable adminLog
  await assertSucceeds(realAdminDb.collection("reports").get());
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      reviewStatus: "resolved",
      decisionNote: "تمت المراجعة",
      reviewerUid: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("adminLogs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "RESOLVE_REPORT",
      targetType: "report",
      targetId: "rep_1",
      note: "تمت المراجعة",
      createdAt: pastDate(500),
    })
  );
  // Audit log cannot be edited or deleted even by admin
  await assertFails(realAdminDb.collection("adminLogs").doc("log_1").delete());
  await assertFails(realAdminDb.collection("adminLogs").doc("log_1").update({ note: "tampered" }));
});
