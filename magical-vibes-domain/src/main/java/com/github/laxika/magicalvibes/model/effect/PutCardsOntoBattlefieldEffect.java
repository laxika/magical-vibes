package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * "Put those cards onto the battlefield", "return that card to the battlefield": each card {@code cards} names, in
 * whichever zone it names it in, enters under its owner's control, or under that of {@code controller}, all together,
 * an Aura attached as that player chooses (CR 303.4f). A card that can't enter, or an Aura with nothing to enchant,
 * stays where it is (CR 303.4g), as does an instant or sorcery card unless it enters face down (CR 400.4a). What
 * entered is the step's {@code StepKind.RETURN} ("for each card returned this way"). "Puts all land cards revealed this way
 * onto the battlefield tapped" is
 * {@code cardsThisWay(StepKind.REVEAL, land)} (Clear the Land); "return it to the battlefield face down" after
 * "whenever a creature dies" is {@code triggeringCards()} with {@link #faceDown}.
 *
 * <p>An effect that says neither "under its owner's control" nor "under your control" puts them under yours
 * (CR 110.2a): that is {@code underControlOf(you())} unless the cards are necessarily your own.
 *
 * @param cards      the cards put onto the battlefield; "put target creature card exiled with this onto the
 *                   battlefield" is {@code Subjects.targetCardExiledWithSource}
 * @param tapped     whether they enter tapped
 * @param controller under whose control they enter; {@code null} for each its owner's. {@code Subjects.itsChooser()}: each
 *                   under that of the player who chose it ("each player may put a creature card from their hand onto
 *                   the battlefield"), who puts it there; {@code Subjects.ownersOf} of the cards: each under that of its owner,
 *                   who puts it there ("each player searches their library ... and puts it onto the battlefield")
 * @param entering   what they are as they enter beyond the cards; {@code null} for nothing
 * @param youPutThem whether you put them there although another player is named to control them ("put it onto the
 *                   battlefield tapped under target player's control"); otherwise the player named puts them. Cards
 *                   entering under their owners' control are always put there by you
 */
public record PutCardsOntoBattlefieldEffect(CardSubject cards, boolean tapped, PlayerSubject controller,
                                            EnteringAs entering, boolean youPutThem) implements CardEffect {

    /**
     * What a permanent put onto the battlefield is as it enters, beyond its card.
     *
     * @param faceDown its face-down characteristics (CR 708.2); {@code null} for face up
     * @param counter  a kind of counter it enters with; {@code null} for none
     * @param counters how many of those counters, worked out once as the effect is applied (CR 608.2h): "with one fewer
     *                 revival counter on it" of a delayed return reads the number its maker noted
     * @param host     what it enters attached to ("attached to a creature that shares a creature type with that
     *                 creature", "attached to you"); {@code null} where the effect names nothing (CR 303.4f)
     * @param grants   continuous effects without a duration on it, each reading {@code Subjects.target()}, in effect
     *                 as it enters ("that creature is a black Zombie in addition to its other colors and types",
     *                 "she's a land named Moon")
     * @param exiledIfItLeaves whether it gains "if this permanent would leave the battlefield, exile it instead of
     *                 putting it anywhere else" as it enters (Realmbreaker); losing all abilities ends it
     * @param entryCounters counters it enters with on top of those it enters with anyway, each only if it enters as a
     *                 permanent of that counter's type ("if it enters as a creature, it enters with an additional +1/+1
     *                 counter on it", "an additional loyalty counter on it if it's a planeswalker", "with a vigilance
     *                 counter and a lifelink counter on it"); see {@link EntryCounter}
     * @param tappedIf a card type: one that enters as a permanent of it enters tapped ("if a land enters this way, it
     *                 enters tapped"); {@code null} for none
     * @param attacking whether it enters attacking ("attacking", "tapped and attacking"): its controller chooses the player,
     *                 planeswalker or battle it attacks as it enters, and it was never declared as an attacker
     *                 (CR 508.4); a noncreature permanent, or one entering under the control of a player who isn't
     *                 attacking, enters but isn't attacking (CR 506.3a, 506.3b)
     * @param attackRestriction what it attacks when the effect says ("attacking that player or a planeswalker they
     *                 control", CR 508.4); {@code null} for its controller's choice; only while {@code attacking}
     * @param attackSide that restriction as the effect applied it (its player worked out once), or {@code null}
     * @param blocking  the attacking creature it enters blocking; {@code null} for none
     * @param countersIf the card, as it enters, that enters with {@code counters} of {@code counter} ("if its mana cost
     *                 contains {X}, it enters with a number of +1/+1 counters on it"): of a permanent entering as a copy,
     *                 the copied card; {@code null} for any
     * @param transformed whether it enters transformed or converted, with its back face up; a card without one stays
     *                 where it is (CR 712.11a)
     */
    public record EnteringAs(FaceDown faceDown, CounterType counter, DynamicAmount counters, List<CardEffect> grants,
                             AttachedTo host, boolean exiledIfItLeaves, List<EntryCounter> entryCounters,
                             CardType tappedIf, boolean attacking, AttackTargetRestriction attackRestriction,
                             AttackTargetRestriction.Side attackSide, Blocking blocking,
                             CardPredicate countersIf, boolean transformed) {

        /** Nothing beyond its card: an entry batch member that stays under the control it was put under. */
        public static final EnteringAs NOTHING_ELSE = new EnteringAs(null, null, new Fixed(0), List.of(), null);

        /** Attacking what its controller chooses as it enters (CR 508.4). */
        public static final EnteringAs ATTACKING =
                new EnteringAs(null, null, new Fixed(0), List.of(), null, false, List.of(), null, true);

        public EnteringAs {
            Objects.requireNonNull(counters, "counters");
            grants = List.copyOf(grants);
            entryCounters = entryCounters == null ? List.of() : List.copyOf(entryCounters);
            if ((attackRestriction != null || attackSide != null) && !attacking) {
                throw new IllegalArgumentException("Only a permanent entering attacking has a restricted attack target");
            }
        }

        /** What it is as it enters, attacking what its controller chooses if {@code attacking}. */
        public EnteringAs(FaceDown faceDown, CounterType counter, DynamicAmount counters, List<CardEffect> grants,
                          AttachedTo host, boolean exiledIfItLeaves, List<EntryCounter> entryCounters,
                          CardType tappedIf, boolean attacking) {
            this(faceDown, counter, counters, grants, host, exiledIfItLeaves, entryCounters, tappedIf, attacking, null,
                    null, null, null, false);
        }

        /** What it is as it enters, not attacking. */
        public EnteringAs(FaceDown faceDown, CounterType counter, DynamicAmount counters, List<CardEffect> grants,
                          AttachedTo host, boolean exiledIfItLeaves, List<EntryCounter> entryCounters,
                          CardType tappedIf) {
            this(faceDown, counter, counters, grants, host, exiledIfItLeaves, entryCounters, tappedIf, false);
        }

        /** What it is as it enters, without entry counters of its own kinds or a type that enters tapped. */
        public EnteringAs(FaceDown faceDown, CounterType counter, DynamicAmount counters, List<CardEffect> grants,
                          AttachedTo host, boolean exiledIfItLeaves) {
            this(faceDown, counter, counters, grants, host, exiledIfItLeaves, List.of(), null);
        }

        /** What it is as it enters, without the leave-the-battlefield exile. */
        public EnteringAs(FaceDown faceDown, CounterType counter, DynamicAmount counters, List<CardEffect> grants,
                          AttachedTo host) {
            this(faceDown, counter, counters, grants, host, false);
        }

        /** This, once its {@code grants} were given to the entering permanent. */
        public EnteringAs withoutGrants() {
            return new EnteringAs(faceDown, counter, counters, List.of(), host, exiledIfItLeaves, entryCounters,
                    tappedIf, attacking, attackRestriction, attackSide, blocking, countersIf, transformed);
        }

        /** This, with its counter count worked out as {@code count}. */
        public EnteringAs withCounterCount(int count) {
            return new EnteringAs(faceDown, counter, new Fixed(count), grants, host, exiledIfItLeaves, entryCounters,
                    tappedIf, attacking, attackRestriction, attackSide, blocking, countersIf, transformed);
        }

        /** This, with its attack restriction applied as {@code side}. */
        public EnteringAs withAttackSide(AttackTargetRestriction.Side side) {
            return new EnteringAs(faceDown, counter, counters, grants, host, exiledIfItLeaves, entryCounters,
                    tappedIf, attacking, attackRestriction, side, blocking, countersIf, transformed);
        }

        /** This, blocking {@code blocked}, or not blocking when {@code null}. */
        public EnteringAs withBlocking(Blocking blocked) {
            return new EnteringAs(faceDown, counter, counters, grants, host, exiledIfItLeaves, entryCounters,
                    tappedIf, attacking, attackRestriction, attackSide, blocked, countersIf, transformed);
        }

        private EnteringAs withCountersIf(CardPredicate condition) {
            return new EnteringAs(faceDown, counter, counters, grants, host, exiledIfItLeaves, entryCounters,
                    tappedIf, attacking, attackRestriction, attackSide, blocking, condition, transformed);
        }

        /**
         * How many counters it enters with, once the effect putting it there has worked the count out
         * ({@link #withCounterCount}).
         */
        public int counterCount() {
            if (!(counters instanceof Fixed(int value))) {
                throw new IllegalStateException("The counter count is worked out as the effect is applied: " + counters);
            }
            return value;
        }
    }

    /**
     * {@code count} counters of the kind {@code counter} a permanent enters with on top of those it enters with anyway,
     * only if it enters as a permanent of the type {@code ifEntersAs} (any permanent when {@code null}). They are given
     * as it enters (CR 122.6) with its other entry counters, so an additional loyalty counter adds to a planeswalker's
     * starting loyalty (CR 306.5b).
     */
    public record EntryCounter(CounterType counter, int count, CardType ifEntersAs) {

        public EntryCounter {
            Objects.requireNonNull(counter, "counter");
        }
    }

    /**
     * The attacking creature a creature enters blocking (CR 509.4): {@code attacker}, and {@code attackerId} once the
     * effect has worked it out, {@code null} before.
     */
    public record Blocking(PermanentSubject attacker, UUID attackerId) {

        public Blocking {
            Objects.requireNonNull(attacker, "attacker");
            if (attacker.declaresTarget()) {
                throw new IllegalArgumentException("What it enters blocking is no target: " + attacker);
            }
        }
    }

    /**
     * What an Aura put onto the battlefield enters attached to: one of these, as whoever it enters under the control
     * of chooses among those it can enchant (CR 303.4f), and with none it stays where it is (CR 303.4g). A subject
     * that names one permanent or player leaves no choice; one that is a target ("attached to target creature",
     * {@code Subjects.target()} or {@code Subjects.targetOpponent()}) is declared by the effect, the card's target
     * filter saying what it may be. An Equipment enters attached to the one it names, or
     * unattached when it can't be attached to that; of several its controller chooses one it can be attached to.
     *
     * @param limitsOnly whether they only narrow what an Aura may enchant ("only creatures can be enchanted this way"):
     *                   the choice among them is then the game rule's, which "can't be chosen" doesn't limit
     * @param orLeftThere whether an Equipment that can't be attached to one of them stays where it is, as an Aura does,
     *                   instead of entering unattached
     */
    public record AttachedTo(PermanentSubject permanents, PlayerSubject players, boolean limitsOnly,
                             boolean orLeftThere) {

        public AttachedTo {
            if ((permanents == null) == (players == null)) {
                throw new IllegalArgumentException("An Aura enters attached to a permanent or to a player");
            }
        }

        private boolean declaresTarget() {
            return permanents != null ? permanents.declaresTarget() : players.declaresTarget();
        }
    }

    /**
     * A face-down permanent's characteristics: "It's a 2/2 Cyberman artifact creature", "It's a Forest land".
     *
     * @param manifested whether the card is manifested (CR 701.40a): a manifested creature card may be turned face up
     *                   for its mana cost (CR 701.40b)
     * @param cloaked    whether the card is cloaked (CR 701.58a): a 2/2 with ward {2}, which a creature card may be
     *                   turned face up for its mana cost (CR 701.58b)
     */
    public record FaceDown(int power, int toughness, Set<CardType> types, Set<CardSubtype> subtypes,
                           boolean manifested, boolean cloaked) {

        public FaceDown {
            types = Set.copyOf(types);
            subtypes = Set.copyOf(subtypes);
            if (manifested && cloaked) {
                throw new IllegalArgumentException("A card is manifested or cloaked, not both");
            }
        }

        public FaceDown(int power, int toughness, Set<CardType> types, Set<CardSubtype> subtypes) {
            this(power, toughness, types, subtypes, false, false);
        }

        /** Whether the card is manifested or cloaked, rather than just put there face down. */
        public boolean manifestedOrCloaked() {
            return manifested || cloaked;
        }
    }

    public PutCardsOntoBattlefieldEffect {
        Objects.requireNonNull(cards, "cards");
        if (cards.declaresTarget() && !(cards instanceof CardSubject.TargetExiledCard)) {
            throw new IllegalArgumentException("The step names a target card in exile, the cards an earlier step moved "
                    + "or revealed, the trigger event's or the source: " + cards);
        }
        if (controller != null && controller.declaresTarget()) {
            throw new IllegalArgumentException("Whose control they enter under is no target: " + controller);
        }
    }

    /**
     * "You may put [what] from your hand onto the battlefield" ("a creature card"): up to one card of your hand
     * matching {@code filter} ({@code null} for any), chosen and put there. "If you do" is a later step about
     * {@code HappenedThisWay.returned()}, "that creature" {@code Subjects.returnedThisResolution()}.
     */
    public static SequenceEffect fromYourHand(CardPredicate filter, String what) {
        return fromYourHand(filter, what, UnaryOperator.identity());
    }

    /** {@link #fromYourHand}, the card entering tapped. */
    public static SequenceEffect fromYourHandTapped(CardPredicate filter, String what) {
        return fromYourHand(filter, what, PutCardsOntoBattlefieldEffect::enteringTapped);
    }

    /**
     * {@link #fromYourHand}, the card entering as {@code how} says ("tapped and attacking":
     * {@code PutCardsOntoBattlefieldEffect::enteringTappedAndAttacking}).
     */
    public static SequenceEffect fromYourHand(CardPredicate filter, String what,
                                              UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return upToFromYourHand(new Fixed(1), filter, what, how);
    }

    /**
     * "Put any number of land cards from your hand onto the battlefield": the cards of your hand matching
     * {@code filter} ({@code null} for any) you pick, one after another ({@code what} names one: "a land card"), all
     * entering together.
     */
    public static SequenceEffect anyNumberFromYourHand(CardPredicate filter, String what) {
        return anyNumberFromYourHand(filter, what, UnaryOperator.identity());
    }

    /** {@link #anyNumberFromYourHand}, the cards entering as {@code how} says. */
    public static SequenceEffect anyNumberFromYourHand(CardPredicate filter, String what,
                                                       UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return upToFromYourHand(new Fixed(Integer.MAX_VALUE), filter, what, how);
    }

    /**
     * "Put up to {@code max} permanent cards from your hand onto the battlefield", "you may put a permanent card from
     * your hand onto the battlefield for each free vote": {@link #anyNumberFromYourHand}, but no more than that many.
     */
    public static SequenceEffect upToFromYourHand(DynamicAmount max, CardPredicate filter, String what) {
        return upToFromYourHand(max, filter, what, UnaryOperator.identity());
    }

    /** {@link #upToFromYourHand}, the cards entering as {@code how} says. */
    public static SequenceEffect upToFromYourHand(DynamicAmount max, CardPredicate filter, String what,
                                                  UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return chosen(ChooseCardEffect.upTo(Subjects.cardsInYourHand(filter), max, fromHand(what)).pickingInHand(), how);
    }

    /**
     * "You may put [what] from your hand or graveyard onto the battlefield" ("a land card"): {@link #fromYourHand} with
     * the matching cards of both zones offered together, in a list, the card entering as {@code how} says.
     */
    public static SequenceEffect fromYourHandOrGraveyard(CardPredicate filter, String what,
                                                         UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return upToFromYourHandOrGraveyard(new Fixed(1), filter, what, how);
    }

    /** {@link #fromYourHandOrGraveyard}, the card entering as it is. */
    public static SequenceEffect fromYourHandOrGraveyard(CardPredicate filter, String what) {
        return fromYourHandOrGraveyard(filter, what, UnaryOperator.identity());
    }

    /**
     * "Put up to {@code max} [what] from your hand and/or graveyard onto the battlefield" ("land cards"): as many of the
     * matching cards of both zones as you choose, all entering together.
     */
    public static SequenceEffect upToFromYourHandOrGraveyard(DynamicAmount max, CardPredicate filter, String what,
                                                             UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return chosen(ChooseCardEffect.upTo(
                Subjects.allOf(Subjects.cardsInYourHand(filter), Subjects.cardsInYourGraveyard(filter)), max,
                what + " from your hand or graveyard to put onto the battlefield"), how);
    }

    /**
     * "Put a creature card exiled with this onto the battlefield under your control": you choose one of {@code cards},
     * which are in a public zone ({@code Subjects.exiledWithSourceMatching(...)}), from a list of them, unasked when
     * there is only one, and it enters under your control as {@code how} says. "It gains haste until end of turn" is a
     * later step about {@code Subjects.returnedThisResolution()}.
     */
    public static SequenceEffect oneOf(CardSubject cards, UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        String prompt = "Choose one of these cards to put onto the battlefield.";
        return chosen(ChooseCardEffect.oneOf(cards, "one of those cards").pickingInWholeList(prompt, prompt),
                put -> how.apply(put.underControlOf(Subjects.you())));
    }

    /** {@link #oneOf}, the card entering as it is. */
    public static SequenceEffect oneOf(CardSubject cards) {
        return oneOf(cards, UnaryOperator.identity());
    }

    private static SequenceEffect chosen(ChooseCardEffect choice, UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return SequenceEffect.of(choice,
                how.apply(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))));
    }

    /**
     * "Each player may put [what] from their hand onto the battlefield": each player {@code players} names chooses up
     * to one card of their hand matching {@code filter}, in turn order, nobody naming the card, then all of them enter
     * at the same time (CR 101.4), each put there by the player who chose it. "That player may put ..." is one player's.
     */
    public static SequenceEffect fromHandsOf(PlayerSubject players, CardPredicate filter, String what) {
        return SequenceEffect.of(
                ChooseCardEffect.upTo(Subjects.cardsInHands(players, filter), 1, fromHand(what)).eachChooses(players)
                        .pickingInHand(),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.itsChooser()));
    }

    /**
     * {@link #fromHandsOf} for "each player may put any number of [cards] from their hand onto the battlefield",
     * {@code what} naming one of them.
     */
    public static SequenceEffect anyNumberFromHandsOf(PlayerSubject players, CardPredicate filter, String what) {
        return SequenceEffect.of(
                ChooseCardEffect.upTo(Subjects.cardsInHands(players, filter), Integer.MAX_VALUE, fromHand(what))
                        .eachChooses(players),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.itsChooser()));
    }

    /**
     * What unearth does (CR 702.84a): "Return this card from your graveyard to the battlefield. It gains haste. Exile
     * it at the beginning of the next end step. If it would leave the battlefield, exile it instead of putting it
     * anywhere else."
     */
    public static SequenceEffect unearthed() {
        return SequenceEffect.of(
                new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()),
                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT),
                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                        new ExileTargetPermanentEffect(Subjects.triggering())),
                new ExileIfItWouldLeaveEffect(Subjects.returnedThisResolution()));
    }

    /** "Return target [card] from your graveyard to the battlefield", under your control (CR 110.2a). */
    public static PutCardsOntoBattlefieldEffect targetFromYourGraveyard(CardPredicate filter) {
        return target(filter, GraveyardSearchScope.CONTROLLERS_GRAVEYARD);
    }

    /** "Put target [card] from a graveyard onto the battlefield under your control". */
    public static PutCardsOntoBattlefieldEffect targetFromAGraveyard(CardPredicate filter) {
        return target(filter, GraveyardSearchScope.ALL_GRAVEYARDS);
    }

    /** "Put target [card] from an opponent's graveyard onto the battlefield under your control". */
    public static PutCardsOntoBattlefieldEffect targetFromAnOpponentsGraveyard(CardPredicate filter) {
        return target(filter, GraveyardSearchScope.OPPONENT_GRAVEYARD);
    }

    private static PutCardsOntoBattlefieldEffect target(CardPredicate filter, GraveyardSearchScope scope) {
        return new PutCardsOntoBattlefieldEffect(Subjects.targetCard(filter, scope)).underControlOf(Subjects.you());
    }

    /** "Return all [cards] from your graveyard to the battlefield": every card of it matching {@code filter}. */
    public static PutCardsOntoBattlefieldEffect allFromYourGraveyard(CardPredicate filter) {
        return new PutCardsOntoBattlefieldEffect(Subjects.cardsInYourGraveyard(filter));
    }

    /**
     * "Each player returns all [cards] from their graveyard to the battlefield": every matching card in the graveyards
     * of the players {@code players} names, all entering together, each put there by the player whose graveyard it is
     * in.
     */
    public static PutCardsOntoBattlefieldEffect allFromGraveyardsOf(PlayerSubject players, CardPredicate filter) {
        CardSubject cards = Subjects.cardsInGraveyards(players, filter);
        return new PutCardsOntoBattlefieldEffect(cards).underControlOf(Subjects.ownersOf(cards));
    }

    /**
     * "Return up to {@code max} [cards] from your graveyard to the battlefield": you choose among those matching
     * {@code filter} as the effect resolves ({@code what} names them: "creature cards"), then they enter together.
     */
    public static SequenceEffect upToFromYourGraveyard(DynamicAmount max, CardPredicate filter, String what) {
        return chosenFromYourGraveyard(
                ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(filter), max, fromGraveyard(what)));
    }

    /** {@link #upToFromYourGraveyard(DynamicAmount, CardPredicate, String)}, the cards entering as {@code how} says. */
    public static SequenceEffect upToFromYourGraveyard(DynamicAmount max, CardPredicate filter, String what,
                                                       UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return chosen(ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(filter), max, fromGraveyard(what)), how);
    }

    /**
     * "Return {@code count} [cards] from your graveyard to the battlefield": {@link #upToFromYourGraveyard} that many,
     * all of them unasked when there are no more.
     */
    public static SequenceEffect fromYourGraveyard(DynamicAmount count, CardPredicate filter, String what) {
        return chosenFromYourGraveyard(
                ChooseCardEffect.exactly(Subjects.cardsInYourGraveyard(filter), count, fromGraveyard(what)));
    }

    /** {@link #fromYourGraveyard(DynamicAmount, CardPredicate, String)}, the cards entering as {@code how} says. */
    public static SequenceEffect fromYourGraveyard(DynamicAmount count, CardPredicate filter, String what,
                                                   UnaryOperator<PutCardsOntoBattlefieldEffect> how) {
        return chosen(ChooseCardEffect.exactly(Subjects.cardsInYourGraveyard(filter), count, fromGraveyard(what)), how);
    }

    /** The cards of your graveyard {@code choice} chooses, put onto the battlefield together. */
    public static SequenceEffect chosenFromYourGraveyard(ChooseCardEffect choice) {
        return chosen(choice, UnaryOperator.identity());
    }

    /**
     * "Each player returns {@code count} [cards] from their graveyard to the battlefield": each player {@code players}
     * names chooses among the matching cards of their own graveyard in APNAP order, all of them unasked when there are
     * no more, then all the chosen cards enter at the same time (CR 101.4), each put there by the player who chose it.
     */
    public static SequenceEffect fromGraveyardsOf(PlayerSubject players, int count, CardPredicate filter,
                                                  String what) {
        return SequenceEffect.of(
                ChooseCardEffect.exactly(Subjects.cardsInGraveyards(players, filter), count, fromGraveyard(what))
                        .eachChooses(players),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.itsChooser()));
    }

    private static String fromGraveyard(String what) {
        return what + " from your graveyard to put onto the battlefield";
    }

    /** "Manifest the top card of your library" is {@code topCardOfYourLibrary().manifested()} (CR 701.40a). */
    public static PutCardsOntoBattlefieldEffect topCardOfYourLibrary() {
        return topCardOfOwnLibrary(Subjects.you());
    }

    /**
     * The top card of the library of each player {@code players} names, put by that player: "its controller manifests
     * the top card of their library" ({@code controllerOf(target())}), "for each permanent exiled this way, its
     * controller cloaks the top card of their library" ({@code playersThisWay(StepKind.EXILE)}).
     */
    public static PutCardsOntoBattlefieldEffect topCardOfOwnLibrary(PlayerSubject players) {
        CardSubject cards = Subjects.topCardOfLibrary(players);
        return new PutCardsOntoBattlefieldEffect(cards).underControlOf(Subjects.ownersOf(cards));
    }

    /** "The top card of that player's library", put by you under your control ("manifest the top card of ..."). */
    public static PutCardsOntoBattlefieldEffect topCardOfTheirLibrary(PlayerSubject player) {
        return new PutCardsOntoBattlefieldEffect(Subjects.topCardOfLibrary(player)).underControlOf(Subjects.you());
    }

    private static String fromHand(String what) {
        return what + " from your hand to put onto the battlefield";
    }

    public PutCardsOntoBattlefieldEffect(CardSubject cards, boolean tapped) {
        this(cards, tapped, null, null, false);
    }

    public PutCardsOntoBattlefieldEffect(CardSubject cards) {
        this(cards, false);
    }

    /** These cards entering tapped. */
    public PutCardsOntoBattlefieldEffect enteringTapped() {
        return new PutCardsOntoBattlefieldEffect(cards, true, controller, entering, youPutThem);
    }

    /**
     * These cards entering under the control of the player {@code player} names, who puts them there ("under your
     * control", "that player puts it onto the battlefield").
     */
    public PutCardsOntoBattlefieldEffect underControlOf(PlayerSubject player) {
        return new PutCardsOntoBattlefieldEffect(cards, tapped, player, entering, false);
    }

    /** These cards put by you under the control of the player {@code player} names. */
    public PutCardsOntoBattlefieldEffect putByYouUnderControlOf(PlayerSubject player) {
        return new PutCardsOntoBattlefieldEffect(cards, tapped, player, entering, true);
    }

    /** These cards entering face down as a permanent with these characteristics. */
    public PutCardsOntoBattlefieldEffect faceDown(int power, int toughness, Set<CardType> types,
                                                  Set<CardSubtype> subtypes) {
        return faceDown(new FaceDown(power, toughness, types, subtypes));
    }

    /** These cards entering face down as 2/2 creatures (CR 708.2a). */
    public PutCardsOntoBattlefieldEffect faceDown() {
        return faceDown(2, 2, Set.of(CardType.CREATURE), Set.of());
    }

    /** What the cards are face down, or {@code null} when they enter face up. */
    public FaceDown faceDownAs() {
        return entering == null ? null : entering.faceDown();
    }

    /**
     * These cards entering transformed or converted, with their back face up; one without a back face stays where it is
     * (CR 712.11a).
     */
    public PutCardsOntoBattlefieldEffect enteringTransformed() {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), as.grants(), as.host(), as.exiledIfItLeaves(),
                        as.entryCounters(), as.tappedIf(), as.attacking(),
                        as.attackRestriction(), as.attackSide(), as.blocking(), as.countersIf(), true));
    }

    /**
     * "Manifest [those cards]": each entering face down as a manifested 2/2 creature (CR 701.40a), several from a library
     * one at a time (CR 701.40e). The step is also the resolution's {@link StepKind#MANIFEST} step, so "that creature" is
     * {@code Subjects.thisWay(StepKind.MANIFEST)}.
     */
    public PutCardsOntoBattlefieldEffect manifested() {
        return faceDown(new FaceDown(2, 2, Set.of(CardType.CREATURE), Set.of(), true, false));
    }

    /**
     * "Cloak [those cards]": each entering face down as a cloaked 2/2 creature with ward {2} (CR 701.58a), from
     * whichever zone {@code cards} names it in: "conjure a card into your hand. Cloak it" is
     * {@code new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CONJURE)).cloaked()}. Several from a library
     * are cloaked one at a time (CR 701.58e), and the step is a {@link StepKind#MANIFEST} step too.
     */
    public PutCardsOntoBattlefieldEffect cloaked() {
        return faceDown(new FaceDown(2, 2, Set.of(CardType.CREATURE), Set.of(), false, true));
    }

    private PutCardsOntoBattlefieldEffect faceDown(FaceDown faceDown) {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(faceDown, as.counter(), as.counters(), as.grants(), as.host(), as.exiledIfItLeaves(),
                        as.entryCounters(), as.tappedIf(), as.attacking(),
                        as.attackRestriction(), as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /** These cards each entering with {@code count} counters of that kind. */
    public PutCardsOntoBattlefieldEffect withCounters(CounterType counter, int count) {
        return withCounters(counter, new Fixed(count));
    }

    /**
     * These cards each entering with that many counters of that kind, the number worked out once as the effect is
     * applied (CR 608.2h).
     */
    public PutCardsOntoBattlefieldEffect withCounters(CounterType counter, DynamicAmount count) {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), counter, count, as.grants(), as.host(), as.exiledIfItLeaves(),
                        as.entryCounters(), as.tappedIf(), as.attacking(),
                        as.attackRestriction(), as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /** These cards each entering with these effects without a duration on it, each over {@code Subjects.target()}. */
    public PutCardsOntoBattlefieldEffect enteringWith(CardEffect... grants) {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), List.of(grants), as.host(),
                        as.exiledIfItLeaves(), as.entryCounters(), as.tappedIf(), as.attacking(),
                        as.attackRestriction(), as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /**
     * {@link #attachedTo(PermanentSubject)}, where a card that can't be attached to one of {@code hosts} stays where it is,
     * an Equipment too: "return Aura and/or Equipment cards to the battlefield attached to enchanted creature".
     */
    public PutCardsOntoBattlefieldEffect attachedOrLeftThere(PermanentSubject hosts) {
        return attachedTo(new AttachedTo(hosts, null, false, true));
    }

    /** These Aura or Equipment cards each entering attached to one of the permanents {@code hosts} names ({@link AttachedTo}). */
    public PutCardsOntoBattlefieldEffect attachedTo(PermanentSubject hosts) {
        return attachedTo(new AttachedTo(hosts, null, false, false));
    }

    /** These Aura cards each entering attached to one of the players {@code hosts} names ("attached to you"). */
    public PutCardsOntoBattlefieldEffect attachedTo(PlayerSubject hosts) {
        return attachedTo(new AttachedTo(null, hosts, false, false));
    }

    /** These Aura cards each entering attached to one of {@code hosts} alone ("only creatures can be enchanted this way"). */
    public PutCardsOntoBattlefieldEffect enchantingOnly(PermanentSubject hosts) {
        return attachedTo(new AttachedTo(hosts, null, true, false));
    }

    private PutCardsOntoBattlefieldEffect attachedTo(AttachedTo host) {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), as.grants(), host, as.exiledIfItLeaves(),
                        as.entryCounters(), as.tappedIf(), as.attacking(),
                        as.attackRestriction(), as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /**
     * These cards each gaining "if this permanent would leave the battlefield, exile it instead of putting it anywhere
     * else" as they enter ("It gains ..."; CR 614.1a).
     */
    public PutCardsOntoBattlefieldEffect exiledIfItLeaves() {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), as.grants(), as.host(), true,
                        as.entryCounters(), as.tappedIf(), as.attacking(),
                        as.attackRestriction(), as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /**
     * These cards each entering with {@code count} more counters of the kind {@code counter} if it enters as a
     * permanent of the type {@code ifEntersAs} (any permanent when {@code null}): "if it enters as a creature, it
     * enters with an additional +1/+1 counter on it", "with a vigilance counter and a lifelink counter on it".
     */
    public PutCardsOntoBattlefieldEffect withEntryCounter(CounterType counter, int count, CardType ifEntersAs) {
        EnteringAs as = enteringAs();
        List<EntryCounter> entryCounters = new ArrayList<>(as.entryCounters());
        entryCounters.add(new EntryCounter(counter, count, ifEntersAs));
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), as.grants(), as.host(),
                        as.exiledIfItLeaves(), entryCounters, as.tappedIf(), as.attacking(),
                        as.attackRestriction(), as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /**
     * These cards each entering tapped if it enters as a permanent of the type {@code type} ("if a land enters this
     * way, it enters tapped").
     */
    public PutCardsOntoBattlefieldEffect enteringTappedIf(CardType type) {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), as.grants(), as.host(),
                        as.exiledIfItLeaves(), as.entryCounters(), type, as.attacking(), as.attackRestriction(),
                        as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /**
     * These cards entering tapped and attacking ("return it to the battlefield tapped and attacking"): each one that
     * enters as a creature under the attacking player's control attacks the player, planeswalker or battle its
     * controller chooses as it enters (CR 508.4).
     */
    public PutCardsOntoBattlefieldEffect enteringTappedAndAttacking() {
        return enteringTapped().enteringAttacking();
    }

    /**
     * These cards entering attacking, untapped unless the effect says otherwise ("put it onto the battlefield
     * attacking"): each one that enters as a creature under the attacking player's control attacks the player,
     * planeswalker or battle its controller chooses as it enters (CR 508.4).
     */
    public PutCardsOntoBattlefieldEffect enteringAttacking() {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), as.grants(), as.host(),
                        as.exiledIfItLeaves(), as.entryCounters(), as.tappedIf(), true, as.attackRestriction(),
                        as.attackSide(), as.blocking(), as.countersIf(), as.transformed()));
    }

    /**
     * These cards entering attacking what {@code restriction} names, untapped unless the effect says otherwise ("tapped
     * and attacking that player or a planeswalker they control": {@code enteringTapped().attacking(...)}): the effect
     * specifies what each one attacks (CR 508.4), its controller choosing only among what the restriction leaves.
     */
    public PutCardsOntoBattlefieldEffect attacking(AttackTargetRestriction restriction) {
        EnteringAs as = enteringAs();
        return withEntering(
                new EnteringAs(as.faceDown(), as.counter(), as.counters(), as.grants(), as.host(),
                        as.exiledIfItLeaves(), as.entryCounters(), as.tappedIf(), true,
                        Objects.requireNonNull(restriction, "restriction"), null, as.blocking(), as.countersIf(), as.transformed()));
    }

    /**
     * These cards each entering with that many counters of that kind only if the card it enters as matches
     * {@code condition} ("if its mana cost contains {X}, it enters with a number of +1/+1 counters on it").
     */
    public PutCardsOntoBattlefieldEffect withCountersIf(CardPredicate condition, CounterType counter,
                                                        DynamicAmount count) {
        PutCardsOntoBattlefieldEffect put = withCounters(counter, count);
        return put.withEntering(put.entering().withCountersIf(Objects.requireNonNull(condition, "condition")));
    }

    /**
     * These cards entering blocking the attacking creature {@code attacker} names ("onto the battlefield blocking that
     * creature"): each was never declared as a blocker, and isn't blocking when that creature no longer attacks its
     * controller (CR 509.4, 509.4a).
     */
    public PutCardsOntoBattlefieldEffect enteringBlocking(PermanentSubject attacker) {
        return withEntering(enteringAs().withBlocking(new Blocking(attacker, null)));
    }

    private EnteringAs enteringAs() {
        return entering == null ? EnteringAs.NOTHING_ELSE : entering;
    }

    private PutCardsOntoBattlefieldEffect withEntering(EnteringAs enteringAs) {
        return new PutCardsOntoBattlefieldEffect(cards, tapped, controller, enteringAs, youPutThem);
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    @Override
    public TargetSpec targetSpec() {
        if (entering == null || entering.host() == null || !entering.host().declaresTarget()) {
            return cards.targetSpec();
        }
        return TargetSpec.benign(entering.host().players() != null
                ? TargetPredicates.player() : TargetPredicates.permanent());
    }

    @Override
    public PlayerRelation targetPlayerRelation() {
        return entering == null || entering.host() == null || entering.host().players() == null ? PlayerRelation.ANY
                : entering.host().players().targetRelation();
    }

    @Override
    public boolean targetsAllExiledCardsInAbility() {
        return cards instanceof CardSubject.TargetExiledCard target && !target.exiledWithSource();
    }
}
