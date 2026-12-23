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

test("Unauthenticated user cannot read or write any Nuvio collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("prompts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Test",
      lastMessagePreview: "Preview",
      pinned: false,
      messageCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create, update profile preferences, and cannot mutate immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Lucía Méndez",
      handle: "luciam",
      language: "Español",
      modelTier: "Nuvio Rápido",
      responseTone: "Natural",
      saveHistory: true,
      privacyMode: "Solo yo",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      modelTier: "Nuvio Pro",
      responseTone: "Conciso",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid modelTier rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      modelTier: "UnknownModel",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage conversations and messages; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");
  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Itinerario de Oaxaca",
      lastMessagePreview: "Aquí tienes una ruta...",
      pinned: false,
      messageCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    convRef.update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    convRef.update({
      pinned: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra @DocumentId field `id`
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_2").set({
      id: "conv_2",
      userId: ALICE_UID,
      title: "Bad doc",
      lastMessagePreview: "",
      pinned: false,
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Messages create & list succeed, update denied
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "user",
      text: "Hola Nuvio",
      modelLabel: "",
      createdAt: created,
    })
  );
  await assertSucceeds(convRef.collection("messages").orderBy("createdAt", "asc").get());
  await assertFails(msgRef.update({ text: "Tampered" }));

  // Bob cannot read, list, update, or delete Alice's data
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").delete());
});

test("Owner can manage prompts library; invalid category rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const promptRef = aliceDb.collection("users").doc(ALICE_UID).collection("prompts").doc("prompt_1");

  await assertSucceeds(
    promptRef.set({
      userId: ALICE_UID,
      title: "Resumir texto largo",
      content: "Resume el siguiente texto en 5 puntos clave:",
      category: "Escritura",
      usageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    promptRef.update({
      usageCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("prompts").get());

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("prompts").doc("prompt_bad").set({
      userId: ALICE_UID,
      title: "Invalid",
      content: "Test",
      category: "Invalida",
      usageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});
