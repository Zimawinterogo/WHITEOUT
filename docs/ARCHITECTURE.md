# Архитектура и сборка WHITEOUT

## Структура каталога `d:\MinecraftProject`
- `echo-addon/` — исходный код аддона `Echo` (Java 21, Fabric Loom 1.8.13).
  - Сборка: в `echo-addon/` выполнить `.\gradlew build` (при наличии `../gradle/build/release/Whiteout-3.18.1-1.21.1.jar`).
  - Исходники: `echo-addon/src/`.
- `mods/` — активные JAR-файлы модов (`Whiteout-3.26.0-1.21.1.jar` и зависимости). Вне Git.
- `config/` — конфигурации игры, модов и пользовательских катсцен (`config/whiteout/cutscenes/wo_*.json`).
- `saves/world/` — рабочий мир карты. Вне Git.
- `backups/` — независимые резервные копии мира. Вне Git.
- `resourcepacks/`, `models/`, `schematics/` — ресурсы, модели и схемы карты.

## Хранение бинарников и мира вне Git
- Рабочий мир `saves/world/` не хранится в Git из-за бинарного формата (`.mca`, `.dat`) и размера (~125 MB). Перед любыми правками мира делается копия в `backups/`.
- Базовый JAR мода `Whiteout-*.jar` и зависимости хранятся в `mods/` и `archive_mod/` (3 последние архивные версии).
