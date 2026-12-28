package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Look at (or reveal) the top {@code lookCount} cards of your library, choose up to
 * {@code chooseCount} of them (optionally restricted to {@code choosePredicate}) to put to
 * {@code chosenDestination}, and put the rest to {@code restDestination}. Collapses the "look at
 * top N, choose some" family:
 *
 * <ul>
 *   <li>{@link #chooseOneToHandRestOnBottom(DynamicAmount)} — one to hand, rest on the bottom of
 *       the library (Stress Dream {@code Fixed(2)}; Shrine of Piercing Vision
 *       {@code CountersOnSource(CHARGE)}; Jar of Eyeballs {@code XValue()} from its remove-counters
 *       cost).</li>
 *   <li>{@link #chooseNToHandRestOnBottomRandom(DynamicAmount, int)} — N to hand, rest on the
 *       bottom in a random order (Memory Deluge: look = {@code ManaSpentToCast()}, choose = 2).</li>
 *   <li>{@link #chooseNToHandRestToGraveyard(int, int, CardPredicate, boolean)} — up to N to hand,
 *       rest into the graveyard, optionally filtered / revealed (Forbidden Alchemy, Dark Bargain,
 *       Tower Geist, Tracker's Instincts). With {@code chooseCount == lookCount} this is also the
 *       choice-free "reveal N, put all matching into your hand, rest into your graveyard" shape
 *       (Mulch) — every eligible card auto-moves to hand.</li>
 *   <li>{@link #chooseOneToHandRestOnTop(int)} — one to hand, the rest back on top of the library
 *       in any order (Diabolic Vision).</li>
 *   <li>{@link #chooseOneToHandRestToExile(DynamicAmount)} — one to hand, exile the rest (Browse).</li>
 *   <li>{@link #mayExileOneMatchingRestToHand(int, CardPredicate)} — you may exile one matching card
 *       straight from among them, the rest into your hand; the exile is the resolution's
 *       {@code StepKind.EXILE} step, so a later step names the card with
 *       {@code Subjects.cardsThisWay(StepKind.EXILE)} (Make Your Own Luck + {@code PlotExiledCardsEffect}).</li>
 *   <li>{@link #mayRevealOneToHandRestOnBottom(int, CardPredicate)} /
 *       {@link #mayRevealAnyNumberToHandRestOnBottom(int, CardPredicate)} /
 *       {@link #mayRevealUpToToHandRestOnBottom(int, CardPredicate, int)} — optional ("may")
 *       reveal-matching-to-hand picks, rest on the bottom (Commune with Nature, Lead the Stampede,
 *       Follow the Lumarets, ...). The look is private; the chosen cards are revealed.</li>
 *   <li>{@link #mayRevealOneToHandRestToGraveyard(int, CardPredicate)} — optional public reveal of
 *       the top N, you may put one matching card into your hand, rest into the graveyard
 *       (Grisly Salvage), or {@link #mayRevealUpToToHandRestToGraveyard(int, CardPredicate,
 *       DynamicAmount)} for a rider that only changes how many are kept (Gather the Pack).</li>
 *   <li>{@link #mayPutMatchingOntoBattlefield(int, CardPredicate)} — you may put one matching card
 *       onto the battlefield, rest on the bottom (Mayael the Anima; Mitotic Manipulation via
 *       {@code CardSharesNameWithAPermanentPredicate}).</li>
 *   <li>{@link #mayPutAnyNumberMatchingOntoBattlefieldRestOnBottomRandom(int, CardPredicate)} — you
 *       may put any number of matching cards onto the battlefield; the rest go on the bottom in a
 *       random order (Nissa, Genesis Mage −10).</li>
 *   <li>{@link #putOneOnTopRestOnBottom(DynamicAmount)} — put one back on top, rest on the bottom (Cream of
 *       the Crop, X its triggering creature's power).</li>
 *   <li>{@link #putOneOnTopRestOnBottomRandom(DynamicAmount)} — put one back on top, rest on the bottom in a
 *       random order (Aladdin's Lamp).</li>
 *   <li>{@link #mayPutOneOnTopRestToGraveyard(int)} — you may put one back on top, rest into the
 *       graveyard (Gutless Plunderer).</li>
 * </ul>
 *
 * <p>A look is no search (CR 701.23a), and it leaves the cards in the library (CR 701.20b, 701.20e). The effect is a
 * shorthand: {@link #followingSteps}, the choice and the moves, are resolved after the look. The cards are picked in the
 * window a library search uses or in a list of every looked-at card ({@link #choosesInSearchWindow}). Only the forms that put cards from that list onto the battlefield still move the
 * cards themselves ({@link #movesTheCards}).
 *
 * <p>The effect is a {@code StepKind.CHOOSE} step: it begins as nothing and records the chosen cards, unasked or as its
 * pick is answered, so "if you didn't put a card into your hand this way" is a following
 * {@code ConditionalEffect(new NotCondition(new HappenedThisWay(StepKind.CHOOSE)), …)}, "if it's legendary"
 * {@code HappenedThisWay.toACard(StepKind.CHOOSE, filter)} and "life equal to that card's mana value"
 * {@code AmountThisWay.chosenManaValue()}; the forms that move the cards themselves record nothing. The cards put into the
 * graveyard are its {@code StepKind.PUT_INTO_GRAVEYARD} step, those exiled its {@code StepKind.EXILE} step.
 *
 * <p>A look with something of its own to do is written as steps after {@link LookAtTopCardsOfTargetLibraryEffect}:
 * another player's library, "a creature card and/or a land card" (Gift of the Gargantuan), a chosen card that is cast,
 * copied or put somewhere by a rule of the card. One card to each of several destinations is
 * {@link LookAtTopCardsDistributeEffect} (Telling Time, Moment of Truth, Expressive Iteration).
 *
 * @param lookCount         how many cards to look at / reveal from the top of the library
 * @param chooseCount       the maximum number of cards to choose
 * @param choosePredicate   when non-null, only matching cards are eligible to be chosen
 * @param restDestination   where the not-chosen cards go ({@code BOTTOM_OF_LIBRARY},
 *                          {@code BOTTOM_OF_LIBRARY_RANDOM}, {@code TOP_OF_LIBRARY},
 *                          {@code HAND}, {@code GRAVEYARD} or {@code EXILE})
 * @param reveal            when true the whole look is public (the looked-at cards are logged) —
 *                          distinct from the may-reveal flows, which reveal only the chosen cards
 * @param chosenDestination where the chosen cards go ({@code HAND}, {@code BATTLEFIELD} or
 *                          {@code TOP_OF_LIBRARY})
 * @param optional          when true the choice is a "may" or an "up to": the player can decline or pick fewer;
 *                          otherwise they pick {@code chooseCount} cards, or all there are when there are no more
 * @param chooseManaValueAtMost when non-null, only cards with mana value at most this
 *                              resolution-time amount are eligible for selection
 * @param recordChosenCount when true, records the number of selected cards as the stack entry's
 *                          event value for a following effect
 * @param cloakChosenPermanents when true, chosen permanents enter the battlefield cloaked
 * @param battlefieldSelectionFollowUp optional follow-up after battlefield selections
 * @param selectedCardMayGoToHandIfBattlefieldDeclined when true, a declined battlefield pick may
 *                                                     instead be put into hand
 * @param chooseTotalManaValueAtMost when non-null, the selected cards' combined mana value may not
 *                                  exceed this resolution-time amount
 * @param battlefieldEntryReplacement optional replacement applied as a selected permanent enters
 * @param exileBeforeChoosing when true, the whole top-card group is exiled before the choice (Xenagos, the Reveler)
 */
public record LookAtTopCardsEffect(
        DynamicAmount lookCount,
        DynamicAmount chooseCount,
        CardPredicate choosePredicate,
        LookDestination restDestination,
        boolean reveal,
        LibrarySearchDestination chosenDestination,
        boolean optional,
        DynamicAmount chooseManaValueAtMost,
        boolean recordChosenCount,
        boolean cloakChosenPermanents,
        LibrarySelectionFollowUp battlefieldSelectionFollowUp,
        boolean selectedCardMayGoToHandIfBattlefieldDeclined,
        EnterWithCountersEffect battlefieldEntryReplacement,
        DynamicAmount chooseTotalManaValueAtMost,
        boolean exileBeforeChoosing) implements CardEffect {

    /** A look with nothing more to say about the chosen cards than where they go. */
    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional,
                null, false, false, null, false, null, null, false);
    }

    /** Mandatory choose-to-hand shape. */
    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal,
                LibrarySearchDestination.HAND, false);
    }

    /** Publicly reveals the looked-at cards ("reveal the top six cards of your library") rather than only looking. */
    public LookAtTopCardsEffect withRevealedTopCards() {
        return new LookAtTopCardsEffect(
                lookCount, chooseCount, choosePredicate, restDestination, true, chosenDestination, optional,
                chooseManaValueAtMost, recordChosenCount, cloakChosenPermanents, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost,
                exileBeforeChoosing);
    }

    /** Lets only cards with mana value {@code max} or less be chosen, worked out as the effect resolves. */
    public LookAtTopCardsEffect withManaValueAtMost(DynamicAmount max) {
        return new LookAtTopCardsEffect(
                lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional,
                max, recordChosenCount, cloakChosenPermanents, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost,
                exileBeforeChoosing);
    }

    /** Exiles the entire top-card group before the battlefield cards are chosen. */
    public LookAtTopCardsEffect withExileBeforeChoosing() {
        return new LookAtTopCardsEffect(
                lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional,
                chooseManaValueAtMost, recordChosenCount, cloakChosenPermanents, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost,
                true);
    }

    /** Does {@code followUp} with the permanents the choice put onto the battlefield. */
    public LookAtTopCardsEffect withFollowUp(LibrarySelectionFollowUp followUp) {
        return new LookAtTopCardsEffect(
                lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional,
                chooseManaValueAtMost, recordChosenCount, cloakChosenPermanents, followUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost,
                exileBeforeChoosing);
    }

    /** Puts the chosen permanents onto the battlefield with the counters {@code replacement} says. */
    public LookAtTopCardsEffect withEntryReplacement(EnterWithCountersEffect replacement) {
        return new LookAtTopCardsEffect(
                lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional,
                chooseManaValueAtMost, recordChosenCount, cloakChosenPermanents, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, replacement, chooseTotalManaValueAtMost,
                exileBeforeChoosing);
    }

    /** Holds the combined mana value of the chosen cards to {@code max}, worked out as the effect resolves. */
    public LookAtTopCardsEffect withTotalManaValueAtMost(DynamicAmount max) {
        return new LookAtTopCardsEffect(
                lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional,
                chooseManaValueAtMost, recordChosenCount, cloakChosenPermanents, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, max,
                exileBeforeChoosing);
    }

    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldElseToHandRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, DynamicAmount chooseManaValueAtMost) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.BATTLEFIELD, true,
                chooseManaValueAtMost, false, false, null, true, null, null, false);
    }

    /** One card to hand, the rest on the bottom of the library. */
    public static LookAtTopCardsEffect chooseOneToHandRestOnBottom(DynamicAmount lookCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY, false);
    }

    /**
     * {@code chooseCount} cards to hand; the rest go on the bottom of the library in a
     * random order (no player reorder). Memory Deluge.
     */
    public static LookAtTopCardsEffect chooseNToHandRestOnBottomRandom(
            DynamicAmount lookCount, int chooseCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(chooseCount), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false);
    }

    /**
     * Look at the top cards, then put up to {@code chooseCount} of them (possibly none) into your
     * hand and the rest on the bottom of the library in a random order. Unlike
     * {@link #chooseNToHandRestOnBottomRandom(DynamicAmount, int)} the choice is optional, so the
     * player may take fewer cards, even when the library holds no more than {@code chooseCount}
     * (Thassa's Intervention).
     */
    public static LookAtTopCardsEffect chooseUpToNToHandRestOnBottomRandom(
            DynamicAmount lookCount, int chooseCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(chooseCount), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.HAND, true);
    }

    /** One card to hand, the rest back on top of the library in any order (Diabolic Vision). */
    public static LookAtTopCardsEffect chooseOneToHandRestOnTop(int lookCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.TOP_OF_LIBRARY, false);
    }

    /** One card to hand, exile the rest (Browse). */
    public static LookAtTopCardsEffect chooseOneToHandRestToExile(DynamicAmount lookCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), null,
                LookDestination.EXILE, false);
    }

    /**
     * You may exile one matching looked-at card, the rest into your hand. The exiled card is the resolution's
     * {@code StepKind.EXILE} step for a later step to read (Make Your Own Luck's "it becomes plotted").
     */
    public static LookAtTopCardsEffect mayExileOneMatchingRestToHand(int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.HAND, false, LibrarySearchDestination.EXILE, true);
    }

    /**
     * "Exile one of those cards and put the rest on the bottom of your library in a random order": the exile is the
     * resolution's {@code StepKind.EXILE} step, so "you may play the exiled card this turn" follows as
     * {@code AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE))} (Florian, Voldaren Scion).
     */
    public static LookAtTopCardsEffect exileOneRestOnBottomRandom(DynamicAmount lookCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.EXILE, false);
    }

    /**
     * "Look at the top N cards of your library. Exile one of them face down …, then put the rest on the bottom of your
     * library in any order": the exile is the resolution's {@code StepKind.EXILE} step, and the player may go on looking
     * at the card in exile (CR 406.3); "with a hatching counter on it" follows as
     * {@code PutCounterOnExiledCardsEffect.onCardsExiledThisWay(CounterType.HATCHING)} (The Dragon-Kami Reborn).
     */
    public static LookAtTopCardsEffect exileOneFaceDownRestOnBottom(int lookCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY, false, LibrarySearchDestination.EXILE_FACE_DOWN, false);
    }

    /** As {@link #exileOneFaceDownRestOnBottom}, the rest in a random order (Discover the Impossible). */
    public static LookAtTopCardsEffect exileOneFaceDownRestOnBottomRandom(int lookCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.EXILE_FACE_DOWN, false);
    }

    /**
     * "You may exile [a matching card | one of those cards] from among them. Put the rest on the bottom of your library
     * in a random order", the exile the resolution's {@code StepKind.EXILE} step ({@code choosePredicate} {@code null}
     * for any card): Nahiri's Warcrafting, Feral Encounter, Djeru and Hazoret, each followed by its play permission over
     * {@code Subjects.cardsThisWay(StepKind.EXILE)}.
     */
    public static LookAtTopCardsEffect mayExileOneRestOnBottomRandom(DynamicAmount lookCount,
                                                                   CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.EXILE, true);
    }

    /** {@code chooseCount} cards to hand, the rest into the graveyard. */
    public static LookAtTopCardsEffect chooseNToHandRestToGraveyard(int lookCount, int chooseCount) {
        return chooseNToHandRestToGraveyard(lookCount, chooseCount, null, false);
    }

    /** {@code chooseCount} matching cards to hand ({@code reveal}: every looked-at card is revealed), the rest into the graveyard. */
    public static LookAtTopCardsEffect chooseNToHandRestToGraveyard(
            int lookCount, int chooseCount, CardPredicate choosePredicate, boolean reveal) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(chooseCount), choosePredicate,
                LookDestination.GRAVEYARD, reveal);
    }

    /** You may reveal one matching card and put it into your hand; the rest go to the bottom. */
    public static LookAtTopCardsEffect mayRevealOneToHandRestOnBottom(int lookCount, CardPredicate choosePredicate) {
        return mayRevealUpToToHandRestOnBottom(lookCount, choosePredicate, 1);
    }

    /** You may reveal any number of matching cards and put them into your hand; the rest go to the bottom. */
    public static LookAtTopCardsEffect mayRevealAnyNumberToHandRestOnBottom(int lookCount, CardPredicate choosePredicate) {
        return mayRevealUpToToHandRestOnBottom(lookCount, choosePredicate, Integer.MAX_VALUE);
    }

    /** You may reveal up to {@code maxReveal} matching cards and put them into your hand; the rest go to the bottom. */
    public static LookAtTopCardsEffect mayRevealUpToToHandRestOnBottom(
            int lookCount, CardPredicate choosePredicate, int maxReveal) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(maxReveal), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY, false, LibrarySearchDestination.HAND, true);
    }

    /**
     * You may reveal up to {@code maxReveal} matching cards and put them into your hand; the rest go on
     * the bottom of the library in a random order (no player reorder).
     */
    public static LookAtTopCardsEffect mayRevealUpToToHandRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, int maxReveal) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(maxReveal), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.HAND, true);
    }

    /**
     * You may reveal one matching card and put it into your hand; the rest go on the bottom of the
     * library in a random order (no player reorder).
     */
    public static LookAtTopCardsEffect mayRevealOneToHandRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.HAND, true);
    }

    /**
     * Reveal the top {@code lookCount} cards publicly; you may put one matching card into your
     * hand; the rest go into your graveyard (Grisly Salvage).
     */
    public static LookAtTopCardsEffect mayRevealOneToHandRestToGraveyard(
            int lookCount, CardPredicate choosePredicate) {
        return mayRevealUpToToHandRestToGraveyard(lookCount, choosePredicate, new Fixed(1));
    }

    /**
     * Look at the top {@code lookCount} cards; you may reveal one matching card and put it into your
     * hand; the rest go into your graveyard. The looked-at cards stay hidden until the chosen card is
     * revealed (Tapping at the Window).
     */
    public static LookAtTopCardsEffect mayChooseOneToHandRestToGraveyard(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.GRAVEYARD, false, LibrarySearchDestination.HAND, true);
    }

    /**
     * Reveal the top {@code lookCount} cards publicly; you may put up to {@code chooseCount}
     * matching cards into your hand; the rest go into your graveyard. The dynamic choose count
     * carries riders that only change the number kept (Gather the Pack's spell mastery).
     */
    public static LookAtTopCardsEffect mayRevealUpToToHandRestToGraveyard(
            int lookCount, CardPredicate choosePredicate, DynamicAmount chooseCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), chooseCount, choosePredicate,
                LookDestination.GRAVEYARD, true, LibrarySearchDestination.HAND, true);
    }

    /** You may put one matching card onto the battlefield; the rest go to the bottom. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefield(int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY, false, LibrarySearchDestination.BATTLEFIELD, true);
    }

    /** Put one matching card onto the battlefield and the rest into the graveyard. */
    public static LookAtTopCardsEffect putOneMatchingOntoBattlefieldRestToGraveyard(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.GRAVEYARD, true, LibrarySearchDestination.BATTLEFIELD, false);
    }

    /** You may put one matching card onto the battlefield; the rest go to the bottom randomly. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.BATTLEFIELD, true);
    }

    /** You may put one matching card onto the battlefield; the rest go to the bottom randomly. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, LibrarySelectionFollowUp followUp) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.BATTLEFIELD, true)
                .withFollowUp(followUp);
    }

    /** You may put one matching card within a dynamic mana-value cap onto the battlefield. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, DynamicAmount chooseManaValueAtMost) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, true).withManaValueAtMost(chooseManaValueAtMost);
    }

    /** You may put one matching card within a mana-value cap onto the battlefield with a replacement. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, DynamicAmount chooseManaValueAtMost,
            EnterWithCountersEffect battlefieldEntryReplacement) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.BATTLEFIELD, true)
                .withManaValueAtMost(chooseManaValueAtMost)
                .withEntryReplacement(battlefieldEntryReplacement);
    }

    /** You may put one matching card onto the battlefield tapped; the rest go to the bottom randomly. */
    public static LookAtTopCardsEffect mayPutOneMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD_TAPPED, true);
    }

    /**
     * You may put any number of matching cards onto the battlefield; the rest go on the bottom of
     * the library in a random order (Nissa, Genesis Mage −10).
     */
    public static LookAtTopCardsEffect mayPutAnyNumberMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate) {
        return mayPutAnyNumberMatchingOntoBattlefieldRestOnBottomRandom(
                lookCount, choosePredicate, null);
    }

    public static LookAtTopCardsEffect mayPutAnyNumberMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, LibrarySelectionFollowUp followUp) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(lookCount), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.BATTLEFIELD, true)
                .withFollowUp(followUp);
    }

    /** Put any number of matching cards onto the battlefield and the rest into your hand. */
    public static LookAtTopCardsEffect putAnyNumberMatchingOntoBattlefieldRestToHand(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(lookCount), choosePredicate,
                LookDestination.HAND, false, LibrarySearchDestination.BATTLEFIELD, true);
    }

    /** You may put any number of matching cards onto the battlefield tapped; the rest are shuffled into the library. */
    public static LookAtTopCardsEffect mayPutAnyNumberMatchingOntoBattlefieldTappedShuffleRest(
            DynamicAmount lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(lookCount, lookCount, choosePredicate,
                LookDestination.SHUFFLE_INTO_LIBRARY, true,
                LibrarySearchDestination.BATTLEFIELD_TAPPED, true);
    }

    /** Choose exactly two of the top five cards to enter the battlefield cloaked. */
    public static LookAtTopCardsEffect cloakTwoFromTopFive() {
        return new LookAtTopCardsEffect(new Fixed(5), new Fixed(2), null, LookDestination.BOTTOM_OF_LIBRARY_RANDOM,
                false, LibrarySearchDestination.BATTLEFIELD, false, null, false, true, null, false, null, null, false);
    }

    /** You may put up to {@code maxCount} matching cards onto the battlefield tapped; the rest go
     * to the bottom randomly, optionally recording the selected count for a following effect. */
    public static LookAtTopCardsEffect mayPutUpToMatchingOntoBattlefieldTappedRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, int maxCount, boolean recordChosenCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(maxCount), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD_TAPPED, true, null, recordChosenCount, false, null, false, null,
                null, false);
    }

    /** You may put up to {@code maxCount} matching cards onto the battlefield within a total mana-value cap. */
    public static LookAtTopCardsEffect mayPutUpToMatchingOntoBattlefieldRestOnBottomRandomWithinTotalManaValue(
            int lookCount, CardPredicate choosePredicate, int maxCount, int maxTotalManaValue) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(maxCount), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.BATTLEFIELD, true)
                .withTotalManaValueAtMost(new Fixed(maxTotalManaValue));
    }

    /** Put one of the looked-at cards on top of your library and the rest on the bottom. */
    public static LookAtTopCardsEffect putOneOnTopRestOnBottom(int lookCount) {
        return putOneOnTopRestOnBottom(new Fixed(lookCount));
    }

    /**
     * Put one of the {@code lookCount} looked-at cards on top of your library and the rest on the bottom, the count read
     * as the effect resolves (Cream of the Crop's "where X is that creature's power", {@code TriggeringPermanentPower}).
     */
    public static LookAtTopCardsEffect putOneOnTopRestOnBottom(DynamicAmount lookCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY, false, LibrarySearchDestination.TOP_OF_LIBRARY, false);
    }

    /**
     * "Look at the top X cards of your library, put all but one of them on the bottom of your library in a random
     * order": one of the {@code lookCount} looked-at cards stays on top, the count read as the effect resolves
     * (Aladdin's Lamp, {@code new XValue()}).
     */
    public static LookAtTopCardsEffect putOneOnTopRestOnBottomRandom(DynamicAmount lookCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.TOP_OF_LIBRARY, false);
    }

    /** You may put one matching card on top of your library and the rest on the bottom randomly. */
    public static LookAtTopCardsEffect mayPutMatchingOnTopRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.TOP_OF_LIBRARY, true);
    }

    /** You may reveal any number of matching cards onto the top of your library; the rest go on the bottom. */
    public static LookAtTopCardsEffect mayRevealAnyNumberOnTopRestOnBottom(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(lookCount), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY, false,
                LibrarySearchDestination.TOP_OF_LIBRARY, true);
    }

    /** You may put one of the looked-at cards on top of your library and the rest into your graveyard. */
    public static LookAtTopCardsEffect mayPutOneOnTopRestToGraveyard(int lookCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.GRAVEYARD, false, LibrarySearchDestination.TOP_OF_LIBRARY, true);
    }

    /** Put one of the looked-at cards into the graveyard and the rest back on top of the library. */
    public static LookAtTopCardsEffect putOneIntoGraveyardRestOnTop(int lookCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.TOP_OF_LIBRARY, false, LibrarySearchDestination.GRAVEYARD, false);
    }

    /**
     * Whether the cards are chosen in the window a library search uses, one after another, when up to {@code count} are,
     * rather than in a list that shows every looked-at card.
     */
    private boolean choosesInSearchWindow(int count) {
        boolean restInOrderOrGraveyard = restDestination == LookDestination.BOTTOM_OF_LIBRARY
                || restDestination == LookDestination.GRAVEYARD;
        return switch (chosenDestination) {
            case BATTLEFIELD, BATTLEFIELD_TAPPED -> count == 1 && restInOrderOrGraveyard && chooseManaValueAtMost == null
                    && chooseTotalManaValueAtMost == null && !recordChosenCount && battlefieldSelectionFollowUp == null
                    && battlefieldEntryReplacement == null && !selectedCardMayGoToHandIfBattlefieldDeclined
                    && !cloakChosenPermanents;
            case TOP_OF_LIBRARY -> restDestination != LookDestination.BOTTOM_OF_LIBRARY || choosePredicate == null
                    || !optional || count <= 1;
            case HAND -> optional ? count == 1 && restInOrderOrGraveyard
                    : restDestination == LookDestination.TOP_OF_LIBRARY;
            default -> true;
        };
    }

    /**
     * Whether the effect takes the looked-at cards out of the library and moves them itself as up to {@code count} of them
     * are chosen in a list: only where that puts them onto the battlefield. Every other look is {@link #followingSteps}.
     */
    public boolean movesTheCards(int count) {
        return (chosenDestination == LibrarySearchDestination.BATTLEFIELD
                || chosenDestination == LibrarySearchDestination.BATTLEFIELD_TAPPED) && !choosesInSearchWindow(count);
    }

    /**
     * What a look that doesn't {@link #movesTheCards move the cards itself} does behind the look, which leaves the
     * {@code seenCount} cards in the library as its {@code StepKind.LOOK} step ({@code StepKind.REVEAL} when it reveals
     * them): up to {@code maxCount} cards matching {@code eligible}, {@link #choosePredicate()} as it is bound, are chosen
     * among them, the chosen ones are moved, and then the rest.
     */
    public List<CardEffect> followingSteps(int maxCount, int seenCount, CardPredicate eligible) {
        StepKind seen = reveal ? StepKind.REVEAL : StepKind.LOOK;
        CardSubject chosen = Subjects.cardsThisWay(StepKind.CHOOSE);
        CardSubject cards = Subjects.cardsThisWay(seen, eligible);
        int count = Math.min(maxCount, seenCount);
        List<CardEffect> steps = new ArrayList<>();
        steps.add(choosesInSearchWindow(maxCount) ? choiceInSearchWindow(cards, count)
                : choiceInWholeList(cards, count, maxCount >= seenCount));
        if (!reveal && optional && choosePredicate != null && (chosenDestination == LibrarySearchDestination.HAND
                || chosenDestination == LibrarySearchDestination.TOP_OF_LIBRARY)) {
            // A card of a stated quality is shown to be one ("you may reveal a creature card from among them").
            steps.add(new RevealCardsEffect(chosen));
        }
        steps.add(switch (chosenDestination) {
            case BATTLEFIELD -> new PutCardsOntoBattlefieldEffect(chosen);
            case BATTLEFIELD_TAPPED -> new PutCardsOntoBattlefieldEffect(chosen).enteringTapped();
            case TOP_OF_LIBRARY -> choosesInSearchWindow(maxCount)
                    ? PutCardsIntoLibraryEffect.onTop(chosen).asTheyWerePicked() : PutCardsIntoLibraryEffect.onTop(chosen);
            case GRAVEYARD -> new PutCardsIntoGraveyardEffect(chosen);
            case EXILE -> ExileCardsEffect.cards(chosen);
            case EXILE_FACE_DOWN -> ExileCardsEffect.cards(chosen)
                    .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK);
            case HAND -> new PutCardsIntoHandEffect(chosen);
            default -> throw new IllegalStateException("No look puts the chosen card there: " + chosenDestination);
        });
        CardSubject rest = Subjects.theRest(seen);
        steps.add(switch (restDestination) {
            case BOTTOM_OF_LIBRARY -> PutCardsIntoLibraryEffect.onBottom(rest);
            case BOTTOM_OF_LIBRARY_RANDOM -> PutCardsIntoLibraryEffect.onBottomInRandomOrder(rest);
            case TOP_OF_LIBRARY -> PutCardsIntoLibraryEffect.onTop(rest);
            case GRAVEYARD -> new PutCardsIntoGraveyardEffect(rest);
            case HAND -> new PutCardsIntoHandEffect(rest);
            case EXILE -> ExileCardsEffect.cards(rest);
            case SHUFFLE_INTO_LIBRARY -> throw new IllegalStateException("No such look shuffles the rest in");
        });
        return steps;
    }

    /**
     * The choice of up to {@code count} of {@code cards} in a list of every looked-at card: all of them are taken unasked
     * where that many have to be and there are no more. {@code anyNumber} says that nothing bounds how many may be.
     */
    private ChooseCardEffect choiceInWholeList(CardSubject cards, int count, boolean anyNumber) {
        ChooseCardEffect choice = optional ? ChooseCardEffect.upTo(cards, count, "those cards")
                : ChooseCardEffect.exactly(cards, count, "those cards");
        String quality = choosePredicate == null ? "card" : CardPredicateUtils.describeFilter(choosePredicate);
        String what = (quality.matches("(?i)[aeiou].*") ? "an " : "a ") + quality;
        String several = (!optional ? "{max} " : anyNumber ? "any number of " : "up to {max} ") + quality + "s";
        boolean onTop = chosenDestination == LibrarySearchDestination.TOP_OF_LIBRARY;
        String where = onTop ? " on top of your library in any order. " : " into your hand. ";
        String rest = switch (restDestination) {
            case GRAVEYARD -> "Put the rest into your graveyard.";
            case EXILE -> "Exile the rest.";
            case BOTTOM_OF_LIBRARY_RANDOM -> "Put the rest on the bottom of your library in a random order.";
            default -> "Put the rest on the bottom of your library in any order.";
        };
        boolean shown = !reveal && optional && choosePredicate != null;
        String verb = shown ? "You may reveal " : optional ? "You may put " : "Put ";
        return choice.pickingInWholeList(
                verb + what + " from among them" + (shown ? " and put it" : "") + where + rest,
                verb + several + " from among them" + (shown ? " and put them" : "") + where + rest);
    }

    /** The choice itself: a lone card that has to go back on top, into the hand or face down into exile is taken unasked. */
    private ChooseCardEffect choiceInSearchWindow(CardSubject cards, int count) {
        String label = "one of those cards";
        ChooseCardEffect choice = optional ? ChooseCardEffect.upTo(cards, count, label)
                : chosenDestination == LibrarySearchDestination.TOP_OF_LIBRARY
                || chosenDestination == LibrarySearchDestination.HAND
                || chosenDestination == LibrarySearchDestination.EXILE_FACE_DOWN
                ? ChooseCardEffect.oneOf(cards, label) : ChooseCardEffect.announced(cards, label);
        String quality = choosePredicate == null ? "card" : CardPredicateUtils.describeFilter(choosePredicate);
        return switch (chosenDestination) {
            case BATTLEFIELD, BATTLEFIELD_TAPPED -> choice.pickingInSearchWindow(
                    restDestination == LookDestination.GRAVEYARD
                            ? "Choose a card to put onto the battlefield. The rest go into your graveyard."
                            : "You may put one of these cards onto the battlefield.");
            case TOP_OF_LIBRARY -> topChoice(choice, count);
            case GRAVEYARD -> choice.pickingInSearchWindow(
                    "Put one card into your graveyard. Put the rest back on top of your library.");
            case EXILE, EXILE_FACE_DOWN -> choice.pickingInSearchWindow((optional ? "You may exile a " : "Exile a ")
                    + quality + " from among them"
                    + (chosenDestination == LibrarySearchDestination.EXILE_FACE_DOWN ? " face down. " : ". ")
                    + (restDestination == LookDestination.HAND ? "Put the rest into your hand."
                    : restDestination == LookDestination.BOTTOM_OF_LIBRARY_RANDOM
                    ? "Put the rest on the bottom of your library in a random order."
                    : "Put the rest on the bottom of your library in any order."));
            default -> choice.pickingInSearchWindow(!optional
                    ? "Put one of these cards into your hand. The rest go back on top of your library in any order."
                    : reveal ? "You may put a " + quality + " from among them into your hand."
                    : "You may reveal a " + quality + " from among them and put it into your hand.");
        };
    }

    private ChooseCardEffect topChoice(ChooseCardEffect choice, int count) {
        if (optional && restDestination == LookDestination.GRAVEYARD) {
            return choice.pickingInSearchWindow(count == 1
                            ? "You may put one card on top of your library. The rest go into your graveyard."
                            : "You may put up to " + count + " cards on top of your library. The rest go into your "
                            + "graveyard.",
                    "You may put another card on top of your library. The rest go into your graveyard.");
        }
        if (restDestination == LookDestination.BOTTOM_OF_LIBRARY_RANDOM) {
            return choice.pickingInSearchWindow("You may put one of those cards on top of your library. "
                    + "The rest go to the bottom of your library in a random order.");
        }
        return choice.pickingInSearchWindow(optional && choosePredicate != null
                ? "You may reveal a matching card from among them and put it on top of your library. "
                + "The rest go to the bottom of your library in any order."
                : "Put one card on top of your library. The rest go to the bottom of your library.");
    }
}
