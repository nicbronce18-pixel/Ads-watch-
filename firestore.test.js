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
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "nicbronce18@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserPayload(uid, email, referralCode, overrides = {}) {
  const now = pastDate(10000);
  return {
    userId: uid,
    displayName: "Alice Rivera",
    email,
    referralCode,
    coinBalance: 0,
    totalEarnedCoins: 0,
    totalWithdrawnCoins: 0,
    adsWatchedToday: 0,
    totalAdsWatched: 0,
    dailyDateKey: "2026-12-11",
    referralCount: 0,
    referralEarnedCoins: 0,
    accountStatus: "ACTIVE",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("app_settings").doc("global").get());
  await assertFails(unauthDb.collection("transactions").get());
  await assertFails(unauthDb.collection("withdrawals").get());
  await assertFails(unauthDb.collection("announcements").where("active", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice@example.com", "AZM12345"))
  );
});

test("User signup enforces zero balance, active status, and rejects ghost fields / fabricated coins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Reject fabricated starting balance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      makeUserPayload(ALICE_UID, "alice@example.com", "AZM12345", { coinBalance: 50000 })
    )
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      makeUserPayload(ALICE_UID, "alice@example.com", "AZM12345", { isAdmin: true })
    )
  );

  // Reject @DocumentId 'id' inside data map
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      makeUserPayload(ALICE_UID, "alice@example.com", "AZM12345", { id: ALICE_UID })
    )
  );

  // Valid signup succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice@example.com", "AZM12345"))
  );

  // Cross-user PII read and list denied
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Profile edit, bounded ad credit, and anti-tamper protections on users/{uid}", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice@example.com", "AZM12345"))
  );

  // Valid profile edit
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice M. Rivera",
      defaultUpiId: "alice@okaxis",
      bio: "Reward explorer",
      updatedAt: pastDate(2000),
    })
  );

  // Valid bounded ad reward (+10 coins, +1 totalAdsWatched)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 10,
      totalEarnedCoins: 10,
      adsWatchedToday: 1,
      totalAdsWatched: 1,
      dailyDateKey: "2026-12-11",
      lastAdWatchedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Reject unbounded coin minting (+500 coins in one ad)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 510,
      totalEarnedCoins: 510,
      adsWatchedToday: 2,
      totalAdsWatched: 2,
      dailyDateKey: "2026-12-11",
      lastAdWatchedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Valid withdrawal escrow deduction (10 -> 5 coins, totalWithdrawnCoins 0 -> 5)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 5,
      totalWithdrawnCoins: 5,
      updatedAt: pastDate(800),
    })
  );

  // Valid one-time referral redemption
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "AZMBOB22",
      referredByUserId: BOB_UID,
      updatedAt: pastDate(700),
    })
  );

  // Reject second referral redemption
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "AZMOTHER",
      referredByUserId: "other_uid",
      updatedAt: pastDate(600),
    })
  );

  // Verified admin can flag/adjust user
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "FLAGGED",
      suspiciousReason: "Rapid ad completion pattern",
      updatedAt: pastDate(500),
    })
  );

  // Reject tampering with accountStatus or createdAt by user
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "ACTIVE",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );
});

