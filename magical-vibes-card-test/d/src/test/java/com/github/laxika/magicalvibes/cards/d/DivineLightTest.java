package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GoblinLegionnaire;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DivineLight.class, GoblinLegionnaire.class, JaceBeleren.class, Shock.class})
class DivineLightTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents all damage to creatures you control this turn")
    void preventsDamageToControlledCreatures() {
        castDivineLight();
        Permanent bears = addCreatureReady(player1, new GoblinLegionnaire());

        dealDamage(player2, bears.getId());

        assertThat(bears.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Goblin Legionnaire");
    }

    @Test
    @DisplayName("Does not prevent damage to an opponent's creature")
    void doesNotPreventDamageToOpponentsCreature() {
        Permanent bears = addCreatureReady(player2, new GoblinLegionnaire());
        castDivineLight();

        dealDamage(player1, bears.getId());

        harness.assertInGraveyard(player2, "Goblin Legionnaire");
    }

    @Test
    @DisplayName("Does not prevent damage to players")
    void doesNotPreventDamageToPlayers() {
        harness.setLife(player1, 20);
        castDivineLight();

        dealDamage(player2, player1.getId());

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Prevention wears off at end of turn")
    void preventionWearsOffAtEndOfTurn() {
        Permanent bears = addCreatureReady(player1, new GoblinLegionnaire());
        castDivineLight();

        GameTestEngineContext.get().getBean(TurnCleanupService.class).applyCleanupResets(gd);
        dealDamage(player2, bears.getId());

        harness.assertInGraveyard(player1, "Goblin Legionnaire");
    }

    @Test
    @DisplayName("Prevents combat damage to creatures you control")
    void preventsCombatDamageToControlledCreatures() {
        Permanent attacker = addCreatureReady(player2, new GoblinLegionnaire());
        attacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player1, new GoblinLegionnaire());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        castDivineLight();
        resolveCombat(player2);

        assertThat(blocker.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Goblin Legionnaire");
        harness.assertInGraveyard(player2, "Goblin Legionnaire");
    }

    @Test
    @DisplayName("Prevention applies to multiple creatures and repeated damage events")
    void preventsRepeatedDamageToMultipleCreatures() {
        Permanent first = addCreatureReady(player1, new GoblinLegionnaire());
        Permanent second = addCreatureReady(player1, new GoblinLegionnaire());
        castDivineLight();

        dealDamage(player2, first.getId());
        dealDamage(player2, second.getId());
        dealDamage(player2, first.getId());

        assertThat(first.getMarkedDamage()).isZero();
        assertThat(second.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
    }

    @Test
    @DisplayName("Also prevents damage from sources you control")
    void preventsDamageFromControlledSources() {
        Permanent creature = addCreatureReady(player1, new GoblinLegionnaire());
        castDivineLight();

        dealDamage(player1, creature.getId());

        assertThat(creature.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Goblin Legionnaire");
    }

    private void castDivineLight() {
        harness.castFromHand(player1, new DivineLight(), "{W}");
        harness.passBothPriorities();
    }

    private void dealDamage(Player caster, java.util.UUID targetId) {
        Permanent source = addCreatureReady(caster, new GoblinLegionnaire());
        harness.addMana(caster, ManaColor.RED, 1);
        harness.forceActivePlayer(caster);
        int sourceIndex = gd.playerBattlefields.get(caster.getId()).indexOf(source);
        harness.activateAbility(caster, sourceIndex, 0, null, targetId);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Does not prevent damage to a planeswalker that isn't a creature")
    void doesNotProtectPlaneswalker() {
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        castDivineLight();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.castAndResolveInstant(player2, 0, jace.getId());

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }
}
