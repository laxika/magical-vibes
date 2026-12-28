package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.o.OrcishHealer;
import com.github.laxika.magicalvibes.cards.w.WallOfPineNeedles;
import com.github.laxika.magicalvibes.cards.z.ZuranOrb;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Gravebind.class, BalduvianBears.class, OrcishHealer.class, WallOfPineNeedles.class, ZuranOrb.class})
class GravebindTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving marks the target so it can't be regenerated and schedules a draw")
    void marksTargetAndSchedulesDraw() {
        Permanent healer = addRegeneratingCreature(player2);
        harness.setHand(player1, List.of(new Gravebind()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, healer.getId());

        assertThat(gd.cantBeRegenerated(healer.getId())).isTrue();
        assertThat(gd.regenerationShieldCount(healer.getId())).isEqualTo(1);

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().controllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Fizzles without scheduling a draw when the target leaves before resolution")
    void fizzlesWithoutSchedulingDrawWhenTargetLeavesBeforeResolution() {
        Permanent healer = addRegeneratingCreature(player2);
        harness.setHand(player1, List.of(new Gravebind()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0, healer.getId());
        gd.playerBattlefields.get(player2.getId()).remove(healer);
        harness.passBothPriorities();

        assertThat(gd.cantBeRegenerated(healer.getId())).isFalse();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("A marked creature dies in combat despite its regeneration shield")
    void markedCreatureDiesInCombatDespiteShield() {
        Permanent healer = addRegeneratingCreature(player2);
        harness.setHand(player1, List.of(new Gravebind()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, healer.getId());

        addCreatureReady(player1, new BalduvianBears());
        declareAttackers(List.of(0));
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Orcish Healer");
        harness.assertInGraveyard(player2, "Orcish Healer");
    }

    @Test
    @DisplayName("The scheduled draw resolves at the next upkeep")
    void drawResolvesAtNextUpkeep() {
        Permanent healer = addRegeneratingCreature(player2);
        harness.setHand(player1, List.of(new Gravebind()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, healer.getId());

        int handBefore = gd.playerHands.get(player1.getId()).size();
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("The can't-be-regenerated mark clears during end-of-turn cleanup")
    void markClearsAtEndOfTurn() {
        Permanent healer = addRegeneratingCreature(player2);
        harness.setHand(player1, List.of(new Gravebind()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, healer.getId());
        assertThat(gd.cantBeRegenerated(healer.getId())).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.cantBeRegenerated(healer.getId())).isFalse();
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new BalduvianBears());
        Permanent orb = harness.addToBattlefieldAndReturn(player1, new ZuranOrb());
        harness.setHand(player1, List.of(new Gravebind()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, orb.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("A regeneration shield created afterward is not applied to the marked creature")
    void laterRegenerationShieldCannotSaveMarkedCreature() {
        Permanent wall = addCreatureReady(player2, new WallOfPineNeedles());
        harness.setHand(player1, List.of(new Gravebind()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, wall.getId());

        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.regenerationShieldCount(wall.getId())).isEqualTo(1);

        wall.setMarkedDamage(3);
        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player2, "Wall of Pine Needles");
        harness.assertInGraveyard(player2, "Wall of Pine Needles");
    }

    @Test
    @DisplayName("Casting during upkeep waits until the next turn's upkeep to draw")
    void castingDuringUpkeepDoesNotDrawDuringSameTurn() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        advanceToUpkeep(player1);
        harness.setHand(player1, List.of(new Gravebind()));
        harness.setLibrary(player1, List.of(new BalduvianBears(), new ZuranOrb()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        StepTriggerService stepTriggerService = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> stepTriggerService.handleUpkeepTriggers(gd));
        assertThat(gd.stack).isEmpty();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);

        advanceToUpkeep(player2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Balduvian Bears");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("The delayed draw survives the target's death and triggers only once")
    void delayedDrawSurvivesTargetDeathAndTriggersOnlyOnce() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        harness.setHand(player1, List.of(new Gravebind()));
        harness.setLibrary(player1, List.of(new ZuranOrb(), new BalduvianBears()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        bears.setMarkedDamage(2);
        harness.runStateBasedActions();
        harness.assertInGraveyard(player2, "Balduvian Bears");

        advanceToUpkeep(player2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.passBothPriorities();
        harness.assertInHand(player1, "Zuran Orb");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);

        advanceToUpkeep(player1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    private Permanent addRegeneratingCreature(Player player) {
        Permanent perm = addCreatureReady(player, new OrcishHealer());
        WaitingEffects.addRegenerationShields(gd, perm.getId(), 1);
        return perm;
    }
}
