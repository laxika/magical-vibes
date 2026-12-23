package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.EnterBattlefieldOnDiscardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.YouAndOpponentChooseCardNamesOnEnterEffect;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Coordinates permanent placement, as-entry interactions, and enter-the-battlefield trigger collection.
 *
 * <p>The public methods remain as a compatibility boundary while the rules-sensitive phases are owned
 * by focused collaborators.
 */
@Component
public class BattlefieldEntryService {

    private final BattlefieldPlacementService placementService;
    private final AsEntersInteractionService interactionService;
    private final EtbTriggerService triggerService;
    private final PlayerInputService playerInputService;
    @Autowired
    @Lazy
    private SagaChapterService sagaChapterService;

    @Autowired
    public BattlefieldEntryService(BattlefieldPlacementService placementService,
                                   AsEntersInteractionService interactionService,
                                   EtbTriggerService triggerService,
                                   PlayerInputService playerInputService) {
        this.placementService = placementService;
        this.interactionService = interactionService;
        this.triggerService = triggerService;
        this.playerInputService = playerInputService;
    }

    public BattlefieldEntryService(BattlefieldPlacementService placementService,
                                   AsEntersInteractionService interactionService,
                                   EtbTriggerService triggerService) {
        this(placementService, interactionService, triggerService, null);
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent) {
        place(gameData, controllerId, permanent, placementService.snapshotEnterTappedTypes(gameData),
                List.of(), 0, false, List.of());
    }

    /**
     * Puts {@code permanent}, entering alone, onto the battlefield and runs its entry ({@link #processEntry}). This is
     * the way to put one permanent there: {@code putPermanentOntoBattlefield} only places it, and its caller then owes
     * the rest. What the instruction gives it (tapped, attached, counters) is set before the call. Permanents entering
     * together are all placed first, then given to {@link BattlefieldEntryBatchSupport#processEntries}.
     */
    public void enterBattlefield(GameData gameData, UUID controllerId, Permanent permanent) {
        putPermanentOntoBattlefield(gameData, controllerId, permanent);
        processEntry(gameData, permanent);
    }

    /**
     * Runs the entry of a permanent just placed: its as-enters choices, a Saga's first lore counter, then the enter
     * abilities of every permanent that sees it (CR 603.6a), whatever its card types are and under the player who
     * controls it now. Does nothing for one that isn't on the battlefield: its entry was replaced, or waits for a
     * choice whose answer runs it.
     */
    public void processEntry(GameData gameData, Permanent permanent) {
        UUID controllerId = controllerOnBattlefield(gameData, permanent);
        if (controllerId == null) {
            return;
        }
        Card card = permanent.getCard();
        if (permanent.isFaceDown()) {
            triggerService.processFaceDownCreatureETBTriggers(gameData, controllerId, card);
            return;
        }
        if (card.hasType(CardType.LAND) && !card.hasType(CardType.CREATURE)) {
            triggerService.processLandETBEffects(gameData, controllerId, card);
        } else {
            interactionService.handleCreatureEnteredBattlefield(gameData, controllerId, card, null, false);
        }
    }

    private static UUID controllerOnBattlefield(GameData gameData, Permanent permanent) {
        for (Map.Entry<UUID, List<Permanent>> battlefield : gameData.playerBattlefields.entrySet()) {
            if (battlefield.getValue().stream().anyMatch(other -> other.getId().equals(permanent.getId()))) {
                return battlefield.getKey();
            }
        }
        return null;
    }

