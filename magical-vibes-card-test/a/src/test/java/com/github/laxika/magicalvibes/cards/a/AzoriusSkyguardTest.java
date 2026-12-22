package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mortify;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AzoriusSkyguard.class, GrizzlyBears.class, Mortify.class})
class AzoriusSkyguardTest extends BaseCardTest {

    @Test
    @DisplayName("Creatures your opponents control get -1/-0")
    void debuffsOpponentCreatures() {
        harness.addToBattlefield(player1, new AzoriusSkyguard());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, opponentBears)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, opponentBears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not affect creatures you control")
    void doesNotAffectOwnCreatures() {
        harness.addToBattlefield(player1, new AzoriusSkyguard());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, ownBears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ownBears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Several Skyguards under one player's control each give opposing creatures -1/-0")
    void multipleSkyguardsStackTheirDebuffs() {
        harness.addToBattlefield(player1, new AzoriusSkyguard());
        harness.addToBattlefield(player1, new AzoriusSkyguard());
        Permanent opponentSkyguard = harness.addToBattlefieldAndReturn(player2, new AzoriusSkyguard());

        assertThat(gqs.getEffectivePower(gd, opponentSkyguard)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, opponentSkyguard)).isEqualTo(3);
    }

    @Test
    @DisplayName("Opposing Skyguards give each other -1/-0 but don't affect themselves")
    void opposingSkyguardsDebuffEachOtherButNotThemselves() {
        Permanent ownSkyguard = harness.addToBattlefieldAndReturn(player1, new AzoriusSkyguard());
        Permanent opponentSkyguard = harness.addToBattlefieldAndReturn(player2, new AzoriusSkyguard());

        assertThat(gqs.getEffectivePower(gd, ownSkyguard)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ownSkyguard)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opponentSkyguard)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentSkyguard)).isEqualTo(3);
    }

    @Test
    @DisplayName("Power can drop below zero while toughness is unchanged and the creature survives")
    void debuffsCanReducePowerBelowZeroWithoutReducingToughness() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new AzoriusSkyguard());
        }
        Permanent opponentSkyguard = harness.addToBattlefieldAndReturn(player2, new AzoriusSkyguard());

        assertThat(gqs.getEffectivePower(gd, opponentSkyguard)).isEqualTo(-1);
        assertThat(gqs.getEffectiveToughness(gd, opponentSkyguard)).isEqualTo(3);
        harness.runStateBasedActions();
        harness.assertOnBattlefield(player2, "Azorius Skyguard");
    }

    @Test
    @CardUsed({AzoriusSkyguard.class, GrizzlyBears.class, Mortify.class})
    @DisplayName("Opposing creatures regain their power when the Skyguard is destroyed")
    void debuffEndsWhenSkyguardIsDestroyed() {
        Permanent skyguard = harness.addToBattlefieldAndReturn(player1, new AzoriusSkyguard());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, opponentBears)).isEqualTo(1);

        harness.setHand(player1, List.of(new Mortify()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, skyguard.getId());

        harness.assertInGraveyard(player1, "Azorius Skyguard");
        assertThat(gqs.getEffectivePower(gd, opponentBears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentBears)).isEqualTo(2);
    }
}
