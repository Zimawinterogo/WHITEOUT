# WHITEOUT — Новые интерактивные объекты (ветка `feature/interactive-story-blocks`, Whiteout `3.28.0`)

## 1. Статус выполнения

Выполнено в репозитории `D:\WHITEOUT-frosted-ui` (ветка `feature/interactive-story-blocks` от `fix/session01-stability` `1ca7b5d`):
- Созданы Java-классы блоков и публичный API (`dev.whiteout.power.*`).
- Зарегистрированы все 4 блока и их предметы в `PowerDevices.java`, добавлены в творческие вкладки.
- Зарегистрирован `RenderLayer.getCutout()` для всех 4 блоков в `PowerClient.java`.
- Поднята версия мода до **`3.28.0`** (`gradle/build.gradle`, `gradle/src/main/resources/fabric.mod.json`, путь по умолчанию в `echo-addon/build.gradle`).
- Добавлена полная русская и английская локализация (`ru_ru.json`, `en_us.json`).
- Подготовлен автономный Python-генератор `tools/generate_interactive_props.py` (только stdlib), создающий все PNG-текстуры, 3D-модели Blockbench JSON, blockstates, item models и loot tables.

**Не выполнено автоматически** (из-за временной ошибки вызова локальной консоли в сессии):
- запуск `python tools\generate_interactive_props.py`;
- сборка `tools\build_whiteout_and_echo.ps1`;
- бэкап и установка JAR в Prism Launcher профиль **`1.21.1`** (профиля `1.21.11` не существует; проверен `mmc-pack.json` → MC `1.21.1`, Fabric Loader `0.20.1`);
- `git commit`.

В основной мир ничего не импортировано и геометрия мира не менялась.

---

## 2. Registry ID и состояния

| Объект | Registry ID | Класс | Состояния / свойства | Свет |
|---|---|---|---|---|
| Радиоприёмник | `whiteout:radio_receiver` | `dev.whiteout.power.RadioReceiverBlock` | `facing` (`north`/`east`/`south`/`west`), `state` (`off`, `on`, `signal`, `interference`) | `0 / 2 / 4 / 3` |
| Электрический трансформатор | `whiteout:electrical_transformer` | `dev.whiteout.power.ElectricalTransformerBlock` | `facing` (`north`/`east`/`south`/`west`), `state` (`deenergized`, `energized`, `faulty`) | `0 / 3 / 5` |
| Настенная карта леса | `whiteout:forest_wall_map` | `dev.whiteout.power.ForestWallMapBlock` | `facing` (`north`/`east`/`south`/`west`), `route` (`none`, `route_1`, `route_2`, `route_3`, `all`) | `0` |
| Кружка с паром | `whiteout:steaming_mug` | `dev.whiteout.power.SteamingMugBlock` | `facing` (`north`/`east`/`south`/`west`), `steaming` (`true` / `false`) | `0` |

Состояния сохраняются автоматически средствами Minecraft `BlockState` (после перезапуска мира остаются на месте).

### Получение в игре
- Творческая вкладка **«Сюжетные предметы»** (`itemGroup.whiteout.story_props`): все 4 предмета.
- Творческая вкладка **«Электрика»** (`itemGroup.whiteout.power_objects`): дополнительно добавлены `whiteout:electrical_transformer` и `whiteout:radio_receiver`.
- Команды:
  - `/give @p whiteout:radio_receiver`
  - `/give @p whiteout:electrical_transformer`
  - `/give @p whiteout:forest_wall_map`
  - `/give @p whiteout:steaming_mug`

---

## 3. Программный API для Codex (`dev.whiteout.power.InteractivePropsApi`)

### Управление состояниями
```java
InteractivePropsApi.setRadioState(world, pos, RadioReceiverBlock.RadioState.SIGNAL);
RadioReceiverBlock.RadioState rs = InteractivePropsApi.getRadioState(world, pos);

InteractivePropsApi.setTransformerState(world, pos, ElectricalTransformerBlock.TransformerState.ENERGIZED);
ElectricalTransformerBlock.TransformerState ts = InteractivePropsApi.getTransformerState(world, pos);

InteractivePropsApi.setMapRoute(world, pos, ForestWallMapBlock.MapRoute.ROUTE_2);
ForestWallMapBlock.MapRoute route = InteractivePropsApi.getMapRoute(world, pos);

InteractivePropsApi.setMugSteaming(world, pos, true);
Boolean steaming = InteractivePropsApi.isMugSteaming(world, pos);
```

