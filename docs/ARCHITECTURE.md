# Архитектура и сборка WHITEOUT

## Структура каталога `d:\MinecraftProject`
- `gradle/` — **исходный код основного мода Whiteout 3.26.0** (`version = '3.26.0'`, `group = 'dev.whiteout'`, `archivesName = 'whiteout-power'`), Gradle Wrapper (`gradlew`, `gradlew.bat`), скрипты сборки, тесты (`tests/`), инструменты (`tools/`) и базовая зависимость `gradle/base/Whiteout-3.4.2-1.21.1.jar`.
- `echo-addon/` — исходный код аддона `Echo` (версия `1.4.0`, Java 21, Fabric Loom 1.8.13). Ссылается на `../mods/Whiteout-3.26.0-1.21.1.jar`.
- `mods/` — в Git хранятся `Whiteout-3.26.0-1.21.1.jar` и `Echo-1.4.0.jar`. Сторонние моды-зависимости перечислены в [`BUILD_AND_RUN.md`](BUILD_AND_RUN.md) и не дублируются в Git.
- `config/` — конфигурации игры, модов и пользовательских катсцен (`config/whiteout/cutscenes/wo_*.json`).
- `saves/world/` — рабочий мир карты (включая датапаки `saves/world/datapacks/` и `resources.zip`). Хранится в **обычном Git** (без LFS) для совместимости с облачными AI-агентами.
- `backups/` — независимые резервные копии мира (вне Git).
- `models/`, `schematics/` — модели и схемы карты.

Подробная инструкция по сборке и запуску: [`docs/BUILD_AND_RUN.md`](BUILD_AND_RUN.md).
