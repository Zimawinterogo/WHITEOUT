# Echo: сборка против свежего Whiteout (#10, #6)

База main f2b6207. echo-addon/build.gradle ранее ссылался на установленный mods/Whiteout-3.26.0-1.21.1.jar даже после новой сборки главного мода. Теперь по умолчанию используется полный JAR из gradle/build/release; параметр -PwhiteoutJar позволяет выбрать другой полный кандидат. verifyWhiteoutJar до compileJava проверяет наличие файла, mod id whiteout и SignalStory.class, выводит путь и версию. Установленные JAR не меняются.

Команды из корня отдельного клона (PowerShell):

```powershell
Push-Location gradle
.\gradlew.bat build
Pop-Location
$jar = (Resolve-Path 'gradle/build/release/Whiteout-3.26.0-1.21.1.jar').Path
.\gradle\gradlew.bat -p echo-addon "-PwhiteoutJar=$jar" build
```

При изменении версии обновить путь или явно передать нужный кандидат. Для независимой сборки Echo можно указать установленный полный JAR явно, если это сознательный выбор. Не считать наличие файла доказательством его свежести: использовать чистую сборочную копию и QA SHA-256. Проверено сопоставлением Gradle и metadata; Gradle не установлен в текущей среде, сборка не выполнялась. Требуется локальный тест с отсутствующим файлом, overlay, корректным полным JAR и изменённым путём; затем совместный запуск. Не закрывает #10/#6.
