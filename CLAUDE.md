# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

这是一个用 Kotlin 开发的安卓 app，用于查看当前登录 DeepSeek 账号的额度/余额。

调用 DeepSeek API: `GET https://api.deepseek.com/user/balance` (Bearer Token 认证)，返回余额信息（总余额、充值余额、赠送余额，按货币种类分组）。用户通过手动输入或扫描二维码提供 API Key。

## Build & Run

```bash
# 构建 debug APK
export ANDROID_HOME=/d/android-sdk
./gradlew assembleDebug

# APK 输出位置
# app/build/outputs/apk/debug/app-debug.apk

# 安装到连接的设备
adb install app/build/outputs/apk/debug/app-debug.apk
```

**环境要求:** JDK 17+, Android SDK (platform 34, build-tools 34.0.0), Gradle wrapper 8.7

## Architecture

MVVM + Unidirectional Data Flow with Jetpack Compose:

```
UI (Compose Screens) → ViewModel (StateFlow<UiState>) → Repository → DeepSeekApi (Retrofit)
                                                                   → ApiKeyStorage (DataStore)
```

- **Auth header injection:** `ApiKeyHolder` (in-memory @Volatile cache) → OkHttp interceptor adds `Authorization: Bearer <key>`
- **Key persistence:** `ApiKeyStorage` wraps DataStore Preferences, syncs to `ApiKeyHolder` on save/load
- **Navigation:** NavHost with 2 routes — `home` and `apikey`

### Package Layout

```
com.example.deepseekbalance/
├── DeepSeekBalanceApp.kt       # Application: creates Retrofit, OkHttp, Repository (manual DI)
├── MainActivity.kt             # Single Activity, Compose entry point
├── data/
│   ├── local/
│   │   ├── ApiKeyHolder.kt     # Thread-safe in-memory key cache for OkHttp interceptor
│   │   └── ApiKeyStorage.kt    # DataStore Preferences wrapper (save/load/clear)
│   ├── remote/
│   │   ├── BalanceResponse.kt  # API DTOs (BalanceResponse, BalanceInfo)
│   │   └── DeepSeekApi.kt      # Retrofit interface: GET user/balance
│   └── repository/
│       └── BalanceRepository.kt  # Coordinates API + storage, custom exceptions
├── ui/
│   ├── home/
│   │   ├── HomeScreen.kt       # Balance display, refresh, error/no-key states
│   │   └── HomeViewModel.kt    # BalanceUiState: Loading/Success/Error/NoApiKey
│   ├── apikey/
│   │   ├── ApiKeyScreen.kt     # Manual input + QR scan, validation feedback
│   │   └── ApiKeyViewModel.kt  # ApiKeyUiState: Idle/Validating/ValidationSuccess/Error
│   └── theme/
│       └── Theme.kt            # Material3 light/dark color schemes (DeepSeek brand blue)
└── navigation/
    └── NavGraph.kt             # Routes: home ↔ apikey
```

### Key Dependencies

| Library | Version | Purpose |
|---|---|---|
| Compose BOM | 2024.06.00 | Compose UI, Material3 |
| Retrofit + Gson | 2.11.0 | HTTP client, JSON parsing |
| OkHttp | 4.12.0 | HTTP + logging interceptor |
| DataStore Preferences | 1.1.1 | API key local storage |
| Navigation Compose | 2.7.7 | Screen navigation |
| zxing-android-embedded | 4.3.0 | QR code scanning via ScanContract |
| Lifecycle ViewModel Compose | 2.8.2 | ViewModel integration |

### QR Code Scanning

Uses `com.journeyapps:zxing-android-embedded` with `ScanContract` + `rememberLauncherForActivityResult`. The scanner reads QR codes containing the API key directly into the text field.

### Error Handling

Custom exceptions in `BalanceRepository`:
- `NoApiKeyException` — no key saved
- `InvalidApiKeyException` — 401 from API
- `NetworkException` — UnknownHostException / SocketTimeoutException
- `ApiException` — other API errors
