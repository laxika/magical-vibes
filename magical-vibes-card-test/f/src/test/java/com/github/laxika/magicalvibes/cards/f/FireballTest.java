package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Fireball.class, AirElemental.class, GiantSpider.class, GrizzlyBears.class, Plains.class,
        InvasionOfZendikar.class, ChandraNalaar.class})
class FireballTest extends BaseCardTest {

    // ===== Single target =====

    @Test
    @DisplayName("X=5 with 1 target deals 5 damage to that target")
    void singleTargetDealsFullXDamage() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 6); // {5}{R}
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 5, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("X=4 with 1 creature target deals 4 damage and kills a 2/2")
    void singleTargetKillsCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 5); // {4}{R}

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveSorcery(player1, 0, 4, bearsId);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("X=0 with 1 target deals 0 damage")
    void xZeroDealsNoDamage() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 1); // {0}{R}
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    void canBeCastWithZeroTargets() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 6); // {5}{R}
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 5);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        harness.assertInGraveyard(player1, Fireball.class.getSimpleName());
    }

    // ===== Multiple targets — even division =====

    @Test
    @DisplayName("X=6 with 2 targets deals 3 damage to each")
    void twoTargetsEvenDivision() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 8); // {6}{R} + {1} for extra target = 8 total
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 6, List.of(player1.getId(), player2.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("X=6 with 3 targets deals 2 damage to each")
    void threeTargetsEvenDivision() {
        harness.addToBattlefield(player2, new GiantSpider());  // 2/4
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 9); // {6}{R} + {2} for 2 extra targets = 9 total
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        UUID spiderId = harness.getPermanentId(player2, "Giant Spider");
        harness.castSorcery(player1, 0, 6, List.of(player1.getId(), player2.getId(), spiderId));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        // Giant Spider (2/4) survives 2 damage
        harness.assertOnBattlefield(player2, "Giant Spider");
    }

    // ===== Rounding down =====

    @Test
    @DisplayName("X=5 with 2 targets deals 2 damage to each (rounded down)")
    void twoTargetsRoundsDown() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 7); // {5}{R} + {1} = 7 total
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 5, List.of(player1.getId(), player2.getId()));
        harness.passBothPriorities();

        // floor(5/2) = 2 damage each
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("X=5 with 3 targets deals 1 damage to each (rounded down)")
    void threeTargetsRoundsDown() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 8); // {5}{R} + {2} = 8 total
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castSorcery(player1, 0, 5, List.of(player1.getId(), player2.getId(), bearsId));
        harness.passBothPriorities();

        // floor(5/3) = 1 damage each
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        // GrizzlyBears (2/2) survives 1 damage
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    // ===== Additional cost per target =====

    @Test
    @DisplayName("Casting with 2 targets costs {1} more than with 1 target")
    void additionalCostPerTarget() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());
        harness.setHand(player1, List.of(new Fireball()));
        // X=4, 2 targets: cost = {4}{R} + {1} = 6 total. Give exactly 6 mana.
        harness.addMana(player1, ManaColor.RED, 6);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        UUID spiderId = harness.getPermanentId(player2, "Giant Spider");

        harness.castSorcery(player1, 0, 4, List.of(bearsId, spiderId));
        harness.passBothPriorities();

        // floor(4/2) = 2 damage each
        // GrizzlyBears (2/2) dies, GiantSpider (2/4) survives
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Giant Spider");
    }

    @Test
    @DisplayName("Cannot cast with 2 targets if not enough mana for additional cost")
    void cannotCastWithTwoTargetsIfNotEnoughMana() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());
        harness.setHand(player1, List.of(new Fireball()));
        // X=4, 2 targets: need {4}{R} + {1} = 6, but only give 5
        harness.addMana(player1, ManaColor.RED, 5);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        UUID spiderId = harness.getPermanentId(player2, "Giant Spider");

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 4, List.of(bearsId, spiderId)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cast for an alternative cost with 2 targets still costs {1} more")
    void alternativeCostPaysAdditionalCostPerTarget() {
        castForRedAlternativeCostWithTwoTargets(2);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Cannot cast for an alternative cost with 2 targets without the {1} more")
    void alternativeCostWithoutAdditionalCostPerTargetIsRejected() {
        assertThatThrownBy(() -> castForRedAlternativeCostWithTwoTargets(1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    private void castForRedAlternativeCostWithTwoTargets(int redMana) {
        Fireball fireball = new Fireball();
        harness.setHand(player1, List.of(fireball));
        GrantedAlternateCast redCost = new GrantedAlternateCast(
                new AlternateHandCast(List.of(new ManaCastingCost("{R}"))), false);
        gd.perpetualAlternateCasts.put(fireball.getId(), List.of(redCost));
        harness.addMana(player1, ManaColor.RED, redMana);

        gs.castForAlternativeCost(gd, HandAlternativeCost.perpetual(0, redCost).id(),
                () -> gs.playCardWithAlternateCost(gd, player1, 0, 0, null, null,
                        List.of(player1.getId(), player2.getId())));
    }

    @Test
    @DisplayName("Casting with 3 targets costs {2} more than with 1 target")
    void additionalCostForThreeTargets() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());
        harness.setHand(player1, List.of(new Fireball()));
        // X=3, 3 targets: cost = {3}{R} + {2} = 6 total. Give exactly 6 mana.
        harness.addMana(player1, ManaColor.RED, 6);
        harness.setLife(player2, 20);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        UUID spiderId = harness.getPermanentId(player2, "Giant Spider");

        harness.castSorcery(player1, 0, 3, List.of(bearsId, spiderId, player2.getId()));
        harness.passBothPriorities();

        // floor(3/3) = 1 damage each
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        // Both creatures survive 1 damage
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Giant Spider");
    }

    // ===== Stack and graveyard =====

    @Test
    @DisplayName("Fireball puts correct entry on the stack")
    void putsCorrectEntryOnStack() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castSorcery(player1, 0, 3, List.of(player2.getId()));

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getXValue()).isEqualTo(3);
        assertThat(entry.getTargetIds()).containsExactly(player2.getId());
    }

    @Test
    @DisplayName("Fireball goes to graveyard after resolution")
    void goesToGraveyardAfterResolution() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 3, player2.getId());

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Fireball");
    }

    // ===== Target removed before resolution =====

    @Test
    @DisplayName("Deals damage to surviving targets when one creature target is removed")
    void partiallyResolvesWhenTargetRemoved() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 6); // X=4, 2 targets: {4}{R}+{1}
        harness.setLife(player2, 20);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");

        harness.castSorcery(player1, 0, 4, List.of(bearsId, player2.getId()));

        // Remove the creature before resolution
        gd.playerBattlefields.get(player2.getId()).clear();

        harness.passBothPriorities();

        // Bears was removed — the remaining legal target receives all 4 damage.
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    // ===== Illegal targets — "any target" means creature, planeswalker, battle, or player =====

    @Test
    @DisplayName("Single-targetId cast at a land is rejected")
    void singleTargetIdCastAtLandIsRejected() {
        harness.addToBattlefield(player2, new Plains());
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 2); // {1}{R}

        UUID plainsId = harness.getPermanentId(player2, "Plains");

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, plainsId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature, planeswalker, battle, or player");

        harness.assertOnBattlefield(player2, "Plains");
        harness.assertInHand(player1, "Fireball");
    }

    @Test
    @DisplayName("Multi-target cast including a land is rejected")
    void multiTargetCastIncludingLandIsRejected() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new Plains());
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 7); // {4}{R} + {1} for the extra target

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        UUID plainsId = harness.getPermanentId(player2, "Plains");

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 4, List.of(bearsId, plainsId)))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Plains");
    }

    @Test
    @DisplayName("Single-targetId cast at a creature still works")
    void singleTargetIdCastAtCreatureWorks() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 5); // {4}{R}

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveSorcery(player1, 0, 4, bearsId);

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Single-targetId cast at a player still works")
    void singleTargetIdCastAtPlayerWorks() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 4); // {3}{R}
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 3, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("A land target that slips onto the stack is not damaged or destroyed at resolution")
    void resolutionSkipsLandTarget() {
        harness.addToBattlefield(player2, new Plains());
        UUID plainsId = harness.getPermanentId(player2, "Plains");

        // Forge a stack entry targeting the land directly, bypassing cast-time validation,
        // to prove the resolution-side guard holds on its own.
        Card fireball = new Fireball();
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, fireball, player1.getId(),
                fireball.getName(), fireball.getCastingCostsAndSpellEffects(), 5, List.of(plainsId)));

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Plains");
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    // ===== Mixed targets (creatures + players) =====

    @Test
    @DisplayName("Deals evenly divided damage to mix of creatures and players")
    void dealsDamageToMixOfTargets() {
        harness.addToBattlefield(player2, new GrizzlyBears());  // 2/2
        harness.addToBattlefield(player2, new AirElemental());  // 4/4
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 9); // X=6, 3 targets: {6}{R}+{2}
        harness.setLife(player2, 20);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        UUID elementalId = harness.getPermanentId(player2, "Air Elemental");

        harness.castSorcery(player1, 0, 6, List.of(bearsId, elementalId, player2.getId()));
        harness.passBothPriorities();

        // floor(6/3) = 2 damage each
        // GrizzlyBears (2/2) dies
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        // AirElemental (4/4) survives 2 damage
        harness.assertOnBattlefield(player2, "Air Elemental");
        // Player 2 takes 2 damage
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Deals damage to a target battle")
    void dealsDamageToBattle() {
        Permanent battle = harness.addToBattlefieldAndReturn(player2, new InvasionOfZendikar());
        battle.setCounterCount(CounterType.DEFENSE, 3);
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 3); // {2}{R}

        harness.castAndResolveSorcery(player1, 0, 2, battle.getId());

        assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Invasion of Zendikar");
    }

    @Test
    @DisplayName("Deals damage to a target planeswalker")
    void dealsDamageToPlaneswalker() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 6);
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 3); // {2}{R}

        harness.castAndResolveSorcery(player1, 0, 2, chandra.getId());

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        harness.assertOnBattlefield(player2, "Chandra Nalaar");
    }

    @Test
    void canTargetMoreTargetsThanX() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 5); // {2}{R} + {2} for two extra targets
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castSorcery(player1, 0, 2, List.of(player1.getId(), player2.getId(), bearsId));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void zeroXWithMultipleTargetsStillPaysAdditionalCost() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 0, List.of(player1.getId(), player2.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Fireball");
    }

    @Test
    void cannotCastZeroXWithTwoTargetsWithoutAdditionalMana() {
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0,
                List.of(player1.getId(), player2.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Fireball");
    }

    @Test
    void allTargetsRemovedBeforeResolutionDealsNoDamage() {
        harness.addToBattlefield(player2, new GiantSpider());
        UUID spiderId = harness.getPermanentId(player2, "Giant Spider");
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 4, spiderId);
        gd.playerBattlefields.get(player2.getId()).clear();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Fireball");
    }

    @Test
    void canChooseOneHundredDistinctTargets() {
        List<UUID> targets = java.util.stream.IntStream.range(0, 100)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player2, new GiantSpider()).getId())
                .toList();
        harness.setHand(player1, List.of(new Fireball()));
        harness.addMana(player1, ManaColor.RED, 101); // X=1, {R}, and 99 extra targets.

        harness.castSorcery(player1, 0, 1, targets);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(100);
        harness.assertInGraveyard(player1, "Fireball");
    }
}
