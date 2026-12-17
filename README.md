# Win Launcher 2.0 (Android)

Windows-style Android launcher: desktop wallpaper, icons grid, double-click to open,
floating windows (minimize / maximize / close / snap), This PC file manager, taskbar, start menu,
Notepad, **PC-style Settings**, **PC-style notifications**, **Windows lock screen**, Quick Settings.
Landscape mode mein chalta hai.

## APK kaise banaye (GitHub se, koi software install nahi)
1. github.com par repository kholo (purani `win-launcher` ho to wahi).
2. Is folder ki **saari files/folders** (`.github` bhi) upload karke Commit karo (purani files replace ho jayengi).
3. **Actions** tab -> **Build APK** -> agar apne aap na chale to **Run workflow**.
4. 3-5 minute baad **WinLauncher-APK** artifact download karo, zip kholo, `app-debug.apk` install karo
   (purana version upar se update ho jayega).
5. Home dabao -> "Win Launcher" -> **Always**.

## Pehli baar permissions (ek baar ka kaam)
Taskbar mein **Start -> Settings** kholo. Har section mein "Allow / Turn on" button hai:

| Kaam | Kahan | Kya do |
|---|---|---|
| PC jaise notifications | Settings > Notifications | Notification access |
| Dusre apps ke upar toast + saare apps landscape | Settings > Notifications / Apps & display | Display over other apps |
| Brightness slider | Settings > System | Modify system settings |
| This PC (files) | This PC window | All files access |

**Zaroori:** Android 13+ par GitHub se install kiye APK mein "Notification access" grey dikhta hai.
Tab: Settings > Notifications > **Open App info** -> upar-right ⋮ -> **Allow restricted settings**
-> phir wapas aakar Notification access on karo.

## Kya-kya hai
- **Settings (PC style):** sidebar wali window - System (brightness, volume, battery, storage),
  Network & devices, Personalization (6 wallpapers), Notifications, Accounts (naam, lock screen, PIN),
  Apps & display (saare apps landscape switch), About.
- **Notifications:** naya notification neeche-right mein toast ki tarah (5 sec), taskbar ke 🔔/clock se
  Notification Center (clear / clear all, click karke app khulta hai).
- **Lock screen:** bada clock + date, tap ya swipe up -> sign in (PIN ya sirf tap). Screen off ke baad,
  Start menu ke 🔒 se, ya Quick Settings se. Android ka asli lock alag se chalta hai.
- **Saare apps landscape:** 1 pixel ka invisible overlay screen ko landscape mein rakhta hai.
- **Taskbar tray:** Wi-Fi / volume / battery icons -> Quick Settings (Wi-Fi, Bluetooth, Landscape, Pop-ups,
  Lock, Settings, volume aur brightness sliders).
- **Desktop right-click:** khali desktop par long press -> Refresh, Personalization, Display settings, Lock, Settings.
- **Window snap:** title bar ko screen ke left/right kone tak kheencho -> aadhi screen. Taskbar ke sabse right
  patli patti = Show desktop.

## Use kaise kare
- Icon par ek tap = select, **double tap = open**
- Window title bar drag = move, title bar double tap = maximize, kone (◢) se resize
- Khali desktop par **long press** = right-click menu
- Neeche ⊞ = Start menu, taskbar button = window minimize/restore

## Limits (Android ki wajah se)
- Dusre apps (WhatsApp, Chrome) launcher ki window ke andar nahi khulte, full screen khulte hain.
  Developer options -> "Enable freeform windows" on ho to chhoti window mein bhi khul sakte hain.
- Android ka apna notification pop-up bhi saath mein aa sakta hai; koi app ise band nahi kar sakta.
- Android ki asli lock screen koi app hata nahi sakta; Windows lock screen uske upar ki extra layer hai.
- "Saare apps landscape" trick har phone / Android version par ek jaisi nahi chalti. Camera, banking, call apps
  landscape mein cramped dikh sakte hain; koi app kharab dikhe to switch off kar do.
- Wi-Fi / Bluetooth on-off Android seedha allow nahi karta, isliye unke buttons asli Android panel kholte hain.
