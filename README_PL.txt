KOMPAS GEO — projekt Android

Co robi:
- Odczytuje kierunek z czujników magnetycznych telefonu.
- Przelicza go na północ geograficzną przez dodanie korekty.
- Nie ma uprawnień GPS ani lokalizacji; nie korzysta z internetu.
- Tarcza obraca się, a znacznik u góry pokazuje kierunek telefonu.
- Korekta jest zapisywana w telefonie i można ją zmieniać.

WAŻNE O DEKLINACJI:
Wartość początkowa +1,5° E jest przybliżeniem dla Altei (grudzień 2026).
Nie jest to uniwersalna wartość dla całej Hiszpanii ani innych krajów.
Jeśli używasz aplikacji w innym miejscu, ustaw lokalną deklinację ręcznie.
Dodatnia wartość = E (wschód), ujemna = W (zachód).

Uwaga: obserwowana wcześniej różnica około 10° nie wynika z samej
deklinacji w okolicach Altei — tam jest ona około 1,5° E. Pozostałe
odchylenie może pochodzić z kalibracji, zakłóceń magnetycznych lub
orientacji/ustawienia urządzeń.

JAK ZBUDOWAĆ APK:
1. Zainstaluj Android Studio na komputerze.
2. Rozpakuj folder Kompas_GEO_Android.
3. W Android Studio wybierz Open i wskaż ten folder.
4. Poczekaj na synchronizację Gradle.
5. Build > Build Bundle(s) / APK(s) > Build APK(s).
6. APK znajdziesz w app/build/outputs/apk/debug/app-debug.apk.

Wymagania:
- Android Studio z JDK 17
- Android SDK 35 (Android Studio może doinstalować automatycznie)
- Minimalny Android: 6.0 (API 23)

Projekt nie zawiera gotowego APK — wymaga zbudowania w Android Studio.
