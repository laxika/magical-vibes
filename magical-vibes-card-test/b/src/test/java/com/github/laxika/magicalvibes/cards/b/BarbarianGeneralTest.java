package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.s.ShuCavalry;
import com.github.laxika.magicalvibes.cards.s.ShuFootSoldiers;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarbarianGeneral.class, AirElemental.class, GiantSpider.class, ShuCavalry.class,
        ShuFootSoldiers.class})
class BarbarianGeneralTest extends BaseCardTest {

    @Test
    @DisplayName("Barbarian General can't be blocked by a creature without horsemanship")
    void cannotBeBlockedByCreatureWithoutHorsemanship() {
        Permanent blocker = addCreatureReady(player2, new ShuFootSoldiers());
        addCreatureReady(player1, new BarbarianGeneral());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(
                        gd.playerBattlefields.get(player2.getId()).indexOf(blocker), 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("horsemanship");
    }

    @Test
    @DisplayName("Barbarian General can be blocked by a creature with horsemanship")
    void canBeBlockedByCreatureWithHorsemanship() {
        Permanent blocker = addCreatureReady(player2, new ShuCavalry());
        addCreatureReady(player1, new BarbarianGeneral());

        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @CardUsed({BarbarianGeneral.class, AirElemental.class, GiantSpider.class})
    @DisplayName("Barbarian General can't be blocked by creatures with flying or reach")
    void cannotBeBlockedByFlyingOrReach() {
        addCreatureReady(player2, new AirElemental());
        addCreatureReady(player2, new GiantSpider());
        addCreatureReady(player1, new BarbarianGeneral());

        declareAttackersAndPrepareBlockers(List.of(0));

        for (int blockerIndex : List.of(0, 1)) {
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                    List.of(new BlockerAssignment(blockerIndex, 0))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("horsemanship");
        }
    }

    @Test
    @CardUsed({BarbarianGeneral.class, AirElemental.class})
    @DisplayName("Barbarian General can't block a creature with flying")
    void cannotBlockFlyingCreature() {
        addCreatureReady(player1, new AirElemental());
        addCreatureReady(player2, new BarbarianGeneral());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("flying");
    }

    @Test
    @DisplayName("Barbarian General can block a creature without horsemanship")
    void canBlockCreatureWithoutHorsemanship() {
        addCreatureReady(player1, new ShuFootSoldiers());
        Permanent blocker = addCreatureReady(player2, new BarbarianGeneral());

        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }
}
