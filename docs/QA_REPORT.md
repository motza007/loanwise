# LoanWise v1.0.0 — QA & Release Verification Report

- **Package ID:** `com.pmdeveloper.loanwise`
- **Target SDK / Compile SDK / Min SDK:** `36` / `34` / `26`
- **Design System:** Ivory Light (`#FCF6F8`) + Burgundy (`#9F1239`) 2.5D Satin Slab Frosted Liquid Glass (EN/TH 1-tap toggle, Light default + Dark toggle, `ic_menu` drawer)
- **Monetization:** Play Billing `8.0.0` (`loanwise_pro_lifetime` `฿79` / `$2.49`) + AdMob Rewarded 24h Pass (`ca-app-pub-9345246520898076/1872367633`) + UMP `3.1.0`

## Verification Evidence
- **Host Unit Tests:** `HostLoanWiseTest` (`-ea`) — **3/3 PASSED** (reducing-balance mortgage amortization & extra-payoff interest savings, Newton-Raphson flat-rate -> effective APR solver, pure-Java `.xlsx` 360-month workbook export).
- **Gradle Release Build (`8.14` / AGP `8.7.2`):** `assembleRelease bundleRelease --no-daemon` -> **BUILD SUCCESSFUL** (51 tasks, R8 `minifyEnabled true` + `shrinkResources true`).
- **Signed AAB (`release_out/loanwise-release.aab`):** `4,446,077` bytes — `jarsigner -verify` **jar verified** (`CN=PM Developer, OU=Apex Studio`).
- **16 KB APK (`release_out/loanwise-release.apk`):** `2,657,835` bytes — `zipalign -c -P 16 4` exit `0`, `apksigner verify` exit `0` (SHA-256 `997b10753d540e03cd36de4fa383928393e2af6999b653ad528d4a9f56fffab5`).
- **Device Status:** Emulator/BlueStacks ADB unavailable during morning run (`bst.enable_adb_access=0`, MIUI `INSTALL_FAILED_VERIFICATION_FAILURE` on locked `220333QAG`); host APR/amortization math, `.xlsx` writer & Gradle/R8/16KB gates 100% verified.
