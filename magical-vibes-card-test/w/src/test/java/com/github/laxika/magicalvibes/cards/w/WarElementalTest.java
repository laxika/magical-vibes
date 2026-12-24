package com.github.laxika.magicalvibes.cards.w;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.f.FelixFiveBoots;
import com.github.laxika.magicalvibes.cards.a.AlphaMyr;
import com.github.laxika.magicalvibes.cards.g.GraniteShard;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WarElemental.class, GraniteShard.class, AlphaMyr.class, FelixFiveBoots.class})
class WarElementalTest extends BaseCardTest {

    @Test
    void sacrificesOnEntryIfNoOpponentWasDealtDamageThisTurn() {
        harness.setHand(player1, List.of(new WarElemental()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "War Elemental");
    }

    @Test
    void survivesEntryIfOpponentWasDealtDamageEarlierThisTurn() {
        Permanent shard = harness.addToBattlefieldAndReturn(player1, new GraniteShard());
        harness.setHand(player1, List.of(new WarElemental()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shard),
                1, null, player2.getId());
        resolveAllTriggers();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "War Elemental");
    }

    @Test
    void survivesIfOpponentIsDealtDamageBeforeEntryAbilityResolves() {
        Permanent shard = harness.addToBattlefieldAndReturn(player1, new GraniteShard());
        harness.setHand(player1, List.of(new WarElemental()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent elemental = findPermanent(player1, "War Elemental");
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shard),
                1, null, player2.getId());
        resolveAllTriggers();

        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertOnBattlefield(player1, "War Elemental");
    }

    @Test
    void getsThatManyCountersWhenOpponentIsDealtDamage() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        Permanent shard = harness.addToBattlefieldAndReturn(player1, new GraniteShard());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shard),
                1, null, player2.getId());
        resolveAllTriggers();

        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void doesNotTriggerForDamageToControllerOrCreature() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        Permanent controllerDamageSource = harness.addToBattlefieldAndReturn(player1, new GraniteShard());
        Permanent creatureDamageSource = harness.addToBattlefieldAndReturn(player1, new GraniteShard());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(controllerDamageSource),
                1, null, player1.getId());
        resolveAllTriggers();
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(creatureDamageSource),
                1, null, creature.getId());
        resolveAllTriggers();

        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void getsThatManyCountersForCombatDamageToOpponent() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        Permanent attacker = addCreatureReady(player1, new AlphaMyr());

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    void getsCountersWhenOpponentDamagesThemselves() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        Permanent shard = harness.addToBattlefieldAndReturn(player2, new GraniteShard());
        harness.addMana(player2, ManaColor.RED, 1);

        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(shard),
                1, null, player2.getId());
        resolveAllTriggers();

        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void accumulatesCountersFromSeparateDamageEvents() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        Permanent firstShard = harness.addToBattlefieldAndReturn(player1, new GraniteShard());
        Permanent secondShard = harness.addToBattlefieldAndReturn(player1, new GraniteShard());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(firstShard),
                1, null, player2.getId());
        resolveAllTriggers();
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(secondShard),
                1, null, player2.getId());
        resolveAllTriggers();

        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    void getsCountersFromItsOwnCombatDamageAfterDamageIsDealt() {
        Permanent elemental = addCreatureReady(player1, new WarElemental());

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(elemental)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 19);
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two creatures dealing combat damage to an opponent at once trigger it once, for the total")
    void triggersOnceForTheTotalOfSimultaneousCombatDamage() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        addCreatureReady(player1, new AlphaMyr()).setAttacking(true);
        addCreatureReady(player1, new AlphaMyr()).setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().equals("War Elemental's ability triggers."))
                .hasSize(1);
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Felix Five-Boots makes it trigger again when a creature you control dealt the combat damage")
    void felixDoublesItForCombatDamageOfACreatureYouControl() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        addCreatureReady(player1, new FelixFiveBoots());
        addCreatureReady(player1, new AlphaMyr()).setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }
}
