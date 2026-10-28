# Сообщения из `.se.kts` в игровой чат

`val` и `var` — обычные переменные Kotlin. Чтобы вывести значение игроку в чат Minecraft, вызови `chat(context, text)` внутри шага `action`:

```kotlin
scene("welcome") {
    it.action { context ->
        val name = "Лорик"
        val greeting = "Привет, $name!"
        context.state().set("greeting", greeting)
        chat(context, greeting)
    }
}
```

`println(greeting)` пишет в консоль/лог. `chat(context, greeting)` посылает системное сообщение только игроку, который запустил сцену. Возвращаемое значение `Boolean` показывает, было ли сообщение отправлено; если игрок вышел из мира, оно равно `false`.

Для обычного шага есть короткая форма:

```kotlin
scene("welcome") {
    it.chat("Привет!")
    it.set("name", "Лорик")
    it.chat { context -> "Как дела, ${context.state().getString("name", "игрок")}?" }
}
```

`chat` работает в сценах с игроком-владельцем, например после `/story scene start welcome`. Для сцены без владельца вызов сообщает об ошибке. Состояние `context.state()` пока не сохраняется между отдельными запусками сцены.
