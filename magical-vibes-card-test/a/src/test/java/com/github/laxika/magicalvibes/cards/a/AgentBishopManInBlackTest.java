package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.o.OmniCheesePizza;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgentBishopManInBlack.class, ActionNewsCrew.class, OmniCheesePizza.class})
class AgentBishopManInBlackTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a +1/+1 counter on each of two target creatures, whoever controls them")
    void putsCountersOnUpToTwoTargetCreatures() {
        harness.addToBattlefield(player1, new AgentBishopManInBlack());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new ActionNewsCrew());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new ActionNewsCrew());

        advanceToCombat(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("May choose no targets, and then no creature gets a counter")
    void mayChooseNoCreatures() {
        harness.addToBattlefield(player1, new AgentBishopManInBlack());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ActionNewsCrew());

        advanceToCombat(player1);

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Does not trigger at the beginning of combat on an opponent's turn")
    void doesNotTriggerDuringOpponentCombat() {
        harness.addToBattlefield(player1, new AgentBishopManInBlack());
        harness.addToBattlefield(player1, new ActionNewsCrew());

        advanceToCombat(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("May target only itself")
    void mayChooseOnlyItself() {
        Permanent bishop = harness.addToBattlefieldAndReturn(player1, new AgentBishopManInBlack());

        advanceToCombat(player1);

        harness.handleMultiplePermanentsChosen(player1, List.of(bishop.getId()));
        harness.passBothPriorities();

        assertThat(bishop.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The remaining target still gets its counter when the other target leaves the battlefield")
    void stillPutsCounterOnRemainingTargetWhenOtherTargetLeaves() {
        harness.addToBattlefield(player1, new AgentBishopManInBlack());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new ActionNewsCrew());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new ActionNewsCrew());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(first);
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability still resolves after Agent Bishop leaves the battlefield")
    void resolvesAfterBishopLeavesBattlefield() {
        Permanent bishop = harness.addToBattlefieldAndReturn(player1, new AgentBishopManInBlack());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ActionNewsCrew());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(bishop);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new AgentBishopManInBlack());
        Permanent pizza = harness.addToBattlefieldAndReturn(player1, new OmniCheesePizza());

        advanceToCombat(player1);

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(pizza.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target three creatures")
    void cannotTargetThreeCreatures() {
        Permanent bishop = harness.addToBattlefieldAndReturn(player1, new AgentBishopManInBlack());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new ActionNewsCrew());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new ActionNewsCrew());

        advanceToCombat(player1);

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1,
                List.of(bishop.getId(), first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target the same creature twice")
    void cannotTargetSameCreatureTwice() {
        Permanent bishop = harness.addToBattlefieldAndReturn(player1, new AgentBishopManInBlack());
        harness.addToBattlefield(player1, new ActionNewsCrew());

        advanceToCombat(player1);

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1,
                List.of(bishop.getId(), bishop.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }
}
