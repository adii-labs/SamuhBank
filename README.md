# SamuhBank — Offline Bachat Samuh Ledger (Android App)

10–12 logon ke monthly ₹100 Bachat Samuh ka hisaab-kitaab rakhne ke liye 100% offline, clean Dark Mode Android application (Kotlin + Jetpack Compose + SQLite).

## Khaas Features
- **Auto-FIFO (Purana Baki Pehle Clear)**: Agar kisi ka October–November baki hai aur woh December mein ₹100 de, toh app apne-aap pehle **October** ka jama karega. Ek saath 2, 3, 6 ya 12 mahine ka bhi jama kar sakte hain.
- **November 2025 se Lagatar Chalta Rahega**: Koi 1-saal ki limit nahi — har naye mahine apne-aap aage badhta jayega.
- **Mahina-wise Register**: Purani copy jaisa page-by-page register (`< Dec 2026 >`) jismein har member ke aage green tick `✓` aur exact **Jama Tarikh** dikhegi.
- **Member Khata (Passbook)**: Kisi bhi member par tap karein aur turant dekhein — Total Jama, Kitne Mahine Baki, Kab-Kab Kitna Diya (tarikh ke saath), aur 1-tap **Share Statement** (WhatsApp/Text).
- **Optional Photo**: Member ki profile photo optional hai (chaho toh lagao, warna initials circle dikhega).
- **Safe Backup & Restore (`.json`)**: Backup file phone ke `Downloads` ya `Documents` folder mein save hoti hai. App delete hone par bhi file safe rehti hai — dobara app install karke wahi file select karein aur poora data wapas aa jayega.

---

## GitHub Actions se APK Kaise Banayein (Bina Android Studio ke)

1. GitHub par ek naya repository banayein (jaise `SamuhBank` — Private ya Public).
2. Is folder (`SamuhBank`) ko apne phone (Termux) ya PC se GitHub par push karein:

```bash
cd SamuhBank
git init
git add .
git commit -m "Initial SamuhBank v1.0.0"
git branch -M main
git remote add origin https://github.com/<tumhara-username>/SamuhBank.git
git push -u origin main
```

3. Push hote hi GitHub repo ke **Actions** tab mein jayein — **"Build SamuhBank APK"** workflow apne-aap chal jayega (~2–3 minute mein green tick aa jayega).
4. Workflow run kholein aur niche **Artifacts** section se **`SamuhBank-APK`** download karein.
5. Unzip karke **`SamuhBank-v1.0.0.apk`** apne Android phone mein install kar lein!
