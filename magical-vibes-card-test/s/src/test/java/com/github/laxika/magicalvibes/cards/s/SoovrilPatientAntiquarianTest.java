package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GraveyardShovel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SoovrilPatientAntiquarian.class, GraveyardShovel.class, GrizzlyBears.class, Plains.class})
class SoovrilPatientAntiquarianTest extends BaseCardTest {

    @Test
    @DisplayName("Puts two time counters on a card exiled from your graveyard this turn, leaving it suspended")
    void putsTwoCountersOnOwnCardExiledFromGraveyardAndGivesItSuspend() {
        GrizzlyBears target = new GrizzlyBears();
        harness.addToBattlefield(player1, new GraveyardShovel());
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        addCreatureReady(player1, new SoovrilPatientAntiquarian());
        harness.activateAbility(player1, 1, null, target.getId(), Zone.EXILE);
        harness.passBothPriorities();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(target.getId(), 2);
        assertThat(gd.exiledCardsWithNonSuspendTimeCounters).doesNotContain(target.getId());
    }

    @Test
    @DisplayName("Adds two time counters to a card that already has time counters")
    void addsCountersToAnAlreadySuspendedCard() {
        GrizzlyBears target = new GrizzlyBears();
        harness.addToBattlefield(player1, new GraveyardShovel());
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        gd.setExiledCardCounters(target.getId(), CounterType.TIME, 1);

        addCreatureReady(player1, new SoovrilPatientAntiquarian());
        harness.activateAbility(player1, 1, null, target.getId(), Zone.EXILE);
        harness.passBothPriorities();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(target.getId(), 3);
    }

    @Test
    @DisplayName("Can't target a card in exile that didn't come from a graveyard")
    void cannotTargetCardNotExiledFromOwnGraveyardThisTurn() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setExile(player1, List.of(target));
        addCreatureReady(player1, new SoovrilPatientAntiquarian());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId(), Zone.EXILE))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a land card exiled from your graveyard this turn")
    void cannotTargetLandExiledFromOwnGraveyardThisTurn() {
        Plains target = new Plains();
        harness.addToBattlefield(player1, new GraveyardShovel());
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        addCreatureReady(player1, new SoovrilPatientAntiquarian());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, target.getId(), Zone.EXILE))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(target.getId());
    }

    @Test
    @DisplayName("Can't target a card exiled from an opponent's graveyard this turn")
    void cannotTargetCardExiledFromOpponentsGraveyardThisTurn() {
        GrizzlyBears target = new GrizzlyBears();
        harness.addToBattlefield(player1, new GraveyardShovel());
        harness.setGraveyard(player2, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        addCreatureReady(player1, new SoovrilPatientAntiquarian());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, target.getId(), Zone.EXILE))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(target.getId());
    }

    @Test
    @DisplayName("The gained suspend counts down on its owner's upkeep and casts the card without paying its mana cost")
    void grantedSuspendCountsDownOnlyOnOwnersUpkeepAndCastsWithoutMana() {
        GrizzlyBears target = new GrizzlyBears();
        harness.addToBattlefield(player1, new GraveyardShovel());
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        addCreatureReady(player1, new SoovrilPatientAntiquarian());
        harness.activateAbility(player1, 1, null, target.getId(), Zone.EXILE);
        harness.passBothPriorities();

        advanceToUpkeep(player2);
        resolveAllTriggers();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(target.getId(), 2);

        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(target.getId(), 1);

        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(target);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(target.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> assertThat(permanent.getCard()).isSameAs(target));
    }

    @Test
    @DisplayName("A card with time counters but no suspend gains suspend")
    void cardWithTimeCountersButNoSuspendGainsSuspend() {
        GrizzlyBears target = new GrizzlyBears();
        harness.addToBattlefield(player1, new GraveyardShovel());
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        gd.setExiledCardCounters(target.getId(), CounterType.TIME, 1);
        gd.exiledCardsWithNonSuspendTimeCounters.add(target.getId());
        assertThat(gd.isSuspended(target.getId())).isFalse();

        addCreatureReady(player1, new SoovrilPatientAntiquarian());
        harness.activateAbility(player1, 1, null, target.getId(), Zone.EXILE);
        harness.passBothPriorities();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(target.getId(), 3);
        assertThat(gd.isSuspended(target.getId())).isTrue();
    }

    @Test
    @DisplayName("Can't target a card exiled from your graveyard on an earlier turn")
    void cannotTargetCardExiledFromOwnGraveyardOnAnEarlierTurn() {
        GrizzlyBears target = new GrizzlyBears();
        harness.addToBattlefield(player1, new GraveyardShovel());
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        advanceToUpkeep(player1);
        addCreatureReady(player1, new SoovrilPatientAntiquarian());

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(target);
        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, target.getId(), Zone.EXILE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("put into exile from a graveyard this turn");
    }
}
