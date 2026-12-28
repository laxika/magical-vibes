package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.BendingType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.VotingResult;

import java.util.List;
import java.util.UUID;

/**
 * A player takes a keyword or game action, or one is taken with an object: the events "whenever you roll one or more
 * dice", "whenever an opponent commits a crime", "whenever a creature you control explores", "when this creature
 * exploits a creature" abilities trigger on (CR 603.2). Each is an occurrence of its own, emitted as the action is
 * taken; the abilities that trigger record what it carries.
 */
public sealed interface ActionEvent extends RulesEvent {

    /** {@code playerId} set {@code scheme} in motion (CR 701.32a: Archenemy). */
    record SchemeSetInMotion(StackEntry scheme, UUID playerId) implements ActionEvent {}

    /**
     * {@code playerId}, the planar controller, planeswalked (CR 701.31): the effects that last until a player
     * planeswalks end.
     */
    record Planeswalked(UUID playerId) implements ActionEvent {}

    /** {@code playerId} gave a gift. */
    record GiftGiven(UUID playerId) implements ActionEvent {}

    /** {@code playerId} solved {@code solvedCase}. */
    record CaseSolved(Permanent solvedCase, UUID playerId) implements ActionEvent {}

    /** {@code playerId} foretold {@code card}. */
    record Foretold(UUID playerId, Card card) implements ActionEvent {}

    /** {@code playerId} foraged. */
    record Foraged(UUID playerId) implements ActionEvent {}

    /** The players finished a vote with {@code result}. */
    record VotingFinished(VotingResult result) implements ActionEvent {}

    /** The Ring tempted {@code playerId}, who chose {@code ringBearerId} as their Ring-bearer. */
    record RingBearerChosen(UUID playerId, UUID ringBearerId) implements ActionEvent {}

    /** The Ring tempted {@code playerId}. */
    record TemptedByRing(UUID playerId) implements ActionEvent {}

    /** {@code playerId} investigated, for the first time this turn when {@code firstThisTurn}. */
    record Investigated(UUID playerId, boolean firstThisTurn) implements ActionEvent {}

    /**
     * {@code playerId} rolled {@code diceCount} dice at once, {@code result} the result where one die was rolled; the
     * planar die when {@code planar}.
     */
    record DiceRolled(UUID playerId, int diceCount, int result, boolean planar) implements ActionEvent {}

    /** One die with {@code sides} faces that {@code playerId} rolled came up {@code result}, its natural result. */
    record DieRolled(UUID playerId, int sides, int result) implements ActionEvent {}

    /** {@code playerId} rolled a natural 20. */
    record Natural20Rolled(UUID playerId) implements ActionEvent {}

    /** {@code playerId} manifested dread and put {@code cardsPutIntoGraveyard}, if any, into their graveyard. */
    record ManifestedDread(UUID playerId, List<Card> cardsPutIntoGraveyard) implements ActionEvent {}

    /** {@code playerId} completed a dungeon (CR 309.7). */
    record DungeonCompleted(UUID playerId) implements ActionEvent {}

    /**
     * {@code playerId} ventured into the dungeon (CR 701.49a), whether or not their venture marker has moved yet (the
     * dungeon or room they choose).
     */
    record Ventured(UUID playerId) implements ActionEvent {}

    /**
     * A spell or ability {@code controllerId} controls caused a guess or caused cards or permanents to be separated into
     * piles, for the first time as it resolves: one event for each spell or ability, however many piles or guesses it
     * makes.
     */
    record PileGroupingOrGuessCaused(UUID controllerId) implements ActionEvent {}

    /** {@code playerId} waterbent, earthbent, firebent or airbent. */
    record Bent(UUID playerId, BendingType type) implements ActionEvent {}

    /** {@code playerId} exerted the creature {@code creatureId} (CR 701.43). */
    record Exerted(UUID playerId, UUID creatureId) implements ActionEvent {}

    /** {@code playerId} exerted {@code creature} as it attacked (CR 701.43d). */
    record ExertedAsItAttacks(UUID playerId, Permanent creature) implements ActionEvent {}

