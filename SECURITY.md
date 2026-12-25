# Keamanan / Security

**Bahasa Indonesia.** Menemukan celah keamanan? Jangan buka issue publik. Pakai [laporan privat](https://github.com/hilmifuadi/money-tracker/security/advisories/new) di tab Security. Samarkan data asli. Yang didukung hanya rilis terbaru.

**English.** Please report vulnerabilities through a [private report](https://github.com/hilmifuadi/money-tracker/security/advisories/new), not a public issue. Leave real data out. Only the latest release is supported.

## Rilis resmi / Official releases

Satu-satunya sumber resmi adalah [GitHub Releases](https://github.com/hilmifuadi/money-tracker/releases) repo ini. / The only official source is this repo's GitHub Releases.

Sidik jari tanda tangan (SHA-256) / Signing certificate fingerprint:

```
49:03:C3:03:A5:09:78:84:4F:76:E3:06:DB:28:5D:05:B9:93:39:4B:CC:99:14:B2:79:70:01:D7:C3:A9:39:B3
```

Memeriksanya / To check it:

```
apksigner verify --print-certs SobatKas-0.1.3.apk
```

SobatKas tidak pernah meminta PIN, OTP, atau kata sandi bank. / SobatKas never asks for a PIN, an OTP or a bank password.
