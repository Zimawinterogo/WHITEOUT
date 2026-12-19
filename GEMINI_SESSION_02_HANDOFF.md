# WHITEOUT — GEMINI Session 02 Handoff

**Ветка:** `feature/gemini-session-02` (создана от `feature/session02` @ `2406cf6`, Whiteout `3.28.1` + Echo `1.4.3`)
**База (HEAD на старте):** `2406cf6` (`Integrate Gemini 3x2 board and isolate zone playback with rotating SOLO shelter music`)
**Дата:** 2026-12-19
**Статус:** Программная часть Session 02 реализована и проверена модульными тестами JDK 21 (11/11 PASS). Проверка в Minecraft **не выполнялась**. Слияние с ветками Codex **не выполнялось**.

> Незакоммиченные черновики из `feature/interactive-story-blocks` в `D:\WHITEOUT-frosted-ui` (3×2 доска и текстуры реквизита) перед созданием ветки безопасно сохранены в `git stash` (`stash@{0}: On feature/interactive-story-blocks: pre-gemini-session-02 backup of feature/interactive-story-blocks WIP`). Существующий `stash@{1}` (`PowerClient ICE SolidLayer fix`) не затронут. Папка `release/` не затронута.

---

## 1. Выполненные задачи

### 1. Радиовышка — «Мёртвая частота»
- Реализованы все 10 сюжетных событий (`df_01_carrier` … `df_10_silent_lock`, циклы `1..10`) в `DeadFrequencyPolicy.java`.
- Подключено управление существующей моделью `whiteout:radio_receiver` через `InteractivePropsApi` в `DeadFrequencyRuntime.java`.
- Используются только существующие зарегистрированные звуки (`radio_wind_static`, `fuse_click`, `old_window_rattle`, `door_ice_crack`, `old_house_creak`, `generator_fail`, `old_door_slam`).
- Обеспечены: сохранение/восстановление (`whiteout-dead-frequency.properties` через `GridFileIO.writeAtomic`), сброс в `OFF`, защита от повторных и бесконечных срабатываний, зависимость от питания и cooldown.

### 2. Трансформатор
- Реализован `TransformerNetworkPolicy.java` и тонкий адаптер `TransformerNetworkRuntime.java` для существующей модели `whiteout:electrical_transformer` (`InteractivePropsApi`).
- Поддерживаются три состояния: `DEENERGIZED` (свет `0`, без гудения), `ENERGIZED` (свет `3`, плавный гул), `FAULTY` (свет `5`, усиленный низкочастотный гул).
- Добавлены цветовые индикаторы (`0x6b7280` / `0x4ade80` / `0xf87171`), пространственное затухание гудения до `20.0` блоков с приглушением в помещении (`AtmosphereSoundPolicy.indoorWindFactor`) и 10 сюжетных аномалий (`tr_01_cold_idle` … `tr_10_final_hold`) с однократным срабатыванием, сохранением и сбросом.

### 3. Диспетчерская
- Реализованы 10 утверждённых физических сюжетных событий (`disp_01_fresh_mug` … `disp_10_final_reset_props`, циклы `1..10`) в `DispatchOfficePolicy.java` и адаптер `DispatchOfficeRuntime.java`.
- Задействованы все 4 готовые физические модели: телефон (`old_telephone`), кружка (`whiteout:steaming_mug`), настенная карта леса (`whiteout:forest_wall_map`), доска смен (`whiteout:story_board`).
- Физические события **не** заменяются записками или диалогами.
- Реализовано восстановление исходного базового состояния всех 4 предметов при сбросе/новом прохождении (`INITIAL_PHONE=IDLE`, `INITIAL_MUG_STEAMING=false`, `INITIAL_MAP_ROUTE=NONE`, `INITIAL_BOARD_SHIFT=0`).

