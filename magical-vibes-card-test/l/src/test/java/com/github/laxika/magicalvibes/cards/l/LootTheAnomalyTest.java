package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.d.DoranTheSiegeTower;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LootTheAnomaly.class, GrizzlyBears.class, AjaniGoldmane.class, DoranTheSiegeTower.class})
class LootTheAnomalyTest extends BaseCardTest {

    @Test
    @DisplayName("Negative power assigns combat damage as though it were positive")
    void negativePowerDealsAbsoluteCombatDamage() {
        harness.setLife(player2, 20);
        Permanent loot = addCreatureReady(player1, new LootTheAnomaly());
        loot.setAttacking(true);

        resolveCombat();

        assertThat(gqs.getEffectivePower(gd, loot)).isEqualTo(-2);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Power-based noncombat damage still reads the real negative power")
    void powerBasedDamageStillUsesRealPower() {
        Permanent loot = addCreatureReady(player1, new LootTheAnomaly());

        assertThat(gqs.getPowerBasedDamage(gd, loot)).isZero();
        assertThat(gqs.getEffectiveCombatDamage(gd, loot)).isEqualTo(2);
    }

    @Test
    @DisplayName("Sacrificing another creature gives -2/-0, raising the combat damage he assigns")
    void sacrificeCreatureLowersPowerAndRaisesCombatDamage() {
        harness.setLife(player2, 20);
        Permanent loot = addCreatureReady(player1, new LootTheAnomaly());
        harness.addToBattlefield(player1, new GrizzlyBears());
        fillGraveyard(7);

        harness.activateAbility(player1, 0, null, null);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, loot)).isEqualTo(-4);
        assertThat(gqs.getEffectiveToughness(gd, loot)).isEqualTo(4);

        loot.setAttacking(true);
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Can sacrifice a planeswalker")
    void canSacrificePlaneswalker() {
        Permanent loot = addCreatureReady(player1, new LootTheAnomaly());
        harness.addToBattlefield(player1, new AjaniGoldmane());
        fillGraveyard(7);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ajani Goldmane");
        assertThat(gqs.getEffectivePower(gd, loot)).isEqualTo(-4);
    }

    @Test
    @DisplayName("Can't sacrifice Loot himself")
    void cannotSacrificeItself() {
        addCreatureReady(player1, new LootTheAnomaly());
        fillGraveyard(7);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't activate with fewer than seven cards in graveyard")
    void requiresThreshold() {
        addCreatureReady(player1, new LootTheAnomaly());
        harness.addToBattlefield(player1, new GrizzlyBears());
        fillGraveyard(6);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An effect assigning combat damage by toughness takes precedence")
    void toughnessAssignmentTakesPrecedence() {
        harness.setLife(player2, 20);
        addCreatureReady(player2, new DoranTheSiegeTower());
        Permanent loot = addCreatureReady(player1, new LootTheAnomaly());
        loot.setAttacking(true);

        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    private void fillGraveyard(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new GrizzlyBears());
        }
        harness.setGraveyard(player1, cards);
    }
}
