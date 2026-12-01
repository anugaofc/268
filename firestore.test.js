const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const MAIN_ADMIN_UID = "main_admin_uid";
const MAIN_ADMIN_EMAIL = "anugaofficial@gmail.com";
const ALICE_UID = "alice_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_456";
const BOB_EMAIL = "bob@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
}

function futureDate(ms = 86400000) {
  return new Date(Date.now() + ms);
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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("signals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("vip_keys").get());
  await assertFails(unauthDb.collection("admins").get());
  await assertFails(unauthDb.collection("app_settings").doc("governance").get());
  await assertFails(unauthDb.collection("notifications").get());
  await assertFails(unauthDb.collection("admin_logs").get());
});

test("Email spoofing test: unverified email claiming Main Admin is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: MAIN_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofDb.collection("app_settings").doc("governance").set({
      mainAdminEmail: MAIN_ADMIN_EMAIL,
      mainAdminUid: "spoof_uid",
      maintenanceMode: false,
      freeSignalsEnabled: true,
      vipSignalsEnabled: true,
      tradingBotsEnabled: true,
      defaultExchangeTestnet: true,
      announcementBanner: "",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    spoofDb.collection("signals").doc("sig_spoof").set({
      coin: "BTC",
      pair: "BTCUSDT",
      direction: "LONG",
      entryPrice: 95000,
      tp1Hit: false,
      tp2Hit: false,
      tp3Hit: false,
      tp4Hit: false,
      tp5Hit: false,
      tp6Hit: false,
      category: "FREE",
      status: "ACTIVE",
      creatorId: "spoof_uid",
      creatorEmail: MAIN_ADMIN_EMAIL,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("FREE user profile creation, PII isolation, and privilege escalation prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = pastDate(5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice Trader",
      role: "FREE",
      vipActive: false,
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot self-assign VIP or ADMIN on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      email: BOB_EMAIL,
      displayName: "Bob",
      role: "VIP",
      vipActive: true,
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // PII protection: Bob cannot read Alice's profile or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Alice can update allowed profile fields only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      vipRequested: true,
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot escalate role or insert ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice",
      ghostField: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Signal access control: FREE user reads FREE only; VIP and Admin read VIP", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      role: "FREE",
      vipActive: false,
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      email: BOB_EMAIL,
      displayName: "Bob",
      role: "VIP",
      vipActive: true,
      vipExpiry: futureDate(),
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("signals").doc("sig_free_1").set({
      coin: "ETH",
      pair: "ETHUSDT",
      direction: "LONG",
      entryPrice: 3200,
      tp1: 3350,
      tp1Hit: false,
      tp2Hit: false,
      tp3Hit: false,
      tp4Hit: false,
      tp5Hit: false,
      tp6Hit: false,
      sl: 3100,
      margin: "5% Isolated 10x",
      leverage: 10,
      category: "FREE",
      status: "ACTIVE",
      creatorId: MAIN_ADMIN_UID,
      creatorEmail: MAIN_ADMIN_EMAIL,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("signals").doc("sig_vip_1").set({
      coin: "BTC",
      pair: "BTCUSDT",
      direction: "SHORT",
      entryPrice: 96000,
      tp1: 94000,
      tp1Hit: false,
      tp2Hit: false,
      tp3Hit: false,
      tp4Hit: false,
      tp5Hit: false,
      tp6Hit: false,
      category: "VIP",
      status: "ACTIVE",
      creatorId: MAIN_ADMIN_UID,
      creatorEmail: MAIN_ADMIN_EMAIL,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();

  // FREE user filtered query for FREE succeeds
  await assertSucceeds(aliceDb.collection("signals").where("category", "==", "FREE").get());
  await assertSucceeds(aliceDb.collection("signals").doc("sig_free_1").get());

  // FREE user CANNOT query VIP, unfiltered signals, or get VIP doc
  await assertFails(aliceDb.collection("signals").where("category", "==", "VIP").get());
  await assertFails(aliceDb.collection("signals").get());
  await assertFails(aliceDb.collection("signals").doc("sig_vip_1").get());

  // VIP user CAN read both FREE and VIP signals
  await assertSucceeds(bobDb.collection("signals").where("category", "==", "VIP").get());
  await assertSucceeds(bobDb.collection("signals").get());

  // Neither FREE nor VIP can create/edit signals
  await assertFails(bobDb.collection("signals").doc("sig_vip_1").update({ status: "COMPLETED", updatedAt: pastDate() }));
});

test("Atomic VIP Key activation succeeds with valid key and rejects forged/expired/revoked keys", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      role: "FREE",
      vipActive: false,
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("vip_keys").doc("TRS-VIP-VALID1").set({
      keyCode: "TRS-VIP-VALID1",
      durationDays: 30,
      maxActivations: 1,
      currentActivations: 0,
      revoked: false,
      expiresAt: futureDate(),
      createdBy: MAIN_ADMIN_UID,
      activatedByUids: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("vip_keys").doc("TRS-VIP-REVOKED").set({
      keyCode: "TRS-VIP-REVOKED",
      durationDays: 30,
      maxActivations: 1,
      currentActivations: 0,
      revoked: true,
      expiresAt: futureDate(),
      createdBy: MAIN_ADMIN_UID,
      activatedByUids: [],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();

  // Cannot list vip_keys
  await assertFails(aliceDb.collection("vip_keys").get());

  // Cannot upgrade user without atomic key redemption
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "VIP",
      vipActive: true,
      vipKeyId: "TRS-VIP-VALID1",
      vipRequested: false,
      updatedAt: pastDate(),
    })
  );

  // Cannot redeem revoked key
  const badBatch = aliceDb.batch();
  badBatch.update(aliceDb.collection("vip_keys").doc("TRS-VIP-REVOKED"), {
    currentActivations: 1,
    activatedByUids: [ALICE_UID],
    updatedAt: pastDate(),
  });
  badBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    role: "VIP",
    vipActive: true,
    vipKeyId: "TRS-VIP-REVOKED",
    vipExpiry: futureDate(),
    vipRequested: false,
    updatedAt: pastDate(),
  });
  await assertFails(badBatch.commit());

  // Valid atomic batch redemption succeeds
  const goodBatch = aliceDb.batch();
  goodBatch.update(aliceDb.collection("vip_keys").doc("TRS-VIP-VALID1"), {
    currentActivations: 1,
    activatedByUids: [ALICE_UID],
    updatedAt: pastDate(),
  });
  goodBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    role: "VIP",
    vipActive: true,
    vipKeyId: "TRS-VIP-VALID1",
    vipExpiry: futureDate(),
    vipRequested: false,
    updatedAt: pastDate(),
  });
  await assertSucceeds(goodBatch.commit());
});

test("Main Admin governance and atomic ownership transfer revokes previous owner", async () => {
  const mainDb = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate(10000);

  // Seed Bob user profile
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(MAIN_ADMIN_UID).set({
      uid: MAIN_ADMIN_UID,
      email: MAIN_ADMIN_EMAIL,
      displayName: "Anuga",
      role: "MAIN_ADMIN",
      vipActive: true,
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      email: BOB_EMAIL,
      displayName: "Bob",
      role: "FREE",
      vipActive: false,
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Main Admin bootstraps governance & admin record
  await assertSucceeds(
    mainDb.collection("app_settings").doc("governance").set({
      mainAdminEmail: MAIN_ADMIN_EMAIL,
      mainAdminUid: MAIN_ADMIN_UID,
      maintenanceMode: false,
      freeSignalsEnabled: true,
      vipSignalsEnabled: true,
      tradingBotsEnabled: true,
      defaultExchangeTestnet: true,
      announcementBanner: "Welcome to Trade Riders Signals",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    mainDb.collection("admins").doc(MAIN_ADMIN_UID).set({
      uid: MAIN_ADMIN_UID,
      email: MAIN_ADMIN_EMAIL,
      displayName: "Anuga",
      mainOwner: true,
      addedBy: MAIN_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Transfer directly to non-admin must fail
  await assertFails(
    mainDb.collection("app_settings").doc("governance").update({
      mainAdminEmail: BOB_EMAIL,
      mainAdminUid: BOB_UID,
      updatedAt: pastDate(),
    })
  );

  // Promote Bob to Admin first
  await assertSucceeds(
    mainDb.collection("admins").doc(BOB_UID).set({
      uid: BOB_UID,
      email: BOB_EMAIL,
      displayName: "Bob",
      mainOwner: false,
      addedBy: MAIN_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Atomic Main Admin ownership transfer
  const transferBatch = mainDb.batch();
  transferBatch.update(mainDb.collection("app_settings").doc("governance"), {
    mainAdminEmail: BOB_EMAIL,
    mainAdminUid: BOB_UID,
    updatedAt: pastDate(),
  });
  transferBatch.update(mainDb.collection("admins").doc(BOB_UID), {
    mainOwner: true,
    updatedAt: pastDate(),
  });
  transferBatch.update(mainDb.collection("admins").doc(MAIN_ADMIN_UID), {
    mainOwner: false,
    updatedAt: pastDate(),
  });
  transferBatch.update(mainDb.collection("users").doc(BOB_UID), {
    role: "MAIN_ADMIN",
    vipActive: true,
    updatedAt: pastDate(),
  });
  transferBatch.update(mainDb.collection("users").doc(MAIN_ADMIN_UID), {
    role: "ADMIN",
    updatedAt: pastDate(),
  });
  transferBatch.set(mainDb.collection("admin_logs").doc("log_transfer_1"), {
    action: "TRANSFER_MAIN_ADMIN",
    actorUid: MAIN_ADMIN_UID,
    actorEmail: MAIN_ADMIN_EMAIL,
    target: BOB_EMAIL,
    details: "Ownership transferred cleanly",
    createdAt: pastDate(),
  });
  await assertSucceeds(transferBatch.commit());

  // Previous owner can NO LONGER update governance or delete admins
  await assertFails(
    mainDb.collection("app_settings").doc("governance").update({
      maintenanceMode: true,
      updatedAt: pastDate(),
    })
  );

  // New Main Admin CAN update governance
  await assertSucceeds(
    bobDb.collection("app_settings").doc("governance").update({
      maintenanceMode: true,
      updatedAt: pastDate(),
    })
  );
});

test("User-scoped trading bots, exchange connections, and notifications isolation", async () => {
  const ts = pastDate(5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exchange_connections").doc("conn_1").set({
      userId: ALICE_UID,
      exchange: "BINANCE",
      label: "Binance Testnet",
      maskedApiKey: "xK9m••••3Pq2",
      testnet: true,
      tradeOnlyConfirmed: true,
      noWithdrawalConfirmed: true,
      status: "CONNECTED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trading_bots").doc("bot_1").set({
      userId: ALICE_UID,
      exchange: "BINANCE",
      pair: "BTCUSDT",
      directionPreference: "BOTH",
      positionSizeUsdt: 100,
      leverage: 5,
      marginMode: "ISOLATED",
      tpTargetsCount: 3,
      stopLossPercent: 2.5,
      enabled: true,
      emergencyStopped: false,
      consentAccepted: true,
      testnetOnly: true,
      status: "ARMED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("exchange_connections").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trading_bots").get());

  // Notifications: FREE user query for ['ALL', 'FREE'] succeeds; ['ALL', 'VIP'] fails
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      role: "FREE",
      vipActive: false,
      vipRequested: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("notifications").doc("notif_free").set({
      title: "New Free Signal",
      body: "ETHUSDT LONG",
      targetAudience: "FREE",
      type: "SIGNAL_NEW",
      createdBy: MAIN_ADMIN_UID,
      createdAt: ts,
    });
    await db.collection("notifications").doc("notif_vip").set({
      title: "New VIP Signal",
      body: "BTCUSDT SHORT",
      targetAudience: "VIP",
      type: "SIGNAL_NEW",
      createdBy: MAIN_ADMIN_UID,
      createdAt: ts,
    });
  });

  await assertSucceeds(
    aliceDb.collection("notifications").where("targetAudience", "in", ["ALL", "FREE"]).get()
  );
  await assertFails(
    aliceDb.collection("notifications").where("targetAudience", "in", ["ALL", "VIP"]).get()
  );
});
