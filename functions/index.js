const crypto = require("crypto");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

const DATABASE_ID = "ai-studio-android-traderid-32725d90-a5b0-415b-ab29-b1407b85201d";
const db = getFirestore(DATABASE_ID);

/**
 * Role-isolated FCM push fanout.
 * FREE users are subscribed only to "signals_free"; VIP/Admins to "signals_vip".
 * FREE users never receive VIP signal details in push notification payloads.
 */
exports.dispatchNotificationPush = onDocumentCreated(
  {
    document: "notifications/{notificationId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const audience = data.targetAudience || "ALL";
    const topics = [];
    if (audience === "ALL" || audience === "FREE") topics.push("signals_free");
    if (audience === "ALL" || audience === "VIP") topics.push("signals_vip");
    if (audience === "ADMINS") topics.push("signals_admins");

    await Promise.all(
      topics.map((topic) =>
        getMessaging().send({
          topic,
          notification: {
            title: data.title,
            body: data.body,
          },
          data: {
            type: String(data.type || "ANNOUNCEMENT"),
            signalId: String(data.signalId || ""),
            audience,
          },
        })
      )
    );
  }
);

/**
 * Server-side AES-256-GCM encryption for Binance / Bybit trade-only API secrets.
 * Set EXCHANGE_VAULT_MASTER_KEY (32-byte hex) in Firebase Functions Secret Manager.
 */
exports.storeEncryptedExchangeCredentials = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Google Sign-In required.");
  }

  const uid = request.auth.uid;
  const userDoc = await db.collection("users").doc(uid).get();
  const userData = userDoc.data();
  const isVipOrAdmin = userData && (userData.vipActive === true || userData.role === "ADMIN" || userData.role === "MAIN_ADMIN");
  if (!isVipOrAdmin) {
    throw new HttpsError("permission-denied", "Active VIP membership required for trading bot connections.");
  }

  const { exchange, label, apiKey, apiSecret, testnet, tradeOnlyConfirmed, noWithdrawalConfirmed } = request.data || {};
  if (!["BINANCE", "BYBIT"].includes(exchange)) {
    throw new HttpsError("invalid-argument", "Unsupported exchange.");
  }
  if (!tradeOnlyConfirmed || !noWithdrawalConfirmed) {
    throw new HttpsError("failed-precondition", "Trade-only and no-withdrawal confirmations are required.");
  }
  if (typeof apiKey !== "string" || apiKey.length < 8 || typeof apiSecret !== "string" || apiSecret.length < 8) {
    throw new HttpsError("invalid-argument", "Valid API key and secret are required.");
  }

  const masterHex = process.env.EXCHANGE_VAULT_MASTER_KEY;
  if (!masterHex || masterHex.length !== 64) {
    throw new HttpsError("failed-precondition", "Server encryption key EXCHANGE_VAULT_MASTER_KEY is not configured.");
  }

  const keyBuf = Buffer.from(masterHex, "hex");
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv("aes-256-gcm", keyBuf, iv);
  const encryptedSecret = Buffer.concat([cipher.update(apiSecret, "utf8"), cipher.final()]);
  const authTag = cipher.getAuthTag();

  const maskedApiKey = `${apiKey.slice(0, 4)}••••${apiKey.slice(-4)}`;
  const connectionRef = db.collection("users").doc(uid).collection("exchange_connections").doc();

  await db.runTransaction(async (tx) => {
    tx.set(connectionRef, {
      userId: uid,
      exchange,
      label: String(label || `${exchange} Desk`).slice(0, 60),
      maskedApiKey,
      testnet: Boolean(testnet),
      tradeOnlyConfirmed: true,
      noWithdrawalConfirmed: true,
      status: "CONNECTED",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.set(db.collection("exchange_vault").doc(connectionRef.id), {
      userId: uid,
      exchange,
      apiKeyEncrypted: apiKey,
      secretCiphertextB64: encryptedSecret.toString("base64"),
      ivB64: iv.toString("base64"),
      tagB64: authTag.toString("base64"),
      testnet: Boolean(testnet),
      createdAt: FieldValue.serverTimestamp(),
    });
  });

  return { connectionId: connectionRef.id, maskedApiKey };
});
