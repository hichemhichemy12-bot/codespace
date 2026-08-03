# Security

* `BuildConfig.GITHUB_OAUTH_CLIENT_ID` is the only public identifier exposed by the application.
  No `client_secret` is ever bundled. Device Flow grants the access token without a secret.
* Tokens are stored at rest in an `EncryptedSharedPreferences` file backed by the
  AES-256 GCM master key in the Android Keystore. `setKeyScheme` ensures only the
  device can unwrap the master key.
* Network security config disallows cleartext traffic and pins `github.com` /
  `api.github.com` as the only cleared domains.
* `allowBackup=false`, `dataExtractionRules` and `fullBackupContent` exclude the
  secure-prefs store so tokens never ride a backup.
* FileProvider shares the temporary ZIP through a `fileprovider` URI with
  `FLAG_GRANT_READ_URI_PERMISSION` so only the receiver can read it.
