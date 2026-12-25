package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GalionElvenkingsButler.class, GrizzlyBears.class, Forest.class, GloriousAnthem.class})
class GalionElvenkingsButlerTest extends BaseCardTest {

    @Test
    @DisplayName("The attack trigger sets another creature's base power and toughness to Galion's current values")
    void setsAnotherCreatureBasePowerAndToughnessToCurrentSourceValues() {
        Permanent galion = addCreatureReady(player1, new GalionElvenkingsButler());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());

        PermanentGrants.setPowerBoost(gd, galion, 2);
        PermanentGrants.setToughnessBoost(gd, galion, 1);
        PermanentGrants.setPowerBoost(gd, target, 1);
        PermanentGrants.setToughnessBoost(gd, target, 1);

        declareAttackers(List.of(0));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(target.getId())
                .doesNotContain(galion.getId(), opponentCreature.getId(), land.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(6);
    }

    @Test
    @DisplayName("The attack trigger can be resolved without choosing a target")
    void canChooseNoTarget() {
        addCreatureReady(player1, new GalionElvenkingsButler());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("The base power and toughness change ends at end of turn")
    void expiresAtEndOfTurn() {
        addCreatureReady(player1, new GalionElvenkingsButler());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("The trigger reads Galion's values at resolution and does not track later changes")
    void readsSourceValuesAtResolutionOnly() {
        Permanent galion = addCreatureReady(player1, new GalionElvenkingsButler());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        PermanentGrants.setPowerBoost(gd, galion, 2);
        PermanentGrants.setToughnessBoost(gd, galion, 1);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(5);

        PermanentGrants.setPowerBoost(gd, galion, 3);
        PermanentGrants.setToughnessBoost(gd, galion, 2);

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(5);
    }

    @Test
    @DisplayName("A departed Galion uses its last known stats including a departed static bonus")
    void usesLastKnownStatsWhenSourceAndAnthemLeaveBeforeResolution() {
        Permanent galion = addCreatureReady(player1, new GalionElvenkingsButler());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        Permanent anthem = harness.addToBattlefieldAndReturn(player1, new GloriousAnthem());

        assertThat(gqs.getEffectivePower(gd, galion)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, galion)).isEqualTo(5);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.getPermanentRemovalService().removePermanentToHand(gd, galion);
        harness.getPermanentRemovalService().removePermanentToHand(gd, anthem);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(5);
    }
}
