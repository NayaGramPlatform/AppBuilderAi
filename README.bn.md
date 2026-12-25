# Nova Builder — বাংলা ডকুমেন্টেশন

> **ভাষা নির্বাচন:** [English README](README.md) | **বাংলা (বর্তমান)**

**দরকারি লিংক:** [Nova Builder পরিচিতি](ABOUT.md) · [প্রাইভেসি পলিসি](PRIVACY_POLICY.md) · [লাইসেন্স](LICENSE) · [কপিরাইট ও ট্রেডমার্ক](TRADEMARK_AND_COPYRIGHT.md) · [সমস্যা জানান](https://github.com/NayaGramPlatform/NovaBuilder/issues)

[![License: Proprietary - All Rights Reserved](https://img.shields.io/badge/License-All%20Rights%20Reserved-1D4ED8?style=for-the-badge)](LICENSE)
[![Commercial & Ads: Owner Only](https://img.shields.io/badge/Play%20Store%20%26%20Ads-Owner%20Only-059669?style=for-the-badge)](TRADEMARK_AND_COPYRIGHT.md)
[![Version](https://img.shields.io/badge/Version-5.4.18%20NB-0062FF?style=for-the-badge)](https://github.com/NayaGramPlatform/NovaBuilder)

**Build Your Own Apps** — একটি আধুনিক, নিরাপদ ও মডিউলার Android App Development Platform। এখানে HTML, CSS, JavaScript অথবা Visual Builder ব্যবহার করে Android অ্যাপ ডিজাইন, লাইভ প্রিভিউ, প্রোজেক্ট ম্যানেজমেন্ট, GitHub CI/CD এবং AI কোডিং সহায়তা পাওয়া যায়।

> **লাইসেন্স ও কপিরাইট নোটিশ:** Nova Builder একটি **Source-Available / Proprietary Custom License** ([`LICENSE`](LICENSE) এবং [`TRADEMARK_AND_COPYRIGHT.md`](TRADEMARK_AND_COPYRIGHT.md)) দ্বারা সংরক্ষিত। এটি **MIT বা কোনো Open Source লাইসেন্স নয়**।
> - **মালিকের (NayaGramPlatform) পূর্ণ অধিকার:** মালিক যেকোনো সময় **Google Play Store**-এ অ্যাপটি প্রকাশ করতে পারবেন, **Google AdMob / বিজ্ঞাপন (Ads)** বা সাবস্ক্রিপশন চালাতে পারবেন এবং বাণিজ্যিক লাইসেন্স দিতে পারবেন।
> - **অন্যদের জন্য অনুমতি বাধ্যতামূলক:** মালিকের **পূর্বলিখিত অনুমতি (Written Permission)** ছাড়া কেউই এই কোড কপি, পুনঃব্যবহার, মডিফাই করে বিতরণ, রি-ব্র্যান্ড, প্লে স্টোরে আপলোড বা বিজ্ঞাপন দিয়ে আয় করতে পারবেন না।

---

## Nova Builder সম্পর্কে

Nova Builder হলো NayaGramPlatform-এর একটি mobile-first Android app creation workspace। এখানে কোড এডিটর, ভিজ্যুয়াল ডিজাইন, লাইভ প্রিভিউ, প্রোজেক্ট কনফিগারেশন এবং বিল্ড ওয়ার্কফ্লোকে একই জায়গায় আনার লক্ষ্য রাখা হয়েছে। একটি ওয়েব আইডিয়া থেকে সাজানো Android প্রোজেক্ট তৈরির পথ সহজ করা এবং বিল্ডের অবস্থা, সাইনিং নিরাপত্তা ও প্ল্যাটফর্মের সীমাবদ্ধতা পরিষ্কারভাবে জানানোই এর উদ্দেশ্য।

বিস্তারিত জানতে [About পেজ](ABOUT.md), [Privacy Policy](PRIVACY_POLICY.md) এবং [অফিশিয়াল রিপোজিটরি](https://github.com/NayaGramPlatform/NovaBuilder) দেখুন।

## প্রোজেক্ট পরিচিতি ও আর্কিটেকচার (Phase 04 & Release 05)

- **অফিশিয়াল GitHub রিপোজিটরি:** `https://github.com/NayaGramPlatform/NovaBuilder`
- **Google Play অ্যাপের নাম:** `Nova Builder`
- **লক্ষ্য Release Package ID:** `org.nayagram.novabuilder`
- **বর্তমান ভার্সন:** `5.4.18 NB` (`versionCode: 13`)
- **সমর্থিত Android SDK:** `minSdk 24` – `targetSdk 37`

```text
├── .github/workflows/       # CI ও Signed Release (APK & AAB) GitHub Actions ওয়ার্কফ্লো
├── backend-build-service/   # Node.js ভিত্তিক আইসোলেটেড APK/AAB বিল্ড API, Queue ও Worker (Docker)
└── app/src/main/java/com/example/
    ├── firebase/            # Firebase App Check ও Firestore এরর হ্যান্ডলিং
    ├── data/
    │   ├── core/            # এক্সটেনসিবল FrameworkAdapter ও FrameworkRegistry
    │   ├── editor/          # CodeEditorEngine (হাইলাইটিং, ফরম্যাট, অটো-ক্লোজ, সার্চ/রিপ্লেস)
    │   ├── model/           # AppProject, ActiveBuildJob, BuildLog ও DisplayMode মডেল
    │   ├── repository/      # ইউজার-আইসোলেটেড Firestore CRUD
    │   ├── assets/          # নিরাপদ ফাইল ও ফোল্ডার ম্যানেজার ও Broken Reference ডিটেক্টর
    │   ├── builder/         # ProjectValidator, BuildEngine, ProjectZipImporter, VisualBuilderEngine ও AndroidProjectExporter
    │   ├── build/           # RemoteBuildClient (HTTPS বিল্ড সার্ভার ক্লায়েন্ট)
    │   ├── github/          # GitHub API (রিপো, ব্রাঞ্চ, পুশ/পুল, হিস্টোরি)
    │   ├── security/        # Android Keystore AES-256-GCM টোকেন ও সাইনিং ভল্ট
    │   ├── templates/       # ১১+ রেডিমেড রেসপনসিভ টেমপ্লেট ও UI স্নিপেট
    │   └── ai/              # Firebase AI Logic (Gemini) স্মার্ট এরর অ্যাসিস্ট্যান্ট
    └── ui/
        ├── theme/           # Material 3 ব্র্যান্ড থিম ও স্প্ল্যাশ কালার
        ├── auth/            # Google Sign-In (Credential Manager)
        ├── components/      # VisualBuilderPane, FileManagerPane ও ডায়ালগসমূহ
        ├── screens/         # Dashboard, Editor, Preview, Build Center, Release Readiness ও AI Help
        └── viewmodel/       # BuilderViewModel (অটো-সেভ, জব পোলিং ও স্টেট ম্যানেজমেন্ট)
```

---

## প্রধান ফিচারসমূহ ও বর্তমান অবস্থা

| ফিচার | অবস্থা | বিবরণ |
| :--- | :--- | :--- |
| **কোড এডিটর ও ভিজ্যুয়াল বিল্ডার** | **সম্পন্ন** | HTML/CSS/JS/JSON হাইলাইটিং, অটো-ইন্ডেন্ট, সার্চ/রিপ্লেস, আনডু/রিডু, অটো-সেভ, ড্র্যাগ/রি-অর্ডার ভিজ্যুয়াল ব্লক ও প্রপার্টিজ প্যানেল। |
| **নিরাপদ লাইভ প্রিভিউ** | **সম্পন্ন** | স্যান্ডবক্সড `WebView` (ফাইল/কনটেন্ট অ্যাক্সেস বন্ধ), Mobile/Tablet/Desktop/Full প্রিভিউ ও JS এরর কনসোল। |
| **অ্যাপ কনফিগারেশন স্টুডিও** | **সম্পন্ন** | অ্যাপের নাম, আইকন আপলোড (Photo Picker), প্যাকেজ আইডি (`org.nayagram.novabuilder` প্ল্যাটফর্মের জন্য সংরক্ষিত), `minSdk` (24–35), `displayMode`, ৫টি হেক্স কালার ভ্যালিডেশন ও প্রয়োজনীয় পারমিশন। |
| **বিল্ড ইঞ্জিন ও ড্যাশবোর্ড** | **সম্পন্ন** | পূর্ণ ভ্যালিডেশন, SHA-256 চেকসাম, APK/AAB টার্গেট, লাইভ জব স্ট্যাটাস (`Queued`, `Preparing`, `Building`, `Completed`, `Failed`, `Cancelled`), ক্যানসেল ও বিল্ড হিস্টোরি। |
| **প্রোজেক্ট ZIP এক্সপোর্ট ও ইমপোর্ট** | **সম্পন্ন** | সম্পূর্ণ Gradle Kotlin DSL প্রোজেক্ট ZIP এক্সপোর্ট (`nova-builder.json`, এনভায়রনমেন্ট-ভিত্তিক সাইনিং) এবং নিরাপদ ZIP ইমপোর্ট (zip-slip সুরক্ষা ও কি-স্টোর বাদ দেওয়ার নীতি)। |
| **সিকিউর রিলিজ সাইনিং ভল্ট** | **সম্পন্ন** | কি-স্টোর থাকে ডিভাইসের প্রাইভেট ব্যাকআপ-বহির্ভূত স্টোরেজে এবং পাসওয়ার্ড থাকে Android Keystore AES-256-GCM এনক্রিপশনে। ওভাররাইটের আগে নিশ্চিতকরণ নেওয়া হয়। |
| **Signed APK ও Play-রেডি AAB বিল্ড** | **CI / বিল্ড সার্ভার প্রয়োজন** | ফোনের ভেতরে বাইনারি কম্পাইল হয় না। `.github/workflows/release-nova-builder.yml` ওয়ার্কফ্লো বা নিজস্ব `backend-build-service/` (Docker + Android SDK + HTTPS) দিয়ে আসল সাইনড APK ও AAB তৈরি হয়। |

---

## ভার্সন নিয়ন্ত্রণ

Nova Builder-এর নিজস্ব অ্যাপের ভার্সন `gradle.properties`-এ কেন্দ্রীয়ভাবে রাখা হয়েছে: `NOVA_VERSION_NAME=5.4.18 NB` এবং `NOVA_VERSION_CODE=13`। Android অ্যাপ মডিউল ও Signed Release workflow একই জায়গা থেকে এই মান নেয়। Nova Builder দিয়ে তৈরি ব্যবহারকারীর অ্যাপের `versionName` ও `versionCode` আলাদা—সেগুলো App Configuration থেকে নির্ধারিত হয়।

## Release Diagnostics\n\nSigned Release workflow এখন AAB-এর ভেতরে Native Debug Symbols আছে কি না পরীক্ষা করে, আগে থেকেই stripped থাকা dependency-এর তথ্যসহ একটি রিপোর্ট তৈরি করে এবং রিপোর্টটি GitHub Release ও Actions Artifacts-এ সংরক্ষণ করে। Android Gradle Plugin `native-debug-symbols.zip` তৈরি করলে সেটিও Release-এ যুক্ত হয়। কোনো তৃতীয় পক্ষের লাইব্রেরি upstream-এ stripped হয়ে গেলে তার মূল Debug Symbols এই প্রজেক্ট থেকে পুনরুদ্ধার করা সম্ভব নয়।\n\n## Google Play রিলিজ (Signed AAB) তৈরি করার ধাপ

1. **Firebase Console:** `org.nayagram.novabuilder` প্যাকেজ নাম এবং আপনার রিলিজ SHA-1 / SHA-256 যোগ করে নতুন `google-services.json` ডাউনলোড করুন।
2. **GitHub Secrets যোগ করুন** (`Settings → Secrets and variables → Actions`):
   - `KEYSTORE_BASE64` — আপনার রিলিজ `.jks` কি-স্টোর ফাইলের Base64
   - `STORE_PASSWORD` — কি-স্টোর পাসওয়ার্ড
   - `KEY_ALIAS` — কি অ্যালায়াস
   - `KEY_PASSWORD` — কি পাসওয়ার্ড
   - `GOOGLE_SERVICES_JSON_BASE64` — নতুন `google-services.json`-এর Base64
3. **Actions → Release Nova Builder (Signed APK & AAB)** ওয়ার্কফ্লো রান করুন (`application_id`: `org.nayagram.novabuilder`, `build_target`: `both`)।
4. ওয়ার্কফ্লো শেষ হলে **Artifacts** থেকে যাচাইকৃত APK ও Google Play-রেডি সাইনড AAB ডাউনলোড করুন।

> **নিরাপত্তা নির্দেশনা:** কখনোই কোনো `.jks` / `.keystore` ফাইল, পাসওয়ার্ড, বা GitHub Personal Access Token সোর্স কোডে বা GitHub-এ কমিট করবেন না। `.gitignore` ফাইলে এগুলো স্বয়ংক্রিয়ভাবে ব্লক করা আছে।

---

## টেস্ট ও ভেরিফিকেশন কমান্ড
- ব্যাকএন্ড কিউ ও নিরাপত্তা টেস্ট: `node --test backend-build-service/test/queue.test.js`
- Firestore সিকিউরিটি রুলস টেস্ট: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
- Android ইউনিট ও Robolectric টেস্ট: `./gradlew :app:testDebugUnitTest --no-daemon`
- Debug APK ও AAB বিল্ড: `./gradlew :app:assembleDebug :app:bundleDebug --no-daemon`
