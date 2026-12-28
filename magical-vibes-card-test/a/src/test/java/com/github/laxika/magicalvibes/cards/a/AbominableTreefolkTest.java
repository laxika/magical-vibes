package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IcehideGolem;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredPlains;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbominableTreefolk.class, GrizzlyBears.class, IcehideGolem.class, SnowCoveredPlains.class})
class AbominableTreefolkTest extends BaseCardTest {

    @Test
    @DisplayName("Power and toughness equal the number of snow permanents you control")
    void ptEqualsControlledSnowPermanents() {
        Permanent treefolk = addCreatureReady(player1, new AbominableTreefolk());
        harness.addToBattlefield(player1, new SnowCoveredPlains());
        harness.addToBattlefield(player1, new SnowCoveredPlains());
        harness.addToBattlefield(player2, new SnowCoveredPlains());

        assertThat(gqs.getEffectivePower(gd, treefolk)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, treefolk)).isEqualTo(3);
    }

    @Test
    @DisplayName("ETB taps an opponent's creature and skips its next untap step")
    void etbTapsAndLocksOpponentsCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castTreefolkTargeting(bears.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bears.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a creature its controller controls")
    void cannotTargetOwnCreature() {
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new SnowCoveredPlains());
        harness.castFromHand(player1, new AbominableTreefolk(), "{2}{G}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(opposingBears.getId());
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, ownBears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Snow permanents that aren't lands count toward power and toughness")
    void countsNonlandSnowPermanents() {
        Permanent treefolk = harness.addToBattlefieldAndReturn(player1, new AbominableTreefolk());
        harness.addToBattlefield(player1, new IcehideGolem());

        assertThat(gqs.getEffectivePower(gd, treefolk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, treefolk)).isEqualTo(2);
    }

    @Test
    @DisplayName("In a graveyard its power and toughness count its owner's snow permanents but not itself")
    void ptIsDefinedInGraveyard() {
        AbominableTreefolk treefolk = new AbominableTreefolk();
        harness.setGraveyard(player1, List.of(treefolk));
        harness.addToBattlefield(player2, new SnowCoveredPlains());
        assertThat(gqs.getEffectiveCardPower(gd, treefolk)).isZero();
        assertThat(gqs.getEffectiveCardToughness(gd, treefolk)).isZero();

        harness.addToBattlefield(player1, new SnowCoveredPlains());
        harness.addToBattlefield(player1, new SnowCoveredPlains());
        assertThat(gqs.getEffectiveCardPower(gd, treefolk)).isEqualTo(2);
        assertThat(gqs.getEffectiveCardToughness(gd, treefolk)).isEqualTo(2);
    }

    @Test
    @DisplayName("Power and toughness track snow permanents entering and leaving")
    void ptUpdatesWithSnowPermanentCount() {
        Permanent treefolk = harness.addToBattlefieldAndReturn(player1, new AbominableTreefolk());
        assertThat(gqs.getEffectivePower(gd, treefolk)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, treefolk)).isEqualTo(1);

        Permanent land = harness.addToBattlefieldAndReturn(player1, new SnowCoveredPlains());
        harness.addToBattlefield(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, treefolk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, treefolk)).isEqualTo(2);

        gd.playerBattlefields.get(player1.getId()).remove(land);
        assertThat(gqs.getEffectivePower(gd, treefolk)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, treefolk)).isEqualTo(1);
    }

    @Test
    @DisplayName("An already tapped target stays tapped for only its next untap step")
    void alreadyTappedTargetSkipsOnlyNextUntap() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AbominableTreefolk());
        target.tap();
        castTreefolkTargeting(target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.performUntapStep(player1);
        assertThat(target.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isTrue();

        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enters successfully when no opponent controls a creature")
    void entersWithoutAvailableTarget() {
        harness.castFromHand(player1, new AbominableTreefolk(), "{2}{G}{U}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Abominable Treefolk");
        assertThat(gd.stack).isEmpty();
    }

    private void castTreefolkTargeting(UUID targetId) {
        harness.setHand(player1, List.of(new AbominableTreefolk()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0, 0, targetId);
    }
}
