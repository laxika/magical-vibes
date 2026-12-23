package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * What one resolution step of a {@link StepKind} did: how much, to which objects, for which players. What each kind
 * puts in each component is listed on {@link StepKind}. Immutable, so a {@link StackEntry} copy shares it.
 *
 * @param amount     how many cards, permanents, counters or tokens, or how much damage or life; never negative
 * @param objectIds  the cards or permanents the step acted on, in the order it acted
 * @param playerIds  the players the step happened to, or who controlled or owned what it acted on (CR 608.2h), each
 *                   once, in the order the step reached them
 * @param movedCards for the objects the step moved to another zone as a new object (CR 400.7), the card each became
 *                   there, so a later step of the resolution can find it (CR 400.7j); empty for a step that moved
 *                   nothing, and for an object that is a card already in the zone the step put it in (a card exiled
 *                   from a graveyard keeps its id)
 * @param lastKnownCards for the cards the step exiled from a graveyard, each as it last existed there (CR 608.2h);
 *                       for the cards a reveal step showed, once a reflexive ability about them was made, each as it was
 *                       then; empty for every other object and step
 * @param lastKnownPermanents for the permanents the step exiled, each by its id as it last existed on the battlefield
 *                       (CR 608.2h), which a reflexive or delayed ability reads too ("the exiled creature's power");
 *                       empty for every other object and step
 * @param fromHand       how many of the cards an exile step exiled came from a hand ("for each card exiled from their
 *                       hand this way"); 0 for every other step
 * @param amountByPlayer how much of the amount is each player's, for a payment, shuffle-into-library or discard step
 *                       ("the amount of mana they paid this way", "then draws that many cards" after "each player
 *                       discards their hand"), or, for a choice of which permanents to pay for, how many of those
 *                       each chooser was asked about they didn't pay for ({@code ChoosePermanentsEffect.PaidFor});
 *                       empty for every other step
 * @param votes          for a vote step, each vote in the order it was cast, who cast it and for what (CR 701.38a);
 *                       empty for every other step
 * @param manaByColor    for a mana payment step, how much of the mana paid was of each type ("for each {B} or {R}
 *                       spent this way"); empty for every other step
 * @param choices        for a choice step several players made ("each player chooses a nonland permanent", "each
 *                       opponent chooses fame or fortune"), who chose what, one per choice in the order they were made,
 *                       so a permanent two players chose is in it twice while {@code objectIds} holds it once; empty for
 *                       every other step
 * @param flips          for a flip step whose coins were each flipped for an object or a player ("flip a coin for each
 *                       creature", "each player flips a coin"), each flip with what it was for and how it came up, in
 *                       the order flipped; empty for every other step
 */
public record StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                          List<LastKnownCardStats> lastKnownCards, List<LastKnownCardStats> lastKnownPermanents,
                          int fromHand, Map<UUID, Integer> amountByPlayer, List<Vote> votes,
                          Map<ManaColor, Integer> manaByColor, List<Choice> choices, List<Flip> flips) {

    /**
     * One coin of a flip step flipped for an object or a player: who flipped it, the permanent or player it was flipped
     * for ("flip a coin for each opponent you have", "each player flips a coin": the flipper), and whether it came up
     * heads, which for a flip its player wins or loses is a won flip (CR 705.2).
     */
    public record Flip(UUID flipperId, UUID forId, boolean heads) {

        public Flip {
            Objects.requireNonNull(flipperId, "flipperId");
            Objects.requireNonNull(forId, "forId");
        }
    }

    /**
     * One player's choice in a choice step several players made: of one object ({@code objectId}), or of one of the
     * options the step offered ({@code option}, "money, friends, or secrets"; a card name, {@link StepKind#NAME}), never
     * both. A choice made for one
     * permanent ("for each of those tokens, you may attach an Equipment you control to it") or one player ("for each
     * opponent, tap up to one untapped creature you control") names that permanent or player as {@code forId};
     * {@code null} for every other choice.
     */
    public record Choice(UUID chooserId, UUID objectId, String option, UUID forId) {

        public Choice {
            Objects.requireNonNull(chooserId, "chooserId");
            if ((objectId == null) == (option == null)) {
                throw new IllegalArgumentException("A choice is of an object or of an option: " + objectId + " "
                        + option);
            }
            if (forId != null && objectId == null) {
                throw new IllegalArgumentException("A choice made for a permanent or player is of an object: "
                        + option);
            }
        }

        /** A choice of one object or of one option, made for no permanent in particular. */
        public Choice(UUID chooserId, UUID objectId, String option) {
            this(chooserId, objectId, option, null);
        }

        /** A choice of one object. */
        public Choice(UUID chooserId, UUID objectId) {
            this(chooserId, Objects.requireNonNull(objectId, "objectId"), null);
        }

        /** A choice of one object made for the permanent or player {@code forId}. */
        public static Choice of(UUID chooserId, UUID objectId, UUID forId) {
            return new Choice(chooserId, Objects.requireNonNull(objectId, "objectId"), null, forId);
        }

        /** A choice of one of the options the step offered. */
        public static Choice ofOption(UUID chooserId, String option) {
            return new Choice(chooserId, null, Objects.requireNonNull(option, "option"));
        }
    }

    /**
     * One vote of a vote step: {@code voterId} chose {@code choice}, one of the options the vote listed (CR 701.38b). A
     * player who votes an additional time casts several (CR 701.38d). A vote for an object or a player names it by
     * {@code candidateId} (a permanent's, card's or player's id) and its {@code choice} is a key for that candidate
     * ({@code "permanent:<id>"}, {@code "card:<id>"}, {@code "player:<id>"}), so two votes for the same candidate have
     * the same choice; a word vote has no {@code candidateId}.
     */
    public record Vote(UUID voterId, String choice, UUID candidateId) {

        /** The choice key prefix of a vote for a permanent. */
        public static final String PERMANENT = "permanent:";
        /** The choice key prefix of a vote for a card outside the battlefield. */
        public static final String CARD = "card:";
        /** The choice key prefix of a vote for a player. */
        public static final String PLAYER = "player:";

        public Vote {
            Objects.requireNonNull(voterId, "voterId");
            Objects.requireNonNull(choice, "choice");
        }

        /** A vote for a word. */
        public Vote(UUID voterId, String choice) {
            this(voterId, choice, null);
        }
    }

    /** A step that did nothing. */
    public static final StepOutcome NONE = new StepOutcome(0, List.of(), List.of());

    public StepOutcome {
        if (amount < 0) {
            throw new IllegalArgumentException("A step outcome's amount is not negative: " + amount);
        }
        objectIds = List.copyOf(objectIds);
        playerIds = List.copyOf(new LinkedHashSet<>(playerIds));
        movedCards = movedCards == null ? List.of() : List.copyOf(movedCards);
        lastKnownCards = lastKnownCards == null ? List.of() : List.copyOf(lastKnownCards);
        lastKnownPermanents = lastKnownPermanents == null ? List.of() : List.copyOf(lastKnownPermanents);
        amountByPlayer = amountByPlayer == null ? Map.of() : Map.copyOf(amountByPlayer);
        votes = votes == null ? List.of() : List.copyOf(votes);
        manaByColor = manaByColor == null ? Map.of() : Map.copyOf(manaByColor);
        choices = choices == null ? List.of() : List.copyOf(choices);
        flips = flips == null ? List.of() : List.copyOf(flips);
    }

    /** An outcome that recorded no flip for an object or a player. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                       List<LastKnownCardStats> lastKnownCards, List<LastKnownCardStats> lastKnownPermanents,
                       int fromHand, Map<UUID, Integer> amountByPlayer, List<Vote> votes,
                       Map<ManaColor, Integer> manaByColor, List<Choice> choices) {
        this(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, fromHand, amountByPlayer,
                votes, manaByColor, choices, List.of());
    }

    /** An outcome that recorded no choice by chooser. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                       List<LastKnownCardStats> lastKnownCards, List<LastKnownCardStats> lastKnownPermanents,
                       int fromHand, Map<UUID, Integer> amountByPlayer, List<Vote> votes,
                       Map<ManaColor, Integer> manaByColor) {
        this(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, fromHand, amountByPlayer,
                votes, manaByColor, List.of());
    }

    /** An outcome that recorded no mana by type. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                       List<LastKnownCardStats> lastKnownCards, List<LastKnownCardStats> lastKnownPermanents,
                       int fromHand, Map<UUID, Integer> amountByPlayer, List<Vote> votes) {
        this(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, fromHand, amountByPlayer,
                votes, Map.of());
    }

    /** An outcome that recorded no vote. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                       List<LastKnownCardStats> lastKnownCards, List<LastKnownCardStats> lastKnownPermanents,
                       int fromHand, Map<UUID, Integer> amountByPlayer) {
        this(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, fromHand, amountByPlayer,
                List.of());
    }

    /** An outcome with no amount of any one player's. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                       List<LastKnownCardStats> lastKnownCards, List<LastKnownCardStats> lastKnownPermanents,
                       int fromHand) {
        this(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, fromHand, Map.of());
    }

    /** An outcome that exiled no card from a hand. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                       List<LastKnownCardStats> lastKnownCards, List<LastKnownCardStats> lastKnownPermanents) {
        this(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, 0);
    }

    /** An outcome that recorded no permanent as it last existed on the battlefield. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards,
                       List<LastKnownCardStats> lastKnownCards) {
        this(amount, objectIds, playerIds, movedCards, lastKnownCards, List.of());
    }

    /** An outcome that recorded no card as it last existed in a graveyard. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards) {
        this(amount, objectIds, playerIds, movedCards, List.of());
    }

    /** An outcome that moved no object to a new zone as a new card. */
    public StepOutcome(int amount, List<UUID> objectIds, List<UUID> playerIds) {
        this(amount, objectIds, playerIds, List.of());
    }

    /** An outcome of {@code objectIds.size()} objects. */
    public static StepOutcome ofObjects(List<UUID> objectIds, List<UUID> playerIds) {
        return new StepOutcome(objectIds.size(), objectIds, playerIds);
    }

    /** An outcome of {@code objectIds.size()} objects, some of which became {@code movedCards} in another zone. */
    public static StepOutcome ofObjects(List<UUID> objectIds, List<UUID> playerIds, List<MovedCard> movedCards) {
        return new StepOutcome(objectIds.size(), objectIds, playerIds, movedCards);
    }

    /** An outcome that counts {@code amount} for players and acted on no object (life gained or lost). */
    public static StepOutcome ofAmount(int amount, List<UUID> playerIds) {
        return new StepOutcome(Math.max(0, amount), List.of(), playerIds);
    }

    /** An outcome counted per player (what each paid, what each shuffled away): the total, and the players with any. */
    public static StepOutcome ofAmounts(Map<UUID, Integer> amounts) {
        int total = 0;
        List<UUID> payers = new ArrayList<>();
        for (Map.Entry<UUID, Integer> payment : amounts.entrySet()) {
            if (payment.getValue() > 0) {
                total = SaturatingMath.add(total, payment.getValue());
                payers.add(payment.getKey());
            }
        }
        return new StepOutcome(total, List.of(), payers, List.of(), List.of(), List.of(), 0, amounts);
    }

    /**
     * A mana payment by {@code payerId}: the mana they spent, in all and of each type ({@code spent}, the types with
     * none left out).
     */
    public static StepOutcome ofManaPaid(UUID payerId, Map<ManaColor, Integer> spent) {
        int total = 0;
        Map<ManaColor, Integer> byColor = new HashMap<>();
        for (Map.Entry<ManaColor, Integer> part : spent.entrySet()) {
            if (part.getValue() > 0) {
                total = SaturatingMath.add(total, part.getValue());
                byColor.put(part.getKey(), part.getValue());
            }
        }
        return new StepOutcome(total, List.of(), total > 0 ? List.of(payerId) : List.of(), List.of(), List.of(),
                List.of(), 0, total > 0 ? Map.of(payerId, total) : Map.of(), List.of(), byColor);
    }

    /** How much of this payment step's mana was of one of {@code colors}. */
    public int manaOf(java.util.Collection<ManaColor> colors) {
        int total = 0;
        for (ManaColor color : colors) {
            total = SaturatingMath.add(total, manaByColor.getOrDefault(color, 0));
        }
        return total;
    }

    /** A vote step's outcome: the votes cast, in order, and the players who cast them. */
    public static StepOutcome ofVotes(List<Vote> votes) {
        List<UUID> voters = votes.stream().map(Vote::voterId).toList();
        return new StepOutcome(votes.size(), List.of(), voters, List.of(), List.of(), List.of(), 0, Map.of(), votes);
    }

    /**
     * A choice step several players made: the objects chosen, each once in the order first chosen, the players who
     * controlled them, and who chose what ({@code choices}).
     */
    public static StepOutcome ofChoices(List<Choice> choices, List<UUID> controllerIds) {
        List<UUID> objects = List.copyOf(new LinkedHashSet<>(choices.stream().map(Choice::objectId).toList()));
        return new StepOutcome(objects.size(), objects, controllerIds, List.of(), List.of(), List.of(), 0, Map.of(),
                List.of(), Map.of(), choices);
    }

    /**
     * A choice step in which each of several players chose one of the options it offered: one per choice, the choosers
     * in the order they chose, and who chose what ({@code choices}).
     */
    public static StepOutcome ofOptionChoices(List<Choice> choices) {
        List<UUID> choosers = choices.stream().map(Choice::chooserId).toList();
        return new StepOutcome(choices.size(), List.of(), choosers, List.of(), List.of(), List.of(), 0, Map.of(),
                List.of(), Map.of(), choices);
    }

    /**
     * A flip step whose coins were each flipped for an object or a player: {@code amount} (the flips won, or the coins
     * that came up heads), the flipping players, and each flip ({@code flips}).
     */
    public static StepOutcome ofFlips(int amount, List<UUID> flipperIds, List<Flip> flips) {
        return new StepOutcome(amount, List.of(), flipperIds, List.of(), List.of(), List.of(), 0, Map.of(), List.of(),
                Map.of(), List.of(), flips);
    }

    /**
     * What this flip step's coins that came up heads ({@code heads}) or tails were flipped for, each once, in the order
     * flipped.
     */
    public List<UUID> flippedFor(boolean heads) {
        return List.copyOf(new LinkedHashSet<>(flips.stream().filter(flip -> flip.heads() == heads)
                .map(Flip::forId).toList()));
    }

    /** The players who chose {@code option} in this choice step, in the order they chose. */
    public List<UUID> choosersOf(String option) {
        return choices.stream().filter(choice -> option.equals(choice.option())).map(Choice::chooserId).toList();
    }

    /**
     * The players who chose {@code objectId} in this choice step, in the order they chose ("the creature they chose"):
     * from its choices when several players chose, else {@code soleChooserId} when the step chose it.
     */
    public List<UUID> whoChose(UUID objectId, UUID soleChooserId) {
        if (objectId == null) {
            return List.of();
        }
        if (choices.isEmpty()) {
            return objectIds.contains(objectId) ? List.of(soleChooserId) : List.of();
        }
        return choices.stream().filter(choice -> objectId.equals(choice.objectId())).map(Choice::chooserId).toList();
    }

    /**
     * Each chooser's {@code position}th choice of an object in this choice step, counted from 1, in the order they
     * chose ("the second creature they chose"), the choosers in the order they first chose; of a step one player made
     * alone, which records no choices, its {@code position}th object as {@code soleChooserId}'s. A chooser who chose
     * fewer has none.
     */
    public List<Choice> nthChoices(int position, UUID soleChooserId) {
        List<Choice> made = choices.isEmpty()
                ? objectIds.stream().map(objectId -> new Choice(soleChooserId, objectId)).toList()
                : choices.stream().filter(choice -> choice.objectId() != null).toList();
        Map<UUID, Integer> counted = new HashMap<>();
        List<Choice> nth = new ArrayList<>();
        for (Choice choice : made) {
            if (counted.merge(choice.chooserId(), 1, Integer::sum) == position) {
                nth.add(choice);
            }
        }
        return nth;
    }

    /** How many of this vote step's votes are for {@code choice} ("for each [option] vote"). */
    public int votesFor(String choice) {
        return (int) votes.stream().filter(vote -> vote.choice().equals(choice)).count();
    }

    /** How many of this vote step's votes were cast for the object or player {@code candidateId} (CR 701.38d). */
    public int votesReceived(UUID candidateId) {
        return candidateId == null ? 0
                : (int) votes.stream().filter(vote -> candidateId.equals(vote.candidateId())).count();
    }

    /** This outcome with {@code cards}, the cards it exiled from a graveyard, or revealed, as each last existed there. */
    public StepOutcome withLastKnownCards(List<LastKnownCardStats> cards) {
        return new StepOutcome(amount, objectIds, playerIds, movedCards, cards, lastKnownPermanents, fromHand,
                amountByPlayer, votes, manaByColor, choices, flips);
    }

    /** This outcome with {@code permanents}, the permanents it exiled as each last existed on the battlefield. */
    public StepOutcome withLastKnownPermanents(List<LastKnownCardStats> permanents) {
        return new StepOutcome(amount, objectIds, playerIds, movedCards, lastKnownCards, permanents, fromHand,
                amountByPlayer, votes, manaByColor, choices, flips);
    }

    /** This outcome with {@code amounts}, how much of it is each player's. */
    public StepOutcome withAmountByPlayer(Map<UUID, Integer> amounts) {
        return new StepOutcome(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, fromHand,
                Map.copyOf(amounts), votes, manaByColor, choices, flips);
    }

    /**
     * This outcome with {@code choices}, who chose which of its objects: a card choice made by another player than the
     * effect's controller ("an opponent exiles a nonland card from among them", "each player chooses a card from their
     * graveyard"), so {@link #whoChose} names that player.
     */
    public StepOutcome withChoices(List<Choice> choices) {
        return new StepOutcome(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, fromHand,
                amountByPlayer, votes, manaByColor, List.copyOf(choices), flips);
    }

    /** This outcome with {@code count} of its cards exiled from a hand. */
    public StepOutcome withFromHand(int count) {
        return new StepOutcome(amount, objectIds, playerIds, movedCards, lastKnownCards, lastKnownPermanents, count,
                amountByPlayer, votes, manaByColor, choices, flips);
    }

    /** {@code permanentId} as it last existed on the battlefield this step exiled it from, if the step recorded it. */
    public Optional<LastKnownCardStats> lastKnownPermanent(UUID permanentId) {
        return lastKnownPermanents.stream().filter(known -> known.cardId().equals(permanentId)).findFirst();
    }

    /** {@code cardId} as it last existed in the graveyard this step exiled it from, if the step recorded it. */
    public Optional<LastKnownCardStats> lastKnownCard(UUID cardId) {
        return lastKnownCards.stream().filter(card -> card.cardId().equals(cardId)).findFirst();
    }

    /** Whether the step did anything ("if you do", "this way"). */
    public boolean happened() {
        return amount > 0;
    }

    /**
     * This outcome with {@code more} added: amounts summed, objects, players, moved cards, last-known cards, votes,
     * choices and flips appended, mana by type summed.
     */
    public StepOutcome plus(StepOutcome more) {
        List<UUID> objects = new ArrayList<>(objectIds);
        objects.addAll(more.objectIds);
        List<UUID> players = new ArrayList<>(playerIds);
        players.addAll(more.playerIds);
        List<MovedCard> moved = new ArrayList<>(movedCards);
        moved.addAll(more.movedCards);
        List<LastKnownCardStats> known = new ArrayList<>(lastKnownCards);
        known.addAll(more.lastKnownCards);
        List<LastKnownCardStats> knownPermanents = new ArrayList<>(lastKnownPermanents);
        knownPermanents.addAll(more.lastKnownPermanents);
        Map<UUID, Integer> byPlayer = new HashMap<>(amountByPlayer);
        more.amountByPlayer.forEach((playerId, part) -> byPlayer.merge(playerId, part, SaturatingMath::add));
        List<Vote> allVotes = new ArrayList<>(votes);
        allVotes.addAll(more.votes);
        Map<ManaColor, Integer> byColor = new HashMap<>(manaByColor);
        more.manaByColor.forEach((color, part) -> byColor.merge(color, part, SaturatingMath::add));
        List<Choice> allChoices = new ArrayList<>(choices);
        allChoices.addAll(more.choices);
        List<Flip> allFlips = new ArrayList<>(flips);
        allFlips.addAll(more.flips);
        return new StepOutcome(SaturatingMath.add(amount, more.amount), objects, players, moved, known,
                knownPermanents, SaturatingMath.add(fromHand, more.fromHand), byPlayer, allVotes, byColor,
                allChoices, allFlips);
    }
}
