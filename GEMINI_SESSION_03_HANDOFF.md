# WHITEOUT — GEMINI Session 03 Handoff

**Ветка:** `feature/gemini-session-03` (создана от `origin/feature/session02` @ `85dce4e`, актуальные версии в `gradle/build.gradle`: Whiteout `3.29.3`, `echo-addon/build.gradle`: Echo `1.4.5`)
**Дата:** 2026-12-19
**Ограничения соблюдены:** DUO не изменялся, физические NPC не добавлялись, TTS не добавлялся, координаты в мире не придумывались.

---

## 1. Что полностью реализовано и подключено к игровому циклу

1. **Уточнение сюжетных заданий и реплик (Циклы 2–10)**
   - Обновлены формулировки в `SignalScript.java` и `SignalStory.java` (чётко указаны объект взаимодействия и ориентир/место назначения без спойлеров к головоломкам).
   - Добавлен `HintEscalationPolicy.java` и подключён в `SignalStory.tick()` (сбрасывается в `SignalStory.reset()`): ненавязчивые подсказки через 45 с и 90 с отсутствия прогресса на текущем шаге, подавляются на паузе, в лобби, финале и во время диалогов.

2. **Система двусторонней переписки через записки (без NPC)**
   - `CorrespondencePolicy.java`: полный граф переписки для циклов 2–10 с 2–4 вариантами ответа (и возможностью «Не отвечать»), реактивным изменением следующих сообщений на основе предыдущих выборов и доверия (`trust` от `-3` до `+5`), защитой от повторного ответа на тот же цикл, атомарной сериализацией и полным сбросом.
   - `CorrespondenceRuntime.java`: подключён в `Session02Lifecycle` (`onServerStarted`, `reset`, `unload`) и `SignalStory.register()` (`UseBlockCallback` + команды `/whiteout note open|reply|history|status|bind`). Не работает в лобби и при паузе.
   - `CorrespondenceScreen.java`: отдельный бумажный интерфейс чтения, ответа и просмотра истории переписки (в стиле существующих `SharpScreen` / `FieldMaterials.Surface.PAPER`), подключён в `LakeStoryClient.java` (пакеты `19`, `20`).

3. **Система побочных заданий**
   - `SideQuestPolicy.java`: группирует существующие `Moment`-объекты и переписку в 9 осмысленных побочных расследований (`sq_fisherman_key`, `sq_shift_record`, `sq_torn_photo`, `sq_dead_line`, `sq_twin_gloves`, `sq_reserve_room`, `sq_porch_evening`, `sq_chess_match`, `sq_correspondence`), включая составные триггеры (`CUP+BOOK`, `PAIR+TWIN`).
   - Синхронизация подключена в `SignalStory.sideTick()` и `CorrespondenceRuntime.syncSideQuests(...)` с уведомлениями об обнаружении и завершении (`[ПОБОЧНОЕ] Обнаружено/Завершено`), командами `/whiteout side list|track|clear`, сохранением в `<world>/whiteout-side-quests.properties` и полным сбросом.
   - `TrailCompass.java`: разделены метки `ОСНОВНОЕ` и компактный блок `ПОБОЧНОЕ` для отслеживаемого задания (пакет `21`, сбрасывается при `RESET` и отключении).

4. **Дополнительный интерактив существующих предметов**
   - `PropInteractionCatalog.java`: цикл-зависимые осмысленные реакции и короткие мысли героя для `radio`, `transformer`, `phone`, `map`, `board`, `mug`.
   - Подключено в `CorrespondenceRuntime.tryUseSession02Prop(...)` через `UseBlockCallback` с использованием уже загружаемых якорей из `whiteout-session02-anchors.properties`.

5. **Расширение существующего Audio & Horror Director**
   - `AudioHorrorDirectorPolicy.java` расширен без создания параллельной системы:
     - категории `ATMOSPHERE`, `PHANTOM_FOOTSTEPS`, `DOOR_WINDOW_KNOCK`, `RADIO_INTRUSION`, `PROP_ANOMALY`, `LIGHT_FLICKER`, `ENVIRONMENT_SHIFT`, `SILHOUETTE_DISTANT`, `BRIEF_ENTITY_GLIMPSE`, `CORRESPONDENCE_ECHO`;
     - антиповтор по ID и по категории;
     - подавление во время активных диалогов (`inDialogue` из `SignalStory.quietUntil`);
     - цикл **C7** сохранён как передышка (базовая интенсивность снижена до `0.42f`, блокируются события `HIGH`/`CRITICAL`);
     - цикл **C8** оставлен самым непредсказуемым (динамические 8-секундные окна от `0.35f` до `0.95f`);
     - реакция на недавний ответ в переписке (`CORRESPONDENCE_ECHO`);
     - сохранение/загрузка состояния в `<world>/whiteout-horror-director.properties` и сброс при новом прохождении.

