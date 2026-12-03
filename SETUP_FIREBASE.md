# Connect your existing Firebase project (from your phone is fine)

You already have a Firebase project for JBR GLOBAL. Do **not** create a new one.
This app only needs the project's `google-services.json` file plus two small settings.

The build never contains a permanent placeholder: until the real file is connected,
the app shows a "Firebase is not connected yet" screen instead of fake products.

---

## A. Download google-services.json

1. Open **https://console.firebase.google.com** in Chrome on your phone and sign in
   with the Google account that owns JBR GLOBAL.
2. Tap your project (the existing JBR GLOBAL one).
3. Tap the **gear icon** (top left) > **Project settings**.
4. Scroll to **Your apps**.
   * If you already see an Android app with package name `com.jbrglobal.app`, tap it.
   * If not, tap the **Android** icon, enter:
     - Android package name: `com.jbrglobal.app`
     - App nickname: `JBR GLOBAL Android`
     - Leave the SHA-1 field empty for now (step D adds it).
     Tap **Register app**.
5. Tap **Download google-services.json**. The file downloads to your phone.

## B. Put the file into the build

Pick **one** of these:

**Option 1 - GitHub secret (recommended, works from the phone)**
1. Open the repository in the GitHub app or browser.
2. **Settings > Secrets and variables > Actions > New repository secret**.
3. Name: `GOOGLE_SERVICES_JSON`
4. Value: the entire contents of the downloaded file (open it in a text editor,
   select all, copy). It starts with `{` and ends with `}`.
5. Save, then run **Actions > Build JBR GLOBAL APK > Run workflow**.

**Option 2 - commit it (only if the repo is private)**
Put the file at `app/google-services.json` in the repo. It is listed in `.gitignore`
on purpose; use "add file" on GitHub and paste the contents if you must.

**Option 3 - local build**
Copy the file to `app/google-services.json` on your computer and run
`./gradlew :app:assembleDebug`.

## C. Turn on the two login methods

1. Firebase console > **Authentication** > **Get started**.
2. **Sign-in method** tab:
   * **Email/Password** > Enable > Save.
   * **Google** > Enable > pick a support email > Save.

## D. Add the app's SHA-1 (needed for Google Sign-In)

1. Run the **Build JBR GLOBAL APK** workflow once (step B already did).
2. Open the workflow run and find the step
   **"Print signing certificate fingerprints (for App Links)"**.
3. Copy the `SHA-1` line.
4. Firebase console > **Project settings** > your Android app > **Add fingerprint** >
   paste the SHA-1 > Save. (Add the SHA-256 too if you want App Links verification.)
5. Download `google-services.json` again and update the `GOOGLE_SERVICES_JSON` secret,
   then rebuild - Google Sign-In needs the fingerprint inside the config.

## E. Database + storage

1. **Firestore Database** > Create database > **Production mode** > choose a region
   close to India (e.g. `asia-south1`).
2. **Storage** > Get started > Production mode.
3. Deploy the rules from a computer (or Firebase console > Rules > paste):
   ```bash
   cd firebase
   firebase use <your-project-id>
   firebase deploy --only firestore:rules,firestore:indexes,storage
   ```
   Or copy-paste `firebase/firestore.rules` and `firebase/storage.rules` into the
   console rule editors and press **Publish**.

## F. Make your account an admin

1. Install the APK and register an account in the app.
2. Firebase console > **Firestore** > collection `users` > open the document whose id
   looks like your user id (it has your email).
3. **Add field**: name `role`, type `string`, value `admin` > Update.
4. In the app: Account > Sign out > sign in again. The Account screen now shows
   **Admin Dashboard**.

Customers never get this: the security rules only allow reads/writes on products,
pages, settings and other users' orders when `role == "admin"`.

## G. Seed your store

1. **Admin > Categories** - add your categories (Grocery, Fashion, Electronics...).
2. **Admin > Products** - add products, upload up to 6 images each, set price,
   discount price, stock, featured and visibility.
3. **Admin > Pages > Install 6 policy pages** - creates About Us, Contact Us, Privacy
   Policy, Terms & Conditions, Return & Cancellation and Shipping & Delivery, plus the
   footer settings. Edit any of them; they are normal pages.
4. **Admin > Footer & contact** - set phone, email, location, copyright.

Everything you add here appears in the customer app immediately (real-time listeners).

## H. Deep links / sharing (optional but recommended)

1. Set the GitHub variable `DEEP_LINK_HOST` (Settings > Secrets and variables >
   Actions > Variables) to your Firebase Hosting domain, e.g. `jbr-global.web.app`.
2. Deploy the fallback site: `cd firebase && firebase deploy --only hosting`.
3. Add `https://<domain>/.well-known/assetlinks.json` with the SHA-256 printed by the
   workflow (see README section 5) so Android opens your links in the app.

## Troubleshooting

| Symptom | Fix |
|---|---|
| App opens on "Firebase is not connected yet" | `GOOGLE_SERVICES_JSON` secret missing or package name in the file is not `com.jbrglobal.app` |
| `No matching client found for package name` in CI | The JSON was built for another package name - add an Android app with `com.jbrglobal.app` |
| "Missing or insufficient permissions" | Rules not deployed, or your account has no `role: admin` |
| Google Sign-In fails (code 10) | SHA-1 not added in Firebase, or `GOOGLE_WEB_CLIENT_ID` secret missing |
| Images fail to upload | Storage rules not deployed / not on Blaze-free tier limits / file > 8 MB |
| Payment says "Could not start the payment" | Cloud Functions not deployed, or Razorpay secrets not set |
