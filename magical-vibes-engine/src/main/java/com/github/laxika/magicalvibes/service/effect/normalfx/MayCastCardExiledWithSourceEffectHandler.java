package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastCardExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastExiledCardWithNormalCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link MayCastCardExiledWithSourceEffect} (Shell of the Last Kappa): the ability's
 * controller may cast one of the cards exiled with the source permanent without paying its mana
 * cost.
 *
 * <p>One offer is queued per exiled card, mirroring the Counterlash may-cast routing; the offers
 * are marked exclusive so accepting one withdraws the rest — only a single spell is cast. Lands are
 * not spells and are never offered.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MayCastCardExiledWithSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ExileFreeCastSupport exileFreeCastSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastCardExiledWithSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        UUID sourcePermanentId = resolveSourcePermanentId(gameData, entry);
        if (sourcePermanentId == null) return;

        MayCastCardExiledWithSourceEffect castEffect = (MayCastCardExiledWithSourceEffect) effect;
        CardPredicate spellFilter = spellFilter(gameData, entry, castEffect);
        List<Card> exiled = gameData.getCardsExiledWith(sourcePermanentId, entry.getCard()).stream()
                .filter(card -> !castEffect.ownOnly()
                        || controllerId.equals(gameData.findExiledCard(card.getId()).ownerId()))
                .filter(card -> spellFilter == null
                        ? !card.hasType(CardType.LAND)
                        : exileFreeCastSupport.admitsSomeSpell(gameData, controllerId, card, face ->
                        predicateEvaluationService.matchesCardPredicate(face, spellFilter, null, gameData)))
                .toList();
        if (exiled.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.cardThen(entry.getCard(), " has no cards exiled with it to cast."));
            return;
        }

        List<Card> offeredCards = castEffect.random()
                ? List.of(exiled.get(ThreadLocalRandom.current().nextInt(exiled.size())))
                : exiled;
        UUID offerGroupId = UUID.randomUUID();
        for (int i = offeredCards.size() - 1; i >= 0; i--) {
            Card card = offeredCards.get(i);
            CardEffect offer = castEffect.withoutPayingManaCost()
                    ? new MayPlayExiledCardWithoutPayingManaCostEffect(
                            !castEffect.offerEveryCard(), false, castEffect.returnSourceToHandIfCast())
                            .castingOnly(spellFilter)
                    : new MayCastExiledCardWithNormalCostEffect(
                            offerGroupId, false, false, castEffect.genericCostReduction(), spellFilter);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    card, controllerId,
                    List.of(offer),
                    GameText.builder()
                            .text("Cast ")
                            .ref(FaceDownVisibility.ref(gameData, card))
                            .text(castEffect.withoutPayingManaCost() ? " without paying its mana cost?" : "?")
                            .build(),
                    card.getId(), null, sourcePermanentId
            ));
        }

        log.info("Game {} - {} offers a {} cast of {} card(s) exiled with it",
                gameData.id, entry.getCard().getName(),
                castEffect.withoutPayingManaCost() ? "free" : "normal-cost", offeredCards.size());
    }

    /**
     * What the spell cast must be: the effect's filter, and "a spell with mana value X" with X evaluated now. Each is
     * judged by the spell cast, so a card is offered when one face or split half it may be cast as is admitted, and
     * the offer casts only such a face or half (CR 709.3a, 712.8c, 716.3a); {@code null} for any spell.
     */
    private CardPredicate spellFilter(GameData gameData, StackEntry entry,
                                      MayCastCardExiledWithSourceEffect castEffect) {
        if (castEffect.manaValue() == null) {
            return castEffect.filter();
        }
        int manaValue = amountEvaluationService.evaluate(gameData, castEffect.manaValue(),
                AmountContext.forStackEntry(entry, null));
        List<CardPredicate> parts = new ArrayList<>();
        if (castEffect.filter() != null) {
            parts.add(castEffect.filter());
        }
        parts.add(new CardMinManaValuePredicate(manaValue));
        parts.add(new CardMaxManaValuePredicate(manaValue));
        return new CardAllOfPredicate(parts);
    }

    /**
     * The source is sacrificed as a cost, so it is already off the battlefield when the ability
     * resolves — the activated ability's stack entry still carries its permanent id. The
     * battlefield lookup is only a fallback for a source that is still around.
     */
    private UUID resolveSourcePermanentId(GameData gameData, StackEntry entry) {
        if (entry.getSourcePermanentId() != null) return entry.getSourcePermanentId();
        List<Permanent> battlefield = gameData.playerBattlefields.get(entry.getControllerId());
        if (battlefield == null) return null;
        for (Permanent permanent : battlefield) {
            if (permanent.getCard() == entry.getCard()) return permanent.getId();
        }
        return null;
    }
}
