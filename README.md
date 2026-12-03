# Теміржол маршруттары және билет сату — ҚТЖ

🌐 Сайт: https://bekzatalmkl.github.io/temirzholbiletteri/

**Авторлар:** Бекзат, Еркебулан

## Жоба сипаттамасы
Консольдік Java қолданбасы: станциялар желісі (граф), Дейкстра алгоритмімен ең қысқа маршрут,
пойыздар кестесі, вагон түрлері, орындарды бағыттың **бөліктері бойынша** сату және билетті қайтару.

Күрделі бөлік — орын босағандағы бәсеке:
1. **Кезек (FIFO):** орын болмаса жолаушы кезекке жазылады.
2. **Жүйе бір адамды таңдайды:** орын босағанда кезек басынан қаралады, орынға сыятын бірінші адамға ғана беріледі
   (барлық өзгерістер бір `ReentrantLock` астында — екі адамға бір орын берілмейді).
3. **10 минуттық hold:** орын адамға уақытша бекітіледі. Төлесе — орын оныкі, төлемесе — 10 минуттан кейін
   келесі адамға беріледі (фон ағыны `HoldExpiryScheduler` тексеріп тұрады).

## Зерттелген ұғым
Қараңыз: [docs/research.md](docs/research.md)

## Құрылым
```
src/main/java/kz/ktzh/
  graph/      RailwayGraph (Дейкстра), Route                      — 1-модуль
  schedule/   Train, Wagon (abstract) + Platzkart/Coupe/Lux, WagonType (enum),
              Repository<T,ID> (өз generic класы), SeedData         — 2-модуль
  tickets/    BookingService, Reservation, WaitingRequest, TicketDao (DAO),
              SqliteTicketDao, Database, ReportService (Stream API),
              ReportExporter (CSV/JSON), RaceSimulator, HoldExpiryScheduler — 3-модуль
  ui/         ConsoleApp
  Main.java
```
## Application Preview

The main menu of the KTZH Railway System.

![KTZH Railway System Main Menu](docs/images/ktzh-menu.png)

## Іске қосу командалары
```
mvn test                      # 27 JUnit тест
mvn compile exec:java         # қолданбаны іске қосу
```
VS Code-та: `Main.java` → **Run** (немесе `.vscode/launch.json`, «ҚТЖ Main»).
Бағдарлама логинсіз бірден мәзірге кіреді.

<img width="327" height="350" alt="image" src="https://github.com/user-attachments/assets/8aec9744-6929-4f22-b052-722aaac2b987" />


Windows-та кирилл әріптері дұрыс шықпаса, терминалда `chcp 65001` жазыңыз.

## Талаптар → қайда орындалған
| Талап | Орны |
|---|---|
| ООП (интерфейс, абстракт класс, мұрагерлік, полиморфизм, enum) | `Priceable`, `Identifiable`, `Wagon`, `*Wagon`, `WagonType`, `ReservationStatus` |
| Collections + Generics | `List/Set/Map/Deque`, `Repository<T,ID>` |
| Stream API | `ReportService` (filter, map, groupingBy) |
| SQLite + JDBC, DAO, транзакция | `TicketDao`, `SqliteTicketDao.savePaid/markRefunded` |
| CSV/JSON экспорт | `ReportExporter` |
| Көпағындылық | `BookingService` (lock), `HoldExpiryScheduler`, `RaceSimulator` |
| Тестілеу | `src/test/java` |

## Git жұмысы
Әр модульге жеке тармақ: `module/graph`, `module/schedule`, `module/tickets`; `main`-ға Pull Request арқылы қосылады.
