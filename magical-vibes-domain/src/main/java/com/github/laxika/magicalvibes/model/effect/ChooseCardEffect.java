package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;
import java.util.Objects;

/**
 * "Choose an instant or sorcery card exiled this way", "a creature card from among them", "one of them": the
 * controller chooses among the cards {@code cards} names as the effect resolves (CR 608.2d). No card moves. The step
 * resolves itself again with each answer and records what was chosen as {@code StepKind.CHOOSE}, so what is done with
 * "it" or "those cards" is a later step over {@code Subjects.cardsThisWay(StepKind.CHOOSE)}, for all of them at once;
 * with no card named it records nothing. "You may ... one of them" is {@link #upTo} one, or this inside a
 * {@code MayEffect}, with what is done with the card.
 *
 * <p>"Return up to X cards from among cards exiled with this", "any number of creature cards milled this way" is
 * {@link #upTo}, "return two cards exiled with this" {@link #exactly}; "return a creature card and a land card" is
 * {@link #oneOfEach}, "for each permanent type, return up to one card of that type" {@link #upToOneOfEach}: one
 * choice after another, a card chosen once no longer offered where one has to be chosen (choosing it again where none
 * has to be is choosing none), or at all where the cards leave those chosen among ({@link #offeringEachOnce}: "for each
 * card type, you may put a card of that type from among the revealed cards into your hand"). Where the chosen cards are
 * the ones kept and one card may stand for each of its qualities ("chooses one card of each color from it, then
 * discards all other nonland cards"), {@link #offeringChosenAgain} offers a chosen card again for the next quality
 * where one has to be chosen.
 *
 * <p>"Its controller may put a creature card from their hand ..." names who chooses ({@link #by}); "choose a creature
 * card at random", "a random instant card" is nobody's choice ({@link #atRandom}): nothing is asked or shown.
 *
 * <p>"Each player discards any number of cards", "each player returns up to three cards from their graveyard to their
 * hand", "each player exiles a card from their graveyard" is {@link #eachChooses}: each player {@code chooser} names,
 * in APNAP order (CR 101.4), makes this choice among their own cards of {@code cards}, knowing the earlier choices of cards in a public zone (CR 101.4b; a hand's stay hidden, CR 101.4a),
 * and what all of them chose is the one CHOOSE step, so the following step acts on all of it at once. "Starting with the
 * next opponent in turn order, each opponent chooses a different nonland card from among them", "each opponent
 * chooses a creature card in your graveyard that hasn't been chosen" is {@link #eachChoosesADifferentOne}: each chooses
 * among all of {@code cards}, a card an earlier chooser chose no longer offered, and {@link #startingWith} gives the
 * first chooser.
 *
 * <p>The player choosing sees the cards offered, so {@code cards} names only cards that player may look at. Of a hand
 * ({@code Subjects.cardsInHands}) only their own cards are offered, the prompt is theirs alone and no line names the
 * card (CR 402.3); a library's are only chosen at random.
 *
 * @param cards       among which cards
 * @param label       what the prompt calls them ("an instant or sorcery card exiled this way")
 * @param alwaysAsked whether the choice is announced when nothing is left to choose, as a card that says "choose"
 *                    has it; otherwise a lone card is taken unasked ("put a creature card from among them onto the
 *                    battlefield")
 * @param count       how many are chosen, as many as there are if fewer
 * @param upTo        whether fewer, or none, may be chosen
 * @param each        the qualities one card is chosen for each of, in this order; empty for none
 * @param chooser     who chooses; {@code null} for nobody, where the cards are chosen at random
 * @param offeredOnce whether a card chosen for one quality isn't offered for the next also where none has to be
 * @param fromEach    "choose three cards in each graveyard", "exile a card from each graveyard": {@code count} cards
 *                    are chosen from each owner's cards on their own, one owner after another in turn order
 * @param choosers    how each player {@code chooser} names makes this choice ({@link #eachChooses},
 *                    {@link #eachChoosesADifferentOne}); {@code null} for one player choosing
 * @param maxTotalPower "any number of other creature cards with total power X or less from your graveyard": the most
 *                    the chosen cards' powers, as they are in the graveyard, may add up to, worked out as the step
 *                    resolves ({@link #withTotalPowerAtMost}); {@code null} for no cap. Only of one player's single
 *                    choice among graveyard cards
 * @param revealed    "you may reveal a creature card from among them": the chosen cards, in a library or a hand only
 *                    their chooser saw, are revealed to every player (CR 701.20a) as they are chosen, and the step
 *                    also records them as {@code StepKind.REVEAL} ({@link #revealing}). Only of one player's choice
 * @param minCardTypes "any number of cards from your graveyard with four or more card types among them": the fewest
 *                    card types the chosen cards, as a whole, must have among them, a card of several types counting
 *                    each of them ({@link #withCardTypesAmongThemAtLeast}); 0 for none. Choosing none is still a
 *                    choice of none. Only of one player's single choice of up to a number of cards
 * @param offeredAgain whether a card chosen for one quality is offered again for the next where one has to be chosen
 *                    ({@link #offeringChosenAgain})
 * @param differentNames "exactly two cards you own with different names": the chosen cards have different names, an
 *                    answer naming one twice asked again; a choice of exactly a number of them with fewer names among
 *                    all the cards offered chooses none ({@link #withDifferentNames}). Only of one player's single
 *                    choice
 * @param secret      "secretly choose a card in your graveyard": no line names the chosen cards, even of a public zone;
 *                    the log says only that the chooser secretly chose ({@link #secretly}). Only of one player's
 *                    choice that reveals nothing
 */
