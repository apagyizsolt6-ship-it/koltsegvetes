# Otthoni Költségvetés

Android-alkalmazás (Kotlin, Jetpack Compose, Room) a havi bevételek és kiadások követésére.

## Funkciók

- Tételek rögzítése, szerkesztése, dátumozása; törlés visszavonással
- Időszakok: hónap, hét, nap, év, egyedi vagy minden
- Kördiagram, hathavi összehasonlítás, napi átlag
- Keresés, nyitó és záró egyenleg
- Saját kategóriák ikonnal, színnel és havi kerettel
- Kategóriák átnevezése és törlése, a tételek áthelyezésével
- Ismétlődő havi tételek. Az app megnyitásakor rögzíti az esedékeseket, a kimaradt hónapokat is pótolja
- Frissítés az appból, a GitHub-kiadások alapján
- CSV mentés és visszatöltés (tételek, kategóriák, keretek, ismétlődő szabályok). A már meglévő
  tételeket kihagyja; a kategóriák színét és keretét a mentés felülírja

## Fordítás

JDK 17 és Android SDK 35 kell hozzá.

```
./gradlew testDebugUnitTest   # unit tesztek
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

## Új verzió kiadása

1. Töltsd fel a módosításokat, és írd át az `UJDONSAGOK.md` fájlt. Ez a szöveg jelenik meg az appban.
2. Utoljára növeld az `appVersion` értékét a `gradle.properties` fájlban (pl. `1.2.0` → `1.2.1`).

A CI lefuttatja a teszteket, aláírja az APK-t, és GitHub-kiadást készít belőle. Az app a következő
indításkor felajánlja a frissítést, vagy kézzel is kereshető: ⋮ → Frissítés keresése.
Ha az `appVersion` nem változik, csak a tesztek futnak.

### Aláírókulcs

A kulcs nincs a repóban. Két GitHub Secret kell hozzá: `SIGNING_KEYSTORE_BASE64` és
`SIGNING_PASSWORD`. Őrizd meg a kulcsot máshol is: nélküle nem adható ki telepíthető frissítés.
A repónak nyilvánosnak kell lennie, különben az app nem éri el a kiadásokat.
