# WHITEOUT — GEMINI Session 03 Handoff (финальный аудит)

**Ветка:** `feature/gemini-session-03` (ответвлена от `origin/feature/session02` @ `85dce4e`)
**Версии:** Whiteout `3.29.3`, Echo `1.4.5`
**Дата:** 2026-12-19
**Ограничения соблюдены:** DUO не изменялся, физические NPC не добавлялись, TTS не добавлялся, новые крупные механики не добавлялись, координаты в мире не придумывались.

---

## 1. Результаты глубокого аудита кода Session 03

Обнаружены и исправлены 5 реальных дефектов:

1. **Критичный обрыв сети при отправке длинных записок (`LakeStoryPackets.java`, `CorrespondenceRuntime.java`)**
   - Лимит строки в `LakeStoryPackets.Story` был `512` символов — русские JSON-пейлоады переписки/истории могли вызывать `EncoderException` и кикать игрока.
   - Лимит поднят до `4096`; в `CorrespondenceRuntime.sendPacket(...)` добавлена защитная проверка длины с логированием вместо падения.

2. **Потеря прогресса побочных заданий после перезапуска (`SideQuestPolicy.java`, `CorrespondenceRuntime.java`)**
   - Флаги взаимодействия с объектами (`prop.radio`, `prop.transformer`, `prop.phone`, `prop.map`, `prop.board`, `prop.mug`, `prop.weather`) хранились только в оперативной памяти (`PROP_FLAGS`) и терялись при рестарте сервера.
   - Перенесены в постоянное состояние `SideQuestPolicy.State` (сериализуются как `pflags=...`, очищаются в `reset()`).

3. **Утечка временных силуэтов после аварийного выключения (`SignalStory.java`)**
   - Обновлены `loaded(Entity)` и `cleanupLoaded()`: при загрузке мира/чанков удаляются зависшие `ArmorStandEntity` с тегом `"whiteout_horror_silhouette"`.

4. **Обход исследования записок через команду (`CorrespondenceRuntime.java`)**
   - В `submitReply(...)` добавлена обязательная проверка `noteState(server).isDiscovered(cycle)` — нельзя ответить на ещё не найденную записку.
   - В `/whiteout note open [cycle]` для игроков без прав оператора (level < 2) запрещено открывать ещё не обнаруженные записки.

5. **Выход кнопок `CorrespondenceScreen` за пределы экрана (`CorrespondenceScreen.java`)**
   - Координата `top` динамически ограничивается высотой окна при мелких значениях GUI Scale.

### Регрессионные тесты (13/13 PASS на JDK 21)
- Исправлен реальный баг в `LoopPolicy.java:19`: резервная точка возврата цикла 10 изменена с `{8320.5, 73, 9577.5}` (находилась **за** зоной перехода `plot_10_next` `z1=9575..z2=9577`) на `{8320.5, 72, 9372.5}` (по единому шаблону участков 2–9: `10/arrival [8320,72,9369]` + `(0.5, 0, 3.5)`). `LoopPolicyTest` теперь проходит без изменения ожидаемых значений.
- Добавлен тест сериализации/десериализации и сброса `propFlags` в `gradle/tests/SideQuestPolicyTest.java`.
- Пройдены все 13 тестов: `LoopPolicyTest`, `AtmosphereSoundPolicyTest`, `AudioHorrorDirectorPolicyTest`, `DeadFrequencyPolicyTest`, `DispatchOfficePolicyTest`, `TransformerNetworkPolicyTest`, `WeatherStationPolicyTest`, `CorrespondencePolicyTest`, `SideQuestPolicyTest`, `HintEscalationPolicyTest`, `PropInteractionCatalogTest`, `LakeStoryPolicyTest` (566 assertions), `Session02LifecycleTest`.
- **Сетевой лимит 4096:** `LakeStoryPackets.Story.CODEC` симметричен на сервере и клиенте (`writeString(..., 4096)` / `readString(4096)`), регистрируется единым `PayloadTypeRegistry.playS2C()` в `Whiteout-*.jar`; `CorrespondenceRuntime.sendPacket` дополнительно отбрасывает сообщения длиннее `4096`.

---

## 2. Аудит файлов мира и реальных координат (без запуска Minecraft)

- **Prism Launcher `WHITEOUT_SESSION02\whiteout-session02-anchors.properties`** (найден и проверен — все 7 ключей присутствуют):
  - `radio=8238,73,8245`
  - `transformer=8238,72,8245`
  - `phone=8238,74,8389`
  - `mug=8236,74,8390`
  - `map=8235,74,8387`
  - `board=8234,75,8390`
  - `weather=8391,72,8247`
