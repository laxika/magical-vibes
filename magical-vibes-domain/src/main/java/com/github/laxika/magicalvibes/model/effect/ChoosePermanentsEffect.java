package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * "Choose a creature an opponent controls", "choose up to two creatures", "choose any number of creatures with
 * different powers": as the effect resolves its controller chooses among the permanents {@code candidates} names
 * (CR 608.2d); none of them is targeted. With no more candidates than must be chosen, all of them are, unasked.
 * "For each opponent, choose a nonland permanent that player controls" is {@link #oneForEach}: one choice for each
 * of those players in turn, among the candidates that player controls. "Each opponent chooses a nonland permanent they
 * control" is {@link #eachChoosesOne} (several each: {@link #eachChooses}, {@link #eachChoosesUpTo},
 * {@link #eachChoosesAnyNumber}): each of those players, in APNAP order and knowing the earlier choices, chooses
 * one of the candidates they control, and what all of them chose is the one CHOOSE step, so the following step acts on
 * all of it at once (CR 101.4); "each player chooses a creature" is {@link #eachChoosesOneOf}, each among all the
 * candidates, "each player chooses a nonland permanent they don't control" {@link #eachChoosesOneTheyDontControl}, and
 * {@link #startingWith}, {@link #eachMayChooseNone} and {@link #offeringEachOnce} give such a choice its first chooser,
 * its "may" / "up to one" and its "that hasn't been chosen this way". "Each player chooses from the lands they control a land of each basic land type" is
 * {@link #eachChoosesOneOfEach}, "each player chooses a party from among creatures they control" (up to one each of
 * Cleric, Rogue, Warrior and Wizard) {@link #eachChoosesUpToOneOfEach}: each player in turn makes one choice of their
 * own for each quality before the next player starts; "for each player, you choose from among the permanents that
 * player controls an artifact, a creature, an enchantment, and a planeswalker" is {@link #oneOfEachForEach}, the
 * controller making those choices for each player in turn; "choose a land of each basic land type" is {@link #oneOfEach},
 * and "for each different power among creatures on the battlefield, choose a creature with that power"
 * {@link #oneForEachDifferent}; "for each opponent, tap up to one untapped creature you
 * control" is {@link #upToOneOfThemForEach}, each choice made for that opponent. "One of them chosen at random" is
 * {@link #atRandom}: nobody is asked. "Target opponent chooses a creature they control" is {@link #chosenBy}: that player
 * makes the one choice, and this effect declares the player target the chooser names. "Choose three target permanents.
 * Destroy one of them at random" is {@link #atRandom} among {@code Subjects.allTargets()}: the targets are declared by
 * the spell or ability (its {@code target(...)} groups), this effect declares none, and the pick is among those still
 * legal as it resolves (CR 608.2b). "Choose two target creatures controlled by the same player. That player sacrifices
 * one of them" is {@link #exactly} one among {@code Subjects.allTargets()}, {@link #chosenBy} their controller
 * ({@code controllerOf(allTargets())}): with one target left legal, it is chosen unasked. "For each [option] vote, the
 * voter chooses a creature they control" and "for each [option] vote, choose a permanent owned by the voter" are
 * {@link #forEachVote}: one choice per vote of the resolution's last vote ({@code VoteEffect}), in the order the votes
 * were cast. "For each of those tokens, you may attach an Equipment you control to it" is {@link #upToOneForEachHost}:
 * one choice for each permanent its hosts name, of a candidate that could be attached to it and wasn't chosen for an
 * earlier one, recorded with what it was chosen for. "Choose any number of … and pay {2} for each of those" is
 * {@link #payingForEach}, and "for each creature,
 * its controller [does X] unless they pay" is {@link #eachChoosesWhichToPayFor}: each chooser offered only as many as
 * they could pay for, each paying once for all theirs after the last answer ({@link PaidFor}).
 *
 * <p>A CHOOSE step that pauses at its end on the choice: {@code Subjects.thisWay(StepKind.CHOOSE)} is what was chosen,
 * each once, for the steps after it; of several players' choices the step also keeps who chose what, so
 * {@code PutCountersEffect.placedByEachChooser()} has each put a counter on what they chose ("each player chooses a
 * nonland permanent and puts a doom counter on it"). A source whose choice is {@link #keptAs} a linked choice also keeps the one it chose
 * ("when the chosen creature leaves the battlefield"). One {@link #keptApart} is read as {@code thisWay(CHOOSE_APART)}
 * after a second choice of the same resolution ("choose a creature you control and an opponent").
 *
 * @param candidates among which permanents; nothing here is targeted
 * @param minimum    how many must be chosen, as far as there are that many
 * @param maximum    how many may be chosen; {@code null} for any number
 * @param different  the quality no two of the chosen share, or {@code null}; only with no minimum, or with one chosen
 *                   for each value of it ({@link #oneForEachDifferent})
 * @param label      what is chosen, for the prompt ("up to two creatures")
 * @param oneForEach for each of whom one that player controls is chosen; {@code null} for one choice among all
 * @param random     whether they are chosen at random, {@code maximum} of them
 * @param chooser    who makes the one choice; {@code null} for the controller
 * @param forEachVote for each vote of which option one is chosen, and by and about whom; {@code null} for none
 * @param attachableTo "an Equipment you control [that could be attached to it]": only the candidates that could be
 *                     attached to the one permanent this names as the choice is made (CR 701.3a), or, with
 *                     {@code oneForEachHost}, the permanents one is chosen for each of; {@code null} for no such
 *                     restriction
 * @param hostFor    "another permanent [every one of those Auras could enchant]": only the candidates every permanent
 *                   this names could be attached to, none of them a candidate itself; {@code null} for no such
 *                   restriction
 * @param triggeringSpellCouldTarget "[permanents] that spell could target": only the candidates the spell the trigger
 *                   event was about could target, as its controller would target them (CR 115.1)
 * @param purpose   what the instruction that makes the choice does with the chosen ones, which leaves out those it
 *                   can't be done to ({@link Purpose}); {@link Purpose#ANY} when it only chooses
 * @param sacrificer  who sacrifices the one chosen, when not the chooser ("sacrifice a land of an opponent's choice":
 *                   {@code Subjects.you()}, the opponent choosing): only the candidates that player controls and could
 *                   sacrifice are offered; {@code null} for the chooser, and always {@code null} unless
 *                   to {@link Purpose#SACRIFICE}
 * @param keptAs     the source permanent's linked choice the one chosen permanent is kept as, for the source's
 *                   ability linked to this one (CR 607.2d); {@code null} when the source keeps nothing
 * @param eachChoice how each of the {@code oneForEach} players makes their own choice, or, with no {@code chooser}, the
 *                   qualities the controller chooses one permanent for of each of those players'
 *                   ({@link #oneOfEachForEach}), or the controller's choice of up to one of the candidates for each of
 *                   them ({@link #upToOneOfThemForEach}); {@code null} otherwise
 * @param totalPowerAtMost "with total power 4 or less": the greatest total power of what one chooser chooses, a
 *                   negative power subtracting from it (Slaughter the Strong's ruling); {@code null} for no limit
 * @param hostForAny whether {@code hostFor} asks only that one of its permanents could be attached to a candidate, not
 *                   every one ("a Samurai you control" to attach one of those Equipment to)
 * @param recordedApart whether the step also records its choice as {@link StepKind#CHOOSE_APART}, which a later CHOOSE
 *                   step doesn't replace: the first of two choices a later step reads together
 * @param paidFor    what each chooser pays for each permanent they choose ({@link #payingForEach},
 *                   {@link #eachChoosesWhichToPayFor}); {@code null} for a choice that costs nothing
 * @param secret     whether the choice is secret until every chooser has made theirs ({@link #secretly})
 * @param oneForEachHost whether one of the candidates is chosen for each permanent {@code attachableTo} names, among
 *                   those that could be attached to it, no candidate for two of them ({@link #upToOneForEachHost})
 */
public record ChoosePermanentsEffect(PermanentSubject candidates, DynamicAmount minimum, DynamicAmount maximum,
                                     Different different, String label, PlayerSubject oneForEach,
                                     boolean random, PlayerSubject chooser, ForEachVote forEachVote,
                                     PermanentSubject attachableTo, PermanentSubject hostFor,
                                     boolean triggeringSpellCouldTarget, Purpose purpose,
                                     PlayerSubject sacrificer, LinkedChoice keptAs, EachChoice eachChoice,
                                     Integer totalPowerAtMost, boolean hostForAny, boolean recordedApart,
                                     PaidFor paidFor, boolean oneForEachHost, boolean secret)
        implements CardEffect {

    /** What the instruction that makes the choice does with the chosen permanents. */
    public enum Purpose {
        /** Nothing that limits the choice: "choose a creature", whatever a later instruction does to it. */
        ANY,
        /**
         * "[The chooser] sacrifices one of them", "you may sacrifice one of them": only the candidates the chooser could
         * sacrifice, those they control that can be sacrificed (CR 608.2d, 701.21a); the sacrifice is the following step
         * over {@code Subjects.thisWay(StepKind.CHOOSE)}.
         */
        SACRIFICE,
        /**
         * "Exile a creature you control", "each player exiles X permanents they control": only the candidates the
         * resolving spell or ability can exile (CR 608.2d), so not one protected from its controller's effects (A Good
         * Thing, a creature token under The Master, Multiplied); the exile is the following step over
         * {@code Subjects.thisWay(StepKind.CHOOSE)}. "Choose a creature. Exile it" is {@link #ANY}: choosing is an
         * instruction of its own there.
         */
        EXILE,
        /**
         * "Exile another artifact you control until this leaves the battlefield": as {@link #EXILE}, and nothing is
         * chosen once the source has left the battlefield, as nothing would be exiled then (CR 610.3b). One that
         * phased out hasn't left.
         */
        EXILE_UNTIL_SOURCE_LEAVES,
        /**
         * "You destroy four lands you control", "destroy the creature with the least power. If two or more creatures are
         * tied, you choose one of them": only the candidates without indestructible (CR 608.2d, 702.12b; Burning of
         * Xinye's and Drop of Honey's rulings); the destruction is the following step over
         * {@code Subjects.thisWay(StepKind.CHOOSE)}. "Choose a land of each basic land type, then destroy those lands"
         * is {@link #ANY}.
         */
        DESTROY
    }

    /**
     * "… and pay [ransom] for each of those": what a chooser pays for each permanent they choose. Each chooser may
     * choose only as many as they could pay for (CR 118.3): a plain mana cost as many times as their mana pool and the
     * mana they could still make pay it, or life no more than their life total, none while they can't lose life
     * (CR 119.4, 119.8), every one at 0 life; read as that chooser is asked. Choosing a mana payment is asking for one,
     * so the chooser may activate mana abilities while asked (CR 605.3a), and their answer must be one their mana pool
     * then pays. After the last chooser answered, each pays for all they chose at once, one payment each, in the order
     * they chose (CR 101.4); a chooser who can't pay then pays nothing and what they chose isn't paid for (CR 118.3).
     * The CHOOSE step is what was paid for, with who chose it; its {@code amountByPlayer} is how many of the
     * permanents each chooser was asked about they didn't pay for, counted as they were asked
     * ({@code AmountThisWay.notPaidFor()}).
     *
     * @param ransom        what is paid for each chosen permanent: a plain mana cost ({@link PayManaCost} with only a
     *                      mana cost) or life ({@link PayLifeCost}, read as the effect resolves: "X life")
     * @param eachAskedAbout whether the choice is the question "for each [object] … unless they pay" asks about every
     *                      one of the chooser's objects rather than a choice among permanents, so a permanent that
     *                      can't be chosen is asked about too
     */
    public record PaidFor(CostEffect ransom, boolean eachAskedAbout) {

        public PaidFor {
            Objects.requireNonNull(ransom, "ransom");
            boolean plainMana = ransom instanceof PayManaCost mana && mana.manaCost() != null
                    && mana.genericReduction() == null && mana.genericIncrease() == null
                    && !mana.forCumulativeUpkeep() && mana.lifeAmount() == 0 && !mana.useSourceManaCost()
                    && !mana.announcedX() && !mana.useTriggeringSpellManaCost() && mana.timesPaid() == null
                    && !mana.useObjectManaCost() && !mana.manaCost().contains("X");
            if (!plainMana && !(ransom instanceof PayLifeCost)) {
                throw new IllegalArgumentException("Paid for each chosen permanent: a plain mana cost or life, not "
                        + ransom);
            }
        }

        /** Whether the ransom is mana, so the chooser may activate mana abilities while asked (CR 605.3a). */
        public boolean mana() {
            return ransom instanceof PayManaCost;
        }
    }

    /**
     * How each of several players makes their own choice ({@link #eachChoosesOne}, {@link #eachChoosesOneOf},
     * {@link #eachChoosesOneTheyDontControl}): among the candidates they control, among all of them or among those
     * they don't control, and who chooses first. Each knows the earlier choices (CR 101.4b); a player may choose a
     * permanent another already chose, unless it is {@code offeredOnce}.
     *
     * @param among       among which of the candidates each chooses
     * @param first       who chooses first; the others follow in turn order
     * @param each        the qualities each player chooses one permanent for, one after another, before the next
     *                    player starts ({@link #eachChoosesOneOfEach}); empty for one choice per player
     * @param offeredOnce whether a permanent chosen before isn't offered again ({@link #offeringEachOnce}): for the
     *                    next quality, or to a later chooser ("that hasn't been chosen this way"); otherwise one with
     *                    several of the qualities may be chosen for each
     * @param inFull      whether each player chooses a different permanent for every quality or none at all
     *                    ({@link #inFullOrNotAtAll}): only a permanent that leaves one for each later quality is
     *                    offered, and a player who couldn't choose one for each chooses none
     * @param tieBreak    whether each player chooses only to break a tie ({@link #breakingTies}): a player's lone
     *                    candidate is "the one", not chosen, so it is theirs even if it can't be chosen
     * @param handToo     whether each player is also offered the cards in their own hand
     *                    ({@link #andCardsInTheirHand}): "permanents they control and/or cards from their hand"
     * @param asManyAsPossible whether each player chooses a different permanent for as many of the qualities as they can
     *                    ({@link #asManyAsPossible}): only a permanent whose choice leaves one for the most of the later
     *                    qualities is offered
     * @param countedForEach whether how many each chooses is counted for that player ({@link #countedForEachChooser})
     */
    public record EachChoice(Among among, FirstChooser first, List<Each> each, boolean offeredOnce, boolean inFull,
                             boolean tieBreak, boolean handToo, boolean asManyAsPossible, boolean countedForEach) {

        public EachChoice {
            Objects.requireNonNull(among, "among");
            Objects.requireNonNull(first, "first");
            each = List.copyOf(each);
            if (offeredOnce && each.isEmpty() && among == Among.OWN) {
                throw new IllegalArgumentException("Only a choice for each of several qualities, or among permanents"
                        + " other players may choose too, offers a permanent again");
            }
            if (among == Among.NOT_OWN && !each.isEmpty()) {
                throw new IllegalArgumentException("One of each quality is chosen among a player's own permanents, or"
                        + " all of them");
            }
            if (inFull && (each.isEmpty() || !offeredOnce)) {
                throw new IllegalArgumentException("Only a choice of a different permanent for each quality is made"
                        + " in full or not at all");
            }
            if (asManyAsPossible && (each.isEmpty() || among != Among.OWN || !offeredOnce || inFull)) {
                throw new IllegalArgumentException("Only a player's choice of a different one of their own permanents"
                        + " for each quality is of as many as possible");
            }
            if (tieBreak && !each.isEmpty()) {
                throw new IllegalArgumentException("Only one choice per player breaks a tie");
            }
            if (handToo && (among != Among.OWN || !each.isEmpty() || tieBreak)) {
                throw new IllegalArgumentException("Only a player's one choice among their own permanents takes in"
                        + " their hand");
            }
        }

        public EachChoice(Among among, FirstChooser first, List<Each> each, boolean offeredOnce, boolean inFull,
                          boolean tieBreak) {
            this(among, first, each, offeredOnce, inFull, tieBreak, false, false, false);
        }

        public EachChoice(Among among, FirstChooser first, List<Each> each, boolean offeredOnce) {
            this(among, first, each, offeredOnce, false, false);
        }

        /** One choice per player, of no particular quality. */
        public EachChoice(Among among, FirstChooser first) {
            this(among, first, List.of(), false);
        }
    }

    /**
     * Among which of the candidates each of several players chooses: those they control ("each player chooses a
     * creature they control"), all of them ("each player chooses a creature"), or those they don't control ("each
     * player chooses a nonland permanent they don't control").
     */
    public enum Among {
        OWN,
        ALL,
        NOT_OWN;

        /** Whether {@code chooserId} may choose a candidate {@code controllerId} controls. */
        public boolean offers(UUID chooserId, UUID controllerId) {
            return switch (this) {
                case OWN -> chooserId.equals(controllerId);
                case ALL -> true;
                case NOT_OWN -> !chooserId.equals(controllerId);
            };
        }
    }

    /**
     * One of the qualities each player chooses a permanent for ("a Plains", "a Cleric"): only the candidates matching
     * {@code filter} are offered for it.
     *
     * @param filter which candidates have the quality, read as the choice is made
     * @param label  what the prompt calls it ("a Plains")
     */
    public record Each(PermanentPredicate filter, String label) {

        public Each {
            Objects.requireNonNull(filter, "filter");
            Objects.requireNonNull(label, "label");
        }

        /**
         * One quality for each of {@code subtypes}, in that order ("a land of each basic land type": {@code
         * CardSubtype.basicLandTypes()}; a party: Cleric, Rogue, Warrior and Wizard), a permanent having it as it
         * has the subtype then.
         */
        public static Each[] ofSubtypes(List<CardSubtype> subtypes) {
            return subtypes.stream()
                    .map(subtype -> new Each(new PermanentHasSubtypePredicate(subtype),
                            ("AEIOU".indexOf(subtype.getDisplayName().charAt(0)) >= 0 ? "an " : "a ")
                                    + subtype.getDisplayName()))
                    .toArray(Each[]::new);
        }

        /**
         * One quality for each of {@code types}, in that order ("an artifact, a creature, an enchantment, and a land",
         * Cataclysm; "a permanent of each permanent type"), a permanent having it as it has the card type then.
         */
        public static Each[] ofCardTypes(List<CardType> types) {
            return types.stream()
                    .map(type -> {
                        String name = type.name().toLowerCase();
                        return new Each(new PermanentHasCardTypePredicate(type),
                                ("aeiou".indexOf(name.charAt(0)) >= 0 ? "an " : "a ") + name);
                    })
                    .toArray(Each[]::new);
        }
    }

    /**
     * Who of several players chooses first, the rest following in turn order: the active player (APNAP order,
     * CR 101.4), "starting with you", "starting with the next opponent in turn order".
     */
    public enum FirstChooser {
        ACTIVE_PLAYER,
        YOU,
        NEXT_OPPONENT;

        /**
         * {@code players} (in APNAP order, CR 101.4) in the order this first chooser gives them: as they are for the
         * active player, else in turn order ({@code turnOrder}) from {@code controllerId} or from the player after
         * them.
         */
        public List<UUID> order(List<UUID> players, List<UUID> turnOrder, UUID controllerId) {
            int controllerIndex = turnOrder.indexOf(controllerId);
            if (this == ACTIVE_PLAYER || controllerIndex < 0) {
                return players;
            }
            int start = this == YOU ? controllerIndex : (controllerIndex + 1) % turnOrder.size();
            List<UUID> ordered = new ArrayList<>();
            for (int i = 0; i < turnOrder.size(); i++) {
                UUID playerId = turnOrder.get((start + i) % turnOrder.size());
                if (players.contains(playerId)) {
                    ordered.add(playerId);
                }
            }
            return ordered;
        }
    }

    /**
     * One choice of one candidate for each vote for {@code option} in the most recent vote of the same resolution
     * ({@code StepOutcome.votes()}), in the order the votes were cast (CR 701.38a; a player's several votes together,
     * CR 701.38d), among the candidates that vote's voter controls or owns; the voter makes it when {@code byVoter},
     * else the effect's controller. A choice with one candidate is made unasked (CR 608.2d); the same permanent may be
     * chosen for two votes, and is chosen once.
     *
     * @param option   the word voted for
     * @param relation whether the candidates are those the voter controls or owns
     * @param byVoter  whether the voter chooses ("the voter chooses a creature they control") rather than you
     */
    public record ForEachVote(String option, VoterRelation relation, boolean byVoter) {

        public ForEachVote {
            Objects.requireNonNull(option, "option");
            Objects.requireNonNull(relation, "relation");
        }
    }

    /** Which of the candidates are a voter's: those they control, or those they own. */
    public enum VoterRelation {
        CONTROLS,
        OWNS
    }

    /**
     * "With different powers", "with different mana values", "with different names": of several with different names each
     * has a name (CR 201.2b).
     */
    public enum Different {
        POWER("powers"),
        MANA_VALUE("mana values"),
        NAME("names");

        private final String plural;

        Different(String plural) {
            this.plural = plural;
        }

        public String plural() {
            return plural;
        }
    }

    public ChoosePermanentsEffect {
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(minimum, "minimum");
        Objects.requireNonNull(label, "label");
        if (candidates.declaresTarget() && !(candidates instanceof PermanentSubject.AllTargets)) {
            throw new IllegalArgumentException("A permanent chosen as the effect resolves is no target: " + candidates);
        }
        if (different != null && !minimum.equals(new Fixed(0)) && !(minimum.equals(new Fixed(1))
                && minimum.equals(maximum) && chooser == null && purpose == Purpose.ANY && keptAs == null)) {
            throw new IllegalArgumentException("Permanents with different qualities are any number, or one for each of"
                    + " your choosing: " + minimum);
        }
        if (oneForEach != null && (different != null || random
                || eachChoice == null && (!(minimum.equals(new Fixed(0)) || minimum.equals(new Fixed(1)))
                || !new Fixed(1).equals(maximum))
                || oneForEach.declaresTarget())) {
            throw new IllegalArgumentException("One is chosen for each of players who are no target: " + oneForEach);
        }
        if (random && (different != null || maximum == null)) {
            throw new IllegalArgumentException("A number of permanents is chosen at random: " + maximum);
        }
        if (chooser != null && (oneForEach != null && !oneForEach.equals(chooser) || random)) {
            throw new IllegalArgumentException("Only the one choice among all is made by another player: " + chooser);
        }
        if (forEachVote != null && (oneForEach != null || chooser != null || different != null || random
                || !minimum.equals(new Fixed(1)) || !new Fixed(1).equals(maximum))) {
            throw new IllegalArgumentException("One is chosen for each vote, by the voter or by you: " + forEachVote);
        }
        if ((attachableTo != null && attachableTo.declaresTarget() && !(attachableTo instanceof PermanentSubject.Target))
                || (hostFor != null && hostFor.declaresTarget() && !(hostFor instanceof PermanentSubject.Target))) {
            throw new IllegalArgumentException("An attach restriction names its permanents without targeting them");
        }
        if (sacrificer != null && (purpose != Purpose.SACRIFICE || oneForEach != null || sacrificer.declaresTarget())) {
            throw new IllegalArgumentException("One choice to sacrifice names its sacrificer, no target: "
                    + sacrificer);
        }
        if (eachChoice != null && (oneForEach == null || chooser != null && !oneForEach.equals(chooser)
                || chooser == null && (eachChoice.first() != FirstChooser.ACTIVE_PLAYER
                || (eachChoice.each().isEmpty()
                ? eachChoice.among() != Among.ALL || !eachChoice.offeredOnce() || !minimum.equals(new Fixed(0))
                : eachChoice.offeredOnce())))) {
            throw new IllegalArgumentException("Each of the players chooses their own, or you choose one of each"
                    + " quality, or up to one of the candidates, for each of them: " + eachChoice);
        }
        if (totalPowerAtMost != null && (random || forEachVote != null || different != null)) {
            throw new IllegalArgumentException("A total power limit is on one chooser's own choice: "
                    + totalPowerAtMost);
        }
        if (keptAs != null && (oneForEach != null || forEachVote != null || !new Fixed(1).equals(maximum))) {
            throw new IllegalArgumentException("Only one choice of one permanent is kept by the source: " + keptAs);
        }
        if (oneForEachHost && (attachableTo == null || oneForEach != null || forEachVote != null || random
                || chooser != null || different != null || purpose != Purpose.ANY || keptAs != null || eachChoice != null
                || totalPowerAtMost != null || paidFor != null || !new Fixed(1).equals(maximum))) {
            throw new IllegalArgumentException("One of the candidates is chosen for each of the hosts: " + attachableTo);
        }
        if (secret && (chooser == null && oneForEach != null || forEachVote != null || random || keptAs != null
                || paidFor != null || eachChoice != null && eachChoice.handToo())) {
            throw new IllegalArgumentException("Only one player's choice or a choice each of several players makes is"
                    + " secret");
        }
        if (hostForAny && hostFor == null) {
            throw new IllegalArgumentException("Only a host for some attachments is a host for one of them");
        }
        if (paidFor != null && (random || forEachVote != null || different != null || purpose != Purpose.ANY || keptAs != null
                || totalPowerAtMost != null || !minimum.equals(new Fixed(0)) || maximum != null
                || eachChoice != null && (!eachChoice.each().isEmpty() || eachChoice.among() != Among.OWN)
                || oneForEach != null && eachChoice == null)) {
            throw new IllegalArgumentException("Any number of permanents, each chooser's own or the one chooser's, "
                    + "are chosen to be paid for: " + paidFor);
        }
    }

    public ChoosePermanentsEffect(PermanentSubject candidates, DynamicAmount minimum, DynamicAmount maximum,
                                  Different different, String label, PlayerSubject oneForEach,
                                  boolean random, PlayerSubject chooser, ForEachVote forEachVote,
                                  PermanentSubject attachableTo, PermanentSubject hostFor,
                                  boolean triggeringSpellCouldTarget, Purpose purpose,
                                  PlayerSubject sacrificer, LinkedChoice keptAs, EachChoice eachChoice,
                                  Integer totalPowerAtMost, boolean hostForAny, boolean recordedApart) {
        this(candidates, minimum, maximum, different, label, oneForEach, random, chooser, forEachVote, attachableTo,
                hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs, eachChoice, totalPowerAtMost,
                hostForAny, recordedApart, null, false, false);
    }

    public ChoosePermanentsEffect(PermanentSubject candidates, DynamicAmount minimum, DynamicAmount maximum,
                                  Different different, String label, PlayerSubject oneForEach,
                                  boolean random, PlayerSubject chooser) {
        this(candidates, minimum, maximum, different, label, oneForEach, random, chooser, null, null, null, false, Purpose.ANY,
                null, null, null, null, false, false);
    }

    /** "Target opponent chooses …" declares that player target; the candidates never declare one. */
    @Override
    public TargetSpec targetSpec() {
        return chooser != null && chooser.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }

    /** The controller's one choice among all the candidates. */
    public ChoosePermanentsEffect(PermanentSubject candidates, DynamicAmount minimum, DynamicAmount maximum,
                                  Different different, String label) {
        this(candidates, minimum, maximum, different, label, null, false, null);
    }

    /** "For each [of players], choose [one of candidates] that player controls." */
    public static ChoosePermanentsEffect oneForEach(PlayerSubject players, PermanentSubject candidates,
                                                    String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(1), new Fixed(1), null, label,
                Objects.requireNonNull(players, "players"), false, null);
    }

    /**
     * "For each [of players], [destroy] up to one [of candidates] that player controls": as {@link #oneForEach}, but
     * the controller may choose none for a player, and is asked about each player even when that player controls only
     * one candidate. Nothing is targeted.
     */
    public static ChoosePermanentsEffect upToOneForEach(PlayerSubject players, PermanentSubject candidates,
                                                        String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(0), new Fixed(1), null, label,
                Objects.requireNonNull(players, "players"), false, null);
    }

    /**
     * "For each opponent, tap up to one untapped creature you control" (Nihiloor): for each of {@code players}, in
     * APNAP order, the controller may choose one of the candidates, whoever controls it, not one chosen for an earlier
     * player, asked even about one. The CHOOSE step is what was chosen, each choice naming the player it was chosen
     * for ({@link com.github.laxika.magicalvibes.model.StepOutcome.Choice#forId()}). Nothing is targeted.
     *
     * @param label what is chosen for each player, for the prompts ("an untapped creature you control")
     */
    public static ChoosePermanentsEffect upToOneOfThemForEach(PlayerSubject players, PermanentSubject candidates,
                                                              String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(0), new Fixed(1), null, label,
                Objects.requireNonNull(players, "players"), false, null, null, null, null, false, Purpose.ANY, null, null,
                new EachChoice(Among.ALL, FirstChooser.ACTIVE_PLAYER, List.of(), true), null, false, false);
    }

    /**
     * "For each of those tokens, you may attach an Equipment you control to it" (Reckless Crew, Goldwardens' Gambit;
     * "attach an Equipment you control to it", Nahiri): for each permanent {@code hosts} names, in turn, the controller
     * may choose one of the candidates that could be attached to it (CR 701.3a), not one chosen for an earlier host
     * ("you can't have more than one Equipment become attached to the same token", and each Equipment is attached to
     * one: Reckless Crew's and Goldwardens' Gambit's rulings), asked even about one. The CHOOSE step is what was chosen,
     * each choice naming the host it was chosen for ({@link com.github.laxika.magicalvibes.model.StepOutcome.Choice#forId()}),
     * for the attach verb's {@code eachChosenToItsHost()} to attach them all at once.
     *
     * @param label what is chosen for each host, for the prompts ("an Equipment you control")
     */
    public static ChoosePermanentsEffect upToOneForEachHost(PermanentSubject hosts, PermanentSubject candidates,
                                                            String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(0), new Fixed(1), null, label, null, false, null, null,
                Objects.requireNonNull(hosts, "hosts"), null, false, Purpose.ANY, null, null, null, null, false, false,
                null, true, false);
    }

    /**
     * "Each [of players] chooses [one of candidates] they control": every one of them chooses their own, in APNAP order,
     * before anything is done with the choices (CR 101.4); a player with one candidate chooses it unasked, one with
     * none chooses nothing.
     */
    public static ChoosePermanentsEffect eachChoosesOne(PlayerSubject players, PermanentSubject candidates,
                                                        String label) {
        return eachChooses(players, candidates, label, Among.OWN);
    }

    /**
     * "Each [of players] chooses [one of candidates]" ("each player chooses a creature", "each player chooses a creature
     * you don't control"): as {@link #eachChoosesOne}, each among all the candidates, whoever controls them. The same
     * permanent may be chosen by two players, and is chosen once.
     */
    public static ChoosePermanentsEffect eachChoosesOneOf(PlayerSubject players, PermanentSubject candidates,
                                                          String label) {
        return eachChooses(players, candidates, label, Among.ALL);
    }

    /**
     * "Each player chooses a nonland permanent they don't control": as {@link #eachChoosesOneOf}, each among the
     * candidates another player controls. "That hasn't been chosen this way" is {@link #offeringEachOnce}.
     */
    public static ChoosePermanentsEffect eachChoosesOneTheyDontControl(PlayerSubject players,
                                                                       PermanentSubject candidates, String label) {
        return eachChooses(players, candidates, label, Among.NOT_OWN);
    }

    /**
     * "Each [of players] chooses [count] [of candidates] they control" ("each player chooses six lands they control"):
     * as {@link #eachChoosesOne}, each choosing {@code count} of their own, or all of them unasked when they have no
     * more.
     */
    public static ChoosePermanentsEffect eachChooses(PlayerSubject players, int count, PermanentSubject candidates,
                                                     String label) {
        return eachChooses(players, new Fixed(count), candidates, label);
    }

    /**
     * "Each player chooses a number of lands they control equal to the number of lands controlled by the player who
     * controls the fewest" (Balance): as {@link #eachChooses(PlayerSubject, int, PermanentSubject, String)}, the count
     * read as the effect resolves, before anyone chooses (a {@code LeastAmongPlayers} amount).
     */
    public static ChoosePermanentsEffect eachChooses(PlayerSubject players, DynamicAmount count,
                                                     PermanentSubject candidates, String label) {
        Objects.requireNonNull(count, "count");
        return eachChooses(players, candidates, label, Among.OWN, count, count);
    }

    /**
     * The same choice by each player with the number of permanents counted for each of them: an amount of "permanents you
     * control" counts that player's own, and a step result read for each player is theirs ("each player sacrifices half
     * the creatures they control", "for each creature they didn't pay for").
     */
    public ChoosePermanentsEffect countedForEachChooser() {
        requireEachChoice();
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                new EachChoice(eachChoice.among(), eachChoice.first(), eachChoice.each(), eachChoice.offeredOnce(),
                        eachChoice.inFull(), eachChoice.tieBreak(), eachChoice.handToo(), eachChoice.asManyAsPossible(),
                        true),
                totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * "Each [of players] chooses up to [count] [of candidates] they control": as {@link #eachChoosesOne}, each asked
     * how many of their own, none to {@code count}.
     */
    public static ChoosePermanentsEffect eachChoosesUpTo(PlayerSubject players, int count, PermanentSubject candidates,
                                                         String label) {
        return eachChooses(players, candidates, label, Among.OWN, new Fixed(0), new Fixed(count));
    }

    /**
     * "Each [of players] chooses up to [count] [of candidates]" ("that player chooses up to two Plains"): as
     * {@link #eachChoosesUpTo}, each among all the candidates, whoever controls them. The same permanent may be chosen
     * by two players, and is chosen once.
     */
    public static ChoosePermanentsEffect eachChoosesUpToOf(PlayerSubject players, DynamicAmount count,
                                                           PermanentSubject candidates, String label) {
        return eachChooses(players, candidates, label, Among.ALL, new Fixed(0),
                Objects.requireNonNull(count, "count"));
    }

    /**
     * "Each [of players] chooses one or two [of candidates] they control": as {@link #eachChoosesOne}, each choosing at
     * least {@code least} and at most {@code most} of their own, or all of them unasked when they have no more than
     * {@code least}. The step keeps each chooser's choices in the order they made them, so a later step reads "the
     * first creature they chose" as {@code Subjects.nthChosenByEach(1)} and "the power of the second creature they
     * chose" as {@code NthChosenPower(2)} (Human-Time Lord Meta-Crisis).
     */
    public static ChoosePermanentsEffect eachChoosesBetween(PlayerSubject players, int least, int most,
                                                            PermanentSubject candidates, String label) {
        if (least < 0 || most < Math.max(1, least)) {
            throw new IllegalArgumentException("Each chooses between " + least + " and " + most);
        }
        return eachChooses(players, candidates, label, Among.OWN, new Fixed(least), new Fixed(most));
    }

    /**
     * "Each [of players] chooses any number of [candidates] they control": as {@link #eachChoosesOne}, each asked
     * which of their own, if any.
     */
    public static ChoosePermanentsEffect eachChoosesAnyNumber(PlayerSubject players, PermanentSubject candidates,
                                                              String label) {
        return eachChooses(players, candidates, label, Among.OWN, new Fixed(0), null);
    }

    /**
     * "For each [of objects], its controller [does X] unless they pay [ransom]" (Killing Wave, Fade Away): each of
     * {@code players} with any of the objects, in APNAP order and knowing the earlier choices (CR 101.4), chooses at
     * once which of their own to pay for, any number of them no more than they could pay for, and then every one pays
     * for all theirs at once ({@link PaidFor}). Every one of their objects is asked about, one that can't be chosen
     * too. The step after it acts on the rest: "sacrifices it" is {@code SacrificeSelfEffect} over
     * {@code except(objects, thisWay(CHOOSE))} by {@code players}; "sacrifices a permanent" for each unpaid one
     * counts them with {@code AmountThisWay.notPaidFor()}, fixed as they were asked.
     *
     * @param label what is chosen, for the prompt ("creatures")
     */
    public static ChoosePermanentsEffect eachChoosesWhichToPayFor(PlayerSubject players, PermanentSubject objects,
                                                                  CostEffect ransom, String label) {
        ChoosePermanentsEffect each = eachChoosesAnyNumber(players, objects, label);
        return each.paying(new PaidFor(ransom, true));
    }

    /**
     * The same choice of any number, the chooser paying {@code ransom} for each permanent they choose ("you may choose
     * any number of other creatures that spell could target and pay {2} for each of those creatures", Feather,
     * Radiant Arbiter): as many as they could pay for, paid at once after the choice ({@link PaidFor}).
     */
    public ChoosePermanentsEffect payingForEach(CostEffect ransom) {
        return paying(new PaidFor(ransom, false));
    }

    private ChoosePermanentsEffect paying(PaidFor payment) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                eachChoice, totalPowerAtMost, hostForAny, recordedApart, payment, oneForEachHost, secret);
    }

    /**
     * "Each player chooses from the lands they control a land of each basic land type": each of {@code players}, in
     * APNAP order and knowing the earlier choices (CR 101.4), chooses one of the candidates they control for each
     * quality of {@code each} in turn, a quality with one candidate taken unasked, before the next player starts; all
     * they chose is the one CHOOSE step. A permanent with several of the qualities may be chosen for each of them
     * (Global Ruin's and Planar Overlay's rulings: a dual land may be chosen as both its types), and is chosen once.
     *
     * @param label what all the choices are, for the prompts ("a land of each basic land type")
     */
    public static ChoosePermanentsEffect eachChoosesOneOfEach(PlayerSubject players, PermanentSubject candidates,
                                                              String label, Each... each) {
        return eachChoosesOfEach(players, candidates, label, new Fixed(1), each);
    }

    /**
     * "Each player chooses a party from among creatures they control" (up to one each of Cleric, Rogue, Warrior and
     * Wizard): as {@link #eachChoosesOneOfEach}, each player asked for each quality, even about one candidate, and
     * free to choose none for it.
     */
    public static ChoosePermanentsEffect eachChoosesUpToOneOfEach(PlayerSubject players, PermanentSubject candidates,
                                                                  String label, Each... each) {
        return eachChoosesOfEach(players, candidates, label, new Fixed(0), each);
    }

    /**
     * "For each player, you choose from among the permanents that player controls an artifact, a creature, an
     * enchantment, and a planeswalker" (Tragic Arrogance): as {@link #eachChoosesOneOfEach}, the controller choosing
     * one of each quality among each of {@code players}' permanents in turn, in APNAP order, a quality with one
     * candidate taken unasked; a permanent with several of the qualities may be chosen for each of them.
     */
    public static ChoosePermanentsEffect oneOfEachForEach(PlayerSubject players, PermanentSubject candidates,
                                                          String label, Each... each) {
        Objects.requireNonNull(players, "players");
        if (each.length == 0) {
            throw new IllegalArgumentException("One of each of no quality is no choice");
        }
        return new ChoosePermanentsEffect(candidates, new Fixed(1), new Fixed(1), null, label, players, false,
                null, null, null, null, false, Purpose.ANY, null, null,
                new EachChoice(Among.OWN, FirstChooser.ACTIVE_PLAYER, List.of(each), false), null, false, false);
    }

    /**
     * "Choose a land of each basic land type" (Sundering Titan): the controller chooses one of the candidates, whoever
     * controls it, for each quality of {@code each} in turn, a quality with one candidate taken unasked. A permanent with
     * several of the qualities may be chosen for each of them, and is chosen once.
     *
     * @param label what all the choices are, for the prompts ("a land of each basic land type")
     */
    public static ChoosePermanentsEffect oneOfEach(PermanentSubject candidates, String label, Each... each) {
        return eachChoosesOfEach(Subjects.you(), candidates, label, new Fixed(1), Among.ALL, each);
    }

    /**
     * "For each different power among creatures on the battlefield, choose a creature with that power" (Celestial
     * Judgment): the controller chooses one of the candidates for each value of {@code quality} among them, from the
     * least, a value only one candidate has taken unasked.
     *
     * @param label what is chosen for each value, for the prompts ("a creature")
     */
    public static ChoosePermanentsEffect oneForEachDifferent(Different quality, PermanentSubject candidates,
                                                             String label) {
        if (quality == Different.NAME) {
            throw new IllegalArgumentException("A name has no order to go through");
        }
        return new ChoosePermanentsEffect(candidates, new Fixed(1), new Fixed(1),
                Objects.requireNonNull(quality, "quality"), label);
    }

    private static ChoosePermanentsEffect eachChoosesOfEach(PlayerSubject players, PermanentSubject candidates,
                                                            String label, DynamicAmount minimum, Each... each) {
        return eachChoosesOfEach(players, candidates, label, minimum, Among.OWN, each);
    }

    private static ChoosePermanentsEffect eachChoosesOfEach(PlayerSubject players, PermanentSubject candidates,
                                                            String label, DynamicAmount minimum, Among among,
                                                            Each... each) {
        Objects.requireNonNull(players, "players");
        if (each.length == 0) {
            throw new IllegalArgumentException("One of each of no quality is no choice");
        }
        return new ChoosePermanentsEffect(candidates, minimum, new Fixed(1), null, label, players, false,
                players, null, null, null, false, Purpose.ANY, null, null,
                new EachChoice(among, FirstChooser.ACTIVE_PLAYER, List.of(each), false), null, false, false);
    }

    /**
     * The same choice of one of each quality, a permanent chosen for one quality no longer offered for the next: "a
     * party", where a creature with several of the party's creature types is the party member for only one of them
     * (CR 700.8b). Of a choice each player makes among permanents others may choose too, one an earlier chooser chose
     * is no longer offered to a later one: "each other player chooses a nonland permanent they don't control that
     * hasn't been chosen this way".
     */
    public ChoosePermanentsEffect offeringEachOnce() {
        requireEachChoice();
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                new EachChoice(eachChoice.among(), eachChoice.first(), eachChoice.each(), true,
                        eachChoice.inFull(), eachChoice.tieBreak(), eachChoice.handToo(), eachChoice.asManyAsPossible(),
                        eachChoice.countedForEach()),
                totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The choice of one of each quality ({@link #eachChoosesOneOfEach}) as one cost, paid in full or not at all
     * ("you may exile a Human you control and an artifact you control. If you do, …": the exile is a cost paid as
     * the ability resolves, CR 118.12, and a cost can't be paid without the resources to pay it fully, CR 118.3):
     * each player chooses a different permanent for each quality, only a permanent that leaves one for each later
     * quality offered (a choice that would make the rest impossible is no option, CR 608.2d), or none at all when
     * they couldn't choose one for each. A quality with one candidate left is taken unasked.
     */
    public ChoosePermanentsEffect inFullOrNotAtAll() {
        if (!chosenByEach() || qualities().isEmpty() || eachChoice.among() != Among.OWN) {
            throw new IllegalStateException("Only a player's own choice of one of each quality is made in full: "
                    + this);
        }
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                new EachChoice(eachChoice.among(), eachChoice.first(), eachChoice.each(), true, true,
                        eachChoice.tieBreak(), eachChoice.handToo(), eachChoice.asManyAsPossible(),
                        eachChoice.countedForEach()),
                totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The choice of one of each quality ({@link #eachChoosesOneOfEach}) by which each player does as much of "sacrifices
     * an artifact, a creature, an enchantment, a land, and a planeswalker" as possible (CR 609.3; Release's ruling: "each
     * player must sacrifice as close to five permanents as possible"): each player chooses a different permanent for
     * each quality, only one whose choice leaves a permanent for the most of the later qualities offered. "A creature
     * and a planeswalker" (To the Slaughter's ruling) is the same.
     */
    public ChoosePermanentsEffect asManyAsPossible() {
        requireEachChoice();
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                new EachChoice(eachChoice.among(), eachChoice.first(), eachChoice.each(), true, eachChoice.inFull(),
                        eachChoice.tieBreak(), eachChoice.handToo(), true, eachChoice.countedForEach()),
                totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice made secretly ("you and target opponent each secretly choose a creature that player controls. Then
     * those choices are revealed", "secretly choose a creature or planeswalker they control"): no line of the log says
     * what was chosen before every chooser has made their choice. Of several players' choices the log then reveals who
     * chose what; one player's stays out of the log, which says only that they chose.
     */
    public ChoosePermanentsEffect secretly() {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                eachChoice, totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, true);
    }

    private static ChoosePermanentsEffect eachChooses(PlayerSubject players, PermanentSubject candidates,
                                                      String label, Among among) {
        return eachChooses(players, candidates, label, among, new Fixed(1), new Fixed(1));
    }

    private static ChoosePermanentsEffect eachChooses(PlayerSubject players, PermanentSubject candidates,
                                                      String label, Among among, DynamicAmount minimum,
                                                      DynamicAmount maximum) {
        Objects.requireNonNull(players, "players");
        return new ChoosePermanentsEffect(candidates, minimum, maximum, null, label, players, false,
                players, null, null, null, false, Purpose.ANY, null, null,
                new EachChoice(among, FirstChooser.ACTIVE_PLAYER), null, false, false);
    }

    /**
     * The same choice, of permanents with a total power of at most {@code power} ("any number of creatures they control
     * with total power 4 or less"): each chooser's own choice is limited, a negative power subtracting from the total.
     */
    public ChoosePermanentsEffect withTotalPowerAtMost(int power) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different,
                label + " with total power " + power + " or less", oneForEach, random, chooser, forEachVote,
                attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs, eachChoice, power,
                hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice by each player, the first being {@code first} ("starting with you", "starting with the next
     * opponent in turn order") and the others following in turn order.
     */
    public ChoosePermanentsEffect startingWith(FirstChooser first) {
        requireEachChoice();
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                new EachChoice(eachChoice.among(), first, eachChoice.each(), eachChoice.offeredOnce(),
                        eachChoice.inFull(), eachChoice.tieBreak(), eachChoice.handToo(), eachChoice.asManyAsPossible(),
                        eachChoice.countedForEach()),
                totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice by each player, made only to break a tie ("the creature they control with the greatest mana
     * value … If two or more creatures a player controls are tied for greatest, that player chooses one", Tariff): a
     * player with one candidate has it as "the one" without choosing it, so even one that can't be chosen is theirs;
     * a player with several chooses among those that can be chosen.
     */
    public ChoosePermanentsEffect breakingTies() {
        requireEachChoice();
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                new EachChoice(eachChoice.among(), eachChoice.first(), eachChoice.each(), eachChoice.offeredOnce(),
                        eachChoice.inFull(), true, eachChoice.handToo(), eachChoice.asManyAsPossible(),
                        eachChoice.countedForEach()),
                totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice by each player among the candidates they control and the cards in their own hand: "each player
     * exiles X permanents they control and/or cards from their hand", "each opponent exiles a card from their hand or a
     * permanent they control". The label names both ("a card from your hand or a permanent you control"). A player
     * with no more of them than they must choose chooses them all unasked. Each is shown only their own hand
     * (CR 402.3), and the log counts the cards a player chose from their hand without naming them (CR 101.4a). The
     * CHOOSE step's objects are the chosen permanents and hand cards, with who chose what; the hand cards are also
     * recorded as cards in that hand, so {@code Subjects.thisWay(StepKind.CHOOSE)} names the chosen permanents and
     * {@code Subjects.cardsThisWay(StepKind.CHOOSE)} the chosen hand cards, and "then all of them are exiled" is both
     * exiles in one {@code SequenceEffect.simultaneous}.
     */
    public ChoosePermanentsEffect andCardsInTheirHand() {
        requireEachChoice();
        if (!chosenByEach() || eachChoice.among() != Among.OWN || !qualities().isEmpty() || eachChoice.tieBreak()
                || paidFor != null || purpose == Purpose.SACRIFICE || totalPowerAtMost != null || different != null) {
            throw new IllegalStateException("Only each player's plain choice among their own permanents takes in"
                    + " their hand: " + this);
        }
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                new EachChoice(eachChoice.among(), eachChoice.first(), eachChoice.each(), eachChoice.offeredOnce(),
                        eachChoice.inFull(), eachChoice.tieBreak(), true, eachChoice.asManyAsPossible(),
                        eachChoice.countedForEach()),
                totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /** Whether each chooser is also offered the cards in their own hand ({@link #andCardsInTheirHand}). */
    public boolean handToo() {
        return eachChoice != null && eachChoice.handToo();
    }

    /**
     * The same choice by each player, each of whom may choose none ("each player may choose", "up to one"): each is
     * asked even with one candidate.
     */
    public ChoosePermanentsEffect eachMayChooseNone() {
        requireEachChoice();
        return new ChoosePermanentsEffect(candidates, new Fixed(0), maximum, different, label, oneForEach, random,
                chooser, forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                eachChoice, totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    private void requireEachChoice() {
        if (eachChoice == null) {
            throw new IllegalStateException("Only a choice each player makes has an order of choosers: " + this);
        }
    }

    /**
     * Whether the choice is several choices made one after another, recorded with who chose what: one for each player
     * ({@link #oneForEach}), vote ({@link #forEachVote}), host ({@link #upToOneForEachHost}) or value of a quality
     * ({@link #oneForEachDifferent}).
     */
    public boolean chosenInTurn() {
        return oneForEach != null || forEachVote != null || oneForEachHost || oneForEachValue();
    }

    /** Whether one is chosen for each value of {@link #different()} among the candidates ({@link #oneForEachDifferent}). */
    public boolean oneForEachValue() {
        return different != null && minimum.equals(new Fixed(1));
    }

    /** Whether each player {@link #oneForEach} names makes their own choice ({@link #eachChoosesOne}). */
    public boolean chosenByEach() {
        return eachChoice != null && chooser != null;
    }

    /**
     * The qualities one permanent is chosen for of each player's, by that player ({@link #eachChoosesOneOfEach}) or by
     * the controller ({@link #oneOfEachForEach}); empty for none.
     */
    public List<Each> qualities() {
        return eachChoice == null ? List.of() : eachChoice.each();
    }

    /**
     * "For each [option] vote, the voter chooses a creature they control" ({@code CONTROLS}, {@code byVoter}), "for each
     * [option] vote, choose a permanent owned by the voter" ({@code OWNS}): see {@link ForEachVote}.
     */
    public static ChoosePermanentsEffect forEachVote(String option, PermanentSubject candidates, VoterRelation relation,
                                                     boolean byVoter, String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(1), new Fixed(1), null, label, null, false, null,
                new ForEachVote(option, relation, byVoter), null, null, false, Purpose.ANY, null, null, null, null, false, false);
    }

    /** "[Count] of [candidates] chosen at random." */
    public static ChoosePermanentsEffect atRandom(int count, PermanentSubject candidates, String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(count), new Fixed(count), null, label, null, true,
                null);
    }

    /** "Choose [count] [candidates]." */
    public static ChoosePermanentsEffect exactly(int count, PermanentSubject candidates, String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(count), new Fixed(count), null, label);
    }

    /** "Choose up to [count] [candidates]." */
    public static ChoosePermanentsEffect upTo(int count, PermanentSubject candidates, String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(0), new Fixed(count), null, label);
    }

    /** "Choose up to X [candidates]", where X is {@code count} as it resolves. */
    public static ChoosePermanentsEffect upTo(DynamicAmount count, PermanentSubject candidates, String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(0), count, null, label);
    }

    /** "Choose any number of [candidates]." */
    public static ChoosePermanentsEffect anyNumber(PermanentSubject candidates, String label) {
        return new ChoosePermanentsEffect(candidates, new Fixed(0), null, null, label);
    }

    /** These, no two with the same {@code quality}. */
    public ChoosePermanentsEffect withDifferent(Different quality) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, quality,
                label + " with different " + quality.plural(), oneForEach, random, chooser, forEachVote,
                attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs, eachChoice, totalPowerAtMost,
                hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /** The same choice made by {@code player} ("target opponent chooses a creature they control"). */
    public ChoosePermanentsEffect chosenBy(PlayerSubject player) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random,
                Objects.requireNonNull(player, "player"), forEachVote, attachableTo, hostFor,
                triggeringSpellCouldTarget, purpose, sacrificer, keptAs, eachChoice, totalPowerAtMost,
                hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * Only the candidates that could be attached to the permanent {@code host} names ("you may attach an Equipment you
     * control to it": an Equipment that couldn't equip it is no option, Heavenly Blademaster's ruling); with no such
     * permanent, none.
     */
    public ChoosePermanentsEffect thatCanBeAttachedTo(PermanentSubject host) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, Objects.requireNonNull(host, "host"), hostFor, triggeringSpellCouldTarget, purpose,
                sacrificer, keptAs, eachChoice, totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * Only the candidates that every permanent {@code attachments} names could be attached to ("another permanent with
     * the same controller" that each of the Auras could enchant, Glamer Spinners' and Simic Guildmage's rulings); with
     * no such attachment, none. A candidate an attachment is already attached to stays one (choosing it leaves the
     * attachment there, CR 701.3b): "another permanent" excludes it through the candidates.
     */
    public ChoosePermanentsEffect thatCanHost(PermanentSubject attachments) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, Objects.requireNonNull(attachments, "attachments"),
                triggeringSpellCouldTarget, purpose, sacrificer, keptAs, eachChoice, totalPowerAtMost, false, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * Only the candidates at least one permanent {@code attachments} names could be attached to ("attach one of them to a
     * Samurai you control": a Samurai none of those Equipment could equip is no option, Gilgamesh's ruling); with no
     * such attachment, none.
     */
    public ChoosePermanentsEffect thatCanHostOneOf(PermanentSubject attachments) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, Objects.requireNonNull(attachments, "attachments"),
                triggeringSpellCouldTarget, purpose, sacrificer, keptAs, eachChoice, totalPowerAtMost, true, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice, also recorded as {@link StepKind#CHOOSE_APART}: the first of two choices of one resolution that a
     * later step reads together ("choose a creature you control and an opponent": {@code thisWay(CHOOSE_APART)} is the
     * creature after the opponent's {@code ChoosePlayerEffect} replaced the CHOOSE outcome).
     */
    public ChoosePermanentsEffect keptApart() {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer, keptAs,
                eachChoice, totalPowerAtMost, hostForAny, true, paidFor, oneForEachHost, secret);
    }

    /**
     * Only the candidates the spell the trigger event was about could target ("choose one of those permanents" of
     * "another opponent controls nonland permanents that spell could target", Exterminator Magmarch, Beamsplitter
     * Mage); with no such spell, none.
     */
    public ChoosePermanentsEffect thatTheTriggeringSpellCouldTarget() {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, true, purpose, sacrificer, keptAs, eachChoice, totalPowerAtMost,
                hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice of one to sacrifice ("that player sacrifices one of them", "you may sacrifice one of them"):
     * only the candidates the chooser controls and could sacrifice are offered (CR 608.2d, 701.21a), so the
     * {@code SacrificeSelfEffect} over {@code Subjects.thisWay(StepKind.CHOOSE)} after it sacrifices what was chosen.
     * When the chooser could sacrifice none of theirs, a required choice is made among all of theirs, for the steps
     * that read "the other" (Barrin's Spite).
     */
    public ChoosePermanentsEffect toSacrifice() {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, Purpose.SACRIFICE, sacrificer, keptAs, eachChoice, totalPowerAtMost,
                hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice of one for {@code player} to sacrifice ("sacrifice a land of an opponent's choice", the opponent
     * choosing): only the candidates {@code player} controls and could sacrifice are offered (CR 608.2d, 701.21a), and
     * the {@code SacrificeSelfEffect} over {@code Subjects.thisWay(StepKind.CHOOSE)} by {@code player} after it
     * sacrifices what was chosen.
     */
    public ChoosePermanentsEffect toBeSacrificedBy(PlayerSubject player) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, Purpose.SACRIFICE,
                Objects.requireNonNull(player, "player"), keptAs, eachChoice, totalPowerAtMost,
                hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice of one permanent, which the source permanent keeps as its {@code link} linked choice for the
     * ability linked to this one ("When Zenos enters, choose a creature an opponent controls" and "when the chosen
     * creature leaves the battlefield", CR 607.2d).
     */
    public ChoosePermanentsEffect keptAs(LinkedChoice link) {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, purpose, sacrificer,
                Objects.requireNonNull(link, "link"), eachChoice, totalPowerAtMost, hostForAny, recordedApart, paidFor,
                oneForEachHost, secret);
    }

    /**
     * The same choice of permanents to exile ("exile a land you control"): only the candidates the resolving spell or
     * ability can exile are offered ({@link Purpose#EXILE}).
     */
    public ChoosePermanentsEffect toExile() {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, Purpose.EXILE, sacrificer, keptAs,
                eachChoice, totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /**
     * The same choice of permanents to exile until the source leaves the battlefield
     * ({@link Purpose#EXILE_UNTIL_SOURCE_LEAVES}).
     */
    public ChoosePermanentsEffect toExileUntilThisLeaves() {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, Purpose.EXILE_UNTIL_SOURCE_LEAVES,
                sacrificer, keptAs, eachChoice, totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost,
                secret);
    }

    /**
     * The same choice of permanents to destroy ("you destroy four lands you control", "you choose one of them" of those
     * tied to be destroyed): only the candidates without indestructible are offered ({@link Purpose#DESTROY}).
     */
    public ChoosePermanentsEffect toDestroy() {
        return new ChoosePermanentsEffect(candidates, minimum, maximum, different, label, oneForEach, random, chooser,
                forEachVote, attachableTo, hostFor, triggeringSpellCouldTarget, Purpose.DESTROY, sacrificer, keptAs,
                eachChoice, totalPowerAtMost, hostForAny, recordedApart, paidFor, oneForEachHost, secret);
    }

    /** Whether the permanents are chosen to be sacrificed ({@link Purpose#SACRIFICE}). */
    public boolean sacrificing() {
        return purpose == Purpose.SACRIFICE;
    }

    /** Who makes the choice. */
    public PlayerSubject choosingPlayer() {
        return chooser == null ? Subjects.you() : chooser;
    }
}