### Подключение сюжетных обработчиков взаимодействия
Обработчики вызываются на серверном потоке **до** стандартного переключения состояния.
Если обработчик возвращает `true`, стандартное переключение отменяется (полный контроль у Codex).

```java
InteractivePropsApi.onRadioInteract((world, pos, state, player) -> {
    // Например: проверить питание или запустить сюжетный диалог
    return false; // false = разрешить стандартное переключение состояния
});

InteractivePropsApi.onTransformerInteract((world, pos, state, player) -> false);
InteractivePropsApi.onMapInteract((world, pos, state, player) -> false);
InteractivePropsApi.onMugInteract((world, pos, state, player) -> false);
```

Для сброса при перезагрузке/тестах доступен `InteractivePropsApi.clearListeners()`.

---

## 4. Изменённые и новые файлы

**Новые:**
- `gradle/src/main/java/dev/whiteout/power/InteractivePropsApi.java`
- `gradle/src/main/java/dev/whiteout/power/RadioReceiverBlock.java`
- `gradle/src/main/java/dev/whiteout/power/ElectricalTransformerBlock.java`
- `gradle/src/main/java/dev/whiteout/power/ForestWallMapBlock.java`
- `gradle/src/main/java/dev/whiteout/power/SteamingMugBlock.java`
- `tools/generate_interactive_props.py`
- `docs/handoff/interactive_story_props.md`

**Изменённые:**
- `gradle/src/main/java/dev/whiteout/power/PowerDevices.java`
- `gradle/src/main/java/dev/whiteout/power/PowerClient.java`
- `gradle/build.gradle` (`3.27.2` → `3.28.0`)
- `gradle/src/main/resources/fabric.mod.json` (`3.27.2` → `3.28.0`)
- `echo-addon/build.gradle` (путь по умолчанию на `Whiteout-3.28.0-1.21.1.jar`)
- `gradle/src/main/resources/assets/whiteout/lang/ru_ru.json`
- `gradle/src/main/resources/assets/whiteout/lang/en_us.json`

---

## 5. Команды для генерации ассетов, сборки, установки и коммита

Запусти в PowerShell из `D:\WHITEOUT-frosted-ui`:

```powershell
# 1. Сгенерировать все PNG-текстуры, 3D-модели, blockstates и loot tables
python tools\generate_interactive_props.py

# 2. Собрать Whiteout 3.28.0 и Echo 1.4.2 (с тестами)
powershell -ExecutionPolicy Bypass -File tools\build_whiteout_and_echo.ps1

# 3. Сделать бэкап и установить в Prism Launcher 1.21.1
$mods = "F:\Users\jabac\AppData\Roaming\PrismLauncher\instances\1.21.1\minecraft\mods"
$bak  = "F:\Users\jabac\AppData\Roaming\PrismLauncher\instances\1.21.1\minecraft\mods_backups\$(Get-Date -Format 'yyyyMMdd-HHmmss')"
New-Item -ItemType Directory -Force -Path $bak | Out-Null
Get-ChildItem $mods -Filter "Whiteout-*.jar" | Copy-Item -Destination $bak
Get-ChildItem $mods -Filter "Echo-*.jar" | Copy-Item -Destination $bak
Get-ChildItem $mods -Filter "Whiteout-*.jar" | Remove-Item -Force
Get-ChildItem $mods -Filter "Echo-*.jar" | Remove-Item -Force
Copy-Item "gradle\build\release\Whiteout-3.28.0-1.21.1.jar" -Destination $mods
Copy-Item "echo-addon\build\libs\Echo-1.4.2.jar" -Destination $mods

# 4. Проверка SHA-256 и коммит
Get-FileHash "$mods\Whiteout-3.28.0-1.21.1.jar","$mods\Echo-1.4.2.jar" -Algorithm SHA256
git status -s
git add gradle/src/main/java/dev/whiteout/power/ gradle/src/main/resources/ gradle/build.gradle echo-addon/build.gradle tools/generate_interactive_props.py docs/handoff/interactive_story_props.md
git commit -m "feat(props): add radio receiver, transformer, forest wall map, and steaming mug"
```
