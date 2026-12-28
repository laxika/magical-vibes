package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;

import java.util.List;

/**
 * What a split card is as a spell (CR 709): an instant or sorcery whose halves are the modes of its spell, cast as one
 * half, or both halves fused (CR 702.102a), through the cast session ({@link CastSessionService}).
 */
public final class SplitCards {

    private SplitCards() {
    }

    /**
     * Whether {@code card} is an instant or sorcery split card whose halves are the modes of its spell. Rooms are split
     * cards too, but they are cast as permanent spells with a door to unlock (CR 709.5).
     */
    public static boolean isSplitCard(Card card) {
        return card.getSplitHalves().size() >= 2 && splitModal(card) != null
                && !card.getSubtypes().contains(CardSubtype.ROOM);
    }

    /**
     * The halves of the split card {@code card} that may be cast outside a graveyard, each a runtime copy with that
     * half's own characteristics, as only the half being cast is evaluated (CR 709.3a); an aftermath half, cast only
     * from a graveyard (CR 702.127a), is left out.
     */
    public static List<Card> castableHalves(Card card) {
        List<OracleData> halves = card.isAftermathSplitCard()
                ? card.getSplitHalves().subList(0, 1) : card.getSplitHalves();
        return halves.stream().map(half -> {
            Card spell = card.createRuntimeCopy();
            spell.applySplitHalf(half);
            return spell;
        }).toList();
    }

    /**
     * The characteristics {@code card} may be cast with outside a graveyard as a split card or an ordinary one: its
     * {@link #castableHalves}, or {@code card} itself when it isn't a split card.
     */
    public static List<Card> castableHalvesOrWhole(Card card) {
        return isSplitCard(card) || card.isAftermathSplitCard() ? castableHalves(card) : List.of(card);
    }

    /**
     * Whether {@code modeIndex} of a split card's modal spell casts both halves together, which only a card with fuse
     * cast from its owner's hand may do (CR 702.102a).
     */
    public static boolean isFusedMode(Card card, int modeIndex) {
        return isSplitCard(card) && modeIndex >= card.getSplitHalves().size();
    }

    /**
     * Whether {@code card}, a card or one half of a split card about to be cast ({@link #castableHalves}), may choose
     * {@code modeIndex} of its modal spell from any zone: of a half only the mode that casts it, never a fused one.
     */
    public static boolean mayCastMode(Card card, int modeIndex) {
        if (!isSplitCard(card)) {
            return true;
        }
        List<OracleData> halves = card.getSplitHalves();
        return modeIndex < halves.size() && (halves.get(modeIndex).name().equals(card.getName())
                || halves.stream().noneMatch(half -> half.name().equals(card.getName())));
    }

    /** The modal spell of {@code card} whose modes are its halves, or {@code null} for a card with none. */
    public static ChooseOneEffect splitModal(Card card) {
        return card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
    }
}
