package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.d.DeathSpark;
import com.github.laxika.magicalvibes.cards.m.Misfortune;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Suffocation.class, DeathSpark.class, Misfortune.class})
class SuffocationTest extends BaseCardTest {

    private void damagePlayerOneWithDeathSpark() {
        harness.setHand(player2, List.of(new DeathSpark()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, player1.getId());
    }

    private void damagePlayerTwoWithMisfortune() {
        harness.setHand(player1, List.of(new Misfortune()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleListChoice(player2, "You put a -1/-1 counter on each creature that player controls and Misfortune deals 4 damage to that player");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Deals 4 damage to the controller of the red spell that damaged you")
    void dealsFourToRedSpellController() {
        damagePlayerOneWithDeathSpark();
        int opponentLife = gd.playerLifeTotals.get(player2.getId());

        harness.setHand(player1, List.of(new Suffocation()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLife - 4);
    }

    @Test
    @DisplayName("Schedules a draw for its controller at the next upkeep")
    void schedulesDrawAtNextUpkeep() {
        damagePlayerOneWithDeathSpark();

        harness.setHand(player1, List.of(new Suffocation()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0);

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().controllerId()).isEqualTo(player1.getId());

        int handBefore = gd.playerHands.get(player1.getId()).size();
        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    void redSorceryDamageEnablesCast() {
        damagePlayerTwoWithMisfortune();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
        int opponentLife = gd.playerLifeTotals.get(player1.getId());

        harness.setHand(player2, List.of(new Suffocation()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(opponentLife - 4);
    }

    @Test
    @DisplayName("Not castable when no red instant or sorcery damaged you this turn")
    void notCastableWithoutRedSpellDamage() {
        harness.setHand(player1, List.of(new Suffocation()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Damage dealt to an opponent by your own red spell does not enable the cast")
    void damageToOpponentDoesNotEnableCast() {
        harness.setHand(player1, List.of(new DeathSpark(), new Suffocation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Damage from a non-spell source does not enable the cast")
    void nonSpellDamageDoesNotEnableCast() {
        harness.setHand(player1, List.of(new Suffocation()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        DamageHistoryFixtures.damageToPlayer(gd, player1.getId(), 4);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    void usesMostRecentDamagerAtResolution() {
        damagePlayerOneWithDeathSpark();
        harness.setHand(player1, List.of(new Suffocation(), new DeathSpark()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0);
        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(14);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    void damageFromPreviousTurnDoesNotEnableCast() {
        damagePlayerOneWithDeathSpark();
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.setHand(player1, List.of(new Suffocation()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Hits the controller of the most recent red spell that damaged you")
    void hitsMostRecentRedSpellController() {
        harness.setHand(player1, List.of(new DeathSpark()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player1.getId());

        damagePlayerOneWithDeathSpark();
        int opponentLife = gd.playerLifeTotals.get(player2.getId());
        int ownLife = gd.playerLifeTotals.get(player1.getId());

        harness.setHand(player1, List.of(new Suffocation()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLife - 4);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(ownLife);
    }
}
