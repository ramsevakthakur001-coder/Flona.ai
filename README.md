# FLONA AI — Android voice companion

FLONA is a friendly female AI assistant powered by Google Gemini. It speaks Hindi, English and Hinglish,
controls supported phone functions, and asks for confirmation before anything sensitive.

## Architecture

```
Android app (Kotlin + Jetpack Compose)
   │  HTTPS, user's key sent per request in a header
   ▼
FLONA backend (Node/Express)  — rate limiting, model allow-list, no key logging
   │
   ▼
Google Gemini API (generateContent)
```

The Gemini key is entered in Settings, encrypted on-device (EncryptedSharedPreferences),
and never placed in the APK. The backend may optionally use a server-side `GEMINI_API_KEY` instead.

## 1. Deploy the backend

Deploy `backend/` to Render, Railway, Cloud Run, or any Node 18+ host.
Set `PORT` (usually provided). `GEMINI_API_KEY` is optional. Use HTTPS in production.

```
cd backend && npm install && npm start
```

## 2. Configure cloud build (GitHub Actions)

Push this repo to GitHub, then add these repository secrets:

| Secret | Required | Purpose |
|---|---|---|
| `FLONA_BACKEND_URL` | yes | e.g. `https://flona-backend.example.com/` (trailing slash) |
| `KEYSTORE_BASE64` | for signed AAB | `base64 -w0 release.jks` |
| `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | for signed AAB | Keystore details |

Run the workflow (Actions → Build FLONA AI). Download the APK and AAB from the run's artifacts.
Create a keystore once with: `keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias flona`.

## 3. Enable "Hey Flona" wake word (optional)

1. Create a free Picovoice account and copy your AccessKey.
2. In the Picovoice Console, train a custom keyword "Hey Flona" for Android.
3. Save it as `android/app/src/main/assets/hey_flona_android.ppn`.
4. In FLONA Settings, paste the AccessKey and enable the wake word.

## 4. Screen control (optional)

Settings → Permissions → "Enable screen control". Android requires you to enable the
FLONA accessibility service manually. It only scrolls, goes back/home, and taps items you name.

## Safety

- WhatsApp messages and phone calls always show a confirmation dialog first.
- The red Emergency Stop button halts voice, wake word, and screen automation immediately.
- API keys and chat history stay on the device. Only chat text (and images you attach) go to the backend.

## Known limits

- Female voice availability depends on the device's installed TTS engine. Pick the voice you prefer in Settings.
- Notes, to-do lists, weather, and daily briefing are not implemented yet; they are the next milestone.
- Google Play restricts QUERY_ALL_PACKAGES and Accessibility-based automation. Plan for review if you publish.
