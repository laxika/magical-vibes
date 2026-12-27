package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * "You may play that card [this turn | until the end of your next turn | until your next end step | until your next turn
 * | for as long as it remains exiled | for as long as you control this creature]": each card {@link #cards()} names that is in exile gets a play permission for the
 * effect's controller lasting {@link #duration()}; a card the subject finds in another zone gets none, and every
 * permission ends as the card leaves exile (CR 400.7). It follows the step that exiled the cards, over
 * {@code Subjects.cardsThisWay(StepKind.EXILE)} ("exile target card from your graveyard. You may play it this turn") or
 * {@code cardsThisWay(StepKind.COUNTER_SPELL)} (Spelljack's "exile it instead … You may play it without paying its mana
 * cost for as long as it remains exiled").
 *
 * <p>{@link Duration#WHILE_SOURCE_CONTROLLED} ("for as long as you control Victor Mancha") is granted only while the
 * effect's controller controls the source permanent as the effect applies; it ends when they stop.
 * {@link Duration#WHILE_SOURCE_REMAINS} ("for as long as this Saga remains on the battlefield", The Day of the Doctor)
 * is granted only while the source permanent is on the battlefield, whoever controls it, and ends as it leaves; a
 * source that already left grants nothing (CR 611.2b).
 *
 * @param cards                  the cards that may be played
 * @param duration               how long the permission lasts
 * @param freeCast               the cards are played without paying their mana costs
 * @param anyManaType            mana of any type can be spent to cast a card this way (marked on a land card too: it
 *                               may have a spell to cast, an Adventure)
 * @param exileInsteadOfGraveyard "if that spell would be put into a graveyard, exile it instead"
 * @param playCondition          "during any turn you attacked with a Wolf or Werewolf, you may cast that card" (Rahilda),
 *                               "you may play cards exiled with this enchantment as long as you attacked this turn"
 *                               (Pick Up the Pace): the permission is usable only while it holds, judged as the card is
 *                               played; {@code null} for always
 * @param ownerPlays             "its owner may play it" (Suspend Aggression, Release to the Wind): each card's owner holds
 *                               its permission instead of the effect's controller, "their next turn" being the owner's
 * @param laterExiles            "until end of turn, you may play cards [you own] exiled with this": the permission also
 *                               covers the cards {@link #cards()} names that are exiled with the source later this turn,
 *                               as it changes only the rules of the game (CR 611.2c); only over
 *                               {@code Subjects.exiledWithSource(...)} and for this turn
 * @param asThoughAnyColor       with {@code anyManaType}, "you may spend mana as though it were mana of any color to
 *                               cast that spell": a {C} symbol is still paid only with colorless mana (CR 107.4c)
 * @param ownersOnYourClock      with {@code ownerPlays}, "until your next end step, each player may play the card they
 *                               exiled this way" (Rocco, Memory Vessel): each card's owner holds its permission while
 *                               the duration still counts the effect controller's turns and end steps
 * @param castOnly               "you may cast that card": a land card gets no permission (Hurl Through Hell's ruling),
 *                               except one with an Adventure, whose permission casts only that Adventure (CR 305.9)
 * @param warped                 the cards were exiled by warp's delayed triggered ability ({@link #afterWarp}): each
 *                               is a warped card for as long as it stays in that exile (CR 702.185a)
 * @param playLimit              "you may play one of those cards": the cards' permissions share that many plays in all,
 *                               a play through another permission using none of them; {@code 0} for no limit
 * @param graveyardToo           "mill a card. You may play that card this turn", or with {@code castOnly} "until end of
 *                               turn, you may cast a spell from among those cards" of milled cards: a card the subject
 *                               finds in a graveyard may be played or cast from there this turn too (CR 701.17c), a
 *                               cast sharing {@code playLimit} with those in exile
 * @param spellFilter            with {@code castOnly}, "you may cast it if it's a creature spell": the spells the
 *                               permission allows, whichever face of the card is cast; {@code null} for any
 */
public record AllowPlayCardsFromExileEffect(CardSubject cards, Duration duration, boolean freeCast,
                                            boolean anyManaType, boolean exileInsteadOfGraveyard,
                                            Condition playCondition, boolean ownerPlays, boolean laterExiles,
                                            boolean asThoughAnyColor, boolean ownersOnYourClock,
                                            boolean castOnly, boolean warped, int playLimit,
                                            boolean graveyardToo, CardPredicate spellFilter)
        implements CardEffect {

    public AllowPlayCardsFromExileEffect {
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(duration, "duration");
        if (cards.declaresTarget()) {
            throw new IllegalArgumentException("The permission names the cards an earlier step moved: " + cards);
        }
        if (ownerPlays && sourceBound(duration)) {
            throw new IllegalArgumentException("A permission held while the source remains is yours");
        }
        if (laterExiles && (!(cards instanceof CardSubject.ExiledWithSource)
                || !Duration.UNTIL_END_OF_TURN.equals(duration) || ownerPlays || exileInsteadOfGraveyard)) {
            throw new IllegalArgumentException("Only a this-turn permission over the cards exiled with the source, "
                    + "held by you, covers the cards exiled with it later: " + cards);
        }
        if (ownersOnYourClock && !ownerPlays) {
            throw new IllegalArgumentException("Only a permission its owners hold can last on your clock");
        }
        if (playLimit < 0) {
            throw new IllegalArgumentException("A play limit is not negative: " + playLimit);
        }
        if (playLimit > 0 && (laterExiles || sourceBound(duration))) {
            throw new IllegalArgumentException("A shared play limit covers the cards found as the effect applies");
        }
        if (graveyardToo && (!Duration.UNTIL_END_OF_TURN.equals(duration) || playLimit > (castOnly ? 1 : 0)
                || ownerPlays || freeCast || anyManaType || exileInsteadOfGraveyard || playCondition != null)) {
            throw new IllegalArgumentException("Only a plain this-turn permission of yours, to cast one spell or every "
                    + "spell or to play every card, reaches a graveyard");
        }
        if (spellFilter != null && (!castOnly || graveyardToo || laterExiles)) {
            throw new IllegalArgumentException("Only a permission to cast cards in exile names the spells it allows");
        }
    }

    public AllowPlayCardsFromExileEffect(CardSubject cards, Duration duration, boolean freeCast,
                                         boolean anyManaType, boolean exileInsteadOfGraveyard,
                                         Condition playCondition, boolean ownerPlays, boolean laterExiles,
                                         boolean asThoughAnyColor, boolean ownersOnYourClock,
                                         boolean castOnly, boolean warped) {
        this(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard, playCondition, ownerPlays, laterExiles,
                asThoughAnyColor, ownersOnYourClock, castOnly, warped, 0, false, null);
    }

    public AllowPlayCardsFromExileEffect(CardSubject cards, Duration duration, boolean freeCast, boolean anyManaType,
                                         boolean exileInsteadOfGraveyard) {
        this(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard, null, false, false, false, false, false,
                false);
    }

    public AllowPlayCardsFromExileEffect(CardSubject cards, Duration duration, boolean freeCast,
                                         boolean anyManaType, boolean exileInsteadOfGraveyard,
                                         Condition playCondition, boolean ownerPlays, boolean laterExiles,
                                         boolean asThoughAnyColor, boolean ownersOnYourClock, boolean castOnly) {
        this(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard, playCondition, ownerPlays, laterExiles,
                asThoughAnyColor, ownersOnYourClock, castOnly, false);
    }

    /**
     * Warp's "its owner may cast this card after the current turn has ended for as long as it remains exiled"
     * (CR 702.185a), after the exile of warp's delayed triggered ability: each card is a warped card while it stays in
     * that exile.
     */
    public static AllowPlayCardsFromExileEffect afterWarp(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.AFTER_THIS_TURN, false, false, false, null, true,
                false, false, false, true, true);
    }

    /** "You may play that card for as long as it remains exiled." */
    public static AllowPlayCardsFromExileEffect whileExiled(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.PERMANENT, false, false, false);
    }

    /** "You may play / cast that card this turn." */
    public static AllowPlayCardsFromExileEffect thisTurn(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.UNTIL_END_OF_TURN, false, false, false);
    }

    /** "Until the end of your next turn, you may play that card." */
    public static AllowPlayCardsFromExileEffect untilEndOfYourNextTurn(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.UNTIL_END_OF_YOUR_NEXT_TURN, false, false, false);
    }

    /** "Until your next end step, you may play that card." */
    public static AllowPlayCardsFromExileEffect untilYourNextEndStep(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.UNTIL_YOUR_NEXT_END_STEP, false, false, false);
    }

    /** "Until your next turn, you may play that card." */
    public static AllowPlayCardsFromExileEffect untilYourNextTurn(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.UNTIL_YOUR_NEXT_TURN, false, false, false);
    }

    /** "You may play it for as long as you control this creature." */
    public static AllowPlayCardsFromExileEffect whileYouControlSource(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.WHILE_SOURCE_CONTROLLED, false, false, false);
    }

    /** "You may play that card for as long as this Saga remains on the battlefield." */
    public static AllowPlayCardsFromExileEffect whileSourceRemains(CardSubject cards) {
        return new AllowPlayCardsFromExileEffect(cards, Duration.WHILE_SOURCE_REMAINS, false, false, false);
    }

    /**
     * Whether the permission lasts only while the source permanent stays on the battlefield
     * ({@link Duration#WHILE_SOURCE_CONTROLLED}, {@link Duration#WHILE_SOURCE_REMAINS}), so it is linked to that source.
     */
    public static boolean sourceBound(Duration duration) {
        return Duration.WHILE_SOURCE_CONTROLLED.equals(duration) || Duration.WHILE_SOURCE_REMAINS.equals(duration);
    }

    /** "… without paying its mana cost." */
    public AllowPlayCardsFromExileEffect withoutPayingManaCost() {
        return new AllowPlayCardsFromExileEffect(cards, duration, true, anyManaType, exileInsteadOfGraveyard,
                playCondition, ownerPlays, laterExiles, asThoughAnyColor, ownersOnYourClock, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /** "… and mana of any type can be spent to cast that spell." */
    public AllowPlayCardsFromExileEffect withAnyManaType() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, true, exileInsteadOfGraveyard,
                playCondition, ownerPlays, laterExiles, false, ownersOnYourClock, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /** "… and you may spend mana as though it were mana of any color to cast that spell" (not {C}, CR 107.4c). */
    public AllowPlayCardsFromExileEffect withManaAsThoughAnyColor() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, true, exileInsteadOfGraveyard,
                playCondition, ownerPlays, laterExiles, true, ownersOnYourClock, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /** How mana may be spent to cast a card this way. */
    public AnyManaSpending manaSpending() {
        return AnyManaSpending.of(anyManaType, asThoughAnyColor);
    }

    /** "If that spell would be put into a graveyard, exile it instead." */
    public AllowPlayCardsFromExileEffect exilingInsteadOfGraveyard() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, true, playCondition,
                ownerPlays, laterExiles, asThoughAnyColor, ownersOnYourClock, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /** "During any turn [condition], you may cast that card", "… as long as [condition]". */
    public AllowPlayCardsFromExileEffect playableOnlyIf(Condition condition) {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                Objects.requireNonNull(condition, "condition"), ownerPlays, laterExiles, asThoughAnyColor,
                ownersOnYourClock, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /** "Its owner may play it": each card's owner, not you, may play it. */
    public AllowPlayCardsFromExileEffect playableByOwner() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                playCondition, true, laterExiles, asThoughAnyColor, false, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /**
     * "Until your next end step, each player may play the card they exiled this way": each card's owner, not you, may
     * play it, while the duration's "your" stays yours.
     */
    public AllowPlayCardsFromExileEffect playableByEachOwnerOnYourClock() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                playCondition, true, laterExiles, asThoughAnyColor, true, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /** "You may cast that card": a land card gets no permission, save to cast a land card's Adventure. */
    public AllowPlayCardsFromExileEffect mayOnlyCast() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                playCondition, ownerPlays, laterExiles, asThoughAnyColor, ownersOnYourClock, true, warped, playLimit,
                graveyardToo, spellFilter);
    }

    /** "You may cast it if it's a creature spell" (Vivien, Champion of the Wilds): only as a spell {@code filter} matches. */
    public AllowPlayCardsFromExileEffect mayOnlyCast(CardPredicate filter) {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                playCondition, ownerPlays, laterExiles, asThoughAnyColor, ownersOnYourClock, true, warped, playLimit,
                graveyardToo, Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "Until end of turn, you may play cards exiled with this": also the cards exiled with the source later this turn
     * (CR 611.2c).
     */
    public AllowPlayCardsFromExileEffect alsoCardsExiledLaterThisTurn() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                playCondition, ownerPlays, true, asThoughAnyColor, ownersOnYourClock, castOnly, warped, playLimit,
                graveyardToo, spellFilter);
    }
    /**
     * "You may play one of those cards", "up to two of them": the cards' permissions share {@code limit} plays in all;
     * playing one through another permission uses none of them.
     */
    public AllowPlayCardsFromExileEffect withPlayLimit(int limit) {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                playCondition, ownerPlays, laterExiles, asThoughAnyColor, ownersOnYourClock, castOnly, warped, limit,
                graveyardToo, spellFilter);
    }

    /**
     * "You may play that card this turn", "until end of turn, you may cast a spell from among those cards" of milled
     * cards: a card the subject finds in a graveyard may be played or cast from there this turn too (CR 701.17c), a cast
     * permission sharing the play limit with the cards in exile.
     */
    public AllowPlayCardsFromExileEffect alsoFromGraveyard() {
        return new AllowPlayCardsFromExileEffect(cards, duration, freeCast, anyManaType, exileInsteadOfGraveyard,
                playCondition, ownerPlays, laterExiles, asThoughAnyColor, ownersOnYourClock, castOnly, warped, playLimit,
                true, spellFilter);
    }
}
