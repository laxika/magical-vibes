package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.a.AshnodsCylix;
import com.github.laxika.magicalvibes.cards.s.SoldeviHeretic;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FeveredStrength.class, SoldeviHeretic.class, AshnodsCylix.class})
class FeveredStrengthTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving gives the target +2/+0 and schedules a draw instead of drawing now")
    void boostsAndSchedulesDraw() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SoldeviHeretic());

        castFeveredStrength(target.getId());

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().controllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The scheduled draw resolves at the next upkeep")
    void drawResolvesAtNextUpkeep() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SoldeviHeretic());

        castFeveredStrength(target.getId());

        int handBefore = gd.playerHands.get(player1.getId()).size();
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("The boost wears off at cleanup")
    void boostWearsOff() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SoldeviHeretic());

        castFeveredStrength(target.getId());

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("Can target a creature an opponent controls")
    void canTargetOpponentCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SoldeviHeretic());

        castFeveredStrength(target.getId());

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("If the target leaves before resolution, the spell fizzles without scheduling the draw")
    void targetLeavingBeforeResolutionFizzlesSpell() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SoldeviHeretic());
        prepareFeveredStrength();
        harness.castInstant(player1, 0, target.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, target));
        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        harness.assertInHand(player1, "Soldevi Heretic");
        harness.assertInGraveyard(player1, "Fevered Strength");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        harness.addToBattlefield(player1, new SoldeviHeretic());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AshnodsCylix());
        prepareFeveredStrength();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("The delayed draw survives the target leaving after resolution and happens only once")
    void delayedDrawSurvivesTargetLeavingAndDoesNotRepeat() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SoldeviHeretic());
        castFeveredStrength(target.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, target));

        int opponentHandBefore = gd.playerHands.get(player2.getId()).size();
        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandBefore);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Casting during upkeep waits until the following turn's upkeep")
    void castingDuringUpkeepWaitsUntilNextTurn() {
        advanceToUpkeep(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SoldeviHeretic());
        castFeveredStrength(target.getId());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        int handBeforeUpkeep = gd.playerHands.get(player1.getId()).size();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBeforeUpkeep + 1);
    }

    private void castFeveredStrength(UUID targetId) {
        prepareFeveredStrength();
        harness.castAndResolveInstant(player1, 0, targetId);
    }

    private void prepareFeveredStrength() {
        harness.setHand(player1, List.of(new FeveredStrength()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
