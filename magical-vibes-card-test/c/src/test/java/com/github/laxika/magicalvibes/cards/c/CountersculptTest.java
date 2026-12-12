package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Countersculpt.class, GrizzlyBears.class, JaceBeleren.class})
class CountersculptTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {1} counters the target spell and creates a Jace token with 1 loyalty")
    void paysManaCountersAndEmpowers() {
        GrizzlyBears bears = castBearsForOpponent();
        harness.setHand(player1, List.of(new Countersculpt()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }

    @Test
    @DisplayName("Beholding a Jace card from hand lets it be cast for {U}{U}")
    void beholdsJaceFromHand() {
        GrizzlyBears bears = castBearsForOpponent();
        harness.setHand(player1, List.of(new Countersculpt(), new JaceBeleren()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstantWithBehold(player1, 0, bears.getId(), List.of(), List.of(1));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInHand(player1, "Jace Beleren");
        assertThat(jaceTokens()).hasSize(1);
    }

    @Test
    @DisplayName("Beholding a Jace you control lets it be cast for {U}{U}")
    void beholdsControlledJace() {
        Permanent beleren = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        beleren.setCounterCount(CounterType.LOYALTY, 3);
        GrizzlyBears bears = castBearsForOpponent();
        harness.setHand(player1, List.of(new Countersculpt()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstantWithBehold(player1, 0, bears.getId(), List.of(beleren.getId()), List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(beleren.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(jaceTokens()).hasSize(1);
    }

    @Test
    @DisplayName("Can't be cast for only {U}{U} without beholding a Jace")
    void requiresJaceOrExtraMana() {
        GrizzlyBears bears = castBearsForOpponent();
        harness.setHand(player1, List.of(new Countersculpt()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Doesn't empower Jace if the target spell has left the stack")
    void fizzlesWithoutEmpowering() {
        GrizzlyBears bears = castBearsForOpponent();
        harness.setHand(player1, List.of(new Countersculpt()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0, bears.getId());
        gd.stack.removeIf(entry -> entry.getCard() == bears);
        harness.passBothPriorities();

        assertThat(jaceTokens()).isEmpty();
    }

    private GrizzlyBears castBearsForOpponent() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(bears));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        return bears;
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
