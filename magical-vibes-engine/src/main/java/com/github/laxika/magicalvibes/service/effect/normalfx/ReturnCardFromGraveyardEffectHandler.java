package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReturnCardFromGraveyardEffectHandler implements NormalEffectHandlerBean {

    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnCardFromGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Map<UUID, UUID> before = new LinkedHashMap<>();
        gameData.playerGraveyards.forEach((ownerId, graveyard) -> graveyard.forEach(card -> before.put(card.getId(),
                ownerId)));
        returnCard(gameData, entry, (ReturnCardFromGraveyardEffect) effect);
        recordReturned(gameData, entry, before);
    }

    /**
     * The step's result: the cards that were in a graveyard before it and are now in a hand (the card) or on the
     * battlefield (the permanent it became, also one of the entry's permanents returned this resolution, read by
     * {@code Subjects.returnedThisResolution()}), and their owners. A card already taken that waits for a choice about its entry is added to the step as it enters.
     */
    private void recordReturned(GameData gameData, StackEntry entry, Map<UUID, UUID> before) {
        Set<UUID> inGraveyards = new HashSet<>();
        gameData.playerGraveyards.values().forEach(graveyard -> graveyard.forEach(card -> inGraveyards.add(card.getId())));
        Set<UUID> inHands = new HashSet<>();
        gameData.playerHands.values().forEach(hand -> hand.forEach(card -> inHands.add(card.getId())));
        Map<UUID, UUID> permanentsByCard = new HashMap<>();
        gameData.forEachPermanent((playerId, permanent) ->
                permanentsByCard.put(permanent.getOriginalCard().getId(), permanent.getId()));
        List<UUID> returned = new ArrayList<>();
        List<UUID> owners = new ArrayList<>();
        List<MovedCard> moved = new ArrayList<>();
        before.forEach((cardId, ownerId) -> {
            if (inGraveyards.contains(cardId)) {
                if (entersWithWaitingBatch(gameData, cardId)) {
                    entry.awaitReturnedEntry(cardId, ownerId);
                }
                return;
            }
            UUID returnedId = inHands.contains(cardId) ? cardId : permanentsByCard.get(cardId);
            if (returnedId != null) {
                returned.add(returnedId);
                owners.add(ownerId);
                if (inHands.contains(cardId)) {
                    moved.add(new MovedCard(cardId, cardId, Zone.HAND, ownerId));
                } else {
                    entry.rememberReturnedPermanent(returnedId);
                }
            } else if (gameData.interaction.isAwaitingInput() && isInNoZone(gameData, cardId)) {
                entry.awaitReturnedEntry(cardId, ownerId);
            }
        });
        entry.recordStep(StepKind.RETURN, StepOutcome.ofObjects(returned, owners, moved));
    }

    /** Whether a card still in its graveyard is part of an entry batch that waits for an as-enters choice. */
    private static boolean entersWithWaitingBatch(GameData gameData, UUID cardId) {
        var batch = gameData.pendingBattlefieldEntryBatch != null
                ? gameData.pendingBattlefieldEntryBatch : gameData.cloneOperation.battlefieldEntryBatch;
        return gameData.interaction.isAwaitingInput() && batch != null
                && Stream.concat(batch.remaining().stream(), batch.ready().stream())
                .anyMatch(member -> member.card().getId().equals(cardId));
    }

    /** Whether a card that isn't in a graveyard, a hand or on the battlefield is in no other zone either. */
    private static boolean isInNoZone(GameData gameData, UUID cardId) {
        return gameData.findExiledCard(cardId) == null
                && gameData.playerDecks.values().stream().flatMap(List::stream)
                .noneMatch(card -> card.getId().equals(cardId))
                && gameData.playerCommandZones.values().stream().flatMap(List::stream)
                .noneMatch(card -> card.getId().equals(cardId));
    }

    private void returnCard(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect e) {
        CardEffect effect = e;
        UUID controllerId = entry.getControllerId();
        UUID sourceCardId = entry.getSourceObjectCardId();

        // No target was chosen for "up to one".
        if (entry.getTargetId() == null
                && (entry.getTargetCardIds() == null || entry.getTargetCardIds().isEmpty())) {
            return;
        }

        graveyardReturnSupport.recordTargetPowerToughnessBeforeReturn(gameData, entry, effect);

        if (e.targetGroup() >= 0) {
            UUID targetCardId = entry.getTargetCardIdsForEffect(effect).stream().findFirst().orElse(null);
            if (targetCardId == null) {
                return;
            }
            graveyardReturnSupport.resolvePreTargetedById(gameData, entry, e, controllerId, sourceCardId, targetCardId);
            return;
        }

        List<UUID> boundTargets = entry.targetsForBoundEffectGroup(effect);
        // A sequence bound to a permanent's target group (Ragnarok: destroy target permanent and
        // return target card) has its card chosen separately as targetCardIds.
        boolean boundToOtherTarget = boundTargets != null && !boundTargets.isEmpty()
                && entry.getTargetCardIds() != null && !entry.getTargetCardIds().isEmpty()
                && !entry.getTargetCardIds().contains(boundTargets.getFirst())
                && gameQueryService.findCardInGraveyardById(gameData, boundTargets.getFirst()) == null;
        if (boundTargets != null && !boundTargets.isEmpty() && !boundToOtherTarget) {
            graveyardReturnSupport.resolvePreTargetedById(
                    gameData, entry, e, controllerId, sourceCardId, boundTargets.getFirst());
            return;
        }

        // Pre-targeted via targetCardIds (from triggered abilities, e.g. Teshar).
        // Combat-damage triggers also use targetId for the damaged player, so the graveyard card
        // target must take precedence when both target fields are present.
        if (entry.getTargetCardIds() != null && !entry.getTargetCardIds().isEmpty()) {
            UUID targetCardId = entry.getTargetCardIdsForEffect(effect).stream().findFirst().orElse(null);
            if (targetCardId == null) {
                return;
            }
            graveyardReturnSupport.resolvePreTargetedById(gameData, entry, e, controllerId, sourceCardId, targetCardId);
            return;
        }

        // Pre-targeted from a spell cast or activated ability.
        if (entry.getTargetId() != null) {
            graveyardReturnSupport.resolvePreTargetedById(gameData, entry, e, controllerId, sourceCardId, entry.getTargetId());
        }
    }
}
