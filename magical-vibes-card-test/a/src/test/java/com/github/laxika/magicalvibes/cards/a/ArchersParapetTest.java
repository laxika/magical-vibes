package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchersParapet.class})
class ArchersParapetTest extends BaseCardTest {

    @Test
    @DisplayName("Activating the ability taps the Parapet and makes the opponent lose 1 life")
    void activationMakesEachOpponentLoseLifeAndTapsSource() {
        Permanent parapet = addCreatureReady(player1, new ArchersParapet());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
        assertThat(parapet.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The ability can't be activated without black mana")
    void cannotActivateWithoutBlackMana() {
        addCreatureReady(player1, new ArchersParapet());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The ability can't be activated with only one black mana")
    void cannotActivateWithoutGenericMana() {
        addCreatureReady(player1, new ArchersParapet());
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The ability can't be activated while the Parapet is tapped")
    void cannotActivateWhileTapped() {
        Permanent parapet = addCreatureReady(player1, new ArchersParapet());
        parapet.tap();
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The ability can't be activated while the Parapet is summoning sick")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new ArchersParapet());
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The Parapet taps on activation but the life is lost only when the ability resolves")
    void tapIsPaidImmediatelyButLifeLossWaitsForResolution() {
        Permanent parapet = addCreatureReady(player1, new ArchersParapet());
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);

        assertThat(parapet.isTapped()).isTrue();
        harness.assertLife(player2, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The ability still resolves after the Parapet leaves the battlefield")
    void abilityStillResolvesAfterSourceLeavesBattlefield() {
        Permanent parapet = addCreatureReady(player1, new ArchersParapet());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateAbility(player1, 0, null, null);

        gd.playerBattlefields.get(player1.getId()).remove(parapet);
        gd.playerGraveyards.get(player1.getId()).add(parapet.getCard());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("The opponent who loses life is the opponent of the ability's controller")
    void opponentsAreRelativeToAbilityController() {
        addCreatureReady(player2, new ArchersParapet());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player2, ManaColor.BLACK, 2);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Losing the last point of life to the ability makes the opponent lose the game")
    void losingLastLifeEndsTheGame() {
        addCreatureReady(player1, new ArchersParapet());
        harness.setLife(player2, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Defender keeps the Parapet from attacking even when it isn't summoning sick")
    void defenderPreventsAttackingEvenWhenReady() {
        Permanent parapet = addCreatureReady(player1, new ArchersParapet());

        assertThat(als.canAttack(gd, parapet, player1.getId())).isFalse();
    }
}
