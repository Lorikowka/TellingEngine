package com.storyengine.runtime.scene;

import java.util.Objects;
import java.util.UUID;

/** Живой экземпляр сцены для одного контекста выполнения. */
public final class SceneInstance {
    private final UUID instanceId;
    private final SceneDefinition definition;
    private final SceneContext context;
    private final String ownerId;
    private int stepIndex;
    private SceneStatus status = SceneStatus.CREATED;
    private long lastTick = Long.MIN_VALUE;
    private String failure;

    public SceneInstance(SceneDefinition definition, SceneState state) {
        this(definition, state, null);
    }

    public SceneInstance(SceneDefinition definition, SceneState state, String ownerId) {
        this.instanceId = UUID.randomUUID();
        this.definition = Objects.requireNonNull(definition, "definition");
        this.context = new SceneContext(definition.id(), state, ownerId);
        this.ownerId = ownerId;
    }

    public UUID instanceId() { return instanceId; }
    public SceneDefinition definition() { return definition; }
    public SceneContext context() { return context; }
    public int stepIndex() { return stepIndex; }
    public SceneStatus status() { return status; }
    public String failure() { return failure; }
    /** UUID игрока-владельца в строковом виде; null означает серверную сцену без владельца. */
    public String ownerId() { return ownerId; }

    /** Выполняет ограниченное число шагов, чтобы плохой сценарий не съел весь тик. */
    public void tick(long gameTick, int maxStepsPerTick) {
        if (status == SceneStatus.COMPLETED || status == SceneStatus.CANCELLED || status == SceneStatus.FAILED) {
            return;
        }
        if (gameTick == lastTick) {
            return;
        }
        lastTick = gameTick;
        status = SceneStatus.RUNNING;

        int executed = 0;
        while (stepIndex < definition.steps().size() && executed++ < maxStepsPerTick) {
            StepResult result;
            try {
                result = definition.steps().get(stepIndex).tick(context, gameTick);
            } catch (RuntimeException exception) {
                status = SceneStatus.FAILED;
                failure = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
                return;
            }
            if (result == StepResult.COMPLETE) {
                stepIndex++;
                continue;
            }
            status = switch (result) {
                case WAITING -> SceneStatus.WAITING;
                case WAITING_FOR_INPUT -> SceneStatus.WAITING_FOR_INPUT;
                default -> SceneStatus.RUNNING;
            };
            return;
        }
        if (stepIndex >= definition.steps().size()) {
            status = SceneStatus.COMPLETED;
        }
    }

    public void cancel() {
        if (status != SceneStatus.COMPLETED && status != SceneStatus.FAILED) {
            status = SceneStatus.CANCELLED;
        }
    }

    public boolean submitChoice(String choiceId, String optionId) {
        return status == SceneStatus.WAITING_FOR_INPUT
                && context.submitChoice(choiceId, optionId);
    }

    public java.util.Map<String, SceneChoiceRequest> pendingChoices() {
        return context.pendingChoices();
    }
}
