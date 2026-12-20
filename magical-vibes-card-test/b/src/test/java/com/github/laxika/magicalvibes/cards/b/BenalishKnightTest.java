package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BenalishKnight.class, GrizzlyBears.class, HillGiant.class})
class BenalishKnightTest extends BaseCardTest {

    @Test
    @DisplayName("Can cast during main phase like a normal creature")
    void canCastDuringMainPhase() {
        BenalishKnight knight = new BenalishKnight();
        harness.castFromHand(player1, knight, "{2}{W}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(entry.getCard()).isSameAs(knight);
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        harness.setHand(player1, List.of(new BenalishKnight()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Can cast during opponent's turn thanks to Flash")
    void canCastDuringOpponentsTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        // Player2 passes priority, giving player1 priority.
        harness.getGameService().passPriority(harness.getGameData(), player2);

        // Player1 can cast with Flash even though it is not their turn.
        BenalishKnight knight = new BenalishKnight();
        harness.castFromHand(player1, knight, "{2}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(knight);
    }

    @Test
    @DisplayName("Can cast during combat step thanks to Flash")
    void canCastDuringCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();

        BenalishKnight knight = new BenalishKnight();
        harness.castFromHand(player1, knight, "{2}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(knight);
    }

    @Test
    @DisplayName("Non-flash creature cannot be cast during combat step")
    void nonFlashCreatureCannotCastDuringCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();

        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 4);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Resolving puts Benalish Knight onto the battlefield")
    void resolvingPutsOnBattlefield() {
        harness.castFromHand(player1, new BenalishKnight(), "{2}{W}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof BenalishKnight);
    }

    @Test
    @DisplayName("First strike kills a 2/2 before it deals regular damage")
    void firstStrikeKillsBeforeRegularDamage() {
        Permanent attacker = addCreatureReady(player1, new BenalishKnight());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof BenalishKnight);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof GrizzlyBears);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card instanceof GrizzlyBears);
    }

    @Test
    @DisplayName("First strike creature still dies if blocker survives first strike")
    void firstStrikeCreatureDiesIfBlockerSurvives() {
        Permanent attacker = addCreatureReady(player1, new BenalishKnight());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new HillGiant());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof BenalishKnight);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof BenalishKnight);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof HillGiant);
    }

    @Test
    @DisplayName("First strike also applies when blocking")
    void firstStrikeAppliesWhenBlocking() {
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player1, new BenalishKnight());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat(player2);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof BenalishKnight);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof GrizzlyBears);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card instanceof GrizzlyBears);
    }

    @Test
    @DisplayName("Benalish Knight enters battlefield with summoning sickness")
    void entersBattlefieldWithSummoningSickness() {
        BenalishKnight knight = new BenalishKnight();
        harness.castFromHand(player1, knight, "{2}{W}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        Permanent perm = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(perm.getCard()).isSameAs(knight);
        assertThat(perm.isSummoningSick()).isTrue();
    }

    @Test
    @DisplayName("An unblocked first striker deals damage only once")
    void unblockedFirstStrikerDealsDamageOnlyOnce() {
        Permanent attacker = addCreatureReady(player1, new BenalishKnight());
        attacker.setAttacking(true);
        harness.setLife(player2, 20);

        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Two first strikers deal lethal combat damage to each other")
    void twoFirstStrikersDealDamageSimultaneously() {
        Permanent attacker = addCreatureReady(player1, new BenalishKnight());
        attacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new BenalishKnight());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof BenalishKnight);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card instanceof BenalishKnight);
    }
}
