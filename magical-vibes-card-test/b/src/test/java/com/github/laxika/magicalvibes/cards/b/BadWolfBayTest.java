package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.m.Madlands;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.cards.g.GhostlyFlicker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.Panopticon;
import com.github.laxika.magicalvibes.cards.r.RecklessImpulse;
import com.github.laxika.magicalvibes.cards.t.TempleOfMalice;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BadWolfBay.class, GrizzlyBears.class, Panopticon.class, GhostlyFlicker.class, Island.class,
        RecklessImpulse.class, TempleOfMalice.class, RavensCrime.class, Madlands.class})
class BadWolfBayTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.deck.add(new Panopticon());
        gd.planechase.faceUp.add(new PlanarObject(new BadWolfBay(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Exiles the target creature and returns it under its owner's control at the next end step")
    void exilesUpToOneCreatureAndReturnsItToItsOwnersBattlefieldAtTheNextEndStep() {
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        triggerBeginningOfCombat();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(bear.getCard());

        harness.forceStep(TurnStep.END_STEP);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleEndStepTriggers(gd));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(bear.getCard());
    }

    @Test
    @DisplayName("The chaos ability goes on the stack as one ability")
    void chaosAbilityIsOneStackObject() {
        harness.inMutationScope(() -> planar.chaos(gd));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEffectsToResolve()).hasSize(2);
    }

    @Test
    @DisplayName("Chaos keeps the exiled creature in exile at the delayed return, then planeswalks")
    void chaosPreventsTheDelayedReturnAndPlaneswalks() {
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        triggerBeginningOfCombat();
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        harness.passBothPriorities();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.planechase.faceUp).extracting(object -> object.getCard().getName())
                .containsExactly("Panopticon");

        harness.forceStep(TurnStep.END_STEP);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleEndStepTriggers(gd));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(bear.getCard());
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(bear.getCard());
    }

    @Test
    @DisplayName("After chaos, no card enters from exile this turn: a flickered creature and land stay exiled")
    void afterChaosFlickeredCardsStayInExile() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GhostlyFlicker()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveInstant(player1, 0, List.<UUID>of(bear.getId(), island.getId()));

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Island");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bear.getCard(), island.getCard());
    }

    @Test
    @DisplayName("The beginning of combat ability may choose no target and then exiles nothing")
    void mayChooseNoCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        triggerBeginningOfCombat();
        // The controller's own id answers "no target" for an "up to one target" ability.
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("After chaos, a creature spell cast from exile still enters, because it enters from the stack")
    void afterChaosCreatureCastFromExileEnters() {
        Card bear = new GrizzlyBears();
        exileWithRecklessImpulseThenChaos(bear);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castFromExile(player1, bear.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(bear);
    }

    @Test
    @DisplayName("After chaos, a land can't be played from exile and its enters ability doesn't trigger")
    void afterChaosLandCantBePlayedFromExile() {
        Card temple = new TempleOfMalice();
        exileWithRecklessImpulseThenChaos(temple);

        assertThatThrownBy(() -> harness.castFromExile(player1, temple.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Temple of Malice");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(temple);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(temple.getId(), player1.getId());
    }

    @Test
    @DisplayName("The chaos restriction ends with the turn: cards flickered on the next turn return")
    void chaosRestrictionEndsWithTheTurn() {
        harness.setHand(player1, List.of());
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new GhostlyFlicker()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveInstant(player1, 0, List.<UUID>of(bear.getId(), island.getId()));

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Island");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    /** Exiles {@code card} with Reckless Impulse, which lets player1 play it, then resolves the chaos ability. */
    private void exileWithRecklessImpulseThenChaos(Card card) {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setLibrary(player1, List.of(card, new Island(), new Island(), new Island()));
        harness.setHand(player1, List.of(new RecklessImpulse()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        // Panopticon's "when you planeswalk here" ability.
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void triggerBeginningOfCombat() {
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleBeginningOfCombatTriggers(gd));
        harness.beginTriggerChoices();
    }

    @Test
    @DisplayName("After chaos, a land discarded with madness can't be played and goes to the graveyard")
    void afterChaosMadnessLandCantBePlayed() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new RavensCrime(), new Madlands()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveSorcery(player1, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Madlands");
        harness.assertInGraveyard(player1, "Madlands");
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
    }
}
