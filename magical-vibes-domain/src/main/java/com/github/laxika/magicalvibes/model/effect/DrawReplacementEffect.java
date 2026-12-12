package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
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
 * isn't offered (CR 608.2d). A draw among {@code effects} is a draw of the modified event: this replacement and the
 * others that already applied to (or were declined for) the replaced draw don't apply to it again, every other one does
 * (CR 614.5).
 *
 * <p>Archmage Ascension ({@code mayInstead(new SearchLibraryEffect())} under six quest counters), Obstinate Familiar
 * ({@code mayInstead()}: "you may skip that draw instead"), Island Sanctuary (during your draw step), Parallel Thoughts
 * ({@code mayInstead(new PutCardsIntoHandEffect(Subjects.topOf(Subjects.exiledWithSource())))}), Chains of
 * Mephistopheles ({@code instead(ANY, discard, if discarded draw, else mill).exceptFirstDrawInEachDrawStep()}; a second
 * Chains applies to the first one's draw, its cumulative ruling), Abundance ({@code mayInstead} of a land-or-nonland
 * {@link ChooseOneAtResolutionEffect}), Zur's Weirding, Breathstealer's Crypt and Shared Fate ({@code instead(ANY,
 * ChoosePlayerEffect over the drawer's opponents with a library card, chosen by the drawer, then
 * ExileTopCardOfOwnLibraryEffect.linkedToSource(playersThisWay(CHOOSE)).exiledFaceDown().exiledBy(triggeringPlayer())
 * .lookedAtByExiler())}: each Shared Fate tracks the cards it exiled, so two are two options). A draw among
 * {@code effects} is its own instruction's: the card it draws unreplaced is that instruction's "that card" ({@code Subjects.cardsThisWay(DRAW)}), not
 * the replaced one's (CR 121.6c).
 *
 * <p>{@link #ofDrawsCausedByCycling} is a condition on the draw's cause: "if a cycling ability of [a card] would cause
 * you to draw a card" replaces only a draw of a cycling ability's instruction (CR 702.29a) whose card matches
 * {@code cycledCard}, judged with the replacement's source as "this" ({@code CardIsSelfPredicate}: "another"). The
 * payload names the cycled card as {@code Subjects.triggeringCards()}, as it last existed once it has left the
 * graveyard (CR 608.2h). Unpredictable Cyclone ({@code instead(ExileCardsFromTopUntilEffect(you(), shares a card type
 * with triggeringCards()), CastCardEffect free of that card, PutCardsIntoLibraryEffect.onBottomInRandomOrder(
 * cardsThisWay(EXILE))).ofDrawsCausedByCycling(another nonland card)}).
 *
 * @param drawers  whose draws it replaces, relative to its source's controller
 * @param optional whether the drawing player may choose not to apply it ("you may")
 * @param effects  what happens instead of the draw; none skips it
 * @param exceptFirstDrawStepDraw whether the first card the drawing player draws in each of their own draw steps is left
 *                 alone ("except the first one they draw in their draw step each turn")
 * @param cycledCard which cycling abilities' draws it replaces: those of a cycling ability of a card matching it;
 *                 {@code null} for every draw
 */
public record DrawReplacementEffect(PlayerRelation drawers, boolean optional, List<CardEffect> effects,
                                    boolean exceptFirstDrawStepDraw, CardPredicate cycledCard) implements CardEffect {

    public DrawReplacementEffect {
        Objects.requireNonNull(drawers, "drawers");
        effects = List.copyOf(effects);
        if (effects.stream().anyMatch(effect -> !TargetSpec.NONE.equals(effect.targetSpec()))) {
            throw new IllegalArgumentException("A static draw replacement targets nothing: " + effects);
        }
    }

    public DrawReplacementEffect(PlayerRelation drawers, boolean optional, List<CardEffect> effects) {
        this(drawers, optional, effects, false, null);
    }

    /** "If you would draw a card, you may [effects] instead"; no effects is "you may skip that draw instead". */
    public static DrawReplacementEffect mayInstead(CardEffect... effects) {
        return new DrawReplacementEffect(PlayerRelation.SELF, true, List.of(effects));
    }

    /** "If you would draw a card, [effects] instead." */
    public static DrawReplacementEffect instead(CardEffect... effects) {
        return new DrawReplacementEffect(PlayerRelation.SELF, false, List.of(effects));
    }

    /** "If [drawers] would draw a card, [effects] instead." */
    public static DrawReplacementEffect instead(PlayerRelation drawers, CardEffect... effects) {
        return new DrawReplacementEffect(drawers, false, List.of(effects));
    }

    /** This replacement, but not of the first card the drawing player draws in each of their own draw steps. */
    public DrawReplacementEffect exceptFirstDrawInEachDrawStep() {
        return new DrawReplacementEffect(drawers, optional, effects, true, cycledCard);
    }

    /**
     * This replacement, but only "if a cycling ability of [a card matching {@code cycledCard}] would cause you to draw a
     * card" (CR 702.29a); {@code CardIsSelfPredicate} in it is the replacement's source card.
     */
    public DrawReplacementEffect ofDrawsCausedByCycling(CardPredicate cycledCard) {
        return new DrawReplacementEffect(drawers, optional, effects, exceptFirstDrawStepDraw,
                Objects.requireNonNull(cycledCard, "cycledCard"));
    }

    /** Whether its effects are tied to its source (CR 607.2b): the same replacement of another object does otherwise. */
    @Override
    public boolean tiedToItsSource() {
        return effects.stream().anyMatch(CardEffect::tiedToItsSource);
    }

    /** As the drawing player's offer of an optional replacement, the draw waits for the answer. */
    @Override
    public boolean pausesDrawInstruction() {
        return true;
    }
}
