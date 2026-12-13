package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RoilingCanopy.class, Forest.class, Mountain.class, GrizzlyBears.class})
class RoilingCanopyTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped")
    void entersTapped() {
        harness.setHand(player1, List.of(new RoilingCanopy()));

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Roiling Canopy").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Tapping produces one green mana")
    void tapForGreenMana() {
        harness.addToBattlefield(player1, new RoilingCanopy());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A Forest entering with five other Forests gives target creature you control +3/+3 until end of turn")
    void sixthForestBoostsCreature() {
        harness.addToBattlefield(player1, new RoilingCanopy());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        addForests(5);
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(5);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not trigger with only four other Forests")
    void fifthForestDoesNotTrigger() {
        harness.addToBattlefield(player1, new RoilingCanopy());
        harness.addToBattlefield(player1, new GrizzlyBears());
        addForests(4);
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A non-Forest land entering does not trigger")
    void nonForestDoesNotTrigger() {
        harness.addToBattlefield(player1, new RoilingCanopy());
        harness.addToBattlefield(player1, new GrizzlyBears());
        addForests(5);
        harness.setHand(player1, List.of(new Mountain()));

        harness.playLand(player1, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Can target only a creature you control")
    void targetsOnlyYourCreature() {
        harness.addToBattlefield(player1, new RoilingCanopy());
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        addForests(5);
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(own.getId()).doesNotContain(opposing.getId());
    }

    @Test
    @DisplayName("Losing another Forest before resolution stops the boost")
    void losingOtherForestStopsBoost() {
        harness.addToBattlefield(player1, new RoilingCanopy());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        addForests(5);
        Permanent otherForest = findPermanent(player1, "Forest");
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.handlePermanentChosen(player1, bears.getId());
        gd.playerBattlefields.get(player1.getId()).remove(otherForest);
        gd.playerGraveyards.get(player1.getId()).add(otherForest.getCard());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    private void addForests(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
    }
}
