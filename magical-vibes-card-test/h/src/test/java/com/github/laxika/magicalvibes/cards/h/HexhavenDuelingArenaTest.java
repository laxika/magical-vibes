package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.b.BlazingFiresingerSeethingSong;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HexhavenDuelingArena.class, BlazingFiresingerSeethingSong.class})
class HexhavenDuelingArenaTest extends BaseCardTest {

    private Permanent setUpAttacked(boolean attacked) {
        harness.addToBattlefield(player1, new HexhavenDuelingArena());
        Permanent firesinger = harness.addToBattlefieldAndReturn(player1, new BlazingFiresingerSeethingSong());
        if (attacked) {
            firesinger.setAttacking(true);
            CombatHistoryFixtures.creatureAttacked(gd, firesinger);
            firesinger.setAttacking(false);
        }
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        return firesinger;
    }

    @Test
    @DisplayName("{T} adds {C}")
    void tapsForColorless() {
        harness.addToBattlefield(player1, new HexhavenDuelingArena());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("{2}, {T} prepares a creature that attacked this turn")
    void preparesCreatureThatAttacked() {
        Permanent firesinger = setUpAttacked(true);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, firesinger.getId());
        harness.passBothPriorities();

        assertThat(firesinger.isPrepared()).isTrue();
        assertThat(ExilePlayPermissions.holder(gd, firesinger.getPreparedSpellCardId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("{2} ability can't target a creature that didn't attack this turn")
    void cannotTargetCreatureThatDidNotAttack() {
        Permanent firesinger = setUpAttacked(false);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, firesinger.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("{2} ability can be activated only as a sorcery")
    void sorcerySpeedOnly() {
        Permanent firesinger = setUpAttacked(true);
        harness.forceActivePlayer(player2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, firesinger.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(firesinger.isPrepared()).isFalse();
    }

    @Test
    @DisplayName("{4}, {T} prepares any target creature at instant speed")
    void fourManaPreparesAnyCreature() {
        Permanent firesinger = setUpAttacked(false);
        harness.forceActivePlayer(player2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 2, null, firesinger.getId());
        harness.passBothPriorities();

        assertThat(firesinger.isPrepared()).isTrue();
    }
}
