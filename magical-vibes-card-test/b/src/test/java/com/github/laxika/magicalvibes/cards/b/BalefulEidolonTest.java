package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.t.TravelingPhilosopher;
import com.github.laxika.magicalvibes.cards.v.VulpineGoliath;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalefulEidolon.class, TravelingPhilosopher.class, VulpineGoliath.class})
class BalefulEidolonTest extends BaseCardTest {

    @Test
    @DisplayName("Baleful Eidolon can be cast normally as a creature")
    void castsNormallyAsCreature() {
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent eidolon = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gqs.isCreature(gd, eidolon)).isTrue();
    }

    @Test
    @DisplayName("Baleful Eidolon can be bestowed to boost a creature and grant it deathtouch")
    void castsForBestow() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new TravelingPhilosopher());
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castWithAlternateCost(player1, 0, bear.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("A bestowed Baleful Eidolon becomes a creature when its host leaves")
    void becomesCreatureWhenHostLeaves() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new TravelingPhilosopher());
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castWithAlternateCost(player1, 0, bear.getId());
        harness.passBothPriorities();
        Permanent eidolon = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent != bear)
                .findFirst()
                .orElseThrow();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bear));
        harness.runStateBasedActions();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(eidolon);
        assertThat(gqs.isCreature(gd, eidolon)).isTrue();
        assertThat(eidolon.isAttached()).isFalse();
    }

    @Test
    @DisplayName("Bestow resolves as a creature when the target leaves before resolution")
    void resolvesAsCreatureWhenTargetLeaves() {
        Permanent host = harness.addToBattlefieldAndReturn(player1, new TravelingPhilosopher());
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, host));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Baleful Eidolon");
        harness.assertNotInGraveyard(player1, "Baleful Eidolon");
        Permanent eidolon = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gqs.isCreature(gd, eidolon)).isTrue();
        assertThat(eidolon.isAttached()).isFalse();
    }

    @Test
    @DisplayName("Bestow can enchant an opponent's creature and only boosts its host")
    void bestowsOnOpponentsCreature() {
        Permanent host = harness.addToBattlefieldAndReturn(player2, new TravelingPhilosopher());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new TravelingPhilosopher());
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();

        Permanent eidolon = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(eidolon.getAttachedTo()).isEqualTo(host.getId());
        assertThat(gqs.isCreature(gd, eidolon)).isFalse();
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, host, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, other, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Baleful Eidolon's deathtouch kills a creature with greater toughness")
    void deathtouchKillsLargerCreature() {
        Permanent eidolon = addCreatureReady(player2, new BalefulEidolon());
        Permanent attacker = addCreatureReady(player1, new TravelingPhilosopher());
        attacker.setAttacking(true);

        prepareDeclareBlockers();

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(eidolon);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Traveling Philosopher");
        harness.assertInGraveyard(player1, "Traveling Philosopher");
        harness.assertNotOnBattlefield(player2, "Baleful Eidolon");
        harness.assertInGraveyard(player2, "Baleful Eidolon");
    }

    @Test
    @DisplayName("The enchanted creature's deathtouch kills a larger blocker, and the Eidolon stays as a creature when its host dies")
    void grantedDeathtouchKillsLargerBlockerAndEidolonSurvivesHost() {
        Permanent host = addCreatureReady(player1, new TravelingPhilosopher());
        Permanent blocker = addCreatureReady(player2, new VulpineGoliath());
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();

        host.setAttacking(true);
        prepareDeclareBlockers();
        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(host);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Vulpine Goliath");
        harness.assertInGraveyard(player1, "Traveling Philosopher");
        harness.assertNotInGraveyard(player1, "Baleful Eidolon");
        Permanent eidolon = findPermanent(player1, "Baleful Eidolon");
        assertThat(gqs.isCreature(gd, eidolon)).isTrue();
        assertThat(gqs.getEffectivePower(gd, eidolon)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, eidolon)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, eidolon, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Cast normally, Baleful Eidolon attaches to nothing and boosts neither itself nor another creature")
    void normalCastBoostsNothing() {
        Permanent other = harness.addToBattlefieldAndReturn(player1, new TravelingPhilosopher());
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent eidolon = findPermanent(player1, "Baleful Eidolon");
        assertThat(eidolon.isAttached()).isFalse();
        assertThat(gqs.getEffectivePower(gd, eidolon)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, eidolon)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, other, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("The enchanted creature loses the boost and deathtouch when the bestowed Eidolon leaves")
    void boostEndsWhenEidolonLeaves() {
        Permanent host = harness.addToBattlefieldAndReturn(player1, new TravelingPhilosopher());
        harness.setHand(player1, List.of(new BalefulEidolon()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();
        Permanent eidolon = findPermanent(player1, "Baleful Eidolon");

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, eidolon));

        harness.assertInGraveyard(player1, "Baleful Eidolon");
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, host, Keyword.DEATHTOUCH)).isFalse();
    }
}
