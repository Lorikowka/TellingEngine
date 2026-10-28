# Kotlin API TellingEngine

Сейчас готов первый слой API, который не зависит от HollowEngine. Для Kotlin host предусмотрен фасад `TellingDsl`: он будет подключён через default imports, поэтому явный импорт API не потребуется.

```kotlin
scene("intro") {
    it.set("chapter", 1)
    it.choice("first_answer") {
        it.title("Что ты ответишь?")
        it.option("help", "Помочь") { branch ->
            branch.set("route", "help")
        }
        it.option("leave", "Уйти") { branch ->
            branch.set("route", "leave")
        }
    }
}
```

То есть сценарий сможет обращаться к `scene`, `SceneBuilder`, условиям и другим разрешённым элементам API напрямую. Будут импортироваться только классы TellingEngine из allow-list, а не произвольные библиотеки из папки `mods`.

Список контролируется централизованно в `TellingScriptDefaults`, поэтому добавление нового публичного API будет явным изменением allow-list.

`SceneRuntime` остаётся серверным источником истины: Kotlin только описывает сцену, а выбор игрока проходит через серверную проверку.

Важно: произвольный Kotlin-код на JVM нельзя надёжно ограничить обычным `SecurityManager`. Поэтому исполнитель `.se.kts` не подключается автоматически до появления allow-list API и явной политики загрузки. Следующий этап — добавить ограниченный script host, диагностику ошибок и загрузку сцен из `config/telling_engine/scripts/`.
