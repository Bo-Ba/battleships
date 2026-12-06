# Statki

Gra w statki i bot turniejowy w Kotlinie. Program rozgrywa lokalnie jedną partię
bota przeciwko niemu samemu i zapisuje jej log.

## Uruchomienie

Wymagany jest tylko JDK do uruchomienia Gradle. JDK 26 do kompilacji Gradle pobiera
sam (toolchain).

```bash
./gradlew run
```

Partia zapisuje plik `ships-game-yyyyMMdd-HHmmss.log` w bieżącym katalogu.

```bash
./gradlew build
```

Kompiluje projekt i uruchamia wszystkie testy.

## Bot do turnieju

- Klasa: `jd.mg.ships.bot.AdmiralBot` (publiczny konstruktor bez argumentów).
- Pliki do skopiowania: wszystkie pliki z `src/main/kotlin/jd/mg/ships/bot/`. Bot
  korzysta tylko z kontraktu `jd.mg.ships.tournament.api` i biblioteki
  standardowej Kotlina.

## Strategia

- Strzelanie: gęstość prawdopodobieństwa. Bot liczy, na ile sposobów pozostałe
  statki mogą jeszcze leżeć na każdym polu, i strzela w pole z największą liczbą.
- Rozmieszczanie: losowy układ z rozkładu jednostajnego po wszystkich poprawnych
  układach.