public record ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                               boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                               boolean fromEach, Choosers choosers, DynamicAmount maxTotalPower, boolean revealed,
                               int minCardTypes, boolean offeredAgain, boolean differentNames, boolean secret)
        implements CardEffect {

    /**
     * How each of several players makes this choice, each knowing the earlier choices of cards in a public zone
     * (CR 101.4b).
     *
     * @param amongAll whether each chooses among all the cards, one an earlier chooser chose no longer offered
     *                 ({@link #eachChoosesADifferentOne}), rather than among their own ({@link #eachChooses})
     * @param first    who chooses first; the others follow in turn order
     */
    public record Choosers(boolean amongAll, ChoosePermanentsEffect.FirstChooser first) {

        public Choosers {
            Objects.requireNonNull(first, "first");
        }
    }

    /**
     * One of the qualities a card is chosen for: "a creature card", "a land card". A quality the card names from the
     * game as the step resolves, "for each card type among noncreature spells you've cast this turn", "for each of
     * those colors" (the colors among permanents you control), is each one it may be with the condition that makes it
     * one ({@link #when(Condition)}): offered only while that holds as the step resolves.
     *
     * @param filter the cards that are of this quality
     * @param label  what the prompt calls them
     * @param when   whether this quality is one of those chosen for, judged as the step resolves; {@code null} for
     *               always
     */
    public record Each(CardPredicate filter, String label, Condition when) {

        public Each {
            Objects.requireNonNull(filter, "filter");
            Objects.requireNonNull(label, "label");
        }

        /** A quality always chosen for. */
        public Each(CardPredicate filter, String label) {
            this(filter, label, null);
        }

        /** This quality, chosen for only while {@code condition} holds as the step resolves. */
        public Each when(Condition condition) {
            return new Each(filter, label, Objects.requireNonNull(condition, "condition"));
        }
    }

    public ChooseCardEffect {
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(count, "count");
        each = List.copyOf(each);
        if (cards instanceof CardSubject.TargetCard || cards instanceof CardSubject.TargetExiledCard) {
            throw new IllegalArgumentException("A resolution-time choice targets no card: " + cards);
        }
        if (chooser != null && chooser.declaresTarget()) {
            throw new IllegalArgumentException("Who chooses is no target of this step: " + chooser);
        }
        if ((cards instanceof CardSubject.InLibrary || cards instanceof CardSubject.TopmostInLibrary) && chooser != null) {
            throw new IllegalArgumentException("Nobody is shown a library to choose from (CR 400.2): " + cards);
        }
        if (chooser == null && !each.isEmpty()) {
            throw new IllegalArgumentException("One card for each quality is a player's choice");
        }
        if (offeredOnce && each.isEmpty()) {
            throw new IllegalArgumentException("Only a choice for each of several qualities offers a card again");
        }
        if (fromEach && (chooser == null || !each.isEmpty() || choosers != null)) {
            throw new IllegalArgumentException("A choice from each owner's cards is one player's, of one quality");
        }
        if (choosers != null && chooser == null) {
            throw new IllegalArgumentException("Each player's choice among their own cards is no random one");
        }
        if (choosers != null && choosers.amongAll() && cards.inHiddenZone()) {
            throw new IllegalArgumentException("Players choose among each other's cards only in a zone all may see: "
                    + cards);
        }
        if (maxTotalPower != null && (chooser == null || !each.isEmpty() || fromEach || choosers != null)) {
            throw new IllegalArgumentException("A total power cap is of one player's single choice");
        }
        if (revealed && (chooser == null || choosers != null || !cards.inHiddenZone())) {
            throw new IllegalArgumentException("A reveal is of one player's choice among cards only they saw: "
                    + cards);
        }
        if (minCardTypes < 0) {
            throw new IllegalArgumentException("The fewest card types among the chosen cards cannot be negative: "
                    + minCardTypes);
        }
        if (minCardTypes > 0 && (chooser == null || !upTo || !each.isEmpty() || fromEach || choosers != null)) {
            throw new IllegalArgumentException("A card types among them minimum is of one player's single choice of "
                    + "up to a number of cards");
        }
        if (offeredAgain && (each.isEmpty() || upTo || offeredOnce)) {
            throw new IllegalArgumentException("Only a required choice for each of several qualities offers a chosen "
                    + "card again");
        }
        if (differentNames && (chooser == null || !each.isEmpty() || fromEach || choosers != null)) {
            throw new IllegalArgumentException("Cards with different names are one player's single choice");
        }
        if (secret && (chooser == null || choosers != null || revealed)) {
            throw new IllegalArgumentException("A secret choice is one player's, revealing nothing");
        }
    }

    /** A choice whose chosen cards the log names where they are public. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                            boolean fromEach, Choosers choosers, DynamicAmount maxTotalPower, boolean revealed,
                            int minCardTypes, boolean offeredAgain, boolean differentNames) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach, choosers, maxTotalPower,
                revealed, minCardTypes, offeredAgain, differentNames, false);
    }

    /**
     * "Secretly choose a card in your graveyard": this choice, which card was chosen kept out of the log even where
     * every player sees the cards chosen among; the following steps over {@code cardsThisWay(CHOOSE)} keep it out too
     * where they can ({@code ConjureCardsEffect.secretDuplicateOf}).
     */
    public ChooseCardEffect secretly() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, maxTotalPower, revealed, minCardTypes, offeredAgain, differentNames, true);
    }

    /** A choice the chosen cards' names don't restrict. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                            boolean fromEach, Choosers choosers, DynamicAmount maxTotalPower, boolean revealed,
                            int minCardTypes, boolean offeredAgain) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach, choosers, maxTotalPower,
                revealed, minCardTypes, offeredAgain, false);
    }

    /**
     * "Reveal exactly two cards you own with different names": this choice, the chosen cards' names all different (an
     * answer naming one twice is asked again); where exactly a number of cards are chosen and fewer names are among all
     * the cards offered, that many can't be chosen, so none is.
     */
    public ChooseCardEffect withDifferentNames() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, maxTotalPower, revealed, minCardTypes, offeredAgain, true, secret);
    }

    /** A choice not offering a chosen card again where one has to be chosen. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                            boolean fromEach, Choosers choosers, DynamicAmount maxTotalPower, boolean revealed,
                            int minCardTypes) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach, choosers, maxTotalPower,
                revealed, minCardTypes, false);
    }

    /** A choice with no card types among them minimum. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                            boolean fromEach, Choosers choosers, DynamicAmount maxTotalPower, boolean revealed) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach, choosers, maxTotalPower,
                revealed, 0);
    }

    /** A choice that reveals nothing. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                            boolean fromEach, Choosers choosers, DynamicAmount maxTotalPower) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach, choosers, maxTotalPower,
                false);
    }

    /** A choice with no total power cap. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                            boolean fromEach, Choosers choosers) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach, choosers, null);
    }

    /**
     * "Any number of other creature cards with total power X or less": this choice, the chosen cards' powers adding up
     * to no more than {@code max}, worked out as the step resolves (a power read from the graveyard, as the cards are
     * there).
     */
    public ChooseCardEffect withTotalPowerAtMost(DynamicAmount max) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, Objects.requireNonNull(max, "max"), revealed, minCardTypes, offeredAgain, differentNames,
                secret);
    }

    /**
     * "Exile any number of cards from your graveyard with four or more card types among them": this choice, a
     * nonempty answer held to having at least {@code min} card types among the chosen cards (an answer with fewer is
     * asked again); with fewer among all the cards offered, nothing but none can be chosen, so nothing is asked.
     */
    public ChooseCardEffect withCardTypesAmongThemAtLeast(int min) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, maxTotalPower, revealed, min, offeredAgain, differentNames, secret);
    }

    /** One player's choice, or one from each owner's cards ({@link #fromEachOwner}). */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                            boolean fromEach) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach, null);
    }

    /** A choice among all the cards {@code cards} names, whoever owns them. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, false);
    }

    /**
     * "Choose three cards in each graveyard", "you may exile a creature card from each graveyard": this choice made
     * for each owner's cards on their own.
     */
    public ChooseCardEffect fromEachOwner() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, true);
    }

    /**
     * "Each player discards any number of cards", "each player may return a blue card from their graveyard to their
     * hand": this choice made by each player {@code players} names among their own cards of {@code cards}, in APNAP
     * order (CR 101.4), all of them recorded as one CHOOSE step.
     */
    public ChooseCardEffect eachChooses(PlayerSubject players) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each,
                Objects.requireNonNull(players, "players"), offeredOnce, false,
                new Choosers(false, ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER));
    }

    /**
     * "Each opponent chooses a different nonland card from among them", "each opponent chooses a creature card in your
     * graveyard that hasn't been chosen": this choice made by each player {@code players} names among all of
     * {@code cards}, in APNAP order (CR 101.4), a card an earlier chooser chose no longer offered; all of them recorded
     * as one CHOOSE step. With fewer cards than choosers, the later ones choose none.
     */
    public ChooseCardEffect eachChoosesADifferentOne(PlayerSubject players) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each,
                Objects.requireNonNull(players, "players"), offeredOnce, false,
                new Choosers(true, ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER));
    }

    /** The same choice by each player, the first being {@code first} ("starting with the next opponent in turn order"). */
    public ChooseCardEffect startingWith(ChoosePermanentsEffect.FirstChooser first) {
        if (choosers == null) {
            throw new IllegalStateException("Only a choice each player makes has an order of choosers: " + this);
        }
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                new Choosers(choosers.amongAll(), first));
    }

    /** Whether each player {@code chooser} names chooses among their own cards ({@link #eachChooses}). */
    public boolean eachOwner() {
        return choosers != null && !choosers.amongAll();
    }

    /** A choice offering a card again for another quality where none has to be chosen. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each, PlayerSubject chooser) {
        this(cards, label, alwaysAsked, count, upTo, each, chooser, false);
    }

    /**
     * "Chooses one card of each color from it, then discards all other nonland cards": this required choice for each
     * quality, a card chosen for one offered again for the next, so one card of several qualities may stand for each
     * of them (as one permanent of several types may in Cataclysm's choice).
     */
    public ChooseCardEffect offeringChosenAgain() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, maxTotalPower, revealed, minCardTypes, true, differentNames, secret);
    }

    /** This choice, not offering a card again once it is chosen for one of the qualities. */
    public ChooseCardEffect offeringEachOnce() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, true, fromEach, choosers,
                maxTotalPower, revealed, minCardTypes);
    }

    /** The controller's choice. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each) {
        this(cards, label, alwaysAsked, count, upTo, each, Subjects.you());
    }

    /** "Choose a creature card at random from target opponent's graveyard", "a random instant card". */
    public static ChooseCardEffect atRandom(CardSubject cards, String label) {
        return new ChooseCardEffect(cards, label, false, new Fixed(1), false, List.of(), null);
    }

    /** "Its controller may put ... from their hand": this choice made by the player {@code player} names. */
    public ChooseCardEffect by(PlayerSubject player) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, player, offeredOnce, fromEach,
                choosers, maxTotalPower, revealed, minCardTypes, offeredAgain, differentNames, secret);
    }

    /**
     * "You may reveal a creature card from among them", "reveal a card from among them": this choice, the chosen
     * cards revealed to every player as they are chosen.
     */
    public ChooseCardEffect revealing() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, maxTotalPower, true, minCardTypes, offeredAgain, differentNames, secret);
    }

    /** The player whose cards are chosen among, where that is a target. */
    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }

    /** "Choose [label]": announced also when only one card qualifies. */
    public static ChooseCardEffect announced(CardSubject cards, String label) {
        return new ChooseCardEffect(cards, label, true, new Fixed(1), false, List.of());
    }

    /** "[Label] from among them", "one of them": a lone card is the one. */
    public static ChooseCardEffect oneOf(CardSubject cards, String label) {
        return new ChooseCardEffect(cards, label, false, new Fixed(1), false, List.of());
    }

    /** "Up to [max] [label]": always asked while a card is named. */
    public static ChooseCardEffect upTo(CardSubject cards, DynamicAmount max, String label) {
        return new ChooseCardEffect(cards, label, true, max, true, List.of());
    }

    /** "Up to [max] [label]": {@link #upTo(CardSubject, DynamicAmount, String)} of a number. */
    public static ChooseCardEffect upTo(CardSubject cards, int max, String label) {
        return upTo(cards, new Fixed(max), label);
    }

    /** "[Count] [label]": when there are no more than that, those are the ones. */
    public static ChooseCardEffect exactly(CardSubject cards, int count, String label) {
        return exactly(cards, new Fixed(count), label);
    }

    /**
     * "Reveals X cards from their hand", "where X is the number of Faeries you control": {@link
     * #exactly(CardSubject, int, String)} of a number worked out as the step resolves.
     */
    public static ChooseCardEffect exactly(CardSubject cards, DynamicAmount count, String label) {
        return new ChooseCardEffect(cards, label, false, count, false, List.of());
    }

    /** "A creature card and a land card": one card for each quality, a lone one taken unasked. */
    public static ChooseCardEffect oneOfEach(CardSubject cards, Each... each) {
        return new ChooseCardEffect(cards, "a card for each", false, new Fixed(1), false, List.of(each));
    }

    /** "For each permanent type, up to one card of that type": one optional choice for each quality. */
    public static ChooseCardEffect upToOneOfEach(CardSubject cards, Each... each) {
        return new ChooseCardEffect(cards, "a card for each", true, new Fixed(1), true, List.of(each));
    }
}
