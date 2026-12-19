# WHITEOUT — GEMINI Session 03 Handoff (обновлённый)

**Ветка:** `feature/gemini-session-03` (ответвлена от `origin/feature/session02` @ `85dce4e`)
**Версии в базе ветки:** `gradle/build.gradle` → Whiteout `3.29.3`, `echo-addon/build.gradle` → Echo `1.4.5` (содержит все изменения релиза Session 02, включая 3.29.0 / Echo 1.4.4 и более поздние фиксы `757d8f8` / `85dce4e`).
**Дата:** 2026-12-19
**Ограничения соблюдены:** DUO не изменялся, физические NPC не добавлялись, TTS не добавлялся, координаты в мире не придумывались.

---

## 1. Закрытые пробелы после ревью Session 03

1. **Понятность целей первого цикла (`LakeStory.java`, `LakeStoryPolicy.java`)**
   - Переработаны все расплывчатые формулировки цикла 1:
     - «Осмотреть дом» → «Осмотреть свой дом» / «Забрать термос со стола» / «Вернуть термос рыбаку (через мост)»
     - «Найти рыбака» → «Подойди к дому рыбака через мост»
     - «Найти топливо» / «Вернуть свет в дом» → «Найди топливо рядом с генератором» / «Запусти генератор у дома рыбака»
     - «Выяснить, почему нет света» → «Проверь щиток в доме рыбака»
     - «Найти резервное питание» → «Пройди к кирпичному цеху на лесопилке»
     - «Найти ключ…» / «Добраться до генераторной» / «Восстановить электричество» → «Найди ключ на бочке у цеха» / «Открой генераторную на лесопилке» / «Запусти резервный генератор в цехе»
     - «Откуда доносился звон?» / «Продолжить путь» → «Поднимись к разбитому окну наверху» / «Иди по следам за лесопилку»
   - Добавлены соответствующие описания в `LakeStoryPolicy.description(...)`.

2. **Реальные исполняемые обработчики для всех 10 категорий Audio & Horror Director (`HorrorEventExecutor.java`)**
   - Подключён в `Session02Lifecycle.ambient(...)`, `Session02Lifecycle.tick(...)`, `reset(...)` и `unload(...)`:
     - `ATMOSPHERE` — пространственный звук позади игрока
     - `PHANTOM_FOOTSTEPS` — серия из 3 шагов сбоку/сзади + снежная пыль
     - `DOOR_WINDOW_KNOCK` — двойной глухой стук от ближайшего якоря/стены
     - `RADIO_INTRUSION` — статика от якоря радиоприёмника (если в 32 блоках) + «…помехи…»
     - `PROP_ANOMALY` — сбой/пепел у якоря телефона или доски смен
     - `LIGHT_FLICKER` — кратковременное мерцание ближайшей `RedstoneLampBlock` с автовосстановлением
     - `ENVIRONMENT_SHIFT` — резкий снежный шквал вокруг игрока + треск льда
     - `SILHOUETTE_DISTANT` — временный силуэт (`ArmorStandEntity`, тег `whiteout_horror_silhouette`, 16 блоков, автоудаление через ~3.2 с)
     - `BRIEF_ENTITY_GLIMPSE` — короткое позднее появление (C8–C9, 11 блоков, автоудаление через ~1.4 с)
     - `CORRESPONDENCE_ECHO` — шелест страницы + шаг + реплика «Будто кто-то только что забрал листок…» (только после недавнего ответа на записку)
   - Полная очистка временных сущностей и восстановление ламп гарантированы в `HorrorEventExecutor.cleanup(server)` при сбросе/перезаходе.

3. **Последовательная переписка без административных команд**
   - Добавлена клавиша **`N`** (`key.whiteout.correspondence_note`) в `LakeStoryClient.java`.
   - В `CorrespondenceRuntime.tickDiscovery(...)` реализовано естественное обнаружение записки в каждом цикле (2–10):
     - если задан якорь в `<world>/whiteout-correspondence-anchors.properties` — уведомление срабатывает в радиусе 10 блоков и открывается ПКМ/N;
     - если якорь ещё не размещён — игрок получает уведомление `[ЗАПИСКА]` один раз за цикл и открывает её клавишей **`N`** без каких-либо команд.

4. **Расширение основного сюжета независимо от переписки (`NarrativeMoments.java`)**
   - Добавлены короткие мысли героя при переходе в циклы 2–10 (`SignalStory.tick()`, однократно за прохождение, сохраняются в `state.events`).

5. **Новые осмысленные побочные задания (`SideQuestPolicy.java`, `CorrespondenceRuntime.java`)**
   - Помимо объединения существующих `Moment`-объектов добавлены 2 новых интерактивных расследования:
     - `sq_radio_calibration` (**Калибровка эфира**) — осмотреть радиоприёмник в двух разных циклах (`radio.inspected` → `radio.multi`).
     - `sq_weather_anomalies` (**Журнал метеостанции**) — зафиксировать показания метеостанции в двух разных циклах (`weather.inspected` → `weather.multi`).
   - Всего 11 побочных заданий, все с уведомлениями, трекингом под компасом (`TrailCompass.java`), сохранением и полным сбросом.

6. **Общий скрипт сборки (`tools/build_whiteout_and_echo.ps1`)**
   - Все 4 новых теста Session 03 уже включены в `build_whiteout_and_echo.ps1`.

---

## 2. Проверка совместимости и тестов

- Модульные тесты JDK 21: **11/11 PASS** (`AtmosphereSoundPolicyTest`, `AudioHorrorDirectorPolicyTest`, `DeadFrequencyPolicyTest`, `DispatchOfficePolicyTest`, `TransformerNetworkPolicyTest`, `WeatherStationPolicyTest`, `CorrespondencePolicyTest`, `SideQuestPolicyTest`, `HintEscalationPolicyTest`, `PropInteractionCatalogTest`, `Session02LifecycleTest`).
- Совместимость с `Session02Lifecycle`: сохранение `whiteout-correspondence.properties`, `whiteout-side-quests.properties`, `whiteout-horror-director.properties`, сброс и очистка силуэтов/ламп на `reset()`/`unload()`.

---

## 3. Точный перечень оставшихся задач для Codex

1. Запустить сборку и установку локально (в песочнице Gemini `client:run_command` блокирует `.ps1` сборку фильтром `3p_tool_sybill_policy` и `git push` ошибкой `git-credential-manager`).
2. Разместить физические блоки-записки (циклы 2–10) в мире и прописать реальные координаты в `<world>/whiteout-correspondence-anchors.properties` (формат `cycle_N=X,Y,Z`) либо через `/whiteout note bind <cycle> <x> <y> <z>`.
3. Проверить наличие реальных ключей `radio`, `transformer`, `phone`, `mug`, `map`, `board`, `weather` в `<world>/whiteout-session02-anchors.properties`.
4. Проверить в Minecraft:
   - новые формулировки целей цикла 1;
   - открытие/ответ/историю записок клавишей **`N`** и ПКМ по якорям;
   - реальное срабатывание категорий `HorrorEventExecutor` (особенно `LIGHT_FLICKER`, `SILHOUETTE_DISTANT`, `BRIEF_ENTITY_GLIMPSE`, `PHANTOM_FOOTSTEPS`, `CORRESPONDENCE_ECHO`);
   - отсутствие хоррора и записок в лобби, на паузе и во время диалогов;
   - уведомления `[ПОБОЧНОЕ]` и новые задания `sq_radio_calibration` / `sq_weather_anomalies`;
   - полный сброс при новом прохождении и отсутствие ошибок в `latest.log`.
