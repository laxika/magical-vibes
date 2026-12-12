package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;

import java.util.List;
import java.util.Set;

/**
 * Asks the target's owner to put a spell or permanent matching the supplied predicates on top or
 * bottom of its owner's library.
 *
 * @param ifPutOnTop effects that resolve only when the owner put it on top ("Its owner may put it on top of their
 *                   library. If they do, ..." — Clash of Elements); they read the same stack entry, so
 *                   {@code Subjects.ownerOf(Subjects.target())} names the owner by last known information
 */
public record PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect(
        PermanentPredicate permanentPredicate,
        StackEntryPredicate spellPredicate,
        Destination destination,
        List<CardEffect> ifPutOnTop)
        implements CardEffect {

    public PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect {
        ifPutOnTop = ifPutOnTop == null ? List.of() : List.copyOf(ifPutOnTop);
    }

    public PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect(
            PermanentPredicate permanentPredicate, StackEntryPredicate spellPredicate, Destination destination) {
        this(permanentPredicate, spellPredicate, destination, List.of());
    }

    private static final Set<CardColor> RED_OR_GREEN = Set.of(CardColor.RED, CardColor.GREEN);

    public PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect() {
        this(new PermanentColorInPredicate(RED_OR_GREEN), new StackEntryColorInPredicate(RED_OR_GREEN),
                Destination.CHOOSE);
    }

    public PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect(Destination destination) {
        this(new PermanentColorInPredicate(RED_OR_GREEN), new StackEntryColorInPredicate(RED_OR_GREEN),
                destination);
    }

    public PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect(
            PermanentPredicate permanentPredicate, StackEntryPredicate spellPredicate) {
        this(permanentPredicate, spellPredicate, Destination.CHOOSE);
    }

    /**
     * "Its owner may put it on top of their library. If they do, [effects]. If they didn't, they put it on the
     * bottom": the owner's top-or-bottom choice, with {@code ifPutOnTop} resolving after a top placement.
     */
    public static PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect ifPutOnTop(
            PermanentPredicate permanentPredicate, StackEntryPredicate spellPredicate, CardEffect... ifPutOnTop) {
        return new PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect(
                permanentPredicate, spellPredicate, Destination.CHOOSE, List.of(ifPutOnTop));
    }

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.benign(TargetPredicates.anyOf(
                TargetPredicates.permanents(permanentPredicate),
                TargetPredicates.spells(spellPredicate)));
    }

    public enum Destination {
        CHOOSE,
        TOP,
        BOTTOM
    }
}
