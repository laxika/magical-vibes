package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.ControllerEnergyCounters;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInHand;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.PoisonCounters;
import com.github.laxika.magicalvibes.model.amount.StartingLifeTotal;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TurnsTakenByController;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;

/**
 * The conditions cards word as "you have N or more ...", each an {@link AmountComparison} over the amount that counts
 * it. They are about "you"; {@link #anOpponent}, {@link #anyPlayer}, {@link #eachPlayer}, {@link #targetPlayer},
 * {@link #activePlayer} and {@link #defendingPlayer} say the same of other players. A threshold without a factory here is
 * written with {@link AmountComparison} itself.
 */
public final class Conditions {

    private Conditions() {
    }

    /** "You have [minimum] or more cards in hand". */
    public static Condition cardsInHandAtLeast(int minimum) {
        return AmountComparison.atLeast(new CardsInHand(CountScope.CONTROLLER), minimum);
    }

    /** "You have [minimum] or more [matching] cards in hand". */
    public static Condition cardsInHandAtLeast(int minimum, CardPredicate filter) {
        return AmountComparison.atLeast(new MatchingCardsInHand(CountScope.CONTROLLER, filter), minimum);
    }

    /** "You have [maximum] or fewer cards in hand". */
    public static Condition cardsInHandAtMost(int maximum) {
        return AmountComparison.atMost(new CardsInHand(CountScope.CONTROLLER), maximum);
    }

    /** "You have no cards in hand". */
    public static Condition noCardsInHand() {
        return cardsInHandAtMost(0);
    }

    /** "Your library has [minimum] or more cards in it". */
    public static Condition cardsInLibraryAtLeast(int minimum) {
        return AmountComparison.atLeast(new CardsInLibrary(CountScope.CONTROLLER), minimum);
    }

    /** "Your library has [maximum] or fewer cards in it". */
    public static Condition cardsInLibraryAtMost(int maximum) {
        return AmountComparison.atMost(new CardsInLibrary(CountScope.CONTROLLER), maximum);
    }

    /** "You have [minimum] or more cards in your graveyard". */
    public static Condition cardsInGraveyardAtLeast(int minimum) {
        return AmountComparison.atLeast(new CardsInGraveyard(null, CountScope.CONTROLLER), minimum);
    }

    /** "Among cards in your hand, graveyard, and library are [minimum] or more [matching] cards". */
    public static Condition cardsInHandGraveyardAndLibraryAtLeast(int minimum, CardPredicate filter) {
        return AmountComparison.atLeast(new Sum(
                new MatchingCardsInHand(CountScope.CONTROLLER, filter),
                new CardsInGraveyard(filter, CountScope.CONTROLLER),
                new MatchingCardsInLibrary(CountScope.CONTROLLER, filter)), minimum);
    }

    /** "You have [minimum] or more life". */
    public static Condition lifeAtLeast(int minimum) {
        return AmountComparison.atLeast(new ControllerLifeTotal(), minimum);
    }

    /** "You have [maximum] or less life". */
    public static Condition lifeAtMost(int maximum) {
        return AmountComparison.atMost(new ControllerLifeTotal(), maximum);
    }

    /** "You have at least [excess] life more than your starting life total". */
    public static Condition lifeAboveStartingLifeAtLeast(int excess) {
        return new AmountComparison(new ControllerLifeTotal(), Comparison.AT_LEAST,
                new Sum(new StartingLifeTotal(), new Fixed(excess)));
    }

    /** "Your life total is less than your starting life total". */
    public static Condition lifeBelowStartingLife() {
        return new AmountComparison(new ControllerLifeTotal(), Comparison.LESS_THAN, new StartingLifeTotal());
    }

    /** "Your life total is less than or equal to half your starting life total". */
    public static Condition lifeAtMostHalfStartingLife() {
        return new AmountComparison(new ControllerLifeTotal(), Comparison.AT_MOST,
                new Divided(new StartingLifeTotal(), 2));
    }

    /** "Your life total is less than half your starting life total". */
    public static Condition lifeBelowHalfStartingLife() {
        return new AmountComparison(new ControllerLifeTotal(), Comparison.LESS_THAN,
                new HalvedRoundedUp(new StartingLifeTotal()));
    }

    /** "You have [minimum] or more {E}". */
    public static Condition energyAtLeast(int minimum) {
        return AmountComparison.atLeast(new ControllerEnergyCounters(), minimum);
    }

    /** "You have [minimum] or more poison counters"; "is poisoned" is one or more. */
    public static Condition poisonCountersAtLeast(int minimum) {
        return AmountComparison.atLeast(new PoisonCounters(CountScope.CONTROLLER), minimum);
    }

    /** "It's your first, second, ... or [last]th turn of the game". */
    public static Condition yourTurnNumberAtMost(int last) {
        return new AllOf(List.of(new ControllerTurn(), AmountComparison.atMost(new TurnsTakenByController(), last)));
    }

    /** "An opponent ...": at least one opponent meets {@code condition}. */
    public static Condition anOpponent(Condition condition) {
        return new PlayerMeets(CountScope.OPPONENTS, false, condition);
    }

    /** "A player ...": at least one player meets {@code condition}. */
    public static Condition anyPlayer(Condition condition) {
        return new PlayerMeets(CountScope.ANY_PLAYER, false, condition);
    }

    /** "Each player ...": every player meets {@code condition}. */
    public static Condition eachPlayer(Condition condition) {
        return new PlayerMeets(CountScope.ANY_PLAYER, true, condition);
    }

    /** "That player ...": the target player, or a target permanent's controller, meets {@code condition}. */
    public static Condition targetPlayer(Condition condition) {
        return new PlayerMeets(CountScope.TARGET_PLAYER, false, condition);
    }

    /** "That player ..." in an ability about whose turn it is: the active player meets {@code condition}. */
    public static Condition activePlayer(Condition condition) {
        return new PlayerMeets(CountScope.ACTIVE_PLAYER, false, condition);
    }

    /** "Defending player ...": the player attacked, or who would be, meets {@code condition}. */
    public static Condition defendingPlayer(Condition condition) {
        return new PlayerMeets(CountScope.DEFENDING_PLAYER, false, condition);
    }
}
