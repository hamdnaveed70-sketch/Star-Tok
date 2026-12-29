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
const ADMIN_EMAIL = "hamdnaveed88@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write StarTok collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("videos").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("withdrawals").get());
});

test("User profile isolation and privilege-escalation guard", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_creator",
      displayName: "Alice",
      bio: "Short video creator",
      verified: false,
      liveEligible: false,
      monetizationStatus: "ineligible",
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      totalViews: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-verify
  await assertFails(
    alice.collection("public_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Private account isolated from other users
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      coinBalance: 0,
      earningsPendingUsd: 0,
      earningsAvailableUsd: 0,
      totalEarningsUsd: 0,
      accountRole: "user",
      monetizationStatus: "ineligible",
      payoutVerified: false,
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  // Cannot self-credit coins
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      coinBalance: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Video feed queries, creation, edit, and counter updates", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("videos").doc("vid_1").set({
      userId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice_creator",
      creatorVerified: false,
      videoUri: "https://example.com/clip.mp4",
      caption: "First StarTok reel #startok",
      hashtags: ["startok"],
      visibility: "public",
      status: "active",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered public feed succeeds; unfiltered fails
  await assertSucceeds(bob.collection("videos").where("visibility", "==", "public").get());
  await assertFails(bob.collection("videos").get());

  // Bob can increment likesCount by +1, cannot edit caption or delete
  await assertSucceeds(
    bob.collection("videos").doc("vid_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bob.collection("videos").doc("vid_1").update({
      caption: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bob.collection("videos").doc("vid_1").delete());
});

test("Withdrawal security and admin-only status approval", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Cannot create withdrawal pre-marked as paid
  await assertFails(
    alice.collection("withdrawals").doc("wd_bad").set({
      userId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice_creator",
      amountUsd: 50,
      method: "paypal",
      accountLabel: "PayPal",
      accountRef: "alice@example.com",
      status: "paid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid pending request succeeds
  await assertSucceeds(
    alice.collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice_creator",
      amountUsd: 50,
      method: "paypal",
      accountLabel: "PayPal",
      accountRef: "alice@example.com",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-approve
  await assertFails(
    alice.collection("withdrawals").doc("wd_1").update({
      status: "paid",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin can update status with payment reference
  await assertSucceeds(
    admin.collection("withdrawals").doc("wd_1").update({
      status: "approved",
      paymentReference: "PAY-REF-001",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Unverified email spoofing and non-admin emails cannot bypass admin check", async () => {
  const spoofer = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const oldEmailUser = testEnv.authenticatedContext("old_admin_1", {
    email: "hamdnaveed70@gmail.com",
    email_verified: true,
  }).firestore();
  const settingsPayload = {
    minWithdrawalUsd: 1,
    creatorRevenueSharePercent: 90,
    coinUsdRate: 0.0143,
    minFollowersForLive: 0,
    minViewsForMonetization: 0,
    maintenanceMode: false,
    streamingProvider: "Not configured",
    updatedAt: new Date(Date.now() - 500),
  };
  await assertFails(spoofer.collection("admin_settings").doc("global").set(settingsPayload));
  await assertFails(oldEmailUser.collection("admin_settings").doc("global").set(settingsPayload));

  // Even a stale admins/{uid} doc must NOT grant admin rights to another account
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc("old_admin_1").set({
      email: "hamdnaveed70@gmail.com",
      role: "super_admin",
      createdAt: new Date(Date.now() - 1000),
    });
  });
  await assertFails(oldEmailUser.collection("admin_settings").doc("global").set(settingsPayload));
});

test("LIVE session requires admin or liveEligible profile", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_creator",
      displayName: "Alice",
      verified: false,
      liveEligible: false,
      monetizationStatus: "ineligible",
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      totalViews: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertFails(
    alice.collection("live_sessions").doc("live_1").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      hostHandle: "alice_creator",
      hostVerified: false,
      title: "My LIVE",
      category: "Music",
      status: "live",
      viewerCount: 0,
      giftsCoinsTotal: 0,
      providerName: "External RTMP/WebRTC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Grant eligibility as admin
  await assertSucceeds(
    admin.collection("public_profiles").doc(ALICE_UID).update({
      liveEligible: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    alice.collection("live_sessions").doc("live_1").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      hostHandle: "alice_creator",
      hostVerified: false,
      title: "My LIVE",
      category: "Music",
      status: "live",
      viewerCount: 0,
      giftsCoinsTotal: 0,
      providerName: "External RTMP/WebRTC",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
