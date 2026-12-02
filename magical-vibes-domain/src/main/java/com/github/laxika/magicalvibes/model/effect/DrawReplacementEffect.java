package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

import java.util.List;
import java.util.Objects;

/**
 * A static ability "if [drawers] would draw a card, [you may] [effects] instead": a replacement effect of each such
 * draw (CR 614.1a) for as long as its source's ability applies. A condition on it ("as long as this has six or more
 * quest counters on it", "during your draw step") wraps it in a {@link ConditionalEffect}. {@code DrawService} applies
 * it in place of the draw (CR 614.6) by resolving {@code effects} as an entry of their own that uses no stack, the way
 * it applies a {@link RegisterNextDrawReplacementEffect}: controlled by the source's controller, the replaced draw's
 * player as {@code Subjects.triggeringPlayer()}. No effects is "skip that draw". It is applied even when the library is
 * empty (CR 121.6a) and completed before a sequence of draws goes on (CR 121.6b); when several replacements apply to one
 * draw, the drawing player chooses which (CR 616.1). An optional one is offered to the drawing player as it would
 * apply; declined, it doesn't apply to that draw, and one whose effects search a library the player may not search
 * isn't offered (CR 608.2d).
 *
 * <p>Archmage Ascension ({@code mayInstead(new SearchLibraryEffect())} under six quest counters), Obstinate Familiar
 * ({@code mayInstead()}: "you may skip that draw instead"), Island Sanctuary (during your draw step).
 *
 * @param drawers  whose draws it replaces, relative to its source's controller
 * @param optional whether the drawing player may choose not to apply it ("you may")
 * @param effects  what happens instead of the draw; none skips it
 */
public record DrawReplacementEffect(PlayerRelation drawers, boolean optional, List<CardEffect> effects)
        implements CardEffect {

    public DrawReplacementEffect {
        Objects.requireNonNull(drawers, "drawers");
        effects = List.copyOf(effects);
        if (effects.stream().anyMatch(effect -> !TargetSpec.NONE.equals(effect.targetSpec()))) {
            throw new IllegalArgumentException("A static draw replacement targets nothing: " + effects);
        }
    }

    /** "If you would draw a card, you may [effects] instead"; no effects is "you may skip that draw instead". */
    public static DrawReplacementEffect mayInstead(CardEffect... effects) {
        return new DrawReplacementEffect(PlayerRelation.SELF, true, List.of(effects));
    }

    /** "If you would draw a card, [effects] instead." */
    public static DrawReplacementEffect instead(CardEffect... effects) {
        return new DrawReplacementEffect(PlayerRelation.SELF, false, List.of(effects));
    }

    /** As the drawing player's offer of an optional replacement, the draw waits for the answer. */
    @Override
    public boolean pausesDrawInstruction() {
        return true;
    }
}
