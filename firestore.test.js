const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_jarvis_123";
const BOB_UID = "bob_jarvis_456";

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

function validConversationPayload(uid, now) {
  return {
    userId: uid,
    title: "Morning Briefing",
    preview: "Good morning. How can I assist you?",
    languageCode: "en",
    messageCount: 1,
    createdAt: now,
    updatedAt: now,
  };
}

function validMessagePayload(uid, convId, now) {
  return {
    userId: uid,
    conversationId: convId,
    role: "user",
    text: "Explain quantum computing simply",
    languageCode: "en",
    sourceKind: "user_input",
    createdAt: now,
  };
}

function validReminderPayload(uid, now) {
  return {
    userId: uid,
    title: "Evening workout",
    notes: "30 minutes cardio",
    triggerAtMillis: Date.now() + 3600000,
    completed: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write conversations, messages, or reminders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1")
      .set(validConversationPayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1")
      .set(validReminderPayload(ALICE_UID, now))
  );
});

test("Authenticated owner: valid conversation create, list, update, delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");

  await assertSucceeds(convRef.set(validConversationPayload(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").orderBy("updatedAt", "desc").get()
  );
  await assertSucceeds(
    convRef.update({
      title: "Quantum Physics Chat",
      preview: "Quantum computers use qubits...",
      messageCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(convRef.delete());
});

test("Conversation rules reject ghost fields, @DocumentId id key, future timestamps, and immutable field tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const convCol = aliceDb.collection("users").doc(ALICE_UID).collection("conversations");

  // Reject extra @DocumentId 'id' key
  await assertFails(
    convCol.doc("conv_bad_id").set({
      ...validConversationPayload(ALICE_UID, created),
      id: "conv_bad_id",
    })
  );

  // Reject ghost field
  await assertFails(
    convCol.doc("conv_ghost").set({
      ...validConversationPayload(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    convCol.doc("conv_future").set(validConversationPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Reject invalid language code
  await assertFails(
    convCol.doc("conv_lang").set({
      ...validConversationPayload(ALICE_UID, created),
      languageCode: "fr",
    })
  );

  // Setup valid doc and test immutable createdAt tampering
  await assertSucceeds(convCol.doc("conv_immut").set(validConversationPayload(ALICE_UID, created)));
  await assertFails(
    convCol.doc("conv_immut").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: messages require parent conversation, reject updates, allow list and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_msg");
  const msgRef = convRef.collection("messages").doc("msg_1");

  // Fails if parent conversation does not exist
  await assertFails(msgRef.set(validMessagePayload(ALICE_UID, "conv_msg", created)));

  // Create parent conversation, then message succeeds
  await assertSucceeds(convRef.set(validConversationPayload(ALICE_UID, created)));
  await assertSucceeds(msgRef.set(validMessagePayload(ALICE_UID, "conv_msg", created)));

  // List messages ordered by createdAt succeeds
  await assertSucceeds(convRef.collection("messages").orderBy("createdAt", "asc").get());

  // Update message is forbidden (append-only)
  await assertFails(msgRef.update({ text: "Tampered" }));

  // Delete message succeeds
  await assertSucceeds(msgRef.delete());
});

test("Authenticated owner: reminders CRUD and partial completion toggle succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const remRef = aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1");

  await assertSucceeds(remRef.set(validReminderPayload(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").orderBy("triggerAtMillis", "asc").get()
  );

  // Partial completion toggle
  await assertSucceeds(
    remRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid type poisoning
  await assertFails(
    remRef.update({
      completed: "yes",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(remRef.delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's data", async () => {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_a")
      .set(validConversationPayload(ALICE_UID, now));
    await db.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_a")
      .collection("messages").doc("msg_a")
      .set(validMessagePayload(ALICE_UID, "conv_a", now));
    await db.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_a")
      .set(validReminderPayload(ALICE_UID, now));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_a").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_a").collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_a").update({ completed: true, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_a").delete());
});
