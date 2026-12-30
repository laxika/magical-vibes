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
 * choice after another, a card chosen for one quality offered again for the next, so one card of several qualities may
 * stand for each of them: "an opponent chooses from among them a creature card, a land card, and a noncreature, nonland
 * card" may choose a land creature card as both the creature and the land card, as Cataclysm's "chooses from among the
 * permanents they control an artifact, a creature, an enchantment, and a land" may an artifact creature (its ruling of
 * 2004-10-04), and as every quality is chosen for that some card has, the choice never leaves one empty that it could
 * have filled. Where none has to be chosen, choosing a card again is choosing none; where the cards leave those chosen
 * among ({@link #offeringEachOnce}: "for each card type, you may put a card of that type from among the revealed cards
 * into your hand"), a chosen card isn't offered again at all.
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
 * card (CR 402.3); a library's are only chosen at random, but for those the player looked at or was shown
 * ({@code Subjects.cardsThisWay(StepKind.LOOK)}, {@code REVEAL}): "exile one of them", "you may put a land card from among
 * them onto the battlefield". Such a choice is no search (CR 701.23a), and the cards stay in the library until a later
 * step moves them, "the rest" being {@code Subjects.theRest(StepKind.LOOK)}.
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
 * @param offeredOnce whether a card chosen for one quality isn't offered for the next ({@link #offeringEachOnce})
 * @param fromEach    "choose three cards in each graveyard", "exile a card from each graveyard": {@code count} cards
 *                    are chosen from each owner's cards on their own, one owner after another in turn order
 * @param choosers    how each player {@code chooser} names makes this choice ({@link #eachChooses},
 *                    {@link #eachChoosesADifferentOne}); {@code null} for one player choosing
 * @param totalAtMost "any number of other creature cards with total power X or less from your graveyard", "up to two
 *                    creature cards with total mana value 4 or less": the most the chosen cards' powers or mana values,
 *                    as they are in the graveyard, may add up to, worked out as the step resolves
 *                    ({@link #withTotalPowerAtMost}, {@link #withTotalManaValueAtMost}); {@code null} for no cap. Only
 *                    of one player's single choice among graveyard cards
 * @param revealed    "you may reveal a creature card from among them": the chosen cards, in a library or a hand only
 *                    their chooser saw, are revealed to every player (CR 701.20a) as they are chosen, and the step
 *                    also records them as {@code StepKind.REVEAL} ({@link #revealing}). Only of one player's choice
 * @param minCardTypes "any number of cards from your graveyard with four or more card types among them": the fewest
 *                    card types the chosen cards, as a whole, must have among them, a card of several types counting
 *                    each of them ({@link #withCardTypesAmongThemAtLeast}); 0 for none. Choosing none is still a
 *                    choice of none. Only of one player's single choice of up to a number of cards
 * @param different   "exactly two cards you own with different names", "any number of cards with different mana
 *                    values": what no two of the chosen cards share, an answer with two that do asked again; a choice
 *                    of exactly a number of them with fewer names or mana values among all the cards offered chooses
 *                    none ({@link #withDifferentNames}, {@link #withDifferentManaValues}, {@link #withDifferentCardTypes});
 *                    {@code null} for nothing.
 *                    Only of one player's single choice
 * @param secret      "secretly choose a card in your graveyard": no line names the chosen cards, even of a public zone;
 *                    the log says only that the chooser secretly chose ({@link #secretly}). Only of one player's
 *                    choice that reveals nothing
 * @param asking      how the player choosing is asked ({@link Asking}): only that, it is the same choice whichever way.
 *                    Cards picked one after another, in a hand ({@link #pickingInHand()}) or in the window a library is
 *                    searched through ({@link #pickingInSearchWindow}), are all still one choice
 * @param joined      "you choose a card from it, then choose a card from their graveyard. Exile the chosen cards": the
 *                    chosen cards join those the choice before this one chose ({@link #joiningEarlierChoice()})
 *                    rather than taking their place
 * @param atLeastOne  "choose a creature card and/or a land card": of the qualities {@code each} names any may go without
 *                    a card, but not all of them ({@link #choosingAtLeastOne()})
 * @param lifeForEach "for each card, put that card into your graveyard unless you pay 2 life": the life the player
 *                    choosing pays for each chosen card, a payment of its own for each, made as the choice is made
 *                    ({@link #payingLifeForEach}); 0 for none. No more cards can be chosen than they can pay for
 *                    (CR 119.4). Only of a choice made in {@link Asking.Where#WHOLE_LIST}
 */
public record ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                               boolean upTo, List<Each> each, PlayerSubject chooser, boolean offeredOnce,
                               boolean fromEach, Choosers choosers, TotalAtMost totalAtMost, boolean revealed,
                               int minCardTypes, Different different, boolean secret, Asking asking,
                               boolean joined, boolean atLeastOne, int lifeForEach)
        implements CardEffect {

    /** The most the chosen cards' powers, or mana values, may add up to, worked out as the step resolves. */
    public record TotalAtMost(Measure measure, DynamicAmount max) {

        /** What of each chosen card adds up. */
        public enum Measure { POWER, MANA_VALUE }

        public TotalAtMost {
            Objects.requireNonNull(measure, "measure");
            Objects.requireNonNull(max, "max");
        }
    }

    /** What the chosen cards all differ in. */
    public enum Different { NAME, MANA_VALUE, CARD_TYPE, POWER }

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
     * How a player is asked for the cards.
     *
     * @param where   where the cards are shown
     * @param prompts what the search window asks for: for each quality its own, else for each card in turn, the last one
     *                again for those after it, "{owner}" standing for the name of the player whose cards they are and
     *                "{x}" for the value of X; what the whole list asks for where one card can be chosen, and where
     *                several can, "{max}" standing for how many; empty where the prompt is made of the label
     */
    public record Asking(Where where, List<String> prompts) {

        /** Where the cards offered are shown. */
        public enum Where {
            /** All at once, in a list. */
            LIST,
            /** In the chooser's hand, one after another. */
            HAND,
            /** In the window a library search uses, one after another. */
            SEARCH_WINDOW,
            /** All at once, in a list of every card the step chosen among saw, those that can't be chosen included. */
            WHOLE_LIST
        }

        public static final Asking IN_A_LIST = new Asking(Where.LIST, List.of());
        public static final Asking IN_HAND = new Asking(Where.HAND, List.of());

        public Asking {
            Objects.requireNonNull(where, "where");
            prompts = List.copyOf(prompts);
            if (prompts.isEmpty() == (where == Where.SEARCH_WINDOW || where == Where.WHOLE_LIST)) {
                throw new IllegalArgumentException("The search window and the whole list, and only they, have prompts of "
                        + "their own: " + prompts);
            }
        }

        /** Whether several cards are picked one after another, up to the count or until the chooser stops. */
        public boolean oneByOne() {
            return where == Where.HAND || where == Where.SEARCH_WINDOW;
        }

        /** What the prompt number {@code pick}, counted from 0, asks for. */
        public String prompt(int pick) {
            return prompts.get(Math.min(pick, prompts.size() - 1));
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
        if (cards instanceof CardSubject.TargetExiledCard) {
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
        if (totalAtMost != null && (chooser == null || !each.isEmpty() || fromEach || choosers != null)) {
            throw new IllegalArgumentException("A cap on a total is of one player's single choice");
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
        if (different != null && (chooser == null || !each.isEmpty() || fromEach || choosers != null)) {
            throw new IllegalArgumentException("Cards that all differ are one player's single choice");
        }
        if (secret && (chooser == null || choosers != null || revealed)) {
            throw new IllegalArgumentException("A secret choice is one player's, revealing nothing");
        }
        Objects.requireNonNull(asking, "asking");
        if (asking.oneByOne() && (fromEach || chooser == null || totalAtMost != null || minCardTypes > 0
                || different != null || asking.where() == Asking.Where.HAND && !cards.inHiddenZone())) {
            throw new IllegalArgumentException("Cards are picked one after another only by one who sees them, "
                    + "whatever they are together: " + cards);
        }
        if (asking.where() == Asking.Where.WHOLE_LIST && (chooser == null || choosers != null || fromEach
                || !each.isEmpty() || totalAtMost != null && totalAtMost.measure() == TotalAtMost.Measure.POWER)) {
            throw new IllegalArgumentException("The whole list is shown for one player's single choice: " + cards);
        }
        if (lifeForEach < 0 || lifeForEach > 0 && (asking.where() != Asking.Where.WHOLE_LIST || !upTo)) {
            throw new IllegalArgumentException("Life is paid for cards one may choose from the whole list: "
                    + lifeForEach);
        }
        if (atLeastOne && (each.isEmpty() || !upTo || choosers != null)) {
            throw new IllegalArgumentException("At least one card is chosen only of one player's optional choices for "
                    + "several qualities");
        }
    }

    /** This choice, among {@code others} instead: the choice of a gained ability is among the cards its link exiled. */
    public ChooseCardEffect choosingAmong(CardSubject others) {
        return new ChooseCardEffect(others, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Then choose [label]. Exile the chosen cards": this choice, "the chosen cards" of a later step being these and
     * those the choice before it chose.
     */
    public ChooseCardEffect joiningEarlierChoice() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret, asking, true, atLeastOne, lifeForEach);
    }

    /**
     * "Secretly choose a card in your graveyard": this choice, which card was chosen kept out of the log even where
     * every player sees the cards chosen among; the following steps over {@code cardsThisWay(CHOOSE)} keep it out too
     * where they can ({@code ConjureCardsEffect.secretDuplicateOf}).
     */
    public ChooseCardEffect secretly() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, true, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Reveal exactly two cards you own with different names": this choice, the chosen cards' names all different (an
     * answer naming one twice is asked again); where exactly a number of cards are chosen and fewer names are among all
     * the cards offered, that many can't be chosen, so none is.
     */
    public ChooseCardEffect withDifferentNames() {
        return with(Different.NAME);
    }

    /** "Any number of cards with different mana values": this choice, no two chosen cards having the same mana value. */
    public ChooseCardEffect withDifferentManaValues() {
        return with(Different.MANA_VALUE);
    }

    /**
     * "Up to one card of each card type": this choice, each chosen card standing for a card type of its own that it has.
     * A card of several types stands for one of them, so an artifact creature card and a creature card can both be
     * chosen.
     */
    public ChooseCardEffect withDifferentCardTypes() {
        return with(Different.CARD_TYPE);
    }

    /** "Any number of creature cards with different powers": this choice, no two chosen cards having the same power. */
    public ChooseCardEffect withDifferentPowers() {
        return with(Different.POWER);
    }

    private ChooseCardEffect with(Different quality) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, quality, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Any number of other creature cards with total power X or less": this choice, the chosen cards' powers adding up
     * to no more than {@code max}, worked out as the step resolves (a power read from the graveyard, as the cards are
     * there).
     */
    public ChooseCardEffect withTotalPowerAtMost(DynamicAmount max) {
        return withTotalAtMost(new TotalAtMost(TotalAtMost.Measure.POWER, max));
    }

    /**
     * "Any number of artifact creature cards with total mana value 6 or less": this choice, the chosen cards' mana
     * values adding up to no more than {@code max}, worked out as the step resolves.
     */
    public ChooseCardEffect withTotalManaValueAtMost(DynamicAmount max) {
        return withTotalAtMost(new TotalAtMost(TotalAtMost.Measure.MANA_VALUE, max));
    }

    private ChooseCardEffect withTotalAtMost(TotalAtMost total) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, total, revealed, minCardTypes, different,
                secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Exile any number of cards from your graveyard with four or more card types among them": this choice, a
     * nonempty answer held to having at least {@code min} card types among the chosen cards (an answer with fewer is
     * asked again); with fewer among all the cards offered, nothing but none can be chosen, so nothing is asked.
     */
    public ChooseCardEffect withCardTypesAmongThemAtLeast(int min) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, min, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Choose three cards in each graveyard", "you may exile a creature card from each graveyard": this choice made
     * for each owner's cards on their own.
     */
    public ChooseCardEffect fromEachOwner() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, true, choosers,
                totalAtMost, revealed, minCardTypes, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Each player discards any number of cards", "each player may return a blue card from their graveyard to their
     * hand": this choice made by each player {@code players} names among their own cards of {@code cards}, in APNAP
     * order (CR 101.4), all of them recorded as one CHOOSE step.
     */
    public ChooseCardEffect eachChooses(PlayerSubject players) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each,
                Objects.requireNonNull(players, "players"), offeredOnce, fromEach,
                new Choosers(false, ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER), totalAtMost, revealed,
                minCardTypes, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Each opponent chooses a different nonland card from among them", "each opponent chooses a creature card in your
     * graveyard that hasn't been chosen": this choice made by each player {@code players} names among all of
     * {@code cards}, in APNAP order (CR 101.4), a card an earlier chooser chose no longer offered; all of them recorded
     * as one CHOOSE step. With fewer cards than choosers, the later ones choose none.
     */
    public ChooseCardEffect eachChoosesADifferentOne(PlayerSubject players) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each,
                Objects.requireNonNull(players, "players"), offeredOnce, fromEach,
                new Choosers(true, ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER), totalAtMost, revealed,
                minCardTypes, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /** The same choice by each player, the first being {@code first} ("starting with the next opponent in turn order"). */
    public ChooseCardEffect startingWith(ChoosePermanentsEffect.FirstChooser first) {
        if (choosers == null) {
            throw new IllegalStateException("Only a choice each player makes has an order of choosers: " + this);
        }
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                new Choosers(choosers.amongAll(), first), totalAtMost, revealed, minCardTypes, different,
                secret, asking, joined, atLeastOne, lifeForEach);
    }

    /** Whether each player {@code chooser} names chooses among their own cards ({@link #eachChooses}). */
    public boolean eachOwner() {
        return choosers != null && !choosers.amongAll();
    }

    /** This choice, not offering a card again once it is chosen for one of the qualities. */
    public ChooseCardEffect offeringEachOnce() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, true, fromEach, choosers,
                totalAtMost, revealed, minCardTypes, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Choose a creature card and/or a land card from among them": one card for one of the qualities at least, as long as
     * some card has one, so the last choice there is a card for can't be declined before anything is chosen.
     */
    public ChooseCardEffect choosingAtLeastOne() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret, asking, joined, true, lifeForEach);
    }

    /** The controller's choice. */
    public ChooseCardEffect(CardSubject cards, String label, boolean alwaysAsked, DynamicAmount count,
                            boolean upTo, List<Each> each) {
        this(cards, label, alwaysAsked, count, upTo, each, Subjects.you(), false, false, null, null, false, 0, null,
                false, Asking.IN_A_LIST, false, false, 0);
    }

    /** "Choose a creature card at random from target opponent's graveyard", "a random instant card". */
    public static ChooseCardEffect atRandom(CardSubject cards, String label) {
        return atRandom(cards, new Fixed(1), label);
    }

    /** "Two creature cards at random from your graveyard": {@code count} of them, all when there are no more. */
    public static ChooseCardEffect atRandom(CardSubject cards, DynamicAmount count, String label) {
        return new ChooseCardEffect(cards, label, false, count, false, List.of(), null, false, false, null, null,
                false, 0, null, false, Asking.IN_A_LIST, false, false, 0);
    }

    /** "Its controller may put ... from their hand": this choice made by the player {@code player} names. */
    public ChooseCardEffect by(PlayerSubject player) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, player, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "You may reveal a creature card from among them", "reveal a card from among them": this choice, the chosen
     * cards revealed to every player as they are chosen.
     */
    public ChooseCardEffect revealing() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, true, minCardTypes, different, secret, asking, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Put a creature card from your hand onto the battlefield", "put any number of land cards ...": this choice made by
     * picking the cards in the hand, several of them one after another until the chooser stops, no list of cards being
     * shown. Nobody else learns which were picked before a later step moves them all at once.
     */
    public ChooseCardEffect pickingInHand() {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret, Asking.IN_HAND, joined, atLeastOne, lifeForEach);
    }

    /**
     * "Look at the top five cards of your library. You may put a creature card from among them onto the battlefield": this
     * choice made in the window a library search uses, which shows the cards that may be chosen, several of them one after
     * another. It is still no search. {@code prompts} is what the window asks, for each quality or each card in turn
     * ({@link Asking#prompts()}).
     */
    public ChooseCardEffect pickingInSearchWindow(String... prompts) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret,
                new Asking(Asking.Where.SEARCH_WINDOW, List.of(prompts)), joined, atLeastOne, lifeForEach);
    }

    /**
     * "Look at the top seven cards of your library. Put two of them into your hand and the rest on the bottom": this
     * choice made in a list of every card looked at or revealed, the ones that can't be chosen included, all of it at
     * once. {@code one} is what it asks where one card can be chosen, {@code several} where more can
     * ({@link Asking#prompts()}).
     */
    public ChooseCardEffect pickingInWholeList(String one, String several) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret,
                new Asking(Asking.Where.WHOLE_LIST, List.of(one, several)), joined, atLeastOne, lifeForEach);
    }

    /** "… unless you pay {@code life} life" for each card: this choice, that much life paid for each chosen card. */
    public ChooseCardEffect payingLifeForEach(int life) {
        return new ChooseCardEffect(cards, label, alwaysAsked, count, upTo, each, chooser, offeredOnce, fromEach,
                choosers, totalAtMost, revealed, minCardTypes, different, secret, asking, joined, atLeastOne, life);
    }

    /**
     * Whether what this choice is made in shows its player every card of the step it chooses among ({@link
     * #pickingInSearchWindow}, {@link #pickingInWholeList}), so they need not be shown before, whoever owns them.
     */
    public boolean showsCardsSeen() {
        return asking.where() == Asking.Where.SEARCH_WINDOW || asking.where() == Asking.Where.WHOLE_LIST;
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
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

    /** "Chooses two of those cards": asked also when there are no more than that. */
    public static ChooseCardEffect announced(CardSubject cards, int count, String label) {
        return new ChooseCardEffect(cards, label, true, new Fixed(count), false, List.of());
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

    /**
     * "A creature card and a land card": one card for each quality that some card has, a lone one taken unasked, and
     * one card may be chosen for each of its qualities.
     */
    public static ChooseCardEffect oneOfEach(CardSubject cards, Each... each) {
        return new ChooseCardEffect(cards, "a card for each", false, new Fixed(1), false, List.of(each));
    }

    /** "For each permanent type, up to one card of that type": one optional choice for each quality. */
    public static ChooseCardEffect upToOneOfEach(CardSubject cards, Each... each) {
        return new ChooseCardEffect(cards, "a card for each", true, new Fixed(1), true, List.of(each));
    }
}