### 4. Метеостанция (предварительный сценарий)
- Реализована легко изменяемая data-driven основа `WeatherStationPolicy.java` со статусом `PRELIMINARY` и схемой `SCHEMA_VERSION = 1`.
- Покрыты все 10 циклов (`ws_01_baseline_dip` … `ws_10_still_threshold`).
- Добавлен парсер текстовых переопределений (`parseOverrides`) формата `cycle|id|KIND|deltaTempC|windPercent|pressureHpa|sensorFrozen|soundId|note`, позволяющий менять события без переписывания кода.
- Полноценный симулятор погоды не создавался.

### 5. Audio & Horror Director
- Проверены существующие `sounds.json`, `MusicCatalog.java`, `ShelterPlaylist.java`, `MusicProbe.java` и реальные OGG-ресурсы в `assets/whiteout/sounds/`:
  - в `sounds.json` зарегистрированы 7 уникальных композиций (`music_slot_1..7.ogg`), которые через алиасы заполняют `music_slot_8..16`;
  - все атмосферные звуки (`radio_wind_static`, `old_house_creak`, `old_window_rattle`, `old_door_slam`, `door_ice_crack`, `fuse_click`, `generator_fail`, `old_generator_loop`, `modern_generator_loop`, `old_generator_stop`) реально присутствуют в `assets/whiteout/sounds/` и зарегистрированы.
- Реализован `AudioHorrorDirectorPolicy.java` (без создания конкурирующей системы поверх `ShelterPlaylist` / `MusicProbe` / `AtmosphereSoundPolicy`):
  - распределение 7 существующих треков по циклам `1..10`;
  - кривая интенсивности хоррора (`0.15` в C1 → пик `1.00` в C8 → спад к `0.70` в C10, послабление `0.58` в C7);
  - случайные атмосферные события на реальных OGG;
  - глобальный cooldown (`240` тиков / 12 с), cooldown на каждое событие, подавление подряд идущих повторов и приоритеты (`LOW` / `MEDIUM` / `HIGH` / `CRITICAL`);
  - строгое подавление пугающих событий в лобби, безопасных помещениях, во время финала/титров и на паузе `StoryPause`.

### 6. Режим строительства (`StoryPause`)
- Проверена существующая реализация `StoryPause.java` и её 20 точек использования (`LakeStory`, `SignalStory`, `CrisisRuntime`, `ForestCycleMixin`, `SceneDelivery`, `SharedScene`, `StoryAuthority`, `TriggerAuthority`, `WorldAtmosphere`).
- Работающая реализация `StoryPause` не переписывалась.
- Все новые адаптеры Session 02 (`DeadFrequencyRuntime`, `TransformerNetworkRuntime`, `DispatchOfficeRuntime`) и политики (`WeatherStationPolicy`, `AudioHorrorDirectorPolicy`) явно уважают `StoryPause.active(server)` и флаг `paused`.

### 7. Концовка и повторное прохождение
- Проверены существующие `EndTitle.java`, `SoloLobbyReturn.java`, `SoloReplayPolicy.java`, `SignalStory.closing()` и `LakeStory.resumeReplay()`.
- Добавлен единый координатор жизненного цикла `Session02Lifecycle.java` (`reset` / `unload` / сохранение состояния метеостанции и сброс директора).
- `Session02Lifecycle.reset(server)` и `unload(server)` подключены в `LakeStory.java` (`resumeReplay`, `reset`, `SERVER_STOPPING`).
- Координаты лобби не придумывались; используется существующий API `SoloLobbyReturn`.
- Выход/повторный вход во время финала (`DuoReliabilityPolicy.shouldSendEndTitleOnReconnect`) и блокировка повторного запуска при `closingTicks > 0` подтверждены тестами.

---

## 2. Изменённые и новые файлы

**Новые (продакшн):**
- `gradle/src/main/java/dev/whiteout/power/DeadFrequencyPolicy.java`
- `gradle/src/main/java/dev/whiteout/power/DeadFrequencyRuntime.java`
- `gradle/src/main/java/dev/whiteout/power/TransformerNetworkPolicy.java`
- `gradle/src/main/java/dev/whiteout/power/TransformerNetworkRuntime.java`
- `gradle/src/main/java/dev/whiteout/power/DispatchOfficePolicy.java`
- `gradle/src/main/java/dev/whiteout/power/DispatchOfficeRuntime.java`
- `gradle/src/main/java/dev/whiteout/power/WeatherStationPolicy.java`
- `gradle/src/main/java/dev/whiteout/power/AudioHorrorDirectorPolicy.java`
- `gradle/src/main/java/dev/whiteout/power/Session02Lifecycle.java`

