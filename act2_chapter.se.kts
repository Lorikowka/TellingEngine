@file:Import("main.se.kts")

import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.Vec3
import ru.hollowhorizon.hollowengine.common.entities.NPCEntity
import ru.hollowhorizon.hollowengine.common.npcs.Attributes
import ru.hollowhorizon.hollowengine.common.npcs.HitboxMode
import ru.hollowhorizon.hollowengine.common.npcs.NpcIcon
import ru.hollowhorizon.hollowengine.common.scripting.color
import ru.hollowhorizon.hollowengine.common.scripting.italic
import ru.hollowhorizon.hollowengine.common.scripting.item
import ru.hollowhorizon.hollowengine.common.scripting.players
import ru.hollowhorizon.hollowengine.common.scripting.skin
import ru.hollowhorizon.hollowengine.common.scripting.story.saveable
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.Else
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.If
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.While
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.await
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.execute
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.fadeInOut
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.fadeOut
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.playSound
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.base.wait
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.camera.shake
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.particles.effekseer
import ru.hollowhorizon.hollowengine.common.scripting.story.nodes.util.PostEffect

// ================= СОХРАНЯЕМЫЕ ПЕРЕМЕННЫЕ АКТА 2 =================
var treeWatered by saveable { false }
var treeStage by saveable { 0 }
var sabotagedTest by saveable { false }

// ================= NPC И ОБЪЕКТЫ АКТА 2 =================

val wateringCanNpc by NPCEntity.creating {
    name = "Зелёная лейка"
    model = "hollowengine:models/entity/player_model.gltf"
    world = "minecraft:overworld"
    pos = pos(0.5, 56.0, 38.5)
    size = 0.5f to 0.5f
    showName = true
}

val saplingNpc by NPCEntity.creating {
    name = "Бледный саженец"
    model = "hollowengine:models/entity/player_model.gltf"
    world = "minecraft:overworld"
    pos = pos(12.5, 56.0, 42.5)
    size = 0.5f to 0.8f
    showName = true
}

val examTerminal by NPCEntity.creating {
    name = "Терминал аттестации"
    model = "hollowengine:models/entity/player_model.gltf"
    world = "minecraft:overworld"
    pos = pos(0.5, 56.0, 65.5)
    size = 0.8f to 1.5f
    showName = true
}

val motherEntity by NPCEntity.creating {
    name = "Мать"
    model = "hollowengine:models/entity/player_model.gltf"
    world = "minecraft:overworld"
    pos = pos(0.0, -100.0, 0.0)
    size = 0.7f to 2.5f
    showName = false
    attributes = Attributes(
        "minecraft:generic.max_health" to 100f,
        "minecraft:generic.movement_speed" to 0.38f,
    )
}

wateringCanNpc.invulnerable = true
saplingNpc.invulnerable = true
examTerminal.invulnerable = true
motherEntity.invulnerable = true
motherEntity.flying = true

// ==========================================================
// АКТ 2 — ОТКРЫВАЮЩАЯ СЦЕНА
// ==========================================================

// --- Сцена 5. Бит 1: Сбой механизма ---
players.waitPos {
    pos = pos(0.5, 56.0, 30.0)
    radius = 3.0
    world = "minecraft:overworld"
    ignoreY = true
}

VoiceLeak("...держись ближе к стене, они не видят, если не...")
OrenSay("Что за чертовщина? Что это за голос?")

AddManualTask("find_exit", "reach_door", "Добежать до двери выхода")

players.waitPos {
    pos = pos(0.5, 56.0, 37.0)
    radius = 2.5
    world = "minecraft:overworld"
    ignoreY = true
}

players.postEffect { PostEffect.GLITCH }
playSound {
    sound = "minecraft:block.beacon.deactivate"
    volume = 1.5f
    pitch = 0.6f
    pos = pos(0.5, 56.0, 39.0)
}
effekseer {
    world = "minecraft:overworld"
    path = "hc:effeks/lightning/lightning"
    pos = pos(0.5, 57.0, 39.0)
    scale(2.0f, 2.0f, 2.0f)
}

// Замуровываем дверь выхода бетоном
FillBlocks(-1, 56, 39, 1, 58, 39, "gray_concrete")

wait { 1.sec }
players.clearPostEffects()

OrenSay("Нет-нет-нет! Она же только что была здесь! Я же слышал воздух, слышал голос!..")
wait { 2.sec }
OrenThought("Стена... тёплая? И гудит, как старый системный блок. Что за чертовщина тут творится?")

// --- Сцена 5. Бит 2: Зелёная лейка ---
AddManualTask("find_exit", "inspect_can", "Осмотреть странный предмет у стены")
CompleteTask("find_exit", "reach_door")

wateringCanNpc.icon = NpcIcon.QUESTION
wateringCanNpc.waitInteract()
wateringCanNpc.despawn()

