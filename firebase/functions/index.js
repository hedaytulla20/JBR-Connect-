/**
 * JBR GLOBAL payment server
 * ------------------------------------------------------------------
 * Razorpay keys never reach the Android app. This file:
 *   1. createRazorpayOrder  - recomputes the amount from Firestore, creates the
 *                             Razorpay order with the SECRET key, returns only the
 *                             public key id + order id to the app.
 *   2. verifyRazorpayPayment- verifies the HMAC signature with the SECRET key and
 *                             marks the order PAID only when Razorpay confirms it.
 *   3. razorpayWebhook      - keeps orders in sync if the app is closed mid-payment.
 *
 * Configure secrets (never commit them):
 *   firebase functions:secrets:set RAZORPAY_KEY_ID
 *   firebase functions:secrets:set RAZORPAY_KEY_SECRET
 *   firebase functions:secrets:set RAZORPAY_WEBHOOK_SECRET
 */
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();
const db = admin.firestore();

const RAZORPAY_KEY_ID = defineSecret("RAZORPAY_KEY_ID");
const RAZORPAY_KEY_SECRET = defineSecret("RAZORPAY_KEY_SECRET");
const RAZORPAY_WEBHOOK_SECRET = defineSecret("RAZORPAY_WEBHOOK_SECRET");

const REGION = "asia-south1";

function basicAuth(keyId, keySecret) {
  return "Basic " + Buffer.from(`${keyId}:${keySecret}`).toString("base64");
}

async function razorpayRequest(path, keyId, keySecret, body) {
  const response = await fetch(`https://api.razorpay.com/v1/${path}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: basicAuth(keyId, keySecret),
    },
    body: JSON.stringify(body),
  });
  const data = await response.json();
  if (!response.ok) {
    const message = (data && data.error && data.error.description) || "Razorpay request failed";
    throw new Error(message);
  }
  return data;
}

async function markPaid(orderRef, paymentId, signature) {
  const orderSnap = await orderRef.get();
  const order = orderSnap.data() || {};
  await orderRef.update({
    paymentStatus: "PAID",
    razorpayPaymentId: paymentId,
    razorpaySignature: signature || "",
    status: order.status === "CANCELLED" ? "CANCELLED" : "CONFIRMED",
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    statusHistory: admin.firestore.FieldValue.arrayUnion({
      status: "CONFIRMED",
      at: new Date(),
      note: `Payment received (${paymentId})`,
    }),
  });
}

exports.createRazorpayOrder = onCall(
  { region: REGION, secrets: [RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET] },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to pay");
    const orderId = request.data && request.data.orderId;
    if (!orderId) throw new HttpsError("invalid-argument", "orderId is required");

    const orderRef = db.collection("orders").doc(orderId);
    const snap = await orderRef.get();
    if (!snap.exists) throw new HttpsError("not-found", "Order not found");

    const order = snap.data();
    if (order.userId !== request.auth.uid) {
      throw new HttpsError("permission-denied", "This order belongs to another account");
    }
    if (order.paymentStatus === "PAID") {
      throw new HttpsError("failed-precondition", "Order is already paid");
    }
    if (order.status === "CANCELLED") {
      throw new HttpsError("failed-precondition", "Order was cancelled");
    }

    // Amount is recomputed on the server from the stored order items, never trusted from the app.
    const items = Array.isArray(order.items) ? order.items : [];
    const subtotal = items.reduce((sum, item) => sum + Number(item.price) * Number(item.qty), 0);
    const shipping = Number(order.shipping) || 0;
    const amount = Math.round((subtotal + shipping) * 100);
    if (amount < 100) throw new HttpsError("failed-precondition", "Amount too small");

    const keyId = RAZORPAY_KEY_ID.value();
    const keySecret = RAZORPAY_KEY_SECRET.value();

    let razorpayOrderId = order.razorpayOrderId || "";
    if (!razorpayOrderId) {
      const rzpOrder = await razorpayRequest("orders", keyId, keySecret, {
        amount,
        currency: "INR",
        receipt: orderId,
        notes: { orderId, userId: order.userId },
      });
      razorpayOrderId = rzpOrder.id;
      await orderRef.update({ razorpayOrderId, razorpayAmount: amount });
    }

    return { keyId, razorpayOrderId, amount, currency: "INR" };
  }
);

exports.verifyRazorpayPayment = onCall(
  { region: REGION, secrets: [RAZORPAY_KEY_SECRET] },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to verify payment");
    const { orderId, razorpayOrderId, razorpayPaymentId, signature } = request.data || {};
    if (!orderId || !razorpayOrderId || !razorpayPaymentId || !signature) {
      throw new HttpsError("invalid-argument", "Missing payment verification fields");
    }

    const orderRef = db.collection("orders").doc(orderId);
    const snap = await orderRef.get();
    if (!snap.exists) throw new HttpsError("not-found", "Order not found");
    const order = snap.data();
    if (order.userId !== request.auth.uid) {
      throw new HttpsError("permission-denied", "This order belongs to another account");
    }
    if (order.razorpayOrderId && order.razorpayOrderId !== razorpayOrderId) {
      throw new HttpsError("invalid-argument", "Razorpay order mismatch");
    }

    const expected = crypto
      .createHmac("sha256", RAZORPAY_KEY_SECRET.value())
      .update(`${razorpayOrderId}|${razorpayPaymentId}`)
      .digest("hex");

    const valid = expected.length === signature.length &&
      crypto.timingSafeEqual(Buffer.from(expected), Buffer.from(signature));

    if (!valid) {
      await orderRef.update({
        paymentStatus: "FAILED",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        trackingNote: "Payment signature verification failed",
      });
      return { verified: false };
    }

    await markPaid(orderRef, razorpayPaymentId, signature);
    return { verified: true };
  }
);

exports.razorpayWebhook = onRequest(
  { region: REGION, secrets: [RAZORPAY_WEBHOOK_SECRET] },
  async (req, res) => {
    const signature = req.headers["x-razorpay-signature"];
    const rawBody = req.rawBody ? req.rawBody.toString() : JSON.stringify(req.body);
    const expected = crypto
      .createHmac("sha256", RAZORPAY_WEBHOOK_SECRET.value())
      .update(rawBody)
      .digest("hex");

    if (!signature || signature !== expected) {
      res.status(400).send("invalid signature");
      return;
    }

    const event = req.body && req.body.event;
    const payment = (req.body && req.body.payload && req.body.payload.payment &&
      req.body.payload.payment.entity) || {};
    const orderId = (payment.notes && payment.notes.orderId) || payment.receipt;
    if (!orderId) {
      res.status(200).send("ignored");
      return;
    }

    const orderRef = db.collection("orders").doc(orderId);
    if (event === "payment.captured" || event === "order.paid") {
      await markPaid(orderRef, payment.id || "", "");
    } else if (event === "payment.failed") {
      await orderRef.update({
        paymentStatus: "FAILED",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        trackingNote: (payment.error_description || "Payment failed"),
      });
    }
    res.status(200).send("ok");
  }
);
