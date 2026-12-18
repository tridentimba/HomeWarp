HomeWarp для Paper 1.21.x (Java 21)

СБОРКА В IntelliJ IDEA:
1. File -> Open -> выбрать папку HomeWarp (откроется как Gradle-проект).
2. Подождать, пока загрузятся зависимости.
3. Справа вкладка Gradle -> Tasks -> build -> build (двойной клик).
4. Готовый файл: build/libs/HomeWarp-1.0.0.jar -> положить в plugins/ и перезапустить сервер.

Если у вас другая версия Paper, поменяйте цифры в build.gradle.kts (paper-api:1.21.4-R0.1-SNAPSHOT)
и api-version в plugin.yml.

ЛИМИТЫ: настраиваются в config.yml (home-limits). Группа определяется правом group.<имя>
(LuckPerms). Перезагрузка настроек: /homewarp reload

СБОРКА ЧЕРЕЗ GITHUB (без установки Java):
1. Распаковать архив.
2. Создать репозиторий на github.com, залить туда ВСЕ файлы проекта, включая папку .github.
   Если .github не загрузилась: Add file -> Create new file, в имени ввести
   .github/workflows/build.yml и вставить содержимое файла.
3. Вкладка Actions -> дождаться зелёной галочки -> открыть запуск -> внизу Artifacts -> HomeWarp (скачается zip с jar).
