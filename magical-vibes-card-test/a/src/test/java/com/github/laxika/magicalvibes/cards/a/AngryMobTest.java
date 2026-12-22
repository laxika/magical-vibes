package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.e.EvilPresence;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MerfolkTrickster;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngryMob.class, Swamp.class, EvilPresence.class, Forest.class, MerfolkTrickster.class})
class AngryMobTest extends BaseCardTest {

    @Test
    @DisplayName("During your turn, P/T is 2 plus the Swamps your opponents control")
    void yourTurnAddsOpponentSwamps() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new Swamp());

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(4);
    }

    @Test
    @DisplayName("During your turn with no opponent Swamps, P/T is 2")
    void yourTurnNoOpponentSwamps() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        harness.forceActivePlayer(player1);

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(2);
    }

    @Test
    @DisplayName("P/T grows when a Swamp enters under an opponent's control during your turn")
    void updatesWhenOpponentSwampEnters() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        harness.forceActivePlayer(player1);
        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(2);
        harness.addToBattlefield(player2, new Swamp());
        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(3);
    }

    @Test
    @DisplayName("A +1/+1 counter adds to the P/T set by the Swamp count")
    void countersApplyAfterDynamicBaseStats() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        mob.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player2, new Swamp());

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(4);
    }

    @Test
    @DisplayName("During an opponent's turn, P/T is a flat 2 regardless of Swamps")
    void opponentTurnIsFlatTwo() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        harness.forceActivePlayer(player2);
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new Swamp());

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(2);
    }

    @Test
    @DisplayName("Only opponents' Swamps count, not your own")
    void ignoresControllersOwnSwamps() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player2, new Swamp());

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(3);
    }

    @Test
    @DisplayName("P/T switches between the Swamp count and a flat 2 as the turn changes")
    void updatesWhenActivePlayerChanges() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        harness.addToBattlefield(player2, new Swamp());
        harness.forceActivePlayer(player1);
        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(3);

        harness.forceActivePlayer(player2);
        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(2);

        harness.forceActivePlayer(player1);
        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(3);
    }

    @Test
    @DisplayName("A Swamp stops counting when you gain control of it")
    void updatesWhenOpponentSwampChangesController() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        Permanent swamp = harness.addToBattlefieldAndReturn(player2, new Swamp());
        harness.forceActivePlayer(player1);
        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(3);

        gd.playerBattlefields.get(player2.getId()).remove(swamp);
        gd.playerBattlefields.get(player1.getId()).add(swamp);

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(2);
    }

    @Test
    @DisplayName("Uses the Swamp count in your graveyard during your turn and a flat 2 on other turns")
    void powerAndToughnessAreDefinedInGraveyard() {
        AngryMob mob = new AngryMob();
        harness.setGraveyard(player1, List.of(mob));
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new Swamp());

        harness.forceActivePlayer(player1);
        assertThat(gqs.getEffectiveCardPower(gd, mob)).isEqualTo(4);
        assertThat(gqs.getEffectiveCardToughness(gd, mob)).isEqualTo(4);

        harness.forceActivePlayer(player2);
        assertThat(gqs.getEffectiveCardPower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveCardToughness(gd, mob)).isEqualTo(2);
    }

    @Test
    @DisplayName("Without its abilities it is 2/2 even during its controller's turn")
    void losingAbilitiesLeavesPrintedTwo() {
        Permanent mob = addCreatureReady(player2, new AngryMob());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        harness.setHand(player1, List.of(new MerfolkTrickster()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0, 0, mob.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(2);
    }

    @Test
    @DisplayName("A land that Evil Presence makes a Swamp counts")
    void countsLandMadeIntoSwampByEvilPresence() {
        Permanent mob = addCreatureReady(player1, new AngryMob());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.forceActivePlayer(player1);
        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(2);
        harness.setHand(player1, List.of(new EvilPresence()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castEnchantment(player1, 0, forest.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, mob)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mob)).isEqualTo(3);
    }

    @Test
    @DisplayName("Trample deals excess combat damage to the defending player")
    void trampleDealsExcessCombatDamage() {
        Permanent attacker = addCreatureReady(player1, new AngryMob());
        Permanent blocker = addCreatureReady(player2, new AngryMob());
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new Swamp());
        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        harness.setLife(player2, 20);
        resolveCombat();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CombatDamageAssignment.class);
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 2,
                player2.getId(), 2
        ));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

}
