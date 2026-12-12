package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CampusCrier.class})
class CampusCrierTest extends BaseCardTest {

    @Test
    @DisplayName("Exiling it from the graveyard creates a Jace token with 2 loyalty")
    void createsJaceToken() {
        harness.setGraveyard(player1, List.of(new CampusCrier()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateGraveyardAbility(player1, 0);
        harness.assertNotInGraveyard(player1, "Campus Crier");
        harness.passBothPriorities();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Campus Crier"));
    }

    @Test
    @DisplayName("A second activation adds 2 loyalty to the existing Jace token")
    void empowersExistingToken() {
        harness.setGraveyard(player1, List.of(new CampusCrier(), new CampusCrier()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Can be activated at instant speed during the opponent's turn")
    void instantSpeed() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.setGraveyard(player1, List.of(new CampusCrier()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(jaceTokens()).hasSize(1);
    }

    @Test
    @DisplayName("Can't be activated without {1}")
    void requiresMana() {
        harness.setGraveyard(player1, List.of(new CampusCrier()));

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Campus Crier");
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
