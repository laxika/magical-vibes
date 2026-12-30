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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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

    /** The step's result: the cards that were in a graveyard before it and are now in a hand, and their owners. */
    private void recordReturned(GameData gameData, StackEntry entry, Map<UUID, UUID> before) {
        Set<UUID> inHands = new HashSet<>();
        gameData.playerHands.values().forEach(hand -> hand.forEach(card -> inHands.add(card.getId())));
        List<UUID> returned = before.keySet().stream().filter(inHands::contains).toList();
        entry.recordStep(StepKind.RETURN, StepOutcome.ofObjects(returned, returned.stream().map(before::get).toList(),
                returned.stream().map(cardId -> new MovedCard(cardId, cardId, Zone.HAND, before.get(cardId))).toList()));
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
