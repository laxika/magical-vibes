package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ExchangeTextBoxesEffect;
import com.github.laxika.magicalvibes.model.effect.PutPhylacteryCounterOnTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.entryfx.UpgradeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceBattlefieldHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A choice made as a permanent enters the battlefield, before its entry abilities apply:
 * <ul>
 *   <li>the creature, permanent, player or nonland permanent the entering permanent notes (an Upgrade's covered
 *       artifact, a phylactery's artifact; the controller's own id declines an optional nonland choice), or the
 *       creature its Equipment attaches to (nothing is attached when that is no longer legal). Then the entering
 *       permanent's entry abilities go on (a chosen creature whose text boxes may be exchanged first asks that, and
 *       nothing more is ended here, {@link Epilogue#NONE});</li>
 *   <li>the untapped land sacrificed so that a land enters (Balduvian Trading Post) or the permanent sacrificed for a
 *       land's casualty; the controller's own id declines. A sacrifice runs with a creature's competing death
 *       replacements asked first (CR 616.1).</li>
 * </ul>
 * Each ends with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS} when nothing more is asked ({@link Epilogue#NONE} when the
 * entry abilities asked something); a declined or completed sacrifice to enter always ends with it. An entering
 * permanent or chosen permanent that is gone, or a chosen permanent the choice can't take, is refused and the prompt
 * stays.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AsEntersChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final PermanentChoiceBattlefieldHandlerService battlefieldHandler;
    private final UpgradeSupport upgradeSupport;
    private final PermanentCounterSupport permanentCounterSupport;
    private final EquipSupport equipSupport;
    private final DurationClock durationClock;
    private final DestructionSupport destructionSupport;
    private final PermanentRemovalService permanentRemovalService;
    private final ObjectProvider<AttachmentTriggers> attachmentTriggers;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.ChooseCreatureAsEnter.class,
                PermanentChoiceContext.ChoosePermanentAsEnter.class,
                PermanentChoiceContext.ChoosePlayerAsEnter.class,
                PermanentChoiceContext.ChooseNonlandPermanentAsEnter.class,
                PermanentChoiceContext.ChooseEquipmentToAttachAsEnter.class,
                PermanentChoiceContext.SacrificePermanentToEnter.class,
                PermanentChoiceContext.LandCasualty.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.ChooseCreatureAsEnter ctx -> {
                requireEntering(gameData, ctx.enteringPermanentId());
                if (gameQueryService.findPermanentById(gameData, chosenId) == null) {
                    throw new IllegalStateException("Chosen creature no longer exists");
                }
            }
            case PermanentChoiceContext.ChoosePermanentAsEnter ctx -> {
                requireEntering(gameData, ctx.enteringPermanentId());
                if (gameQueryService.findPermanentById(gameData, chosenId) == null) {
                    throw new IllegalStateException("Chosen permanent no longer exists");
                }
            }
            case PermanentChoiceContext.ChoosePlayerAsEnter ctx ->
                    battlefieldHandler.validateChosenPlayersAsEnter(gameData, List.of(chosenId), ctx);
            case PermanentChoiceContext.ChooseNonlandPermanentAsEnter ctx -> checkNonlandChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.SacrificePermanentToEnter ctx -> requireSacrifice(gameData, chosenId,
                    ctx.controllerId());
            case PermanentChoiceContext.LandCasualty ctx -> requireSacrifice(gameData, chosenId, ctx.controllerId());
            default -> {
            }
        }
    }

    private Permanent requireEntering(GameData gameData, UUID enteringPermanentId) {
        Permanent entering = gameQueryService.findPermanentById(gameData, enteringPermanentId);
        if (entering == null) {
            throw new IllegalStateException("Entering permanent no longer exists");
        }
        return entering;
    }

    private void requireSacrifice(GameData gameData, UUID chosenId, UUID controllerId) {
        if (!controllerId.equals(chosenId) && gameQueryService.findPermanentById(gameData, chosenId) == null) {
            throw new IllegalStateException("Target permanent no longer exists");
        }
    }

    /**
     * An Upgrade's choice must be an artifact it can cover, a phylactery's an artifact the controller controls, and any
     * other choice a nonland permanent other than the entering one, unless the controller declined with their own id.
     */
    private void checkNonlandChoice(GameData gameData, UUID chosenId,
                                    PermanentChoiceContext.ChooseNonlandPermanentAsEnter context) {
        Permanent entering = requireEntering(gameData, context.enteringPermanentId());
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenId);
        if (upgradeSupport.isUpgrade(context.card())) {
            if (!upgradeSupport.isValidCoveredArtifact(gameData, context.controllerId(), entering, chosen)) {
                throw new IllegalStateException("Chosen permanent is not a controlled artifact");
            }
            return;
        }
        if (isPhylacteryChoice(context)) {
            if (chosen == null || !context.controllerId().equals(
                    gameQueryService.findPermanentController(gameData, chosenId))
                    || !gameQueryService.isArtifact(gameData, chosen)) {
                throw new IllegalStateException("Chosen permanent is not an artifact you control");
            }
            return;
        }
        if (chosenId.equals(context.controllerId())) {
            return;
        }
        if (chosen == null || chosen.getId().equals(entering.getId())
                || gameQueryService.isLand(gameData, chosen)) {
            throw new IllegalStateException("Chosen permanent is not a nonland permanent");
        }
    }

    private static boolean isPhylacteryChoice(PermanentChoiceContext.ChooseNonlandPermanentAsEnter context) {
        return context.card().getStaticEffects().stream()
                .anyMatch(PutPhylacteryCounterOnTargetPermanentEffect.class::isInstance);
    }

    @Override
    public boolean killsBeforeChangingAnything(PermanentChoiceContext context, UUID chosenId) {
        return context instanceof PermanentChoiceContext.SacrificePermanentToEnter toEnter
                && !toEnter.controllerId().equals(chosenId)
                || context instanceof PermanentChoiceContext.LandCasualty casualty
                && !casualty.controllerId().equals(chosenId);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.ChooseCreatureAsEnter ctx -> chooseCreature(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChoosePermanentAsEnter ctx -> choosePermanent(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChoosePlayerAsEnter ctx -> {
                battlefieldHandler.recordChosenPlayersAsEnter(gameData, List.of(chosenId), ctx);
                yield endEntry(gameData);
            }
            case PermanentChoiceContext.ChooseNonlandPermanentAsEnter ctx -> chooseNonland(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChooseEquipmentToAttachAsEnter ctx -> attachEquipment(gameData, chosenId, ctx);
            case PermanentChoiceContext.SacrificePermanentToEnter ctx -> sacrificeToEnter(gameData, chosenId, ctx);
            case PermanentChoiceContext.LandCasualty ctx -> landCasualty(gameData, chosenId, ctx);
            default -> throw new IllegalStateException("Not an as-enters choice: " + context);
        };
    }

    /** {@link Epilogue#SBA_MAY_THEN_AUTO_PASS} unless the entry asked something more. */
    private static Epilogue endEntry(GameData gameData) {
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    private Epilogue chooseCreature(GameData gameData, UUID chosenCreatureId,
                                    PermanentChoiceContext.ChooseCreatureAsEnter context) {
        Permanent entering = gameQueryService.findPermanentById(gameData, context.enteringPermanentId());
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenCreatureId);

        entering.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, chosenCreatureId);
        if (entering.getCard().getStaticEffects().stream().anyMatch(ExchangeTextBoxesEffect.class::isInstance)) {
            gameData.pendingMayAbilities.add(new PendingMayAbility(entering.getCard(), context.controllerId(),
                    List.of(new ExchangeTextBoxesEffect()),
                    GameText.plain("Exchange text boxes?"), chosenCreatureId, null, entering.getId()));
            playerInputService.processNextMayAbility(gameData);
            return Epilogue.NONE;
        }

        gameLogService.append(gameData, GameLog.cardTextCard(entering.getCard(), " chooses ", chosen.getCard(), "."));
        log.info("Game {} - {} chooses {}", gameData.id,
                entering.getCard().getName(), chosen.getCard().getName());

        battlefieldEntryService.processCreatureETBEffects(gameData, context.controllerId(), context.card(),
                context.targetId(), context.wasCastFromHand(), context.etbMode(), context.kicked());
        return endEntry(gameData);
    }

    private Epilogue choosePermanent(GameData gameData, UUID chosenPermanentId,
                                     PermanentChoiceContext.ChoosePermanentAsEnter context) {
        Permanent entering = gameQueryService.findPermanentById(gameData, context.enteringPermanentId());
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenPermanentId);

        entering.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, chosenPermanentId);
        gameLogService.append(gameData, GameLog.cardTextCard(entering.getCard(), " chooses ", chosen.getCard(), "."));
        log.info("Game {} - {} chooses {}", gameData.id,
                entering.getCard().getName(), chosen.getCard().getName());
        // An Aura's "as this becomes attached" abilities apply once its choice is made, before its entry abilities
        // (Metamorphic Alteration's copy of the chosen creature).
        attachmentTriggers.getObject().auraEnteredAttached(gameData, entering);

        battlefieldEntryService.processCreatureETBEffects(
                gameData, context.controllerId(), context.card(), context.targetId(), context.wasCastFromHand(),
                context.etbMode(), context.xValue(), context.kicked(), context.targetIds(),
                context.repeatedAdditionalCosts(), context.convokeCreatureIds());
        return endEntry(gameData);
    }

    private Epilogue chooseNonland(GameData gameData, UUID chosenPermanentId,
                                   PermanentChoiceContext.ChooseNonlandPermanentAsEnter context) {
        Permanent entering = gameQueryService.findPermanentById(gameData, context.enteringPermanentId());
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenPermanentId);
        if (upgradeSupport.isUpgrade(context.card())) {
            upgradeSupport.applyUpgrade(gameData, context.controllerId(), entering, chosen);
            return endEntry(gameData);
        }
        if (isPhylacteryChoice(context)) {
            permanentCounterSupport.placeCounterOnPermanentForPlayer(gameData,
                    new StackEntry(context.card(), context.controllerId()), chosen,
                    CounterType.PHYLACTERY, 1, context.controllerId());
        } else if (!chosenPermanentId.equals(context.controllerId())) {
            entering.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, chosenPermanentId);
            gameLogService.append(gameData,
                    GameLog.cardTextCard(entering.getCard(), " chooses ", chosen.getCard(), "."));
            log.info("Game {} - {} chooses {}", gameData.id,
                    entering.getCard().getName(), chosen.getCard().getName());
        }
        battlefieldEntryService.processCreatureETBEffects(
                gameData, context.controllerId(), context.card(), context.targetId(), context.wasCastFromHand(),
                context.etbMode(), context.xValue(), context.kicked(), context.targetIds(),
                context.repeatedAdditionalCosts(), context.convokeCreatureIds());
        return endEntry(gameData);
    }

    private Epilogue attachEquipment(GameData gameData, UUID chosenCreatureId,
                                     PermanentChoiceContext.ChooseEquipmentToAttachAsEnter context) {
        Permanent equipment = gameQueryService.findPermanentById(gameData, context.equipmentPermanentId());
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenCreatureId);
        if (equipment != null && chosen != null && gameQueryService.isCreature(gameData, chosen)
                && equipSupport.canAttachEquipment(gameData, equipment, chosen)) {
            UUID oldAttachedTo = equipment.getAttachedTo();
            durationClock.sourceUnattached(gameData, equipment.getId());
            equipment.setAttachedTo(chosen.getId());
            equipment.setTimestamp(gameData.nextTimestamp());
            equipSupport.applySacrificeOnUnattachIfNeeded(gameData, equipment, oldAttachedTo, chosen.getId());
            equipSupport.notifyEquipmentAttached(gameData, equipment, oldAttachedTo);

            gameLogService.append(gameData,
                    GameLog.cardTextCard(equipment.getCard(), " is attached to ", chosen.getCard(), "."));
        }
        battlefieldEntryService.processCreatureETBEffects(
                gameData, context.controllerId(), context.card(), context.targetId(), context.wasCastFromHand(),
                context.etbMode(), context.xValue(), context.kicked(), context.targetIds(),
                context.repeatedAdditionalCosts(), context.convokeCreatureIds());
        return endEntry(gameData);
    }

    /**
     * "If this land would enter, sacrifice an untapped [land] instead. If you do, put it onto the battlefield. If you
     * don't, put it into its owner's graveyard." (Balduvian Trading Post.) The controller's own player id is offered
     * as the decline option.
     */
    private Epilogue sacrificeToEnter(GameData gameData, UUID chosenId,
                                      PermanentChoiceContext.SacrificePermanentToEnter context) {
        boolean declined = context.controllerId().equals(chosenId);
        if (!declined) {
            sacrifice(gameData, chosenId, context.controllerId());
        }
        battlefieldEntryService.completeSacrificePermanentToEnter(
                gameData, context.controllerId(), context.enteringPermanent(), !declined);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /** A land casualty: declining lets the land enter; paying creates the copy through its conditional entry effect. */
    private Epilogue landCasualty(GameData gameData, UUID chosenId, PermanentChoiceContext.LandCasualty context) {
        boolean declined = context.controllerId().equals(chosenId);
        if (!declined) {
            sacrifice(gameData, chosenId, context.controllerId());
        }
        boolean batchEntry = gameData.pendingBattlefieldEntryRequests.containsKey(
                context.enteringPermanent().getOriginalCard().getId());
        battlefieldEntryService.completeLandCasualtyToEnter(
                gameData, context.controllerId(), context.enteringPermanent(), !declined);
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(context.controllerId(), List.of())
                .contains(context.enteringPermanent());
        if (!batchEntry && !gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(
                    gameData, context.controllerId(), context.enteringPermanent().getCard());
        }
        if (!batchEntry && landEntered) {
            ActionEvents.landPlayed(gameData, context.controllerId(), context.enteringPermanent().getCard());
        }
        return endEntry(gameData);
    }

    private void sacrifice(GameData gameData, UUID permanentId, UUID controllerId) {
        Permanent sacrifice = gameQueryService.findPermanentById(gameData, permanentId);
        destructionSupport.sacrificeAndLog(gameData, sacrifice, controllerId);
        permanentRemovalService.removeOrphanedAuras(gameData);
    }
}