**Новые (тесты):**
- `gradle/tests/DeadFrequencyPolicyTest.java`
- `gradle/tests/TransformerNetworkPolicyTest.java`
- `gradle/tests/DispatchOfficePolicyTest.java`
- `gradle/tests/WeatherStationPolicyTest.java`
- `gradle/tests/AudioHorrorDirectorPolicyTest.java`
- `gradle/tests/Session02LifecycleTest.java`

**Изменённые:**
- `gradle/src/main/java/dev/whiteout/power/LakeStory.java` (3 минимальных хука `Session02Lifecycle.reset(server)` / `unload(server)`)

**Не трогались (по ограничениям):**
- DUO (заморожен), TTS (не добавлялся), сюжетный компас (`TrailCompass`), готовые 3D-модели и текстуры, рабочий мир `saves/world`, перенос поста, синхронизация плотов, границы лобби.

---

## 3. Результаты сборки и тестов

### Модульные тесты JDK 21 (11/11 PASS)
Запускались через `javac --release 21 -encoding UTF-8` и `java` против `F:\Program Files\Java\jdk-21.0.12.1`:
- `PASS AtmosphereSoundPolicyTest: storm, falloff, radio, indoor muffling, crossfade, cooldown`
- `PASS DuoReliabilityPolicyTest: votes, dual-arrival, double-finale guard, reconnect EndTitle`
- `SoloReplayPolicyTest OK`
- `PASS SoloFinalePolicyTest: recovery guard and 7.5-second pacing`
- `ReplayRecoveryPolicyTest OK`
- `PASS DeadFrequencyPolicyTest: 10 events, pause, power, cooldown, anti-repeat, persistence, reset`
- `PASS TransformerNetworkPolicyTest: modes, indicators, hum, anomalies, pause, persistence, reset`
- `PASS DispatchOfficePolicyTest: 10 physical events, all 4 props, pause, persistence, reset`
- `PASS WeatherStationPolicyTest: 10 preliminary anomalies, overrides, pause, persistence, reset`
- `PASS AudioHorrorDirectorPolicyTest: 7-track map, intensity curve, safe-zone suppression, cooldowns, priorities, reset`
- `PASS Session02LifecycleTest: pause contract, 10-cycle no-repeat, persistence, reset, finale reconnect`

*(Во время прогона `AudioHorrorDirectorPolicyTest` обнаружен и сразу исправлен дефект: `ah_window_rattle` имел `minIntensity = 0.20f`, из-за чего в C1 (`0.15f`) оставалось только одно событие и подавление повторов блокировало следующее. Порог снижен до `0.15f`.)*

### Полная сборка Gradle (Whiteout & Echo)
**Не завершена в текущей сессии** из-за системной ошибки инструмента вызова shell при запуске `tools\build_whiteout_and_echo.ps1` / `gradlew.bat`. Команды для локальной сборки:

```powershell
Set-Location D:\WHITEOUT-frosted-ui
powershell -ExecutionPolicy Bypass -File tools\build_whiteout_and_echo.ps1
```

---

## 4. Необходимые координаты и точки интеграции для Codex

Никакие координаты не придумывались. После финализации построек Codex должен привязать реальные `BlockPos`:

