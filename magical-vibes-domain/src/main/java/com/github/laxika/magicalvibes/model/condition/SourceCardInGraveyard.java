package com.github.laxika.magicalvibes.model.condition;

/**
 * Intervening-if for abilities that trigger from a graveyard ("... if this card is in your
 * graveyard, ..."): the source card object is still in a graveyard when the ability resolves.
 * Fails if the card left the graveyard in the meantime, so the ability does nothing (CR 603.4):
 * the stack entry records the graveyard incarnation the card had as the ability triggered
 * ({@code StackEntry.sourceCardGraveyardEntryVersion()}), and a card that left and came back is a
 * new object (CR 400.7). Used by Vengeful Pharaoh.
 *
 * @param controllersOnly whether it must be the graveyard of the ability's controller ({@link #yours}); otherwise any
 *                        player's will do, as for "when this creature dies, you may exile it" of a creature an opponent
 *                        owns
 */
public record SourceCardInGraveyard(boolean controllersOnly) implements SourceCondition {

    public SourceCardInGraveyard() {
        this(false);
    }

    /** "If it's in your graveyard" of a permanent its controller may not own (Antique Collector). */
    public static SourceCardInGraveyard yours() {
        return new SourceCardInGraveyard(true);
    }

    @Override
    public String conditionName() {
        return "source in graveyard";
    }

    @Override
    public String conditionNotMetReason() {
        return "source is no longer in a graveyard";
    }
}
