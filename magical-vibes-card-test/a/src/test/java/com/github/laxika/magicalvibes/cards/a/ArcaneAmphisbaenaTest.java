package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.j.JaceRealitySculptor;
import com.github.laxika.magicalvibes.cards.l.LastGasp;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcaneAmphisbaena.class, JaceRealitySculptor.class, LastGasp.class})
class ArcaneAmphisbaenaTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a Jace token with 2 loyalty")
    void entersEmpowersJace() {
        castAndResolveAmphisbaena(player1);

        harness.assertOnBattlefield(player1, "Arcane Amphisbaena");
        assertSingleJaceTokenWithLoyalty(player1, 2);
    }

    @Test
    @DisplayName("A second one entering puts two more loyalty counters on the existing Jace token")
    void secondEntryEmpowersExistingJace() {
        castAndResolveAmphisbaena(player1);
        castAndResolveAmphisbaena(player1);

        assertSingleJaceTokenWithLoyalty(player1, 4);
    }

    @Test
    @DisplayName("Jace is empowered even if the creature dies before its enters ability resolves")
    void empowersAfterCreatureDies() {
        harness.castFromHand(player1, new ArcaneAmphisbaena(), "{1}{G}");
        harness.passBothPriorities();
        assertThat(jaceTokens(player1)).isEmpty();

        harness.setHand(player1, List.of(new LastGasp()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Arcane Amphisbaena"));
        harness.assertInGraveyard(player1, "Arcane Amphisbaena");
        assertThat(jaceTokens(player1)).isEmpty();

        harness.passBothPriorities();

        assertSingleJaceTokenWithLoyalty(player1, 2);
    }

    @Test
    @DisplayName("A nontoken Jace gets no loyalty counters and a Jace token is created instead")
    void ignoresNontokenJace() {
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceRealitySculptor());
        jace.setCounterCount(CounterType.LOYALTY, 4);

        castAndResolveAmphisbaena(player1);

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertSingleJaceTokenWithLoyalty(player1, 2);
    }

    @Test
    @DisplayName("An opponent's Jace token gets no loyalty counters and you create your own")
    void ignoresOpponentsJaceToken() {
        castAndResolveAmphisbaena(player1);
        harness.forceActivePlayer(player2);

        castAndResolveAmphisbaena(player2);

        assertSingleJaceTokenWithLoyalty(player1, 2);
        assertSingleJaceTokenWithLoyalty(player2, 2);
    }

    private void castAndResolveAmphisbaena(Player player) {
        harness.castFromHand(player, new ArcaneAmphisbaena(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void assertSingleJaceTokenWithLoyalty(Player player, int loyalty) {
        assertThat(jaceTokens(player)).singleElement()
                .satisfies(jace -> assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(loyalty));
    }

    private List<Permanent> jaceTokens(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
