package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.SagaEvent;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.effect.ReadAheadEffect;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.model.trigger.ChapterTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class SagaChapterService {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;

    @Autowired
    @Lazy
    private PlayerInputService playerInputService;

    @Autowired
    @Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;

    @Autowired
    @Lazy
    private PermanentCounterSupport permanentCounterSupport;

    public SagaChapterService(GameQueryService gameQueryService,
                              GameLogService gameLogService,
                              @Lazy TriggeredAbilityQueueService triggeredAbilityQueueService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
    }

    /**
     * Has an entering Saga enter with its first lore counter (CR 715.3a), or its controller choose its read ahead
     * number, once per entry. Its enter processing calls this for every Saga however it enters
     * ({@code EtbTriggerService.processCreatureETBEffects}); a path that needs it earlier may call it before that.
     */
    public void initializeSaga(GameData gameData, Permanent sagaPermanent, Card card, UUID controllerId) {
        initializeSaga(gameData, sagaPermanent, card, controllerId, null);
    }

    /**
     * As above, for a caller that leaves the enter abilities to the read ahead choice when one is asked: {@code entry}
     * goes on once the number is chosen (CR 603.6a).
     */
    public void initializeSaga(GameData gameData, Permanent sagaPermanent, Card card, UUID controllerId,
                               ChoiceContext.EntryAfterChoice entry) {
        if (card.isBedtimeStory() || sagaPermanent.isSagaEntryBegun()) {
            return;
        }
        sagaPermanent.setSagaEntryBegun(true);
        int maximumChapter = card.getSagaFinalChapter();
        if (maximumChapter > 0 && hasReadAhead(gameData, controllerId, sagaPermanent)) {
            playerInputService.beginNumberChoice(gameData, controllerId, sagaPermanent.getId(), 1, maximumChapter,
                    entry);
            return;
        }

        // CR 715.3a: "this Saga enters with a lore counter on it" is an intrinsic ability, so a Saga entering while an
        // effect that already exists makes it lose all abilities (CR 614.12) enters without one.
        if (gameQueryService.losesAllAbilitiesByEffects(gameData, sagaPermanent)) {
            return;
        }
        initializeSagaAtChapter(gameData, sagaPermanent, card, controllerId, 1);
    }

    public void completeReadAheadIfPresent(GameData gameData, Permanent sagaPermanent) {
        if (sagaPermanent == null || !sagaPermanent.getCard().isSaga()
                || sagaPermanent.getChosenNumber() == null || sagaPermanent.getChosenNumber() < 1) {
            return;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, sagaPermanent.getId());
        if (controllerId == null || !hasReadAhead(gameData, controllerId, sagaPermanent)) {
            return;
        }

        initializeSagaAtChapter(gameData, sagaPermanent, sagaPermanent.getCard(), controllerId,
                sagaPermanent.getChosenNumber());
    }

    private void initializeSagaAtChapter(GameData gameData, Permanent sagaPermanent, Card card,
                                         UUID controllerId, int chapter) {
        int loreCounters = gameQueryService.replaceCounters(
                gameData, sagaPermanent, CounterType.LORE, chapter, controllerId);
        sagaPermanent.setCounterCount(CounterType.LORE, loreCounters);
        gameLogService.append(gameData, GameLog.cardThen(card, " enters with " + chapter + " lore counter(s)."));
        log.info("Game {} - {} enters with lore counter(s) {}", gameData.id, card.getName(), chapter);
        announceLoreCounters(gameData, sagaPermanent, loreCounters, controllerId);
        if (chapter == 1) {
            // A Saga entering normally has each lore counter placed in turn, so every chapter reached
            // by those counters triggers (Vorinclex doubling the entry counter reaches chapters I and II).
            for (int loreCount = 1; loreCount <= loreCounters; loreCount++) {
                triggerSagaChapter(gameData, sagaPermanent, card, controllerId, loreCount);
            }
            return;
        }
        triggerSagaChapter(gameData, sagaPermanent, card, controllerId, loreCounters);
    }

    private boolean hasReadAhead(GameData gameData, UUID controllerId, Permanent sagaPermanent) {
        return gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .anyMatch(source -> gameQueryService.getActiveStaticEffects(gameData, source).stream()
                        .anyMatch(effect -> effect instanceof ReadAheadEffect readAhead
                                && (readAhead.appliesToAllControlledSagas()
                                || sagaPermanent != null && source.getId().equals(sagaPermanent.getId()))));
    }

    public void addLoreCounterAndTriggerChapter(GameData gameData, Permanent sagaPermanent,
                                                  Card card, UUID controllerId) {
        int previousLoreCounters = sagaPermanent.getCounterCount(CounterType.LORE);
        int placed = gameQueryService.replaceCounters(gameData, sagaPermanent, CounterType.LORE, 1, controllerId);
        if (placed <= 0) {
            return;
        }
        int loreCounters = previousLoreCounters + placed;
        sagaPermanent.setCounterCount(CounterType.LORE, loreCounters);
        renewLoreCounterPlayPermissions(gameData, sagaPermanent, controllerId);
        gameLogService.append(gameData,
                GameLog.cardThen(card, " gets a lore counter (" + loreCounters + ")."));
        log.info("Game {} - {} gets lore counter {}", gameData.id, card.getName(), loreCounters);
        announceLoreCounters(gameData, sagaPermanent, placed, controllerId);
        // Each chapter the placed counters reached triggers (CR 715.2b).
        for (int loreCount = previousLoreCounters + 1; loreCount <= loreCounters; loreCount++) {
            triggerSagaChapter(gameData, sagaPermanent, card, controllerId, loreCount);
        }
    }

    /**
     * Emits the {@code count} lore counters {@code placingPlayerId} just put on {@code saga} as a turn-based action or
     * as it entered (CR 715.3a, 715.3c), as any counter placement's ({@link PermanentCounterSupport#announceCountersPut}).
     */
    public void announceLoreCounters(GameData gameData, Permanent saga, int count, UUID placingPlayerId) {
        permanentCounterSupport.announceCountersPut(gameData, saga, Map.of(CounterType.LORE, count), placingPlayerId);
    }

    /**
     * Renews the play permission of cards this Saga exiled with "during any turn you put a lore counter
     * on this Saga, you may play that card" (Summon: Brynhildr); the permission lasts for this turn.
     */
    public void renewLoreCounterPlayPermissions(GameData gameData, Permanent sagaPermanent,
                                                  UUID controllerId) {
        for (UUID cardId : gameData.cardsRenewingExilePlayPermissionOnLoreCounter(sagaPermanent.getId())) {
            if (gameData.findExiledCard(cardId) != null) {
                gameData.grantExilePlayPermission(cardId, controllerId, Duration.UNTIL_END_OF_TURN);
            }
        }
    }

    /**
     * Triggers {@code card}'s chapter ability {@code loreCount} as lore counters reach it (CR 715.2b), and begins the
     * choices it goes on the stack with.
     */
    public void triggerSagaChapter(GameData gameData, Permanent sagaPermanent, Card card,
                                   UUID controllerId, int loreCount) {
        if (sagaPermanent != null && loreCount != sagaPermanent.getCounterCount(CounterType.LORE)
                && EntryHistory.entered(gameData.turnHistory(), card.getId())
                && hasReadAhead(gameData, controllerId, sagaPermanent)) {
            return;
        }
        putChapterAbility(gameData, sagaPermanent, card, controllerId, loreCount, false);
        beginChapterChoices(gameData);
    }

    /** Triggers a chapter ability copied from a Saga card that is no longer on the battlefield. */
    public void triggerCopiedSagaChapter(GameData gameData, Card card, UUID controllerId,
                                         int chapterNumber) {
        putChapterAbility(gameData, null, card, controllerId, chapterNumber, true);
        beginChapterChoices(gameData);
    }

    /**
     * Puts {@code card}'s chapter ability {@code loreCount} on the stack through the stack door, whole (CR 603.3), with
     * the Saga as it was when it triggered and whether the chapter was copied ({@code null} Saga for one copied from a
     * Saga card that isn't on the battlefield): the door chooses its mode, its random mode and the targets its chapter
     * declares as it goes there (CR 603.3c, 603.3d). A Saga on the battlefield triggers only the chapter abilities it
     * has as the layers leave it (none once it lost its abilities, CR 613.1f). Reaching the final chapter triggers the
     * "whenever the final chapter ability of a Saga you control triggers" abilities. The choices it queued are begun by
     * the caller.
     */
    public void putChapterAbility(GameData gameData, Permanent sagaPermanent, Card card, UUID controllerId,
                                  int loreCount, boolean copied) {
        if (loreCount < 1) {
            return;
        }
        ChapterTrigger chapter = Triggers.chapter(loreCount);
        List<TriggeredAbility> chapterAbilities = (sagaPermanent == null || copied
                ? card.getTriggeredAbilities() : gameQueryService.sagaChapterAbilities(gameData, sagaPermanent))
                .stream().filter(ability -> ability.hasTrigger(chapter)).toList();
        if (chapterAbilities.isEmpty()) {
            return;
        }
        Permanent snapshot = sagaPermanent == null ? null : new Permanent(sagaPermanent);
        String description = card.getName() + "'s chapter " + chapter.numeral() + " ability";
        for (TriggeredAbility ability : chapterAbilities) {
            boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                    ability, card, sagaPermanent, controllerId, description,
                    sagaPermanent == null ? ConditionContext.forCard(card, controllerId)
                            : ConditionContext.forPermanent(sagaPermanent, controllerId), entry -> {
                        entry.setNonTargeting(true);
                        if (snapshot != null) {
                            entry.setSourcePermanentSnapshot(snapshot);
                        }
                        entry.setCopy(copied);
                    }));
            if (triggered) {
                gameLogService.append(gameData, GameLog.cardThen(card,
                        "'s chapter " + chapter.numeral() + " ability triggers."));
                log.info("Game {} - {} chapter {} triggers", gameData.id, card.getName(), chapter.numeral());
            }
        }
        int finalChapter = sagaPermanent == null ? card.getSagaFinalChapter()
                : gameQueryService.sagaFinalChapterNumber(gameData, sagaPermanent);
        if (!copied && loreCount == finalChapter) {
            gameData.rulesEvents.occur(new SagaEvent(SagaEvent.Kind.FINAL_CHAPTER_TRIGGERED, controllerId,
                    sagaPermanent == null ? gameData.manaValueOf(card)
                            : gameQueryService.getPermanentManaValue(gameData, sagaPermanent)));
        }
    }

    /** Begins the target choices chapter abilities went to the stack door with, the chapters' own first. */
    public void beginChapterChoices(GameData gameData) {
        if (!gameData.interaction.isAwaitingInput()
                && gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class)) {
            triggeredAbilityQueueService.processNextSagaChapterTarget(gameData);
        }
        if (!gameData.interaction.isAwaitingInput()
                && gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterPlayerTarget.class)) {
            triggeredAbilityQueueService.processNextSagaChapterPlayerTarget(gameData);
        }
        if (!gameData.interaction.isAwaitingInput()
                && gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterGraveyardTarget.class)) {
            triggeredAbilityQueueService.processNextSagaChapterGraveyardTarget(gameData);
        }
        triggeredAbilityQueueService.beginStackDoorChoices(gameData);
    }
}
