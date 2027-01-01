const test = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-sandipai-5473d757-6a2e-4b15-a7a8-36a9208fc039";
const ADMIN_EMAIL = "sandip13432111@gmail.com";

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      rules: fs.readFileSync("firestore.rules", "utf8"),
    },
  });
});

test.after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

const pastDate = () => new Date(Date.now() - 2000);

function validAppPayload(ownerId) {
  return {
    ownerId,
    developerName: "Dev Studio",
    name: "Demo Utility",
    shortDescription: "Simple tool",
    fullDescription: "Helpful Android utility.",
    category: "Tools",
    isGame: false,
    version: "1.0.0",
    sizeBytes: 102400,
    apkFileName: "demo.apk",
    apkSha256: "abc123",
    apkUrl: "https://example.com/demo.apk",
    hasLocalApk: true,
    iconBase64: "",
    screenshotsCount: 0,
    privacyPolicyUrl: "https://example.com/privacy",
    contactEmail: "dev@example.com",
    status: "SUBMITTED",
    reviewNote: "",
    featuredOffer: false,
    offerText: "",
    downloadsCount: 0,
    ratingSum: 0,
    ratingCount: 0,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  };
}

test("users cannot self-assign SUPER_ADMIN role or read other profiles", async () => {
  const userCtx = testEnv.authenticatedContext("u1", {
    email: "user@example.com",
    email_verified: true,
  });
  const db = userCtx.firestore();

  await assertFails(
    db.doc("users/u1").set({
      uid: "u1",
      displayName: "Regular User",
      email: "user@example.com",
      role: "SUPER_ADMIN",
      suspended: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    db.doc("users/u1").set({
      uid: "u1",
      displayName: "Regular User",
      email: "user@example.com",
      role: "USER",
      suspended: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  const otherCtx = testEnv.authenticatedContext("u2", {
    email: "other@example.com",
    email_verified: true,
  });
  await assertFails(otherCtx.firestore().doc("users/u1").get());
  await assertFails(otherCtx.firestore().collection("users").get());
});

test("only submitted apps can be created by users and only Super Admin can publish", async () => {
  const devCtx = testEnv.authenticatedContext("dev1", {
    email: "dev@example.com",
    email_verified: true,
  });
  const devDb = devCtx.firestore();

  await assertFails(
    devDb.doc("apps/a1").set({ ...validAppPayload("dev1"), status: "PUBLISHED" })
  );
  await assertSucceeds(devDb.doc("apps/a1").set(validAppPayload("dev1")));

  const visitorDb = testEnv.authenticatedContext("v1", {
    email: "v1@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(visitorDb.doc("apps/a1").get());

  await assertFails(devDb.doc("apps/a1").update({ status: "PUBLISHED", updatedAt: pastDate() }));

  const adminDb = testEnv.authenticatedContext("admin1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.doc("apps/a1").update({ status: "PUBLISHED", updatedAt: pastDate() })
  );
  await assertSucceeds(visitorDb.doc("apps/a1").get());
});

test("owner can attach Firebase Storage apkUrl or fallback apkChunkCount to submitted app", async () => {
  const devDb = testEnv.authenticatedContext("dev1", {
    email: "dev@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    devDb.doc("apps/storage_app").set({ ...validAppPayload("dev1"), apkUrl: "", apkChunkCount: 0 })
  );

  const longStorageUrl =
    "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0630764088.firebasestorage.app/o/" +
    "apps%2Fdev1%2Fstorage_app%2F" + "a".repeat(80) + ".apk?alt=media&token=" + "b".repeat(420);
  await assertSucceeds(
    devDb.doc("apps/storage_app").update({
      apkUrl: longStorageUrl,
      apkChunkCount: 0,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    devDb.doc("apps/storage_app").update({
      apkChunkCount: 3,
      updatedAt: pastDate(),
    })
  );
});

test("published app allows download counter increment by +1 only", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc("apps/pub1").set({
      ...validAppPayload("dev1"),
      status: "PUBLISHED",
    });
  });

  const userDb = testEnv.authenticatedContext("buyer", {
    email: "buyer@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    userDb.doc("apps/pub1").update({ downloadsCount: 1, updatedAt: pastDate() })
  );
  await assertFails(
    userDb.doc("apps/pub1").update({ downloadsCount: 99, updatedAt: pastDate() })
  );
  await assertFails(
    userDb.doc("apps/pub1").update({ status: "REMOVED", updatedAt: pastDate() })
  );
});

test("unverified admin email cannot access admin collections", async () => {
  const spoofAdmin = testEnv.authenticatedContext("spoof", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofAdmin.collection("users").get());
  await assertFails(spoofAdmin.collection("reports").get());
  await assertFails(
    spoofAdmin.doc("storeConfig/global").set({
      bannerTitle: "Hacked",
      bannerSubtitle: "",
      bannerCta: "Go",
      bannerEnabled: true,
      reviewTargetMinutes: "30-60 minutes",
      updatedAt: pastDate(),
    })
  );
});

test("reports are write-only for users and readable only by Super Admin", async () => {
  const userDb = testEnv.authenticatedContext("u1", {
    email: "u1@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    userDb.doc("reports/r1").set({
      appId: "pub1",
      appName: "Demo Utility",
      reporterId: "u1",
      reporterEmail: "u1@example.com",
      reason: "Suspicious behavior",
      details: "Needs review",
      status: "OPEN",
      createdAt: pastDate(),
    })
  );
  await assertFails(userDb.collection("reports").get());
  await assertSucceeds(adminDb.collection("reports").get());
});

test("apkChunks are owner/admin readable until published and reject forged ownerId", async () => {
  const devDb = testEnv.authenticatedContext("dev1", {
    email: "dev@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext("other1", {
    email: "other@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    devDb.doc("apps/apkapp").set({ ...validAppPayload("dev1"), apkUrl: "", apkChunkCount: 1 })
  );
  await assertFails(
    otherDb.doc("apps/apkapp/apkChunks/chunk_0").set({
      ownerId: "dev1",
      index: 0,
      dataBase64: "AAAA",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    devDb.doc("apps/apkapp/apkChunks/chunk_0").set({
      ownerId: "dev1",
      index: 0,
      dataBase64: "AAAA",
      createdAt: pastDate(),
    })
  );
  await assertFails(otherDb.doc("apps/apkapp/apkChunks/chunk_0").get());
  await assertSucceeds(adminDb.doc("apps/apkapp/apkChunks/chunk_0").get());
  await assertSucceeds(adminDb.doc("apps/apkapp").update({ status: "PUBLISHED", updatedAt: pastDate() }));
  await assertSucceeds(otherDb.doc("apps/apkapp/apkChunks/chunk_0").get());
});

test("cross-tenant apkChunks and screenshots injection is blocked even with attacker ownerId", async () => {
  const devDb = testEnv.authenticatedContext("dev1", {
    email: "dev@example.com",
    email_verified: true,
  }).firestore();
  const attackerDb = testEnv.authenticatedContext("attacker", {
    email: "attacker@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    devDb.doc("apps/victim").set({ ...validAppPayload("dev1"), apkUrl: "", apkChunkCount: 1 })
  );

  // Attacker sets ownerId to their OWN uid targeting victim's appId — must FAIL
  await assertFails(
    attackerDb.doc("apps/victim/apkChunks/chunk_evil").set({
      ownerId: "attacker",
      index: 0,
      dataBase64: "EVIL",
      createdAt: pastDate(),
    })
  );
  await assertFails(
    attackerDb.doc("apps/victim/screenshots/shot_evil").set({
      ownerId: "attacker",
      order: 0,
      imageBase64: "EVIL",
      createdAt: pastDate(),
    })
  );
});

test("reviews are blocked on unpublished apps and allowed on published apps", async () => {
  const devDb = testEnv.authenticatedContext("dev1", {
    email: "dev@example.com",
    email_verified: true,
  }).firestore();
  const userDb = testEnv.authenticatedContext("u1", {
    email: "u1@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(devDb.doc("apps/draft1").set(validAppPayload("dev1")));

  await assertFails(
    userDb.doc("apps/draft1/reviews/u1").set({
      userId: "u1",
      userName: "Alice",
      rating: 5,
      comment: "Fake early review",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(adminDb.doc("apps/draft1").update({ status: "PUBLISHED", updatedAt: pastDate() }));
  await assertSucceeds(
    userDb.doc("apps/draft1/reviews/u1").set({
      userId: "u1",
      userName: "Alice",
      rating: 5,
      comment: "Great real app!",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("users cannot unsuspend themselves or tamper with role after creation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc("users/u_susp").set({
      uid: "u_susp",
      displayName: "Susp User",
      email: "susp@example.com",
      role: "USER",
      suspended: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
  });

  const suspDb = testEnv.authenticatedContext("u_susp", {
    email: "susp@example.com",
    email_verified: true,
  }).firestore();

  await assertFails(suspDb.doc("users/u_susp").update({ suspended: false, updatedAt: pastDate() }));
  await assertFails(suspDb.doc("users/u_susp").update({ role: "SUPER_ADMIN", updatedAt: pastDate() }));
  await assertFails(suspDb.doc("apps/blocked").set(validAppPayload("u_susp")));
});

test("community messages enforce auth, anti-spoofing, immutability, and owner/admin delete", async () => {
  const userDb = testEnv.authenticatedContext("u1", {
    email: "u1@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext("u2", {
    email: "u2@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Unauthenticated cannot read or post
  const guestDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(guestDb.collection("messages").get());

  // Spoofed senderId or isAdmin rejected
  await assertFails(
    userDb.doc("messages/m_spoof").set({
      senderId: "u2",
      senderName: "Spoofer",
      text: "fake",
      isAdmin: false,
      createdAt: pastDate(),
    })
  );
  await assertFails(
    userDb.doc("messages/m_fake_admin").set({
      senderId: "u1",
      senderName: "Fake Admin",
      text: "hi",
      isAdmin: true,
      createdAt: pastDate(),
    })
  );

  // Valid message succeeds and is readable by other signed-in users
  await assertSucceeds(
    userDb.doc("messages/m1").set({
      senderId: "u1",
      senderName: "Alice",
      senderEmail: "u1@example.com",
      senderPhotoUrl: "",
      text: "Hello ZENO STORE!",
      isAdmin: false,
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(otherDb.doc("messages/m1").get());

  // Immutable: cannot edit existing message
  await assertFails(userDb.doc("messages/m1").update({ text: "edited" }));

  // Other user cannot delete someone else's message
  await assertFails(otherDb.doc("messages/m1").delete());

  // Admin can post with isAdmin: true and delete any message
  await assertSucceeds(
    adminDb.doc("messages/m_admin").set({
      senderId: "admin1",
      senderName: "ZENO Admin",
      senderEmail: ADMIN_EMAIL,
      senderPhotoUrl: "",
      text: "Welcome everyone!",
      isAdmin: true,
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(adminDb.doc("messages/m1").delete());
  await assertSucceeds(adminDb.doc("messages/m_admin").delete());
});

test("real StoreRepository 424.4 MB app + 4 screenshots submission succeeds for Super Admin and partial user doc", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    // Simulate a legacy/partial user document missing the `suspended` key
    await ctx.firestore().doc("users/admin_real").set({
      uid: "admin_real",
      displayName: "Sandip",
      email: ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
  });

  const adminDb = testEnv.authenticatedContext("admin_real", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 1000);
  const appDoc = adminDb.doc("apps/ff_424mb");
  await assertSucceeds(
    appDoc.set({
      ownerId: "admin_real",
      developerName: "Sandip",
      name: "Free Fire India",
      shortDescription: "Battle royale action game",
      fullDescription: "Full action game listing for ZENO STORE.",
      category: "Action",
      isGame: true,
      version: "1.0.0",
      sizeBytes: 445015654,
      apkFileName: "free-fire-india-1.135.1–an1.com.apk",
      apkSha256: "6cb37a6dcfd61d45fbe0a75b88ce" + "0".repeat(36),
      apkUrl: "",
      apkChunkCount: 0,
      hasLocalApk: true,
      iconBase64: "A".repeat(120000),
      screenshotsCount: 4,
      privacyPolicyUrl: "",
      contactEmail: ADMIN_EMAIL,
      status: "SUBMITTED",
      reviewNote: "",
      featuredOffer: false,
      offerText: "",
      downloadsCount: 0,
      ratingSum: 0,
      ratingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  for (let i = 0; i < 4; i++) {
    await assertSucceeds(
      appDoc.collection("screenshots").doc(`shot_${i}`).set({
        ownerId: "admin_real",
        order: i,
        imageBase64: "B".repeat(250000),
        createdAt: now,
      })
    );
  }
});

test("security shield blocks html filenames, non-https URLs, resubmit tampering, and oversized reports", async () => {
  const devDb = testEnv.authenticatedContext("dev_sec", {
    email: "dev@example.com",
    email_verified: true,
  }).firestore();

  // HTML / HTM filenames blocked directly by server rules
  await assertFails(
    devDb.doc("apps/bad_html").set({ ...validAppPayload("dev_sec"), apkFileName: "phish.html" })
  );
  await assertFails(
    devDb.doc("apps/bad_htm").set({ ...validAppPayload("dev_sec"), apkFileName: "phish.htm" })
  );

  // Non-HTTPS apkUrl and privacyPolicyUrl blocked
  await assertFails(
    devDb.doc("apps/bad_http").set({ ...validAppPayload("dev_sec"), apkUrl: "http://evil.com/a.apk" })
  );
  await assertFails(
    devDb.doc("apps/bad_js").set({ ...validAppPayload("dev_sec"), privacyPolicyUrl: "javascript:alert(1)" })
  );

  // Valid app created
  await assertSucceeds(
    devDb.doc("apps/good_sec").set(validAppPayload("dev_sec"))
  );

  // Owner cannot spoof reviewNote, offerText, or switch apkFileName to .html during resubmit
  await assertFails(
    devDb.doc("apps/good_sec").update({
      reviewNote: "Approved by Admin!",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    devDb.doc("apps/good_sec").update({
      offerText: "99% OFF",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    devDb.doc("apps/good_sec").update({
      apkFileName: "evil.html",
      updatedAt: pastDate(),
    })
  );

  // Oversized screenshot update is blocked
  const shotRef = devDb.doc("apps/good_sec/screenshots/shot_0");
  await assertSucceeds(
    shotRef.set({
      ownerId: "dev_sec",
      order: 0,
      imageBase64: "AAAA",
      createdAt: pastDate(),
    })
  );
  await assertFails(
    shotRef.update({
      imageBase64: "Z".repeat(450000),
    })
  );

  // Oversized report appId blocked
  await assertFails(
    devDb.doc("reports/bad_rep").set({
      appId: "a".repeat(200),
      appName: "Test",
      reporterId: "dev_sec",
      reason: "Spam",
      details: "Test",
      status: "OPEN",
      createdAt: pastDate(),
    })
  );
});
