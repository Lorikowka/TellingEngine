import kotlin.random.Random
import com.storyengine.api.StoryApi
import net.minecraft.world.level.block.Block
import ru.hollowhorizon.hollowengine.common.scripting.players
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.execute
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.next

val main_color = "36612f"
val thought_color = "999999"
val anomaly_color = "8b2626"
val system_color = "b8860b"

val players by server.players

// ================= НАТИВНЫЕ РЕПЛИКИ STORY ENGINE (NARRATIVE HUD) =================

// Обычная реплика Орена
fun IContextBuilder.OrenSay(text: String) {
    execute { "story tell @a \"Орен\" oren color $main_color {\"text\":\"$text\"}" }
}

// Мысли Орена (включает встроенный режим thought — фиолетовый оттенок иконки + курсив)
fun IContextBuilder.OrenThought(text: String) {
    execute { "story tell @a \"Орен\" oren thought color $thought_color {\"text\":\"$text\",\"italic\":true}" }
}

// Реплика коллеги в офисе
fun IContextBuilder.rabOne(text: String) {
    execute { "story tell @a \"Работник\" what color $main_color {\"text\":\"$text\"}" }
}

// Утечка чужого голоса из другой камеры (режим whisper — добавляет "(шепотом)", без иконки)
fun IContextBuilder.VoiceLeak(text: String) {
    execute { "story tell @a \"???\" what whisper color $system_color {\"text\":\"$text\",\"italic\":true}" }
}

// Голос из динамика в Аттестационной (без иконки)
fun IContextBuilder.SystemSpeaker(text: String) {
    execute { "story tell @a \"Громкоговоритель\" what color $anomaly_color {\"text\":\"$text\"}" }
}

// Голос Сущности-Матери
fun IContextBuilder.MotherEntitySay(text: String) {
    execute { "story tell @a \"МАТЬ\" mother_entity color $anomaly_color {\"text\":\"$text\",\"bold\":true}" }
}

// ================= КВЕСТЫ STORY ENGINE (прямой API, без команд) =================
// StoryApi работает с QuestManager напрямую, минуя /story quest. Он идемпотентен:
// повторный запуск сюжета не дублирует задачи и не сыпет в лог
// "execution failed!" (HollowEngine пишет его, когда команда вернула 0).
// Узел next { } — side-effect; в нём можно выполнить любой код (execute{} ждёт строку команды).

// Создать/обновить квест, сбросить прогресс и запустить его у всех игроков
fun IContextBuilder.StartStoryQuest(questId: String, title: String, description: String) {
    next { StoryApi.ensureQuest(questId, title, description) }
    next { StoryApi.resetQuestAll(questId) }
    next { StoryApi.startQuestAll(questId) }
}

// Изменить описание активного квеста на лету
fun IContextBuilder.EditQuestDescription(questId: String, description: String) {
    next { StoryApi.editQuestDescription(questId, description) }
}

// Добавить ручную подзадачу (MANUAL). Дефолтные задачи шаблона (example_task /
// location_task) вычищает сам API — и только когда уже есть настоящая задача,
// чтобы квест не остался без задач и трекер мгновенно его не закрыл.
fun IContextBuilder.AddManualTask(questId: String, taskId: String, taskTitle: String) {
    next { StoryApi.addManualTask(questId, taskId, taskTitle) }
}

// Добавить подзадачу на точку (LOCATION) — сама выполнится при подходе игрока!
fun IContextBuilder.AddLocationTask(
    questId: String,
    taskId: String,
    x: Int,
    y: Int,
    z: Int,
    radius: Int,
    taskTitle: String,
    dim: String = "minecraft:overworld"
) {
    next {
        StoryApi.addLocationTask(
            questId, taskId, dim,
            x.toDouble(), y.toDouble(), z.toDouble(), radius.toDouble(), taskTitle
        )
    }
}

// Завершить конкретную подзадачу у игроков
fun IContextBuilder.CompleteTask(questId: String, taskId: String) {
    next { StoryApi.completeTaskAll(questId, taskId) }
}

// Принудительно завершить или провалить весь квест
fun IContextBuilder.CompleteQuest(questId: String) {
    next { StoryApi.completeQuestAll(questId) }
}

fun IContextBuilder.FailQuest(questId: String) {
    next { StoryApi.failQuestAll(questId) }
}

// ================= НАТИВНЫЕ ДИАЛОГИ STORY ENGINE (/story dialogue) =================

fun IContextBuilder.StartDialogue(dialogueId: String, nodeId: String = "") {
    val cmd = if (nodeId.isEmpty()) {
        "story dialogue start @p $dialogueId"
    } else {
        "story dialogue start @p $dialogueId $nodeId"
    }
    execute { cmd }
}

// ================= ФУНКЦИИ МИРА И УСЛОВИЙ =================

fun IContextBuilder.SetBlock(x: Int, y: Int, z: Int, block: String) {
    val id = if (":" in block) block else "minecraft:$block"
    execute { "fill $x $y $z $x $y $z $id" }
}

fun IContextBuilder.FillBlocks(x1: Int, y1: Int, z1: Int, x2: Int, y2: Int, z2: Int, block: String) {
    val id = if (":" in block) block else "minecraft:$block"
    execute { "fill $x1 $y1 $z1 $x2 $y2 $z2 $id" }
}

