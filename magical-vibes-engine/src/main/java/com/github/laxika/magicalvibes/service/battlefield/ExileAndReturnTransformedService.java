package com.github.laxika.magicalvibes.service.battlefield;

import java.util.Set;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * "Exile this permanent, then return it to the battlefield transformed under its owner's control."
 * The returned permanent is a brand-new object built from the original card and flipped to its back
 * face — Kytheon, Hero of Akros (at end of combat) and Jace, Vryn's Prodigy (immediately, on
 * resolution) both land here, so the exile-and-return step lives in one place rather than being
 * re-derived per timing.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExileAndReturnTransformedService {

    private final PermanentRemovalService permanentRemovalService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final CreatureControlService creatureControlService;
    private final PlayerInputService playerInputService;

    /**
     * Exiles the given permanent and immediately returns it transformed, each double-faced card of a melded or merged
     * one. A single-faced card stays in exile. No-op when the permanent has already left the battlefield.
     *
     * @return {@code true} when a card was exiled that could return — the "if you do" condition
     *         callers such as Liliana, Heretical Healer hang their rider on. A replacement effect
     *         may keep the physical card in exile instead of allowing it to return.
     */
    public boolean exileAndReturnTransformed(GameData gameData, UUID permanentId) {
        return exileAndReturn(gameData, permanentId, true, false);
    }

    /**
     * Exiles the permanent and returns it transformed, optionally under its current controller's
     * control instead of its owner's control.
     */
    public boolean exileAndReturnTransformed(GameData gameData, UUID permanentId,
                                             boolean underControllerControl) {
        return exileAndReturn(gameData, permanentId, true, underControllerControl);
    }

    /** Returns under the ability controller's control when the effect specifies "your control". */
    public boolean exileAndReturnTransformed(GameData gameData, UUID permanentId,
                                             boolean underControllerControl, UUID abilityControllerId) {
        return exileAndReturn(gameData, permanentId, true, underControllerControl, abilityControllerId);
    }

    public boolean exileAndReturnFront(GameData gameData, UUID permanentId) {
        return exileAndReturn(gameData, permanentId, false, false);
    }

    private boolean exileAndReturn(GameData gameData, UUID permanentId, boolean transformed,
                                   boolean underControllerControl) {
        return exileAndReturn(gameData, permanentId, transformed, underControllerControl, null);
    }

    private boolean exileAndReturn(GameData gameData, UUID permanentId, boolean transformed,
                                   boolean underControllerControl, UUID abilityControllerId) {
        Permanent perm = null;
        UUID controllerId = null;
        for (Map.Entry<UUID, List<Permanent>> entry : gameData.playerBattlefields.entrySet()) {
            for (Permanent p : entry.getValue()) {
                if (p.getId().equals(permanentId)) {
                    perm = p;
                    controllerId = entry.getKey();
                    break;
                }
            }
            if (perm != null) break;
        }
        if (perm == null) return false;

        // Every card a melded or merged permanent was returns the same way (CR 713.8c, 731.3c); a token ceases to exist.
        List<Card> leavingCards = perm.cardsLeavingBattlefield();
        boolean returningTransformed = transformed && !perm.isTransformed();
        if (!permanentRemovalService.removePermanentToExile(gameData, perm)) return false;

        boolean exiled = false;
        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        List<Permanent> entered = new ArrayList<>();
        for (Card card : leavingCards) {
            // A single-faced card can't return transformed (Mirror Image copying Nicol Bolas): it stays in exile.
            if (card.isToken() || returningTransformed && card.getBackFaceCard() == null) continue;
            // Removed from exile immediately: it returns right away.
            if (!gameData.removeFromExile(card.getId())) continue;
            exiled = true;

            Permanent returning = new Permanent(card, Zone.EXILE);
            returning.setCard(returningTransformed ? card.getBackFaceCard() : card);
            returning.setTransformed(returningTransformed);
            returning.setSummoningSick(true);
            returning.setEnteredFromExile(true);
            UUID returnControllerId = !underControllerControl
                    ? card.getOwnerId() != null ? card.getOwnerId() : controllerId
                    : abilityControllerId != null ? abilityControllerId : controllerId;
            battlefieldEntryService.putPermanentOntoBattlefield(
                    gameData, returnControllerId, returning, enterTappedTypes, List.copyOf(entered));
            if (gameQueryService.findPermanentById(gameData, returning.getId()) == null) continue;
            entered.add(returning);

            if (underControllerControl && card.getOwnerId() != null
                    && !card.getOwnerId().equals(returnControllerId)) {
                gameData.stolenCreatures.put(returning.getId(), card.getOwnerId());
                creatureControlService.applyControlEffect(gameData, returnControllerId, returning,
                        new GainControlOfTargetEffect(Duration.PERMANENT),
                        Duration.PERMANENT, null, FaceDownVisibility.ref(gameData, card).renderPublic());
            }
        }
        for (Permanent returned : entered) {
            battlefieldEntryService.processEntry(gameData, returned);
            Card card = returned.getOriginalCard();
            gameLogService.append(gameData, returningTransformed
                    ? GameLog.cardTextCard(card, " is exiled and returns transformed as ", returned.getCard(), ".")
                    : GameLog.cardThen(card, " is exiled and returns front face up."));
            log.info("Game {} - {} exiled and returned as {}",
                    gameData.id, card.getName(), returned.getCard().getName());
        }
        return exiled;
    }

    /**
     * Exiles a graveyard-cast spell and immediately returns its physical card transformed under
     * its owner's control.
     *
     * @param enterWithCounter counter placed on the returned permanent, or {@code null} for none
     * @return {@code true} when the spell had a back face and its physical card was exiled. A
     *         replacement effect may prevent it from entering transformed.
     */
    public boolean exileSpellAndReturnTransformed(GameData gameData, StackEntry entry,
                                                  CounterType enterWithCounter) {
        if (entry.getSourceZone() != Zone.GRAVEYARD) return false;

        Card originalCard = entry.getPhysicalCard();
        Card transformedFace = originalCard.getBackFaceCard();
        if (transformedFace == null) return false;

        UUID ownerId = entry.getOwnerId();
        gameData.addToExile(ownerId, originalCard);
        gameData.removeFromExile(originalCard.getId());

        Permanent newPerm = new Permanent(originalCard);
        newPerm.setCard(transformedFace);
        newPerm.setTransformed(true);
        newPerm.setSummoningSick(true);
        newPerm.setCastFromZone(Zone.GRAVEYARD);
        newPerm.setEnteredFromGraveyardOwnerId(ownerId);
        if (enterWithCounter != null) {
            newPerm.enterWithCounters(enterWithCounter, 1);
        }

        battlefieldEntryService.putPermanentOntoBattlefield(gameData, ownerId, newPerm);
        if (gameQueryService.findPermanentById(gameData, newPerm.getId()) == null) {
            return true;
        }

        battlefieldEntryService.processEntry(gameData, newPerm);

        gameLogService.append(gameData, GameLog.cardTextCard(originalCard,
                " is exiled and returns transformed as ", transformedFace,
                " under its owner's control."));
        log.info("Game {} - {} exiled and returned transformed as {}",
                gameData.id, originalCard.getName(), transformedFace.getName());
        return true;
    }

    /** Returns a crafted source card from exile to its owner's battlefield transformed. */
    public boolean returnTransformedFromExile(GameData gameData, UUID cardId, UUID oldSourcePermanentId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled == null) {
            return false;
        }

        Card originalCard = exiled.card();
        Card backFace = originalCard.getBackFaceCard();
        if (backFace == null) {
            return false;
        }

        UUID ownerId = exiled.ownerId();
        ChooseCardTypeOnEnterEffect cardTypeChoice = backFace.getStaticEffects().stream()
                .filter(ChooseCardTypeOnEnterEffect.class::isInstance)
                .map(ChooseCardTypeOnEnterEffect.class::cast)
                .filter(ChooseCardTypeOnEnterEffect::sharedWithCraftMaterials)
                .findFirst()
                .orElse(null);
        List<CardType> sharedCardTypes = cardTypeChoice == null
                ? List.of() : sharedCraftCardTypes(gameData, oldSourcePermanentId);
        gameData.removeFromExile(cardId);

        Permanent newPerm = new Permanent(originalCard);
        newPerm.setCard(backFace);
        newPerm.setTransformed(true);
        gameData.transferCardsExiledByPermanent(oldSourcePermanentId, newPerm.getId());

        if (cardTypeChoice != null && !sharedCardTypes.isEmpty()) {
            playerInputService.beginCraftedCardTypeOnEnterChoice(
                    gameData, ownerId, newPerm, sharedCardTypes);
            return true;
        }

        completeCraftedTransformAfterCardTypeChoice(gameData, ownerId, newPerm);
        return true;
    }

    public void completeCraftedTransformAfterCardTypeChoice(GameData gameData, UUID controllerId,
                                                            Permanent newPerm) {
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, newPerm);
        if (gameQueryService.findPermanentById(gameData, newPerm.getId()) == null) {
            return;
        }
        battlefieldEntryService.processEntry(gameData, newPerm);
        Card originalCard = newPerm.getOriginalCard();
        Card backFace = newPerm.getCard();
        gameLogService.append(gameData, GameLog.cardTextCard(originalCard,
                " returns transformed from exile as ", backFace, "."));
        log.info("Game {} - {} returns transformed from exile as {}",
                gameData.id, originalCard.getName(), backFace.getName());
    }

    /** The card types shared by the exiled cards used to craft it, the craft cost's exiles only (CR 702.167c). */
    private List<CardType> sharedCraftCardTypes(GameData gameData, UUID sourcePermanentId) {
        List<ExiledCardEntry> materials = gameData.exiledCards.stream()
                .filter(entry -> sourcePermanentId.equals(entry.sourcePermanentId())
                        && CardSubject.ExiledWithSource.CRAFT.equals(entry.abilityLink()))
                .toList();
        return Arrays.stream(CardType.values())
                .filter(type -> {
                    for (int first = 0; first < materials.size(); first++) {
                        for (int second = first + 1; second < materials.size(); second++) {
                            if (gameQueryService.cardHasType(materials.get(first).card(), type, gameData,
                                    materials.get(first).ownerId())
                                    && gameQueryService.cardHasType(materials.get(second).card(), type,
                                    gameData, materials.get(second).ownerId())) {
                                return true;
                            }
                        }
                    }
                    return false;
                })
                .toList();
    }
}
