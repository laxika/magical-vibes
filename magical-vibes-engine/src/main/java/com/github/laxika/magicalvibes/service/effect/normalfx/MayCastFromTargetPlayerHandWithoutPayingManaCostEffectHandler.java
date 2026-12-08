package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromTargetPlayerHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * "You may cast a [filter] spell from among the cards in target player's hand without paying its
 * mana cost." (Mindclaw Shaman)
 *
 * <p>Reuses the Counterlash may-cast-from-hand routing: one {@link PendingMayAbility} is queued per
 * eligible card, offered to the effect's controller, and accepting one casts it for free while
 * clearing the remaining offers. The cards live in the targeted player's hand, so the may handler
 * removes the chosen card from whichever hand holds it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MayCastFromTargetPlayerHandWithoutPayingManaCostEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final CardRevealService cardRevealService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastFromTargetPlayerHandWithoutPayingManaCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        MayCastFromTargetPlayerHandWithoutPayingManaCostEffect e =
                (MayCastFromTargetPlayerHandWithoutPayingManaCostEffect) effect;
        UUID targetId = entry.getTargetId();
        if (targetId == null) return;

        UUID controllerId = entry.getControllerId();
        List<Card> hand = gameData.playerHands.get(targetId);
        if (hand == null || hand.isEmpty()) return;

        // The mandatory "look at that player's hand" form shows the controller every card, but a land among
        // them is not a spell and so is never offered. When the look is optional, the offers are the look:
        // every card is offered (a land can be inspected but never cast) and nothing is shown until accepted.
        boolean mandatoryLook = !e.targetsPlayer() && e.spellFilter() == null && !e.optionalLook();
        if (mandatoryLook) {
            cardRevealService.lookAtHand(gameData, controllerId, targetId);
        }
        boolean offerLands = e.optionalLook() && e.spellFilter() == null;
        List<Card> eligible = hand.stream()
                .filter(c -> offerLands || !c.hasType(CardType.LAND))
                .filter(c -> predicateEvaluationService.matchesCardPredicate(c, e.spellFilter(), null, gameData))
                .toList();

        for (int i = eligible.size() - 1; i >= 0; i--) {
            Card c = eligible.get(i);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    c, controllerId,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(e.targetsPlayer())),
                    GameText.builder()
                            .text("Cast ")
                            .ref(FaceDownVisibility.ref(gameData, c))
                            .text(" without paying its mana cost?")
                            .build()
            ));
        }
    }
}