    /** {@code playerId} collected evidence. */
    record EvidenceCollected(UUID playerId) implements ActionEvent {}

    /** {@code playerId} discovered {@code value} (CR 701.57a). */
    record Discovered(UUID playerId, int value) implements ActionEvent {}

    /** {@code playerId} sought {@code cards}. */
    record Sought(UUID playerId, List<Card> cards) implements ActionEvent {
        public Sought {
            cards = List.copyOf(cards);
        }
    }

    /** {@code playerId} conjured {@code count} cards. */
    record Conjured(UUID playerId, int count) implements ActionEvent {}

    /** {@code playerId} became the monarch. */
    record BecameMonarch(UUID playerId) implements ActionEvent {}

    /**
     * {@code playerId} flipped {@code count} coins at once (CR 705.1), each flip of an event of flips whether anyone
     * calls it or not; a flip a d20 roll replaced is not one.
     */
    record CoinsFlipped(UUID playerId, int count) implements ActionEvent {}

    /** {@code playerId} won a coin flip. */
    record CoinFlipWon(UUID playerId) implements ActionEvent {}

    /** {@code playerId} lost a coin flip. */
    record CoinFlipLost(UUID playerId) implements ActionEvent {}

    /** {@code payingPlayerId} paid {@code manaPaid} mana of a tax {@code taxingPlayerId}'s object imposes. */
    record TaxPaid(UUID payingPlayerId, UUID taxingPlayerId, int manaPaid) implements ActionEvent {}

    /** {@code playerId} clashed and won it when {@code won} (CR 701.30). */
    record Clashed(UUID playerId, boolean won) implements ActionEvent {}

    /** {@code playerId} lost the game. */
    record LostGame(UUID playerId) implements ActionEvent {}

    /**
     * {@code playerId} sacrificed one or more permanents (CR 701.21a): one event for the permanents a player sacrificed
     * at once.
     */
    record Sacrificed(UUID playerId) implements ActionEvent {}

    /** {@code playerId} committed a crime (CR 700.13). */
    record CrimeCommitted(UUID playerId) implements ActionEvent {}

    /** {@code creature}, controlled by {@code controllerId}, fought. */
    record Fought(Permanent creature, UUID controllerId) implements ActionEvent {}

    /** A creature {@code controllerId} controls explored, revealing {@code exploredCard} ({@code null} for none). */
    record Explored(UUID controllerId, Card exploredCard) implements ActionEvent {}

    /**
     * {@code creature} connived, controlled by {@code controllerId}: its last-known controller (CR 701.50b), or
     * {@code null} for its controller now.
     */
    record Connived(Permanent creature, UUID controllerId) implements ActionEvent {}

    /**
     * A creature exploited a creature (CR 702.110a): {@code sourceCard}, the permanent {@code sourcePermanentId}
     * controlled by {@code sourceControllerId} as it exploited, sacrificed {@code exploitedCard}, whose power was
     * {@code exploitedPower}, its sacrifice chosen by {@code exploitingPlayerId}; {@code exploiter} is the exploiting
     * permanent as the sacrifice was chosen. {@code exploitedCard} is {@code null} for an event that only "when this
     * exploits a creature" watches.
     */
    record Exploited(Card sourceCard, UUID sourceControllerId, UUID sourcePermanentId, UUID exploitingPlayerId,
                     Permanent exploiter, Card exploitedCard, int exploitedPower) implements ActionEvent {}

    /** A creature was championed with {@code source}, controlled by {@code controllerId}. */
    record Championed(Permanent source, UUID controllerId) implements ActionEvent {}

    /** {@code playerId} plotted {@code card} (CR 702.170a). */
    record Plotted(UUID playerId, Card card) implements ActionEvent {}

    /**
     * {@code permanent}, controlled by {@code controllerId}, mutated (CR 702.140): {@code mutatedCards} are the cards
     * whose "whenever this creature mutates" abilities trigger.
     */
    record Mutated(Permanent permanent, List<Card> mutatedCards, UUID controllerId) implements ActionEvent {
        public Mutated {
            mutatedCards = List.copyOf(mutatedCards);
        }
    }
}
