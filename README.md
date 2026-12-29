# দেশ কিবোর্ড (Desh Keyboard)

১০০% অফলাইন বাংলা ও ইংরেজি সিস্টেম কিবোর্ড (Android IME) — ইমোজি মিক্স স্টুডিও, RGB মেকানিক্যাল লাইটিং, ক-খ-গ সিরিয়াল লেআউট, ফোনেটিক (EN→বাংলা), প্রভাত, ইউনিজয়, গ্লাইড টাইপিং, ভয়েস টাইপিং ও ক্লিপবোর্ড ম্যানেজারসহ।

## GitHub Actions থেকে APK বিল্ড ও ডাউনলোড করার নিয়ম

এই প্রজেক্টে `.github/workflows/build-apk.yml` যুক্ত করা হয়েছে, যা স্বয়ংক্রিয়ভাবে APK বিল্ড করে:

1. কোডটি GitHub-এ পুশ/সিঙ্ক করুন।
2. GitHub রিপোজিটরির **Actions** ট্যাবে যান।
3. **Build Desh Keyboard APK** ওয়ার্কফ্লো সিলেক্ট করুন (প্রয়োজনে **Run workflow** চাপুন)।
4. বিল্ড শেষ হলে নিচের **Artifacts** অংশ থেকে **`DeshKeyboard-debug-apk`** ডাউনলোড করুন।
5. ZIP ফাইলটি এক্সট্র্যাক্ট করে `DeshKeyboard-debug.apk` ফোনে ইনস্টল করুন।

> নোট: `debug.keystore` ফাইলটি `.gitignore`-এ থাকে, কিন্তু ওয়ার্কফ্লোটি নিজেই `debug.keystore.base64` থেকে ডিকোড করে (অথবা না থাকলে `keytool` দিয়ে তৈরি করে) সাইন্ড APK বিল্ড করে।

## (ঐচ্ছিক) Signed Release APK বিল্ড করতে চাইলে

GitHub রিপোজিটরির **Settings → Secrets and variables → Actions**-এ নিচের ৩টি Secret যোগ করুন:

- `KEYSTORE_BASE64`: আপনার `my-upload-key.jks` ফাইলের base64 টেক্সট (`upload` alias-সহ)
- `STORE_PASSWORD`: keystore password
- `KEY_PASSWORD`: key password

এগুলো সেট থাকলে ওয়ার্কফ্লোটি `DeshKeyboard-release-apk`-ও স্বয়ংক্রিয়ভাবে বিল্ড করে আপলোড করবে।

## লোকালি বিল্ড করার নিয়ম

```bash
chmod +x ./gradlew
./gradlew :app:assembleDebug
```

তৈরি হওয়া APK পাওয়া যাবে: `app/build/outputs/apk/debug/app-debug.apk`
