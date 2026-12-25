package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A group of targets chosen for a triggered ability as it is put on the stack (CR 603.3d), or for one already there:
 * <ul>
 *   <li>an enters ability's group of player targets or graveyard cards (at most one card a graveyard under
 *       {@link MultiTargetConstraint#AT_MOST_ONE_PER_CONTROLLER}, and also one in each graveyard that holds an offered
 *       card under {@link MultiTargetConstraint#ONE_PER_CONTROLLER_IF_ABLE});</li>
 *   <li>the targets of an ability with one group of them (at most one a controller, or exactly one a player, as its
 *       card says), which finish it;</li>
 *   <li>a Saga chapter's players, which finish the parked chapter ability, or the creatures its counters are
 *       distributed among, which then are;</li>
 *   <li>the targets of a divided-damage, divided-prevention or counter-distribution ability on the stack, which go on
 *       to the division.</li>
 * </ul>
 * How many are chosen is the record's {@link MultiPermanentChoiceContext#selectionCount(int) selection count}. The
 * Saga chapter's players and the targets of one group end with {@link Epilogue#FINISH}; the others hand the answer to the trigger
 * machinery, which goes on by itself ({@link Epilogue#NONE}).
 */
@Component
public class TriggerTargetGroupContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final PermanentChoiceTriggerHandlerService triggerHandler;
    private final PlayerInputService playerInputService;
    private final TargetTriggers targetTriggers;
    private final ObjectProvider<TriggeredAbilityStackService> triggeredAbilityStackService;
    private final ObjectProvider<StackedDividedDamageTriggerService> stackedDividedDamageTriggerService;
    private final ObjectProvider<TriggerChoiceService> triggerChoiceService;

    public TriggerTargetGroupContinuation(GameQueryService gameQueryService,
                                          PermanentChoiceTriggerHandlerService triggerHandler,
                                          PlayerInputService playerInputService, TargetTriggers targetTriggers,
                                          ObjectProvider<TriggeredAbilityStackService> triggeredAbilityStackService,
                                          ObjectProvider<StackedDividedDamageTriggerService>
                                                  stackedDividedDamageTriggerService,
                                          ObjectProvider<TriggerChoiceService> triggerChoiceService) {
        this.gameQueryService = gameQueryService;
        this.triggerHandler = triggerHandler;
        this.playerInputService = playerInputService;
        this.targetTriggers = targetTriggers;
        this.triggeredAbilityStackService = triggeredAbilityStackService;
        this.stackedDividedDamageTriggerService = stackedDividedDamageTriggerService;
        this.triggerChoiceService = triggerChoiceService;
    }

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.EtbPlayerTargetGroup.class,
                MultiPermanentChoiceContext.EtbGraveyardCardTargetGroup.class,
                MultiPermanentChoiceContext.TriggerTargets.class,
                MultiPermanentChoiceContext.SagaChapterTargetSelection.class,
                MultiPermanentChoiceContext.SagaChapterCounterDistribution.class,
                MultiPermanentChoiceContext.StackedDividedDamageTargets.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.EtbGraveyardCardTargetGroup group -> {
                validateAtMostOneCardPerGraveyard(gameData, group.pending().sourceCard(), permanentIds);
                PendingInteraction.MultiPermanentChoice choice =
                        gameData.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
                validateOneCardPerGraveyardIfAble(gameData, group.pending().sourceCard(),
                        choice == null ? List.of() : choice.validCardIds(), permanentIds);
            }
            case MultiPermanentChoiceContext.EtbPlayerTargetGroup group ->
                    validateAtMostOneCardPerGraveyard(gameData, group.pending().sourceCard(), permanentIds);
            case MultiPermanentChoiceContext.TriggerTargets targets -> {
                Card card = targets.pending().triggerRecord().getCard();
                validateAtMostOnePermanentPerController(gameData, card, permanentIds);
                validateOnePermanentPerPlayer(gameData, card, permanentIds);
            }
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.EtbPlayerTargetGroup ctx ->
                    triggerHandler.handleEtbPlayerTargetGroup(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.EtbGraveyardCardTargetGroup ctx ->
                    triggerHandler.handleEtbGraveyardCardTargetGroup(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.TriggerTargets ctx -> {
                triggerChoiceService.getObject().chooseTargets(gameData, ctx.pending().triggerRecord(), permanentIds);
                return Epilogue.FINISH;
            }
            case MultiPermanentChoiceContext.SagaChapterTargetSelection ctx -> {
                // The chapter ability the stack door parked goes on the stack with the players chosen (CR 603.3d).
                StackEntry entry = triggeredAbilityStackService.getObject().finishParked(gameData,
                        ctx.triggerRecord(), parked -> {
                            parked.setNonTargeting(false);
                            parked.chooseTargetIds(new ArrayList<>(permanentIds));
                        });
                targetTriggers.checkTargetChoiceTriggers(gameData, entry);
                return Epilogue.FINISH;
            }
            case MultiPermanentChoiceContext.SagaChapterCounterDistribution ctx ->
                    playerInputService.beginSagaChapterCounterAssignmentChoice(gameData, ctx.controllerId(),
                            new ChoiceContext.SagaChapterCounterAssignment(ctx.sourceCard(), ctx.controllerId(),
                                    ctx.effects(), ctx.sourcePermanentId(), ctx.chapterName(), ctx.counterType(),
                                    permanentIds, Map.of(), ctx.total(), 0, ctx.triggerRecord()));
            case MultiPermanentChoiceContext.StackedDividedDamageTargets ctx ->
                    stackedDividedDamageTriggerService.getObject().handleTargetsChosen(gameData, permanentIds, ctx);
            default -> throw new IllegalStateException("Not a trigger target group: " + context);
        }
        return Epilogue.NONE;
    }

    private void validateAtMostOnePermanentPerController(GameData gameData, Card sourceCard, List<UUID> permanentIds) {
        if (sourceCard == null
                || sourceCard.getMultiTargetConstraint() != MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                && sourceCard.getMultiTargetConstraint() != MultiTargetConstraint.DIFFERENT_CONTROLLERS) {
            return;
        }
        Set<UUID> controllers = new HashSet<>();
        for (UUID permanentId : permanentIds) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanentId);
            if (controllerId != null && !controllers.add(controllerId)) {
                throw new IllegalStateException("May target at most one permanent per controller");
            }
        }
    }

    private void validateOnePermanentPerPlayer(GameData gameData, Card sourceCard, List<UUID> permanentIds) {
        if (sourceCard == null
                || sourceCard.getMultiTargetConstraint() != MultiTargetConstraint.ONE_PER_PLAYER) {
            return;
        }
        Set<UUID> controllers = new HashSet<>();
        for (UUID permanentId : permanentIds) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanentId);
            if (controllerId == null || !controllers.add(controllerId)) {
                throw new IllegalStateException("Must target exactly one permanent per player");
            }
        }
        if (controllers.size() != gameData.orderedPlayerIds.size()) {
            throw new IllegalStateException("Must target exactly one permanent per player");
        }
    }

    private void validateAtMostOneCardPerGraveyard(GameData gameData, Card sourceCard, List<UUID> cardIds) {
        if (sourceCard == null
                || (sourceCard.getMultiTargetConstraint() != MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                && sourceCard.getMultiTargetConstraint() != MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE)) {
            return;
        }
        Set<UUID> graveyardOwners = new HashSet<>();
        for (UUID cardId : cardIds) {
            UUID graveyardOwner = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (graveyardOwner != null && !graveyardOwners.add(graveyardOwner)) {
                throw new IllegalStateException("May target at most one card per graveyard");
            }
        }
    }

    /**
     * "For each graveyard with an instant or sorcery card in it, exile target instant or sorcery card from that
     * graveyard" (Mysterious Stranger): under {@link MultiTargetConstraint#ONE_PER_CONTROLLER_IF_ABLE} a card must be
     * chosen in every graveyard that holds one of the offered cards.
     */
    private void validateOneCardPerGraveyardIfAble(GameData gameData, Card sourceCard, List<UUID> offeredCardIds,
                                                   List<UUID> chosenCardIds) {
        if (sourceCard == null
                || sourceCard.getMultiTargetConstraint() != MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE) {
            return;
        }
        Set<UUID> chosenGraveyards = new HashSet<>();
        for (UUID cardId : chosenCardIds) {
            UUID graveyardOwner = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (graveyardOwner != null) {
                chosenGraveyards.add(graveyardOwner);
            }
        }
        for (UUID cardId : offeredCardIds) {
            UUID graveyardOwner = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (graveyardOwner != null && !chosenGraveyards.contains(graveyardOwner)) {
                throw new IllegalStateException("Must target a card in each graveyard with a legal target");
            }
        }
    }
}
