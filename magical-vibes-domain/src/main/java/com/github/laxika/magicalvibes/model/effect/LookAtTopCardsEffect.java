package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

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
 * <p>Still separate records (genuinely different mechanics): the hand/top/bottom three-way split
 * ({@code LookAtTopCardsHandTopBottomEffect}), the two-bounded-picks Gift of the Gargantuan / Benefaction
 * of Rhonas shape ({@code LookAtTopCardsRevealTwoTypesToHandThenRestEffect}), the attachment-relative
 * Call to the Kindred shape, the X-based multi-select-to-battlefield shape, and the target-library
 * family ({@link LookAtTopCardsOfTargetLibraryEffect}).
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
 * @param optional          when true the choice is a "may" — the player can decline / pick fewer,
 *                          and no auto-move-to-hand shortcut applies
 * @param gainLifeEqualToChosenCardManaValue when true, gain life equal to the mana value of the
 *                                           chosen card
 * @param chooseManaValueAtMost when non-null, only cards with mana value at most this
 *                              resolution-time amount are eligible for selection
 * @param effectIfNoCardChosen optional effect inserted after this effect when the optional choice
 *                             finds or selects no card
 * @param recordChosenCount when true, records the number of selected cards as the stack entry's
 *                          event value for a following effect
 * @param selectedCardPredicate optional predicate for a selected-card follow-up effect
 * @param effectIfSelectedCardMatches optional effect inserted when a selected card matches
 * @param exactChooseCount when true, the choice must contain exactly {@code chooseCount} cards
 * @param grantHaste when true, a chosen permanent entering the battlefield gains haste
 * @param returnToHandAtEndStep when true, grants a chosen permanent a recurring ability to return itself
 *                              to its owner's hand at the beginning of its controller's end step
 * @param cloakChosenPermanents when true, chosen permanents enter the battlefield cloaked
 * @param payLifePerSelectedCard life paid for each selected card, when non-zero
 * @param battlefieldSelectionFollowUp optional follow-up after battlefield selections
 * @param selectedCardMayGoToHandIfBattlefieldDeclined when true, a declined battlefield pick may
 *                                                     instead be put into hand
 * @param chooseTotalManaValueAtMost when non-null, the selected cards' combined mana value may not
 *                                  exceed this resolution-time amount
 * @param battlefieldEntryReplacement optional replacement applied as a selected permanent enters
 * @param gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard when true, gain life equal to the
 *        greatest power among the cards this effect puts into the graveyard
 * @param exileBeforeChoosing when true, the whole top-card group is exiled before the choice
 * @param returnToHandAtNextEndStep when true, a chosen permanent is returned to its owner's hand at
 *                                  the beginning of the next end step (Anzrag's Rampage)
 * @param recordGraveyardCount when true, records the number of cards actually put into the graveyard
 * @param orderedBottomViaRevealChoice when true, an optional to-hand pick of any size is offered as a
 *        multi-card reveal choice and the rest go to the bottom in an order the player chooses
 */
public record LookAtTopCardsEffect(
        DynamicAmount lookCount,
        DynamicAmount chooseCount,
        CardPredicate choosePredicate,
        LookDestination restDestination,
        boolean reveal,
        LibrarySearchDestination chosenDestination,
        boolean optional,
        boolean gainLifeEqualToChosenCardManaValue,
        DynamicAmount chooseManaValueAtMost,
        CardEffect effectIfNoCardChosen,
        boolean recordChosenCount,
        int loseLifePerSelectedCard,
        boolean exactChooseCount,
        boolean grantHaste,
        boolean returnToHandAtEndStep,
        boolean cloakChosenPermanents,
        int payLifePerSelectedCard,
        LibrarySelectionFollowUp battlefieldSelectionFollowUp,
        boolean selectedCardMayGoToHandIfBattlefieldDeclined,
        EnterWithCountersEffect battlefieldEntryReplacement,
        DynamicAmount chooseTotalManaValueAtMost,
        CardPredicate selectedCardPredicate, CardEffect effectIfSelectedCardMatches,
        boolean gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, boolean exileBeforeChoosing,
        boolean returnToHandAtNextEndStep,
        boolean recordGraveyardCount,
        boolean orderedBottomViaRevealChoice) implements CardEffect {

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount, CardPredicate choosePredicate,
            LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount, int loseLifePerSelectedCard,
            boolean exactChooseCount, boolean grantHaste, boolean returnToHandAtEndStep,
            boolean cloakChosenPermanents, int payLifePerSelectedCard,
            LibrarySelectionFollowUp battlefieldSelectionFollowUp,
            boolean selectedCardMayGoToHandIfBattlefieldDeclined,
            EnterWithCountersEffect battlefieldEntryReplacement, DynamicAmount chooseTotalManaValueAtMost,
            CardPredicate selectedCardPredicate, CardEffect effectIfSelectedCardMatches,
            boolean gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, boolean exileBeforeChoosing,
            boolean returnToHandAtNextEndStep) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount,
                grantHaste, returnToHandAtEndStep, cloakChosenPermanents, payLifePerSelectedCard,
                battlefieldSelectionFollowUp, selectedCardMayGoToHandIfBattlefieldDeclined,
                battlefieldEntryReplacement, chooseTotalManaValueAtMost, selectedCardPredicate,
                effectIfSelectedCardMatches, gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard,
                exileBeforeChoosing, returnToHandAtNextEndStep, false, false);
    }

    /** Records the cards that actually enter the graveyard for a following effect. */
    public LookAtTopCardsEffect withRecordGraveyardCount() {
        return new LookAtTopCardsEffect(lookCount, chooseCount, choosePredicate, restDestination,
                reveal, chosenDestination, optional, gainLifeEqualToChosenCardManaValue,
                chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount,
                loseLifePerSelectedCard, exactChooseCount, grantHaste, returnToHandAtEndStep,
                cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement,
                chooseTotalManaValueAtMost, selectedCardPredicate, effectIfSelectedCardMatches,
                gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, exileBeforeChoosing,
                returnToHandAtNextEndStep, true, orderedBottomViaRevealChoice);
    }
    public LookAtTopCardsEffect(
        DynamicAmount lookCount,
        DynamicAmount chooseCount,
        CardPredicate choosePredicate,
        LookDestination restDestination,
        boolean reveal,
        LibrarySearchDestination chosenDestination,
        boolean optional,
        boolean gainLifeEqualToChosenCardManaValue,
        DynamicAmount chooseManaValueAtMost,
        CardEffect effectIfNoCardChosen,
        boolean recordChosenCount,
        int loseLifePerSelectedCard,
        boolean exactChooseCount,
        boolean grantHaste,
        boolean returnToHandAtEndStep,
        boolean cloakChosenPermanents,
        int payLifePerSelectedCard,
        LibrarySelectionFollowUp battlefieldSelectionFollowUp,
        boolean selectedCardMayGoToHandIfBattlefieldDeclined,
        EnterWithCountersEffect battlefieldEntryReplacement,
        DynamicAmount chooseTotalManaValueAtMost,
        CardPredicate selectedCardPredicate, CardEffect effectIfSelectedCardMatches,
        boolean gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount, grantHaste, returnToHandAtEndStep, cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp, selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost, selectedCardPredicate, effectIfSelectedCardMatches, gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, false, false);
    }

    /** Publicly reveals the looked-at cards ("reveal the top six cards of your library") rather than only looking. */
    public LookAtTopCardsEffect withRevealedTopCards() {
        return new LookAtTopCardsEffect(lookCount, chooseCount, choosePredicate, restDestination,
                true, chosenDestination, optional, gainLifeEqualToChosenCardManaValue,
                chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount,
                loseLifePerSelectedCard, exactChooseCount, grantHaste, returnToHandAtEndStep,
                cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement,
                chooseTotalManaValueAtMost, selectedCardPredicate, effectIfSelectedCardMatches,
                gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, exileBeforeChoosing,
                returnToHandAtNextEndStep, recordGraveyardCount, orderedBottomViaRevealChoice);
    }

    /** Requires the choice to take exactly {@code chooseCount} cards when that many are eligible. */
    public LookAtTopCardsEffect withExactChooseCount() {
        return new LookAtTopCardsEffect(lookCount, chooseCount, choosePredicate, restDestination,
                reveal, chosenDestination, optional, gainLifeEqualToChosenCardManaValue,
                chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount,
                loseLifePerSelectedCard, true, grantHaste, returnToHandAtEndStep,
                cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement,
                chooseTotalManaValueAtMost, selectedCardPredicate, effectIfSelectedCardMatches,
                gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, exileBeforeChoosing,
                returnToHandAtNextEndStep, recordGraveyardCount, orderedBottomViaRevealChoice);
    }

    /**
     * Offers the optional to-hand pick as a multi-card reveal choice even for a single card, with the
     * rest going to the bottom in an order the player chooses.
     */
    public LookAtTopCardsEffect withOrderedBottomViaRevealChoice() {
        return new LookAtTopCardsEffect(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount, grantHaste, returnToHandAtEndStep, cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp, selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost, selectedCardPredicate, effectIfSelectedCardMatches, gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, exileBeforeChoosing, returnToHandAtNextEndStep, recordGraveyardCount, true);
    }

    /** Exiles the entire top-card group before the battlefield card is chosen. */
    public LookAtTopCardsEffect withExileBeforeChoosing() {
        return new LookAtTopCardsEffect(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount, grantHaste, returnToHandAtEndStep, cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp, selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost, selectedCardPredicate, effectIfSelectedCardMatches, gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, true, returnToHandAtNextEndStep, recordGraveyardCount, orderedBottomViaRevealChoice);
    }

    /**
     * Returns the chosen permanent to its owner's hand at the beginning of the next end step (any
     * player's), as a one-shot delayed trigger, instead of granting it the recurring
     * controller-end-step ability of {@code returnToHandAtEndStep}.
     */
    public LookAtTopCardsEffect withReturnToHandAtNextEndStep() {
        return new LookAtTopCardsEffect(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount, grantHaste, false, cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp, selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost, selectedCardPredicate, effectIfSelectedCardMatches, gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard, exileBeforeChoosing, true, recordGraveyardCount, orderedBottomViaRevealChoice);
    }

        public LookAtTopCardsEffect(
        DynamicAmount lookCount,
        DynamicAmount chooseCount,
        CardPredicate choosePredicate,
        LookDestination restDestination,
        boolean reveal,
        LibrarySearchDestination chosenDestination,
        boolean optional,
        boolean gainLifeEqualToChosenCardManaValue,
        DynamicAmount chooseManaValueAtMost,
        CardEffect effectIfNoCardChosen,
        boolean recordChosenCount,
        int loseLifePerSelectedCard,
        boolean exactChooseCount,
        boolean grantHaste,
        boolean returnToHandAtEndStep,
        boolean cloakChosenPermanents,
        int payLifePerSelectedCard,
        LibrarySelectionFollowUp battlefieldSelectionFollowUp,
        boolean selectedCardMayGoToHandIfBattlefieldDeclined,
        EnterWithCountersEffect battlefieldEntryReplacement,
        DynamicAmount chooseTotalManaValueAtMost
) {
            this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost, effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount, grantHaste, returnToHandAtEndStep, cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp, selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, chooseTotalManaValueAtMost, null, null, false);
        }

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount, CardPredicate choosePredicate,
            LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount, int loseLifePerSelectedCard,
            boolean exactChooseCount, boolean grantHaste, boolean returnToHandAtEndStep,
            boolean cloakChosenPermanents, int payLifePerSelectedCard,
            LibrarySelectionFollowUp battlefieldSelectionFollowUp,
            boolean selectedCardMayGoToHandIfBattlefieldDeclined,
            EnterWithCountersEffect battlefieldEntryReplacement,
            DynamicAmount chooseTotalManaValueAtMost, CardPredicate selectedCardPredicate,
            CardEffect effectIfSelectedCardMatches) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount,
                grantHaste, returnToHandAtEndStep, cloakChosenPermanents, payLifePerSelectedCard,
                battlefieldSelectionFollowUp, selectedCardMayGoToHandIfBattlefieldDeclined,
                battlefieldEntryReplacement, chooseTotalManaValueAtMost, selectedCardPredicate,
                effectIfSelectedCardMatches, false);
    }

    public LookAtTopCardsEffect(DynamicAmount lookCount,
        DynamicAmount chooseCount,
        CardPredicate choosePredicate,
        LookDestination restDestination,
        boolean reveal,
        LibrarySearchDestination chosenDestination,
        boolean optional,
        boolean gainLifeEqualToChosenCardManaValue,
        DynamicAmount chooseManaValueAtMost,
        CardEffect effectIfNoCardChosen,
        boolean recordChosenCount,
        int loseLifePerSelectedCard,
        boolean exactChooseCount,
        boolean grantHaste,
        boolean returnToHandAtEndStep,
        boolean cloakChosenPermanents,
        int payLifePerSelectedCard,
        LibrarySelectionFollowUp battlefieldSelectionFollowUp,
        boolean selectedCardMayGoToHandIfBattlefieldDeclined,
        EnterWithCountersEffect battlefieldEntryReplacement) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination, optional,
                gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost, effectIfNoCardChosen,
                recordChosenCount, loseLifePerSelectedCard, exactChooseCount, grantHaste, returnToHandAtEndStep,
                cloakChosenPermanents, payLifePerSelectedCard, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, battlefieldEntryReplacement, null, null, null);
    }


    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount, CardPredicate choosePredicate,
            LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, boolean exactChooseCount, boolean grantHaste,
            boolean returnToHandAtEndStep, boolean cloakChosenPermanents,
            int payLifePerSelectedCard, LibrarySelectionFollowUp battlefieldSelectionFollowUp,
            boolean selectedCardMayGoToHandIfBattlefieldDeclined) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount,
                grantHaste, returnToHandAtEndStep, cloakChosenPermanents,
                payLifePerSelectedCard, battlefieldSelectionFollowUp,
                selectedCardMayGoToHandIfBattlefieldDeclined, null, null, null, null);
    }

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount, CardPredicate choosePredicate,
            LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, boolean exactChooseCount, boolean grantHaste,
            boolean returnToHandAtEndStep, boolean cloakChosenPermanents,
            int payLifePerSelectedCard, LibrarySelectionFollowUp battlefieldSelectionFollowUp,
            EnterWithCountersEffect battlefieldEntryReplacement) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount,
                grantHaste, returnToHandAtEndStep, cloakChosenPermanents,
                payLifePerSelectedCard, battlefieldSelectionFollowUp, false,
                battlefieldEntryReplacement, null, null, null);
    }

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount, CardPredicate choosePredicate,
            LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, boolean exactChooseCount, boolean grantHaste,
            boolean returnToHandAtEndStep, boolean cloakChosenPermanents,
            int payLifePerSelectedCard, LibrarySelectionFollowUp battlefieldSelectionFollowUp) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount,
                grantHaste, returnToHandAtEndStep, cloakChosenPermanents,
                payLifePerSelectedCard, battlefieldSelectionFollowUp, false);
    }

    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldElseToHandRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, DynamicAmount chooseManaValueAtMost) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, true, false, chooseManaValueAtMost,
                null, false, 0, false, false, false, false, 0, null, true);
    }

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            EnterWithCountersEffect battlefieldEntryReplacement) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                null, false, 0, false, false, false, false, 0, null,
                battlefieldEntryReplacement);
    }

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, int payLifePerSelectedCard) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard,
                false, false, false, false, payLifePerSelectedCard, null);
    }

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, int payLifePerSelectedCard,
            LibrarySelectionFollowUp battlefieldSelectionFollowUp) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard,
                false, false, false, false, payLifePerSelectedCard, battlefieldSelectionFollowUp);
    }

    public LookAtTopCardsEffect(
            DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, boolean exactChooseCount,
            boolean grantHaste, boolean returnToHandAtEndStep,
            boolean cloakChosenPermanents, int payLifePerSelectedCard) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard,
                exactChooseCount, grantHaste, returnToHandAtEndStep, cloakChosenPermanents,
                payLifePerSelectedCard, null);
    }

    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard,
                false, false, false, false, 0);
    }



    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, 0, false);
    }

    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, boolean exactChooseCount) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount,
                false, false, false, 0);
    }

    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen, boolean recordChosenCount,
            int loseLifePerSelectedCard, boolean exactChooseCount,
            boolean grantHaste, boolean returnToHandAtEndStep) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, recordChosenCount, loseLifePerSelectedCard, exactChooseCount,
                grantHaste, returnToHandAtEndStep, false, 0);
    }

    /** Canonical form without an effect for the no-card branch. */
    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost, null, false);
    }

    /** Canonical form without the selected-count flag. */
    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue, DynamicAmount chooseManaValueAtMost,
            CardEffect effectIfNoCardChosen) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal, chosenDestination,
                optional, gainLifeEqualToChosenCardManaValue, chooseManaValueAtMost,
                effectIfNoCardChosen, false);
    }

    /** Mandatory choose-to-hand shape (the original 5-field form). */
    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal,
                LibrarySearchDestination.HAND, false, false, null);
    }

    /** Canonical form without the optional chosen-card life-gain rider. */
    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal,
                chosenDestination, optional, false, null);
    }

    /** Canonical form without a mana-value cap. */
    public LookAtTopCardsEffect(DynamicAmount lookCount, DynamicAmount chooseCount,
            CardPredicate choosePredicate, LookDestination restDestination, boolean reveal,
            LibrarySearchDestination chosenDestination, boolean optional,
            boolean gainLifeEqualToChosenCardManaValue) {
        this(lookCount, chooseCount, choosePredicate, restDestination, reveal,
                chosenDestination, optional, gainLifeEqualToChosenCardManaValue, null);
    }

    /** One card to hand, the rest on the bottom of the library. */
    public static LookAtTopCardsEffect chooseOneToHandRestOnBottom(DynamicAmount lookCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY, false);
    }

    /**
     * Up to {@code chooseCount} cards to hand; the rest go on the bottom of the library in a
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

    /** Exile one looked-at card face up with permission to play it this turn; rest go to the bottom randomly. */
    public static LookAtTopCardsEffect chooseOneToExilePlayableRestOnBottomRandom(DynamicAmount lookCount) {
        return new LookAtTopCardsEffect(lookCount, new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.EXILE_PLAYABLE_REST_TO_BOTTOM_RANDOM, false);
    }

    /** Look at five cards, exile one face down, and offer an eligible instant for a free cast. */
    public static LookAtTopCardsEffect chooseOneToExileFaceDownRestToBottomRandomAndMayCast(
            int lookCount, int maxManaValue) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.EXILE_FACE_DOWN_AND_MAY_CAST_OR_PUT_INTO_HAND,
                false, false, new Fixed(maxManaValue));
    }

    /** Up to {@code chooseCount} cards to hand, the rest into the graveyard. */
    public static LookAtTopCardsEffect chooseNToHandRestToGraveyard(int lookCount, int chooseCount) {
        return chooseNToHandRestToGraveyard(lookCount, chooseCount, null, false);
    }

    /** Exactly {@code chooseCount} cards to hand; the rest into the graveyard. */
    public static LookAtTopCardsEffect chooseExactlyNToHandRestToGraveyard(
            int lookCount, int chooseCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(chooseCount), null,
                LookDestination.GRAVEYARD, false, LibrarySearchDestination.HAND, false,
                false, null, null, false, 0, true);
    }

    public static LookAtTopCardsEffect mayChooseAnyNumberToHandRestToGraveyardLoseLife(
            int lookCount, int lifeLossPerSelectedCard) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(lookCount), null,
                LookDestination.GRAVEYARD, false, LibrarySearchDestination.HAND, true,
                false, null, null, false, lifeLossPerSelectedCard, false);
    }

    /** You may put any number into your hand by paying life for each; the rest go to the graveyard. */
    public static LookAtTopCardsEffect mayChooseAnyNumberToHandRestToGraveyardPayLife(
            int lookCount, int lifePerSelectedCard) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(lookCount), null,
                LookDestination.GRAVEYARD, false, LibrarySearchDestination.HAND, true,
                false, null, null, false, 0, false, false, false, false,
                lifePerSelectedCard);
    }

    /** Look at the top cards, put one into hand, the rest into the graveyard, and gain life equal
     * to the chosen card's mana value (Reviving Vapors). */
    public static LookAtTopCardsEffect chooseOneToHandRestToGraveyardGainLifeEqualToManaValue(int lookCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.GRAVEYARD, true, LibrarySearchDestination.HAND, false, true);
    }

    /** Reveal the top cards, put exactly one into hand, the rest into the graveyard, and apply a
     * follow-up if the chosen card matches the supplied predicate. */
    public static LookAtTopCardsEffect chooseExactlyOneToHandRestToGraveyardWithSelectedCardFollowUp(
            int lookCount, CardPredicate selectedCardPredicate, CardEffect effectIfSelectedCardMatches) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.GRAVEYARD, true, LibrarySearchDestination.HAND, false, false, null,
                null, false, 0, true, false, false, false, 0, null, false, null, null,
                selectedCardPredicate, effectIfSelectedCardMatches);
    }

    /** Reveal the top cards, put one into hand, the rest into the graveyard, and gain life equal
     * to the greatest power among creature cards put into the graveyard (Discerning Taste). */
    public static LookAtTopCardsEffect chooseOneToHandRestToGraveyardGainLifeEqualToGreatestPower(
            int lookCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), null,
                LookDestination.GRAVEYARD, false, LibrarySearchDestination.HAND, false, false,
                null, null, false, 0, true, false, false, false, 0, null, false, null, null,
                null, null, true);
    }

    /** Up to {@code chooseCount} matching cards to hand (optionally revealed), the rest into the graveyard. */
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
     * You may reveal one matching card and put it into your hand; the rest go on the bottom of the
     * library in any order, offered as a reveal choice (Oath of Nissa).
     */
    public static LookAtTopCardsEffect mayRevealOneToHandRestOnBottomInAnyOrder(
            int lookCount, CardPredicate choosePredicate) {
        return mayRevealUpToToHandRestOnBottom(lookCount, choosePredicate, 1).withOrderedBottomViaRevealChoice();
    }

    /** You may reveal one matching card into your hand; if none is taken, resolve a follow-up effect. */
    public static LookAtTopCardsEffect mayRevealOneToHandRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, CardEffect effectIfNoCardChosen) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.HAND, true,
                false, null, effectIfNoCardChosen);
    }

    /** You may reveal one matching card into your hand; a selected matching card gets a follow-up effect. */
    public static LookAtTopCardsEffect mayRevealOneToHandRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate,
            CardPredicate selectedCardPredicate, CardEffect effectIfSelectedCardMatches) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.HAND, true,
                false, null, null, false, 0, false, false, false, false, 0, null, false, null, null, selectedCardPredicate, effectIfSelectedCardMatches);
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

    /** You may put one matching card onto the battlefield; exile the rest, optionally granting haste and returning it at the next end step. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldRestToExile(
            DynamicAmount lookCount, CardPredicate choosePredicate,
            boolean grantHaste, boolean returnToHandAtNextEndStep) {
        LookAtTopCardsEffect effect = new LookAtTopCardsEffect(lookCount, new Fixed(1), choosePredicate,
                LookDestination.EXILE, true, LibrarySearchDestination.BATTLEFIELD, true,
                false, null, null, false, 0, false, grantHaste, false);
        return returnToHandAtNextEndStep ? effect.withReturnToHandAtNextEndStep() : effect;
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
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.BATTLEFIELD, true,
                false, null, null, false, 0, false, false, false, false, 0, followUp);
    }

    /** You may put one matching card within a dynamic mana-value cap onto the battlefield. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, DynamicAmount chooseManaValueAtMost) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, true, false, chooseManaValueAtMost);
    }

    /** You may put one matching card within a mana-value cap onto the battlefield with a replacement. */
    public static LookAtTopCardsEffect mayPutMatchingOntoBattlefieldRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, DynamicAmount chooseManaValueAtMost,
            EnterWithCountersEffect battlefieldEntryReplacement) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(1), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, true, false, chooseManaValueAtMost,
                battlefieldEntryReplacement);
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
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, true, false, null, null,
                false, 0, 0, followUp);
    }

    /** Put any number of matching cards onto the battlefield and the rest into your hand. */
    public static LookAtTopCardsEffect putAnyNumberMatchingOntoBattlefieldRestToHand(
            int lookCount, CardPredicate choosePredicate) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(lookCount), choosePredicate,
                LookDestination.HAND, false, LibrarySearchDestination.BATTLEFIELD, true,
                false, null, null, false, 0, 0, null);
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
        return new LookAtTopCardsEffect(new Fixed(5), new Fixed(2), null,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, false, false, null, null,
                false, 0, true, false, false, true, 0);
    }

    /** You may put up to {@code maxCount} matching cards onto the battlefield tapped; the rest go
     * to the bottom randomly, optionally recording the selected count for a following effect. */
    public static LookAtTopCardsEffect mayPutUpToMatchingOntoBattlefieldTappedRestOnBottomRandom(
            int lookCount, CardPredicate choosePredicate, int maxCount, boolean recordChosenCount) {
        return new LookAtTopCardsEffect(new Fixed(lookCount), new Fixed(maxCount), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD_TAPPED, true, false, null, null,
                recordChosenCount);
    }

    /** You may put up to {@code maxCount} matching cards onto the battlefield within a total mana-value cap. */
    public static LookAtTopCardsEffect mayPutUpToMatchingOntoBattlefieldRestOnBottomRandomWithinTotalManaValue(
            int lookCount, CardPredicate choosePredicate, int maxCount, int maxTotalManaValue) {
        return new LookAtTopCardsEffect(
                new Fixed(lookCount), new Fixed(maxCount), choosePredicate,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, true, false, null,
                null, false, 0, false, false, false, false, 0, null, false,
                null, new Fixed(maxTotalManaValue), null, null);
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
}
