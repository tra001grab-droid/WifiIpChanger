# Wifi IP Changer (Android)

ចុច **GENERATE IP ថ្មី** ម្តង → app ភ្ជាប់ទៅ VPN server ចៃដន្យមួយ → IP របស់អ្នកប្តូរភ្លាម។
ដំណើរការទាំង WiFi និង SIM card · មិនចាំបាច់ root។

## ១. Build APK
1. ដំឡើង **Android Studio** (កំណែថ្មី)។
2. File → Open → ជ្រើស folder `WifiIpChanger`។
3. រង់ចាំ Gradle sync ចប់ (ត្រូវការអ៊ីនធឺណិតដើម្បីទាញ library)។
4. ភ្ជាប់ទូរស័ព្ទ (បើក USB debugging) ហើយចុច ▶ Run
   ឬ Build → Build App Bundle(s) / APK(s) → Build APK(s)។

## ២. យក Server (ឯកសារ WireGuard `.conf`)
App ត្រូវការ server យ៉ាងតិច ២ ដើម្បីប្តូរ IP បាន (កាន់តែច្រើន កាន់តែល្អ)។
- **Proton VPN (មានគម្រោងឥតគិតថ្លៃ)**: ចូល account.protonvpn.com → Downloads → WireGuard configuration → ជ្រើស server ហើយ download `.conf` ច្រើនដង។
- ឬសេវា VPN ណាដែលផ្តល់ WireGuard config (Surfshark, Mullvad, …)។
- ឬ VPS ផ្ទាល់ខ្លួន (ដំឡើង WireGuard ដោយខ្លួនឯង)។

បន្ទាប់មកក្នុង app ចុច **បញ្ចូល Server (.conf)** ហើយជ្រើសឯកសារទាំងអស់។

## ៣. ប្រើ
- **GENERATE IP ថ្មី** – ប្តូរទៅ server ផ្សេងចៃដន្យ ហើយបង្ហាញ IP ថ្មី + ប្រទេស។
  លើកដំបូង Android នឹងសួរអនុញ្ញាត VPN → ចុច OK។
- **ផ្តាច់ VPN** – ត្រឡប់ទៅ IP ដើមរបស់ WiFi/SIM។
- IP ត្រូវបានពិនិត្យតាម ipinfo.io។

## ចំណាំ
- IP ដែលបានគឺ IP របស់ server VPN មិនមែនជា IP ថ្មីពីក្រុមហ៊ុន SIM ទេ។
- Server ឥតគិតថ្លៃមានចំនួន/ប្រទេសកំណត់ និងអាចយឺត។

## ទាញ APK ពី GitHub (មិនចាំបាច់ Android Studio)
រាល់ពេល push ទៅ `main` GitHub Actions នឹង build APK ដោយស្វ័យប្រវត្តិ។
ចូល tab **Actions** → ជ្រើស run ចុងក្រោយ → ទាញ **WifiIpChanger-apk** នៅខាងក្រោម។

**តំណទាញ APK ផ្ទាល់ (ថ្មីបំផុតជានិច្ច):**
https://github.com/tra001grab-droid/WifiIpChanger/raw/apk/WifiIpChanger.apk