1. **Радиовышка:** `DeadFrequencyRuntime.bindAnchor(server, radioBlockPos)` и вызовы `DeadFrequencyRuntime.triggerCycle(server, cycle, circuitPowered)` на сюжетных переходах.
2. **Трансформатор:** `TransformerNetworkRuntime.bindAnchor(server, transformerBlockPos)`, периодический вызов `TransformerNetworkRuntime.syncCircuit(server, circuitPowered, circuitFault)` и `TransformerNetworkRuntime.triggerAnomaly(server, cycle)`.
3. **Диспетчерская:** `DispatchOfficeRuntime.bindAnchors(server, new DispatchOfficeRuntime.Anchors(phonePos, mugPos, mapPos, boardPos))` и `DispatchOfficeRuntime.triggerCycle(server, cycle)`. Для `phone` и `board` (кастомные модели вне `InteractivePropsApi`) потребуется связать смену визуальных состояний с `DispatchOfficePolicy.State.phone()` / `boardShift()`.
4. **Метеостанция:** при необходимости подключить загрузку пользовательских переопределений через `WeatherStationPolicy.parseOverrides(text)` и вызывать `Session02Lifecycle.weatherState(server).tryTrigger(specs, cycle, StoryPause.active(server))`.
5. **Audio & Horror Director:** при подключении на клиент/сервер передавать `AudioHorrorDirectorPolicy.Context(cycle, paused, inLobby, inSafeRoom, inFinale, nowTick, activePriorityRank)` и использовать `musicSlotForCycle(cycle)` только как источник слота для существующей системы (`ShelterPlaylist` / `MusicProbe`).
6. **Возврат в лобби:** на финальном билде карты задать безопасную точку через `/whiteout solo-lobby set` в creative+OP (сохраняет `whiteout-solo-lobby-return.json`).

---

## 5. Зависимости между системами
- `DeadFrequencyRuntime`, `TransformerNetworkRuntime`, `DispatchOfficeRuntime` → `InteractivePropsApi`, `StoryPause`, `GridFileIO`, `PowerDevices`.
- `DeadFrequencyPolicy`, `TransformerNetworkPolicy`, `AudioHorrorDirectorPolicy` → `AtmosphereSoundPolicy`.
- `Session02Lifecycle` → все 4 runtime/policy подсистемы Session 02.
- `LakeStory` → `Session02Lifecycle` (`reset` и `unload`).

---

## 6. Потенциальные конфликты
- `LakeStory.java` (3 добавленные строки) — возможен тривиальный merge-конфликт, если Codex одновременно меняет `resumeReplay` / `reset` / `SERVER_STOPPING`.
- Не забыть при интеграции проверить состояние `stash@{0}` (прежние незакоммиченные правки 3×2 доски).

---

## 7. Список обязательных игровых проверок (Minecraft)
1. Собрать и установить свежие JAR Whiteout и Echo, убедиться в отсутствии ошибок миксинов и регистрации блоков/звуков в `latest.log`.
2. После привязки реальных `BlockPos` проверить:
   - все 10 событий «Мёртвой частоты» на `whiteout:radio_receiver` + сохранение/перезаход;
   - переключение трансформатора (`DEENERGIZED` / `ENERGIZED` / `FAULTY`), свет, искры и пространственное затухание гула;
   - физические изменения кружки и настенной карты в диспетчерской и возврат к исходному состоянию после сброса.
3. Проверить `/whiteout debug story pause` → все события Session 02 молчат → `resume` восстанавливает работу.
4. Проверить отсутствие пугающих звуков в лобби, безопасных помещениях и во время титров.
5. Пройти финал S1/S2, выйти и перезайти на экране титров (`EndTitle`), выполнить подтверждённый возврат в лобби и убедиться в полном сбросе всех состояний Session 02.

---

## 8. Незавершённые задачи и причины
- **Полная Gradle-сборка Whiteout и Echo:** не выполнена в этой сессии из-за системной ошибки вызова shell-инструмента; все pure-Java политики и тесты скомпилированы и пройдены на JDK 21.
- **Git-коммиты по системам:** если команды `git` недоступны из-за той же системной ошибки shell, закоммитить подготовленные файлы локально на ветке `feature/gemini-session-02`.
- **Физическая привязка координат (радио, трансформатор, телефон, кружка, карта, доска, лобби):** ожидает завершения расстановки построек со стороны Codex.
- **Визуальная связка `phone` и `board` в диспетчерской:** API состояний и сохранение готовы; конкретный рендер/переключение моделей подключаются после привязки к финальным инстансам в мире.
- **Живое тестирование в Minecraft:** не проводилось (по условиям задачи).
