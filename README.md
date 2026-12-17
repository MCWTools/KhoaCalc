# KhoaCalc 0.1.0

Android Studio starter project for the first KhoaCalc milestone.

## Included in this first build
- Native Kotlin + Jetpack Compose calculator UI.
- Scientific keypad starter layout with SHIFT/ALPHA state indicators.
- Recursive-descent expression parser and AST-style precedence handling.
- BigDecimal arithmetic with a 50-digit working context.
- Parentheses, +, -, ×, ÷, remainder, powers, square roots.
- sin, cos, tan, log, ln (currently evaluated through Double, so these are approximate).
- pi, e, Ans, basic memory keys, calculation history for the current app session.
- Calculation work dispatched off the UI thread.

## Build
1. Open this folder in Android Studio.
2. Use JDK 17.
3. Allow Gradle sync to download dependencies.
4. Build > Build Bundle(s) / APK(s) > Build APK(s).

The project requires Android SDK 35. If your installed Android Studio uses a newer compatible plugin/SDK, update the versions in the Gradle files together.

## Important limitations
This is a runnable foundation, not the complete specification. It does **not** yet implement persistent Room history, a structured fraction editor, full SHIFT/ALPHA key mapping, symbolic algebra, arbitrary-precision transcendental functions, equation solving, matrices, graphs, calculus, or the other later roadmap modules. Do not treat the current trig/log output as arbitrary-precision accurate: those functions currently pass through Kotlin Double.

## Suggested next milestone
0.1 hardening: add parser unit tests, implicit multiplication, variable assignment UI, persistent history/variables with Room, proper angle-mode plumbing, and error/precision metadata before expanding into more modes.


## Numerical engine update: Apfloat

The numerical core now uses **Apfloat** (`org.apfloat:apfloat:1.15.0`) rather than converting transcendental operations through `Double`.

This matters because `BigDecimal` is an arbitrary-precision decimal arithmetic type, but it does not itself implement trigonometric or logarithmic functions. A common mistake is to convert a `BigDecimal` to `Double`, call `Math.cos()` / `Math.log()`, then convert the answer back. That only gives roughly 15-16 reliable significant digits, no matter how many digits are requested.

Apfloat supplies arbitrary-precision arithmetic and functions such as `sin`, `cos`, `tan`, `sqrt`, `log`, `exp`, and `pi`. The current evaluator uses an 80-digit working precision by default and passes DEG/RAD mode into the engine. The precision is configurable at the engine constructor.

Important caveat: arbitrary precision does not mean infinite precision. Results are still limited by the configured working precision and the quality/conditioning of the problem. This version does not yet implement interval/error-bound propagation, symbolic exact forms, complex arithmetic, or user-facing precision settings. Trigonometric/logarithmic outputs should be marked approximate in the eventual result metadata.

The included tests cover `cos(60)` in DEG mode, `sin(30)` in DEG mode, `sin(pi/2)` in RAD mode, and `ln(e)`.
