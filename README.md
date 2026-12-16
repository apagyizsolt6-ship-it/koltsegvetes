# Otthoni Költségvetés

Android-alkalmazás (Kotlin, Jetpack Compose, Room) a havi bevételek és kiadások követésére.

## Funkciók

- Tételek rögzítése, szerkesztése, dátumozása; törlés visszavonással
- Havi kategóriakeretek
- Kategóriák átnevezése és törlése, a tételek áthelyezésével
- Ismétlődő havi tételek. Az app megnyitásakor rögzíti az esedékeseket, a kimaradt hónapokat is pótolja
- CSV mentés és visszatöltés (tételek, kategóriák, keretek, ismétlődő szabályok). A már meglévő
  tételeket kihagyja; a kategóriák színét és keretét a mentés felülírja

## Fordítás

JDK 17 és Android SDK 35 kell hozzá.

```
./gradlew testDebugUnitTest   # unit tesztek
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

## CI

A `.github/workflows/android.yml` minden `main` ágra történő pushnál és pull requestnél lefuttatja
a teszteket és elkészíti a debug APK-t. Letöltés: Actions → futás → Artifacts → `koltsegvetes-debug-apk`.

Az `app/debug.keystore` szándékosan része a repónak: így minden CI-ben készült APK azonos
aláírást kap, és frissítésként telepíthető. Nyilvános kiadáshoz saját, titokban tartott kulcs kell.
