# Сборка и запуск WHITEOUT из чистого клона

## Требования
- **Java**: JDK 21
- **Minecraft**: 1.21.1, **Fabric Loader**: 0.18.4
- **Память**: минимум 2 GB для Gradle (`-Xmx2G` в `gradle/gradle.properties`)

## 1. Сборка основного мода (`Whiteout 3.26.0`)
Исходники основного мода находятся в `gradle/` (включая Gradle Wrapper и базовую зависимость `gradle/base/Whiteout-3.4.2-1.21.1.jar`).

```powershell
cd gradle
.\gradlew.bat build
```
> Семь музыкальных OGG не отслеживаются как отдельные исходные файлы. Они уже присутствуют в JAR `mods/Whiteout-3.26.0-1.21.1.jar`; `preparePrivateSoundtrack` автоматически извлекает отсутствующие записи из существующего полного JAR при сборке. Можно явно указать другой локальный источник параметром `-PwhiteoutMusicSource="<полный путь к JAR>"`. Не публиковать новые сборки с музыкой без необходимых прав.

## 2. Сборка аддона Echo (`Echo 1.4.0`)
Исходники аддона находятся в `echo-addon/`. Из корня репозитория после сборки основного мода:

```powershell
$jar = (Resolve-Path 'gradle/build/release/Whiteout-3.26.0-1.21.1.jar').Path
.\gradle\gradlew.bat -p echo-addon "-PwhiteoutJar=$jar" build
```

Для кандидата SOLO используйте `docs/handoff/build-solo.ps1` из чистой сборочной копии. Он не устанавливает JAR и не заменяет мир.

## 3. Зависимости для запуска карты
В репозитории уже включены:
- `mods/Whiteout-3.26.0-1.21.1.jar`
- `mods/Echo-1.4.0.jar`

Остальные моды-зависимости (не включённые в репозиторий) устанавливаются в `mods/` вручную с Modrinth / CurseForge:
- **Fabric API**: `0.116.17+1.21.1`
- **EasyNPC**: `7.13.0` (`easy_npc-fabric-1.21.1-7.13.0.jar`, `easy_npc_bundle-fabric-1.21.1-7.13.0.jar`, `easy_npc_config_ui-fabric-1.21.1-7.13.0.jar`)
- **GeckoLib**: `4.9.3` (`geckolib-fabric-1.21.1-4.9.3.jar`)
- **Cloth Config**: `15.0.140` (`cloth-config-15.0.140-fabric.jar`)
- **Architectury**: `13.0.11` (`architectury-13.0.11-fabric.jar`)
- **Sodium / Iris** (опционально для шейдеров BSL): `sodium-fabric-0.8.12-beta.1+mc1.21.1.jar`, `iris-fabric-1.8.14-beta.1+mc1.21.1.jar`
- **Прочие моды окружения/оптимизации** (при необходимости полного совпадения с тестовым клиентом): `AmbientSounds 6.3.9`, `CreativeCore 2.13.48`, `Decocraft 3.0.8`, `Axiom 6.1.3`, `Chipped 4.0.2`, `Chisels & Bits 21.1.33`, `WorldEdit 7.3.8`, `Emotecraft 2.4.12`, `Simple Voice Chat 2.6.24`, `Sound Physics Remastered 1.5.1`, `FerriteCore 7.0.3`, `ModernFix 5.25.1`.

## 4. Запуск мира
- Активный мир находится в `saves/world/` (хранится в обычном Git без LFS).
- Конфигурации модов и катсцен (`config/whiteout/cutscenes/wo_*.json`) находятся в `config/`.
- При тестовом запуске выставляйте `soundCategory_master:0.0` в `options.txt`.
