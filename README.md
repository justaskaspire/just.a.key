# just.a.key

**Your keyboard. Your habits. Your intelligence.**

just.a.key is an independent, local-first Android keyboard. The current milestone focuses on a reliable native input-method foundation and multilingual key entry.

## Current foundation

- Native Android `InputMethodService`.
- Responsive custom keyboard view with separate toolbar and key rows.
- English QWERTY, Russian Cyrillic, Tajik Cyrillic, Uzbek Latin and Uzbek Cyrillic layouts.
- Internal language switching and Android input-method subtype declarations.
- Number, decimal and telephone input layouts.
- Email- and URL-aware bottom-row shortcuts.
- Primary and secondary symbol pages.
- Shift, Caps Lock, backspace repeat, long-press character alternatives and spacebar cursor movement.
- Editor action handling for explicit Search/Go/Send/Next/Done-style actions, and newline support in multiline fields.
- Context-sensitive layout selection using Android `EditorInfo`.
- Unicode-aware deletion using Android ICU character boundaries.
- GitHub Actions debug APK build.

## Product principles

- Ordinary typing must work without a network connection.
- Personal learning data stays on-device by default.
- Learning will be user-controlled: it can be paused, reviewed and cleared.
- Password fields and fields that prohibit personalized learning must never contribute to personalization.
- Optional online AI will require an explicit user action.
- just.a.key has its own implementation and architecture.

## Planned language intelligence

Character entry and language intelligence are separate capabilities. Dictionaries, next-word prediction, autocorrection, glide typing, voice input and handwriting are not yet implemented.

## Build

Open the project in Android Studio, or use the included GitHub Actions workflow to build a debug APK.

Requirements: JDK 17, Android SDK platform 36, Gradle 8.13.

## Privacy

The current keyboard does not send typed text to a server and does not implement a learning engine. Future learning and AI features must include field restrictions, user controls and documented data handling before release.

## Status

Early development. The new keyboard foundation requires installation and real-device testing before it should be used as a daily keyboard.
