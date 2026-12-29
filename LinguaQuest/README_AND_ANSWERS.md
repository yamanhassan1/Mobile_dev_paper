# LinguaQuest

## 1. Setup
1. Open the folder in Android Studio (JDK 17).
2. Firebase console: add app `com.example.linguaquest`; enable Email/Password and Google sign-in; add your debug SHA-1 (`gradlew signingReport`, or the Gradle panel); create Firestore.
3. Download `google-services.json` (after step 2) into `app/`.
4. Add the lines of `local.properties.example` to `local.properties`. The Hugging Face token needs Inference Providers permission.
5. Publish these rules, then run. The first quiz seeds 20 words.

```
rules_version = '2';
service cloud.firestore {
  match /databases/{db}/documents {
    match /questions/{id} { allow read, write: if request.auth != null; } // after seeding: write: if false
    match /users/{uid}/{doc=**} { allow read, write: if request.auth.uid == uid; }
  }
}
```

## 2. Schema
```
questions/{word}   { "word":"Brave", "options":["Courageous","Lazy","Fearful","Quiet"],
                     "correctAnswer":"Courageous", "category":"daily", "difficulty":"easy" }
users/{uid}/attempts/{attemptId}
                   { "correct":8, "wrong":2, "percentage":80, "timestamp":1798450000000,
                     "wrongWords":["Frugal","Candid"], "feedback":"..." }
```
The 20 words are in `Repository.seed()`.

## Q1. Authentication and Firestore
Firebase Authentication manages accounts (email/password, Google, password reset) and gives each learner a UID. Firestore holds a shared `questions` collection and a private `attempts` subcollection under `users/{uid}`.

**Linking UID to results.** `Repository.attempts()` builds the path from `getCurrentUser().getUid()`, and security rules stop one user reading another's data.

**Challenges and solutions (design risks handled; keep only those you can explain or saw yourself):**
- The score must survive an AI failure, so the attempt is saved first and `feedback` is updated later.
- Retrying AI must not duplicate attempts, so one `DocumentReference` is created and reused.
- Offline, write success listeners wait for the server, so the AI call does not depend on them.

**Fetching 10.** `whereEqualTo("category", ...)` or `whereEqualTo("difficulty", ...)`, then shuffle and take 10. Single-field indexes are automatic. This downloads all matches, which suits 20 words; a large bank would need a random-key field with `limit(10)`.

## Q2. Performance and user experience
| Concern | Design |
|---|---|
| Question delay | One query per quiz; 10 questions held in memory; Firestore disk cache |
| Translation | `downloadModelIfNeeded()` then `translate()`, both asynchronous Tasks; works offline after download |
| Cloud AI | OkHttp `enqueue()` on a background thread; `runOnUiThread()` for views; 45 s timeout |
| Failure | ProgressBar, fallback word list, Retry button |
| Score | `int score`, O(1) update; `ArrayList<String>` of wrong words |
| Memory | `translator.close()` in `onDestroy()`; splash callback removed in `onStop()` |

**Patterns and structures:** Singleton and Repository (`Repository`), model class (`Question`), callback interface (`AiCoach.Listener`), `ArrayList` for ordered questions, `HashMap` for the attempt document. ViewModel/LiveData were not used; adding them is the next step to survive process or Activity recreation. The quiz is locked to portrait meanwhile.

**Limitation:** `BuildConfig` keeps the key out of source code, but it can still be extracted from the APK. Production apps should call the AI through a server or use Firebase AI Logic with App Check.

## Q3. Complete flow
```
Splash (Handler 2.5 s) --signed in--> Quiz
   |                                   ^
   +--not signed in--> Login ----------+
Quiz: choose filter -> Firestore -> 10 x (RadioGroup, Translate) -> Result
Result: save attempt -> AI Coach -> update feedback -> History
```
- **UI listeners:** `setOnClickListener` drives Login, Register, Google, Forgot Password, Translate, Next, Retry and New quiz. Dialog listeners handle filter, History and Sign out.
- **`OnCompleteListener`:** runs on success or failure. Used for email auth (check `isSuccessful()`) and translation.
- **`OnSuccessListener`:** Google credential sign-in, question loading, seeding, history, reset email.
- **`OnFailureListener`:** shows the error for sign-in, reset, queries and saves.
- **Google flow:** `CredentialManagerCallback.onResult` returns an ID token, exchanged via `signInWithCredential`; `onError` covers cancel or failure.
- **AI flow:** OkHttp `onResponse` checks the HTTP status and parses JSON, then calls `Listener.onSuccess`, which displays and caches the text. `onFailure` (network or timeout) shows the fallback.
- **Cached feedback:** History reads it from Firestore without calling the AI again.
