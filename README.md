# Statki

Gra w statki i bot turniejowy w Kotlinie. Program rozgrywa lokalnie jedną partię
bota przeciwko niemu samemu i zapisuje jej log z perspektywy gracza 1.

## Uruchomienie

Do uruchomienia Gradle wystarczy JDK 17 lub nowszy. JDK 26 do kompilacji Gradle
pobiera sam (toolchain). Pierwsze uruchomienie wymaga sieci i trwa kilka minut,
bo pobiera Gradle, JDK i zależności.

```bash
./gradlew run
```

Rozgrywa jedną partię, zapisuje plik `ships-game-yyyyMMdd-HHmmss.log` w katalogu
projektu i wypisuje na konsoli zwycięzcę oraz nazwę pliku. Plik `ships-game-*.log`
w repozytorium pochodzi z takiego uruchomienia.

```bash
./gradlew build
```

Kompiluje projekt i uruchamia wszystkie testy (około 10 s).

## Bot do turnieju

- **Klasa:** `jd.mg.ships.bot.AdmiralBot`, z publicznym konstruktorem bez argumentów.
- **Pliki do skopiowania:** cały katalog `src/main/kotlin/jd/mg/ships/bot/`, czyli 8 plików:

  | Plik | Zawartość |
  |---|---|
  | `AdmiralBot.kt` | klasa bota, jedyny publiczny typ pakietu |
  | `GameRules.kt` | zasady gry: rozmiar planszy i skład floty |
  | `Cells.kt` | pola planszy i zbiór pól zapisany w dwóch liczbach `Long` |
  | `Placements.kt` | wszystkie 600 ustawień statków na planszy |
  | `OpponentKnowledge.kt` | wiedza o planszy przeciwnika |
  | `ShotStrategy.kt` | interfejs wyboru strzału |
  | `DensityShotStrategy.kt` | wybór strzału metodą gęstości |
  | `FleetPlanner.kt` | losowanie rozmieszczenia floty |

- **Zależności:** tylko kontrakt `jd.mg.ships.tournament.api` (`Bot.kt`) i biblioteka
  standardowa Kotlina. Pilnuje tego test `ArchitectureTest`. Na potrzeby limitu
  czasu losowania floty bot czyta też zegar JVM (`System.nanoTime`).
- **Wersja Kotlina:** kod bota nie używa nowszych elementów języka (między innymi
  `sealed interface`, `enum.entries`, `..<`, `kotlin.time`), żeby skompilował się
  także starszym kompilatorem. Tego też pilnuje `ArchitectureTest`. Dodatkowo
  bot został ręcznie zbudowany kompilatorami Kotlina od 1.4.32 do 1.9.25, bez
  ostrzeżeń.
- **Stan:** instancja trzyma stan jednej partii, zgodnie z kontraktem.

## Strategia bota

### Strzelanie: gęstość prawdopodobieństwa

Bot pamięta pudła, trafienia w statki jeszcze niezatopione, pola statków
zatopionych i rozmiary statków, które przeciwnikowi zostały.

Przed każdym strzałem przegląda wszystkie 600 ustawień statków:

1. Ustawienie jest możliwe, gdy nie leży na pudle ani na zatopionym statku i nie
   przylega krawędzią do zatopionego statku ani do trafienia, którego samo nie
   obejmuje. To ostatnie wynika z zakazu wspólnych krawędzi.
2. Każde możliwe ustawienie każdego pozostałego statku dodaje 1 do swoich pól.
   Na pustej planszy środek dostaje 60, a róg 20.
3. Dopóki jest trafienie w niezatopiony statek, liczą się tylko ustawienia, które
   przez takie trafienie przechodzą (tryb dobijania).
4. Bot strzela w dostępne pole z największą sumą, a remisy rozstrzyga losowo.

Bot strzela tylko w pola otrzymane w `chooseShot`, więc nie oddaje
nieprawidłowego strzału.

W teście bot zatapia całą flotę średnio w 52,8 strzału (300 losowych układów).

### Rozmieszczanie: układ jednostajny

Bot losuje całą flotę naraz: każdy statek spośród wszystkich ustawień swojego
rozmiaru. Przy pierwszym nakładaniu lub wspólnej krawędzi odrzuca całą próbę
i zaczyna od nowa. Każdy poprawny układ jest wtedy jednakowo prawdopodobny, więc
przeciwnik nie ma wzorca, który mógłby wykorzystać.

