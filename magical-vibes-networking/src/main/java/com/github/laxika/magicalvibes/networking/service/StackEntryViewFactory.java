package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.StackEntryView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.function.BiFunction;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StackEntryViewFactory {

    private static final Set<StackEntryType> SPELL_TYPES = Set.of(
            StackEntryType.CREATURE_SPELL,
            StackEntryType.ENCHANTMENT_SPELL,
            StackEntryType.SORCERY_SPELL,
            StackEntryType.INSTANT_SPELL,
            StackEntryType.ARTIFACT_SPELL,
            StackEntryType.PLANESWALKER_SPELL
    );

    private final CardViewFactory cardViewFactory;

    public StackEntryView create(StackEntry entry) {
        return create(entry, List.of(), null, (card, view) -> view);
    }

    /**
     * Creates a StackEntryView with additional granted subtypes applied to creature spells.
     *
     * @param abilitySource the permanent an ability on the stack comes from, or its last-known information once it has
     *                      left the battlefield; null for a spell or for an ability with no source permanent
     * @param characteristics what the game adds to the printed view of the card shown, such as its perpetual changes
     */
    public StackEntryView create(StackEntry entry, List<CardSubtype> grantedSubtypes, Permanent abilitySource,
                                 BiFunction<Card, CardView, CardView> characteristics) {
        Card backFace = SPELL_TYPES.contains(entry.getEntryType())
                ? castBackFace(entry) : abilitySourceBackFace(entry, abilitySource);
        Card card = shownCard(entry, backFace);
        CardView cardView = card == null ? null : grantedSubtypes.isEmpty()
                ? cardViewFactory.create(card)
                : cardViewFactory.create(card, grantedSubtypes);
        if (cardView != null) {
            cardView = characteristics.apply(card, cardView);
        }
        if (cardView != null && backFace != null) {
            cardView = cardView.toBuilder().backFaceUp(true).build();
        }
        return createView(entry, cardView, entry.getDescription());
    }

    /**
     * The back face {@code entry}'s spell has up, or null when it has its front face up: a double-faced card cast
     * transformed, with disturb among them, is put on the stack back face up (CR 712.8a, 702.146a), and a modal
     * double-faced card cast as its back face has only that face's characteristics (CR 712.6e).
     */
    private static Card castBackFace(StackEntry entry) {
        Card card = entry.getCard();
        Card physical = entry.getPhysicalCard();
        Card backFace = physical == null ? null : physical.getBackFaceCard();
        if (card == null || backFace == null) {
            return null;
        }
        boolean backFaceUp = entry.isCastWithDisturb() || entry.isCastTransformed()
                || physical.isModalDoubleFaced() && backFace.getName().equals(card.getName());
        return backFaceUp ? backFace : null;
    }

    /**
     * The back face an ability's source has up, or null when it has its front face up: a transformed permanent, a
     * flipped one, a modal double-faced permanent that entered as its back face among them (CR 712.6e), has only its back face's
     * characteristics, which the ability on the stack shows as its source.
     */
    private static Card abilitySourceBackFace(StackEntry entry, Permanent source) {
        Card card = entry.getCard();
        return card != null && source != null && (source.isTransformed() || source.isShowingFlippedHalf())
                && source.getCard() != null
                && source.getCard().getName().equals(card.getName()) ? card : null;
    }

    /**
     * The card {@code entry}'s spell is shown as: a spell cast transformed that still holds its card front face up
     * (disturb) shows its back face's characteristics under the card's own id and printing (CR 712.6b).
     */
    private static Card shownCard(StackEntry entry, Card backFace) {
        Card card = entry.getCard();
        return backFace == null || backFace.getName().equals(card.getName())
                ? card : card.createRuntimeCopyWithFace(backFace);
    }

    /** A spell cast face down, as a player who may not look at it sees it (CR 708.2, 708.4). */
    public StackEntryView createFaceDownSpell(StackEntry entry, List<CardSubtype> grantedSubtypes) {
        CardView cardView = cardViewFactory.createFaceDown(entry.getTargetableId(), Set.of(CardType.CREATURE),
                grantedSubtypes, 2, 2, entry.isCastWithDisguise() ? Set.of(Keyword.WARD) : Set.of());
        return createView(entry, cardView, StackEntry.FACE_DOWN_SPELL);
    }

    /**
     * An ability whose source is face down, as a player who may not look at that card sees it.
     *
     * @param source the face-down permanent, shown by its permanent's id as its battlefield view is; or null for a
     *               card that shows no characteristics at all (CR 406.3)
     */
    public StackEntryView createFaceDownAbility(StackEntry entry, Permanent source, String description) {
        CardView cardView = source == null ? null : cardViewFactory.createFaceDown(source.getId(),
                source.getFaceDownCardTypes(), List.of(), source.getFaceDownPower(), source.getFaceDownToughness(),
                source.isFaceDownWard() || source.isCloaked() ? Set.of(Keyword.WARD) : Set.of());
        return createView(entry, cardView, description);
    }

    private StackEntryView createView(StackEntry entry, CardView cardView, String description) {
        return new StackEntryView(
                entry.getEntryType(),
                cardView,
                entry.getControllerId(),
                description,
                entry.getTargetableId(),
                SPELL_TYPES.contains(entry.getEntryType()),
                entry.getTargetId()
        );
    }
}
