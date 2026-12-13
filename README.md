# Big Clock TV — Fire TV App

TV-r jonno boro clock + ambient theme. Free version-e 2-to theme ar 2-to clock style; Premium ($1.99, ekbar) unlock korle shob.

## Folder-e ki ache

| File | Kaj |
| --- | --- |
| `app/src/main/assets/index.html` | Puro app: 4 clock style, 6 theme, sound, menu, Premium lock |
| `app/src/main/java/.../MainActivity.kt` | Full-screen, screen on, Back/Home, **Amazon In-App Purchase** |
| `app/src/main/AndroidManifest.xml` | Fire TV launcher + IAP receiver |
| `app/build.gradle.kts` | App ID, version, Amazon SDK, signing |
| `.github/workflows/build.yml` | GitHub-e APK build |
| `store-assets/` | Icon, 7-ta screenshot, ar `store-listing.txt` (Amazon-e ki likhben) |

## Free vs Premium

| | Free | Premium |
| --- | --- | --- |
| Clock style | Big, Corner | + Analog, Flip |
| Theme | Midnight, Cozy Fireplace | + Christmas Night, Ocean, Rain, Forest |

Locked jinish select korle seta preview hoy ar "Unlock Premium" box ase.

## Step 1 — GitHub update

Repo-te **Add file → Upload files** → zip-er bhetorer `app`, `store-assets` folder ar `README.md` drag korun → **Commit**.
(Same naam-er file gulo nijei replace hobe. `.github` ar secrets age theke ache, abar lagbe na.)

## Step 2 — Amazon Developer Console

1. **Apps & Services → My Apps → Add New App → Android**. Title: `Big Clock TV - Ambient Screen`.
2. App page-e **Public key** / **App Services** theke `AppstoreAuthenticationKey.pem` download korun.
3. GitHub-e `app/src/main/assets` folder-e giye **Add file → Upload files** diye `AppstoreAuthenticationKey.pem` upload korun → Commit. (Eta public key, upload kora safe.)
4. Console-e **In-App Items → Add Single IAP → Entitlement**:
   - SKU: `com.chingfo777.bigclock.premium` (thik eta-i)
   - Price $1.99, baki lekha `store-assets/store-listing.txt` theke.
   - **Submit IAP**.

## Step 3 — APK upload

1. GitHub **Actions**-e build sobuj ✅ hole **Releases** theke `AmbientClock-release.apk` namun.
2. Console-e app-er **Upload Your App File**-e oi APK din. Device list-e Fire TV-gulo select ache dekhe nin.
3. Store listing, icon, screenshot `store-assets` theke bhorun → **Submit**.

## Test (purchase charai)

Release APK Live Device Interaction-e upload korle free version cholbe. Asol purchase test korte Amazon-er **Live App Testing** use korun (tester-der kache taka kate na).

## Update korle

`app/build.gradle.kts`-e `versionCode` 1 baran (2 → 3 …), Commit korun, notun `AmbientClock-release.apk` upload korun.
