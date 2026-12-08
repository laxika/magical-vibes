package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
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
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final SubjectResolutionService subjectResolutionService;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private SplitCardCastSupport splitCardCastSupport;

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
        if (e.revealDrawnCards()) {
            cardRevealService.revealToAllPlayers(gameData, controllerId,
                    com.github.laxika.magicalvibes.model.event.GameEventFact.RevealZone.HAND,
                    hand.stream().filter(card -> entry.getDrawnCardIdsThisResolution().contains(card.getId())).toList());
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
        Map<Card, List<Integer>> eligible = new LinkedHashMap<>();
        List<Card> eligibleAdventures = new ArrayList<>();
        hand.stream()
                .filter(c -> !e.drawnCardsOnly() || entry.getDrawnCardIdsThisResolution().contains(c.getId()))
                .filter(c -> !c.hasType(CardType.LAND))
                .filter(c -> canPayAdditionalCostsOfFreeCast(gameData, controllerId, c))
                .forEach(c -> {
                    if (SplitCardCastSupport.isSplitCard(c)) {
                        List<Integer> modes = splitCardCastSupport.modesMatching(gameData, c, controllerId, qualifies);
                        if (!modes.isEmpty()) {
                            eligible.put(c, modes);
                        }
                    } else if (qualifies.test(c)) {
                        eligible.put(c, null);
                    }
                    // A modal double-faced card may be cast as either face, and the face being cast is
                    // the one judged against the limit.
                    Card backFace = c.getBackFaceCard();
                    if (c.isModalDoubleFaced() && backFace != null && !backFace.hasType(CardType.LAND)
                            && qualifies.test(backFace)) {
                        Card backFaceCopy = c.createRuntimeCopyWithFace(backFace);
                        if (canPayAdditionalCostsOfFreeCast(gameData, controllerId, backFaceCopy)) {
                            eligible.put(backFaceCopy, null);
                        }
                    }
                    // CR 716.3a: an adventurer card cast as an Adventure is judged by its Adventure's
                    // characteristics alone.
                    if (c.getCastingOption(AdventureCast.class).isPresent() && c.getBackFaceCard() != null
                            && qualifies.test(c.getBackFaceCard())) {
                        eligibleAdventures.add(c);
                    }
                });

        if (eligible.isEmpty() && eligibleAdventures.isEmpty()) {
            resolveDeclineEffectNext(entry, e);
            return;
        }
        UUID choiceGroupId = UUID.randomUUID();
        CardEffect nextOffers = e.maxCount() > 1 ? furtherOffers(e, spellFilter, maxManaValue) : null;
        for (int i = eligibleAdventures.size() - 1; i >= 0; i--) {
            Card c = eligibleAdventures.get(i);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    c, controllerId,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(
                            e.revealDrawnCards(), choiceGroupId, e.declineEffect(), false, e.afterSuccessfulCastEffect())
                            .asAdventure().thenOffering(nextOffers)),
                    GameText.builder()
                            .text("Cast ")
                            .ref(FaceDownVisibility.ref(gameData, c.getBackFaceCard()))
                            .text(" without paying its mana cost?")
                            .build(),
                    entry.getSourcePermanentId(), (Integer) null
            ));
        }
        List<Card> cards = new ArrayList<>(eligible.keySet());
        for (int i = cards.size() - 1; i >= 0; i--) {
            Card c = cards.get(i);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    c, controllerId,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(
                            e.revealDrawnCards(), choiceGroupId, e.declineEffect(), false, e.afterSuccessfulCastEffect())
                            .withCastableSplitModes(eligible.get(c)).thenOffering(nextOffers)),
                    GameText.builder()
                            .text("Cast ")
                            .ref(FaceDownVisibility.ref(gameData, c))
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

    /**
     * Whether the spell's additional costs can be paid when its mana cost isn't: "discard a card or pay {5}" needs
     * only the {5} (CR 118.9, 601.2f).
     */
    private boolean canPayAdditionalCostsOfFreeCast(GameData gameData, UUID playerId, Card card) {
        return additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, card)
                && castingCostService.canPayImposedSacrificeTax(gameData, playerId, card);
    }
}
