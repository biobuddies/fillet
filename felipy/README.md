# felipy

Minimal Android hello world in Python: `MainActivity` shows what `felipy.greet()` returns, run by
CPython from python.org's [official Android release](https://docs.python.org/3/using/android.html).

- `felipy.c` initializes Python and calls `greet()` over JNI
- The APK stores the standard library and `felipy.py` uncompressed under `assets/`, so zipimport
  reads them in place; nothing is extracted
- No Gradle and no XML besides the manifest: aapt2, javac, d8, and NDK clang
- Extension modules (`lib-dynload`) need a real directory, so they are left out; `struct`,
  `platform`, and other modules wrapping them fail to import

```bash
mise felipy-build     # felipy/build/felipy.apk, arm64-v8a and x86_64
mise felipy-atl-test  # Run under Android Translation Layer; save the AT-SPI tree as atspi.txt
mise felipy-test      # Emulate; save the accessibility tree as window.xml and a screenshot
```
