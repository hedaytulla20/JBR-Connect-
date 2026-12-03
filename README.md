# JBR GLOBAL - Android Shopping Marketplace

A real Android shopping app (Kotlin + Jetpack Compose + Firebase) built from the
JBR GLOBAL interactive demo: same navy / orange / olive identity, same hero,
category chips, product cards, footer with the six policy pages, zoom toolbar,
copy/share links and admin control centre - but backed by Firestore, not mock data.

**Package:** `com.jbrglobal.app` · **minSdk 24** · **targetSdk 34** · **Kotlin 2.0** · **Compose BOM 2024.09**

---

## 1. What is implemented

### Customer app
| Feature | Status | Where |
|---|---|---|
| Home with hero, categories, featured + product grid | Live Firestore | `ui/home` |
| Category browsing | Live Firestore | `ui/home`, `ui/catalog` |
| Product listing with search, category, price range, in-stock filter, sorting | Live Firestore | `ui/catalog` |
| Product detail with multi-image gallery, discount, stock | Live Firestore | `ui/product` |
| Cart (add / quantity / remove / totals / free-shipping rule) | Firestore, per user | `ui/cart` |
| Buy now | Firestore | `ui/product` |
| Wishlist | Firestore, per user | `ui/wishlist` |
| Checkout with saved addresses + new address, COD and Razorpay | Firestore + Cloud Functions | `ui/checkout` |
| Order history, live status timeline, tracking note, cancellation | Firestore | `ui/orders` |
| Order notifications | Local notifications on status change | `core/Notifications.kt` |
| Registration / login (email + password, Google Sign-In) | Firebase Auth | `ui/auth` |
| Profile + delivery address management | Firestore | `ui/profile` |
| Dynamic pages, six policy pages, zoom in/out/reset, copy link, share | Firestore | `ui/pages` |
| Footer with brand, six policy links, phone / email / location | Firestore `settings/footer` | `ui/components/ShopComponents.kt` |
| Exact-page deep links (`/privacy-policy`, `/product/<id>`) | App Links + `jbrglobal://` | `AndroidManifest.xml`, `ui/Nav.kt` |

### Admin panel (same APK, role-gated)
| Feature | Status |
|---|---|
| Dashboard: products, categories, orders, open orders, revenue, customers | Live |
| Products: add / edit / delete, multiple images (Firebase Storage), price, discount price, stock, featured, active | Live |
| Categories: create / edit / delete, order, visibility | Live |
| Orders: filter, open, update status, tracking note, cancel + stock restore | Live |
| Customers: list of registered accounts with roles | Live |
| Page builder: unlimited pages, sections (heading / text / bullets / image), reorder, publish, slug, footer visibility | Live |
| Footer & contact management + one-tap install of the six policy pages | Live |

Admin access is controlled by `users/{uid}.role == "admin"` in Firestore, enforced
by security rules (see `firebase/firestore.rules`). A customer can never write
products, pages or other customers' data - and cannot promote themselves.

---

## 2. Build the APK with GitHub Actions

1. Push to `main` (or run **Actions > Build JBR GLOBAL APK > Run workflow**).
2. Open the finished run and download:
   - `JBR-GLOBAL-debug-apk` - installs immediately, no signing setup needed
   - `JBR-GLOBAL-release-apk` - signed with your keystore when the secrets exist,
     otherwise signed with the debug key so it still installs
3. On a phone: allow "install unknown apps" for your browser/file manager, open the
   APK, install.

Local build: `./gradlew :app:assembleDebug` (JDK 17, Android SDK 34).

### Repository secrets (optional but recommended)
| Secret | Purpose |
|---|---|
| `GOOGLE_SERVICES_JSON` | Full contents of your Firebase `google-services.json` |
| `KEYSTORE_BASE64` | Base64 of your release `.jks` |
| `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | Keystore credentials |
| `RAZORPAY_KEY_ID` | Public Razorpay key id (safe in the app) |
| `GOOGLE_WEB_CLIENT_ID` | OAuth **web** client id for Google Sign-In |
| Variable `DEEP_LINK_HOST` | Your domain, e.g. `jbrglobal.web.app` |

Without `GOOGLE_SERVICES_JSON` the build still succeeds but the app opens on a
"Firebase is not connected yet" screen - it never shows fake products.
**See [SETUP_FIREBASE.md](SETUP_FIREBASE.md) for the phone-friendly walkthrough.**

---

## 3. Architecture

```
app/src/main/java/com/jbrglobal/app/
  MainActivity.kt          single activity, deep-link handling, notification permission
  JbrApp.kt                Firebase init + notification channel
  core/                    ServiceLocator (manual DI), theme, formatting, deep links,
                           notifications, store config (shipping rules)
  data/                    models + Firestore repositories (all real-time listeners)
  ui/                      Compose screens, one ViewModel per screen
    components/            product card, footer, zoom toolbar, shell (top/bottom bars)
    auth, home, catalog, product, cart, checkout, orders, wishlist, profile, pages
    admin/                 dashboard, products, product editor, categories, orders,
                           customers, page builder, footer settings