    public void putLandOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                       Zone landPlayZone) {
        permanent.setEnteredFromZone(landPlayZone);
        if (beginLandCardNameChoice(gameData, controllerId, permanent, landPlayZone)) {
            return;
        }
        placementService.place(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                placementService.snapshotEnterTappedTypes(gameData), List.of(), 0, false, List.of(),
                0, null, null, landPlayZone, null));
        if (!gameData.interaction.isAwaitingInput() && !permanent.isFaceDown()
                && permanent.getCard() != null && permanent.getCard().isSaga()) {
            sagaChapterService.initializeSaga(gameData, permanent, permanent.getCard(), controllerId);
        }
    }

    private boolean beginLandCardNameChoice(GameData gameData, UUID controllerId,
                                            Permanent permanent, Zone landPlayZone) {
        if (permanent.getCard() == null || permanent.isFaceDown() || permanent.getChosenName() != null) {
            return false;
        }
        ChooseCardNameOnEnterEffect effect = permanent.getCard().getStaticEffects()
                .stream().filter(ChooseCardNameOnEnterEffect.class::isInstance)
                .map(ChooseCardNameOnEnterEffect.class::cast).findFirst().orElse(null);
        if (effect != null) {
            AsEntersPlayerChoiceSupport.chooseIfForced(gameData, controllerId, permanent);
        }
        return effect != null && effect.handAccess() == ChooseCardNameOnEnterEffect.HandAccess.NONE
                && playerInputService.beginCardNameChoice(gameData, controllerId,
                permanent.getCard(), effect.excludedTypes(), false, effect.nonbasicLandOnly(),
                permanent.getAttachedTo(), effect.requiredType(), landPlayZone, permanent);
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            Set<CardType> enterTappedTypes) {
        place(gameData, controllerId, permanent, enterTappedTypes, List.of(), 0, false, List.of());
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered) {
        place(gameData, controllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                0, false, List.of());
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered,
                                            EnterWithCountersEffect enterWithCounters) {
        placementService.place(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                enterTappedTypes, simultaneouslyEntered, 0, false, List.of(), null, enterWithCounters));
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            int xValue, boolean kicked) {
        place(gameData, controllerId, permanent, placementService.snapshotEnterTappedTypes(gameData),
                List.of(), xValue, kicked, List.of());
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            int xValue, boolean kicked, StackEntry stackEntry) {
        place(gameData, controllerId, permanent, placementService.snapshotEnterTappedTypes(gameData),
                List.of(), xValue, kicked, List.of(), 0, stackEntry);
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            int xValue, boolean kicked, List<String> repeatedAdditionalCosts) {
        place(gameData, controllerId, permanent, placementService.snapshotEnterTappedTypes(gameData),
                List.of(), xValue, kicked, repeatedAdditionalCosts, 0);
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            int xValue, boolean kicked, List<String> repeatedAdditionalCosts,
                                            int convokeCreatureCount) {
        place(gameData, controllerId, permanent, placementService.snapshotEnterTappedTypes(gameData),
                List.of(), xValue, kicked, repeatedAdditionalCosts, convokeCreatureCount);
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            int xValue, boolean kicked, List<String> repeatedAdditionalCosts,
                                            int convokeCreatureCount, StackEntry sourceStackEntry) {
        place(gameData, controllerId, permanent, placementService.snapshotEnterTappedTypes(gameData),
                List.of(), xValue, kicked, repeatedAdditionalCosts, convokeCreatureCount, sourceStackEntry);
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered,
                                            int xValue, boolean kicked) {
        place(gameData, controllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                xValue, kicked, List.of());
    }

    public void putPermanentOntoBattlefield(GameData gameData, UUID controllerId, Permanent permanent,
                                            Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered,
                                            int xValue, boolean kicked, List<String> repeatedAdditionalCosts) {
        place(gameData, controllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                xValue, kicked, repeatedAdditionalCosts);
    }

    public void putPermanentOntoBattlefieldFromOpponentDiscard(GameData gameData, UUID controllerId,
                                                               Permanent permanent) {
        EnterBattlefieldOnDiscardEffect replacement = permanent.getCard().getStaticEffects(Zone.HAND).stream()
                .filter(EnterBattlefieldOnDiscardEffect.class::isInstance)
                .map(EnterBattlefieldOnDiscardEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing discard replacement effect"));
        placementService.place(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                placementService.snapshotEnterTappedTypes(gameData), List.of(), 0, false, List.of(), replacement));
    }

    private void place(GameData gameData, UUID controllerId, Permanent permanent,
                       Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered,
                       int xValue, boolean kicked, List<String> repeatedAdditionalCosts) {
        place(gameData, controllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                xValue, kicked, repeatedAdditionalCosts, 0, null);
    }

    private void place(GameData gameData, UUID controllerId, Permanent permanent,
                       Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered,
                       int xValue, boolean kicked, List<String> repeatedAdditionalCosts,
                       int convokeCreatureCount) {
        place(gameData, controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, convokeCreatureCount, null);
    }

    private void place(GameData gameData, UUID controllerId, Permanent permanent,
                       Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered,
                       int xValue, boolean kicked, List<String> repeatedAdditionalCosts,
                       int convokeCreatureCount, StackEntry sourceStackEntry) {
        if (beginNativeCardNameChoice(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                enterTappedTypes, simultaneouslyEntered, xValue, kicked, repeatedAdditionalCosts))) return;
        placementService.place(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                enterTappedTypes, simultaneouslyEntered, xValue, kicked, repeatedAdditionalCosts,
                convokeCreatureCount, null, null, null, sourceStackEntry));
    }

    /** Collects names before entry, including when a physical card is still in a revealed library. */
    public boolean beginNativeCardNameChoice(GameData gameData, BattlefieldEntryRequest request) {
        UUID controllerId = request.controllerId();
        Permanent permanent = request.permanent();
        if (beginLandCardNameChoice(gameData, controllerId, permanent, null)) return true;
        boolean needsDualNameChoice = permanent.getCard() != null
                && permanent.getChosenName() == null
                && permanent.getCard().getStaticEffects().stream()
                .anyMatch(YouAndOpponentChooseCardNamesOnEnterEffect.class::isInstance);
        if (needsDualNameChoice) {
            if (playerInputService == null) {
                throw new IllegalStateException("Card-name choice service is unavailable");
            }
            playerInputService.beginDualCardNameChoice(gameData,
                    new ChoiceContext.DualCardNameChoice(
                            permanent.getCard(), controllerId, controllerId, null));
            return true;
        }
        return false;
    }

    public UUID resolveEnteringController(GameData gameData, UUID controllerId, Permanent permanent) {
        return placementService.resolveEnteringController(gameData, controllerId, permanent);
    }

    public Set<CardType> snapshotEnterTappedTypes(GameData gameData) {
        return placementService.snapshotEnterTappedTypes(gameData);
    }

    public void completeSacrificePermanentToEnter(
            GameData gameData, UUID controllerId, Permanent permanent, boolean sacrificed) {
        placementService.completeSacrificePermanentToEnter(gameData, controllerId, permanent, sacrificed);
    }

    public void completeLandCasualtyToEnter(
            GameData gameData, UUID controllerId, Permanent permanent, boolean sacrificed) {
        placementService.completeLandCasualtyToEnter(gameData, controllerId, permanent, sacrificed);
    }

    public void completeSacrificePermanentsToEnter(
            GameData gameData, UUID controllerId, Permanent permanent, boolean sacrificed) {
        placementService.completeSacrificePermanentsToEnter(
                gameData, controllerId, permanent, sacrificed);
    }

    public void completeDiscardCardToEnter(
            GameData gameData, UUID controllerId, Permanent permanent, boolean discarded) {
        placementService.completeDiscardCardToEnter(gameData, controllerId, permanent, discarded);
    }

    public boolean permanentWouldHaveSubtype(
            GameData gameData, Permanent entering, UUID controllerId, CardSubtype subtype) {
        return placementService.permanentWouldHaveSubtype(
                gameData, entering, controllerId, List.of(), subtype);
    }

    public boolean permanentWouldHaveSubtype(
            GameData gameData, Permanent entering, UUID controllerId,
            List<Permanent> simultaneouslyEntered, CardSubtype subtype) {
        return placementService.permanentWouldHaveSubtype(
                gameData, entering, controllerId, simultaneouslyEntered, subtype);
    }

    /** See {@link AsEntersInteractionService#beginPlayerChoiceAsEnters}. */
    public boolean beginPlayerChoiceAsEnters(GameData gameData, UUID controllerId, Card card,
                                               Permanent enteringPermanent, UUID targetId, boolean wasCastFromHand,
                                               int etbMode, int xValue, boolean kicked, List<UUID> targetIds,
                                               List<String> repeatedAdditionalCosts, List<UUID> convokeCreatureIds) {
        return interactionService.beginPlayerChoiceAsEnters(gameData, controllerId, card, enteringPermanent,
                targetId, wasCastFromHand, etbMode, xValue, kicked, targetIds, repeatedAdditionalCosts,
                convokeCreatureIds);
    }

    /** See {@link AsEntersInteractionService#beginPermanentChoiceAsEnters}. */
    public boolean beginPermanentChoiceAsEnters(GameData gameData, UUID controllerId, Card card,
                                                Permanent enteringPermanent, UUID targetId, boolean wasCastFromHand,
                                                int etbMode, int xValue, boolean kicked, List<UUID> targetIds,
                                                List<String> repeatedAdditionalCosts, List<UUID> convokeCreatureIds) {
        return interactionService.beginPermanentChoiceAsEnters(gameData, controllerId, card, enteringPermanent,
                targetId, wasCastFromHand, etbMode, xValue, kicked, targetIds, repeatedAdditionalCosts,
                convokeCreatureIds);
    }

    public void handleCreatureEnteredBattlefield(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand) {
        interactionService.handleCreatureEnteredBattlefield(
                gameData, controllerId, card, targetId, wasCastFromHand);
    }

    public void handleCreatureEnteredBattlefield(
            GameData gameData, UUID controllerId, Card card, UUID targetId,
            boolean wasCastFromHand, int etbMode) {
        interactionService.handleCreatureEnteredBattlefield(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode);
    }

    public void handleCreatureEnteredBattlefield(
            GameData gameData, UUID controllerId, Card card, UUID targetId,
            boolean wasCastFromHand, int etbMode, boolean kicked) {
        interactionService.handleCreatureEnteredBattlefield(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode, kicked);
    }

    public void handleCreatureEnteredBattlefield(
            GameData gameData, UUID controllerId, Card card, UUID targetId,
            boolean wasCastFromHand, int etbMode, boolean kicked, List<UUID> targetIds) {
        interactionService.handleCreatureEnteredBattlefield(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode, kicked, targetIds);
    }

    public void handleCreatureEnteredBattlefield(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand,
            int etbMode, int xValue, boolean kicked, List<UUID> targetIds) {
        interactionService.handleCreatureEnteredBattlefield(
                gameData, controllerId, card, targetId, wasCastFromHand,
                etbMode, xValue, kicked, targetIds);
    }

    public void handleCreatureEnteredBattlefield(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand,
            int etbMode, int xValue, boolean kicked, List<UUID> targetIds,
            List<String> repeatedAdditionalCosts) {
        interactionService.handleCreatureEnteredBattlefield(
                gameData, controllerId, card, targetId, wasCastFromHand,
                etbMode, xValue, kicked, targetIds, repeatedAdditionalCosts);
    }

    public void handleCreatureEnteredBattlefield(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand,
            int etbMode, int xValue, boolean kicked, List<UUID> targetIds,
            List<String> repeatedAdditionalCosts, List<UUID> convokeCreatureIds) {
        interactionService.handleCreatureEnteredBattlefield(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode, xValue, kicked,
                targetIds, repeatedAdditionalCosts, convokeCreatureIds);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand) {
        triggerService.processCreatureETBEffects(gameData, controllerId, card, targetId, wasCastFromHand);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId,
            boolean wasCastFromHand, List<UUID> targetIds) {
        triggerService.processCreatureETBEffects(
                gameData, controllerId, card, targetId, wasCastFromHand, targetIds);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId,
            boolean wasCastFromHand, int etbMode) {
        triggerService.processCreatureETBEffects(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId,
            boolean wasCastFromHand, int etbMode, boolean kicked) {
        triggerService.processCreatureETBEffects(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode, kicked);
    }

    public void processLandETBEffects(GameData gameData, UUID controllerId, Card card) {
        triggerService.processLandETBEffects(gameData, controllerId, card);
    }

    /** Goes on with a land's entry after its "or it enters tapped" question ({@link EtbTriggerService}). */
    public void processAnsweredLandEntry(GameData gameData, PendingMayAbility answered) {
        triggerService.processAnsweredLandEntry(gameData, answered);
    }

    public void processFaceDownCreatureETBTriggers(GameData gameData, UUID controllerId, Card card) {
        triggerService.processFaceDownCreatureETBTriggers(gameData, controllerId, card);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand,
            int etbMode, boolean kicked, List<UUID> targetIds) {
        triggerService.processCreatureETBEffects(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode, kicked, targetIds);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand,
            int etbMode, int xValue, boolean kicked, List<UUID> targetIds) {
        triggerService.processCreatureETBEffects(
                gameData, controllerId, card, targetId, wasCastFromHand,
                etbMode, xValue, kicked, targetIds);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand,
            int etbMode, int xValue, boolean kicked, List<UUID> targetIds,
            List<String> repeatedAdditionalCosts) {
        triggerService.processCreatureETBEffects(
                gameData, controllerId, card, targetId, wasCastFromHand,
                etbMode, xValue, kicked, targetIds, repeatedAdditionalCosts);
    }

    public void processCreatureETBEffects(
            GameData gameData, UUID controllerId, Card card, UUID targetId, boolean wasCastFromHand,
            int etbMode, int xValue, boolean kicked, List<UUID> targetIds,
            List<String> repeatedAdditionalCosts, List<UUID> convokeCreatureIds) {
        triggerService.processCreatureETBEffects(
                gameData, controllerId, card, targetId, wasCastFromHand, etbMode, xValue, kicked,
                targetIds, repeatedAdditionalCosts, convokeCreatureIds);
    }
}