test("Ad completion anti-replay and transaction ledger security", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ts = pastDate(2000);

  // Create unique ad completion succeeds
  await assertSucceeds(
    aliceDb.collection("ad_completions").doc("ad_sess_001").set({
      userId: ALICE_UID,
      providerName: "Authorized Rewarded Network",
      adUnitId: "rewarded_slot_1",
      coinsAwarded: 10,
      rupeeValue: 0.1,
      durationSeconds: 15,
      verificationToken: "tok_9876543210",
      status: "VERIFIED",
      createdAt: ts,
    })
  );

  // Cannot update or delete ad completion (anti-replay)
  await assertFails(
    aliceDb.collection("ad_completions").doc("ad_sess_001").update({ coinsAwarded: 50 })
  );
  await assertFails(aliceDb.collection("ad_completions").doc("ad_sess_001").delete());

  // Valid AD_REWARD transaction succeeds
  await assertSucceeds(
    aliceDb.collection("transactions").doc("tx_ad_001").set({
      userId: ALICE_UID,
      type: "AD_REWARD",
      title: "Rewarded Ad Completed",
      description: "Earned 10 coins for eligible ad",
      coinsDelta: 10,
      rupeeAmount: 0.1,
      feeRupees: 0,
      netRupees: 0.1,
      status: "COMPLETED",
      referenceId: "ad_sess_001",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner cannot forge REFERRAL_REWARD or ADMIN_ADJUSTMENT transactions
  await assertFails(
    aliceDb.collection("transactions").doc("tx_fake_ref").set({
      userId: ALICE_UID,
      type: "REFERRAL_REWARD",
      title: "Fake Referral",
      description: "Forged",
      coinsDelta: 1000,
      rupeeAmount: 10,
      feeRupees: 0,
      netRupees: 10,
      status: "COMPLETED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds, unfiltered query denied
  await assertSucceeds(aliceDb.collection("transactions").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("transactions").get());
});

test("Withdrawals isolation, validation, and Admin approval with email_verified guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate(3000);

  // Alice creates a valid PENDING UPI withdrawal
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_001").set({
      userId: ALICE_UID,
      userName: "Alice Rivera",
      userEmail: "alice@example.com",
      method: "UPI",
      upiId: "alice@okaxis",
      coinsRedeemed: 10000,
      grossAmountRupees: 100,
      feePercent: 5,
      feeAmountRupees: 5,
      netPayableRupees: 95,
      status: "PENDING",
      transactionId: "tx_wd_001",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot self-approve withdrawal
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_001").update({
      status: "COMPLETED",
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot view Alice's payment info
  await assertFails(bobDb.collection("withdrawals").doc("wd_001").get());

  // Spoofed admin with email_verified: false is rejected!
  await assertFails(spoofedAdminDb.collection("withdrawals").get());
  await assertFails(
    spoofedAdminDb.collection("withdrawals").doc("wd_001").update({
      status: "COMPLETED",
      updatedAt: pastDate(1000),
    })
  );

  // Verified Admin can list and approve withdrawal
  await assertSucceeds(adminDb.collection("withdrawals").get());
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_001").update({
      status: "COMPLETED",
      adminNote: "Paid via UPI ref #8821",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: once COMPLETED, cannot re-update to REJECTED
  await assertFails(
    adminDb.collection("withdrawals").doc("wd_001").update({
      status: "REJECTED",
      adminNote: "Attempted double refund",
      updatedAt: pastDate(500),
    })
  );
});

test("Referral system blocks self-referral, invalid codes, and allows Admin verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate(4000);

  // Alice registers her referral code lookup
  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("AZMALICE1").set({
      code: "AZMALICE1",
      ownerUserId: ALICE_UID,
      ownerName: "Alice Rivera",
      createdAt: ts,
    })
  );

  // Alice cannot self-refer
  await assertFails(
    aliceDb.collection("referrals").doc(ALICE_UID).set({
      referrerUserId: ALICE_UID,
      referrerName: "Alice Rivera",
      referredUserId: ALICE_UID,
      referredUserName: "Alice Rivera",
      referralCode: "AZMALICE1",
      rewardCoins: 1000,
      rewardRupees: 10,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot refer with non-existent code
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).set({
      referrerUserId: ALICE_UID,
      referrerName: "Alice Rivera",
      referredUserId: BOB_UID,
      referredUserName: "Bob Chen",
      referralCode: "DOESNOTEXIST",
      rewardCoins: 1000,
      rewardRupees: 10,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob creates valid PENDING referral under his own UID
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set({
      referrerUserId: ALICE_UID,
      referrerName: "Alice Rivera",
      referredUserId: BOB_UID,
      referredUserName: "Bob Chen",
      referralCode: "AZMALICE1",
      rewardCoins: 1000,
      rewardRupees: 10,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can query her invited friends
  await assertSucceeds(
    aliceDb.collection("referrals").where("referrerUserId", "==", ALICE_UID).get()
  );

  // Verified Admin can approve referral
  await assertSucceeds(
    adminDb.collection("referrals").doc(BOB_UID).update({
      status: "VERIFIED",
      rewardCoins: 1000,
      rewardRupees: 10,
      updatedAt: pastDate(1000),
    })
  );
});

test("Notifications subcollection, App Settings, Announcements, and Support Tickets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate(3000);

  // Notifications subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      title: "+10 Coins Earned",
      message: "Completed rewarded ad session.",
      category: "EARNING",
      read: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({ read: true })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());

  // App Settings writable only by Admin, readable by signed-in users
  const settingsPayload = {
    adsEnabled: true,
    coinsPerAd: 10,
    dailyAdLimit: 20,
    adDurationSeconds: 15,
    adProviderName: "Authorized Rewarded Ads SDK",
    adDisclosureText: "Rewards depend on completed eligible ads and provider policies. Income is not guaranteed.",
    coinsPerRupee: 100,
    referralRewardCoins: 1000,
    minWithdrawalRupees: 100,
    withdrawalFeePercent: 5,
    maintenanceMode: false,
    supportEmail: "support@azuremint.app",
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("app_settings").doc("global").set(settingsPayload));
  await assertSucceeds(adminDb.collection("app_settings").doc("global").set(settingsPayload));
  await assertSucceeds(aliceDb.collection("app_settings").doc("global").get());

  // Announcements
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      title: "Welcome to AzureMint",
      message: "Earn 10 coins per eligible rewarded ad.",
      priority: "HIGH",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("announcements").where("active", "==", true).get());
  await assertFails(aliceDb.collection("announcements").get());

  // Support ticket
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("t1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      subject: "Payout timing question",
      message: "How long does UPI verification take?",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("support_tickets").doc("t1").get());
});