firebase/
  firestore.rules          role-based rules (public catalogue, private carts/orders)
  storage.rules            image uploads limited to admins, 8 MB, image/* only
  functions/index.js       Razorpay order creation, signature verification, webhook
web/index.html             browser fallback for shared links (deep link -> Play Store)
```

Real-time sync: every screen reads from Firestore snapshot listeners, so an admin
edit appears in the customer app instantly without a refresh.

### Data model
```
users/{uid}                     name, email, phone, role, createdAt
users/{uid}/addresses/{id}      label, fullName, phone, line1, line2, city, state, pincode, isDefault
products/{id}                   title, description, price, discountPrice, categoryId, categoryName,
                                images[], stock, featured, active, createdAt, updatedAt
categories/{id}                 name, imageUrl, order, active
carts/{uid}/items/{productId}   title, price, image, qty, stock
wishlists/{uid}/items/{productId}  same shape
orders/{id}                     userId, items[], subtotal, shipping, total, status, paymentMethod,
                                paymentStatus, razorpayOrderId, razorpayPaymentId, address,
                                trackingNote, statusHistory[], createdAt, updatedAt
pages/{slug}                    title, subtitle, sections[], published, isPolicy, showInFooter, order
settings/footer                 brand, tagline, description, phone, email, location, copyright
```

---

## 4. Deploy the Firebase backend (rules + functions + hosting)

```bash
npm i -g firebase-tools
firebase login
cd firebase
firebase use <your-project-id>
firebase deploy --only firestore:rules,firestore:indexes,storage
firebase deploy --only functions        # Razorpay server (needs Blaze plan)
firebase deploy --only hosting          # optional: browser fallback for shared links
```

Razorpay secrets (never in the app, never in this repo):
```bash
firebase functions:secrets:set RAZORPAY_KEY_ID
firebase functions:secrets:set RAZORPAY_KEY_SECRET
firebase functions:secrets:set RAZORPAY_WEBHOOK_SECRET
```
Then add the webhook `https://asia-south1-<project>.cloudfunctions.net/razorpayWebhook`
in the Razorpay dashboard for `payment.captured`, `payment.failed`, `order.paid`.

**Razorpay flow implemented:** order is created in Firestore -> Cloud Function
recomputes the amount from the order items and creates the Razorpay order with the
secret key -> app opens Razorpay's hosted checkout with the public key + order id ->
the returned `payment_id` + `signature` are verified with HMAC-SHA256 on the server ->
only then is the order marked `PAID` / `CONFIRMED`. Payment failures and cancellations
cancel the order and restore stock. No payment is ever simulated locally.

---

## 5. Deep links (exact page, not the home screen)

* App Links: `https://<DEEP_LINK_HOST>/<slug>` and `https://<DEEP_LINK_HOST>/product/<id>`
* Custom scheme: `jbrglobal://page/<slug>`, `jbrglobal://product/<id>`
* Copy Page Link / Share Page copy exactly that URL for the current page.

To make Android open your links automatically:

1. Set the `DEEP_LINK_HOST` variable (or `gradle.properties` value) to a domain you
   control, e.g. your Firebase Hosting domain `your-project.web.app`.
2. Host `https://<domain>/.well-known/assetlinks.json` with your app's SHA-256:
   ```json
   [{
     "relation": ["delegate_permission/common.handle_all_urls"],
     "target": {
       "namespace": "android_app",
       "package_name": "com.jbrglobal.app",
       "sha256_cert_fingerprints": ["<SHA-256 from the CI log>"]
     }
   }]
   ```
   The workflow prints the SHA-1 and SHA-256 of every APK it builds.
3. Reinstall the app; verify with `adb shell pm get-app-links com.jbrglobal.app`.

If the app is not installed, the same URL is served by `web/index.html`, which tries
the custom scheme and offers the Play Store link.

---

## 6. First-run checklist (5 minutes)

1. **Firebase console > Authentication** - enable Email/Password and Google.
2. **Firestore** - create the database (production mode) and deploy the rules.
3. **Storage** - enable it and deploy the storage rules.
4. **Make yourself admin** - in Firestore, open `users/{your-uid}` and set
   `role` = `admin` (create the field if missing). Sign out and in again.
5. **Admin > Pages > Install 6 policy pages** - writes the six real policy pages
   (About Us, Contact Us, Privacy Policy, Terms & Conditions, Return & Cancellation,
   Shipping & Delivery) and the footer settings. Edit them freely.
6. **Admin > Categories** - add your categories, then **Admin > Products** - add
   products with images.
7. Add the app's SHA-1 in Firebase (Project settings) so Google Sign-In works.

---

## 7. Honest status

Verified in this repo:
* The project compiles: `:app:compileDebugKotlin` succeeds, resources and manifest
  merge, Firebase Gradle plugin processes the config.
* All data paths use Firestore/Storage/Auth APIs - there is no mock catalogue.

Not verified here (needs your Firebase project and a physical device):
* End-to-end Firestore reads/writes against **your** project (no credentials in this
  environment), and therefore no live admin/customer sync test yet.
* Google Sign-In (needs your OAuth web client id + SHA-1).
* Razorpay live/test payments (needs your keys, Blaze plan and a real checkout).
* App Links verification (needs your domain + `assetlinks.json`).
* The APK build itself runs in GitHub Actions; this sandbox has a 2 GB memory limit
  which makes local dexing impractical, so the APK is produced by the workflow.

Known limitations worth knowing:
* Order totals are computed on the client and validated by the rules only for
  status/payment fields. For Razorpay the server recomputes the amount from the order
  items, so an online payment can never be underpaid; for cash-on-delivery, keep
  prices admin-controlled and review orders in the admin panel.
* Order notifications are local (fired while the app is running). Add Firebase Cloud
  Messaging with a token stored on `users/{uid}` for push when the app is closed.
* Stock is reserved when an order is created and restored if it is cancelled or the
  payment fails - two customers buying the last unit at the same moment are serialised
  by the Firestore transaction.

---

## 8. Project layout

```
.github/workflows/build-apk.yml   CI: debug + release APK, signing, artifacts, release
app/                              Android app (Compose)
firebase/                         rules, indexes, Cloud Functions (Razorpay)
web/                              browser fallback for shared links
SETUP_FIREBASE.md                 phone-friendly Firebase walkthrough
```