- Udaje się średnio 1 próba na około 120 tysięcy.
- Jedno losowanie robi najwyżej 500 tysięcy prób. Potem, w około 1,5% losowań
  całej floty, ustawia statki po kolei od największego, każdy losowo wśród
  pasujących ustawień.
- Losowanie ma też limit czasu 250 ms. Po jego przekroczeniu, na przykład na
  wolnym lub mocno ograniczonym procesorze, bot od razu ustawia statki po kolei.
  Na zwykłym sprzęcie losowanie kończy się dużo wcześniej.
- Bot losuje układ raz, przy pierwszym wywołaniu `placeShip`, i pamięta statki
  jeszcze niewydane. Każde wywołanie wydaje statek o pierwszym z pozostałych
  rozmiarów.
- Gdy liczba zapamiętanych statków nie zgadza się z listą rozmiarów od silnika,
  na przykład po odrzuconym statku, bot losuje resztę floty od nowa wokół statków
  już zaakceptowanych.

### Czas ruchu

Limit turnieju to 500 ms na ruch, a cel bota to 50 ms. W testach (90 partii)
najwolniejszy ruch trwał około 14 ms i było to losowanie floty w pierwszym
wywołaniu `placeShip`. Kolejne statki bot wydaje z pamięci. Pierwsze
wywołanie na zimnej JVM trwało zwykle około 18 ms, a w najgorszym przypadku
(500 tysięcy prób i ustawianie po kolei) około 35 ms.

Zachowanie na słabszym procesorze sprawdzono w Dockerze z ograniczonym CPU
(zimna JVM z jednym procesorem, 11 partii na poziom). Wszystkie ruchy mieściły się w 500 ms
od 0,35 rdzenia Apple M4 Pro w górę. Bez limitu czasu losowania potrzebne było
0,45 rdzenia.

### Rozszerzanie

`ShotStrategy` to jedyny punkt rozszerzenia bota. Inna metoda strzelania, na
przykład Monte Carlo, to nowa klasa w pakiecie bota i zmiana jednej linii
w `AdmiralBot`. Silnik, log i rozmieszczanie zostają bez zmian.

## Lokalna gra

Silnik nie ufa botom. Sprawdza granice planszy, nakładanie się i wspólne krawędzie
statków, powtórzone strzały, ponowną próbę po nieprawidłowym ruchu, przegraną po
trzech nieprawidłowych ruchach z rzędu i limit 500 ms.

Rozstrzygnięcia tam, gdzie zadanie zostawia swobodę:

- Partia kończy się strzałem, który zatapia ostatni statek. Drugi gracz nie
  dostaje strzału wyrównującego.
- Log zawiera tylko poprawne ruchy. Przykładowy log nie ma wiersza na ruch
  odrzucony.
- Wyjątek lub błąd rzucony przez bota liczy się jako nieprawidłowy ruch,
  a w `onShotResult` jako przegrana. Przyczyna nie jest wypisywana.
- Czas jest mierzony wokół wywołań `placeShip` i `chooseShot`; `onShotResult` nie
  jest mierzony. Bot, który nigdy nie wraca z wywołania, zatrzyma partię, bo
  silnik nie przerywa wywołań.

## Struktura projektu

| Pakiet | Rola |
|---|---|
| `jd.mg.ships.tournament.api` | kontrakt turniejowy, bez zmian |
| `jd.mg.ships.bot` | bot |
| `jd.mg.ships.game` | lokalny silnik: zasady, plansza, przebieg partii |
| `jd.mg.ships.log` | log partii z perspektywy gracza 1 |
| `jd.mg.ships` (`Main.kt`) | złożenie całości |

Silnik nie zna pakietu bota i ma własną geometrię statków, więc sprawdza bota
niezależnie od jego kodu. Z tego samego powodu zasady gry (plansza 10 × 10
i skład floty) są w dwóch obiektach `GameRules`: jednym w silniku i jednym
w bocie, który musi dać się skopiować bez silnika.

## Testy

144 testy, między innymi:

- Przykładowa partia z zadania (`docs/games_log.log`), rozegrana tymi samymi
  ruchami przez silnik i log, daje plik identyczny co do bajta.
- 90 partii bota z samym sobą: każda kończy się zatopieniem floty, bez żadnego
  odrzuconego ruchu i w limicie czasu.
- Log prawdziwej partii ma kształt przykładowego logu.
- Zasady rozmieszczania, walidacja strzałów, trzy nieprawidłowe ruchy, limit czasu.

Opis pracy z agentem AI jest w [AI_USAGE.md](AI_USAGE.md).
