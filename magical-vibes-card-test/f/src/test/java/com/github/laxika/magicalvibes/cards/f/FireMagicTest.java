package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

@CardUsed({FireMagic.class, FugitiveWizard.class, GrizzlyBears.class, HillGiant.class})
class FireMagicTest extends BaseCardTest {

    @Test
    void fireDealsOneDamageToEachCreature() {
        harness.addToBattlefield(player1, new FugitiveWizard());
        harness.addToBattlefield(player2, new GrizzlyBears());

        cast(0, 0);

        harness.assertNotOnBattlefield(player1, "Fugitive Wizard");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void firaDealsTwoDamageToEachCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());

        cast(1, 2);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    void firagaDealsThreeDamageToEachCreature() {
        harness.addToBattlefield(player2, new HillGiant());

        cast(2, 5);

        harness.assertNotOnBattlefield(player2, "Hill Giant");
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 2", "2, 5"})
    void eachModeDamagesBothControllersCreaturesWithoutDamagingPlayers(int mode, int additionalMana) {
        harness.addToBattlefield(player1, new FugitiveWizard());
        harness.addToBattlefield(player2, new FugitiveWizard());
        harness.setLife(player1, 17);
        harness.setLife(player2, 14);

        cast(mode, additionalMana);

        harness.assertNotOnBattlefield(player1, "Fugitive Wizard");
        harness.assertNotOnBattlefield(player2, "Fugitive Wizard");
        harness.assertLife(player1, 17);
        harness.assertLife(player2, 14);
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "2, 4"})
    void cannotCastWithoutPayingTheFullAdditionalCost(int mode, int availableGenericMana) {
        harness.setHand(player1, List.of(new FireMagic()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, availableGenericMana);

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, mode, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void fireDamageRemainsMarkedUntilEndOfTurn() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        cast(0, 0);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        cast(0, 0);

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }
    @Test
    @CardUsed({BloodbraidElf.class})
    @DisplayName("Cast by cascade, it pays the chosen tier's cost and offers no tier it can't pay")
    void cascadeCastPaysTheChosenTier() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());
        harness.setLibrary(player1, List.of(new FireMagic()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(harness.optionLabels(player1))
                .doesNotContain("Firaga - {5} - Fire Magic deals 3 damage to each creature");
        harness.handleListChoice(player1, "Fira - {2} - Fire Magic deals 2 damage to each creature");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    private void cast(int mode, int colorlessMana) {
        harness.setHand(player1, List.of(new FireMagic()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, colorlessMana);
        harness.castModalInstant(player1, 0, mode, List.of());
        harness.passBothPriorities();
    }
}
