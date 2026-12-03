# Razorpay setup (server-side, no secret in the APK)

The app never sees the Razorpay secret key. Only the public `key_id` is used.

1. **Create the Razorpay account and get keys** (Dashboard > Account & Settings >
   API Keys): `key_id` (public) and `key_secret` (private).
2. **Enable Cloud Functions** - the Razorpay calls run on Firebase Blaze plan.
3. **Store the secrets** (run once from a computer):
   ```bash
   firebase functions:secrets:set RAZORPAY_KEY_ID
   firebase functions:secrets:set RAZORPAY_KEY_SECRET
   firebase functions:secrets:set RAZORPAY_WEBHOOK_SECRET
   ```
4. **Deploy**:
   ```bash
   cd firebase && firebase deploy --only functions
   ```
5. **Add the webhook** in Razorpay Dashboard > Webhooks:
   `https://asia-south1-<project-id>.cloudfunctions.net/razorpayWebhook`
   Events: `payment.captured`, `payment.failed`, `order.paid`.
6. **Give the app the public key id** (optional): add the `RAZORPAY_KEY_ID` repository
   secret. The app actually receives the key id from the Cloud Function at payment
   time, so this is only a fallback.

## What happens on "Pay securely"

1. App creates the order in Firestore (status `PLACED`, payment `PENDING`, stock
   reserved in a transaction).
2. App calls `createRazorpayOrder` -> the function recomputes the amount from the
   order items and creates the Razorpay order with the secret key.
3. App opens Razorpay's hosted checkout (WebView) with `key_id` + `order_id`.
4. On success the app sends `payment_id` + `signature` to `verifyRazorpayPayment`.
5. The function verifies HMAC-SHA256 and marks the order `PAID` + `CONFIRMED`.
6. If the customer cancels or the payment fails, the order is cancelled and the
   reserved stock is put back.

Nothing is ever marked paid locally, so a tampered APK cannot fake a payment.

## Test it

Use Razorpay **test mode** keys and the test card `4111 1111 1111 1111`, any future
expiry, any CVV. Watch `orders/{id}` in Firestore: `paymentStatus` should flip from
`PENDING` to `PAID` only after the function returns `verified: true`.
