package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.cards.g.GlacialChasm;
import com.github.laxika.magicalvibes.cards.m.MendingHands;
import com.github.laxika.magicalvibes.cards.s.SarkhanTheDragonspeaker;
import com.github.laxika.magicalvibes.cards.t.TuskedColossodon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArrowStorm.class, GlacialChasm.class, MendingHands.class, TuskedColossodon.class,
        SarkhanTheDragonspeaker.class})
class ArrowStormTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 4 damage to a player without raid")
    void dealsFourDamageWithoutRaid() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Deals 5 damage instead of 4 to a player with raid")
    void dealsFiveDamageWithRaid() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);
        CombatHistoryFixtures.attacked(gd, player1.getId());

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("Damage without raid can be prevented")
    void normalDamageCanBePrevented() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player2, new GlacialChasm());
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Raid damage to a player can't be prevented")
    void raidDamageCannotBePrevented() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player2, new GlacialChasm());
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);
        CombatHistoryFixtures.attacked(gd, player1.getId());

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("Deals 4 damage to a creature without raid")
    void dealsFourDamageToCreatureWithoutRaid() {
        var target = harness.addToBattlefieldAndReturn(player2, new TuskedColossodon());
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertOnBattlefield(player2, "Tusked Colossodon");
        assertThat(target.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Raid damage destroys a creature with 5 toughness")
    void raidDamageKillsCreatureWithFiveToughness() {
        var target = harness.addToBattlefieldAndReturn(player2, new TuskedColossodon());
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);
        CombatHistoryFixtures.attacked(gd, player1.getId());

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Tusked Colossodon");
        harness.assertInGraveyard(player2, "Tusked Colossodon");
    }

    @Test
    @DisplayName("An opponent's attack doesn't enable raid")
    void opponentsAttackDoesNotEnableRaid() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);
        CombatHistoryFixtures.attacked(gd, player2.getId());

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Can target its own controller")
    void canTargetItsController() {
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, player1.getId());

        harness.assertLife(player1, 16);
    }

    @Test
    @DisplayName("Raid damage removes 5 loyalty from a planeswalker")
    void raidDamageRemovesFiveLoyaltyFromPlaneswalker() {
        var target = harness.addToBattlefieldAndReturn(player2, new SarkhanTheDragonspeaker());
        target.setCounterCount(CounterType.LOYALTY, 6);
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);
        CombatHistoryFixtures.attacked(gd, player1.getId());

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertOnBattlefield(player2, "Sarkhan, the Dragonspeaker");
        assertThat(target.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Raid is checked as the spell resolves, not as it is cast")
    void raidIsCheckedOnResolution() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new ArrowStorm()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castSorcery(player1, 0, player2.getId());
        CombatHistoryFixtures.attacked(gd, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Damage to a creature without raid is prevented by a prevention shield and uses it up")
    void normalDamageUsesUpCreaturesShield() {
        var target = harness.addToBattlefieldAndReturn(player2, new TuskedColossodon());
        harness.setHand(player1, List.of(new MendingHands(), new ArrowStorm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.castAndResolveSorcery(player1, 0, target.getId());

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(Prevention.next(gd, target.getId())).isZero();
    }

    @Test
    @DisplayName("Raid damage to a creature can't be prevented by a prevention shield")
    void raidDamageIgnoresCreaturesShield() {
        var target = harness.addToBattlefieldAndReturn(player2, new TuskedColossodon());
        harness.setHand(player1, List.of(new MendingHands(), new ArrowStorm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.RED, 5);
        CombatHistoryFixtures.attacked(gd, player1.getId());
        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Tusked Colossodon");
        harness.assertInGraveyard(player2, "Tusked Colossodon");
    }

    @Test
    @DisplayName("Raid damage to a player doesn't reduce that player's prevention shield")
    void raidDamageDoesNotReducePlayersShield() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new MendingHands(), new ArrowStorm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.RED, 5);
        CombatHistoryFixtures.attacked(gd, player1.getId());
        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player2, 15);
        assertThat(Prevention.nextToPlayers(gd).getOrDefault(player2.getId(), 0)).isEqualTo(4);
    }
}
