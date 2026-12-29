# GMP 6.3.0 — Android random-prime card (ARM64)

The static archive and header here are the exact variant verified during the
2026-12-28 Galaxy M31 audit. `__GMP_CFLAGS` records `-O2 -pedantic -march=armv8-a`.
SHA-256 `lib/libgmp.a`: `4AEB6A6043BADC4B09363F695DB8E76BAE22A721829F0FD1F0DE66843CA4B6EC`.
SHA-256 `include/gmp.h`: `57F970890D4F018D95273C9632B5F886324503E98E5B26D138C31A6E4C81367B`.

Source/archive provenance: the pre-existing local GMP 6.3.0 ARM64 build
`gmp-6.3.0/build/arm64-v8a` (audit copy in `build/gmp-android-audit/20261228-153256/optimized-package`).
The corresponding original ARM64 `libgmpxx.a` remains unchanged, as in the
tested APK. The archive is linked exclusively into `libppf_random_primes.so`,
with private symbols, no text relocations allowed, and the existing shared
`ppf_engine.cpp` random-card implementation. Other cards keep their previous
GMP archive and job lifecycle. No changes to the iOS implementation.

The regular `:app:assembleDebug` now builds the optimized random-card library
without any diagnostic flag or untracked build-directory dependency. For a
future release, keep the GMP source/license and reproducible-build provenance
with the distribution and validate the final APK/AAB before publishing.