execute { "give @a minecraft:water_bucket{display:{Name:'{\"text\":\"Зелёная пластиковая лейка\",\"color\":\"green\",\"italic\":false}',Lore:['{\"text\":\"Недавно использовалась — внутри ещё осталась вода.\",\"color\":\"gray\"}','{\"text\":\"Пластиковые бока покрыты бурой ржавчиной.\",\"color\":\"dark_red\"}']}} 1" }

OrenThought("От куда здесь лейка? А? ржавчина? На пластике? Это же невозможно!")
wait { 2.sec }
OrenThought("Внутри ещё осталась вода. Удивительно, от куда она тут...")

// --- Сцена 5. Бит 3: Развилка с саженцем ---
AddManualTask("find_exit", "explore_branch", "Исследовать развилку коридоров")
CompleteTask("find_exit", "inspect_can")

saplingNpc.icon = NpcIcon.DIALOGUE

players.waitPos {
    pos = pos(4.5, 56.0, 42.0)
    radius = 5.0
    world = "minecraft:overworld"
    ignoreY = true
}

OrenThought("О там какой-то росток. Похоже на саженец. Но как он здесь оказался?..")
OrenThought("Он бледный, без солнца... Я могу полить его водой из лейки?")

// Вместо choices используем простую логику по выбору игрока или приближению
// (здесь даём выбор через стандартный интерактив саженца)
saplingNpc.waitInteract()
treeWatered = true
treeStage = 1
OrenThought("Надеюсь хотя бы немного поможет.")
SetBlock(12, 56, 42, "oak_sapling")
saplingNpc.despawn()

// ==========================================================
// СЦЕНА 6. КОРИДОР ЧУЖИХ ОБРЫВКОВ
// ==========================================================

players.waitPos {
    pos = pos(0.5, 56.0, 50.0)
    radius = 3.0
    world = "minecraft:overworld"
    ignoreY = true
}

OrenThought("Стены здесь какие-то странные. Кто вообще их делал? Они будто из чужих обрывков. И почему здесь так тихо?..")

If({ treeWatered }) {
    SetBlock(2, 58, 52, "oak_leaves")
    SetBlock(2, 57, 52, "oak_wood")
    OrenThought("Постойте... Это ветка того саженца под потолком? Так быстро выросла?")
}

wait { 2.sec }
VoiceLeak("...я же говорил, что этот ключ не от той двери...")
wait { 1.sec }

// ==========================================================
// СЦЕНА 7. «ИДЕАЛЬНЫЙ СЫН» (СЛОМ №1)
// ==========================================================

AddManualTask("find_exit", "enter_exam", "Войти в Аттестационную комнату")
CompleteTask("find_exit", "explore_branch")

players.waitPos {
    pos = pos(0.5, 56.0, 64.0)
    radius = 1.5
    world = "minecraft:overworld"
    ignoreY = true
}

// Запираем дверь сзади
SetBlock(0, 56, 60, "iron_bars")
SetBlock(0, 57, 60, "iron_bars")

playSound {
    sound = "minecraft:block.iron_door.close"
    volume = 1.2f
    pitch = 0.8f
    pos = pos(0.5, 56.0, 60.0)
}

wait { 1.sec }
SystemSpeaker("Опять опоздал. Вечно одно и то же. Садись. Мы дали тебе всё, а от тебя требуется самая малость — просто сделать всё правильно.")
wait { 2.sec }
SystemSpeaker("Докажи, что ты стараешься, закончи без единой ошибки, и дверь откроется.")

OrenSay("Мама?.. Нет, это динамик. Откуда тут её голос?!")

StartStoryQuest(
    "meet_expectations",
    "Оправдать ожидания.",
    "Голос из динамика требует пройти проверку идеально."
)
AddManualTask("meet_expectations", "do_exam", "Пройти проверку у терминала")

examTerminal.icon = NpcIcon.DIALOGUE
examTerminal.waitInteract()

// Ложная надежда
playSound {
    sound = "minecraft:block.note_block.bell"
    volume = 1.0f
    pitch = 1.2f
    pos = pos(0.5, 56.0, 65.5)
}
players.sendComponent { "РЕЗУЛЬТАТ: ДОПУЩЕН. ДВЕРЬ ОТКРЫТА.".color(0x55FF55) }
OrenSay("Сработало... Я справился.")

wait { 2.sec }

// Слом: комната перезагружается
fadeInOut { text = ""; time = 15 }
players.tpTo { pos = pos(0.5, 56.0, 62.5); vec = vec(0.0f, 0.0f); world = "minecraft:overworld" }

If({ treeWatered }) {
    FillBlocks(3, 56, 66, 3, 59, 66, "oak_wood")
}

playSound {
    sound = "minecraft:block.anvil.Place"
    volume = 0.8f
    pitch = 0.5f
    pos = pos(0.5, 56.0, 65.5)
}
players.sendComponent { "НЕДОСТАТОЧНО ХОРОШО. ПОВТОРИТЬ (Попытка 1 из 999)".color(0xFF3333) }

