# По следу сигнала · 18.12.2026

Выбрать «ИГРАТЬ | Whiteout — По следу сигнала», папка saves/WHITEOUT_SIGNAL_18. Начало в выживании у дома. Запускать с парой Whiteout 3.26.0 и Echo 1.4.0 из releases/SOLO-Signal-18. Номера версий сохранены. Старые карты не включают цепочки investigation, но камера и следы рассчитаны на новую планировку.

## Что искать

Для осмотра использовать ПКМ. Вдали компас даёт район поиска, в радиусе 24 блоков остаётся описание. Задачи обязательны для выхода. У забора сохранился сюжетный провод. Событие возвращения привязано к приближению к дому. Журнал на J поддерживает колесо мыши. Голос по умолчанию выключен, кнопка в журнале включает системный синтез речи.

| Цикл | Что связывает события |
|---|---|
| 1 | Медная метка под окном и следы от крыльца до выхода |
| 2 | Стук у забора, вызов на проходной, обрывок нити в кирпичном корпусе |
| 3 | Повтор голоса и кабель лесопилки |
| 4 | Сравнение каналов и маршрут смены |
| 5 | Основание вышки, схема, прожектор поста |
| 6 | Рукав в окне, нить и щиток за домом |
| 7 | Книга на кафедре, схема створок и проверка линии |
| 8 | Красный огонь, станция и запись проходов |
| 9 | Вход внутрь станции, отпечаток и отключение передачи |
| 10 | Фиксатор и стекло у конца тропы, стук и выбор двери без автомобиля |

Прежняя выдача из тайников активна только в C2 и C3. Дополнительные маршруты дают еду один раз игроку за цикл. В C2 и C5 искать от угля к камню у дома, в C4 и C7 от лесничества к вышке, в C8 и C9 от кафедры станции к кирпичному корпусу. Пропуск не блокирует развязку.

## Карта и проверка

Основа — резервная копия последнего сохранения автора backups/return-story18. Сохранены исходные миры, база рельефа, дороги и постройки первого участка. Особые объекты других циклов перенесены в общий шаблон. Локальные отличия всех остальных участков в новую копию автоматически не переносились. В новой копии очищено тестовое снаряжение. Для повторной генерации из корня проекта с Python и NBT выполнить в новый каталог

    uv run --offline --with NBT python docs/handoff/signal-world.py D:/MinecraftProject/backups/return-story18 NEW_RELEASE/saves/WHITEOUT_SIGNAL_18

Затронуты region, level.dat, playerdata и данные grid-networks, zones, forest-loop, signal-sites. Сравнены sections всех 5760 чанков десяти участков. Содержимое контейнеров и сущности проверкой равенства не охвачены. Добавлены 60 внутренних зон укрытия. Диапазон выхода Y 32–159. Маршрут следов рассчитан по 136 точкам. Автоматически проверены 570 светильников. SHA-256 дерева файлов без session.lock одинаков в обеих установках и релизе — 6301e5d2be0346e814d6f6f2be1daaa0ff6ccac30838d856a447e940ad1bcbb6.

Gradle check, assembleWhiteout, сборка Echo и проверка обоих каталогов mods прошли. Отдельный SignalRouteTest проверил четыре сочетания решений DUO и два SOLO. InvestigationTest проверил порядок, пропуск и восстановление 22 этапов.

Minecraft запускался на отдельной копии с сокращённым набором модов и нулевой громкостью. В первом прогоне взят термос, C1 ускорен до этапа следов. Проверены ранняя блокировка, переходы пешком через девять границ, все флаги investigation, рычаги C7, вход на станцию, S1 до титров и полный сброс. Между объектами использованы телепортации, восстановление здоровья и программный выбор ответов. После правок камеры и очереди реплик отдельный прогон с установкой циклов подтвердил одну картофелину за два осмотра C2, видимость рукава C6, появление Echo позади в C8 и движение в обход, S2 до титров и запись мира в списке Prism. Журналы в audit/signalQA/through-s1.log и out.log.

Открыто полное прохождение без команд со всеми модами, двумя игроками и проверкой личных журналов, баланс еды и холода, остальные награды, крыши зон, весь след пешком, видимость красного огня, плавность анимаций и навигация на длинной погоне. При принудительной смене цикла возможна старая реплика. Слышимость и длительность системной речи не оценены. Есть предупреждения ресурсов urban_decor в тестовой конфигурации.

## Изменённые файлы репозитория

- docs/CURRENT_STATE.md
- docs/handoff/SIGNAL_18.md
- docs/handoff/signal-world.py
- echo-addon/src/main/java/dev/whiteout/echo/EchoModel.java
- echo-addon/src/main/java/dev/whiteout/echo/Encounter.java
- gradle/build.gradle
- gradle/src/main/java/dev/whiteout/power/backpack/BackpackScreen.java
- gradle/src/main/java/dev/whiteout/power/Investigation.java
- gradle/src/main/java/dev/whiteout/power/LakeStory.java
- gradle/src/main/java/dev/whiteout/power/LakeStoryClient.java
- gradle/src/main/java/dev/whiteout/power/LastLight.java
- gradle/src/main/java/dev/whiteout/power/mixin/CameraOnlyMixin.java
- gradle/src/main/java/dev/whiteout/power/NarrativeHistoryScreen.java
- gradle/src/main/java/dev/whiteout/power/SignalDirector.java
- gradle/src/main/java/dev/whiteout/power/SignalScript.java
- gradle/src/main/java/dev/whiteout/power/SignalStory.java
- gradle/src/main/java/dev/whiteout/power/StoryDialogueHud.java
- gradle/src/main/java/dev/whiteout/power/StoryVoice.java
- gradle/src/main/java/dev/whiteout/power/TrailCompass.java
- gradle/src/main/resources/whiteout-visual.mixins.json
- gradle/tests/InvestigationTest.java