---

## 2. Что реализовано частично / требует привязки в мире

- **Координаты записок переписки не захардкожены.** Без заполненного файла `<world>/whiteout-correspondence-anchors.properties` (или вызова `/whiteout note bind`) записки доступны через `/whiteout note open <cycle>`, но не открываются кликом по конкретному блоку в мире.
- **Координаты предметов Session 02** (`radio`, `transformer`, `phone`, `mug`, `map`, `board`, `weather`) по-прежнему читаются из `<world>/whiteout-session02-anchors.properties` — если какие-либо ключи отсутствуют, интерактив для них не сработает по клику.

---

## 3. Какие координаты необходимо настроить (для Codex)

Создать или дополнить файл `<world>/whiteout-correspondence-anchors.properties`:
```properties
# Формат: cycle_N=X,Y,Z (реальные координаты блоков с записками в каждом цикле)
cycle_2=X,Y,Z
cycle_3=X,Y,Z
cycle_4=X,Y,Z
cycle_5=X,Y,Z
cycle_6=X,Y,Z
cycle_7=X,Y,Z
cycle_8=X,Y,Z
cycle_9=X,Y,Z
cycle_10=X,Y,Z
```
Альтернатива в игре (OP уровень 2): `/whiteout note bind <cycle> <x> <y> <z>`.

Также убедиться, что в `<world>/whiteout-session02-anchors.properties` заданы реальные координаты для:
`radio`, `transformer`, `phone`, `mug`, `map`, `board`, `weather`.

---

## 4. Результаты тестов и статус сборки

### Модульные тесты JDK 21 (11/11 PASS)
Запуск через `javac.exe --release 21` + `java.exe`:
- `PASS AtmosphereSoundPolicyTest`
- `PASS AudioHorrorDirectorPolicyTest`
- `PASS DeadFrequencyPolicyTest`
- `PASS DispatchOfficePolicyTest`
- `PASS TransformerNetworkPolicyTest`
- `PASS WeatherStationPolicyTest`
- `PASS CorrespondencePolicyTest` *(новый)*
- `PASS SideQuestPolicyTest` *(новый)*
- `PASS HintEscalationPolicyTest` *(новый)*
- `PASS PropInteractionCatalogTest` *(новый)*
- `PASS Session02LifecycleTest`

### Полная Gradle-сборка Whiteout и Echo
**Блокер окружения (не ошибка кода):** вызов `powershell -ExecutionPolicy Bypass -File tools\build_whiteout_and_echo.ps1 -SkipTests` в текущей сессии отклоняется политикой инструмента `client:run_command` (`3p_tool_sybill_policy: Unsupported any_proto_text type`).

Выполнить локально:
```powershell
Set-Location D:\WHITEOUT-frosted-ui
powershell -ExecutionPolicy Bypass -File tools\build_whiteout_and_echo.ps1
```

---

## 5. Что требует проверки в Minecraft и точный список задач для Codex

1. Запустить `tools\build_whiteout_and_echo.ps1` и проверить компиляцию Whiteout и Echo с Fabric API (включая `CorrespondenceScreen`, `CorrespondenceRuntime`, `TrailCompass`, `LakeStoryClient`, `SignalStory`).
2. Разместить физические блоки-записки для циклов 2–10 в мире и прописать их реальные координаты в `whiteout-correspondence-anchors.properties` (или через `/whiteout note bind`).
3. Проверить в игре:
   - открытие записки ПКМ, выбор ответа, защиту от повторного ответа, кнопку «Не отвечать» и экран «История»;
   - сохранение переписки, побочных заданий и кулдаунов хоррор-директора после перезахода;
   - полный сброс всех новых систем при новом прохождении / повторе из лобби;
   - отсутствие хоррор-событий и записок в лобби, при `StoryPause` и во время важных диалогов;
   - появление уведомлений `[ПОБОЧНОЕ] Обнаружено / Завершено` и блока `ПОБОЧНОЕ` под компасом;
   - интерактив `radio`, `transformer`, `phone`, `map`, `board`, `mug` ПКМ по якорям;
   - ненавязчивые подсказки через 45 с / 90 с без прогресса;
   - контраст между передышкой в цикле 7 и непредсказуемостью цикла 8.
4. Проверить отсутствие ошибок миксинов и сетевых пакетов в `latest.log`.