- **`D:\WHITEOUT-frosted-ui\saves\world\whiteout-session02-anchors.properties`**: отсутствует (не скопирован из рабочего мира).
- **`whiteout-correspondence-anchors.properties`**: отсутствует во всех сохранениях — координаты записок циклов 2–10 не придумывались и требуют физической привязки в игре.
- **Проверенные ориентиры из `whiteout-signal-sites.json`** (для удобной расстановки записок и силуэтов в мире):
  - C1: `start [8310,72,8309]`, `thermos [8309,73,8316]`, `exit [8320,72,8423]`
  - C2: `arrival [8704,72,8217]`, `house [8707,72,8310]`, `gate [8709,71,8312]`, `exit [8704,72,8423]`
  - C3: `arrival [9088,72,8217]`, `mill [9157,72,8421]`, `call [9154,73,8420]`, `breaker [9153,73,8417]`
  - C4: `arrival [8320,72,8601]`, `model [8306,74,8708]`, `entry [8306,73,8702]`, `clue [8304,73,8705]`
  - C5: `arrival [8704,72,8601]`, `light [8691,79,8764]`, `entry [8690,73,8758]`, `track [8704,72,8708]`
  - C6: `arrival [9088,72,8601]`, `cabin [9179,72,8767]`, `window [9179,72,8769]`, `clue [9178,74,8767]`
  - C7: `arrival [8320,72,8985]`, `model [8306,74,9092]`, `notice [8304,73,9089]`, `supply [8308,73,9087]`
  - C8: `arrival [8704,72,8985]`, `chase [8704,72,9093]`, `panel [8716,74,9163]`, `detour [8708,72,9004]`
  - C9: `arrival [9088,72,8985]`, `panel [9100,74,9163]`, `clue [9098,73,9160]`, `side [9106,73,9159]`
  - C10: `arrival [8320,72,9369]`, `entry [8306,73,9475]`, `clue [8306,74,9480]`, `knock [8299,73,9484]`

---

## 3. Автоматизация релиза

Добавлен единый скрипт `tools\release_whiteout_session03.ps1`:
- проверяет ветку, статус git и версии Whiteout/Echo;
- прогоняет все **13 модульных тестов JDK 21** (включая `LoopPolicyTest`);
- вызывает `tools\build_whiteout_and_echo.ps1`;
- создаёт проверяемую резервную копию текущих JAR в `mods_backups\<timestamp>` до удаления, устанавливает свежие JAR в Prism Launcher `1.21.1` со сверкой SHA-256 и **автоматически откатывает бэкап** при любой ошибке копирования или проверки хеша;
- собирает чистый архив для тестировщика в `release\session03-<timestamp>.zip` (без личных данных, сохранений и редакторов).

---

## 4. Точный перечень оставшихся задач для Codex (минимум лимита)

| Приоритет | Файл / система | Требуемое действие | Известные координаты | Способ проверки | Критерий готовности |
|---|---|---|---|---|---|
| **P0** | `<world>/whiteout-correspondence-anchors.properties` | Разместить физические записки циклов 2–10 в мире и привязать через `/whiteout note bind <cycle> <x> <y> <z>` (не придумывать координаты вслепую) | Ориентиры `clue`/`house`/`mill`/`cabin`/`notice`/`panel` из раздела 2 | Подойти в радиус 8 блоков в каждом цикле, нажать ПКМ и проверить `[N]` | Все 9 записок открываются ПКМ и сохраняют историю в `whiteout-correspondence.properties` |
| **P1** | Сборка и smoke-test в Minecraft | Прогнать `tools\release_whiteout_session03.ps1` (без `-SkipLoopTest`), запустить свежий мир | Все 7 якорей Session 02 уже есть в `WHITEOUT_SESSION02` | Проверка `latest.log`, целей C1, экранов записок на малом GUI Scale, срабатывания `HorrorEventExecutor` и уведомлений `[ПОБОЧНОЕ]` | Нет `EncoderException`, зависших `ArmorStand` и ошибок в логе |
| **P1** | Побочные задания (`sq_lost_dispatch`, `sq_frozen_signal`, `sq_cold_tea`) | Проверить доступность всех 7 якорей Session 02 в рабочем мире и перезапуск сервера после осмотра части объектов | `WHITEOUT_SESSION02`: `radio`, `transformer`, `phone`, `mug`, `map`, `board`, `weather` | Осмотреть `map`, перезапустить сервер, осмотреть `board` и `phone` | Квест завершается, `pflags=...` сохраняется в `whiteout-side-quests.properties` |
| **P2** | `saves/world/whiteout-session02-anchors.properties` | При необходимости скопировать проверенный файл из `WHITEOUT_SESSION02` | См. раздел 2 | Наличие файла с 7 ключами | Ключи совпадают с рабочим миром |
