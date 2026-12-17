# Otthoni Költségvetés

Android-alkalmazás (Kotlin, Jetpack Compose, Room) a havi bevételek és kiadások követésére.

## Funkciók

- Tételek rögzítése számológéppel, szerkesztése, dátumozása; törlés visszavonással
- Időszakok: hónap, hét, nap, év, egyedi vagy minden
- Kördiagram, hathavi összehasonlítás, napi átlag
- Keresés, havi és időszaki egyenleg
- Szűrés típusra, kategóriákra és összegre; rendezés dátum vagy összeg szerint
- Saját kategóriák ikonnal, színnel és havi kerettel
- Kategóriák átnevezése és törlése, a tételek áthelyezésével
- Ismétlődő havi tételek. Az app megnyitásakor rögzíti az esedékeseket, a kimaradt hónapokat is pótolja
- Hat kész színtéma, hat külön színezhető elem
- Gyakori tételek felvétele egy koppintással
- Tétel bemondása a telefon hangfelismerőjével
- Egy vásárlás szétosztása több kategóriára
- Kategóriák saját sorrendben
- Ujjlenyomatos zár és heti automatikus mentés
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

Töltsd fel a módosításokat tetszőleges sorrendben. Ha lefutottak a tesztek, és négy percig nem
érkezik újabb fájl, a CI magától a következő verziószámmal (pl. `1.4.1` → `1.4.2`) adja ki az appot.
Az `UJDONSAGOK.md` szövege jelenik meg az appban.

- Azonnali kiadás: Actions → Android CI → Run workflow.
- Nagyobb ugrás: írj nagyobb `appVersion` értéket a `gradle.properties` fájlba (pl. `1.5.0`).
- Ha csak a dokumentáció vagy a teszt változik, nem készül kiadás.

### Aláírókulcs

A kulcs nincs a repóban. Két GitHub Secret kell hozzá: `SIGNING_KEYSTORE_BASE64` és
`SIGNING_PASSWORD`. Őrizd meg a kulcsot máshol is: nélküle nem adható ki telepíthető frissítés.
A repónak nyilvánosnak kell lennie, különben az app nem éri el a kiadásokat.
