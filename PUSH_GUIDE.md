# Push this project to GitHub (2 minutes)

The code in this folder is a complete Android project. Push it to
`hedaytulla20/JBR-Connect-` and the `main.yml` workflow builds the APK.

```bash
cd JBR-Connect-
git init
git branch -M main
git add .
git commit -m "JBR GLOBAL Android app"
git remote add origin https://github.com/hedaytulla20/JBR-Connect-.git
git push -u origin main --force
```

The push replaces the placeholder `main.yml` already in the repo with the full
workflow (same file name, so the Actions tab keeps working).

What happens next:
1. GitHub Actions starts **Build Android APK** automatically on `main`.
2. When it finishes, open the run and download the **app-debug-apk** artifact.
3. Install it on the phone (allow "install unknown apps" for the browser).

No Firebase setup is needed just to install and open the app - it will show a
"Firebase is not connected yet" screen until you add `google-services.json`
(see SETUP_FIREBASE.md). No fake products are ever shown.
