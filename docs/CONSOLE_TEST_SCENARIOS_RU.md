# Консольные сценарии проверки StoryEngine

Все команды требуют права оператора. Выполнять их можно из консоли сервера,
подставив имя игрока вместо `@s`, если команда запускается не от игрока.

## 1. Обновление GUI-текстур

```text
/story menu reset
/story menu reload
```

Ожидается: клиенты получают новые PNG из JAR, включая `InteractHint`.

## 2. Проверка меню квестов

```text
/story quest list
/story quest reload
```

Затем открыть меню клавишей журнала. Проверить вкладки, иконки, счётчики,
выбор квеста и прокрутку.

## 3. Быстрый тест квеста

```text
/story quest create hint_test Тестовая подсказка
/story quest task add manual hint_test check Проверить меню и подсказку
/story quest start @s hint_test
/story quest task complete @s hint_test check
/story quest complete @s hint_test
/story quest reset @s hint_test
```

Ожидается: квест последовательно появляется в активных, выполненных и после
сброса снова становится доступен для запуска.

## 4. Проверка InteractHint в мире

```text
/setblock ~2 ~ ~ minecraft:chest
/setblock ~4 ~ ~ minecraft:crafting_table
/setblock ~6 ~ ~ minecraft:oak_door[facing=north,half=lower]
```

Подойти к объектам и проверить:

- появление `[F] Действие`;
- зелёно-циановую holographic-плашку;
- большой круглый маркер на блоке;
- усиление маркера при наведении;
- исчезновение маркера вне радиуса.

## 5. Проверка конфигурации

В меню настроек изменить цвета InteractionHint, затем повторить тест без
перезапуска клиента. Отдельно переключить `useTexture` между `true` и `false`.
