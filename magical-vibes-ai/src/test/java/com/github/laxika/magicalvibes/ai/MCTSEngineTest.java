package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.TragedyFeaster;
import com.github.laxika.magicalvibes.cards.e.Eviscerate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.cards.g.GladecoverScout;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class MCTSEngineTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;
    private GameSimulator simulator;
    private MCTSEngine engine;

    /**
     * A library that cannot influence a rollout: rollouts never sequence land drops and never cast
     * lands, so every draw off this is inert. Deep enough that nothing decks inside the rollout
     * horizon.
     */
    private static List<Card> inertLibrary() {
        return IntStream.range(0, 30).mapToObj(i -> (Card) new Forest()).toList();
    }

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, inertLibrary());
        harness.setLibrary(player2, inertLibrary());
        simulator = HeadlessSimulationContext.getSimulator();
        engine = new MCTSEngine(simulator, 42L, 500);
    }

    @Test
    @DisplayName("Budget of 1 still returns a valid action")
    void budgetOneReturnsValidAction() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction action = engine.search(gd, player1.getId(), 1);

        assertThat(action).isNotNull();
        assertThat(action).isInstanceOfAny(
                SimulationAction.BeginCast.class,
                SimulationAction.PassPriority.class
        );
    }

    @Test
    @DisplayName("MCTS casts a spell from the hand Sen Triplets lets it cast from rather than passing")
    void mctsChoosesSpellFromSenControlledHand() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new SerraAngel()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();
        gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer("Sen Triplets",
                null, player1.getId(), new com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect(),
                player2.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

        SimulationAction action = engine.search(gd, player1.getId(), 100);

        assertThat(action).isEqualTo(new SimulationAction.BeginCast(0, null, player2.getId(), null));
    }

    @Test
    @DisplayName("MCTS chooses to play a spell when mana is available")
    void mctsChoosesToPlaySpell() {
        // Offer choice between Grizzly Bears (2/2) and Serra Angel (4/4 flying vigilance)
        harness.setHand(player1, List.of(new GrizzlyBears(), new SerraAngel()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction action = engine.search(gd, player1.getId(), 100);

        // MCTS should choose to play a spell rather than pass
        assertThat(action).isNotNull();
        assertThat(action).isInstanceOf(SimulationAction.BeginCast.class);
    }

    @Test
    @DisplayName("Budget of 100 completes within reasonable time")
    void budgetCompletesInTime() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, inertLibrary());
        harness.setLibrary(player2, inertLibrary());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        long start = System.currentTimeMillis();
        SimulationAction action = engine.search(gd, player1.getId(), 100);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(action).isNotNull();
        assertThat(engine.getLastSearchIterations()).isBetween(1, 100);
        // The full build runs this beside the application suite, so allow for CPU contention.
        assertThat(elapsed).isLessThan(180_000);
    }

    @Test
    @DisplayName("With only pass available, MCTS returns pass")
    void onlyPassAvailable() {
        harness.setHand(player1, List.of());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction action = engine.search(gd, player1.getId(), 50);

        assertThat(action).isInstanceOf(SimulationAction.PassPriority.class);
    }

    @Test
    @DisplayName("Ability MCTS sends Rod of Ruin damage to opponent instead of warded nonlethal creature")
    void abilityMctsPrefersOpponentOverWardedNonlethalCreature() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfRuin());
        harness.addToBattlefield(player2, new TragedyFeaster());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player1, List.of());
        // Same rollout noise the tiny-budget test below pins away, and for the same reason: the
        // harness deals both players a shuffled library and opening hand from an unseeded Random
        // (GameSetupService), the simulated opponent casts creatures out of that hand, and those
        // board swings dwarf the 1 life a Rod ping is worth. The engine's own seed does not cover
        // this — it fixes the search, not the state being searched.
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, inertLibrary());
        harness.setLibrary(player2, inertLibrary());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> abilityActions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(action -> (action instanceof SimulationAction.ActivateAbility aa
                        && aa.permanentId().equals(rod.getId()))
                        || action instanceof SimulationAction.PassPriority)
                .toList();

        SimulationAction action = engine.search(gd, player1.getId(), 40, abilityActions);

        assertThat(action).isInstanceOf(SimulationAction.ActivateAbility.class);
        assertThat(((SimulationAction.ActivateAbility) action).targetId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Ability MCTS uses Rod of Ruin to kill a creature when the damage is lethal")
    void abilityMctsPrefersLethalCreatureTarget() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfRuin());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player1, List.of());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> abilityActions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(action -> (action instanceof SimulationAction.ActivateAbility aa
                        && aa.permanentId().equals(rod.getId()))
                        || action instanceof SimulationAction.PassPriority)
                .toList();

        SimulationAction action = engine.search(gd, player1.getId(), 40, abilityActions);

        assertThat(action).isInstanceOf(SimulationAction.ActivateAbility.class);
        assertThat(((SimulationAction.ActivateAbility) action).targetId())
                .isEqualTo(elves.getId());
    }

    @Test
    @DisplayName("Below a learnable budget, ability MCTS still returns the simulator's top-ranked target")
    void abilityMctsFallsBackOnTargetRankingAtTinyBudget() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfRuin());
        harness.addToBattlefield(player2, new TragedyFeaster());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player1, List.of());
        // Quiet the rollouts down to the one thing this test is about. The harness deals both
        // players a freshly shuffled library and opening hand, the simulated opponent casts
        // creatures out of that hand, and the resulting board swings dwarf the 1 life a Rod ping
        // is worth — measured at a 17% wrong-target rate, which pinning the libraries alone only
        // brings down to 4%. With the opponent's hand pinned too it came out on the top-ranked
        // target 120 times out of 120.
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, inertLibrary());
        harness.setLibrary(player2, inertLibrary());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> abilityActions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(action -> (action instanceof SimulationAction.ActivateAbility aa
                        && aa.permanentId().equals(rod.getId()))
                        || action instanceof SimulationAction.PassPriority)
                .toList();

        // Six iterations over three root actions is three expansions plus three selections —
        // far too few for the reward averages to carry any signal. The policy prior decides,
        // and it ranks the opponent's face over a warded 4/6 that 1 damage cannot kill.
        SimulationAction action = engine.search(gd, player1.getId(), 6, abilityActions);

        assertThat(action).isInstanceOf(SimulationAction.ActivateAbility.class);
        assertThat(((SimulationAction.ActivateAbility) action).targetId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("MCTS prefers casting removal over passing when it clears a blocker for an attack")
    void mctsPrefersCastingRemovalOverPassingWhenItClearsBlocker() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, inertLibrary());
        harness.setLibrary(player2, inertLibrary());
        engine = new MCTSEngine(simulator, 42L, 100);
        // Scenario: AI has a 3/3 attacker, opponent has a 3/3 blocker.
        // AI has removal (Eviscerate, {3}{B} sorcery, destroy target creature) but only black mana
        // (so Grizzly Bears is NOT castable — no green mana).
        // The MCTS tree has 2 options: BeginCast(removal) vs PassPriority.
        // With multi-turn lookahead, the rollout spans through combat:
        //   - Cast removal → blocker dies → 3/3 attacks unblocked → 3 damage to opponent
        //   - Pass → combat → 3/3 attacks → blocked by 3/3 → both trade, 0 damage
        // MCTS should prefer casting removal (BeginCast) because it enables a profitable attack.
        Card removalSpell = new Eviscerate();
        Card uncastableCreature = new GrizzlyBears(); // can't cast, no green mana
        harness.setHand(player1, List.of(removalSpell, uncastableCreature));

        // AI attacker: Hill Giant (3/3), not summoning sick
        Permanent aiAttacker = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        aiAttacker.setSummoningSick(false);

        // Opponent blocker: Hill Giant (3/3)
        Permanent oppBlocker = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        oppBlocker.setSummoningSick(false);

        // Only black mana — enough for Eviscerate ({3}{B}) but not for Grizzly Bears ({1}{G})
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        // Verify that the removal spell is enumerated as a legal action
        List<SimulationAction> legalActions = simulator.getLegalActions(gd, player1.getId());
        assertThat(legalActions).as("Legal actions should include BeginCast for removal")
                .anyMatch(a -> a instanceof SimulationAction.BeginCast);

        SimulationAction action = engine.search(gd, player1.getId(), 5000);

        // MCTS should prefer casting removal to clear the blocker, not passing
        assertThat(action).isInstanceOf(SimulationAction.BeginCast.class);
        SimulationAction.BeginCast playCard = (SimulationAction.BeginCast) action;
        assertThat(playCard.handIndex()).isEqualTo(0); // Eviscerate at index 0
    }

    @Test
    @DisplayName("MCTS never proposes an illegal cast: a targeted spell's search finishes without a failure and chooses a legal target")
    void mctsNeverProposesAnIllegalCast() {
        engine = new MCTSEngine(simulator, 42L, 60);
        Permanent hexproof = harness.addToBattlefieldAndReturn(player2, new GladecoverScout());
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        blocker.setSummoningSick(false);
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        attacker.setSummoningSick(false);
        harness.setHand(player1, List.of(new Eviscerate()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction action = engine.search(gd, player1.getId(), 60);

        assertThat(engine.getLastSearchFailures()).isZero();
        assertThat(action).isInstanceOf(SimulationAction.BeginCast.class);
        assertThat(engine.lastBestLine()).isNotEmpty().allSatisfy(step -> assertThat(step)
                .isInstanceOfSatisfying(SimulationAction.AnswerCastStep.class, answer -> {
                    assertThat(answer.step()).isEqualTo(CastStep.TARGETS);
                    assertThat(answer.answer())
                            .isNotEqualTo(new InteractionAnswer.PermanentChosen(hexproof.getId()));
                }));
        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(), action);
        for (SimulationAction step : engine.lastBestLine()) {
            harness.getGameService().handleInteractionAnswer(copy, player1,
                    ((SimulationAction.AnswerCastStep) step).answer());
        }
        assertThat(copy.stack).hasSize(1);
    }

    @Test
    @DisplayName("MCTS prefers stronger creature when both are castable")
    void mctsPrefsStrongerCreatureWhenBothCastable() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, inertLibrary());
        harness.setLibrary(player2, inertLibrary());
        engine = new MCTSEngine(simulator, 42L, 100);
        // Both Serra Angel (4/4 flying vigilance) and Grizzly Bears (2/2) are castable.
        // Rollouts where Serra Angel is played deal 4 flying damage per turn;
        // rollouts where Bears is played deal only 2 (and can be blocked).
        // MCTS should clearly prefer Serra Angel.
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction action = engine.search(gd, player1.getId(), 5000);

        assertThat(action).isInstanceOf(SimulationAction.BeginCast.class);
        SimulationAction.BeginCast playCard = (SimulationAction.BeginCast) action;
        assertThat(playCard.handIndex()).as("Should prefer Serra Angel (index 0) over Grizzly Bears (index 1)")
                .isEqualTo(0);
    }

    @Test
    @DisplayName("MCTS selects removal over creature when opponent has a blocker (3-way decision)")
    void mctsSelectsRemovalOverCreatureWithBlocker() {
        // 3-way root decision: BeginCast(Eviscerate), BeginCast(Bears), PassPriority.
        // AI has no creatures on the battlefield; opponent has Hill Giant (3/3).
        // Mana (3B + 1G, 4 total) affords Eviscerate ({3}{B}) OR Bears ({1}{G}) this
        // turn, but not both — the choice must be exclusive, otherwise the two casts
        // transpose (either order ends with both spells cast) and the preferred order
        // is pure search noise.
        // - Cast Eviscerate → kill Hill Giant → Bears follows later → attacks unblocked
        // - Cast Bears → 3/3 stays, Bears at best trades with it next turn
        // - Pass → nothing happens
        // Eviscerate is the best plan; requires depth-2 evaluation to see it.
        // Uses a time-budgeted engine — this 3-way decision needs more iterations to converge reliably.
        MCTSEngine timedEngine = new MCTSEngine(simulator);

        harness.setHand(player1, List.of(new Eviscerate(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.GREEN, 1);

        Permanent oppBlocker = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        oppBlocker.setSummoningSick(false);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction action = timedEngine.search(gd, player1.getId(), 50000);

        assertThat(action).isInstanceOf(SimulationAction.BeginCast.class);
        SimulationAction.BeginCast playCard = (SimulationAction.BeginCast) action;
        assertThat(playCard.handIndex()).as("Should prefer Eviscerate (index 0) over Bears (index 1)")
                .isEqualTo(0);
    }

    @Test
    @DisplayName("Identical consecutive searches warm-start from the cached tree")
    void identicalSearchesReuseTree() {
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        engine.search(gd, player1.getId(), 10);
        assertThat(engine.getCacheMisses()).isEqualTo(1);
        assertThat(engine.getCacheHits()).isZero();

        // Second call at the same decision point: should hit the cache.
        engine.search(gd, player1.getId(), 10);
        assertThat(engine.getCacheHits()).isEqualTo(1);
        assertThat(engine.getCacheMisses()).isEqualTo(1);
    }

    @Test
    @DisplayName("Warm-started tree accumulates visits across calls")
    void warmStartedTreeAccumulatesVisits() {
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        // First search: fresh tree, 10 iterations.
        engine.search(gd, player1.getId(), 10);
        int visitsAfterFirst = engine.getCachedRootChildVisitSum();
        assertThat(visitsAfterFirst).isPositive();

        // Second search at the same decision point: should build on top of the first,
        // so the cached root's total visits strictly grow beyond what a single 10-iter
        // run would produce.
        engine.search(gd, player1.getId(), 10);
        int visitsAfterSecond = engine.getCachedRootChildVisitSum();

        assertThat(visitsAfterSecond)
                .as("Warm-started tree should accumulate visits from both calls")
                .isGreaterThan(visitsAfterFirst);
    }

    @Test
    @DisplayName("Changing legal actions invalidates the cache")
    void changingLegalActionsInvalidatesCache() {
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        engine.search(gd, player1.getId(), 10);
        assertThat(engine.getCacheMisses()).isEqualTo(1);

        // Drop the white mana: Serra Angel (5W) is no longer castable, so the
        // legal-action set shrinks from {BeginCast(Serra), BeginCast(Bears), Pass}
        // to {BeginCast(Bears), Pass}. The signature must no longer match.
        gd.playerManaPools.get(player1.getId()).clear();
        harness.addMana(player1, ManaColor.GREEN, 2);

        engine.search(gd, player1.getId(), 10);
        assertThat(engine.getCacheMisses())
                .as("Second call with different legal actions should miss the cache")
                .isEqualTo(2);
        assertThat(engine.getCacheHits()).isZero();
    }

    @Test
    @DisplayName("clearCache forces a fresh search even at the same decision point")
    void clearCacheForcesFreshTree() {
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        engine.search(gd, player1.getId(), 10);
        engine.clearCache();

        engine.search(gd, player1.getId(), 10);
        assertThat(engine.getCacheHits())
                .as("Clearing the cache should prevent the second search from reusing the tree")
                .isZero();
        assertThat(engine.getCacheMisses()).isEqualTo(2);
    }

    @Test
    @DisplayName("Early stopping does not fire before the tree has minimum root visits")
    void earlyStopRespectsMinimumRootVisits() {
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        // 10 iterations < the 100-visit minimum: the convergence check must never fire,
        // so all 10 budgeted iterations run.
        engine.search(gd, player1.getId(), 10);

        assertThat(engine.isLastSearchEarlyStopped()).isFalse();
        assertThat(engine.getLastSearchIterations()).isEqualTo(10);
    }

    @Test
    @DisplayName("Warm-started converged tree early-stops a repeat search without changing the action")
    void earlyStopOnConvergedWarmTree() {
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        // Build a converged tree: 400 iterations concentrate visits on the best child.
        MCTSEngine bigBudgetEngine = new MCTSEngine(simulator, 42L, 400);
        SimulationAction firstAction = bigBudgetEngine.search(gd, player1.getId(), 400);

        // Repeat search with a small budget: the warm tree's visit lead exceeds the
        // 30 remaining iterations, so the search must stop early and return the same action.
        SimulationAction repeatAction = bigBudgetEngine.search(gd, player1.getId(), 31);

        assertThat(bigBudgetEngine.getCacheHits()).isEqualTo(1);
        assertThat(bigBudgetEngine.isLastSearchEarlyStopped()).isTrue();
        assertThat(bigBudgetEngine.getLastSearchIterations()).isLessThan(31);
        assertThat(repeatAction).isEqualTo(firstAction);
    }

    @Test
    @DisplayName("Parallel time-budgeted search returns a valid action and runs iterations on all workers")
    void parallelSearchReturnsValidAction() {
        harness.setHand(player1, List.of(new SerraAngel(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        MCTSEngine parallelEngine = new MCTSEngine(simulator);
        parallelEngine.setTimeBudgetMs(1500);
        parallelEngine.setParallelism(4);

        SimulationAction action = parallelEngine.search(gd, player1.getId(), 50000);

        assertThat(action).isInstanceOf(SimulationAction.BeginCast.class);
        assertThat(parallelEngine.getLastSearchIterations()).isPositive();
        // The shared tree must stay consistent: every completed iteration is one root visit
        assertThat(parallelEngine.getCachedRootChildVisitSum())
                .isLessThanOrEqualTo(parallelEngine.getLastSearchIterations());
    }

    @Test
    @DisplayName("Multi-turn lookahead completes within time budget with deeper rollouts")
    void multiTurnLookaheadCompletesInTime() {
        // Use a non-seeded engine here because this test validates the time budget
        MCTSEngine timedEngine = new MCTSEngine(simulator);

        // Verify that the deeper rollouts (spanning through combat) still complete on time
        Card removalSpell = new Eviscerate();
        Card creatureSpell = new GrizzlyBears();
        harness.setHand(player1, List.of(removalSpell, creatureSpell));

        Permanent aiAttacker = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        aiAttacker.setSummoningSick(false);
        harness.addToBattlefield(player2, new HillGiant());

        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        long start = System.currentTimeMillis();
        SimulationAction action = timedEngine.search(gd, player1.getId(), 50000);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(action).isNotNull();
        // With the 1200ms time budget + overhead, should complete well under 5 seconds
        assertThat(elapsed).isLessThan(5000);
    }
}
