# My Assistant

Android voice assistant with a custom name. Bolo apni language me, jawab usi language me milta hai.

## APK banane ke steps (Android Studio ke bina)

1. github.com par free account banao, phir **New repository** banao (naam: `my-assistant`).
2. Is zip ko extract karo. Repository page par **uploading an existing file** par click karo aur extract kiye hue folder ki saari files aur folders (`.github` folder samet) drag and drop karke **Commit changes** dabao.
3. **Actions** tab kholo. "Build APK" 3-6 minute me chalega. Na chale to **Build APK** → **Run workflow**.
4. Hari tick aane par us run ko kholo, neeche **Artifacts** se `MyAssistant-debug-apk` download karo, zip ke andar `app-debug.apk` hai.
5. APK phone par install karo.

## Pehli baar setup

1. App kholo, **naam** likho. Naam English me aur apni language ki script me, dono likho, comma se alag. Jaise: `Jarvis, जार्विस`. Phir **Save**.
2. **Language** chuno (Hindi, English, Marathi, Bengali, Tamil, Telugu, Gujarati, Kannada, Malayalam, Punjabi, Urdu).
3. **Hands-free** button dabao. Mic, contacts, notification ki permission do. Phir "Display over other apps" ON karo (taaki background me ऐप khul sakein aur call lag sake).
4. Notification me "My Assistant sun raha hai" dikhega. Ab bolo: **"Jarvis, मम्मी को कॉल करो"** (ya sirf "Jarvis" bolo, jawab aane par command bolo).
5. Band karne ke liye notification ka **Stop** ya app ka button dabao.

Phone ki battery settings me "My Assistant" ko **Unrestricted / Don't optimise** kar do, warna Xiaomi, Oppo, Vivo jaise phones background me ise band kar dete hain.

## Kya kar sakta hai

- Call: "mummy ko call karo", "call Mom", number bolkar bhi
- Alarm: "subah 6 baje ka alarm lagao", "set alarm 6:30 pm"
- ऐप kholna: "यूट्यूब खोलो", "open WhatsApp"
- Time batana
- Baaki kuch bhi bolo to Google search khulta hai

## Limits

- Sunna Google ke speech recognition par chalta hai. Ye internet maangta hai, aur offline tab chalta hai jab phone me us language ka offline pack download ho.
- Bolne ke liye phone me us language ki Google voice honi chahiye (Settings → Text-to-speech). Na ho to jawab sirf screen par dikhega.
- Hands-free me wake word Google ki speech recognition se pakda jata hai (alag chhote wake-word engine se nahi), isliye ye sab kuch sunke text me badalta rehta hai. Battery zyada lagti hai, aur ye ek band ho jaane wali service hai jab tak aap Stop na karo.
- Naam jitna alag aur lamba hoga utna pakda jayega. "Jarvis" jaisa 2-3 syllable ka naam sahi rehta hai.
- Naye commands add karne ke liye `Lexicon.kt` me words aur replies jodo.
