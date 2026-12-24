package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.combat.attack.AttackLegalityService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.normalfx.BlightEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PopulateSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnStepSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SoulbondSupport;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A permanent (or attack target) chosen for something done to it right away, as a resolving effect or a trigger asks:
 * <ul>
 *   <li>the creature a Clone copies as it enters; state-based actions are checked and the answer ends with
 *       {@link Epilogue#MAY_THEN_AUTO_PASS} unless the copy asked something more ({@link Epilogue#NONE});</li>
 *   <li>the creature an Equipment attaches to; the Cannibalize target exiled (the other gets two +1/+1 counters); the
 *       creature returned to its owner's hand; the creature exiled by a champion ability (CR 702.72a), or none, the
 *       champion then sacrificed with its competing death replacements asked first (CR 616.1); the creature
 *       token populate copies (CR 701.36a); the creature put on top of its owner's library; the soulbond partner
 *       (CR 702.95a, nothing paired when either is no longer an unpaired creature its controller controls); the
 *       creature blight puts counters on; the attack target of a creature put onto the battlefield attacking or of an
 *       attacking creature that may choose again.</li>
 * </ul>
 * Every one but the clone copy ends with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}. A chosen permanent the answer
 * exiles, returns, copies or changes must still exist, else the answer is refused and the prompt stays.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChosenPermanentActionContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final CloneService cloneService;
    private final StateBasedActionService stateBasedActionService;
    private final EquipSupport equipSupport;
    private final DurationClock durationClock;
    private final ExileSupport exileSupport;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final PermanentRemovalService permanentRemovalService;
    private final PopulateSupport populateSupport;
    private final SoulbondSupport soulbondSupport;
    private final BlightEffectHandler blightEffectHandler;
    private final AttackLegalityService attackLegalityService;
    private final DestructionSupport destructionSupport;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.CloneCopy.class,
                PermanentChoiceContext.AttachEquipmentToCreature.class,
                PermanentChoiceContext.CannibalizeChoice.class,
                PermanentChoiceContext.BounceCreature.class,
                PermanentChoiceContext.ChampionCreature.class,
                PermanentChoiceContext.Populate.class,
                PermanentChoiceContext.PutControlledCreatureOnTopOfLibrary.class,
                PermanentChoiceContext.SoulbondChoosePartner.class,
                PermanentChoiceContext.BlightCreatureChoice.class,
                PermanentChoiceContext.ChosenPermanentAttackTarget.class,
                PermanentChoiceContext.ReselectAttackingCreatureTarget.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        if (chosenId == null) {
            return;
        }
        String gone = switch (context) {
            case PermanentChoiceContext.CloneCopy ignored -> "Target creature no longer exists";
            case PermanentChoiceContext.BounceCreature ignored -> "Target creature no longer exists";
            case PermanentChoiceContext.CannibalizeChoice ignored -> "Chosen creature no longer exists";
            case PermanentChoiceContext.ChampionCreature ignored -> "Chosen creature no longer exists";
            case PermanentChoiceContext.PutControlledCreatureOnTopOfLibrary ignored ->
                    "Chosen creature no longer exists";
            case PermanentChoiceContext.BlightCreatureChoice ignored -> "Chosen creature no longer exists";
            case PermanentChoiceContext.Populate ignored -> "Chosen creature token no longer exists";
            default -> null;
        };
        if (gone != null && gameQueryService.findPermanentById(gameData, chosenId) == null) {
            throw new IllegalStateException(gone);
        }
    }

    /** A declined champion choice ({@code chosenId} {@code null}) sacrifices the champion and nothing else first. */
    @Override
    public boolean killsBeforeChangingAnything(PermanentChoiceContext context, UUID chosenId) {
        return context instanceof PermanentChoiceContext.ChampionCreature && chosenId == null;
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.CloneCopy ignored -> {
                return cloneCopy(gameData, chosenId);
            }
            case PermanentChoiceContext.AttachEquipmentToCreature ctx -> attachEquipment(gameData, chosenId, ctx);
            case PermanentChoiceContext.CannibalizeChoice ctx -> cannibalize(gameData, chosenId, ctx);
            case PermanentChoiceContext.BounceCreature ctx -> bounce(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChampionCreature ctx when chosenId == null -> championDeclined(gameData, ctx);
            case PermanentChoiceContext.ChampionCreature ctx -> champion(gameData, chosenId, ctx);
            case PermanentChoiceContext.Populate ctx -> populateSupport.createCopy(gameData, ctx.controllerId(),
                    gameQueryService.findPermanentById(gameData, chosenId), gameData.pendingEffectResolutionEntry,
                    ctx.tappedAndAttacking());
            case PermanentChoiceContext.PutControlledCreatureOnTopOfLibrary ignored -> putOnTop(gameData, chosenId);
            case PermanentChoiceContext.SoulbondChoosePartner ctx -> soulbond(gameData, chosenId, ctx);
            case PermanentChoiceContext.BlightCreatureChoice ctx -> blight(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChosenPermanentAttackTarget ctx -> attackChosenTarget(gameData, chosenId, ctx);
            case PermanentChoiceContext.ReselectAttackingCreatureTarget ctx ->
                    reselectAttackTarget(gameData, chosenId, ctx);
            default -> throw new IllegalStateException("Not a chosen permanent action: " + context);
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    private Epilogue cloneCopy(GameData gameData, UUID permanentId) {
        cloneService.completeCloneEntry(gameData, permanentId);
        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }
        stateBasedActionService.performStateBasedActions(gameData);
        // A clone choice can also arise mid-resolution (token-copy effects), so the canonical
        // epilogue must run to resume the parked entry.
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private void attachEquipment(GameData gameData, UUID creatureId,
                                 PermanentChoiceContext.AttachEquipmentToCreature context) {
        Permanent equipment = gameQueryService.findPermanentById(gameData, context.equipmentPermanentId());
        Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
        if (equipment != null && creature != null
                && equipSupport.canAttachEquipment(gameData, equipment, creature)) {
            UUID oldAttachedTo = equipment.getAttachedTo();
            durationClock.sourceUnattached(gameData, equipment.getId());
            equipment.setAttachedTo(creature.getId());
            // CR 613.7e: an Equipment receives a new timestamp each time it becomes attached.
            equipment.setTimestamp(gameData.nextTimestamp());
            equipSupport.applySacrificeOnUnattachIfNeeded(
                    gameData, equipment, oldAttachedTo, creature.getId());
            equipment.setAttachedTo(creature.getId());
            // CR 613.7e: an Equipment receives a new timestamp each time it becomes attached.
            equipment.setTimestamp(gameData.nextTimestamp());
            equipSupport.notifyEquipmentAttached(gameData, equipment, oldAttachedTo);
            gameLogService.append(gameData, GameLog.cardTextCard(equipment.getCard(), " is now attached to ",
                    creature.getCard(), "."));
        }
        if (context.shuffleLibraryAfterAttach()) {
            LibraryShuffleHelper.shuffleLibrary(gameData, context.controllerId());
            gameLogService.append(gameData, GameLog.text("Library is shuffled."));
        }
        // Begun from a library-search resume (Stonehewer Giant) while the search's stack entry is
        // still parked — the canonical epilogue resumes it.
    }

    /** Cannibalize: the spell's controller chose which target to exile; the other gets two +1/+1 counters. */
    private void cannibalize(GameData gameData, UUID permanentId, PermanentChoiceContext.CannibalizeChoice context) {
        Permanent exiled = gameQueryService.findPermanentById(gameData, permanentId);
        UUID otherId = permanentId.equals(context.firstPermanentId())
                ? context.secondPermanentId()
                : context.firstPermanentId();

        exileSupport.exilePermanentAndLog(gameData, exiled, context.sourceCard().getName());

        Permanent other = gameQueryService.findPermanentById(gameData, otherId);
        if (other != null) {
            simultaneousCounterSupport.putOn(gameData,
                    new StackEntry(context.sourceCard(), context.controllerId()), other,
                    CounterType.PLUS_ONE_PLUS_ONE, 2);
        }
    }

    /**
     * Returns the chosen permanent to its owner's hand. A choice that ends a RETURN step adds the returned permanent
     * and its owner (the player whose hand its card went to) to the parked entry's step result.
     */
    private void bounce(GameData gameData, UUID permanentId, PermanentChoiceContext.BounceCreature context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        LastKnownCardStats known = context.recordsStep()
                ? ReturnStepSupport.lastKnown(gameData, gameQueryService, target) : null;
        List<Card> leaving = List.copyOf(target.cardsLeavingBattlefield());
        boolean returned = permanentRemovalService.removePermanentToHand(gameData, target);
        if (returned) {
            permanentRemovalService.removeOrphanedAuras(gameData);

            gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " is returned to its owner's hand."));
            log.info("Game {} - {} returned to owner's hand by bounce effect", gameData.id, target.getCard().getName());
        }

        StackEntry resolvingEntry = gameData.pendingEffectResolutionEntry;
        if (returned && context.recordsStep() && resolvingEntry != null) {
            resolvingEntry.addToStep(StepKind.RETURN, ReturnStepSupport.returned(gameData, target, leaving, known));
        }
    }

    /** Exiles the creature the champion ability chose (CR 702.72a); it returns when the champion leaves. */
    private void champion(GameData gameData, UUID championedPermanentId,
                          PermanentChoiceContext.ChampionCreature context) {
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        Permanent target = gameQueryService.findPermanentById(gameData, championedPermanentId);
        Card card = target.getOriginalCard();
        UUID ownerId = gameData.stolenCreatures.getOrDefault(target.getId(), context.controllerId());

        List<Card> leavingCards = target.cardsLeavingBattlefield();
        permanentRemovalService.removePermanentToExile(gameData, target);

        gameLogService.append(gameData, GameLog.cardThen(card, " is exiled by the champion ability."));
        // A champion that phased out hasn't left, so its linked ability still returns the card (CR 702.26d).
        if (source != null || gameData.findPhasedOutPermanent(context.sourcePermanentId()) != null) {
            for (PendingExileReturn exileReturn : PendingExileReturn.ofEach(leavingCards, ownerId)) {
                gameData.addExileReturnOnPermanentLeave(context.sourcePermanentId(),
                        exileReturn.throughLeavesAbility(true));
            }
        }

        permanentRemovalService.removeOrphanedAuras(gameData);

        // "When a creature is championed with this permanent" (Mistbind Clique).
        if (source != null) {
            gameData.rulesEvents.occur(new ActionEvent.Championed(source, context.controllerId()));
        }
    }

    /**
     * The champion ability's controller exiled nothing, so the champion is sacrificed (CR 702.72a). With the champion
     * gone already nothing is sacrificed, and nothing after this may stop the answer to be applied again.
     */
    private void championDeclined(GameData gameData, PermanentChoiceContext.ChampionCreature context) {
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        if (source != null) {
            destructionSupport.sacrificeAndLog(gameData, source, context.controllerId());
            gameLogService.append(gameData, GameLog.cardThen(source.getCard(),
                    ": its controller did not champion a creature."));
        } else {
            gameData.deathReplacementsCanRerunEffect = false;
        }
    }

    private void putOnTop(GameData gameData, UUID chosenPermanentId) {
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenPermanentId);
        if (permanentRemovalService.removePermanentTo(gameData, chosen, Destination.libraryTop())) {
            gameLogService.append(gameData,
                    GameLog.cardThen(chosen.getCard(), " is put on top of its owner's library."));
            log.info("Game {} - {} put on top of library (chosen)", gameData.id, chosen.getCard().getName());
        }

        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    private void soulbond(GameData gameData, UUID partnerPermanentId,
                          PermanentChoiceContext.SoulbondChoosePartner context) {
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        Permanent partner = gameQueryService.findPermanentById(gameData, partnerPermanentId);
        if (source == null || partner == null
                || !soulbondSupport.isUnpairedCreature(gameData, source)
                || !soulbondSupport.isUnpairedCreature(gameData, partner)) {
            return;
        }
        UUID sourceController = gameQueryService.findPermanentController(gameData, source.getId());
        UUID partnerController = gameQueryService.findPermanentController(gameData, partner.getId());
        if (!context.controllerId().equals(sourceController) || !context.controllerId().equals(partnerController)) {
            return;
        }
        soulbondSupport.pair(gameData, source, partner);
    }

    private void blight(GameData gameData, UUID permanentId, PermanentChoiceContext.BlightCreatureChoice context) {
        Permanent creature = gameQueryService.findPermanentById(gameData, permanentId);
        StackEntry sourceEntry = new StackEntry(
                StackEntryType.ACTIVATED_ABILITY,
                context.sourceCard(),
                context.controllerId(),
                context.sourceCard().getName() + "'s ability",
                new ArrayList<>(),
                0,
                context.sourcePermanentId());
        blightEffectHandler.placeCountersAndQueueThen(gameData, sourceEntry, creature, context.effect(),
                context.controllerId());
    }

    private void attackChosenTarget(GameData gameData, UUID attackTargetId,
                                    PermanentChoiceContext.ChosenPermanentAttackTarget context) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, context.permanentId());
        boolean legalForRestrictedChoice =
                currentAttackTargetIds(gameData, context.requiredAttackingPlayerId()).contains(attackTargetId);
        if (permanent != null && gameQueryService.isCreature(gameData, permanent) && legalForRestrictedChoice) {
            permanent.enterAttacking(true);
            permanent.setAttackTarget(attackTargetId);
        }
    }

    private Set<UUID> currentAttackTargetIds(GameData gameData, UUID attackingPlayerId) {
        Set<UUID> attackTargetIds = new LinkedHashSet<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of())) {
            if (permanent.isAttacking() && permanent.getAttackTarget() != null) {
                attackTargetIds.add(permanent.getAttackTarget());
            }
        }
        return attackTargetIds;
    }

    private void reselectAttackTarget(GameData gameData, UUID attackTargetId,
                                      PermanentChoiceContext.ReselectAttackingCreatureTarget context) {
        Permanent attacker = gameQueryService.findPermanentById(gameData, context.permanentId());
        UUID attackerControllerId = attacker == null
                ? null : gameQueryService.findPermanentController(gameData, attacker.getId());
        boolean validTarget = attackerControllerId != null
                && attackTargetId != null
                && !attackerControllerId.equals(attackTargetId)
                && attackLegalityService.getValidReselectionTargetIds(gameData, attackerControllerId)
                .contains(attackTargetId);
        if (attacker != null && attacker.isAttacking()
                && gameQueryService.isCreature(gameData, attacker) && validTarget) {
            attacker.setAttackTargetReselected(true);
            attacker.setAttackTarget(attackTargetId);
        }
    }
}
