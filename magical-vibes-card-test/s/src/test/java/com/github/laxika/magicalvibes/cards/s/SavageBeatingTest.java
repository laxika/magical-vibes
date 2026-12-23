package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AuriokGlaivemaster;
import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SavageBeating.class, AuriokGlaivemaster.class, DarksteelCitadel.class})
class SavageBeatingTest extends BaseCardTest {

    @Test
    @DisplayName("The double-strike mode affects only your creatures until end of turn")
    void doubleStrikeMode() {
        Permanent ownCreature = addCreature(player1);
        Permanent opponentCreature = addCreature(player2);
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new DarksteelCitadel());

        cast(new int[]{0}, 2, 3);

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownLand, Keyword.DOUBLE_STRIKE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        gs.advanceStep(gd);

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("The extra-combat mode untaps your creatures and queues another combat")
    void extraCombatMode() {
        Permanent ownCreature = addTappedCreature(player1);
        Permanent opponentCreature = addTappedCreature(player2);
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new DarksteelCitadel());
        ownLand.tap();

        cast(new int[]{1}, 2, 3);

        assertThat(ownCreature.isTapped()).isFalse();
        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(ownLand.isTapped()).isTrue();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);

        harness.forceStep(TurnStep.END_OF_COMBAT);
        gs.advanceStep(gd);

        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
    }

    @Test
    @DisplayName("Entwine pays {1}{R} and resolves both modes")
    void entwineResolvesBothModes() {
        Permanent ownCreature = addTappedCreature(player1);
        Permanent opponentCreature = addTappedCreature(player2);

        cast(new int[]{0, 1}, 3, 4);

        assertThat(ownCreature.isTapped()).isFalse();
        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Entwine requires the additional {1}{R}")
    void entwineRequiresAdditionalMana() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        prepareManaAndHand(2, 4);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("It can be cast only during your combat")
    void castTimingRestriction() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        prepareManaAndHand(2, 3);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0}, List.of()))
                .isInstanceOf(IllegalStateException.class);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        prepareManaAndHand(2, 3);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0}, List.of()))
                .isInstanceOf(IllegalStateException.class);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        prepareManaAndHand(2, 3);
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{0}, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Double strike affects creatures present at resolution, not later arrivals")
    void doubleStrikeUsesCreaturesAtResolution() {
        Permanent originalCreature = addCreature(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        prepareManaAndHand(2, 3);
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{0}, List.of());
        Permanent beforeResolution = addCreature(player1);

        harness.passBothPriorities();
        Permanent afterResolution = addCreature(player1);

        assertThat(gqs.hasKeyword(gd, originalCreature, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
    }

    @Test
    @DisplayName("Untapping happens at resolution and does not repeat when the extra combat begins")
    void extraCombatDoesNotUntapAgain() {
        Permanent creature = addTappedCreature(player1);
        cast(new int[]{1}, 2, 3);
        assertThat(creature.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.DOUBLE_STRIKE)).isFalse();
        creature.tap();

        harness.forceStep(TurnStep.END_OF_COMBAT);
        gs.advanceStep(gd);

        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        assertThat(creature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Two casts create two consecutive extra combats without an extra main phase")
    void multipleCastsAddMultipleCombats() {
        cast(new int[]{1}, 2, 3);
        cast(new int[]{1}, 2, 3);

        for (int i = 0; i < 2; i++) {
            harness.forceStep(TurnStep.END_OF_COMBAT);
            harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> gs.advanceStep(gd));
            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        }
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> gs.advanceStep(gd));

        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
    }

    @Test
    @DisplayName("The extra-combat mode works at end of combat even with no creatures")
    void extraCombatWithoutCreaturesAtEndOfCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_OF_COMBAT);
        prepareManaAndHand(2, 3);
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{1}, List.of());
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () -> harness.passBothPriorities());

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> gs.advanceStep(gd));

        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
    }

    private Permanent addCreature(Player player) {
        return addCreatureReady(player, new AuriokGlaivemaster());
    }

    private Permanent addTappedCreature(Player player) {
        Permanent creature = addCreature(player);
        creature.tap();
        return creature;
    }

    private void cast(int[] modes, int redMana, int colorlessMana) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        prepareManaAndHand(redMana, colorlessMana);
        harness.castModalInstantWithModes(player1, 0, 1, 2, modes, List.of());
        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> harness.passBothPriorities());
    }

    private void prepareManaAndHand(int redMana, int colorlessMana) {
        harness.setHand(player1, List.of(new SavageBeating()));
        harness.addMana(player1, ManaColor.RED, redMana);
        harness.addMana(player1, ManaColor.COLORLESS, colorlessMana);
    }
}
