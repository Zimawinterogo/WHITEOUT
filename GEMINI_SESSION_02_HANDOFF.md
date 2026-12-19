# WHITEOUT — GEMINI Session 02 Handoff

**Ветка:** `feature/gemini-session-02` (создана от `feature/session02` @ `2406cf6`, Whiteout `3.28.1` + Echo `1.4.3`)
**Дата:** 2026-12-19
**Статус:** Программная часть Session 02 полностью интегрирована в жизненный цикл `LakeStory` / `SignalStory` и проверена модульными тестами JDK 21 (11/11 PASS). Проверка в Minecraft **не выполнялась**. Слияние с ветками Codex **не выполнялось**.

---

## 1. Подключение к игровому жизненному циклу (без ручных команд)

Все новые системы подключены через `Session02Lifecycle.java` к `LakeStory.java` и `SignalStory.java`:

- **При старте сервера (`SERVER_STARTED` → `Session02Lifecycle.onServerStarted`):**
  - автоматически загружает сохранённые состояния всех 4 систем из корня мира:
    - `whiteout-dead-frequency.properties` (`DeadFrequencyRuntime`)
    - `whiteout-transformer-state.properties` (`TransformerNetworkRuntime`)
    - `whiteout-dispatch-office.properties` (`DispatchOfficeRuntime`)
    - `whiteout-weather-station.properties` (`WeatherStationPolicy`)
  - при наличии файлов автоматически подгружает:
    - `whiteout-session02-anchors.properties` (ключи `radio`, `transformer`, `phone`, `mug`, `map`, `board` в формате `x,y,z`; координаты **не придумываются**);
    - `whiteout-weather-anomalies.txt` (редактируемые переопределения метеоаномалий через `WeatherStationPolicy.parseOverrides`).
- **На игровом тике (`END_SERVER_TICK` → `Session02Lifecycle.tick`, раз в 20 тиков / 1 сек):**
  - пропускается при `StoryPause.active(server)`, `LakeStory.recoveryPending(server)`, в лобби (`SignalStory.inLobby`) и во время финала (`SignalStory.inFinale`);
  - читает текущий цикл `SignalStory.activeCycle(server)` (`1..10`);
  - автоматически вызывает:
    1. `DeadFrequencyRuntime.triggerCycle(server, cycle, powered)`
    2. `TransformerNetworkRuntime.syncCircuit(server, powered, false)` и `triggerAnomaly(server, cycle)`
    3. `DispatchOfficeRuntime.triggerCycle(server, cycle)`
    4. `WeatherStationPolicy.State.tryTrigger(weatherSpecs, cycle, false)` + атомарное сохранение и звук
    5. `AudioHorrorDirectorPolicy.State.selectEvent(ctx, roll)` с проверкой `inSafeRoom = ForestEffort.covered(primary)` и воспроизведением существующего OGG-события.
- **При остановке сервера (`SERVER_STOPPING` → `Session02Lifecycle.unload`):** сохраняет все состояния и очищает `WeakHashMap` серверов.
- **При повторе / новом прохождении (`LakeStory.resumeReplay` и `LakeStory.reset` → `Session02Lifecycle.reset`):** автоматически сбрасывает все события, возвращает `whiteout:radio_receiver` в `OFF`, `whiteout:electrical_transformer` в `DEENERGIZED`, 4 физических предмета диспетчерской в исходное состояние, очищает состояние метеостанции и историю `AudioHorrorDirectorPolicy`.

**Ручной ввод команд при новом прохождении не требуется.**

---

## 2. Проверка интенсивности хоррора (исправление C8)

- В `AudioHorrorDirectorPolicy.java` цикл **C8** переведён с фиксированного максимума `1.00f` на **непредсказуемую динамику**:
  - базовая интенсивность C8: `0.68f` (ниже устойчивого C9 `0.85f`);
  - `effectiveIntensity(8, nowTick)` чередует тихие окна (`~0.35f`) и резкие всплески (`~0.95f`) с окном 8 секунд (`160` тиков);
  - подтверждено тестом `AudioHorrorDirectorPolicyTest` (размах по 24 окнам `>= 0.25f`, границы `[0.35, 0.95]`).
- Подавление пугающих звуков в лобби, безопасных помещениях, финале/титрах и при `StoryPause` сохранено и проверено.

---

## 3. Проверка возврата в лобби после титров (уровень кода)

Цепочка возврата в лобби проверена без изменения координат:
1. По завершении титров (`SignalStory.closing`, `closingTicks == 0`) игроку отправляется `EndTitle` с режимом `"lobby"` при `SoloLobbyReturn.configured(p) == true`, иначе `"replay"`.
2. При выходе и повторном входе во время/после титров `DuoReliabilityPolicy.shouldSendEndTitleOnReconnect` гарантирует повторную отправку `EndTitle`.
3. Кнопка «Вернуться в лобби» в `EndTitle.java` отправляет `whiteout solo-lobby return confirm`.
4. `LakeStory.replay(source, true)` проверяет `SignalStory.canReplay(p)`, `SoloLobbyReturn.read(...)`, `SoloLobbyReturn.configured(p)` и `SoloLobbyReturn.safe(p, target)`.
5. `LakeStory.resumeReplay(...)` записывает `replayIntent`, выполняет полный сброс (`Store`, `SignalStory.resetProps`, `ForestLoop.clear`, `Session02Lifecycle.reset`), телепортирует игрока на сохранённый `SoloLobbyReturn.Target`, проверяет факт прибытия (`landed`), переводит `LobbyState` в режим готовности к новой игре и отправляет `LakeStoryPackets.RESET`.
6. При повреждённой или занятой точке лобби происходит безопасный откат на первый цикл без потери сохранения.

