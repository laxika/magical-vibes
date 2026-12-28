package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FrilledSandwalla;
import com.github.laxika.magicalvibes.cards.l.LimitsOfSolidarity;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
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

@CardUsed({AngelOfCondemnation.class, FrilledSandwalla.class, LimitsOfSolidarity.class, Plains.class,
        SoulWarden.class, Unsummon.class})
class AngelOfCondemnationTest extends BaseCardTest {

    @Test
    @DisplayName("Blink ability exiles the target creature")
    void blinkExilesTargetCreature() {
        addCreatureReady(player1, new AngelOfCondemnation());
        addCreatureReady(player2, new FrilledSandwalla());
        harness.addMana(player1, ManaColor.WHITE, 3);

        UUID targetId = harness.getPermanentId(player2, "Frilled Sandwalla");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Frilled Sandwalla"));
    }

    @Test
    @DisplayName("Blinked creature returns under its owner's control at the next end step")
    void blinkedCreatureReturnsAtNextEndStep() {
        addCreatureReady(player1, new AngelOfCondemnation());
        addCreatureReady(player2, new FrilledSandwalla());
        harness.addMana(player1, ManaColor.WHITE, 3);

        UUID targetId = harness.getPermanentId(player2, "Frilled Sandwalla");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");

        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Frilled Sandwalla"));
    }

    @Test
    @DisplayName("Exert ability exiles the target and keeps the Angel tapped through its next untap")
    void exertAbilityExilesAndExerts() {
        Permanent angel = addCreatureReady(player1, new AngelOfCondemnation());
        addCreatureReady(player2, new FrilledSandwalla());
        harness.addMana(player1, ManaColor.WHITE, 3);

        UUID targetId = harness.getPermanentId(player2, "Frilled Sandwalla");
        harness.activateAbility(player1, 0, 1, null, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Frilled Sandwalla"));
        assertThat(gd.exileReturnOnPermanentLeave).isNotEmpty();

        assertThat(angel.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, angel.getId())).isGreaterThan(0);
    }

    @Test
    @DisplayName("Exiled creature returns when the Angel leaves the battlefield")
    void exiledCreatureReturnsWhenAngelLeaves() {
        addCreatureReady(player1, new AngelOfCondemnation());
        addCreatureReady(player2, new FrilledSandwalla());
        harness.addMana(player1, ManaColor.WHITE, 3);

        UUID targetId = harness.getPermanentId(player2, "Frilled Sandwalla");
        harness.activateAbility(player1, 0, 1, null, targetId);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Frilled Sandwalla"));

        // Bounce the Angel so it leaves the battlefield.
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        UUID angelId = harness.getPermanentId(player1, "Angel of Condemnation");
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, angelId);

        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Frilled Sandwalla"));
        assertThat(gd.exileReturnOnPermanentLeave).isEmpty();
    }

    @Test
    @DisplayName("Blink ability cannot target the Angel itself")
    void blinkCannotTargetSelf() {
        addCreatureReady(player1, new AngelOfCondemnation());
        harness.addMana(player1, ManaColor.WHITE, 3);

        UUID angelId = harness.getPermanentId(player1, "Angel of Condemnation");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, angelId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exert ability cannot target the Angel itself")
    void exertCannotTargetSelf() {
        addCreatureReady(player1, new AngelOfCondemnation());
        harness.addMana(player1, ManaColor.WHITE, 3);

        UUID angelId = harness.getPermanentId(player1, "Angel of Condemnation");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, angelId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exert is paid immediately when activating the ability")
    void exertIsPaidBeforeResolution() {
        Permanent angel = addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, 1, null, target.getId());

        assertThat(angel.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, angel.getId())).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
    }

    @Test
    @DisplayName("Exert remains paid when the target leaves before resolution")
    void exertPersistsWhenTargetBecomesIllegal() {
        Permanent angel = addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInHand(player2, "Frilled Sandwalla");
        harness.performUntapStep(player1);
        assertThat(angel.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(angel.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Successfully exerted Angel skips only its next untap")
    void exertSkipsOnlyNextUntap() {
        Permanent angel = addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        harness.performUntapStep(player2);
        assertThat(angel.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(angel.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(angel.isTapped()).isFalse();
        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");
    }

    @Test
    @DisplayName("Exert ability does not exile if Angel leaves before resolution")
    void exertDoesNotExileAfterSourceLeaves() {
        Permanent angel = addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, angel.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Angel of Condemnation");
        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Blink still exiles and returns the creature if Angel leaves before resolution")
    void blinkWorksAfterSourceLeaves() {
        Permanent angel = addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, angel.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
        harness.assertInHand(player1, "Angel of Condemnation");
    }

    @Test
    @DisplayName("Blink return uses a delayed trigger that can be responded to")
    void blinkReturnWaitsForDelayedTriggerResolution() {
        addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        harness.passUntil(TurnStep.END_STEP);

        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");
        assertThat(gd.stack).isNotEmpty();

        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
    }

    @Test
    @DisplayName("Creature blinked during an end step stays exiled until the next turn's end step")
    void blinkDuringEndStepReturnsAtFollowingEndStep() {
        addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");

        harness.passUntil(player2, TurnStep.END_STEP);
        harness.assertNotOnBattlefield(player2, "Frilled Sandwalla");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
    }

    @Test
    @CardUsed(LimitsOfSolidarity.class)
    @DisplayName("Blinking a creature you temporarily control returns it to its owner")
    void blinkReturnsStolenCreatureToOwner() {
        addCreatureReady(player1, new AngelOfCondemnation());
        Permanent target = addCreatureReady(player2, new FrilledSandwalla());
        harness.setHand(player1, List.of(new LimitsOfSolidarity()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castAndResolveSorcery(player1, 0, target.getId());
        harness.assertOnBattlefield(player1, "Frilled Sandwalla");

        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Frilled Sandwalla");

        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Frilled Sandwalla");
        harness.assertNotOnBattlefield(player1, "Frilled Sandwalla");
    }

    @Test
    @CardUsed(Plains.class)
    @DisplayName("Neither ability can target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        addCreatureReady(player1, new AngelOfCondemnation());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exert ability can target a different Angel of Condemnation")
    void exertCanTargetAnotherAngel() {
        addCreatureReady(player1, new AngelOfCondemnation());
        Permanent otherAngel = addCreatureReady(player2, new AngelOfCondemnation());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, 1, null, otherAngel.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Angel of Condemnation");
        harness.assertOnBattlefield(player1, "Angel of Condemnation");
    }

    @Test
    @CardUsed(SoulWarden.class)
    @DisplayName("Two creatures exiled by the same Angel return together and see each other enter")
    void creaturesExiledBySameAngelReturnTogether() {
        Permanent angel = addCreatureReady(player1, new AngelOfCondemnation());
        Permanent firstWarden = addCreatureReady(player2, new SoulWarden());
        Permanent secondWarden = addCreatureReady(player2, new SoulWarden());

        for (Permanent warden : List.of(firstWarden, secondWarden)) {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.addMana(player1, ManaColor.WHITE, 3);
            harness.activateAbility(player1, 0, 1, null, warden.getId());
            harness.passBothPriorities();
            // The first untap step is skipped by exert, the second untaps the Angel.
            harness.performUntapStep(player1);
            harness.performUntapStep(player1);
        }
        assertThat(gd.getPlayerExiledCards(player2.getId())).hasSize(2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, angel.getId());
        for (int i = 0; i < 5 && !gd.stack.isEmpty(); i++) {
            harness.passBothPriorities();
        }

        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(2);
        harness.assertLife(player2, lifeBefore + 2);
    }
}
