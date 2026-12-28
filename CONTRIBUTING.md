# Contributing to Medoly

Thank you for contributing to **Medoly** (`com.ahamviraj.medoly`).

## Reporting Issues
- Open an issue at [ahamviraj/medoly/issues](https://github.com/ahamviraj/medoly/issues).
- Include your Android version (e.g., Android 8.1 / Oppo A5s), device type (phone or tablet), steps to reproduce, and any relevant logs.

## Submitting Pull Requests
1. Fork [ahamviraj/medoly](https://github.com/ahamviraj/medoly) and create a branch from `main`:
   ```bash
   git checkout -b feat/your-feature
   ```
2. Follow Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`).
3. Verify tests and debug build pass locally before opening a PR:
   ```powershell
   .\gradlew.bat testDebugUnitTest --tests "com.example.MinimalTopBarRobolectricTest" --tests "com.example.TwoTabAndSessionUnitTest" --tests "com.example.MediaPlaybackUnitTest" --tests "com.example.ExampleRobolectricTest" assembleDebug
   ```
4. Never commit `keystore.properties`, `*.jks`, or signing secrets.
