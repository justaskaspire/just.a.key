# just.a.key

**Your keyboard. Your habits. Your intelligence.**

just.a.key is an independent, local-first Android keyboard project. Its first milestone is a reliable native keyboard foundation; prediction, learning, multilingual intelligence and optional AI will be added in measured stages.

## Product principles
- Fast ordinary typing must never depend on a network connection.
- Personal learning data stays on-device by default.
- Learning is user-controlled: automatic learning can be paused, reviewed and cleared.
- Advanced online AI is optional and requires an explicit user action.
- Existing projects may be studied as references; just.a.key has its own architecture and implementation.

## V0.1 foundation
- Native Android Input Method Service.
- Basic QWERTY keyboard with shift, backspace, space and enter.
- Language-switch key using Android's IME switching mechanism.
- Simple setup screen with shortcuts to Android keyboard settings.
- GitHub Actions debug build.

## Planned languages
English, Russian, Tajik and Uzbek. Layout availability and language intelligence (dictionary, prediction, autocorrection and speech recognition) are separate capabilities and will be validated individually.

## Build
Open the project in Android Studio, or use the included GitHub Actions workflow to build a debug APK.

Requirements: JDK 17, Android SDK platform 36, Gradle 8.13.

## Privacy
The V0.1 keyboard does not send typed text to a server. Personal learning is not part of this initial foundation. Before adding learning or AI features, their field restrictions, consent flow and data handling will be implemented and tested.

## Status
Early development — not ready for daily use yet.
