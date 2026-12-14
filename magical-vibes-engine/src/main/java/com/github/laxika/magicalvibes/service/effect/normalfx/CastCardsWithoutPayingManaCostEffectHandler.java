package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link CastCardsWithoutPayingManaCostEffect}: offers the face-up spell cards in exile its subject names to
 * the controller in one {@link PendingInteraction.ImprovisationCapstoneCastChoice}, whose answer is the spells to cast
 * in the order to cast them (CR 608.2g); one spell from among one card ("you may cast that card", rebound's delayed
 * ability, CR 702.88a) is asked as a may instead ({@link MayPlayExiledCardWithoutPayingManaCostEffect#soleOffer}),
 * accepting it casting that card through the same queue. The free-cast queue then casts them one by one, asking each whether it may be
 * cast during the resolution first (CR 601.3), and resumes the resolution once it is empty. Nothing offered, nothing is
 * asked. A total mana-value limit is evaluated here, once (CR 608.2h), and checked against the chosen spells, each
 * split card by the half it is cast as (CR 709.3a). When the subject names spell cards in a graveyard or a hand, those
 * and any it names in exile beside them (milled cards a replacement exiled, CR 701.17c) are offered one spell at a
 * time instead ({@code offerOneAtATime}), a total limit then checked as each spell is cast against what the spells
 * cast in earlier rounds spent ({@link CastCardsWithoutPayingManaCostEffect#castFromCardIds()}).
 */
@Component
@RequiredArgsConstructor
public class CastCardsWithoutPayingManaCostEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final HandFreeCastOfferSupport handFreeCastOfferSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastCardsWithoutPayingManaCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var cast = (CastCardsWithoutPayingManaCostEffect) effect;
        List<Card> inExile = new ArrayList<>();
        List<Card> inGraveyards = new ArrayList<>();
        List<Card> inHands = new ArrayList<>();
        for (SubjectResolutionService.LocatedCard located
                : subjectResolutionService.locatedCards(gameData, entry, cast, cast.cards())) {
            ExiledCardEntry exiled = located.zone() == Zone.EXILE
                    ? gameData.findExiledCard(located.card().getId()) : null;
            if (exiled != null && !exiled.faceDown()) {
                inExile.add(located.card());
            } else if (located.zone() == Zone.GRAVEYARD && isSpell(located.card())) {
                inGraveyards.add(located.card());
            } else if (located.zone() == Zone.HAND && !located.card().isCastOnlyFromGraveyard()) {
                inHands.add(located.card());
            }
        }
        if (cast.exileInsteadOfGraveyard() && !inExile.isEmpty()) {
            throw new IllegalStateException("\"Exile it instead\" is read for spells cast from a graveyard or a hand");
        }
        // The source as it is now, else as it last existed (CR 608.2h): "Ryan's power".
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        Integer totalManaValue = cast.totalManaValue() == null ? null
                : amountEvaluationService.evaluate(gameData, cast.totalManaValue(),
                        AmountContext.forStackEntry(entry, source));
        int spent = spentManaValue(gameData, cast.castFromCardIds());
        Integer eachManaValue = cast.eachManaValue() == null ? null
                : amountEvaluationService.evaluate(gameData, cast.eachManaValue(),
                        AmountContext.forStackEntry(entry, source));
        if ((totalManaValue != null && totalManaValue - spent < 0) || (eachManaValue != null && eachManaValue < 0)) {
            // "Mana value less than the number of artifacts you control" with none: no spell's mana value fits.
            return;
        }
        Predicate<Card> spellFits = face -> isSpell(face) && (cast.spellFilter() == null
                || predicateEvaluationService.matchesCardPredicate(face, cast.spellFilter(), entry.getCard().getId(),
                        gameData));
        if (!inGraveyards.isEmpty() || !inHands.isEmpty()) {
            offerOneAtATime(gameData, entry, cast, new Round(inGraveyards, inHands, inExile, totalManaValue,
                    eachManaValue, min(totalManaValue == null ? null : totalManaValue - spent, eachManaValue)),
                    spellFits);
            return;
        }
        // "A spell with mana value X or less" (one spell, or each spell): a face whose own mana value is over X is
        // never offered, and an adventurer card whose Adventure alone fits is cast as it (CR 716.3a; Ryan Sinclair).
        Integer oneSpellLimit = min(cast.maxCount() == 1 ? totalManaValue : null, eachManaValue);
        Set<UUID> offered = new LinkedHashSet<>();
        for (Card card : inExile) {
            if (exileFreeCastQueueSupport.offerFaces(gameData, card, face -> spellFits.test(face)
                    && (oneSpellLimit == null || gameData.smallestSpellManaValueOf(face) <= oneSpellLimit))) {
                offered.add(card.getId());
            }
        }
        if (offered.isEmpty()) {
            return;
        }
        if (cast.maxCount() == 1 && offered.size() == 1) {
            // "You may cast that card": one spell from among one card is a yes-or-no choice, asked as a may.
            Card card = inExile.stream().filter(c -> offered.contains(c.getId())).findFirst().orElseThrow();
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, entry.getControllerId(),
                    List.of(MayPlayExiledCardWithoutPayingManaCostEffect.soleOffer(oneSpellLimit)),
                    offerText(gameData, entry, card), card.getId()));
            return;
        }
        int maxCount = Math.min(cast.maxCount(), offered.size());
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ImprovisationCapstoneCastChoice(
                entry.getControllerId(), List.copyOf(offered), maxCount, prompt(cast, maxCount, totalManaValue),
                false, totalManaValue, false, eachManaValue));
    }

    /** The smaller of two limits, either of which may be {@code null} for none. */
    private static Integer min(Integer first, Integer second) {
        if (first == null) {
            return second;
        }
        return second == null ? first : Math.min(first, second);
    }

    /**
     * The total mana value of the spells cast from {@code castFromCardIds} in earlier rounds: each is still on the stack,
     * as nothing resolves while this effect does (CR 608.2g), and counts the face or half cast (CR 709.3a). A card not
     * cast spends nothing.
     */
    private static int spentManaValue(GameData gameData, List<UUID> castFromCardIds) {
        if (castFromCardIds.isEmpty()) {
            return 0;
        }
        return gameData.stack.stream()
                .filter(spell -> !spell.isCopy() && spell.getPhysicalCard() != null
                        && castFromCardIds.contains(spell.getPhysicalCard().getId()))
                .mapToInt(spell -> gameData.manaValueOf(spell.getCard()))
                .sum();
    }

    /**
     * One round of offers one spell at a time: the spell cards the subject names in graveyards and hands and those in
     * exile beside them, with the limits as this effect first evaluated them (CR 608.2h) and {@code manaValueLimit} the
     * most a spell cast this round may have, what the earlier rounds left of the total included.
     */
    private record Round(List<Card> inGraveyards, List<Card> inHands, List<Card> inExile, Integer totalManaValue,
                         Integer eachManaValue, Integer manaValueLimit) {
    }

    /**
     * Spell cards in a graveyard or a hand, with any in exile beside them (milled cards a replacement exiled,
     * CR 701.17c): each is offered with a "may", all in one choice group, of which accepting one withdraws the others;
     * a mana value limit is judged by the face or half cast, each split card by its cheapest half here and by the half
     * cast as it is cast (CR 709.3a). Once a spell is cast, the next round offers the cards still there (and any put there
     * since, such as a card discarded to pay the spell's cost) for one spell fewer, within what the spells cast left of
     * a total limit, so the caster picks each spell as they cast it, in their order, and a card declined in one round is
     * offered again in the next (CR 608.2g). "Any number" of rounds is bounded by this round's offers, so a cast that
     * fails can't repeat forever.
     */
    private void offerOneAtATime(GameData gameData, StackEntry entry, CastCardsWithoutPayingManaCostEffect cast,
                                 Round round, Predicate<Card> spellFits) {
        Integer manaValueLimit = round.manaValueLimit();
        Predicate<Card> fitsLimit = face -> manaValueLimit == null || gameData.manaValueOf(face) <= manaValueLimit;
        List<Card> graveyardOffers = round.inGraveyards().stream()
                .filter(card -> spellFits.test(card)
                        && (manaValueLimit == null || gameData.smallestSpellManaValueOf(card) <= manaValueLimit))
                .toList();
        List<Card> graveyardAdventureOffers = round.inGraveyards().stream()
                .filter(card -> !graveyardOffers.contains(card))
                .filter(card -> card.getCastingOption(AdventureCast.class).isPresent()
                        && card.getBackFaceCard() != null
                        && spellFits.test(card.getBackFaceCard()) && fitsLimit.test(card.getBackFaceCard()))
                .toList();
        // A modal double-faced card is also offered as its back face, judged by that face (CR 712.8c).
        List<Card> graveyardBackFaceOffers = round.inGraveyards().stream()
                .map(card -> HandFreeCastOfferSupport.modalBackFaceOffer(card,
                        face -> spellFits.test(face) && fitsLimit.test(face)))
                .filter(Objects::nonNull)
                .toList();
        List<HandFreeCastOfferSupport.HandOffer> handOffers = handFreeCastOfferSupport.offers(gameData,
                entry.getControllerId(), round.inHands(), face -> spellFits.test(face) && fitsLimit.test(face));
        List<Card> exileOffers = round.inExile().stream()
                .filter(card -> castableFromExileWithin(gameData, card, manaValueLimit, spellFits))
                .toList();
        int offers = graveyardOffers.size() + graveyardBackFaceOffers.size() + graveyardAdventureOffers.size()
                + handOffers.size() + exileOffers.size();
        int remaining = (cast.maxCount() == Integer.MAX_VALUE ? offers : cast.maxCount()) - 1;
        UUID choiceGroupId = UUID.randomUUID();
        List<UUID> castFromCardIds = new ArrayList<>(cast.castFromCardIds());
        Stream.of(graveyardOffers, graveyardBackFaceOffers, graveyardAdventureOffers, exileOffers)
                .flatMap(List::stream)
                .forEach(card -> castFromCardIds.add(card.getId()));
        handOffers.forEach(offer -> castFromCardIds.add(offer.card().getId()));
        // The next round keeps the limits as this round evaluated them (CR 608.2h).
        CardEffect nextRound = remaining <= 0 ? null
                : new CastCardsWithoutPayingManaCostEffect(cast.cards(), remaining,
                        round.totalManaValue() == null ? null : new Fixed(round.totalManaValue()), cast.spellFilter(),
                        round.eachManaValue() == null ? null : new Fixed(round.eachManaValue()),
                        cast.exileInsteadOfGraveyard(), castFromCardIds);
        CastCardEffect graveyardOffer = new CastCardEffect(new CardTruePredicate(),
                GraveyardSearchScope.ALL_GRAVEYARDS, new CardAnyOfPredicate(List.of()), false, true, null)
                .inChoiceGroup(choiceGroupId)
                .thenOffering(nextRound);
        if (manaValueLimit != null) {
            graveyardOffer = graveyardOffer.castingSpellWithManaValueAtMost(manaValueLimit);
        }
        if (cast.exileInsteadOfGraveyard()) {
            graveyardOffer = graveyardOffer.exilingInsteadOfGraveyard();
        }
        // An adventurer card whose card doesn't fit is judged by the spell filter, so it is cast as its Adventure.
        CastCardEffect graveyardAdventureOffer = graveyardOffer.allowingAdventure()
                .withFilter(cast.spellFilter() == null ? new CardTruePredicate() : cast.spellFilter());
        for (Card card : exileOffers) {
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, entry.getControllerId(),
                    List.of(MayPlayExiledCardWithoutPayingManaCostEffect.inChoiceGroup(
                            choiceGroupId, manaValueLimit, nextRound)),
                    offerText(gameData, entry, card),
                    card.getId()));
        }
        for (int i = handOffers.size() - 1; i >= 0; i--) {
            HandFreeCastOfferSupport.HandOffer offer = handOffers.get(i);
            MayCastFromHandWithoutPayingManaCostEffect handOffer = new MayCastFromHandWithoutPayingManaCostEffect(
                    false, choiceGroupId, null, cast.exileInsteadOfGraveyard(), null);
            handOffer = offer.asAdventure() ? handOffer.asAdventure()
                    : handOffer.withCastableSplitModes(offer.splitModes());
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(offer.card(), entry.getControllerId(),
                    List.of(handOffer.thenOffering(nextRound)),
                    offerText(gameData, entry, offer.asAdventure() ? offer.card().getBackFaceCard() : offer.card()),
                    entry.getSourcePermanentId(), (Integer) null));
        }
        for (Card card : graveyardAdventureOffers) {
            addGraveyardOffer(gameData, entry, card, card.getBackFaceCard(), graveyardAdventureOffer);
        }
        for (Card backFace : graveyardBackFaceOffers) {
            addGraveyardOffer(gameData, entry, backFace, backFace, graveyardOffer);
        }
        for (Card card : graveyardOffers) {
            addGraveyardOffer(gameData, entry, card, card, graveyardOffer);
        }
    }

    private static void addGraveyardOffer(GameData gameData, StackEntry entry, Card card, Card named,
                                          CastCardEffect offer) {
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, entry.getControllerId(), List.of(offer),
                offerText(gameData, entry, named),
                entry.getSourcePermanentId(), entry.getTriggeringPermanentPowerAtTrigger(), entry.getXValue()));
    }

    private static GameText offerText(GameData gameData, StackEntry entry, Card card) {
        return GameText.builder()
                .ref(FaceDownVisibility.ref(gameData, entry))
                .text(" — Cast ")
                .ref(FaceDownVisibility.ref(gameData, card))
                .text(" without paying its mana cost?")
                .build();
    }

    /** A face-up exiled spell card, or adventurer card, with a face that fits castable within {@code limit}. */
    private static boolean castableFromExileWithin(GameData gameData, Card card, Integer limit,
                                                   Predicate<Card> spellFits) {
        Card adventure = card.getCastingOption(AdventureCast.class).isPresent() ? card.getBackFaceCard() : null;
        boolean cardFits = spellFits.test(card)
                && (limit == null || gameData.smallestSpellManaValueOf(card) <= limit);
        boolean adventureFits = adventure != null && spellFits.test(adventure)
                && (limit == null || gameData.manaValueOf(adventure) <= limit);
        return cardFits || adventureFits;
    }

    private static String prompt(CastCardsWithoutPayingManaCostEffect cast, int maxCount, Integer totalManaValue) {
        String spells = cast.maxCount() == Integer.MAX_VALUE
                ? "any number of spells" : "up to " + maxCount + (maxCount == 1 ? " spell" : " spells");
        return "You may cast " + spells + " from among these cards without paying their mana costs."
                + (totalManaValue == null ? "" : " Their total mana value can't exceed " + totalManaValue + ".");
    }

    /** An instant, a sorcery or a nonland permanent card: a land card is played, not cast. */
    private static boolean isSpell(Card card) {
        if (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)) {
            return true;
        }
        return card.getType().isPermanentType() && !card.hasType(CardType.LAND);
    }
}