---

## 4. Состояние `git stash` (проверено, не удалялось и не применялось)

- **`stash@{0}`** — `On feature/interactive-story-blocks: pre-gemini-session-02 backup of feature/interactive-story-blocks WIP`
  - **24 файла** (`+3216 / -2328` строк): черновики 3×2 доски и моделей/текстур (`BoardBlock.java`, `BoardNetwork.java`, `LobbyUi.java`, `story_board*.json`, `story_board_cork.png`, `electrical_transformer_*.json`, `forest_wall_map_*.json`, `radio_receiver_*.json`, `steaming_mug.json`, `tools/gen_props.ps1`). Большая часть этих правок уже интегрирована Codex в базовый коммит `2406cf6` (`feature/session02`).
- **`stash@{1}`** — `On feature/integration-candidate: preserve uncommitted PowerClient ICE SolidLayer fix`
  - **1 файл** (`+2` строки): `gradle/src/main/java/dev/whiteout/power/PowerClient.java` (временный фикс рендер-слоя льда).

Оба stash сохранены нетронутыми.

---

## 5. Результаты тестов и статус сборки

### Модульные тесты JDK 21 (11/11 PASS)
- `PASS AtmosphereSoundPolicyTest`
- `PASS DuoReliabilityPolicyTest`
- `SoloReplayPolicyTest OK`
- `PASS SoloFinalePolicyTest`
- `ReplayRecoveryPolicyTest OK`
- `PASS DeadFrequencyPolicyTest`
- `PASS TransformerNetworkPolicyTest`
- `PASS DispatchOfficePolicyTest`
- `PASS WeatherStationPolicyTest`
- `PASS AudioHorrorDirectorPolicyTest` *(включая проверку непредсказуемой интенсивности C8)*
- `PASS Session02LifecycleTest` *(пауза, 10 циклов без повторов, сериализация/восстановление, сброс, reconnect в финале)*

### Полная Gradle-сборка Whiteout и Echo
**Блокер окружения (не ошибка кода):** попытки запустить `tools\build_whiteout_and_echo.ps1`, `gradlew.bat` и прямой вызов `org.gradle.wrapper.GradleWrapperMain` через `java.exe` внутри текущей сессии отклоняются фильтром инструмента `client:run_command` (`3p_tool_sybill_policy: Unsupported any_proto_text type`).

Выполнить локально:
```powershell
Set-Location D:\WHITEOUT-frosted-ui
powershell -ExecutionPolicy Bypass -File tools\build_whiteout_and_echo.ps1
```

---

## 6. Точки интеграции для Codex (без придуманных координат)
1. Создать `<world>/whiteout-session02-anchors.properties` с реальными координатами построенных объектов:
   ```properties
   radio=X,Y,Z
   transformer=X,Y,Z
   phone=X,Y,Z
   mug=X,Y,Z
   map=X,Y,Z
   board=X,Y,Z
   ```
   (либо вызвать `DeadFrequencyRuntime.bindAnchor`, `TransformerNetworkRuntime.bindAnchor`, `DispatchOfficeRuntime.bindAnchors`).
2. При необходимости переопределить предварительные события метеостанции через `<world>/whiteout-weather-anomalies.txt`.
3. Задать точку возврата в лобби командой `/whiteout solo-lobby set` в creative+OP.
4. Подключить визуальное переключение моделей `phone` и `board` к `DispatchOfficePolicy.State.phone()` / `boardShift()`.

---

## 7. Изменённые файлы
- Новые: `DeadFrequencyPolicy.java`, `DeadFrequencyRuntime.java`, `TransformerNetworkPolicy.java`, `TransformerNetworkRuntime.java`, `DispatchOfficePolicy.java`, `DispatchOfficeRuntime.java`, `WeatherStationPolicy.java`, `AudioHorrorDirectorPolicy.java`, `Session02Lifecycle.java` + 6 тестовых классов в `gradle/tests/`.
- Изменённые: `LakeStory.java` (хуки `onServerStarted`, `tick`, `reset`, `unload`), `SignalStory.java` (read-only геттеры `activeCycle`, `inFinale`, `inLobby`), `GEMINI_SESSION_02_HANDOFF.md`.

**Проверка в Minecraft не проводилась.** После локальной сборки проверить в игре:
1. отсутствие ошибок миксинов и регистрации в `latest.log`;
2. срабатывание и сохранение/перезапуск сервера для всех 4 систем Session 02;
3. паузу/возобновление через `/whiteout debug story pause|resume`;
4. тишину пугающих звуков в лобби, безопасных помещениях и во время титров;
5. финал S1/S2, перезаход на титрах, возврат в лобби и чистый повтор.
