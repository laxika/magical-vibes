package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.AttachmentsOnSource;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CardsDiscardedOrCycledThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsDrawnThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CardsLeftGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.ControllerEnergyCounters;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.CreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesAttackedThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesLeftBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToControllerThisTurn;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.DistinctPermanentNamesCount;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.EnchantedPermanentPower;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.LandsPlayedThisTurn;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.amount.LifeLostThisTurn;
import com.github.laxika.magicalvibes.model.amount.ManaOfColorSpentToCast;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInHand;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PermanentsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.PermanentsSacrificedThisTurn;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.amount.PoisonCounters;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.amount.SnowManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.amount.SpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.StartingLifeTotal;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TimesSourceAbilityResolvedThisTurn;
import com.github.laxika.magicalvibes.model.amount.TokensCreatedThisTurn;
import com.github.laxika.magicalvibes.model.amount.TotalPowerOfControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.TotalToughnessOfControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToActivate;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.TurnsTakenByController;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.function.Predicate;

/**
 * The conditions cards word as "you have N or more ..." or "there are N or more ... on this", each an
 * {@link AmountComparison} over the amount that counts it. They are about "you" and the ability's source;
 * {@link #anOpponent}, {@link #anyPlayer}, {@link #eachPlayer}, {@link #targetPlayer},
 * {@link #activePlayer} and {@link #defendingPlayer} say the same of other players, and {@link #anOpponentHasMore} and
 * its siblings compare such a player's amount with yours. A threshold without a factory here is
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
        return cardsInGraveyardAtLeast(minimum, null);
    }

    /** "There are [minimum] or more [matching] cards in your graveyard". */
    public static Condition cardsInGraveyardAtLeast(int minimum, CardPredicate filter) {
        return AmountComparison.atLeast(new CardsInGraveyard(filter, CountScope.CONTROLLER), minimum);
    }

    /** "There are four or more card types among cards in your graveyard" (delirium). */
    public static Condition delirium() {
        return AmountComparison.atLeast(new CardTypesAmongCardsInGraveyard(CountScope.CONTROLLER), 4);
    }

    /** "There are [minimum] or more mana values among cards in your graveyard". */
    public static Condition manaValuesInGraveyardAtLeast(int minimum) {
        return AmountComparison.atLeast(new DistinctManaValuesAmongCardsInGraveyard(), minimum);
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

    /** "You control [minimum] or more [matching permanents]". */
    public static Condition controlsAtLeast(int minimum, PermanentPredicate filter) {
        return AmountComparison.atLeast(new PermanentCount(filter, CountScope.CONTROLLER), minimum);
    }

    /** "You control [maximum] or fewer [matching permanents]"; "you control no [...]" is at most zero. */
    public static Condition controlsAtMost(int maximum, PermanentPredicate filter) {
        return AmountComparison.atMost(new PermanentCount(filter, CountScope.CONTROLLER), maximum);
    }

    /** "You control [minimum] or more other [matching permanents]". */
    public static Condition controlsOtherAtLeast(int minimum, PermanentPredicate filter) {
        return AmountComparison.atLeast(new PermanentCount(filter, CountScope.CONTROLLER, true), minimum);
    }

    /** "You control no other [matching permanents]". */
    public static Condition controlsNoOther(PermanentPredicate filter) {
        return AmountComparison.atMost(new PermanentCount(filter, CountScope.CONTROLLER, true), 0);
    }

    /** "You control [minimum] or more [matching permanents] with different names". */
    public static Condition controlsWithDifferentNamesAtLeast(int minimum, PermanentPredicate filter) {
        return AmountComparison.atLeast(new DistinctPermanentNamesCount(filter, CountScope.CONTROLLER), minimum);
    }

    /** "There are [minimum] or more [matching permanents] on the battlefield". */
    public static Condition permanentsOnBattlefieldAtLeast(int minimum, PermanentPredicate filter) {
        return AmountComparison.atLeast(new PermanentCount(filter, CountScope.ANY_PLAYER), minimum);
    }

    /** "There are [minimum] or more other [matching permanents] on the battlefield". */
    public static Condition otherPermanentsOnBattlefieldAtLeast(int minimum, PermanentPredicate filter) {
        return AmountComparison.atLeast(new PermanentCount(filter, CountScope.ANY_PLAYER, true), minimum);
    }

    /** "There are [maximum] or fewer [matching permanents] on the battlefield"; "no [...]" is at most zero. */
    public static Condition permanentsOnBattlefieldAtMost(int maximum, PermanentPredicate filter) {
        return AmountComparison.atMost(new PermanentCount(filter, CountScope.ANY_PLAYER), maximum);
    }

    /** "Creatures you control have total power N or greater". */
    public static Condition creaturesTotalPowerAtLeast(int minimum) {
        return AmountComparison.atLeast(new TotalPowerOfControlledCreatures(), minimum);
    }

    /** "Creatures you control have total toughness N or greater". */
    public static Condition creaturesTotalToughnessAtLeast(int minimum) {
        return AmountComparison.atLeast(new TotalToughnessOfControlledCreatures(), minimum);
    }

    /**
     * "There are [minimum] or more [type] counters on this"; {@link CounterType#ANY} counts every kind. As the event
     * condition of a "counters are put on this" trigger it is "when the [minimum]th counter is put on this". A Class's
     * level is no counter: {@link SourceClassLevelAtLeast}.
     */
    public static Condition countersOnSourceAtLeast(int minimum, CounterType type) {
        return AmountComparison.atLeast(new CountersOnSource(type), minimum);
    }

    /** "This creature's power is [minimum] or greater". */
    public static Condition sourcePowerAtLeast(int minimum) {
        return AmountComparison.atLeast(new SourcePower(), minimum);
    }

    /** "Enchanted creature's power is [minimum] or greater". */
    public static Condition enchantedCreaturePowerAtLeast(int minimum) {
        return AmountComparison.atLeast(new EnchantedPermanentPower(), minimum);
    }

    /** "This is enchanted by [minimum] or more Auras". */
    public static Condition aurasOnSourceAtLeast(int minimum) {
        return AmountComparison.atLeast(new AttachmentsOnSource(true, false), minimum);
    }

    /** "[minimum] or more Equipment are attached to this". */
    public static Condition equipmentOnSourceAtLeast(int minimum) {
        return AmountComparison.atLeast(new AttachmentsOnSource(false, true), minimum);
    }

    /** "There are [minimum] or more cards exiled with this". */
    public static Condition cardsExiledWithSourceAtLeast(int minimum) {
        return AmountComparison.atLeast(new CardsExiledWithSource(), minimum);
    }

    /** "Your devotion to [colors] is [minimum] or more"; "less than" is its negation. */
    public static Condition devotionAtLeast(int minimum, ManaColor... colors) {
        return AmountComparison.atLeast(new Devotion(colors), minimum);
    }

    /** "You've cast a spell this turn". */
    public static Condition castSpellThisTurn() {
        return castSpellThisTurn(null);
    }

    /** "You've cast a [matching] spell this turn", judged as it was cast; the source's own casting counts. */
    public static Condition castSpellThisTurn(CardPredicate filter) {
        return spellsCastThisTurnAtLeast(1, filter);
    }

    /** "You've cast [minimum] or more spells this turn". */
    public static Condition spellsCastThisTurnAtLeast(int minimum) {
        return spellsCastThisTurnAtLeast(minimum, null);
    }

    /** "You've cast [minimum] or more [matching] spells this turn". */
    public static Condition spellsCastThisTurnAtLeast(int minimum, CardPredicate filter) {
        return AmountComparison.atLeast(new SpellsCastThisTurn(filter, CountScope.CONTROLLER), minimum);
    }

    /** "You've cast another spell this turn": one that isn't the source, or the spell it was cast as. */
    public static Condition castAnotherSpellThisTurn() {
        return castAnotherSpellThisTurn(null);
    }

    /** "You've cast another [matching] spell this turn". */
    public static Condition castAnotherSpellThisTurn(CardPredicate filter) {
        return AmountComparison.atLeast(new SpellsCastThisTurn(filter, CountScope.CONTROLLER, true), 1);
    }

    /** "You've cast a spell from your hand this turn". */
    public static Condition castSpellFromHandThisTurn() {
        return AmountComparison.atLeast(new SpellsCastThisTurn(null, CountScope.CONTROLLER, false, Zone.HAND), 1);
    }

    /** "You gained life this turn". */
    public static Condition gainedLifeThisTurn() {
        return lifeGainedThisTurnAtLeast(1);
    }

    /** "You gained [minimum] or more life this turn". */
    public static Condition lifeGainedThisTurnAtLeast(int minimum) {
        return AmountComparison.atLeast(new LifeGainedThisTurn(CountScope.CONTROLLER), minimum);
    }

    /** "You didn't gain life this turn". */
    public static Condition didntGainLifeThisTurn() {
        return AmountComparison.atMost(new LifeGainedThisTurn(CountScope.CONTROLLER), 0);
    }

    /** "You lost life this turn". */
    public static Condition lostLifeThisTurn() {
        return lifeLostThisTurnAtLeast(1);
    }

    /** "You lost [minimum] or more life this turn". */
    public static Condition lifeLostThisTurnAtLeast(int minimum) {
        return AmountComparison.atLeast(new LifeLostThisTurn(CountScope.CONTROLLER), minimum);
    }

    /** "You didn't lose life this turn". */
    public static Condition didntLoseLifeThisTurn() {
        return AmountComparison.atMost(new LifeLostThisTurn(CountScope.CONTROLLER), 0);
    }

    /** "You were dealt damage this turn". */
    public static Condition wasDealtDamageThisTurn() {
        return damageDealtToYouThisTurnAtLeast(1);
    }

    /** "You were dealt [minimum] or more damage this turn". */
    public static Condition damageDealtToYouThisTurnAtLeast(int minimum) {
        return AmountComparison.atLeast(new DamageDealtToControllerThisTurn(), minimum);
    }

    /** "You've drawn [minimum] or more cards this turn". */
    public static Condition cardsDrawnThisTurnAtLeast(int minimum) {
        return AmountComparison.atLeast(new CardsDrawnThisTurn(CountScope.CONTROLLER), minimum);
    }

    /** "You discarded a card this turn". */
    public static Condition discardedCardThisTurn() {
        return AmountComparison.atLeast(new CardsDiscardedOrCycledThisTurn(), 1);
    }

    /** "[minimum] or more creatures died this turn", whoever controlled them; for one, {@link Morbid}. */
    public static Condition creaturesDiedThisTurnAtLeast(int minimum) {
        return AmountComparison.atLeast(new CreatureDeathsThisTurn(CountScope.ANY_PLAYER), minimum);
    }

    /** "A creature died under your control this turn". */
    public static Condition creatureDiedUnderYourControlThisTurn() {
        return creatureDiedUnderYourControlThisTurn(null);
    }

    /** "A [matching] creature died under your control this turn". */
    public static Condition creatureDiedUnderYourControlThisTurn(CardPredicate filter) {
        return AmountComparison.atLeast(new CreatureDeathsThisTurn(filter, CountScope.CONTROLLER), 1);
    }

    /** "A creature left the battlefield under your control this turn". */
    public static Condition creatureLeftBattlefieldUnderYourControlThisTurn() {
        return AmountComparison.atLeast(new CreaturesLeftBattlefieldThisTurn(CountScope.CONTROLLER), 1);
    }

    /** "You sacrificed a permanent this turn". */
    public static Condition sacrificedPermanentThisTurn() {
        return sacrificedPermanentThisTurn(null);
    }

    /** "You sacrificed a [matching] permanent this turn". */
    public static Condition sacrificedPermanentThisTurn(CardPredicate filter) {
        return permanentsSacrificedThisTurnAtLeast(1, filter);
    }

    /** "You sacrificed [minimum] or more [matching] permanents this turn". */
    public static Condition permanentsSacrificedThisTurnAtLeast(int minimum, CardPredicate filter) {
        return AmountComparison.atLeast(new PermanentsSacrificedThisTurn(filter, CountScope.CONTROLLER, false),
                minimum);
    }

    /** "[minimum] or more [matching] permanents entered the battlefield under your control this turn". */
    public static Condition permanentsEnteredThisTurnAtLeast(int minimum, CardPredicate filter) {
        return AmountComparison.atLeast(new PermanentsEnteredBattlefieldThisTurn(filter, CountScope.CONTROLLER),
                minimum);
    }

    /** "Another [matching] permanent entered the battlefield under your control this turn". */
    public static Condition anotherPermanentEnteredThisTurn(CardPredicate filter) {
        return AmountComparison.atLeast(
                new PermanentsEnteredBattlefieldThisTurn(filter, CountScope.CONTROLLER, false, true), 1);
    }

    /** "You created a token this turn". */
    public static Condition createdTokenThisTurn() {
        return AmountComparison.atLeast(new TokensCreatedThisTurn(), 1);
    }

    /** "You attacked with [minimum] or more creatures this turn". */
    public static Condition attackedWithCreaturesThisTurnAtLeast(int minimum) {
        return attackedWithCreaturesThisTurnAtLeast(minimum, null);
    }

    /** "You attacked with [minimum] or more [matching] creatures this turn", judged as they were declared. */
    public static Condition attackedWithCreaturesThisTurnAtLeast(int minimum, CardPredicate filter) {
        return AmountComparison.atLeast(new CreaturesAttackedThisTurn(filter, CountScope.CONTROLLER), minimum);
    }

    /** "No creatures attacked this turn". */
    public static Condition noCreaturesAttackedThisTurn() {
        return AmountComparison.atMost(new CreaturesAttackedThisTurn(CountScope.ANY_PLAYER), 0);
    }

    /** "You played [minimum] or more lands this turn". */
    public static Condition landsPlayedThisTurnAtLeast(int minimum) {
        return AmountComparison.atLeast(new LandsPlayedThisTurn(), minimum);
    }

    /** "You didn't play a land this turn". */
    public static Condition didntPlayLandThisTurn() {
        return AmountComparison.atMost(new LandsPlayedThisTurn(), 0);
    }

    /** "You descended this turn": a permanent card was put into your graveyard from anywhere (CR 700.11). */
    public static Condition descendedThisTurn() {
        return AmountComparison.atLeast(
                new CardsPutIntoGraveyardThisTurn(new CardIsPermanentPredicate(), CountScope.CONTROLLER), 1);
    }

    /** "A creature card was put into your graveyard from anywhere this turn". */
    public static Condition creatureCardPutIntoGraveyardThisTurn() {
        return AmountComparison.atLeast(new CardsPutIntoGraveyardThisTurn(new CardTypePredicate(CardType.CREATURE),
                CountScope.CONTROLLER), 1);
    }

    /** "[minimum] or more cards left your graveyard this turn". */
    public static Condition cardsLeftGraveyardThisTurnAtLeast(int minimum) {
        return AmountComparison.atLeast(new CardsLeftGraveyardThisTurn(null, CountScope.CONTROLLER), minimum);
    }

    /**
     * The value of the trigger event, or the one an earlier step of the resolution left, is {@code minimum} or more:
     * "3 or more damage", "if excess damage was dealt this way".
     */
    public static Condition eventValueAtLeast(int minimum) {
        return AmountComparison.atLeast(new EventValue(), minimum);
    }

    /** "If X is [minimum] or more". */
    public static Condition xAtLeast(int minimum) {
        return AmountComparison.atLeast(new XValue(), minimum);
    }

    /** "If [minimum] or more mana was spent to cast that spell", of a cast trigger. */
    public static Condition manaSpentOnThatSpellAtLeast(int minimum) {
        return AmountComparison.atLeast(new ManaSpentToCast(), minimum);
    }

    /** "If {G} was spent to cast this spell". */
    public static Condition spentToCast(ManaColor color) {
        return spentToCastAtLeast(1, color);
    }

    /** "If at least [minimum] [color] mana was spent to cast this spell". */
    public static Condition spentToCastAtLeast(int minimum, ManaColor color) {
        return AmountComparison.atLeast(new ManaOfColorSpentToCast(color), minimum);
    }

    /** "If {S} was spent to cast this spell": mana from a snow source. */
    public static Condition snowManaSpentToCast() {
        return AmountComparison.atLeast(new SnowManaSpentToCast(), 1);
    }

    /** "If mana from a Treasure was spent to cast this spell". */
    public static Condition treasureManaSpentToCast() {
        return AmountComparison.atLeast(new TreasureManaSpentToCast(), 1);
    }

    /** "If mana from a Treasure was spent to activate this ability", or the one whose activation triggered this one. */
    public static Condition treasureManaSpentToActivate() {
        return AmountComparison.atLeast(new TreasureManaSpentToActivate(), 1);
    }

    /** The additional cost {@code manaCost}, which can be paid more than once or beside others, was paid. */
    public static Condition additionalCostPaid(String manaCost) {
        return additionalCostPaid(manaCost, 1);
    }

    /** The repeatable additional cost {@code manaCost} was paid {@code times} times or more. */
    public static Condition additionalCostPaid(String manaCost, int times) {
        return AmountComparison.atLeast(new RepeatedAdditionalCostCount(manaCost), times);
    }

    /** "If this is the [nth] time this ability has resolved this turn". */
    public static Condition nthResolutionThisTurn(int nth) {
        return AmountComparison.exactly(new TimesSourceAbilityResolvedThisTurn(), nth);
    }

    /**
     * "[minimum] or more creatures" of an attack event, "this creature and at least two other creatures": the number of
     * attackers an attack event carries as its X.
     */
    public static Condition attackersAtLeast(int minimum) {
        return AmountComparison.atLeast(new XValue(), minimum);
    }

    /** "Exactly [number] creatures" of an attack event. */
    public static Condition attackersExactly(int number) {
        return AmountComparison.exactly(new XValue(), number);
    }

    /** "With one or more [matching] creatures" of your attack event. */
    public static Condition attackedWith(PermanentPredicate filter) {
        return attackedWithAtLeast(1, filter);
    }

    /** "With [minimum] or more [matching] creatures" of your attack event. */
    public static Condition attackedWithAtLeast(int minimum, PermanentPredicate filter) {
        return AmountComparison.atLeast(PermanentCount.declaredAttackers(filter), minimum);
    }

    /** "If you attacked with creatures with total power [minimum] or greater this combat" of your attack event. */
    public static Condition attackersTotalPowerAtLeast(int minimum) {
        return AmountComparison.atLeast(TotalPowerOfControlledCreatures.declaredAttackers(null), minimum);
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

    /** "An opponent has more [amount] than you", "you have less than an opponent". */
    public static PlayerComparison anOpponentHasMore(DynamicAmount amount) {
        return new PlayerComparison(CountScope.OPPONENTS, false, amount, Comparison.GREATER_THAN, 0);
    }

    /** "An opponent has at least [margin] more [amount] than you". */
    public static PlayerComparison anOpponentHasAtLeastMore(int margin, DynamicAmount amount) {
        return new PlayerComparison(CountScope.OPPONENTS, false, amount, Comparison.AT_LEAST, margin);
    }

    /** "You have more [amount] than an opponent". */
    public static PlayerComparison anOpponentHasLess(DynamicAmount amount) {
        return new PlayerComparison(CountScope.OPPONENTS, false, amount, Comparison.LESS_THAN, 0);
    }

    /** "You have less [amount] than each opponent". */
    public static PlayerComparison eachOpponentHasMore(DynamicAmount amount) {
        return new PlayerComparison(CountScope.OPPONENTS, true, amount, Comparison.GREATER_THAN, 0);
    }

    /** "You have more [amount] than each opponent", "than each other player". */
    public static PlayerComparison eachOpponentHasLess(DynamicAmount amount) {
        return new PlayerComparison(CountScope.OPPONENTS, true, amount, Comparison.LESS_THAN, 0);
    }

    /** "That player has more [amount] than you", of the player {@link #targetPlayer} names. */
    public static PlayerComparison targetPlayerHasMore(DynamicAmount amount) {
        return new PlayerComparison(CountScope.TARGET_PLAYER, false, amount, Comparison.GREATER_THAN, 0);
    }

    /** "You have more [amount] than that player", the player {@link #targetPlayer} names. */
    public static PlayerComparison targetPlayerHasLess(DynamicAmount amount) {
        return new PlayerComparison(CountScope.TARGET_PLAYER, false, amount, Comparison.LESS_THAN, 0);
    }

    /** "Defending player has more [amount] than you". */
    public static PlayerComparison defendingPlayerHasMore(DynamicAmount amount) {
        return new PlayerComparison(CountScope.DEFENDING_PLAYER, false, amount, Comparison.GREATER_THAN, 0);
    }

    /** "You have more [amount] than defending player". */
    public static PlayerComparison defendingPlayerHasLess(DynamicAmount amount) {
        return new PlayerComparison(CountScope.DEFENDING_PLAYER, false, amount, Comparison.LESS_THAN, 0);
    }

    /** "You have more [amount] than attacking player" of a blocking restriction: the active player (CR 506.2). */
    public static PlayerComparison attackingPlayerHasLess(DynamicAmount amount) {
        return new PlayerComparison(CountScope.ACTIVE_PLAYER, false, amount, Comparison.LESS_THAN, 0);
    }

    /** "If a player has more [amount] than each other player". */
    public static Condition onePlayerHasMost(DynamicAmount amount) {
        return anyPlayer(eachOpponentHasLess(amount));
    }

    /** "You have [minimum] or more opponents". */
    public static Condition opponentsAtLeast(int minimum) {
        return AmountComparison.atLeast(new PlayersInGame(), minimum + 1);
    }

    /** "You control a creature with the greatest power among creatures on the battlefield", tied or not. */
    public static Condition controlsGreatestPower() {
        return new ControlsPermanent(new PermanentHasGreatestPowerAmongAllCreaturesPredicate());
    }

    /**
     * Whether {@code condition} is a fact about a trigger event as it happened: a comparison of amounts that are
     * ({@link DynamicAmount#isEventFact}: the event's value, the attackers as declared, the Treasure mana spent on the
     * activation), or an {@link AllOf} / {@link AllConditions} of nothing else. As an intervening "if" (CR 603.4) it is
     * judged as the ability triggers; as the ability resolves the answer is the same, as the event already happened.
     */
    public static boolean isEventFact(Condition condition) {
        return switch (condition) {
            case AmountComparison compared -> compared.amount().isEventFact() && compared.other().isEventFact();
            case AllOf all -> !all.conditions().isEmpty() && all.conditions().stream().allMatch(Conditions::isEventFact);
            case AllConditions all -> !all.conditions().isEmpty()
                    && all.conditions().stream().allMatch(Conditions::isEventFact);
            case null, default -> false;
        };
    }

    /** Whether {@code condition}, or one it is made of, compares an amount that {@code which} accepts. */
    public static boolean compares(Condition condition, Predicate<DynamicAmount> which) {
        return switch (condition) {
            case AmountComparison compared -> which.test(compared.amount()) || which.test(compared.other());
            case NotCondition not -> compares(not.inner(), which);
            case AllOf all -> all.conditions().stream().anyMatch(part -> compares(part, which));
            case AllConditions all -> all.conditions().stream().anyMatch(part -> compares(part, which));
            case AnyOf any -> any.conditions().stream().anyMatch(part -> compares(part, which));
            case null, default -> false;
        };
    }
}
