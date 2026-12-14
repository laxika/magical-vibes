package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastAnySpellFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * "You may cast a [filter] spell from your hand without paying its mana cost."
 *
 * <p>Reuses the Counterlash may-cast-from-hand routing: one {@link PendingMayAbility} is queued per
 * eligible nonland hand card, and accepting one casts it for free while clearing the remaining
 * offers. A null filter (Maelstrom Archangel) matches every nonland; Wildfire Eternal passes an
 * instant-or-sorcery filter. An "if you don't" rider ({@code declineEffect}) goes with the offers' choice group, and
 * resolves next when nothing is offered.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MayCastAnySpellFromHandWithoutPayingManaCostEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;
    private final com.github.laxika.magicalvibes.service.CardRevealService cardRevealService;
    private final SubjectResolutionService subjectResolutionService;
    private final HandFreeCastOfferSupport handFreeCastOfferSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastAnySpellFromHandWithoutPayingManaCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        MayCastAnySpellFromHandWithoutPayingManaCostEffect e =
                (MayCastAnySpellFromHandWithoutPayingManaCostEffect) effect;
        UUID controllerId = entry.getControllerId();
        List<Card> hand = gameData.playerHands.get(controllerId);
        if (hand == null || hand.isEmpty()) {
            resolveDeclineEffectNext(entry, e);
            return;
        }
        // "Reveal them" and "cast one of them" are not performed on a card a replacement drew (CR 614.11b).
        if (e.revealDrawnCards()) {
            cardRevealService.revealToAllPlayers(gameData, controllerId,
                    com.github.laxika.magicalvibes.model.event.GameEventFact.RevealZone.HAND,
                    hand.stream().filter(card -> entry.getUnreplacedDrawnCardIdsThisResolution().contains(card.getId())).toList());
        }
        AmountContext amountContext = AmountContext.forStackEntry(entry, entry.getSourcePermanentId() == null
                ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()));
        int maxManaValue = e.maxManaValue() == null
                ? Integer.MAX_VALUE
                : amountEvaluationService.evaluate(gameData, e.maxManaValue(), amountContext);
        // The filter's amounts, its "that spell" and the objects its subjects name ("a spell that shares a card type
        // with it" of a target spell countered by an earlier step) are read once, as the ability resolves (CR 608.2h).
        CardPredicate spellFilter = amountEvaluationService.bindAmounts(gameData,
                AmountEvaluationService.bindTriggeringSpellCardTypes(gameData,
                        subjectResolutionService.bindCardSubjects(gameData, entry, effect, e.spellFilter()),
                        entry, gameQueryService),
                amountContext);

        // "A spell with [characteristics]" considers only the half of a split card being cast
        // (CR 709.3a), so a split card is offered as the halves that qualify.
        // A filter about the source ("equal to the number of charge counters on this artifact") reads it as it is
        // now, or as it last existed (CR 608.2h).
        java.util.function.Predicate<Card> qualifies = spell -> gameData.manaValueOf(spell) <= maxManaValue
                && predicateEvaluationService.matchesCardPredicate(spell, spellFilter, entry.getCard().getId(),
                        gameData, controllerId, entry.getSourcePermanentId(), null, entry.getXValue(),
                        entry.getSourcePermanentSnapshot());
        List<HandFreeCastOfferSupport.HandOffer> offers = handFreeCastOfferSupport.offers(gameData, controllerId,
                hand.stream()
                        .filter(c -> !e.drawnCardsOnly() || entry.getUnreplacedDrawnCardIdsThisResolution().contains(c.getId()))
                        .toList(),
                qualifies);
        if (offers.isEmpty()) {
            resolveDeclineEffectNext(entry, e);
            return;
        }
        UUID choiceGroupId = UUID.randomUUID();
        CardEffect nextOffers = e.maxCount() > 1 ? furtherOffers(e, spellFilter, maxManaValue) : null;
        for (int i = offers.size() - 1; i >= 0; i--) {
            HandFreeCastOfferSupport.HandOffer offer = offers.get(i);
            MayCastFromHandWithoutPayingManaCostEffect cast = new MayCastFromHandWithoutPayingManaCostEffect(
                    e.revealDrawnCards(), choiceGroupId, e.declineEffect(), false, e.afterSuccessfulCastEffect());
            cast = offer.asAdventure() ? cast.asAdventure() : cast.withCastableSplitModes(offer.splitModes());
            Card named = offer.asAdventure() ? offer.card().getBackFaceCard() : offer.card();
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    offer.card(), controllerId,
                    List.of(cast.thenOffering(nextOffers)),
                    GameText.builder()
                            .text("Cast ")
                            .ref(FaceDownVisibility.ref(gameData, named))
                            .text(" without paying its mana cost?")
                            .build(),
                    entry.getSourcePermanentId(), (Integer) null
            ));
        }
    }

    /**
     * "Up to N" / "any number of spells": the next round of offers, made as part of this ability once a spell's cast
     * begins (CR 608.2g), for one spell fewer, with this round's filter and mana-value limit (CR 608.2h).
     */
    private static CardEffect furtherOffers(MayCastAnySpellFromHandWithoutPayingManaCostEffect e,
                                            CardPredicate boundFilter, int maxManaValue) {
        return new MayCastAnySpellFromHandWithoutPayingManaCostEffect(boundFilter,
                maxManaValue == Integer.MAX_VALUE ? null : new Fixed(maxManaValue), null, e.drawnCardsOnly(), false,
                null, e.maxCount() == Integer.MAX_VALUE ? Integer.MAX_VALUE : e.maxCount() - 1);
    }

    /**
     * "If you don't, [effect]" with nothing offered: it resolves next, as part of this ability. Once offers are made,
     * their choice group carries it and it resolves after every offer of the group is declined or fails to be cast.
     */
    private void resolveDeclineEffectNext(StackEntry entry, MayCastAnySpellFromHandWithoutPayingManaCostEffect e) {
        if (e.declineEffect() != null) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(e.declineEffect()));
        }
    }
}
