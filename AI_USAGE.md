# Praca z agentem AI

Agent: Claude Code i Codex (do review).

Do tego zadania przeniosłem zasady pracy z agentem, które mam już wypracowane,
i trochę dostosowałem je do wymagań zadania. Są w [CLAUDE.md](CLAUDE.md).
Polecenia niżej cytuję w skrócie i z poprawioną pisownią.

## 1. Research, plan, rozdzielenie pracy i testy

Zacząłem od zapoznania się z zasadami i od researchu strategii gry. Claude Code
przeszukał i przeanalizował znane rozwiązania, razem z oceną ich skuteczności
i trudności implementacji. Jeszcze przed planowaniem poprosiłem w osobnym wątku
o wizualizacje strategii, żeby zrozumieć, co będę implementował i jak to wszystko
ma działać. Tu z przyzwyczajenia użyłem webowych wersji ChatGPT i Claude.
ChatGPT ostatnio bardzo dobrze radzi sobie z generowaniem takich małych
interaktywnych wizualizacji.

Następnie przeszedłem do planowania: Claude Code w trybie planowania i z wyższym
poziomem reasoningu. Od razu dostał też skille, których używam na co dzień do
pilnowania clean architecture i Kent Beck style. Najważniejsze było dla mnie,
żeby już w planie rozdzielił obszary, które da się implementować równocześnie,
i podzielił pracę między kilku agentów.

Po implementacji uruchomiłem jeszcze „pętlę QA”, w której agent najpierw
definiuje testy, a później inkrementacyjnie poprawia znalezione błędy w kodzie.
W kodzie nie znalazła błędów, tylko nieaktualne liczby w README. Do sprawdzenia
samych testów agent wprowadził 38 celowych błędów i testy wykryły wszystkie.

**Polecenia**

> **Research:** Chciałbym, żebyś zrobił research strategii gry w statki. Zacznij
> od publikacji i najbardziej wiarygodnych źródeł, ale weź pod uwagę też blogi
> i fora. Nie musimy wybierać najlepszej strategii, jeśli będzie bardzo trudna
> do zaimplementowania. Musimy znaleźć dobre wyważenie.

> **Planowanie:** Please prepare an implementation plan with shooting
> probability density and the recommended uniform layout for placement. I would
> like the solution to be easily expandable, for example to add Monte Carlo
> simulations. Then identify separated parts which can be implemented in parallel
> by multiple agents, in small steps, to avoid a "monster PR".

**Jak sprawdzałem wynik**

- Cztery części (silnik, log, strzelanie, rozmieszczanie) pisali osobni agenci
  w osobnych worktree. Po każdej zrobiłem cross review w Claude Code i w Codexie.
- Cross review złapał między innymi regresję, którą agent wprowadził przy
  refaktorze: bot zwracający statek o rozmiarze `Int.MAX_VALUE` wywracał grę na
  `OutOfMemoryError`, zamiast dostać odrzucony ruch. Poprawka weszła z testem,
  który najpierw padał.

**Co przyjąłem, co zmieniłem**

- Do planu dopisałem TDD.
- Z review dorzuciłem swoje poprawki.

## 2. Czas rozmieszczenia floty

Ze względu na to, że w zadaniu był wskazany limit 500 ms na ruch, a środowisko
uruchomieniowe jest nieznane, chciałem się upewnić, że kod zadziała na sprzęcie
słabszym niż ten, na którym pracowałem. Głównym i właściwie jedynym zmartwieniem
był początek gry i rozmieszczenie floty przy starcie na zimnej JVM.

**Polecenia**

> Chcę przetestować to na słabszej maszynie, żeby upewnić się, że spełnimy
> wymogi. Chyba że sam ograniczysz zasoby, żeby określić, przy jakim pułapie kod
> nie przejdzie?

**Co zrobił agent**

- Zmierzył bota w Dockerze z ograniczonym CPU i pamięcią. Pamięć nie była
  problemem, ale przy jednym procesorze bot potrzebował około 0,45 rdzenia
  Apple M4 Pro, bo pierwsze `placeShip` na zimnej JVM ograniczała liczba prób,
  a nie czas.
- Zaproponował limit czasu losowania 100–150 ms, po którym bot ustawia statki
  po kolei.

**Jak sprawdzałem wynik**

- Każdą zmianę poprzedzał test, który najpierw padał, na przykład „a plan that
  runs out of time places the ships one by one” i „a bot out of time still places
  its fleet one ship at a time”. Zegar jest wstrzykiwany, więc testy nie zależą od szybkości
  maszyny.
- Po zmianie agent powtórzył pomiar: bot mieści się w 500 ms od 0,35 rdzenia.
  Kod bota nadal kompiluje się Kotlinem 1.4.32 i 1.9.25.
- Ostatnia niezależna recenzja wykazała, że log w repozytorium pochodził jeszcze
  ze starszej wersji bota, więc powstał od nowa z końcowego kodu.

**Co przyjąłem, co zmieniłem**

- Zmieniłem limit czasu: zamiast 100–150 ms poprosiłem o 250–300 ms. Agent
  policzył, że przy 300 ms zostaje za mało zapasu na ustawianie po kolei
  i dławienie CPU, więc przyjąłem 250 ms.
