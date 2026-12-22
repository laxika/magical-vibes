package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DeepFreeze;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.SwornDefender;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AesthirGlider.class, SwornDefender.class, SerraAngel.class, DeepFreeze.class})
class AesthirGliderTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Aesthir Glider puts it on the battlefield")
    void castingPutsOnBattlefield() {
        harness.setHand(player1, List.of(new AesthirGlider()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()).get(0).getCard())
                .isInstanceOf(AesthirGlider.class);
    }

    @Test
    @DisplayName("Aesthir Glider cannot be declared as a blocker")
    void cannotBeDeclaredAsBlocker() {
        addCreatureReady(player2, new AesthirGlider());

        addCreatureReady(player1, new SwornDefender());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid blocker index");
    }

    @Test
    @DisplayName("Flying prevents a nonflying creature from blocking Aesthir Glider")
    void flyingPreventsNonflyingCreatureFromBlocking() {
        addCreatureReady(player1, new AesthirGlider());
        addCreatureReady(player2, new SwornDefender());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("(flying)");
    }

    @Test
    @DisplayName("Aesthir Glider cannot block even a flying attacker")
    void cannotBlockFlyingAttacker() {
        addCreatureReady(player1, new AesthirGlider());
        addCreatureReady(player2, new AesthirGlider());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid blocker index");
    }

    @Test
    @DisplayName("A creature with flying can block Aesthir Glider")
    void flyingCreatureCanBlock() {
        addCreatureReady(player1, new AesthirGlider());
        Permanent angel = addCreatureReady(player2, new SerraAngel());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(angel.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Aesthir Glider can block after Deep Freeze removes its abilities")
    void canBlockAfterLosingAbilities() {
        addCreatureReady(player1, new SwornDefender());
        Permanent glider = addCreatureReady(player2, new AesthirGlider());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new DeepFreeze());
        aura.setAttachedTo(glider.getId());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(glider.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Aesthir Glider can attack and deal combat damage")
    void canAttackAndDealCombatDamage() {
        addCreatureReady(player1, new AesthirGlider());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        resolveCombat();

        harness.assertLife(player2, 18);
        harness.assertOnBattlefield(player1, "Aesthir Glider");
    }
}
