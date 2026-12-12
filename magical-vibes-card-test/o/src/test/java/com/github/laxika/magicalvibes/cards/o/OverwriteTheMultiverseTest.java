package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HexhavenBattalion;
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

@CardUsed({OverwriteTheMultiverse.class, GrizzlyBears.class, HexhavenBattalion.class})
class OverwriteTheMultiverseTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles every creature and creates a Jace token with that many loyalty counters")
    void exilesAllCreaturesAndEmpowersJace() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castOverwrite();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).hasSize(2);
        List<Permanent> jaces = tokensNamed("Jace");
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Exiling no creatures creates a Jace token with 0 loyalty, which dies")
    void noCreaturesJaceDies() {
        castOverwrite();

        assertThat(tokensNamed("Jace")).isEmpty();
    }

    @Test
    @DisplayName("An existing Jace token is empowered and not exiled")
    void empowersExistingJace() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new HexhavenBattalion()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        harness.addToBattlefield(player2, new GrizzlyBears());

        castOverwrite();

        List<Permanent> jaces = tokensNamed("Jace");
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2 + 4);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> "Cadet".equals(p.getCard().getName()));
    }

    private void castOverwrite() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new OverwriteTheMultiverse()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }

    private List<Permanent> tokensNamed(String name) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && name.equals(p.getCard().getName()))
                .toList();
    }
}
