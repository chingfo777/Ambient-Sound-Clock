# Ambient Sound & Clock — Fire TV App

Android Studio chara APK banano: GitHub free-te build kore debe.

## Folder-e ki ache

| File | Kaj |
| --- | --- |
| `app/src/main/assets/index.html` | Puro app (scene, sound, clock, menu) |
| `app/src/main/java/.../MainActivity.kt` | Full-screen WebView, screen on rakha, Back button, Home chaple sound bondho |
| `app/src/main/AndroidManifest.xml` | Fire TV launcher-e dekhanor setting |
| `app/src/main/res/` | App icon ar TV banner |
| `.github/workflows/build.yml` | GitHub-ke APK build korte bole |
| `store-assets/` | Amazon Appstore-er jonno icon (1280×720, 512×512) ar 5-ta screenshot (1920×1080) |

## Step 1 — GitHub-e upload

1. github.com-e free account khulun.
2. Upore **+** → **New repository**. Naam din `AmbientClock`, **Public** select korun, **Create repository** chapun.
3. **uploading an existing file** link-e click korun.
4. Zip-ta unzip korun. `AmbientClock` folder-er **bhetorer shob kichu** (app, store-assets, .github, build.gradle.kts, settings.gradle.kts, gradle.properties, README.md) browser-e drag kore chere din.
5. **Commit changes** chapun.

> **`.github` folder upload na hole:** Windows/Mac-e dot (.) diye shuru folder lukano thake.
> Tokhon repo-te **Add file → Create new file** chapun, naam-e likhun `.github/workflows/build.yml`,
> ar `build.yml` file-er puro lekha copy-paste kore **Commit** korun.

## Step 2 — APK download

1. Repo-r **Actions** tab-e jan. "Build APK" cholche dekhben (3–5 minute).
2. Sobuj tick ✅ asle repo-r dan dike **Releases → Latest build** theke `AmbientClock.apk` download korun.

Direct link (Fire TV-r jonno):
`https://github.com/<apnar-username>/AmbientClock/releases/download/latest/AmbientClock.apk`

Code-e kono change kore abar upload korlei notun APK auto build hobe.

## Step 3 — Fire TV-te install (test)

1. Fire TV: **Settings → My Fire TV → About** → "Fire TV Stick" lekhar upor 7 bar click → Developer options on.
2. **Developer options → Install unknown apps** → **Downloader** on (Appstore theke "Downloader" app install korun).
3. Downloader-e upore deya direct link type korun → Install.
4. Home screen-e **Ambient Sound & Clock** asbe.

**Remote:** ◀ ▶ scene bodlay · ▲ / OK menu khole · Back menu bondho (abar Back = app theke ber) · Play/Pause = mute.

## Amazon Appstore-e publish korar age

- `app/build.gradle.kts`-e `com.ambientclock.tv` bodle nijer unique id din (jemon `com.apnarnaam.ambientclock`).
- Ei APK-ta **debug** build — test korar jonno. Store-er jonno signed **release** build lagbe; seta porer step.
- Notun Fire TV stick (Vega OS) APK chalay na. Ei APK Fire OS device-gulor jonno.
