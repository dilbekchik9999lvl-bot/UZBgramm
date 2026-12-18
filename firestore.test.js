const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const CHARLIE_UID = "charlie_uid_303";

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

function makeUserProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Ali Valiyev",
    username: "alivaliyev",
    bio: "UZBgram foydalanuvchisi",
    badgeType: "CHECK",
    ghostModeEnabled: false,
    aiAutoReplyEnabled: true,
    awayModeEnabled: false,
    aiTone: "FRIENDLY",
    aiPersonaPrompt: "",
    discoverable: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function makeDirectoryProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Ali Valiyev",
    username: "alivaliyev",
    bio: "UZBgram foydalanuvchisi",
    badgeType: "CHECK",
    awayModeEnabled: false,
    aiAutoReplyEnabled: true,
    discoverable: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("directory").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
});

test("Users collection enforces owner-only access and partial update parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));

  // Partial update of badgeType, ghostModeEnabled, aiAutoReplyEnabled succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      badgeType: "STAR",
      ghostModeEnabled: true,
      aiAutoReplyEnabled: true,
      awayModeEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid badgeType or extra ghost field or mutated createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      badgeType: "INVALID_BADGE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Directory collection allows filtered discoverable query and rejects unfiltered list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("directory").doc(ALICE_UID).set(makeDirectoryProfile(ALICE_UID)));
  await assertFails(bobDb.collection("directory").doc(ALICE_UID).update({ displayName: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));

  // Filtered query succeeds
  await assertSucceeds(bobDb.collection("directory").where("discoverable", "==", true).get());
  // Unfiltered list fails
  await assertFails(bobDb.collection("directory").get());
});

test("Direct chats, messages, and block enforcement work strictly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const chatId = `direct_${ALICE_UID}_${BOB_UID}`;
  const now = new Date(Date.now() - 5000);

  // Create direct chat
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      memberUids: [ALICE_UID, BOB_UID],
      chatType: "DIRECT",
      title: "",
      peerUid: BOB_UID,
      lastMessageText: "",
      lastMessageSenderId: "",
      lastMessageIsAi: false,
      lastMessageReadByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered chat list succeeds for Alice and Bob, fails unfiltered or for Charlie
  await assertSucceeds(aliceDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(aliceDb.collection("chats").get());

  // Alice sends a message
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      chatId,
      senderId: ALICE_UID,
      senderType: "USER",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Salom Bob!",
      readByUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob marks message as read (readByUids update)
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      readByUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot tamper with message text
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      text: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered message query succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").get()
  );

  // Alice blocks Bob in the chat
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("blocks").doc(ALICE_UID).set({
      blockerUid: ALICE_UID,
      blockedUid: BOB_UID,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CANNOT send messages once blocked by Alice, and Bob CANNOT delete Alice's block
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_2").set({
      chatId,
      senderId: BOB_UID,
      senderType: "USER",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Can you hear me?",
      readByUids: [BOB_UID],
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("blocks").doc(ALICE_UID).delete()
  );

  // Alice unblocks Bob -> Bob can message again
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("blocks").doc(ALICE_UID).delete()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_3").set({
      chatId,
      senderId: BOB_UID,
      senderType: "USER",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Rahmat!",
      readByUids: [BOB_UID],
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Personal AI_ASSISTANT and DEMO_FRIEND chats allow owner and simulated bot messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const demoChatId = `demo_${ALICE_UID}`;

  await assertSucceeds(
    aliceDb.collection("chats").doc(demoChatId).set({
      memberUids: [ALICE_UID],
      chatType: "DEMO_FRIEND",
      title: "Sardor (Demo Suhbat)",
      peerUid: "",
      lastMessageText: "",
      lastMessageSenderId: "",
      lastMessageIsAi: false,
      lastMessageReadByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc(demoChatId).collection("messages").doc("sim_1").set({
      chatId: demoChatId,
      senderId: "demo_friend",
      senderType: "DEMO_PEER",
      memberUids: [ALICE_UID],
      text: "Salom! Qalaysiz, bugun uchrashamizmi?",
      readByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Existence check get() on non-existent deterministic chat docs succeeds for owner and fails for strangers", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(aliceDb.collection("chats").doc(`ai_${ALICE_UID}`).get());
  await assertSucceeds(aliceDb.collection("chats").doc(`demo_${ALICE_UID}`).get());
  await assertSucceeds(aliceDb.collection("chats").doc(`direct_${ALICE_UID}_${BOB_UID}`).get());

  await assertFails(charlieDb.collection("chats").doc(`ai_${ALICE_UID}`).get());
  await assertFails(charlieDb.collection("chats").doc(`direct_${ALICE_UID}_${BOB_UID}`).get());
});
