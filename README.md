# Visualsy (Fabric, Minecraft 1.21.4)

Mod kliencki: szklane menu, HUD (FPS, XYZ, keystrokes...), Target HUD, zoom, trail, chain hat, kręcące się kreski i noże zamiast mieczy.

## Nowe w 0.2.0
- **Nowe menu** (Prawy Shift): szklany panel, pasek ikon, karty w dwóch kolumnach, wyszukiwarka (Tab), gwiazdka = tylko włączone, klik w kartę = ustawienia, chip z klawiszem = własny skrót.
- **Target HUD**: celujesz w gracza i widzisz HP, set (średnia wytrzymałość pancerza), refy (złote jabłka w rękach) i itemy w rękach. Klient nie widzi cudzego ekwipunku, więc więcej się nie da.
- **Kręcące się kreski** wokół celu i/lub Ciebie.
- **Trail**: wstęga za Tobą.
- **Chain Hat**: czapka z łańcuchów (rysowana liniami) na Tobie i opcjonalnie na innych graczach (tylko u Ciebie na ekranie).
- **Zoom**: przytrzymaj klawisz (domyślnie C), płynne przybliżenie, siłę ustawisz w menu.
- **Noże zamiast mieczy**: wbudowany pakiet zasobów „Visualsy Knives”, włączony domyślnie; wyłączysz w Opcje > Pakiety zasobów.
- Motion blur: jeszcze niezrobiony (wymaga shadera).

## Funkcje
- Własne menu (Prawy Shift): lista modułów z włącznikami, rozmiar każdego modułu, wygląd (kolor akcentu, tęcza, przezroczystość, zaokrąglenie).
- **Edytor HUD** (przycisk „Edytuj HUD”): przeciągasz moduły myszką (przyciąganie do krawędzi i środka), scroll = rozmiar, PPM = ukryj, ukryte moduły wracają klikając w dolny pasek.
- Moduły: Logo, FPS, Ping, Koordynaty, Prędkość, Biom, Zegar, Klawisze + CPS, Pancerz.
- Ustawienia zapisują się w `config/visualsy.json`.

## Klawisze (zmienisz w Ustawienia > Sterowanie > Visualsy)
- Prawy Shift - menu Visualsy (ponowne wciśnięcie zamyka)
- H - włącz/wyłącz cały HUD

## Budowanie na GitHubie (bez instalowania czegokolwiek)
1. Zaloz konto na github.com i kliknij **New repository** (np. `visualsy`).
2. Wrzuc **zawartosc** tego folderu do repo (przycisk *Add file > Upload files*; wazne, zeby folder `.github` tez trafil do repo - przy wgrywaniu przez przegladarke przeciagnij caly folder, albo uzyj GitHub Desktop / gita).
3. Wejdz w zakladke **Actions** - build ruszy sam po kazdym pushu (albo kliknij *Build Visualsy > Run workflow*).
4. Po zielonym ptaszku otworz przebieg i na dole w **Artifacts** pobierz `visualsy-jar`.
5. Plik `.jar` wrzuc do `.minecraft/mods` razem z Fabric Loader i Fabric API.

### Wydanie (Release)
Dodaj tag, np. `v0.1.0` (Releases > Create a new release > nowy tag). Jar sam sie podepnie do wydania.

## Lokalnie
Wymagany JDK 21 i Gradle 8.12+: `gradle build` -> `build/libs/`.

Uwaga: wersje w `gradle.properties` (yarn, loader, Fabric API) trzeba czasem zaktualizowac pod aktualne wydania.