// Подписать бочку-приёмник: ставим стеновой знак на её восточной грани (лицом к игроку).
// Важно: waitStorage сопоставляет предмет ТОЛЬКО по Item (без NBT), так что имена
// и описания документов на проверку не влияют. CustomName у самой бочки не годится —
// бочки используют ChestRenderer, он не выводит имя, поэтому подпись делаем знаком.
fun IContextBuilder.LabelStorage(x: Int, y: Int, z: Int, label: String) {
    execute { "setblock ${x + 1} $y $z minecraft:oak_wall_sign[facing=east]{Text1:'{\"text\":\"$label\"}',Text2:'{\"text\":\"\"}',Text3:'{\"text\":\"\"}',Text4:'{\"text\":\"\"}'}" }
}

// Выдать именованный документ с подсказкой, куда его нести
fun IContextBuilder.GiveDocument(item: String, name: String, hint: String) {
    execute { "give @a minecraft:$item{display:{Name:'{\"text\":\"$name\"}',Lore:['{\"text\":\"$hint\"}']}} 1" }
}

// Книга и перо (неподписанная) с уже вписанным содержимым.
// name — display-имя (по нему проверяет consumeNamedItem). Каждый аргумент pages — текст одной
// страницы; переносы строк в страницах не использовать (ломают команду), лучше — по строке на страницу.
// ВАЖНО: страницы writable_book хранятся как ОБЫЧНЫЙ текст (не JSON), поэтому в отличие от
// GiveBook сюда НЕ оборачиваем в {"text":...} — иначе игрок увидит сырой JSON.
fun IContextBuilder.GiveBookAndQuill(name: String, vararg pages: String) {
    val pg = pages.joinToString(",") { "'" + it + "'" }
    execute { "give @a minecraft:writable_book{pages:[" + pg + "],display:{Name:'{\"text\":\"" + name + "\"}'}} 1" }
}

// Готовая подписанная книга: заголовок, автор и текст — сразу при выдаче (аналог «завершённой» книги).
// name — display-имя (по нему проверяет consumeNamedItem); title/author — метаданные внутри книги.
// Каждый аргумент pages — текст одной страницы (без переносов строк).
fun IContextBuilder.GiveBook(name: String, title: String, author: String, vararg pages: String) {
    val pg = pages.joinToString(",") { "'{\"text\":\"" + it + "\"}'" }
    execute { "give @a minecraft:written_book{title:\"" + title + "\",author:\"" + author + "\",generation:0,pages:[" + pg + "],display:{Name:'{\"text\":\"" + name + "\"}'}} 1" }
}

// ---- Книги со СЛУЧАЙНЫМ содержимым страниц ----
// Рандом считается В МОМЕНТ ВЫДАЧИ (внутри execute, когда история доходит до узла),
// поэтому при каждом новом проходе сюжета книга получит новый набор страниц.
// display-имя (name) остаётся фиксированным — проверка consumeNamedItem от рандома не зависит.
// Строки-страницы — без переносов, title — короткий (≤16 символов).

// Случайная рассадка: pageCount РАЗНЫХ страниц из пула, в случайном порядке (без повторов).
fun IContextBuilder.GiveBookShuffled(name: String, title: String, author: String, pageCount: Int, vararg pool: String) {
    execute {
        val pages = pool.toList().shuffled().take(pageCount)
        val pg = pages.joinToString(",") { "'{\"text\":\"" + it + "\"}'" }
        "give @a minecraft:written_book{title:\"" + title + "\",author:\"" + author + "\",generation:0,pages:[$pg],display:{Name:'{\"text\":\"" + name + "\"}'}} 1"
    }
}

// Каждая из pageCount страниц тянет случайный текст из пула (повторы возможны).
fun IContextBuilder.GiveBookRandomPages(name: String, title: String, author: String, pageCount: Int, vararg pool: String) {
    execute {
        val src = if (pool.isEmpty()) arrayOf(name) else pool
        val pages = List(pageCount) { src[Random.nextInt(src.size)] }
        val pg = pages.joinToString(",") { "'{\"text\":\"" + it + "\"}'" }
        "give @a minecraft:written_book{title:\"" + title + "\",author:\"" + author + "\",generation:0,pages:[$pg],display:{Name:'{\"text\":\"" + name + "\"}'}} 1"
    }
}

// Книга и перо (writable_book) со СЛУЧАЙНЫМИ страницами из пула (без повторов).
// Страницы writable_book — обычный текст (не JSON), как и в GiveBookAndQuill.
// title/author нет — книга неподписанная. Рандом — в момент выдачи, при каждом проходе.
fun IContextBuilder.GiveBookAndQuillShuffled(name: String, pageCount: Int, vararg pool: String) {
    execute {
        val pages = pool.toList().shuffled().take(pageCount)
        val pg = pages.joinToString(",") { "'" + it + "'" }
        "give @a minecraft:writable_book{pages:[$pg],display:{Name:'{\"text\":\"" + name + "\"}'}} 1"
    }
}

fun IContextBuilder.playersOn(block: Block): Boolean =
    players.invoke().any { player ->
        player.level.getBlockState(player.blockPosition().below()).`is`(block)
    }
