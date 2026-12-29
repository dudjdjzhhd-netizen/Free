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

test("Unauthenticated users are denied all access", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chats").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      title: "Secret",
      content: "Test",
      category: "Note",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can manage UserProfile; cross-user and list denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Sayem",
      email: "sayem@example.com",
      preferredLanguage: "English",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Sayem Molla",
      preferredLanguage: "English",
      selectedPersonality: "romantic",
      customPersonalityPrompt: "Be poetic and warm.",
      voiceEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid personality ID
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedPersonality: "invalid_mode",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Reject listing users collection
  await assertFails(aliceDb.collection("users").get());
  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Reject shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create, update, list, delete chat threads and messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").set({
      title: "Dream Art",
      lastMessagePreview: "Create a beautiful image",
      messageCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").update({
      title: "Neon Dreams",
      lastMessagePreview: "Here you go!",
      messageCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1")
      .collection("messages").doc("msg_1").set({
        role: "user",
        content: "Create a beautiful image",
        attachmentKind: "none",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject @DocumentId `id` field inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_bad").set({
      id: "chat_bad",
      title: "Bad Chat",
      lastMessagePreview: "",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").delete());

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_future").set({
      title: "Future",
      lastMessagePreview: "",
      messageCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1")
      .collection("messages").doc("msg_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").delete()
  );
});

test("Personal memories enforce category allowlist and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      title: "Favorite Color",
      content: "Neon purple and pink",
      category: "Preference",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_invalid").set({
      title: "Bad",
      content: "Invalid category",
      category: "Unknown",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
});

test("Document records enforce fileType allowlist and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").set({
      fileName: "notes.txt",
      fileType: "TXT",
      extractedText: "Hello from my document.",
      summary: "A brief greeting document.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").get()
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_bad").set({
      fileName: "script.exe",
      fileType: "EXE",
      extractedText: "bad",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").get()
  );
});

test("Gift IDs enforce creator isolation, format validation, and single claim", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext("carol_789").firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const giftId = "FARU-A7K2-M9Q4";
  const created = new Date(Date.now() - 5000);

  // Unauthenticated access denied
  await assertFails(unauthDb.collection("giftCodes").doc(giftId).get());

  // Creator creates a valid Gift ID
  await assertSucceeds(
    aliceDb.collection("giftCodes").doc(giftId).set({
      creatorUid: ALICE_UID,
      creatorName: "Sayem",
      recipientName: "Faru",
      welcomeMessage: "Made just for you!",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid format rejected
  await assertFails(
    aliceDb.collection("giftCodes").doc("BAD-CODE").set({
      creatorUid: ALICE_UID,
      creatorName: "Sayem",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Creator can list own Gift IDs; others cannot enumerate all
  await assertSucceeds(
    aliceDb.collection("giftCodes").where("creatorUid", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("giftCodes").get());

  // Recipient Bob redeems unclaimed active Gift ID once
  await assertSucceeds(
    bobDb.collection("giftCodes").doc(giftId).update({
      redeemedByUid: BOB_UID,
      redeemedByName: "Bob",
      redeemedAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Carol cannot steal an already-redeemed Gift ID
  await assertFails(
    carolDb.collection("giftCodes").doc(giftId).update({
      redeemedByUid: "carol_789",
      redeemedByName: "Carol",
      redeemedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot revoke or delete Alice's Gift ID
  await assertFails(
    bobDb.collection("giftCodes").doc(giftId).update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("giftCodes").doc(giftId).delete());

  // Alice can revoke and delete her own Gift ID
  await assertSucceeds(
    aliceDb.collection("giftCodes").doc(giftId).update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("giftCodes").doc(giftId).delete());
});
