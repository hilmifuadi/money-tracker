<p align="center"><img src="assets/banner.png" alt="SobatKas: screenshot the receipt, tap once, and Soka writes it down" width="100%"></p>

<p align="center">
  <b>English</b> · <a href="README.id.md">Bahasa Indonesia</a>
</p>

Most money trackers die in week two, because typing in every coffee is boring. SobatKas waits for the screenshot you already take after paying. It asks "Catat yang ini?", you tap once, and Soka (a walking receipt) files it.

It is an Android app in Indonesian, for rupiah. Free, MIT licensed, no ads, no account.

> **This is a test version (0.1.4).** It passes automated tests on Android emulators. It has not been used on many real phones yet. Keep a backup, and don't make it your only record.

<p align="center"><img src="assets/layar.png" alt="Envelope view, calendar view, the receipt list and a dark theme" width="100%"></p>

<p align="center"><a href="https://hilmifuadi.github.io/money-tracker/#video"><img src="assets/video.jpg" alt="Play the SobatKas intro video" width="100%"></a></p>

[Watch the intro video](https://hilmifuadi.github.io/money-tracker/#video), 1 minute 42 seconds, in Indonesian.

## What it does

- **Screenshot pop-up.** After a payment screenshot, a notification offers to record it. An AI model you choose reads the amount, shop and account.
- **One sentence.** Type `kopi 20 ribu, parkir 5 ribu` and both are saved. This works without AI and without internet.
- **Two ways to look at a month.** Envelopes show what is left per category. The calendar shows spending per day and how much is safe to spend today.
- **Bills and budgets**, with reminders three days before and on the day.
- **A shared book.** Invite your partner. Phones sync through a relay that cannot read the messages.
- **Locked backups, CSV export and CSV import.**

## Install

1. On your phone, open [Releases](https://github.com/hilmifuadi/money-tracker/releases) and download `SobatKas-0.1.4.apk`.
2. Open the file. Android asks whether your browser may install apps. Allow it.
3. Open SobatKas and follow Soka.

Android 12 or newer. If Play Protect warns about an unknown developer, that is expected for an app outside the Play Store. The signing fingerprint is in [SECURITY.md](SECURITY.md).

## Privacy and cost

Your records live in an encrypted database on your phone. There is no SobatKas server that stores them. This is what can leave the phone:

- An image you approved goes to the AI provider you set up. **Free AI providers may use your images and sentences to improve their services.** You can pay for one that doesn't, or skip AI.
- If you invite people, encrypted messages pass through a relay on Cloudflare. It sees IP addresses, times and sizes.
- Once a day at most, the app asks GitHub for the latest version. You can turn this off.
- If you turn on "Kirim catatan ke alamat milikku" (off by default), each record goes to an HTTPS address you enter: date, amount, account, category, shop, note and who recorded it. Receipt images and chats are not sent. SobatKas does not run or see that address, so its security is up to whoever owns it. Members of a shared book are told.

The app is free. Gemini and some OpenRouter models have a free daily quota that they can change at any time. Details: [privacy policy](PRIVASI.md) (Indonesian).

## Known limits

- Some phones (Xiaomi, Oppo, Vivo, Realme, Infinix) close background apps. SobatKas tells you when that happened and lists what it missed, but it can't always prevent it.
- AI misreads things. SobatKas checks the result and asks when it is unsure. Look at the first few records.
- Proof images stay on the phone that took them, plus the owner's phone when AI read them. They are not in backups.
- Some networks block `workers.dev`, which the relay uses. The shared book then waits until you change network.
- Lose the phone and the recovery code, with no members in the book, and the data is gone.
- No lawyer has reviewed the policy yet, and registration with Komdigi is undecided.

## FAQ

<details><summary><b>How do I get a free Gemini key?</b></summary>

In the app: Setelan, Kunci AI, Aku paham, Ambil key. Google AI Studio opens in your browser. Sign in, accept the terms, tap **Create API key**, copy it, go back to SobatKas, paste it, and tap **Pasang dan uji**. The app reads a made-up receipt to check the key. Don't share the key with anyone.
</details>

<details><summary><b>Does it read my bank notifications or SMS?</b></summary>

No. It doesn't ask for those permissions. It looks for new images whose name contains "screenshot".
</details>

<details><summary><b>Why does it want access to all photos?</b></summary>

Android hides new screenshots from apps that only have access to selected photos. You can refuse, and share images to SobatKas from the gallery instead.
</details>

<details><summary><b>Can I run my own relay?</b></summary>

Yes. In `penghubung/`, run `npx wrangler deploy` with your own Cloudflare account. Then set the address in Advanced settings, Alamat penghubung.
</details>

<details><summary><b>Can I send my records to my own server?</b></summary>

Yes. Open Advanced settings, Kirim catatan ke alamat milikku, then enter an `https://` address and a token. That screen shows a sample request and response, what each field means, and a button to copy the sample.
</details>

## Building

The CI builds everything; see [periksa.yml](.github/workflows/periksa.yml). Locally you need JDK 21, the Android SDK and Gradle 9.6:

```
cd android
gradle :app:testDebugUnitTest :app:assembleDebug
```

Code and comments are in Indonesian. The words used in the app are defined in [GLOSSARY.md](GLOSSARY.md).

## License

[MIT](LICENSE). The Archivo font is under the [SIL Open Font License](docs/lisensi/Archivo-OFL.txt).
