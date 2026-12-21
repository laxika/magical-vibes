package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * What the answers to a triggered ability's queued target choices share once the answered ability is on its way to
 * the stack: the next choice queued behind it, then the next queued "you may", then the answer's epilogue
 * ({@link #continueQueuedChoices}); and how a chosen target is named in the log ({@link #targetDisplayName}).
 */
@Component
@RequiredArgsConstructor
public class TriggerTargetQueueSupport {

    /**
     * A queue of triggered abilities waiting, at the stack door (CR 603.3d), for their targets or attachments to be
     * chosen one at a time, named by the context record each waiting ability is queued as.
     */
    public enum TriggerTargetQueue {
        /** Attack, death and other abilities whose single target is chosen as they go on the stack. */
        ATTACK_TRIGGER(PermanentChoiceContext.AttackTriggerTarget.class),
        /** Modal enters abilities waiting for the chosen mode's target. */
        ENTERS_TRIGGER(PermanentChoiceContext.EntersTriggerTarget.class),
        /** Enters abilities that target a spell. */
        ETB_SPELL_TARGET(PermanentChoiceContext.ETBSpellTargetTrigger.class),
        /**
         * Enters abilities with several target groups. Beginning the next one may put an ability on the stack without
         * asking, so the queues after it are still looked at when nothing was asked.
         */
        ETB_TOKEN_MULTI_TARGET(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class),
        /** Auras that enchant a player, attaching to a player as day and night transform them. */
        DAY_NIGHT_ATTACHMENT(PermanentChoiceContext.DayNightTransformAttachment.class),
        /** Saga chapter abilities that target permanents. */
        SAGA_CHAPTER(PermanentChoiceContext.SagaChapterTarget.class),
        /** Saga chapter abilities that target a player. */
        SAGA_CHAPTER_PLAYER(PermanentChoiceContext.SagaChapterPlayerTarget.class),
        /** Saga chapter abilities that target cards in a graveyard. */
        SAGA_CHAPTER_GRAVEYARD(PermanentChoiceContext.SagaChapterGraveyardTarget.class),
        /** Abilities that target graveyard cards, alone or with a target player or permanents. */
        SPELL_GRAVEYARD_TARGET(PermanentChoiceContext.SpellGraveyardTargetTrigger.class),
        /** Abilities with two targets chosen one after the other, the second judged against the first. */
        PUCAS_MISCHIEF(PermanentChoiceContext.PucasMischiefOwnTarget.class);

        private final Class<? extends PermanentChoiceContext> queuedAs;

        TriggerTargetQueue(Class<? extends PermanentChoiceContext> queuedAs) {
            this.queuedAs = queuedAs;
        }

        /** The context record an ability waiting in this queue is queued as. */
        public Class<? extends PermanentChoiceContext> queuedAs() {
            return queuedAs;
        }
    }

    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final ETBTokenTargetService etbTokenTargetService;
    private final PlayerInputService playerInputService;
    private final TurnProgressionService turnProgressionService;
    private final GameQueryService gameQueryService;

    /**
     * Goes on after an answered target choice: begins the next ability waiting in the first of {@code queues} that
     * holds one and ends there ({@link Epilogue#NONE}), except that an {@link TriggerTargetQueue#ETB_TOKEN_MULTI_TARGET}
     * ability that asked nothing lets the later queues be looked at. With none waiting, asks the next queued "you
     * may" when {@code askQueuedMay} and one is queued, else ends with {@code otherwise}.
     */
    public Epilogue continueQueuedChoices(GameData gameData, boolean askQueuedMay, Epilogue otherwise,
                                          TriggerTargetQueue... queues) {
        for (TriggerTargetQueue queue : queues) {
            if (!gameData.hasPendingInteraction(queue.queuedAs())) {
                continue;
            }
            beginNext(gameData, queue);
            if (queue != TriggerTargetQueue.ETB_TOKEN_MULTI_TARGET || gameData.interaction.isAwaitingInput()) {
                return Epilogue.NONE;
            }
        }
        if (askQueuedMay && !gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
            return Epilogue.NONE;
        }
        return otherwise;
    }

    /** Begins the target choice of the next ability waiting in {@code queue}. */
    public void beginNext(GameData gameData, TriggerTargetQueue queue) {
        switch (queue) {
            case ATTACK_TRIGGER -> triggeredAbilityQueueService.processNextAttackTriggerTarget(gameData);
            case ENTERS_TRIGGER -> triggeredAbilityQueueService.processNextEntersTriggerTarget(gameData);
            case ETB_SPELL_TARGET -> etbTokenTargetService.processNextETBSpellTargetTrigger(gameData);
            case ETB_TOKEN_MULTI_TARGET -> etbTokenTargetService.processNextETBTokenMultiTargetTrigger(gameData);
            case DAY_NIGHT_ATTACHMENT -> {
                triggeredAbilityQueueService.processNextDayNightTriggerTarget(gameData);
                triggeredAbilityQueueService.beginStackDoorChoices(gameData);
            }
            case SAGA_CHAPTER -> triggeredAbilityQueueService.processNextSagaChapterTarget(gameData);
            case SAGA_CHAPTER_PLAYER -> triggeredAbilityQueueService.processNextSagaChapterPlayerTarget(gameData);
            case SAGA_CHAPTER_GRAVEYARD -> triggeredAbilityQueueService.processNextSagaChapterGraveyardTarget(gameData);
            case SPELL_GRAVEYARD_TARGET -> triggeredAbilityQueueService.processNextSpellGraveyardTargetTrigger(gameData);
            case PUCAS_MISCHIEF -> turnProgressionService.processNextPucasMischiefTarget(gameData);
        }
    }

    /**
     * The target {@code targetId} as the log names it: a face-down one, or a card exiled face down, only to the players
     * who may look at it (CR 708.5, 406.3).
     */
    public GameText targetDisplayName(GameData gameData, UUID targetId) {
        String playerName = gameData.playerIdToName.get(targetId);
        if (playerName != null) return GameText.plain(playerName);

        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(targetId)) return GameText.of(FaceDownVisibility.descriptionRef(gameData, se));
        }

        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (p.getId().equals(targetId)) return GameText.of(FaceDownVisibility.ref(gameData, p));
            }
        }

        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        if (graveyardCard != null) return GameText.plain(graveyardCard.getName());

        Card exiledCard = gameQueryService.findCardInExileById(gameData, targetId);
        if (exiledCard != null) return GameText.of(FaceDownVisibility.exiledRef(gameData, exiledCard.getId()));

        return GameText.plain(targetId.toString());
    }
}
