# MAYA AI — আপডেটেড Android প্রজেক্ট

এই ZIP-এ তোমার দেওয়া `maya_app_v3.3_fix.zip` প্রজেক্টের ওপর সীমিত, যাচাইযোগ্য আপডেট করা হয়েছে। এটি সম্পূর্ণ নতুন অ্যাপ নয় এবং বাস্তব Android ডিভাইসে পরীক্ষা না করে একে production-ready বলা হচ্ছে না।

## এই আপডেটে যা বদলেছে

- Gemini API key এখন Android Keystore-এ তৈরি AES-GCM key দিয়ে encrypt করে রাখা হয়। আগের সংস্করণের plain-text `api_key` থাকলে প্রথমবার পড়ার সময় encrypted storage-এ migrate করার চেষ্টা করে।
- API key যাচাই ও সংরক্ষণের পর সেটআপের নির্দেশনা Android Text-to-Speech দিয়ে শোনানো হয়। মাইক্রোফোন অনুমতি দেওয়ার আগে Gemini microphone session শুরু করা হয় না।
- Permission stage পুনরায় render হলে একই ভয়েস নির্দেশ বারবার পাঠানো হয় না। প্রতিটি permission row-তে কারণ দেখানো হয়।
- Dashboard-এ reference অনুযায়ী Today's Briefing এবং Live Intelligence বিভাগ যোগ হয়েছে। Memory, network ও battery-এর জন্য বাস্তব ডিভাইস ডেটা দেখায়; Calendar/Email integration না থাকলে তা স্পষ্টভাবে জানায়। CPU/temperature-এর জন্য সমর্থিত নির্ভরযোগ্য ডেটা না থাকলে `—` দেখায়।
- Dashboard ছোট স্ক্রিনে scroll করা যায় এবং central orb-এর উচ্চতা স্থির করা হয়েছে।
- WebSocket URL-এ API key URL-encode করা হয়েছে।
- Version name `3.3.1` করা হয়েছে।

## গুরুত্বপূর্ণ সীমাবদ্ধতা

- এই পরিবেশে Android SDK/Gradle build runner নেই; তাই APK build বা real-device test সম্পন্ন করা হয়নি। GitHub Actions workflow দিয়ে build করো।
- Gemini Live-এর model/API compatibility Google-এর বর্তমান অ্যাকাউন্ট, API access ও supported model-এর ওপর নির্ভরশীল।
- Floating overlay, Accessibility, wake-word/background microphone এবং সব phone-control action Android version ও manufacturer-এর সীমার মধ্যে কাজ করবে।
- Calendar, Gmail, email inbox, meetings এবং reminders-এর প্রকৃত data integration এই আপডেটে যোগ হয়নি; dashboard-এ সেগুলোকে connected বলে দেখানো হয় না।
- API key app-এর নিজস্ব encrypted local storage-এ থাকে; production distribution-এ নিজস্ব secure backend/token broker আরও নিরাপদ architecture হতে পারে।

## GitHub Actions দিয়ে APK build

1. GitHub-এ একটি নতুন repository তৈরি করো।
2. এই ZIP extract করে `maya_app` ফোল্ডারের **ভেতরের সব ফাইল** repository root-এ upload/push করো। Repository root-এ `app/`, `build.gradle`, `settings.gradle`, `.github/` থাকবে।
3. GitHub repository → **Actions** → `build-apk` workflow → **Run workflow** চাপো; অথবা `main` branch-এ push করো।
4. Workflow শেষ হলে run-এর **Artifacts** অংশ থেকে `maya-debug-apk` ডাউনলোড করো।
5. ZIP artifact extract করলে `app-debug.apk` পাবে।

## Termux commands

নিচের commands ধরে নেয় ZIP ফাইলটি Android-এর Download ফোল্ডারে আছে এবং Termux-এ storage access দেওয়া হয়েছে:

```bash
termux-setup-storage
pkg update -y
pkg install git unzip -y
mkdir -p ~/maya_release
cp /sdcard/Download/MAYA_AI_3.3.1_GITHUB.zip ~/maya_release/
cd ~/maya_release
unzip -o MAYA_AI_3.3.1_GITHUB.zip
cd maya_app
```

GitHub-এ repository তৈরি করার পর `USERNAME` ও `REPOSITORY` নিজের তথ্য দিয়ে বদলে চালাও:

```bash
git init
git add .
git commit -m "Maya AI 3.3.1 update"
git branch -M main
git remote add origin https://github.com/USERNAME/REPOSITORY.git
git push -u origin main
```

যদি GitHub authentication চায়, GitHub-এর অনুমোদিত sign-in/token পদ্ধতি ব্যবহার করো; account password command-এ লিখবে না।

## ZIP-এর কাঠামো

```text
maya_app/
  app/
  .github/workflows/build-apk.yml
  build.gradle
  gradle.properties
  settings.gradle
  README_MAYA_BN.md
```
