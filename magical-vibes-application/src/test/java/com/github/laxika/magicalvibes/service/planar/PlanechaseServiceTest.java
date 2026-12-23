package com.github.laxika.magicalvibes.service.planar;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantControllerSpellsCantBeCounteredByColorsEffect;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Panopticon;
import com.github.laxika.magicalvibes.cards.v.Voidslime;
import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.model.effect.*;
import com.github.laxika.magicalvibes.model.planar.*;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

@CardUsed({Panopticon.class, GrizzlyBears.class, Voidslime.class})
class PlanechaseServiceTest extends BaseCardTest {
    private PlanechaseService planar;

    @BeforeEach
    void setupPlanarState() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.deck.add(new Panopticon());
        gd.startingPlayerId = player1.getId();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private Card fixture(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    private Card fixture(String name, CardType type, Trigger trigger, CardEffect effect) {
        Card card = fixture(name, type);
        card.addTrigger(trigger, effect);
        return card;
    }

    private Card staticFixture(String name, CardType type, CardEffect effect) {
        Card card = fixture(name, type);
        card.addStaticEffect(effect);
        return card;
    }

    private PlanarObject faceUp(Card card) {
        PlanarObject object = new PlanarObject(card, gd.nextTimestamp());
        gd.planechase.faceUp.add(object);
        return object;
    }

    @Test
    void continuousBoostAffectsBothPlayersAndStopsAfterPlaneswalking() {
        faceUp(staticFixture("Test plane", CardType.PLANE,
                new StaticBoostEffect(1, 1, Set.of(Keyword.FLYING), Subjects.otherCreatures())));
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent first = gd.playerBattlefields.get(player1.getId()).getFirst();
        Permanent second = gd.playerBattlefields.get(player2.getId()).getFirst();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, first, Keyword.FLYING)).isTrue();
        harness.inMutationScope(() -> planar.planeswalk(gd));
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, first, Keyword.FLYING)).isFalse();
    }

    @Test
    void controllerRelativeContinuousEffectMovesWithController() {
        faceUp(staticFixture("Test plane", CardType.PLANE,
                new StaticBoostEffect(1, 1, Set.of(), Subjects.otherCreaturesYouControl())));
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent first = gd.playerBattlefields.get(player1.getId()).getFirst();
        Permanent second = gd.playerBattlefields.get(player2.getId()).getFirst();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(3);
        gd.planechase.controllerId = player2.getId();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
    }

    @Test
    void encounterWaitsForResolutionThenAutomaticallyPlaneswalks() {
        gd.planechase.deck.addFirst(fixture("Test phenomenon", CardType.PHENOMENON,
                Triggers.encounterThis(), new DrawCardEffect(1)));
        int before = gd.playerHands.get(player1.getId()).size();
        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.runStateBasedActions();
        assertThat(gd.planechase.faceUp.getFirst().getCard().getName()).isEqualTo("Test phenomenon");
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(before + 1);
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isInstanceOf(Panopticon.class);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(before + 2);
    }

    @Test
    void phenomenonWaitsForAllOfItsTriggeredAbilities() {
        Card phenomenon = fixture("Test phenomenon", CardType.PHENOMENON,
                Triggers.encounterThis(), new DrawCardEffect(1));
        phenomenon.addTrigger(Triggers.encounterThis(), new DrawCardEffect(1));
        gd.planechase.deck.addFirst(phenomenon);
        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isSameAs(phenomenon);
        harness.passBothPriorities();
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isInstanceOf(Panopticon.class);
    }

    @Test
    void startingRevealSkipsPhenomenaWithoutTriggering() {
        gd.planechase.deck.addFirst(fixture("Test phenomenon", CardType.PHENOMENON,
                Triggers.encounterThis(), new DrawCardEffect(1)));
        harness.inMutationScope(() -> planar.start(gd));
        assertThat(gd.stack).isEmpty();
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isInstanceOf(Panopticon.class);
        assertThat(gd.planechase.deck).hasSize(1);
    }

    @Test
    void targetedChaosUsesExistingChoiceAndDamageResolution() {
        faceUp(fixture("Test plane", CardType.PLANE, Triggers.chaosEnsues(),
                DealDamageEffect.toAnyTarget(2)));
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    void planeswalkAbilityOfTwoEffectsIsOneStackObject() {
        Card plane = fixture("Test plane", CardType.PLANE);
        plane.addTrigger(Triggers.planeswalkToThis(), new DrawCardEffect(1), new GainLifeEffect(2));
        gd.planechase.deck.addFirst(plane);
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.inMutationScope(() -> planar.reveal(gd, true));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEffectsToResolve()).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        harness.assertLife(player1, 22);
    }

    @Test
    void upkeepAbilityOfTwoEffectsIsOneStackObject() {
        Card plane = fixture("Test plane", CardType.PLANE);
        plane.addTrigger(Triggers.upkeep(ActivePlayer.YOU), new DrawCardEffect(1), new GainLifeEffect(2));
        faceUp(plane);
        var steps = GameTestEngineContext.get().getBean(com.github.laxika.magicalvibes.service.turn.StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleUpkeepTriggers(gd));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEffectsToResolve()).hasSize(2);
    }

    @Test
    void targetedChaosAbilityTakesItsUntargetedEffectOntoOneStackObject() {
        Card plane = fixture("Test plane", CardType.PLANE);
        plane.addTrigger(Triggers.chaosEnsues(), DealDamageEffect.toAnyTarget(2), new GainLifeEffect(2));
        faceUp(plane);
        harness.inMutationScope(() -> planar.chaos(gd));
        assertThat(gd.stack).isEmpty();
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEffectsToResolve()).hasSize(2);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
        harness.assertLife(player1, 22);
    }

    @Test
    void targetedEncounterIsNotSkippedWhileWaitingForItsTarget() {
        gd.planechase.deck.addFirst(fixture("Test phenomenon", CardType.PHENOMENON,
                Triggers.encounterThis(), DealDamageEffect.toAnyTarget(2)));
        harness.inMutationScope(() -> planar.reveal(gd, true));
        assertThat(planar.checkPhenomena(gd)).isFalse();
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isInstanceOf(Panopticon.class);
    }

    @Test
    void planarActivatedAbilityPaysThenResolvesNormally() {
        Card plane = fixture("Test plane", CardType.PLANE);
        plane.addActivatedAbility(new ActivatedAbility(false, "{1}", List.of(new DrawCardEffect(1)), "Draw a card."));
        var source = faceUp(plane);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int before = gd.playerHands.get(player1.getId()).size();
        gs.activatePlanarAbility(gd, player1, source.getId(), 0, 0, null, null);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(before);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(before + 1);
    }

    @Test
    void sourceLessPlaneswalkingAbilityCanBeCountered() {
        var source = faceUp(new Panopticon());
        gd.stack.add(TestStackDoor.triggered(null, player1.getId(),
                "Planeswalk", List.of(new PlaneswalkEffect())));
        var id = gd.stack.getLast().getTargetableId();
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1.getId(),
                new GrantControllerSpellsCantBeCounteredByColorsEffect(Set.of(CardColor.BLUE)), player1.getId(), Duration.UNTIL_END_OF_TURN));
        harness.setHand(player2, List.of(new Voidslime()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);
        var validTargets = GameTestEngineContext.get().getBean(
                com.github.laxika.magicalvibes.service.target.ValidTargetService.class)
                .computeValidTargetsForSpell(gd, gd.playerHands.get(player2.getId()).getFirst(), player2.getId(), List.of());
        assertThat(validTargets.validPermanentIds()).contains(id);
        harness.castInstant(player2, 0, id);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.planechase.faceUp).containsExactly(source);
    }

    @Test
    void multipleDepartingPlanesAreOrderedWithoutTouchingLibraries() {
        var first = faceUp(fixture("First plane", CardType.PLANE));
        var second = faceUp(fixture("Second plane", CardType.PLANE));
        int librarySize = gd.playerDecks.get(player1.getId()).size();
        harness.inMutationScope(() -> planar.planeswalk(gd));
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));
        assertThat(gd.planechase.deck).containsExactly(second.getCard(), first.getCard());
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySize);
    }

    @Test
    void publicProjectionNeverIncludesHiddenDeckOrder() {
        faceUp(new Panopticon());
        var view = GameTestEngineContext.get().getBean(PlanechaseViewService.class).create(gd, player1.getId());
        assertThat(view.deckSize()).isEqualTo(1);
        assertThat(view.faceUp()).hasSize(1);
        assertThat(view.canRoll()).isTrue();
        assertThat(view.canPayRoll()).isTrue();
        assertThat(GameTestEngineContext.get().getBean(PlanechaseViewService.class)
                .create(gd, player2.getId()).canRoll()).isFalse();
    }
    @Test
    void counteredEncounterStillPlaneswalksOnward() {
        gd.planechase.deck.addFirst(fixture("Test phenomenon", CardType.PHENOMENON,
                Triggers.encounterThis(), new DrawCardEffect(1)));
        harness.inMutationScope(() -> planar.reveal(gd, true));
        var target = gd.stack.getLast().getTargetableId();
        int before = gd.playerHands.get(player1.getId()).size();
        harness.setHand(player2, List.of(new Voidslime()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, target);
        harness.passBothPriorities();
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isInstanceOf(Panopticon.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(before);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(before + 1);
    }

    @Test
    void phenomenonDoesNotMoveDuringAnUnfinishedResolution() {
        faceUp(fixture("Test phenomenon", CardType.PHENOMENON));
        gd.effectResolutionDepth = 1;
        assertThat(planar.checkPhenomena(gd)).isFalse();
        gd.effectResolutionDepth = 0;
        harness.inMutationScope(() -> assertThat(planar.checkPhenomena(gd)).isTrue());
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isInstanceOf(Panopticon.class);
    }

    @Test
    void staleOrUnauthorizedPlanarActivationDoesNotSpendMana() {
        Card plane = fixture("Test plane", CardType.PLANE);
        plane.addActivatedAbility(new ActivatedAbility(false, "{1}", List.of(new DrawCardEffect(1)), "Draw a card."));
        var source = faceUp(plane);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> gs.activatePlanarAbility(gd, player2, source.getId(), 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.inMutationScope(() -> planar.planeswalk(gd));
        assertThatThrownBy(() -> gs.activatePlanarAbility(gd, player1, source.getId(), 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    void planeswalkingExpiresOnlyTheMatchingFloatingDuration() {
        faceUp(fixture("Test plane", CardType.PLANE));
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent creature = gd.playerBattlefields.get(player1.getId()).getFirst();
        gd.addFloatingEffect(new com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect(
                java.util.UUID.randomUUID(), "Test plane", null, player1.getId(),
                new PowerToughnessBoostEffect(1, 1), creature.getId(), null, null,
                Duration.UNTIL_PLANESWALK, gd.nextTimestamp()));
        gd.addFloatingEffect(new com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect(
                java.util.UUID.randomUUID(), "Other effect", null, player1.getId(),
                new PowerToughnessBoostEffect(2, 2), creature.getId(), null, null,
                Duration.UNTIL_END_OF_TURN, gd.nextTimestamp()));
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        harness.inMutationScope(() -> planar.planeswalk(gd));
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
    }

    @Test
    void separateAbilitiesOfTheSamePlaneHaveIndependentStackTargets() {
        faceUp(new Panopticon());
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.inMutationScope(() -> planar.chaos(gd));
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getFirst().getTargetableId()).isNotEqualTo(gd.stack.getLast().getTargetableId());
    }

    @Test
    void simulationCopiesPendingPlanarTargetSnapshots() {
        faceUp(fixture("Test plane", CardType.PLANE, Triggers.chaosEnsues(),
                DealDamageEffect.toAnyTarget(2)));
        harness.inMutationScope(() -> planar.chaos(gd));
        var original = (PermanentChoiceContext.AttackTriggerTarget) gd.pendingInteractions.getFirst();
        GameData copy = gd.simulationCopy();
        var copied = (PermanentChoiceContext.AttackTriggerTarget) copy.pendingInteractions.getFirst();
        copied.triggerRecord().getSourcePlanarObject().getCounters().put(CounterType.CHARGE, 2);
        copy.queuedTriggerRecord(copied).getSourcePlanarObject().getCounters().put(CounterType.CHARGE, 4);
        copy.planechase.faceUp.getFirst().getCounters().put(CounterType.CHARGE, 3);
        assertThat(original.triggerRecord().getSourcePlanarObject().getCounters()).isEmpty();
        assertThat(gd.queuedTriggerRecord(original).getSourcePlanarObject().getCounters()).isEmpty();
        assertThat(gd.planechase.faceUp.getFirst().getCounters()).isEmpty();
        assertThat(copied.triggerRecord().getSourcePlanarObject().getId())
                .isEqualTo(original.triggerRecord().getSourcePlanarObject().getId());
    }


    @Test
    @CardUsed(com.github.laxika.magicalvibes.cards.s.StrionicResonator.class)
    void sourceLessPlaneswalkingAbilityCanBeCopied() {
        faceUp(new Panopticon());
        harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.s.StrionicResonator());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        gd.stack.add(TestStackDoor.triggered(null, player1.getId(),
                "Planeswalk", List.of(new PlaneswalkEffect())));
        var target = gd.stack.getLast().getTargetableId();
        harness.activateAbility(player1, 0, null, target);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getFirst().getTargetableId()).isEqualTo(target);
        assertThat(gd.stack.getLast().getTargetableId()).isNotEqualTo(target);
        assertThat(gd.stack.getLast().isCopy()).isTrue();
    }

    @Test
    void turnControllerReceivesTheControlledPlayersRollAvailability() {
        faceUp(new Panopticon());
        harness.forceActivePlayer(player2);
        gd.planechase.controllerId = player2.getId();
        gd.controlPlayer("Test", null, player1.getId(), player2.getId(),
                com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);
        var views = GameTestEngineContext.get().getBean(PlanechaseViewService.class);
        assertThat(views.create(gd, player1.getId()).canRoll()).isTrue();
        assertThat(views.create(gd, player2.getId()).canRoll()).isFalse();
        gs.rollPlanarDie(gd, player1);
        assertThat(gd.planechase.lastRollPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("A player another player controls cannot roll the planar die themselves")
    void controlledPlayerCannotRollThePlanarDie() {
        faceUp(new Panopticon());
        harness.forceActivePlayer(player2);
        gd.planechase.controllerId = player2.getId();
        gd.controlPlayer("Test", null, player1.getId(), player2.getId(),
                com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);

        assertThatThrownBy(() -> gs.rollPlanarDie(gd, player2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(gd.planechase.rollSequence).isZero();
    }

    @Test
    @DisplayName("A player another player controls cannot activate a planar ability themselves, and the controller activates it for them")
    void controlledPlayerCannotActivateAPlanarAbility() {
        Card plane = fixture("Test plane", CardType.PLANE);
        plane.addActivatedAbility(new ActivatedAbility(false, "{1}", List.of(new DrawCardEffect(1)), "Draw a card."));
        var source = faceUp(plane);
        harness.forceActivePlayer(player2);
        gd.planechase.controllerId = player2.getId();
        gd.controlPlayer("Test", null, player1.getId(), player2.getId(),
                com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> gs.activatePlanarAbility(gd, player2, source.getId(), 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);

        gs.activatePlanarAbility(gd, player1, source.getId(), 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack.getLast().getControllerId()).isEqualTo(player2.getId());
    }

    @Test
    void upkeepAndEndStepAbilitiesUseTheCurrentPlanarController() {
        Card plane = fixture("Test plane", CardType.PLANE, Triggers.upkeep(ActivePlayer.YOU), new DrawCardEffect(1));
        plane.addTrigger(Triggers.endStep(ActivePlayer.ANY), new DrawCardEffect(1));
        faceUp(plane);
        var steps = GameTestEngineContext.get().getBean(com.github.laxika.magicalvibes.service.turn.StepTriggerService.class);
        int firstBefore = gd.playerHands.get(player1.getId()).size();
        harness.inMutationScope(() -> steps.handleUpkeepTriggers(gd));
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(firstBefore + 1);
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        int secondBefore = gd.playerHands.get(player2.getId()).size();
        harness.inMutationScope(() -> steps.handleEndStepTriggers(gd));
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(secondBefore + 1);
    }

    @Test
    void reconnectAndUpdatesProjectTheSameIndependentPlanarSnapshot() {
        var source = faceUp(new Panopticon());
        source.getCounters().put(CounterType.CHARGE, 1);
        var projections = GameTestEngineContext.get().getBean(com.github.laxika.magicalvibes.service.GameViewProjectionFactory.class);
        var initial = projections.getJoinGame(gd, player1.getId()).planechase();
        var update = projections.createGameStateMessages(gd, List.of(), List.of(player1.getId()))
                .get(player1.getId()).planechase();
        assertThat(update).isEqualTo(initial);
        source.getCounters().put(CounterType.CHARGE, 2);
        assertThat(initial.faceUp().getFirst().counters()).containsEntry(CounterType.CHARGE, 1);
        var reconnected = projections.getJoinGame(gd, player1.getId()).planechase();
        assertThat(reconnected.faceUp().getFirst().counters()).containsEntry(CounterType.CHARGE, 2);
        assertThat(reconnected.faceUp().getFirst().id()).isEqualTo(source.getId());
    }

    @Test
    void powerstoneManaSourcesKeepAPayableRollAvailable() {
        faceUp(new Panopticon());
        gd.planechase.recordSpecialAction(player1.getId(), gd.turnNumber);
        gd.planechase.recordSpecialAction(player1.getId(), gd.turnNumber);
        new ManaRestriction.Powerstone().applyTo(gd.playerManaPools.get(player1.getId()), ManaColor.COLORLESS, 1);
        Card powerstone = fixture("Powerstone", CardType.ARTIFACT);
        powerstone.addActivatedAbility(new ActivatedAbility(true, null,
                List.of(new AwardRestrictedManaEffect(ManaColor.COLORLESS, 1, new ManaRestriction.Powerstone())), "Add mana."));
        harness.addToBattlefield(player1, powerstone);
        var views = GameTestEngineContext.get().getBean(PlanechaseViewService.class);
        assertThat(views.create(gd, player1.getId()).canRoll()).isTrue();
        assertThat(views.create(gd, player1.getId()).canPayRoll()).isFalse();
        harness.activateAbility(player1, 0, null, null);
        assertThat(views.create(gd, player1.getId()).canPayRoll()).isTrue();
        gs.rollPlanarDie(gd, player1);
        assertThat(gd.planechase.rollSequence).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    void queuedTargetsPreventRollingBeforeTheTriggerIsPutOnTheStack() {
        faceUp(fixture("Test plane", CardType.PLANE, Triggers.chaosEnsues(),
                DealDamageEffect.toAnyTarget(2)));
        harness.inMutationScope(() -> planar.chaos(gd));
        assertThat(planar.canRollAtThisTime(gd, player1.getId())).isFalse();
    }

    @Test
    void lobbyCreationEnablesPlanarStateOnlyWhenRequested() {
        var setup = harness.getGameSetupService();
        var creator = new Player(java.util.UUID.randomUUID(), "Planar player");
        GameData enabled = setup.createGame("Planechase", creator, "10e-white-theme-deck", false, null, true);
        try {
            assertThat(enabled.planechase.deck).hasSize(20);
            assertThat(enabled.planechase.faceUp).isEmpty();
            assertThat(enabled.status).isEqualTo(GameStatus.WAITING);
        } finally {
            harness.getGameRegistry().remove(enabled.id);
        }
        GameData ordinary = setup.createGame("Ordinary", creator, "10e-white-theme-deck", false);
        try {
            assertThat(ordinary.planechase).isNull();
        } finally {
            harness.getGameRegistry().remove(ordinary.id);
        }
    }

    @Test
    @DisplayName("Planeswalking to planar deck cards puts the face-up cards on the bottom and turns those cards face up")
    void planeswalkToNamedCardsDepartsFromTheFaceUpCards() {
        gd.planechase.deck.clear();
        Card old = faceUp(fixture("Old plane", CardType.PLANE)).getCard();
        Card skipped = fixture("Skipped phenomenon", CardType.PHENOMENON);
        Card first = fixture("First plane", CardType.PLANE);
        Card second = fixture("Second plane", CardType.PLANE);
        gd.planechase.deck.addAll(List.of(first, skipped, second));

        harness.inMutationScope(() -> planar.planeswalkTo(gd, List.of(first, second), true, player1.getId()));

        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard).containsExactly(first, second);
        assertThat(gd.planechase.deck).containsExactly(skipped, old);
        assertThat(gd.planechase.planeswalkedToNamesThisTurn).containsExactlyInAnyOrder("First plane", "Second plane");
    }

    @Test
    @DisplayName("A pending ability of a plane planeswalked away from remembers the counters the plane last had")
    void planeswalkToRecordsTheDepartingPlaneAsItLastExisted() {
        gd.planechase.deck.clear();
        PlanarObject old = faceUp(fixture("Old plane", CardType.PLANE));
        Card arriving = fixture("Arriving plane", CardType.PLANE);
        gd.planechase.deck.add(arriving);
        StackEntry ability = TestStackDoor.triggered(old.getCard(), player1.getId(), "Its ability", List.of());
        ability.setSourcePlanarObject(old.copy());
        gd.stack.add(ability);
        old.getCounters().put(CounterType.CHARGE, 3);

        harness.inMutationScope(() -> planar.planeswalkTo(gd, List.of(arriving), true, player1.getId()));

        assertThat(ability.getSourcePlanarObject().getCounters()).containsEntry(CounterType.CHARGE, 3);
    }

    @Test
    @DisplayName("Planeswalking to a card without departing keeps every face-up card")
    void planeswalkToWithoutDepartingKeepsTheFaceUpCards() {
        gd.planechase.deck.clear();
        Card old = faceUp(fixture("Old plane", CardType.PLANE)).getCard();
        Card arriving = fixture("Arriving plane", CardType.PLANE);
        gd.planechase.deck.add(arriving);

        harness.inMutationScope(() -> planar.planeswalkTo(gd, List.of(arriving), false, player1.getId()));

        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard).containsExactly(old, arriving);
        assertThat(gd.planechase.deck).isEmpty();
    }

    @Test
    @DisplayName("Planeswalking to a card no longer in the planar deck does nothing")
    void planeswalkToACardOutsideTheDeckDoesNothing() {
        gd.planechase.deck.clear();
        Card old = faceUp(fixture("Old plane", CardType.PLANE)).getCard();
        Card elsewhere = fixture("Elsewhere plane", CardType.PLANE);

        harness.inMutationScope(() -> planar.planeswalkTo(gd, List.of(elsewhere), true, player1.getId()));

        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard).containsExactly(old);
        assertThat(gd.planechase.deck).isEmpty();
    }

    @Test
    @DisplayName("Chaos ensuing on a revealed planar deck card triggers only its chaos ability, under the given controller")
    void chaosOnARevealedCardTriggersOnlyItsChaosAbility() {
        faceUp(fixture("Face-up plane", CardType.PLANE, Triggers.chaosEnsues(), new DrawCardEffect(1)));
        Card revealed = fixture("Revealed plane", CardType.PLANE, Triggers.chaosEnsues(), new DrawCardEffect(1));
        gd.planechase.deck.addFirst(revealed);

        harness.inMutationScope(() -> planar.chaosOn(gd, List.of(revealed), player1.getId()));

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(revealed);
            assertThat(entry.getControllerId()).isEqualTo(player1.getId());
        });
        assertThat(gd.planechase.deck.getFirst()).isSameAs(revealed);
    }

}
