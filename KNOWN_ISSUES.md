# WHITEOUT — Known Issues

- **Компас и телепортация в тестовом профиле:** в `WHITEOUT-SOLO-Key` установлен `worldedit-mod-7.3.8.jar` с настройкой по умолчанию `nav-wand-item=minecraft\:compass` (`nav-wand-distance=50`). Это источник телепортации компасом в выживании при наличии прав WorldEdit. В релиз `WorldEdit` не включать (или отключить `nav-wand-item`).
- **Невидимый лёд в метели:** ванильный `minecraft:ice` рендерится в `RenderLayer.getTranslucent()` и не попадает в `OpaqueDepth`. В `git stash` (`stash@{0}`) подготовлен кандидат-фикс (`Blocks.ICE` → `RenderLayer.getSolid()`), ожидающий визуальной проверки в игре.
- **Sodium / Iris beta:** в тестовом профиле стоят `sodium-fabric-0.8.12-beta.1+mc1.21.1.jar` и `iris-fabric-1.8.14-beta.1+mc1.21.1.jar`, а папка `shaderpacks` пуста — требуется проверка с целевым шейдерпаком.
- **Расхождение JAR между проектом и Prism:** размеры `Whiteout-3.26.0-1.21.1.jar` и `Echo-1.4.0.jar` в локальном профиле отличаются от `mods/` в репозитории.
- **Потенциальное наложение звука:** `AmbientSounds` (84 MB) и `sound-physics-remastered` могут конфликтовать с приглушением ветра и «Минутой тишины» в Whiteout.
- **Живое тестирование не выполнялось:** в этой среде не запускались `gradlew.bat` и клиент Minecraft.