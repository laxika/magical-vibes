package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.spell.FreeCastChecks;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

/**
 * Which hand cards a "cast [a spell] from your hand without paying its mana cost" offer is made for, and as what. A
 * spell is judged by the face or half cast, as only that one is evaluated to see whether it can be cast: a split card
 * is offered as the halves (or fused spell) that qualify (CR 709.3a), a modal double-faced card also as its back face
 * when that face qualifies (CR 712.8c), and an adventurer card also as its Adventure when the Adventure qualifies
 * (CR 716.3a), even when the card itself is a land. A land card or face is never offered (it is played, not cast), nor a spell whose additional costs can't
 * be paid when its mana cost isn't ("discard a card or pay {5}" needs only the {5}, CR 118.9, 601.2f).
 */
@Component
@RequiredArgsConstructor
public class HandFreeCastOfferSupport {

    private final AdditionalSpellCostService additionalSpellCostService;
    private final CastingCostService castingCostService;
    @Autowired
    @Lazy
    private FreeCastChecks freeCastChecks;

    /**
     * One offer: {@code card} is the hand card, or a runtime copy of it with its back face up; a split card is cast
     * only as {@code splitModes} ({@code null} for any), an adventurer card {@code asAdventure} as its Adventure.
     */
    public record HandOffer(Card card, List<Integer> splitModes, boolean asAdventure) {
    }

    /**
     * The offers for {@code cards} of {@code playerId}'s hand whose spell {@code qualifies}: each card's own offers in
     * hand order, then those cast as an Adventure.
     */
    public List<HandOffer> offers(GameData gameData, UUID playerId, List<Card> cards, Predicate<Card> qualifies) {
        List<HandOffer> offers = new ArrayList<>();
        List<HandOffer> adventures = new ArrayList<>();
        for (Card card : cards) {
            Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);
            if (adventure != null && qualifies.test(adventure)
                    && canPayAdditionalCostsOfFreeCast(gameData, playerId, adventure)) {
                adventures.add(new HandOffer(card, null, true));
            }
            if (card.hasType(CardType.LAND) || !canPayAdditionalCostsOfFreeCast(gameData, playerId, card)) {
                continue;
            }
            if (SplitCards.isSplitCard(card)) {
                List<Integer> modes = freeCastChecks.splitModesMatching(gameData, card, playerId, qualifies);
                if (!modes.isEmpty()) {
                    offers.add(new HandOffer(card, modes, false));
                }
            } else if (qualifies.test(card)) {
                offers.add(new HandOffer(card, null, false));
            }
            Card backFaceCopy = modalBackFaceOffer(card, qualifies);
            if (backFaceCopy != null && canPayAdditionalCostsOfFreeCast(gameData, playerId, backFaceCopy)) {
                offers.add(new HandOffer(backFaceCopy, null, false));
            }
        }
        offers.addAll(adventures);
        return offers;
    }

    /**
     * {@code card} as its modal double-faced back face, a runtime copy of it with that face up, when that face is a
     * spell that {@code qualifies}: only the face cast is evaluated to see whether it can be cast (CR 712.8c). A land
     * face is played, not cast. {@code null} for any other card. Graveyard offers one spell at a time use it too.
     */
    public static Card modalBackFaceOffer(Card card, Predicate<Card> qualifies) {
        Card backFace = card.getBackFaceCard();
        if (!card.isModalDoubleFaced() || backFace == null || backFace.hasType(CardType.LAND)
                || !qualifies.test(backFace)) {
            return null;
        }
        return card.createRuntimeCopyWithFace(backFace);
    }

    private boolean canPayAdditionalCostsOfFreeCast(GameData gameData, UUID playerId, Card card) {
        return additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, card)
                && castingCostService.canPayImposedSacrificeTax(gameData, playerId, card);
    }
}
