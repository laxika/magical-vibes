package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.t.TrainedArmodon;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Krakilin.class, TrainedArmodon.class})
class KrakilinTest extends BaseCardTest {

    @Test
    @DisplayName("Casting with X=3 enters as a 3/3 with three +1/+1 counters")
    void entersWithXCounters() {
        harness.setHand(player1, List.of(new Krakilin()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).build());
        harness.passBothPriorities();

        Permanent krakilin = findPermanent(player1, "Krakilin");
        assertThat(krakilin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, krakilin)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, krakilin)).isEqualTo(3);
    }

    @Test
    @DisplayName("Casting with X=0 enters as a 0/0 and dies to state-based actions")
    void xZeroDies() {
        harness.setHand(player1, List.of(new Krakilin()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Krakilin");
        harness.assertInGraveyard(player1, "Krakilin");
    }

    @Test
    @DisplayName("Activating {1}{G} grants a regeneration shield")
    void activationGrantsShield() {
        addKrakilinReady(player1, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        Permanent krakilin = findPermanent(player1, "Krakilin");
        assertThat(gd.regenerationShieldCount(krakilin.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration shield saves Krakilin from lethal combat damage")
    void regenSavesFromLethalCombat() {
        Permanent krakilin = addKrakilinReady(player1, 2);
        WaitingEffects.addRegenerationShields(gd, krakilin.getId(), 1);
        krakilin.setBlocking(true);

        Permanent attacker = addAttackerReady(player2);
        attacker.setAttacking(true);
        blockAttackerAt(krakilin, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Krakilin");
        Permanent survivor = findPermanent(player1, "Krakilin");
        assertThat(survivor.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(survivor.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("Krakilin dies to lethal combat damage without a shield")
    void diesWithoutShield() {
        Permanent krakilin = addKrakilinReady(player1, 2);
        krakilin.setBlocking(true);

        Permanent attacker = addAttackerReady(player2);
        attacker.setAttacking(true);
        blockAttackerAt(krakilin, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "Krakilin");
        harness.assertInGraveyard(player1, "Krakilin");
    }

    @Test
    @DisplayName("A tapped, summoning-sick Krakilin can activate regeneration")
    void canRegenerateWhileTappedAndSummoningSick() {
        Permanent krakilin = addKrakilinReady(player1, 2);
        krakilin.tap();
        krakilin.setSummoningSick(true);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(krakilin.getId())).isEqualTo(1);
        assertThat(krakilin.isTapped()).isTrue();
        assertThat(krakilin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The activated regeneration ability saves Krakilin in combat and preserves counters")
    void activatedShieldSavesFromCombat() {
        Permanent krakilin = addKrakilinReady(player1, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(krakilin.isTapped()).isFalse();
        krakilin.setBlocking(true);
        Permanent attacker = addAttackerReady(player2);
        attacker.setAttacking(true);
        blockAttackerAt(krakilin, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Krakilin");
        assertThat(krakilin.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(krakilin.getId())).isZero();
        assertThat(krakilin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(krakilin.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("A regeneration shield cannot save Krakilin when its toughness becomes zero")
    void regenerationDoesNotPreventZeroToughnessDeath() {
        Permanent krakilin = addKrakilinReady(player1, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        krakilin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Krakilin");
        harness.assertInGraveyard(player1, "Krakilin");
    }
    private Permanent addKrakilinReady(Player player, int counters) {
        Permanent perm = addCreatureReady(player, new Krakilin());
        perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, counters);
        return perm;
    }

    private Permanent addAttackerReady(Player player) {
        return addCreatureReady(player, new TrainedArmodon());
    }
}
