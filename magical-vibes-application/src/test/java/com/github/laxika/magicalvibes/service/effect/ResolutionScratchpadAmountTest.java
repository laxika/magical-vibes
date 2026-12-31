package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentColorCount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyNColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorCountEqualsAmountPredicate;
import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsDiscardedThisWay;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The amounts that read a resolving entry's scratchpad: "its power" / "its toughness" / "its mana value" after an
 * earlier step sacrificed a permanent, using its last-known information (CR 608.2h).
 */
class ResolutionScratchpadAmountTest {

    private AmountEvaluationService amountEvaluationService;
    private PredicateEvaluationService predicateEvaluationService;
    private GameQueryService gameQueryService;
    private GameData gd;
    private StackEntry entry;
    private UUID controllerId;

    @BeforeEach
    void setUp() {
        predicateEvaluationService = mock(PredicateEvaluationService.class);
        gameQueryService = mock(GameQueryService.class);
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        Card card = new Card();
        card.setName("Sacrifice then power");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(),
                List.of(new DrawCardEffect(1)));
    }

    private DepartureResult departure(Integer power, Integer toughness, boolean sacrificed) {
        return new DepartureResult(UUID.randomUUID(), Zone.GRAVEYARD, controllerId, UUID.randomUUID(),
                power, toughness, !sacrificed, sacrificed, controllerId, Set.of(), Set.of(), 2);
    }

    private int evaluate(com.github.laxika.magicalvibes.model.amount.DynamicAmount amount) {
        return amountEvaluationService.evaluate(gd, amount, AmountContext.forStackEntry(entry, null));
    }

    @Test
    @DisplayName("Power, toughness and mana value are the last-known values of what was sacrificed this way")
    void statsAreTheLastKnownValuesOfWhatWasSacrificed() {
        entry.recordDepartures(List.of(departure(5, 3, true)));

        assertThat(evaluate(AmountThisWay.sacrificedPower())).isEqualTo(5);
        assertThat(evaluate(AmountThisWay.sacrificedToughness())).isEqualTo(3);
        assertThat(evaluate(AmountThisWay.sacrificedManaValue())).isEqualTo(2);
    }

    @Test
    @DisplayName("Several sacrificed permanents add up; a negative power lowers the total, which is at least zero")
    void severalPermanentsAddUpAndNegativePowerLowersTheTotal() {
        entry.recordDepartures(List.of(departure(4, 4, true), departure(-2, 1, true), departure(null, null, true)));

        assertThat(evaluate(AmountThisWay.sacrificedPower())).isEqualTo(2);
        assertThat(evaluate(AmountThisWay.sacrificedToughness())).isEqualTo(5);

        entry.recordDepartures(List.of(departure(1, 1, true), departure(-3, 1, true)));

        assertThat(evaluate(AmountThisWay.sacrificedPower())).isZero();
    }

    @Test
    @DisplayName("A destroyed permanent is not counted as sacrificed")
    void destroyedPermanentIsNotCounted() {
        entry.recordDepartures(List.of(departure(4, 4, false)));

        assertThat(evaluate(AmountThisWay.sacrificedPower())).isZero();
    }

    @Test
    @DisplayName("Nothing sacrificed this way is zero")
    void nothingRemovedThisWayIsZero() {
        entry.recordDepartures(List.of());

        assertThat(evaluate(AmountThisWay.sacrificedPower())).isZero();
    }

    @Test
    @DisplayName("Only a step that records the objects it acted on has their stats")
    void statOfAnotherKindIsRefused() {
        assertThatThrownBy(() -> new AmountThisWay(StepKind.DRAW, AmountThisWay.Stat.POWER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A destroyed permanent exiled instead of put into a graveyard was destroyed but didn't die")
    void diedCountsOnlyWhatWentToAGraveyard() {
        entry.recordDestroyDepartures(List.of(destroyed(Zone.GRAVEYARD, controllerId),
                destroyed(Zone.EXILE, controllerId)));

        assertThat(evaluate(new AmountThisWay(StepKind.DESTROY))).isEqualTo(2);
        assertThat(evaluate(AmountThisWay.died(StepKind.DESTROY))).isEqualTo(1);
    }

    @Test
    @DisplayName("Only the permanents the amount's controller controlled as they were destroyed count as theirs")
    void yoursCountsOnlyTheAmountControllersPermanents() {
        UUID opponentId = UUID.randomUUID();
        entry.recordDestroyDepartures(List.of(destroyed(Zone.GRAVEYARD, controllerId),
                destroyed(Zone.GRAVEYARD, opponentId), destroyed(Zone.GRAVEYARD, opponentId)));
        AmountThisWay yours = new AmountThisWay(StepKind.DESTROY).controlledByYou();

        assertThat(evaluate(yours)).isEqualTo(1);
        assertThat(amountEvaluationService.evaluate(gd, yours,
                AmountContext.forStackEntry(entry, null).withControllerId(opponentId))).isEqualTo(2);
    }

    @Test
    @DisplayName("A cast step's mana value totals the spells on the stack it cast, for each player only those they own")
    void castManaValueTotalsTheSpellsOfTheirOwner() {
        UUID opponentId = UUID.randomUUID();
        StackEntry own = spellOf(controllerId, "{2}{R}");
        StackEntry first = spellOf(opponentId, "{1}{G}");
        StackEntry second = spellOf(opponentId, "{4}");
        StackEntry castEarlier = spellOf(opponentId, "{5}");
        gd.stack.addAll(List.of(castEarlier, own, first, second));
        entry.recordStep(StepKind.CAST, StepOutcome.ofObjects(Stream.of(own, first, second)
                .map(spell -> spell.getCard().getId()).toList(), List.of()));

        assertThat(evaluate(new AmountThisWay(StepKind.CAST, AmountThisWay.Stat.MANA_VALUE))).isEqualTo(9);
        assertThat(evaluate(AmountThisWay.manaValueOfYourSpellsCast())).isEqualTo(3);
        assertThat(amountEvaluationService.evaluate(gd, AmountThisWay.manaValueOfYourSpellsCast(),
                AmountContext.forStackEntry(entry, null).withControllerId(opponentId))).isEqualTo(6);
    }

    private StackEntry spellOf(UUID ownerId, String manaCost) {
        Card card = new Card();
        card.setName("Spell");
        card.setManaCost(manaCost);
        card.setOwnerId(ownerId);
        return new StackEntry(StackEntryType.CREATURE_SPELL, card, controllerId, card.getName(), List.of());
    }

    @Test
    @DisplayName("Only a removal step records whether and whose what it removed died")
    void diedOfAnotherKindIsRefused() {
        assertThatThrownBy(() -> AmountThisWay.died(StepKind.DRAW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AmountThisWay(StepKind.CREATE_TOKEN).controlledByYou())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AmountThisWay.died(StepKind.EXILE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AmountThisWay.stillExiled().controlledByYou())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("An exile step's count and power read only what the amount's controller controlled as it left")
    void exiledYoursCountsOnlyTheAmountControllersPermanents() {
        UUID opponentId = UUID.randomUUID();
        UUID own = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID notAPermanent = UUID.randomUUID();
        entry.recordStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(own, first, second, notAPermanent),
                List.of(controllerId, opponentId)).withLastKnownPermanents(List.of(
                new LastKnownCardStats(own, 5, 5, 3, List.of("Own"), controllerId),
                new LastKnownCardStats(first, 2, 2, 2, List.of("First"), opponentId),
                new LastKnownCardStats(second, 4, 4, 4, List.of("Second"), opponentId))));
        AmountThisWay count = new AmountThisWay(StepKind.EXILE).controlledByYou();
        AmountThisWay power = AmountThisWay.exiledPower().controlledByYou();
        AmountContext opponents = AmountContext.forStackEntry(entry, null).withControllerId(opponentId);

        assertThat(evaluate(count)).isEqualTo(1);
        assertThat(evaluate(power)).isEqualTo(5);
        assertThat(amountEvaluationService.evaluate(gd, count, opponents)).isEqualTo(2);
        assertThat(amountEvaluationService.evaluate(gd, power, opponents)).isEqualTo(6);
    }

    @Test
    @DisplayName("A destroy step's mana value is the total last-known mana value of what it destroyed")
    void destroyedManaValueIsTheTotalOfWhatWasDestroyed() {
        entry.recordDestroyDepartures(List.of(destroyed(Zone.GRAVEYARD, controllerId),
                destroyed(Zone.EXILE, controllerId), stayed(controllerId)));

        assertThat(evaluate(AmountThisWay.destroyedManaValue())).isEqualTo(4);
    }

    @Test
    @DisplayName("Including what wasn't destroyed counts every permanent the destroy step applied to, by its controller")
    void includingUnremovedCountsWhatStayedToo() {
        UUID opponentId = UUID.randomUUID();
        entry.recordDestroyDepartures(List.of(destroyed(Zone.GRAVEYARD, controllerId), stayed(opponentId),
                destroyed(Zone.EXILE, opponentId)));
        AmountThisWay applied = new AmountThisWay(StepKind.DESTROY).includingUnremoved();

        assertThat(evaluate(applied)).isEqualTo(3);
        assertThat(evaluate(new AmountThisWay(StepKind.DESTROY))).isEqualTo(2);
        assertThat(amountEvaluationService.evaluate(gd, applied.controlledByYou(),
                AmountContext.forStackEntry(entry, null).withControllerId(opponentId))).isEqualTo(2);
    }

    @Test
    @DisplayName("Including what wasn't destroyed reads nothing when a later destroy step recorded no departures")
    void includingUnremovedIgnoresAnOlderStepsDepartures() {
        entry.recordDestroyDepartures(List.of(stayed(controllerId)));
        entry.recordStep(StepKind.DESTROY, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of(controllerId)));

        assertThat(evaluate(new AmountThisWay(StepKind.DESTROY).includingUnremoved())).isZero();
    }

    @Test
    @DisplayName("Only a destroy step's count covers what it didn't remove, and not as deaths")
    void includingUnremovedOfAnotherKindIsRefused() {
        assertThatThrownBy(() -> new AmountThisWay(StepKind.SACRIFICE).includingUnremoved())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AmountThisWay.died(StepKind.DESTROY).includingUnremoved())
                .isInstanceOf(IllegalArgumentException.class);
    }

    private DepartureResult stayed(UUID controller) {
        return new DepartureResult(UUID.randomUUID(), Zone.BATTLEFIELD, null, null, 2, 2, false, false, controller,
                Set.of(), Set.of(), 2);
    }

    private DepartureResult destroyed(Zone destination, UUID lastKnownControllerId) {
        return new DepartureResult(UUID.randomUUID(), destination, lastKnownControllerId, UUID.randomUUID(),
                2, 2, true, false, lastKnownControllerId, Set.of(), Set.of(), 2);
    }

    @Test
    @DisplayName("A conditional amount reads the scratchpad")
    void conditionalAmountReadsTheScratchpad() {
        FixedIfCondition amount = new FixedIfCondition(HappenedThisWay.sacrificed(), 2, 0);
        assertThat(evaluate(amount)).isZero();

        entry.recordDepartures(List.of(departure(1, 1, true)));

        assertThat(evaluate(amount)).isEqualTo(2);
    }

    @Test
    @DisplayName("After a discard step each player's count is what they discarded, and the greatest is the most any one did")
    void discardStepIsCountedPerPlayer() {
        UUID opponentId = UUID.randomUUID();
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        entry.addToStep(StepKind.DISCARD, discardedBy(controllerId));
        entry.addToStep(StepKind.DISCARD, discardedBy(opponentId));
        entry.addToStep(StepKind.DISCARD, discardedBy(opponentId));
        entry.addToStep(StepKind.DISCARD, discardedBy(opponentId));

        assertThat(evaluate(new AmountThisWay(StepKind.DISCARD))).isEqualTo(4);
        assertThat(evaluate(AmountThisWay.discardedByYou())).isEqualTo(1);
        assertThat(amountEvaluationService.evaluate(gd, AmountThisWay.discardedByYou(),
                AmountContext.forStackEntry(entry, null).withControllerId(opponentId))).isEqualTo(3);
        assertThat(evaluate(AmountThisWay.greatestDiscardedByAPlayer())).isEqualTo(3);
    }

    @Test
    @DisplayName("After a secret choice of numbers each player's amount is their own number, and the highest is the greatest")
    void secretNumbersAreReadPerPlayer() {
        UUID opponentId = UUID.randomUUID();
        entry.recordStep(StepKind.CHOOSE_NUMBER, StepOutcome.ofAmount(2, List.of(controllerId, opponentId))
                .withAmountByPlayer(Map.of(controllerId, 0, opponentId, 7)));

        assertThat(evaluate(AmountThisWay.numberYouChose())).isZero();
        assertThat(amountEvaluationService.evaluate(gd, AmountThisWay.numberYouChose(),
                AmountContext.forStackEntry(entry, null).withControllerId(opponentId))).isEqualTo(7);
        assertThat(evaluate(AmountThisWay.highestNumberChosen())).isEqualTo(7);
    }

    @Test
    @DisplayName("No discard step reads zero as the greatest number a player discarded")
    void greatestDiscardedWithoutAStepIsZero() {
        assertThat(evaluate(AmountThisWay.greatestDiscardedByAPlayer())).isZero();
    }

    @Test
    @DisplayName("Only a step counted per player has a greatest part")
    void greatestOfAStepNotCountedPerPlayerIsRefused() {
        assertThatThrownBy(() -> new AmountThisWay(StepKind.TAP, AmountThisWay.Stat.MOST_BY_A_PLAYER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Two choice outcomes added together keep every choice")
    void choicesAddUp() {
        UUID permanentId = UUID.randomUUID();
        UUID opponentId = UUID.randomUUID();
        StepOutcome added = StepOutcome.ofChoices(List.of(new StepOutcome.Choice(controllerId, permanentId)),
                List.of()).plus(StepOutcome.ofChoices(List.of(new StepOutcome.Choice(opponentId, permanentId)),
                List.of()));

        assertThat(added.choices()).extracting(StepOutcome.Choice::chooserId).containsExactly(controllerId, opponentId);
        assertThat(added.whoChose(permanentId, controllerId)).containsExactly(controllerId, opponentId);
    }

    @Test
    @DisplayName("A discard step counts the discarded cards matching a filter and totals their power")
    void discardStepIsReadAsCards() {
        Card land = new Card();
        Card creature = new Card();
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        entry.addToStep(StepKind.DISCARD, discarded(land));
        entry.addToStep(StepKind.DISCARD, discarded(creature));
        CardTypePredicate isLand = new CardTypePredicate(CardType.LAND);
        when(gameQueryService.findCardById(gd, land.getId())).thenReturn(land);
        when(gameQueryService.findCardById(gd, creature.getId())).thenReturn(creature);
        when(predicateEvaluationService.matchesCardPredicate(eq(land), eq(isLand), any(), eq(gd), any()))
                .thenReturn(true);
        when(gameQueryService.getEffectiveCardPower(gd, creature)).thenReturn(5);

        assertThat(evaluate(AmountThisWay.discardedCards(isLand))).isEqualTo(1);
        assertThat(evaluate(AmountThisWay.discardedPower())).isEqualTo(5);
    }

    @Test
    @DisplayName("A discard step totals the mana value of the cards it discarded")
    void discardStepTotalsManaValue() {
        Card land = new Card();
        land.setType(CardType.LAND);
        Card sorcery = new Card();
        sorcery.setType(CardType.SORCERY);
        sorcery.setManaCost("{3}{R}");
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        entry.addToStep(StepKind.DISCARD, discarded(land));
        entry.addToStep(StepKind.DISCARD, discarded(sorcery));
        when(gameQueryService.findCardById(gd, land.getId())).thenReturn(land);
        when(gameQueryService.findCardById(gd, sorcery.getId())).thenReturn(sorcery);

        assertThat(evaluate(AmountThisWay.discardedManaValue())).isEqualTo(4);
    }

    @Test
    @DisplayName("A discard step totals the toughness of the cards it discarded")
    void discardStepTotalsToughness() {
        Card creature = new Card();
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        entry.addToStep(StepKind.DISCARD, discarded(creature));
        when(gameQueryService.findCardById(gd, creature.getId())).thenReturn(creature);
        when(gameQueryService.getEffectiveCardToughness(gd, creature)).thenReturn(3);

        assertThat(evaluate(new AmountThisWay(StepKind.DISCARD, AmountThisWay.Stat.TOUGHNESS))).isEqualTo(3);
    }

    @Test
    @DisplayName("The greatest mana value among the milled cards is the largest one, not their total")
    void greatestMilledManaValueIsTheLargest() {
        Card two = cardWithCost("{1}{R}");
        Card five = cardWithCost("{4}{R}");
        Card land = new Card();
        entry.recordStep(StepKind.MILL, StepOutcome.ofObjects(List.of(two.getId(), five.getId(), land.getId()),
                List.of(controllerId)));
        when(gameQueryService.findCardById(gd, two.getId())).thenReturn(two);
        when(gameQueryService.findCardById(gd, five.getId())).thenReturn(five);
        when(gameQueryService.findCardById(gd, land.getId())).thenReturn(land);

        assertThat(evaluate(AmountThisWay.greatestMilledManaValue())).isEqualTo(5);
        assertThat(evaluate(AmountThisWay.milledManaValue())).isEqualTo(7);
    }

    @Test
    @DisplayName("The greatest mana value of a mill step that milled nothing is zero")
    void greatestOfNothingIsZero() {
        entry.recordStep(StepKind.MILL, StepOutcome.NONE);

        assertThat(evaluate(AmountThisWay.greatestMilledManaValue())).isZero();
    }

    @Test
    @DisplayName("A mill step's power is read from each milled card as it is now")
    void millStepReadsPower() {
        Card creature = new Card();
        entry.recordStep(StepKind.MILL, StepOutcome.ofObjects(List.of(creature.getId()), List.of(controllerId)));
        when(gameQueryService.findCardById(gd, creature.getId())).thenReturn(creature);
        when(gameQueryService.getEffectiveCardPower(gd, creature)).thenReturn(4);

        assertThat(evaluate(new AmountThisWay(StepKind.MILL, AmountThisWay.Stat.POWER))).isEqualTo(4);
    }

    @Test
    @DisplayName("Only a power, toughness or mana value has a greatest, and never one kept negative")
    void greatestOfACountIsRefused() {
        assertThatThrownBy(() -> new AmountThisWay(StepKind.MILL).greatest())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AmountThisWay.exiledPower().keepingNegative().greatest())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A card choice's toughness is the chosen card's as it is now, in the hand it was chosen from")
    void chosenToughnessReadsTheChosenCard() {
        Card creature = new Card();
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(creature.getId()), List.of(controllerId)));
        when(gameQueryService.findCardById(gd, creature.getId())).thenReturn(creature);
        when(gameQueryService.getEffectiveCardToughness(gd, creature)).thenReturn(4);

        assertThat(evaluate(AmountThisWay.chosenToughness())).isEqualTo(4);
    }

    @Test
    @DisplayName("A permanent choice kept apart totals the chosen creatures' power as they are now, a negative one kept")
    void chosenPermanentsPowerTotalsTheChosenCreatures() {
        com.github.laxika.magicalvibes.model.Permanent bears =
                new com.github.laxika.magicalvibes.model.Permanent(new Card());
        com.github.laxika.magicalvibes.model.Permanent shrunk =
                new com.github.laxika.magicalvibes.model.Permanent(new Card());
        entry.recordStep(StepKind.CHOOSE_APART, StepOutcome.ofObjects(List.of(bears.getId(), shrunk.getId()),
                List.of(controllerId)));
        when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);
        when(gameQueryService.findPermanentById(gd, shrunk.getId())).thenReturn(shrunk);
        when(gameQueryService.isCreature(gd, bears)).thenReturn(true);
        when(gameQueryService.isCreature(gd, shrunk)).thenReturn(true);
        when(gameQueryService.getEffectivePower(gd, bears)).thenReturn(2);
        when(gameQueryService.getEffectivePower(gd, shrunk)).thenReturn(-5);
        when(gameQueryService.getEffectiveToughness(gd, bears)).thenReturn(2);
        when(gameQueryService.getEffectiveToughness(gd, shrunk)).thenReturn(1);

        assertThat(evaluate(AmountThisWay.chosenPermanentsPower(StepKind.CHOOSE_APART))).isEqualTo(-3);
        assertThat(evaluate(AmountThisWay.chosenPermanentsToughness(StepKind.CHOOSE_APART))).isEqualTo(3);
        assertThat(evaluate(AmountThisWay.chosenPermanentsPower(StepKind.CHOOSE_APART).difference())).isEqualTo(7);
    }

    @Test
    @DisplayName("Only a choice's outcome is read as chosen permanents")
    void chosenPermanentsRequireAChoice() {
        assertThat(evaluate(AmountThisWay.chosenPermanentsPower(StepKind.CHOOSE).difference())).isZero();
        assertThatThrownBy(() -> AmountThisWay.exiledPower().difference()).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AmountThisWay.chosenPermanentsPower(StepKind.EXILE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A put into a library reads a card from a graveyard as the step recorded it there")
    void putIntoLibraryPowerIsTheGraveyardPower() {
        Card creature = new Card();
        entry.recordStep(StepKind.PUT_INTO_LIBRARY, StepOutcome.ofObjects(List.of(creature.getId()),
                List.of(controllerId)).withLastKnownCards(List.of(new LastKnownCardStats(creature.getId(), 6, 6,
                3))));
        when(gameQueryService.findCardById(gd, creature.getId())).thenReturn(creature);
        when(gameQueryService.getEffectiveCardPower(gd, creature)).thenReturn(1);

        assertThat(evaluate(AmountThisWay.putIntoLibraryPower())).isEqualTo(6);
    }

    @Test
    @DisplayName("The card you own exiled this way is a card from another zone its owner owns")
    void manaValueExiledByYouReadsTheOwnersCard() {
        UUID opponentId = UUID.randomUUID();
        Card yours = cardWithCost("{2}{R}");
        yours.setOwnerId(controllerId);
        Card theirs = cardWithCost("{5}");
        theirs.setOwnerId(opponentId);
        entry.recordStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(yours.getId(), theirs.getId()),
                List.of(controllerId, opponentId)));
        when(gameQueryService.findCardById(gd, yours.getId())).thenReturn(yours);
        when(gameQueryService.findCardById(gd, theirs.getId())).thenReturn(theirs);

        assertThat(evaluate(AmountThisWay.manaValueExiledByYou())).isEqualTo(3);
        assertThat(amountEvaluationService.evaluate(gd, AmountThisWay.manaValueExiledByYou(),
                AmountContext.forStackEntry(entry, null).withControllerId(opponentId))).isEqualTo(5);
    }

    private static Card cardWithCost(String manaCost) {
        Card card = new Card();
        card.setManaCost(manaCost);
        return card;
    }

    @Test
    @DisplayName("The card types among the cards discarded this way count each card wherever it went")
    void cardTypesAmongDiscardedCardsReadTheDiscardStep() {
        Card artifactCreature = new Card();
        artifactCreature.setType(CardType.CREATURE);
        artifactCreature.setAdditionalTypes(Set.of(CardType.ARTIFACT));
        Card instant = new Card();
        instant.setType(CardType.INSTANT);
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        entry.addToStep(StepKind.DISCARD, discarded(artifactCreature));
        entry.addToStep(StepKind.DISCARD, discarded(instant));
        when(gameQueryService.findCardById(gd, artifactCreature.getId())).thenReturn(artifactCreature);
        when(gameQueryService.findCardById(gd, instant.getId())).thenReturn(instant);

        assertThat(evaluate(new CardTypesAmongCardsDiscardedThisWay())).isEqualTo(3);
    }

    @Test
    @DisplayName("A discard step's filtered count is of all the cards, not one player's")
    void discardedCardsOfOnePlayerAreRefused() {
        assertThatThrownBy(() -> new AmountThisWay(StepKind.DISCARD, AmountThisWay.Stat.AMOUNT, null, true, false,
                false, new CardTypePredicate(CardType.LAND)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A mill step counts the milled cards matching a filter, in a graveyard or exiled instead")
    void millStepCountsMatchingCardsInEitherPublicZone() {
        Card inGraveyard = new Card();
        Card exiledInstead = new Card();
        entry.recordStep(StepKind.MILL, StepOutcome.ofObjects(List.of(inGraveyard.getId(), exiledInstead.getId()),
                List.of(controllerId, controllerId)));
        CardTypePredicate isCreature = new CardTypePredicate(CardType.CREATURE);
        when(gameQueryService.findCardById(gd, inGraveyard.getId())).thenReturn(inGraveyard);
        when(gameQueryService.findCardById(gd, exiledInstead.getId())).thenReturn(exiledInstead);
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(isCreature), any(), eq(gd), any()))
                .thenReturn(true);

        assertThat(evaluate(AmountThisWay.milledCards(isCreature))).isEqualTo(2);
    }

    @Test
    @DisplayName("A mill step's put-into-a-graveyard count leaves out a milled card a replacement exiled instead")
    void millStepIntoGraveyardCountsOnlyGraveyardCards() {
        Card inGraveyard = new Card();
        Card exiledInstead = new Card();
        entry.recordStep(StepKind.MILL, StepOutcome.ofObjects(List.of(inGraveyard.getId(), exiledInstead.getId()),
                List.of(controllerId, controllerId)));
        CardTypePredicate isCreature = new CardTypePredicate(CardType.CREATURE);
        when(gameQueryService.findCardInGraveyardById(gd, inGraveyard.getId())).thenReturn(inGraveyard);
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(isCreature), any(), eq(gd), any()))
                .thenReturn(true);

        assertThat(evaluate(AmountThisWay.milledIntoGraveyard(isCreature))).isEqualTo(1);
    }

    @Test
    @DisplayName("Only a mill step counts the cards it put into a graveyard")
    void inGraveyardCountOfAnotherStepIsRefused() {
        assertThatThrownBy(() -> new AmountThisWay(StepKind.DISCARD, AmountThisWay.Stat.IN_GRAVEYARD, null, false,
                false, false, new CardTypePredicate(CardType.LAND)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A damage step counts each permanent it dealt damage to once, if it still matches the filter")
    void damageStepCountsMatchingPermanentsDealtDamage() {
        Permanent creature = new Permanent(new Card());
        Permanent planeswalker = new Permanent(new Card());
        UUID gone = UUID.randomUUID();
        entry.recordStep(StepKind.DEAL_DAMAGE, new StepOutcome(7,
                List.of(creature.getId(), creature.getId(), planeswalker.getId(), gone), List.of()));
        PermanentIsCreaturePredicate isCreature = new PermanentIsCreaturePredicate();
        when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);
        when(gameQueryService.findPermanentById(gd, planeswalker.getId())).thenReturn(planeswalker);
        when(predicateEvaluationService.matchesPermanentPredicate(eq(creature), eq(isCreature),
                any(FilterContext.class))).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(eq(planeswalker), eq(isCreature),
                any(FilterContext.class))).thenReturn(false);

        assertThat(evaluate(AmountThisWay.permanentsDealtDamage(isCreature))).isEqualTo(1);
        assertThat(evaluate(new AmountThisWay(StepKind.DEAL_DAMAGE))).isEqualTo(7);
    }

    @Test
    @DisplayName("A tap step's count for one player is of the permanents that player controls")
    void tapStepCountsWhatThePlayerControls() {
        UUID opponentId = UUID.randomUUID();
        UUID own = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        entry.recordStep(StepKind.TAP, StepOutcome.ofObjects(List.of(own, first, second), List.of(controllerId)));
        when(gameQueryService.findPermanentController(gd, own)).thenReturn(controllerId);
        when(gameQueryService.findPermanentController(gd, first)).thenReturn(opponentId);
        when(gameQueryService.findPermanentController(gd, second)).thenReturn(opponentId);
        AmountThisWay tapped = new AmountThisWay(StepKind.TAP);

        assertThat(evaluate(tapped)).isEqualTo(3);
        assertThat(evaluate(tapped.controlledByYou())).isEqualTo(1);
        assertThat(amountEvaluationService.evaluate(gd, tapped.controlledByYou(),
                AmountContext.forStackEntry(entry, null).withControllerId(opponentId))).isEqualTo(2);
    }

    @Test
    @DisplayName("A damage step that dealt no damage to a permanent counts none")
    void damageStepWithoutPermanentsCountsNone() {
        entry.recordStep(StepKind.DEAL_DAMAGE, new StepOutcome(3, List.of(), List.of(UUID.randomUUID())));

        assertThat(evaluate(AmountThisWay.permanentsDealtDamage(new PermanentIsCreaturePredicate()))).isZero();
    }

    @Test
    @DisplayName("Only a removal step or a damage step's count takes a permanent filter")
    void permanentFilterOfAnotherStepIsRefused() {
        assertThatThrownBy(() -> new AmountThisWay(StepKind.TAP, AmountThisWay.Stat.AMOUNT,
                new PermanentIsCreaturePredicate(), false, false, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AmountThisWay(StepKind.DEAL_DAMAGE, AmountThisWay.Stat.AMOUNT,
                new PermanentIsCreaturePredicate(), true, false, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private StepOutcome discarded(Card card) {
        return new StepOutcome(1, List.of(card.getId()), List.of(controllerId), List.of(), List.of(), List.of(), 0,
                java.util.Map.of(controllerId, 1));
    }

    private StepOutcome discardedBy(UUID playerId) {
        return new StepOutcome(1, List.of(UUID.randomUUID()), List.of(playerId), List.of(), List.of(), List.of(), 0,
                java.util.Map.of(playerId, 1));
    }

    @Test
    @DisplayName("\"Exactly that many colors plus one\" is bound to the colors of the permanent sacrificed as a cost")
    void colorCountFilterIsBoundToTheSacrificedPermanent() {
        entry.setSacrificedColorCount(2);
        var oneMoreColor = new CardColorCountEqualsAmountPredicate(
                new Sum(new SacrificedPermanentColorCount(), new Fixed(1)));

        assertThat(evaluate(new SacrificedPermanentColorCount())).isEqualTo(2);
        assertThat(amountEvaluationService.bindAmounts(gd, oneMoreColor, AmountContext.forStackEntry(entry, null)))
                .isEqualTo(new CardHasExactlyNColorsPredicate(3));
    }
}
