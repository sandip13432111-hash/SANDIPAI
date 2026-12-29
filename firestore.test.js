const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sandip";
const ADMIN_EMAIL = "sandip13432111@gmail.com";
const ALICE_UID = "alice_123";
const ALICE_EMAIL = "alice@example.com";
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

test("Unauthenticated users cannot read or write conversations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/conversations`).get());
  await assertFails(unauthDb.collection("appConfig").doc("global").get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/conversations`).doc("conv_1").set({
      userId: ALICE_UID,
      title: "Hello",
      mode: "CHAT",
      lastMessage: "Hi",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, list, update, and delete conversations and messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const convRef = aliceDb.collection(`users/${ALICE_UID}/conversations`).doc("conv_1");
  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Kotlin Coroutines Help",
      mode: "CODING",
      lastMessage: "Explain StateFlow",
      messageCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/conversations`).get());

  await assertSucceeds(
    convRef.update({
      lastMessage: "StateFlow emits the latest value.",
      messageCount: 2,
      updatedAt: updated,
    })
  );

  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "user",
      text: "Explain StateFlow with an example",
      attachmentName: "sample.pdf",
      createdAt: created,
    })
  );

  await assertSucceeds(convRef.collection("messages").get());
  await assertSucceeds(msgRef.update({ text: "Updated prompt text" }));
  await assertSucceeds(msgRef.delete());
  await assertSucceeds(convRef.delete());
});

test("Cross-user access and schema tampering are rejected", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection(`users/${BOB_UID}/conversations`).doc("bob_conv").set({
      userId: BOB_UID,
      title: "Private Bob Chat",
      mode: "CHAT",
      lastMessage: "Secret",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/conversations`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/conversations`).doc("bob_conv").get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/conversations`).doc("bob_conv").delete());

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/conversations`).doc("conv_bad").set({
      id: "conv_bad",
      userId: ALICE_UID,
      title: "Bad",
      mode: "CHAT",
      lastMessage: "Oops",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/conversations`).doc("conv_future").set({
      userId: ALICE_UID,
      title: "Future",
      mode: "CHAT",
      lastMessage: "Oops",
      messageCount: 1,
      createdAt: new Date(Date.now() + 120000),
      updatedAt: now,
    })
  );

  // Reject image prompt updates and invalid fields
  const promptRef = aliceDb.collection(`users/${ALICE_UID}/imagePrompts`).doc("prompt_1");
  await assertSucceeds(
    promptRef.set({
      userId: ALICE_UID,
      prompt: "Cyberpunk crown neon",
      stylePreset: "Cyber Neon",
      createdAt: now,
    })
  );
  await assertFails(promptRef.update({ prompt: "Tampered" }));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/imagePrompts`).get());
});

test("Verified admin can manage appConfig/global and users directory; others denied", async () => {
  const now = new Date(Date.now() - 2000);
  const later = new Date(Date.now() - 500);

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const unverifiedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();

  // Normal user can create/update own profile with matching email
  const aliceProfileRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(
    aliceProfileRef.set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      createdAt: now,
      lastSeenAt: now,
    })
  );
  await assertSucceeds(
    aliceProfileRef.update({
      displayName: "Alice Updated",
      lastSeenAt: later,
    })
  );
  // Reject email spoofing on own profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: ADMIN_EMAIL,
      lastSeenAt: later,
    })
  );
  // Non-admin cannot list all users or delete profile
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());

  // Unverified admin email is rejected
  await assertFails(unverifiedAdminDb.collection("users").get());
  await assertFails(
    unverifiedAdminDb.collection("appConfig").doc("global").set({
      announcement: "Fake",
      announcementEnabled: true,
      voiceStudioEnabled: true,
      imageGenEnabled: true,
      maintenanceMode: false,
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );

  // Verified admin CAN list users, read Alice's profile, and write appConfig/global
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    adminDb.collection("appConfig").doc("global").set({
      announcement: "New Bunty Style AI voice is live!",
      announcementEnabled: true,
      voiceStudioEnabled: true,
      imageGenEnabled: true,
      maintenanceMode: false,
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );

  // Non-admin can read appConfig/global but cannot write or list appConfig
  await assertSucceeds(aliceDb.collection("appConfig").doc("global").get());
  await assertFails(aliceDb.collection("appConfig").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("global").update({
      maintenanceMode: true,
      updatedBy: ALICE_EMAIL,
      updatedAt: later,
    })
  );

  // Admin can delete non-admin user directory entry
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).delete());
});
