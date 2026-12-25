package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SynthesizerLabship.class, GrizzlyBears.class, DarksteelCitadel.class})
class SynthesizerLabshipTest extends BaseCardTest {

    @Test
    @DisplayName("Station puts charge counters equal to the tapped creature's power on the Labship")
    void stationUsesTappedCreaturePower() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, battlefieldIndex(labship), null, null);
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(labship.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Two charge counters enable the beginning-of-combat artifact animation")
    void animatesAnotherArtifactAtBeginningOfCombat() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new DarksteelCitadel());
        Permanent opponentArtifact = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        labship.setCounterCount(CounterType.CHARGE, 2);

        advanceToCombat(player1);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(artifact.getId());
        assertThat(choice.validIds()).doesNotContain(labship.getId(), opponentArtifact.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, artifact)).isTrue();
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.FLYING)).isTrue();

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, artifact)).isFalse();
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The beginning-of-combat ability is inactive below two charge counters")
    void beginningOfCombatAbilityIsInactiveBelowThreshold() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new DarksteelCitadel());
        labship.setCounterCount(CounterType.CHARGE, 1);

        advanceToCombat(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gqs.isCreature(gd, artifact)).isFalse();
    }

    @Test
    @DisplayName("Nine charge counters grant flying and vigilance")
    void nineChargeCountersGrantFlyingAndVigilance() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());

        assertThat(gqs.hasKeyword(gd, labship, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, labship, Keyword.VIGILANCE)).isFalse();

        labship.setCounterCount(CounterType.CHARGE, 9);

        assertThat(gqs.hasKeyword(gd, labship, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, labship, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Station requires another untapped creature")
    void stationRequiresAnotherUntappedCreature() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(labship), null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void nineChargeCountersMakeLabshipACreatureUntilCountersDropBelowNine() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        labship.setCounterCount(CounterType.CHARGE, 8);
        assertThat(gqs.isCreature(gd, labship)).isFalse();

        labship.setCounterCount(CounterType.CHARGE, 9);
        assertThat(gqs.isCreature(gd, labship)).isTrue();
        assertThat(gqs.getEffectivePower(gd, labship)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, labship)).isEqualTo(4);

        labship.setCounterCount(CounterType.CHARGE, 8);
        assertThat(gqs.isCreature(gd, labship)).isFalse();
        assertThat(gqs.hasKeyword(gd, labship, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, labship, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    void combatTriggerStillResolvesAfterSourceLosesItsChargeCounters() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        labship.setCounterCount(CounterType.CHARGE, 2);

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        labship.setCounterCount(CounterType.CHARGE, 0);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, artifact)).isTrue();
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.FLYING)).isTrue();
    }

    @Test
    void combatTriggerStillResolvesAfterSourceLeavesBattlefield() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        labship.setCounterCount(CounterType.CHARGE, 2);

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(labship);
        gd.playerGraveyards.get(player1.getId()).add(labship.getCard());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, artifact)).isTrue();
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.FLYING)).isTrue();
    }

    @Test
    void doesNotAnimateArtifactsDuringOpponentsCombat() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        labship.setCounterCount(CounterType.CHARGE, 2);

        advanceToCombat(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gqs.isCreature(gd, artifact)).isFalse();
    }

    @Test
    void stationCanTapASummoningSickCreature() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setSummoningSick(true);

        harness.activateAbility(player1, battlefieldIndex(labship), null, null);
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(labship.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
    }

    @Test
    void stationCannotBeActivatedDuringCombat() {
        Permanent labship = harness.addToBattlefieldAndReturn(player1, new SynthesizerLabship());
        addCreatureReady(player1, new GrizzlyBears());
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(labship), null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private void advanceToCombat(com.github.laxika.magicalvibes.model.Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }
}
