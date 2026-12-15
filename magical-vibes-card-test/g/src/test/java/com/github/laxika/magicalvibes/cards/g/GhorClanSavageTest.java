package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(GhorClanSavage.class)
class GhorClanSavageTest extends BaseCardTest {

    @Test
    @DisplayName("Bloodthirst 3: enters with three +1/+1 counters when an opponent was dealt damage")
    void bloodthirstApplies() {
        DamageHistoryFixtures.damageToPlayer(gd, player2.getId(), 1);
        castSavage();

        assertThat(findPermanent(player1, "Ghor-Clan Savage")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Bloodthirst 3: enters without counters when no opponent was dealt damage")
    void bloodthirstDoesNotApply() {
        castSavage();

        assertThat(findPermanent(player1, "Ghor-Clan Savage")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Bloodthirst 3 ignores damage dealt to its own controller")
    void bloodthirstIgnoresControllerDamage() {
        DamageHistoryFixtures.damageToPlayer(gd, player1.getId(), 3);
        castSavage();

        assertThat(findPermanent(player1, "Ghor-Clan Savage")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Bloodthirst checks damage on entry, even when none had been dealt as the spell was cast")
    void bloodthirstChecksDamageAtResolution() {
        harness.castFromHand(player1, new GhorClanSavage(), "{3}{G}{G}");
        DamageHistoryFixtures.damageToPlayer(gd, player2.getId(), 1);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Ghor-Clan Savage")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Bloodthirst adds exactly three counters regardless of the amount of damage")
    void bloodthirstDoesNotScaleWithDamage() {
        DamageHistoryFixtures.damageToPlayer(gd, player2.getId(), 4);
        DamageHistoryFixtures.damageToPlayer(gd, player2.getId(), 2);
        castSavage();

        assertThat(findPermanent(player1, "Ghor-Clan Savage")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's reduced life total alone does not enable bloodthirst")
    void lowerLifeTotalDoesNotEnableBloodthirst() {
        harness.setLife(player2, 17);
        castSavage();

        assertThat(findPermanent(player1, "Ghor-Clan Savage")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void castSavage() {
        harness.castFromHand(player1, new GhorClanSavage(), "{3}{G}{G}");
        resolveAllTriggers();
    }
}
