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

## Известные ограничения и открытые задачи
- Приватная музыка (`music_slot_1..7.ogg`) исключена из Git; для полного клиентского звука требуется локальный `Whiteout-3.12.9-1.21.1.jar`.
- Замечания после тестового прохождения 15.12.2026 зафиксированы в `docs/KNOWN_BUGS.md` и `ROADMAP.md`.
