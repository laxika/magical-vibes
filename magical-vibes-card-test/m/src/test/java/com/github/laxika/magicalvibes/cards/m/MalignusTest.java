package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Malignus.class, GrizzlyBears.class, PlatinumAngel.class})
class MalignusTest extends BaseCardTest {

    @Test
    @DisplayName("P/T is half the opponent's life total (20 -> 10)")
    void ptIsHalfOpponentLife() {
        Permanent malignus = addMalignus(player1);

        assertThat(gqs.getEffectivePower(gd, malignus)).isEqualTo(10);
        assertThat(gqs.getEffectiveToughness(gd, malignus)).isEqualTo(10);
    }

    @Test
    @DisplayName("An odd opponent life total is rounded up (19 -> 10)")
    void roundsUp() {
        Permanent malignus = addMalignus(player1);
        gd.playerLifeTotals.put(player2.getId(), 19);

        assertThat(gqs.getEffectivePower(gd, malignus)).isEqualTo(10);
        assertThat(gqs.getEffectiveToughness(gd, malignus)).isEqualTo(10);
    }

    @Test
    @DisplayName("The controller's own life total is ignored")
    void ignoresControllerLife() {
        Permanent malignus = addMalignus(player1);
        gd.playerLifeTotals.put(player1.getId(), 40);
        gd.playerLifeTotals.put(player2.getId(), 8);

        assertThat(gqs.getEffectivePower(gd, malignus)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, malignus)).isEqualTo(4);
    }

    @Test
    @DisplayName("P/T tracks the opponent's life total as it changes")
    void ptUpdatesWithOpponentLife() {
        Permanent malignus = addMalignus(player1);
        gd.playerLifeTotals.put(player2.getId(), 7);

        assertThat(gqs.getEffectivePower(gd, malignus)).isEqualTo(4);

        gd.playerLifeTotals.put(player2.getId(), 1);

        assertThat(gqs.getEffectivePower(gd, malignus)).isEqualTo(1);
    }

    @Test
    @DisplayName("A prevention shield does not stop Malignus's combat damage to a player")
    void combatDamageToPlayerCantBePrevented() {
        addMalignus(player1);
        gd.addPlayerDamagePreventionShield(player2.getId(), 10);

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("The same shield does prevent an ordinary creature's combat damage")
    void ordinaryCombatDamageIsPrevented() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.addPlayerDamagePreventionShield(player2.getId(), 10);

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A blocker's prevention shield does not stop Malignus's combat damage")
    void combatDamageToBlockerCantBePrevented() {
        addMalignus(player1);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.addPermanentDamagePreventionShield(blocker.getId(), 10);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(blocker.getId()));
    }

    @Test
    @DisplayName("Blanket prevention of all damage to a player does not stop Malignus")
    void blanketPlayerPreventionCantStopMalignus() {
        addMalignus(player1);
        Prevention.addOnPlayer(gd, PreventDamageEffect.toYouAnd(Subjects.creaturesYouControl()), player2.getId());

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Blanket prevention of all damage to creatures does not stop Malignus")
    void blanketCreaturePreventionCantStopMalignus() {
        addMalignus(player1);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setSummoningSick(false);
        Prevention.add(gd, PreventDamageEffect.to(Subjects.allCreatures()));

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(blocker.getId()));
    }

    @Test
    @DisplayName("Negative opponent life totals produce negative base power and toughness")
    void negativeOpponentLifeIsNotClampedToZero() {
        harness.addToBattlefield(player2, new PlatinumAngel());
        harness.setLife(player2, -3);
        Permanent malignus = addMalignus(player1);

        assertThat(gqs.getEffectivePower(gd, malignus)).isEqualTo(-1);
        assertThat(gqs.getEffectiveToughness(gd, malignus)).isEqualTo(-1);
    }

    @Test
    @DisplayName("The characteristic-defining ability works in hand and graveyard")
    void powerAndToughnessTrackOpponentLifeOutsideBattlefield() {
        Card malignus = new Malignus();
        gd.playerHands.get(player1.getId()).add(malignus);
        harness.setLife(player2, 13);

        assertThat(gqs.getEffectiveCardPower(gd, malignus)).isEqualTo(7);
        assertThat(gqs.getEffectiveCardToughness(gd, malignus)).isEqualTo(7);

        gd.playerHands.get(player1.getId()).remove(malignus);
        gd.playerGraveyards.get(player1.getId()).add(malignus);
        harness.setLife(player2, 8);

        assertThat(gqs.getEffectiveCardPower(gd, malignus)).isEqualTo(4);
        assertThat(gqs.getEffectiveCardToughness(gd, malignus)).isEqualTo(4);
    }

    @Test
    @DisplayName("Opponent life is evaluated relative to Malignus's controller")
    void usesOpponentsOfItsCurrentController() {
        harness.setLife(player1, 9);
        harness.setLife(player2, 30);
        Permanent malignus = addMalignus(player2);

        assertThat(gqs.getEffectivePower(gd, malignus)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, malignus)).isEqualTo(5);
    }

    private Permanent addMalignus(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new Malignus());
        perm.setSummoningSick(false);
        return perm;
    }
}
