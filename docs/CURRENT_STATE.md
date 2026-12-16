# Текущее состояние проекта

Дата обновления: 2026-12-16
Ветка: `main`

## Фактическое состояние
- **Корень проекта**: `d:\MinecraftProject`
- **Основной мод**: `Whiteout 3.26.0` (исходники в `gradle/`, собранный JAR в `mods/Whiteout-3.26.0-1.21.1.jar`).
- **Аддон**: `Echo 1.4.0` (исходники в `echo-addon/`, собранный JAR в `mods/Echo-1.4.0.jar`).
- **Рабочий мир**: `saves/world/` (~125 MB, переведён из Git LFS в обычный Git; `session.lock` исключён; резервная копия в `backups/world_backup_*`).
- **Сценарий**: `WHITEOUT_story_v2.4.1.txt` (редакция 2.4.1).

## Что отслеживается в Git
- Инструкции агентов и документация (`AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, `docs/`).
- Полные исходники основного мода (`gradle/src/`, `gradle/build.gradle`, `gradle/gradlew*`, `gradle/base/Whiteout-3.4.2-1.21.1.jar`) и аддона (`echo-addon/`).
- Собранные JAR: `mods/Whiteout-3.26.0-1.21.1.jar`, `mods/Echo-1.4.0.jar`.
- Рабочий мир `saves/world/`, `config/`, `schematics/`, `models/`.
- Вне Git (`.gitignore`): `audit/`, `gradle/.gradle/`, `gradle/build/`, `gradle/logs/`, приватная музыка `music_slot_*.ogg`, сторонние моды в `mods/`, архивы миров `saves/whiteout_archive*/`, `backups/`, `releases/`, `profil_polzovatelya_chyuvaaaak.txt`.

## Приоритет до 20.12.2026 (решение владельца от 16.12)
- Только SOLO: все 10 циклов, S1/S2, карта и мелкие исправления, стабильность и полировка. DUO — после 20 декабря при отдельном решении о публичном релизе, Issue #9; существующий функционал сохраняется.
- Задачи и критерии готовности актуализированы в GitHub Issues #1–#10. Изменение плана не означает, что игровые исправления уже интегрированы.

## Известные ограничения и открытые задачи
- Приватная музыка (`music_slot_1..7.ogg`) исключена из Git; для полного клиентского звука требуется локальный `Whiteout-3.12.9-1.21.1.jar`.
- Замечания после тестового прохождения 15.12.2026 зафиксированы в `docs/KNOWN_BUGS.md` и `ROADMAP.md`.

## 2026-12-16: обход переходов между циклами
- Ветка `feature/claude-map-development`. Изменены `SignalStory.stopRoute`, добавлены `LoopPolicy` и `gradle/tests/LoopPolicyTest.java`.
- Статус: реализовано. Тест `LoopPolicy` пройден; мод целиком не собирался, в Minecraft не проверено.
- Следующий шаг: сборка, проверка в игре (SOLO и DUO), затем обход границ карты.