SystemSpeaker("Ты правда думал, что этого хватит? Посредственно. Ты можешь лучше. Не позорь меня. Начинай заново.")
wait { 2.sec }
OrenSay("Девятьсот девяносто девять?.. Нет. Даже если я сделаю всё идеально — ей никогда не будет достаточно.")

EditQuestDescription("meet_expectations", "Попытка 1 из 999. Система требует идеальности. Нужно сломать терминал.")
AddManualTask("meet_expectations", "break_terminal", "Сломать терминал аттестации")

// Цикл саботажа
While({ !sabotagedTest }, { "exam_loop" }) {
    examTerminal.waitInteract()
    SystemSpeaker("Всё ещё слабо. Старайся лучше.")
    sabotagedTest = true // Ломаем при взаимодействии
}

examTerminal.despawn()

// ==========================================================
// СЦЕНА 8 И 9. ПЕРЕГРЕВ И ПРОРЫВ СУЩНОСТИ (СЛОМ №2)
// ==========================================================

OrenSay("Хватит! Я не буду это делать! Слышишь?! Мне плевать на твои оценки!")

playSound {
    sound = "minecraft:block.glass.break"
    volume = 1.5f
    pitch = 0.7f
    pos = pos(0.5, 56.0, 65.5)
}

wait { 1.sec }
players.sendComponent { "ERR_BEHAVIOR_MISMATCH // CRITICAL OVERHEAT".color(0xFF0000) }
players.postEffect { PostEffect.SHAKE }
shake {
    duration = 60
    intensity1 = 0.6f
    intensity2 = 0.4f
    intensity3 = 0.2f
}

SystemSpeaker("К-как ты смеешь... Неблагодарный... СБОЙ СЦЕНАРИЯ... ПЕРЕРАСПРЕДЕЛЕНИЕ МОЩНОСТИ...")
wait { 2.sec }

// Пробиваем стену для Матери
FillBlocks(-1, 56, 68, 1, 59, 68, "air")
effekseer {
    world = "minecraft:overworld"
    path = "hc:effeks/fire/fire"
    pos = pos(0.5, 56.0, 68.0)
    scale(3.0f, 3.0f, 3.0f)
}
motherEntity.tpTo { pos = pos(0.5, 56.0, 69.5); vec = vec(0.0f, 180.0f); world = "minecraft:overworld" }
motherEntity.isRunning = true

MotherEntitySay("Посмотри на себя! В кого ты превратился? Иди сюда. Не смей от меня закрываться!")

FillBlocks(-3, 56, 64, -3, 58, 66, "air")

StartStoryQuest(
    "run_away",
    "БЕГИ.",
    "Она вырвалась в коридор. Срочно бегите к гермошлюзу!"
)
AddManualTask("run_away", "escape_to_airlock", "Добежать до гермошлюза")

// ==========================================================
// СЦЕНА 10. ПОГОНЯ И ПРЕДАТЕЛЬСТВО ДЕРЕВА
// ==========================================================

motherEntity.moveAlwaysTo<LivingEntity> { players.invoke().first() }

players.waitPos {
    pos = pos(-10.5, 56.0, 90.0)
    radius = 4.0
    world = "minecraft:overworld"
    ignoreY = true
}

OrenSay("Почти добежал! Впереди гермошлюз!")

playSound {
    sound = "minecraft:entity.warden.dig"
    volume = 1.5f
    pitch = 0.8f
    pos = pos(-10.5, 56.0, 95.0)
}
shake {
    duration = 30
    intensity1 = 0.8f
    intensity2 = 0.5f
    intensity3 = 0.3f
}

val finalTreeBranch = If({ treeWatered }) {
    FillBlocks(-12, 56, 95, -9, 59, 95, "oak_wood")
    FillBlocks(-12, 57, 94, -9, 58, 94, "oak_leaves")
    OrenSay("Нет! Почему?! Я же... я же вырастил тебя! Пусти меня!")
}
finalTreeBranch.Else {
    FillBlocks(-12, 56, 95, -9, 59, 95, "mangrove_roots")
    OrenSay("Проход заблокирован корнями! Мне не пробиться!")
}

MotherEntitySay("Стой смирно, когда с тобой разговаривает мать!")

EditQuestDescription("run_away", "Гермошлюз заблокирован! Прыгайте в вентиляционный люк в полу!")
AddManualTask("run_away", "jump_vent", "Прыгнуть в вентиляционную шахту")

// Открываем люк у пола
SetBlock(-8, 55, 92, "air")
SetBlock(-8, 56, 92, "air")

players.waitPos {
    pos = pos(-8.0, 55.0, 92.0)
    radius = 2.0
    world = "minecraft:overworld"
    ignoreY = true
}

motherEntity.stopMoveAlways()
motherEntity.despawn()
players.clearPostEffects()
FailQuest("run_away")

fadeOut {
    text = "КОНЕЦ ВТОРОГО АКТА"
    subtitle = "Падение в буферную зону..."
    time = 80
    color = 0x000000
}