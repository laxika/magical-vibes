package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.m.MarchOfBurgeoningLife;
import com.github.laxika.magicalvibes.cards.v.VectisGloves;
import com.github.laxika.magicalvibes.cards.d.DiamondLion;
import com.github.laxika.magicalvibes.cards.h.HuntingWilds;
import com.github.laxika.magicalvibes.cards.w.WaxmaneBaku;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.h.HeirloomEpic;
import com.github.laxika.magicalvibes.cards.p.PelakkaPredation;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.a.AbandonHope;
import com.github.laxika.magicalvibes.cards.f.FeedTheCycle;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.b.BurnAtTheStake;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.cards.e.ExtractAConfession;
import com.github.laxika.magicalvibes.cards.m.MarchOfSwirlingMist;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.ArabaMothrider;
import com.github.laxika.magicalvibes.cards.a.ArmoredAscension;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.b.BloodthroneVampire;
import com.github.laxika.magicalvibes.cards.b.BoneSplinters;
import com.github.laxika.magicalvibes.cards.c.CabalTherapy;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.c.ChandraBoldPyromancer;
import com.github.laxika.magicalvibes.cards.d.Dreamcatcher;
import com.github.laxika.magicalvibes.cards.e.EkunduCyclops;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.e.EntrancingMelody;
import com.github.laxika.magicalvibes.cards.e.Eviscerate;
import com.github.laxika.magicalvibes.cards.g.GladecoverScout;
import com.github.laxika.magicalvibes.cards.f.FitOfRage;
import com.github.laxika.magicalvibes.cards.f.FlayingTendrils;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GriffinCanyon;
import com.github.laxika.magicalvibes.cards.g.GriffinSentinel;
import com.github.laxika.magicalvibes.cards.b.BloodArtist;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.Terror;
import com.github.laxika.magicalvibes.cards.r.RipSpawnHunter;
import com.github.laxika.magicalvibes.cards.a.AoTheDawnSky;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.t.TymaretTheMurderKing;
import com.github.laxika.magicalvibes.cards.l.LivingInferno;
import com.github.laxika.magicalvibes.cards.n.NantukoHusk;
import com.github.laxika.magicalvibes.cards.n.NovaPentacle;
import com.github.laxika.magicalvibes.cards.o.OpenTheWay;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.SmiteTheMonstrous;
import com.github.laxika.magicalvibes.cards.s.SpiritualVisit;
import com.github.laxika.magicalvibes.cards.s.SurvivorsMedKit;
import com.github.laxika.magicalvibes.cards.t.TragedyFeaster;
import com.github.laxika.magicalvibes.cards.v.ViolentOutburst;
import com.github.laxika.magicalvibes.cards.w.WalkingSponge;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import com.github.laxika.magicalvibes.testutil.TestCards;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("scryfall")
class GameSimulatorTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;
    private GameSimulator simulator;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        simulator = HeadlessSimulationContext.getSimulator();
    }

    @Test
    @DisplayName("Legal actions in main phase include castable spells and pass")
    void legalActionsMainPhaseIncludesCastableSpells() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        // Should have at least one BeginCast and one PassPriority
        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.BeginCast);
        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PassPriority);
    }

    @Test
    @CardUsed({EkunduCyclops.class, GrizzlyBears.class})
    @DisplayName("A simulated attack the engine refuses is made with the creatures it requires besides")
    void refusedAttackIsMadeWithTheRequiredAttackers() {
        Permanent cyclops = harness.addToBattlefieldAndReturn(player1, new EkunduCyclops());
        cyclops.setSummoningSick(false);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setSummoningSick(false);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        simulator.applyAction(gd, player1.getId(), new SimulationAction.DeclareAttackers(List.of(1)));

        assertThat(cyclops.isAttacking()).isTrue();
        assertThat(bears.isAttacking()).isTrue();
    }

    @Test
    @CardUsed({PelakkaPredation.class, BonecrusherGiant.class})
    @DisplayName("Legal actions leave out cards only their land face or Adventure could be played of")
    void legalActionsExcludeCardsPlayableOnlyAsTheirOtherFace() {
        harness.setHand(player1, List.of(new PelakkaPredation(), new BonecrusherGiant()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .noneMatch(SimulationAction.BeginCast.class::isInstance);

        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .contains(new SimulationAction.BeginCast(0), new SimulationAction.BeginCast(1));
    }

    @Test
    @DisplayName("Legal actions include spells castable from the hand Sen Triplets lets the player cast from")
    void legalActionsIncludeSpellsFromSenControlledHand() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();
        gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer("Sen Triplets",
                null, player1.getId(), new com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect(),
                player2.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).contains(new SimulationAction.BeginCast(0, null, player2.getId(), null));
    }

    @Test
    @DisplayName("Legal actions list no spells from another player's hand without Sen Triplets' permission")
    void legalActionsExcludeOpponentHandWithoutPermission() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).noneMatch(SimulationAction.BeginCast.class::isInstance);
    }

    @Test
    @DisplayName("Own-hand and other-hand spells at the same index are distinct actions")
    void ownAndOtherHandSpellsAreDistinctActions() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();
        gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer("Sen Triplets",
                null, player1.getId(), new com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect(),
                player2.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).contains(new SimulationAction.BeginCast(0, null, null, null),
                new SimulationAction.BeginCast(0, null, player2.getId(), null));
    }

    @Test
    @DisplayName("Applying a spell from another player's hand casts it from there under the caster's control")
    void applyingOtherHandSpellCastsItFromThatHand() {
        Card bears = new GrizzlyBears();
        Card ownCard = new SerraAngel();
        harness.setHand(player1, List.of(ownCard));
        harness.setHand(player2, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();
        gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer("Sen Triplets",
                null, player1.getId(), new com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect(),
                player2.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

        simulator.applyAction(gd, player1.getId(), new SimulationAction.BeginCast(0, null, player2.getId(), null));

        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(bears);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownCard);
        assertThat(gd.stack).anySatisfy(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(bears.getId());
            assertThat(entry.getControllerId()).isEqualTo(player1.getId());
            assertThat(entry.getOwnerId()).isEqualTo(player2.getId());
        });
    }

    @Test
    @DisplayName("A simulation taken while players choose numbers, pay or bid answers every question and ends")
    @CardUsed({com.github.laxika.magicalvibes.cards.g.GoblinGame.class,
            com.github.laxika.magicalvibes.cards.m.MindsAglow.class,
            com.github.laxika.magicalvibes.cards.p.PainsReward.class})
    void autoResolvesNumbersPaymentsAndBids() {
        for (Card spell : List.of(new com.github.laxika.magicalvibes.cards.g.GoblinGame(),
                new com.github.laxika.magicalvibes.cards.m.MindsAglow(),
                new com.github.laxika.magicalvibes.cards.p.PainsReward())) {
            harness.setHand(player1, List.of(spell));
            harness.addMana(player1, ManaColor.RED, 3);
            harness.addMana(player1, ManaColor.BLACK, 3);
            harness.addMana(player1, ManaColor.BLUE, 3);
            harness.addMana(player2, ManaColor.RED, 1);
            harness.castAndResolveSorcery(player1, 0, 0);
            harness.handleXValueChosen(player1, 2);

            GameData copy = simulator.copyOf(gd);
            simulator.applyAction(copy, player1.getId(), new SimulationAction.PassPriority());

            assertThat(copy.pendingEffectResolutionEntry).as(spell.getName()).isNull();
            assertThat(copy.stack).as(spell.getName()).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).as(spell.getName()).isTrue();
            harness.handleXValueChosen(player2, 1);
        }
    }

    @Test
    @DisplayName("A simulation taken while each player chooses discards answers the rest and discards everything together")
    @com.github.laxika.magicalvibes.testutil.CardUsed({com.github.laxika.magicalvibes.cards.d.DeliriumSkeins.class,
            com.github.laxika.magicalvibes.cards.l.LibraryOfLeng.class})
    void autoResolvesAnEachPlayerDiscardFromTheMiddle() {
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.l.LibraryOfLeng());
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.d.DeliriumSkeins(),
                new Plains(), new Plains(), new Plains(), new Plains()));
        harness.setHand(player2, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleCardChosen(player1, 0);

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(), new SimulationAction.ChooseCard(1));

        assertThat(copy.interaction.isAwaitingInput()).isFalse();
        assertThat(copy.pendingEffectResolutionEntry).isNull();
        assertThat(copy.playerHands.get(player1.getId())).hasSize(1);
        assertThat(copy.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).remainingCount())
                .isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Auto-resolving a library reveal honors a zero maximum")
    void autoResolvesLibraryRevealWithZeroMaximum() {
        Card eligible = new GrizzlyBears();
        harness.setLibrary(player2, List.of(eligible));
        gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                player2.getId(), List.of(eligible), List.of(eligible.getId()), 0, 0, "Choose up to zero cards."));

        simulator.applyAction(gd, player1.getId(), new SimulationAction.PassPriority());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).contains(eligible);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard() == eligible);
    }

    /**
     * A rollout of a game where one player controls another: the controlled player's decisions are sent by their
     * controller, since the engine refuses the controlled player's own (CR 724.5).
     */
    @Nested
    @DisplayName("While one player controls another")
    class WhileOnePlayerControlsAnother {

        @BeforeEach
        void player2ControlsPlayer1() {
            harness.forceActivePlayer(player1);
            gd.controlPlayer("Mindslaver", null, player2.getId(), player1.getId(),
                    com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);
        }

        @Test
        @DisplayName("Applying the controlled player's spell cast casts it for that player")
        void appliesControlledPlayersCast() {
            Card bears = new GrizzlyBears();
            harness.setHand(player1, List.of(bears));
            harness.addMana(player1, ManaColor.GREEN, 2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            gd.stack.clear();

            simulator.applyAction(gd, player1.getId(), new SimulationAction.BeginCast(0));

            assertThat(gd.stack).anySatisfy(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(bears.getId());
                assertThat(entry.getControllerId()).isEqualTo(player1.getId());
            });
        }

        @Test
        @DisplayName("Applying the controlled player's ability uses that player's permanents and mana")
        void appliesControlledPlayersAbility() {
            Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfRuin());
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player1, new Forest());
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            gd.stack.clear();

            simulator.applyAction(gd, player1.getId(),
                    new SimulationAction.ActivateAbility(rod.getId(), 0, null, player2.getId()));

            assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isTapped).hasSize(4);
            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getControllerId()).isEqualTo(player1.getId());
                assertThat(entry.getTargetId()).isEqualTo(player2.getId());
            });
        }

        @Test
        @DisplayName("Auto-resolving answers the controlled player's prompt through its controller")
        void autoResolvesControlledPlayersPrompt() {
            Card eligible = new GrizzlyBears();
            harness.setLibrary(player1, List.of(eligible));
            gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                    player1.getId(), List.of(eligible), List.of(eligible.getId()), 0, 0, "Choose up to zero cards."));

            simulator.applyAction(gd, player2.getId(), new SimulationAction.PassPriority());

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.playerDecks.get(player1.getId())).contains(eligible);
        }

        @Test
        @DisplayName("Auto-resolving passes the controlled player's priority through its controller")
        void autoResolvesControlledPlayersPass() {
            harness.forceStep(TurnStep.UPKEEP);
            harness.clearPriorityPassed();
            gd.stack.clear();
            assertThat(gd.currentPriorityPlayerId()).isEqualTo(player1.getId());

            simulator.applyAction(gd, player2.getId(), new SimulationAction.ChooseCard(0));

            assertThat(gd.currentPriorityPlayerId()).isEqualTo(player2.getId());
        }
    }

    @Test
    @DisplayName("Legal actions exclude requiresCreatureMana card when only land mana available")
    void legalActionsExcludeCreatureManaCardWithLandMana() {
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        // Only pass — Myr Superion not castable without creature mana
        assertThat(actions).noneMatch(a -> a instanceof SimulationAction.BeginCast);
        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PassPriority);
    }

    @Test
    @DisplayName("Legal actions include requiresCreatureMana card when creature mana dorks available")
    void legalActionsIncludeCreatureManaCardWithCreatureMana() {
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        // Add two Llanowar Elves as creature mana sources
        com.github.laxika.magicalvibes.model.Permanent elf1 =
                new com.github.laxika.magicalvibes.model.Permanent(
                        new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf1.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(elf1);

        com.github.laxika.magicalvibes.model.Permanent elf2 =
                new com.github.laxika.magicalvibes.model.Permanent(
                        new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf2.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(elf2);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        // Should include BeginCast for Myr Superion
        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.BeginCast);
    }

    @Test
    @DisplayName("Legal actions in main phase with empty hand only has pass")
    void legalActionsMainPhaseEmptyHandOnlyPass() {
        harness.setHand(player1, List.of());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).hasSize(1);
        assertThat(actions.getFirst()).isInstanceOf(SimulationAction.PassPriority.class);
    }

    @Test
    @DisplayName("Entrancing Melody's X step offers only the X its target's mana value needs")
    void manaValueEqualsXSpellOffersTheTargetsManaValueAsX() {
        harness.setHand(player1, List.of(new EntrancingMelody()));
        harness.addMana(player1, ManaColor.BLUE, 8); // {X}{U}{U} leaves maxX = 6
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        // 6 mana value 5/5 for {4}{R}{R}: announcing X = toughness would make the cast illegal
        harness.addToBattlefield(player2, new ShivanDragon());

        GameData copy = beginCastOnCopy(0);

        assertThat(xValuesOffered(copy)).containsExactly(6);
    }

    @Test
    @DisplayName("Open the Way's X step offers only values up to the number of players")
    void openTheWayXStepIsCappedByPlayerCount() {
        OpenTheWay openTheWay = new OpenTheWay();
        harness.setHand(player1, List.of(openTheWay));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        GameData copy = beginCastOnCopy(0);
        PendingInteraction.XValueChoice xStep = copy.interaction.activeInteraction(PendingInteraction.XValueChoice.class);

        assertThat(xValuesOffered(copy)).isNotEmpty()
                .allSatisfy(x -> assertThat(x).isBetween(xStep.minValue(), xStep.maxValue()))
                .allSatisfy(x -> assertThat(x).isLessThanOrEqualTo(2))
                .contains(2);

        answer(copy, new SimulationAction.AnswerCastStep(CastStep.X, new InteractionAnswer.NumberChosen(2)));

        assertThat(copy.stack).hasSize(1);
        assertThat(copy.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("X-discard spell's X step is capped by the cards available to discard, and the discard is paid")
    void xDiscardSpellXStepIsCappedByAvailableDiscardCards() {
        AbandonHope abandonHope = new AbandonHope();
        GrizzlyBears discard = new GrizzlyBears();
        harness.setHand(player1, List.of(abandonHope, discard));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        GameData copy = beginCastOnCopy(0);
        assertThat(xValuesOffered(copy)).containsExactly(1);

        answer(copy, new SimulationAction.AnswerCastStep(CastStep.X, new InteractionAnswer.NumberChosen(1)));
        assertThat(targetsOffered(copy)).first().isEqualTo(player2.getId());
        answer(copy, new SimulationAction.AnswerCastStep(CastStep.TARGETS,
                new InteractionAnswer.PermanentChosen(player2.getId())));

        assertThat(copy.playerHands.get(player1.getId())).isEmpty();
        assertThat(copy.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(copy.stack).hasSize(1);
        assertThat(copy.stack.getFirst().getXValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("Beginning a fixed multi-card discard spell pays its discards by policy and casts it")
    void beginningFixedMultiCardDiscardSpellPaysItsDiscards() {
        CatharticReunion reunion = new CatharticReunion();
        GrizzlyBears firstDiscard = new GrizzlyBears();
        GrizzlyBears secondDiscard = new GrizzlyBears();
        GrizzlyBears remainingCard = new GrizzlyBears();
        harness.setHand(player1, List.of(reunion, firstDiscard, secondDiscard, remainingCard));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        GameData copy = beginCastOnCopy(0);

        assertThat(copy.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactly(remainingCard.getId());
        assertThat(copy.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(firstDiscard.getId(), secondDiscard.getId());
        assertThat(copy.stack).hasSize(1);
    }

    @Test
    @DisplayName("A removal spell's target step offers only legal targets, never a hexproof creature")
    void targetStepOffersOnlyLegalTargets() {
        Permanent hexproof = harness.addToBattlefieldAndReturn(player2, new GladecoverScout());
        Permanent ordinary = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Eviscerate()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        setUpMainPhase(player1);

        GameData copy = beginCastOnCopy(0);
        PendingInteraction.PermanentChoice targets =
                copy.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        List<SimulationAction> actions = simulator.getLegalActions(copy, player1.getId());

        assertThat(actions).isNotEmpty().allSatisfy(action -> assertThat(action)
                .isInstanceOfSatisfying(SimulationAction.AnswerCastStep.class,
                        answer -> assertThat(answer.step()).isEqualTo(CastStep.TARGETS)));
        assertThat(targetsOffered(copy))
                .contains(ordinary.getId())
                .doesNotContain(hexproof.getId())
                .allSatisfy(id -> assertThat(targets.validIds()).contains(id));
    }

    @Test
    @DisplayName("Every answer the simulator offers at a cast's steps is accepted by the engine")
    void everyOfferedCastStepAnswerIsAccepted() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent hexproof = harness.addToBattlefieldAndReturn(player2, new GladecoverScout());
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.b.Blaze()));
        harness.addMana(player1, ManaColor.RED, 5);
        setUpMainPhase(player1);

        GameData atX = beginCastOnCopy(0);
        List<SimulationAction> xAnswers = simulator.getLegalActions(atX, player1.getId());
        assertThat(xAnswers).isNotEmpty();
        for (SimulationAction xAnswer : xAnswers) {
            GameData atTargets = simulator.copyOf(atX);
            acceptedByEngine(atTargets, xAnswer);
            List<SimulationAction> targetAnswers = simulator.getLegalActions(atTargets, player1.getId());
            assertThat(targetAnswers).isNotEmpty().allMatch(SimulationAction.AnswerCastStep.class::isInstance)
                    .noneMatch(answer -> ((SimulationAction.AnswerCastStep) answer).answer()
                            .equals(new InteractionAnswer.PermanentChosen(hexproof.getId())));
            for (SimulationAction targetAnswer : targetAnswers) {
                GameData cast = simulator.copyOf(atTargets);
                acceptedByEngine(cast, targetAnswer);
                assertThat(cast.stack).hasSize(1);
            }
        }
    }

    @Test
    @DisplayName("A spell whose target's mana value must be less than X offers only an X above a target's mana value")
    void manaValueLessThanXSpellOffersXAboveTargetManaValue() {
        harness.setHand(player1, List.of(new MarchOfBurgeoningLife()));
        harness.addMana(player1, ManaColor.GREEN, 5); // {X}{G} leaves maxX = 4
        harness.addToBattlefield(player2, new HillGiant()); // MV=4, out of reach
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // MV=2
        setUpMainPhase(player1);

        GameData copy = beginCastOnCopy(0);

        assertThat(xValuesOffered(copy)).containsExactly(3);
        acceptedByEngine(copy, simulator.getLegalActions(copy, player1.getId()).getFirst());
        assertThat(targetsOffered(copy)).containsExactly(target.getId());
    }

    @Test
    @DisplayName("Entrancing Melody whose X can't reach any target's mana value offers no X, and its begun cast is given back")
    void manaValueEqualsXSpellWithNoReachableTargetIsGivenBack() {
        Card melody = new EntrancingMelody();
        harness.setHand(player1, List.of(melody));
        harness.addMana(player1, ManaColor.BLUE, 3); // {X}{U}{U} leaves maxX = 1
        harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // MV=2, out of reach
        setUpMainPhase(player1);

        GameData copy = beginCastOnCopy(0);

        assertThat(xValuesOffered(copy)).isEmpty();
        assertThat(copy.stack).isEmpty();
        assertThat(copy.playerHands.get(player1.getId())).extracting(Card::getId).containsExactly(melody.getId());
    }

    @Test
    @DisplayName("A sorcery begun with an empty pool taps its caster's lands at the payment step and reaches the stack")
    void paymentStepTapsLandsForTheMctsPlayersCast() {
        harness.setHand(player1, List.of(new Eviscerate()));
        harness.addToBattlefield(player2, new GrizzlyBears());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.s.Swamp());
        }
        setUpMainPhase(player1);

        GameData copy = beginCastOnCopy(0);
        answer(copy, targetActions(copy).getFirst());

        assertThat(copy.stack).hasSize(1);
        assertThat(copy.stack.getFirst().getCard().getName()).isEqualTo("Eviscerate");
        assertThat(copy.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Swamp"))
                .allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A cascade hit taxed by Thalia is paid in simulation: its caster taps a land at the payment step")
    void resolutionCastIsPaidInSimulation() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of());
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        com.github.laxika.magicalvibes.cards.d.Divination hit = new com.github.laxika.magicalvibes.cards.d.Divination();
        harness.setLibrary(player1, List.of(hit));
        harness.castFromHand(player1, new com.github.laxika.magicalvibes.cards.b.BloodbraidElf(), "{2}{R}{G}");
        harness.passBothPriorities();
        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        gd.status = com.github.laxika.magicalvibes.model.GameStatus.RUNNING;
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOfSatisfying(com.github.laxika.magicalvibes.model.ChoiceContext.CastStepChoice.class,
                        step -> assertThat(step.step()).isEqualTo(CastStep.PAYMENT));

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player2.getId(), new SimulationAction.PassPriority());

        assertThat(copy.stack).anyMatch(entry -> entry.getCard().getId().equals(hit.getId()));
        assertThat(copy.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Mountain"))
                .allMatch(Permanent::isTapped);
    }

    /** Begins casting the hand card at {@code handIndex} on a copy, stopped at the first step the search decides. */
    private GameData beginCastOnCopy(int handIndex) {
        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(), new SimulationAction.BeginCast(handIndex));
        return copy;
    }

    private void answer(GameData copy, SimulationAction action) {
        simulator.applyAction(copy, player1.getId(), action);
    }

    /** Applies {@code action} straight through the engine, failing when the engine refuses it. */
    private void acceptedByEngine(GameData copy, SimulationAction action) {
        SimulationAction.AnswerCastStep answer = (SimulationAction.AnswerCastStep) action;
        harness.getGameService().handleInteractionAnswer(copy, player1, answer.answer());
    }

    private List<SimulationAction.AnswerCastStep> stepActions(GameData copy) {
        return simulator.getLegalActions(copy, player1.getId()).stream()
                .filter(SimulationAction.AnswerCastStep.class::isInstance)
                .map(SimulationAction.AnswerCastStep.class::cast)
                .toList();
    }

    private List<Integer> xValuesOffered(GameData copy) {
        return stepActions(copy).stream()
                .filter(answer -> answer.step() == CastStep.X)
                .map(answer -> ((InteractionAnswer.NumberChosen) answer.answer()).value())
                .toList();
    }

    private List<SimulationAction.AnswerCastStep> targetActions(GameData copy) {
        return stepActions(copy).stream().filter(answer -> answer.step() == CastStep.TARGETS).toList();
    }

    private List<UUID> targetsOffered(GameData copy) {
        return targetActions(copy).stream()
                .map(answer -> ((InteractionAnswer.PermanentChosen) answer.answer()).permanentId())
                .toList();
    }

    /** The targets offered once the cast of the hand card at {@code handIndex} has had its X answered with its largest value. */
    private List<UUID> targetsOfferedFor(int handIndex) {
        GameData copy = beginCastOnCopy(handIndex);
        List<SimulationAction.AnswerCastStep> xAnswers = stepActions(copy).stream()
                .filter(answer -> answer.step() == CastStep.X).toList();
        if (!xAnswers.isEmpty()) {
            answer(copy, xAnswers.getFirst());
        }
        return targetsOffered(copy);
    }

    @Test
    @DisplayName("Rod of Ruin enumerates creature and opponent targets as distinct ability actions")
    void rodOfRuinEnumeratesCreatureAndOpponentTargets() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfRuin());
        Permanent feaster = harness.addToBattlefieldAndReturn(player2, new TragedyFeaster());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction.ActivateAbility> actions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(SimulationAction.ActivateAbility.class::isInstance)
                .map(SimulationAction.ActivateAbility.class::cast)
                .filter(action -> action.permanentId().equals(rod.getId()))
                .toList();

        assertThat(actions).extracting(SimulationAction.ActivateAbility::targetId)
                .contains(feaster.getId(), player2.getId());
    }

    @Test
    @DisplayName("\"Choose one that hasn't been chosen\" is enumerated once for each unused mode, with that mode's targets")
    void unusedModesAreEnumerated() {
        Permanent kit = harness.addToBattlefieldAndReturn(player1, new SurvivorsMedKit());
        kit.getChosenModeLabels().add("Stimpak — Draw a card.");
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .filteredOn(SimulationAction.ActivateAbility.class::isInstance)
                .map(SimulationAction.ActivateAbility.class::cast)
                .satisfiesExactlyInAnyOrder(
                        snackCakes -> assertThat(snackCakes).isEqualTo(
                                new SimulationAction.ActivateAbility(kit.getId(), 0, 1, null)),
                        radAway -> {
                            assertThat(radAway.mode()).isEqualTo(2);
                            assertThat(radAway.targetId()).isIn(player1.getId(), player2.getId());
                        });
    }

    @Test
    @DisplayName("Applying a modal ability's activation announces its mode")
    void appliesTheChosenMode() {
        Permanent kit = harness.addToBattlefieldAndReturn(player1, new SurvivorsMedKit());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        simulator.applyAction(gd, player1.getId(),
                new SimulationAction.ActivateAbility(kit.getId(), 0, 1, null));

        assertThat(kit.isTapped()).isTrue();
        assertThat(kit.getChosenModeLabels()).containsExactly("Fancy Lads Snack Cakes — Create a Food token.");
    }

    @Test
    @DisplayName("An ability whose target an opponent chooses is enumerated once, without a target")
    void opponentChosenTargetAbilityIsEnumeratedWithoutTarget() {
        Permanent pentacle = harness.addToBattlefieldAndReturn(player1, new NovaPentacle());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction.ActivateAbility> actions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(SimulationAction.ActivateAbility.class::isInstance)
                .map(SimulationAction.ActivateAbility.class::cast)
                .filter(action -> action.permanentId().equals(pentacle.getId()))
                .toList();

        assertThat(actions).containsExactly(new SimulationAction.ActivateAbility(pentacle.getId(), 0, null, null));
    }

    @Test
    @DisplayName("An ability whose target an opponent chooses is not enumerated when no target exists")
    void opponentChosenTargetAbilityNeedsALegalTarget() {
        Permanent pentacle = harness.addToBattlefieldAndReturn(player1, new NovaPentacle());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .noneMatch(action -> action instanceof SimulationAction.ActivateAbility activation
                        && activation.permanentId().equals(pentacle.getId()));
    }

    @Test
    @DisplayName("Amount-distribution abilities are not enumerated without assignments")
    void amountDistributionAbilityIsNotEnumerated() {
        Permanent inferno = harness.addToBattlefieldAndReturn(player1, new LivingInferno());
        inferno.setSummoningSick(false);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .noneMatch(action -> action instanceof SimulationAction.ActivateAbility activation
                        && activation.permanentId().equals(inferno.getId()));
    }

    @Test
    @DisplayName("Self-pump sacrifice outlet is enumerated only when other fodder exists")
    void selfPumpSacrificeOutletNeedsOtherFodder() {
        Permanent vampire = harness.addToBattlefieldAndReturn(player1, new BloodthroneVampire());
        vampire.setSummoningSick(false);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .noneMatch(action -> action instanceof SimulationAction.ActivateAbility activation
                        && activation.permanentId().equals(vampire.getId()));

        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .anyMatch(action -> action instanceof SimulationAction.ActivateAbility activation
                        && activation.permanentId().equals(vampire.getId()));
    }

    @Test
    @DisplayName("Player-damage ability prefers the opponent target")
    void playerDamageAbilityPrefersOpponentTarget() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player1, new ChandraBoldPyromancer());
        chandra.setCounterCount(CounterType.LOYALTY, 5);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction.ActivateAbility> actions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(SimulationAction.ActivateAbility.class::isInstance)
                .map(SimulationAction.ActivateAbility.class::cast)
                .filter(action -> action.permanentId().equals(chandra.getId()))
                .filter(action -> action.abilityIndex() == 0)
                .toList();

        assertThat(actions).extracting(SimulationAction.ActivateAbility::targetId)
                .containsExactly(player2.getId());
    }

    @Test
    @DisplayName("A permanent-target pump ability (Griffin Canyon) ranks the AI's own Griffin first")
    void permanentTargetPumpAbilityPrefersOwnTarget() {
        Permanent canyon = harness.addToBattlefieldAndReturn(player1, new GriffinCanyon());
        Permanent ownGriffin = harness.addToBattlefieldAndReturn(player1, new GriffinSentinel());
        harness.addToBattlefield(player2, new GriffinSentinel());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction.ActivateAbility> actions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(SimulationAction.ActivateAbility.class::isInstance)
                .map(SimulationAction.ActivateAbility.class::cast)
                .filter(action -> action.permanentId().equals(canyon.getId()))
                .filter(action -> action.targetId() != null)
                .toList();

        assertThat(actions).extracting(SimulationAction.ActivateAbility::targetId)
                .first().isEqualTo(ownGriffin.getId());
    }

    @Test
    @DisplayName("A modal ability whose every mode harms its target (Walking Sponge) ranks the opponent's creature first")
    void harmfulModalAbilityPrefersOpposingTarget() {
        Permanent sponge = harness.addToBattlefieldAndReturn(player1, new WalkingSponge());
        sponge.setSummoningSick(false);
        harness.addToBattlefield(player1, new SerraAngel());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction.ActivateAbility> actions = simulator.getLegalActions(
                        gd, player1.getId()).stream()
                .filter(SimulationAction.ActivateAbility.class::isInstance)
                .map(SimulationAction.ActivateAbility.class::cast)
                .filter(action -> action.permanentId().equals(sponge.getId()))
                .toList();

        assertThat(actions).extracting(SimulationAction.ActivateAbility::targetId)
                .first().isEqualTo(opposing.getId());
    }

    @Test
    @DisplayName("Applying a Rod of Ruin ability action uses its exact target")
    void applyRodOfRuinAbilityUsesExactTarget() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfRuin());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        simulator.applyAction(gd, player1.getId(),
                new SimulationAction.ActivateAbility(rod.getId(), 0, null, player2.getId()));

        assertThat(rod.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isTapped)
                .hasSize(4);
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Apply action does not affect original GameData")
    void applyActionDoesNotAffectOriginal() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        int origHandSize = gd.playerHands.get(player1.getId()).size();
        int origBattlefieldSize = gd.playerBattlefields.get(player1.getId()).size();

        // Apply action to a copy
        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(), new SimulationAction.BeginCast(0));

        // Original unchanged
        assertThat(gd.playerHands.get(player1.getId())).hasSize(origHandSize);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(origBattlefieldSize);
    }

    @Test
    @DisplayName("Terminal detection: game over when player at 0 life")
    void terminalDetectionZeroLife() {
        gd.playerLifeTotals.put(player2.getId(), 0);
        assertThat(simulator.isTerminal(gd)).isTrue();
    }

    @Test
    @DisplayName("Terminal detection: game not over at positive life")
    void terminalDetectionPositiveLife() {
        assertThat(simulator.isTerminal(gd)).isFalse();
    }

    @Test
    @DisplayName("Evaluate returns higher score when AI is winning")
    void evaluateHigherWhenAiWinning() {
        gd.playerLifeTotals.put(player1.getId(), 20);
        gd.playerLifeTotals.put(player2.getId(), 5);

        double score = simulator.evaluate(gd, player1.getId());
        assertThat(score).isGreaterThan(0.5);
    }

    @Test
    @DisplayName("Evaluate returns lower score when AI is losing")
    void evaluateLowerWhenAiLosing() {
        gd.playerLifeTotals.put(player1.getId(), 3);
        gd.playerLifeTotals.put(player2.getId(), 20);

        double score = simulator.evaluate(gd, player1.getId());
        assertThat(score).isLessThan(0.5);
    }

    // ===== "Any target" damage spells never aim at lands =====

    @Test
    @DisplayName("Fireball targets the opponent, not their lands, when they control no creatures")
    void fireballTargetsOpponentWhenNoCreatures() {
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.f.Fireball()));
        harness.addMana(player1, ManaColor.RED, 2); // {X}{R}, X=1
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.p.Plains());
        setUpMainPhase(player1);

        List<List<UUID>> sets = targetSetsOfferedFor(0);

        assertThat(sets).isNotEmpty();
        assertThat(sets).allSatisfy(set -> assertThat(set).containsExactly(player2.getId()));
    }

    @Test
    @DisplayName("Fireball ranks the opponent's creature first and never aims at lands")
    void fireballPrefersOpponentCreature() {
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.f.Fireball()));
        harness.addMana(player1, ManaColor.RED, 3);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent plains = harness.addToBattlefieldAndReturn(player2,
                new com.github.laxika.magicalvibes.cards.p.Plains());
        setUpMainPhase(player1);

        List<List<UUID>> sets = targetSetsOfferedFor(0);

        assertThat(sets).isNotEmpty();
        // The creature is the best-ranked candidate; the face may be offered too, lands never
        assertThat(sets.getFirst()).containsExactly(bears.getId());
        assertThat(sets).noneMatch(set -> set.contains(plains.getId()));
    }

    @Test
    @DisplayName("Any-target damage spell offers several target choices: top creatures and the opponent's face")
    void anyTargetSpellOffersSeveralTargetChoices() {
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.f.Fireball()));
        harness.addMana(player1, ManaColor.RED, 5);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // 2/2
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());   // 4/4
        setUpMainPhase(player1);

        List<List<UUID>> sets = targetSetsOfferedFor(0);

        // Several distinct choices, capped at MAX_TARGET_CANDIDATES (3)
        assertThat(sets).hasSizeGreaterThan(1).hasSizeLessThanOrEqualTo(3).doesNotHaveDuplicates();
        // Both creatures and the opponent's face are offered
        assertThat(sets.stream().flatMap(List::stream).distinct().toList())
                .containsExactlyInAnyOrder(angel.getId(), bears.getId(), player2.getId());
    }

    @Test
    @DisplayName("Untargeted spell is offered as exactly one cast, which reaches the stack without asking anything")
    void untargetedSpellIsOneCast() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).filteredOn(SimulationAction.BeginCast.class::isInstance).hasSize(1);
        GameData copy = beginCastOnCopy(0);
        assertThat(copy.stack).hasSize(1);
        assertThat(copy.interaction.activeInteraction()).isNull();
    }

    private void setUpMainPhase(Player activePlayer) {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(activePlayer);
        gd.stack.clear();
    }

    @Test
    @DisplayName("Beneficial aura targets own creature, not opponent's")
    void beneficialAuraTargetsOwnCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArmoredAscension()));
        harness.addMana(player1, ManaColor.WHITE, 5); // 4W
        setUpMainPhase(player1);

        List<UUID> targets = targetsOfferedFor(0);

        assertThat(targets).contains(ownCreature.getId()).doesNotContain(opponentCreature.getId());
    }

    @Test
    @DisplayName("Beneficial aura picks own creature with highest toughness")
    void beneficialAuraPicksHighestToughnessOwnCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears()); // 2/2
        Permanent serraAngel = harness.addToBattlefieldAndReturn(player1, new SerraAngel()); // 4/4
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArmoredAscension()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        setUpMainPhase(player1);

        assertThat(targetsOfferedFor(0)).first().isEqualTo(serraAngel.getId());
    }

    @Test
    @DisplayName("Beneficial aura with no creature of the AI's to enchant falls back to its only legal target")
    void beneficialAuraFallsBackToTheOnlyLegalTarget() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArmoredAscension()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        setUpMainPhase(player1);

        assertThat(targetsOfferedFor(0)).containsExactly(opponentCreature.getId());
    }

    @Test
    @DisplayName("Beneficial pump sorcery (Fit of Rage) targets own creature, not opponent's")
    void beneficialPumpSpellTargetsOwnCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent oppCreature = harness.addToBattlefieldAndReturn(player2, new SerraAngel());

        harness.setHand(player1, List.of(new FitOfRage()));
        harness.addMana(player1, ManaColor.RED, 2); // 1R
        setUpMainPhase(player1);

        List<UUID> targets = targetsOfferedFor(0);

        assertThat(targets).contains(ownCreature.getId()).doesNotContain(oppCreature.getId());
    }

    @Test
    @DisplayName("Pump offers opponent target when it enables size-gated removal (Smite the Monstrous)")
    void pumpOffersOpponentTargetWhenItEnablesSizeGatedRemoval() {
        Permanent oppCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // 2/2
        harness.addToBattlefield(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new FitOfRage(), new SmiteTheMonstrous()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 4);
        setUpMainPhase(player1);

        assertThat(targetsOfferedFor(0)).contains(oppCreature.getId());
    }

    @Test
    @DisplayName("Pump does not offer opponent target without a size-gated follow-up")
    void pumpDoesNotOfferOpponentWithoutSizeGatedFollowUp() {
        Permanent oppCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new FitOfRage()));
        harness.addMana(player1, ManaColor.RED, 2);
        setUpMainPhase(player1);

        assertThat(targetsOfferedFor(0)).containsExactly(ownCreature.getId());
        assertThat(targetsOfferedFor(0)).doesNotContain(oppCreature.getId());
    }

    @Test
    @DisplayName("Detrimental aura targets opponent's creature, not own")
    void detrimentalAuraTargetsOpponentCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new Pacifism()));
        harness.addMana(player1, ManaColor.WHITE, 2); // 1W
        setUpMainPhase(player1);

        List<UUID> targets = targetsOfferedFor(0);

        assertThat(targets).contains(opponentCreature.getId()).doesNotContain(ownCreature.getId());
    }

    @Test
    @DisplayName("Mana-ramp land aura enchants the AI's own land, never the opponent's")
    void manaRampLandAuraTargetsOwnLand() {
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.f.FertileGround()));
        harness.addMana(player1, ManaColor.GREEN, 2); // 1G
        setUpMainPhase(player1);

        List<UUID> targets = targetsOfferedFor(0);

        assertThat(targets).contains(ownLand.getId()).doesNotContain(opponentLand.getId());
    }

    /** The target sets offered once the cast of the hand card at {@code handIndex} has had its X answered. */
    private List<List<UUID>> targetSetsOfferedFor(int handIndex) {
        GameData copy = beginCastOnCopy(handIndex);
        List<SimulationAction.AnswerCastStep> xAnswers = stepActions(copy).stream()
                .filter(answer -> answer.step() == CastStep.X).toList();
        if (!xAnswers.isEmpty()) {
            answer(copy, xAnswers.getFirst());
        }
        return targetActions(copy).stream()
                .map(answer -> answer.answer() instanceof InteractionAnswer.PermanentsChosen chosen
                        ? chosen.permanentIds()
                        : List.of(((InteractionAnswer.PermanentChosen) answer.answer()).permanentId()))
                .toList();
    }

    // ===== Blocker declaration actions =====

    private static String canonicalAssignments(SimulationAction.DeclareBlockers db) {
        return db.blockerAssignments().stream()
                .map(pair -> pair[0] + "->" + pair[1])
                .sorted()
                .collect(java.util.stream.Collectors.joining(","));
    }

    private void setUpBlockerDeclaration(Player defender, Player attacker) {
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.forceActivePlayer(attacker);
        gd.interaction.beginInteraction(new PendingInteraction.BlockerDeclaration(defender.getId()));
    }

    @Nested
    @DisplayName("Blocker declaration legal actions")
    class BlockerDeclarationActions {

        @Test
        @DisplayName("An attacker that must be blocked if able (Gaea's Protector) gets no \"no block\" option")
        void mustBeBlockedAttackerHasNoEmptyBlockOption() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new SerraAngel());
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));
            Permanent protector = harness.addToBattlefieldAndReturn(player2,
                    new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            protector.setSummoningSick(false);
            protector.setAttacking(true);
            int protectorIndex = gd.playerBattlefields.get(player2.getId()).indexOf(protector);
            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction.DeclareBlockers> blockOptions =
                    simulator.getLegalActions(gd, player1.getId()).stream()
                            .filter(SimulationAction.DeclareBlockers.class::isInstance)
                            .map(SimulationAction.DeclareBlockers.class::cast)
                            .toList();

            assertThat(blockOptions).isNotEmpty();
            assertThat(blockOptions).allMatch(db -> db.blockerAssignments().stream()
                    .anyMatch(pair -> pair[1] == protectorIndex));
        }

        @Test
        @DisplayName("A menace attacker (Boggart Brute) gets no option blocking it with one creature")
        void menaceAttackerHasNoSingleBlockOption() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new SerraAngel());
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));
            Permanent brute = harness.addToBattlefieldAndReturn(player2,
                    new com.github.laxika.magicalvibes.cards.b.BoggartBrute());
            brute.setSummoningSick(false);
            brute.setAttacking(true);
            int bruteIndex = gd.playerBattlefields.get(player2.getId()).indexOf(brute);
            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction.DeclareBlockers> blockOptions =
                    simulator.getLegalActions(gd, player1.getId()).stream()
                            .filter(SimulationAction.DeclareBlockers.class::isInstance)
                            .map(SimulationAction.DeclareBlockers.class::cast)
                            .toList();

            assertThat(blockOptions).anyMatch(db -> db.blockerAssignments().isEmpty());
            assertThat(blockOptions).noneMatch(db -> db.blockerAssignments().stream()
                    .filter(pair -> pair[1] == bruteIndex).count() == 1);
        }

        @Test
        @DisplayName("Blocker actions always include no-block option")
        void blockerActionsAlwaysIncludeNoBlock() {
            // One blocker for player1, one attacker for player2
            harness.addToBattlefield(player1, new GrizzlyBears());
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

            Permanent attacker = harness.addToBattlefieldAndReturn(player2, new EliteVanguard());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);

            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

            assertThat(actions).anyMatch(a -> a instanceof SimulationAction.DeclareBlockers db
                    && db.blockerAssignments().isEmpty());
        }

        @Test
        @DisplayName("Blocker actions include best blocking from CombatSimulator")
        void blockerActionsIncludeBestBlocking() {
            // Two blockers for player1, one attacker for player2
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new SerraAngel());
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

            Permanent attacker = harness.addToBattlefieldAndReturn(player2, new EliteVanguard());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);

            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

            // Should have at least one non-empty DeclareBlockers (the best from CombatSimulator)
            assertThat(actions).anyMatch(a -> a instanceof SimulationAction.DeclareBlockers db
                    && !db.blockerAssignments().isEmpty());
        }

        @Test
        @DisplayName("Multiple blockers generate individual single-block options for biggest attacker")
        void multipleBlockersGenerateSingleBlockOptions() {
            // Two blockers for player1
            harness.addToBattlefield(player1, new GrizzlyBears());  // 2/2 — index 0
            harness.addToBattlefield(player1, new SerraAngel());    // 4/4 — index 1
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

            // Two attackers for player2: small (2/1) and big (4/4)
            Permanent smallAttacker = harness.addToBattlefieldAndReturn(player2, new EliteVanguard());
            smallAttacker.setSummoningSick(false);
            smallAttacker.setAttacking(true);

            Permanent bigAttacker = harness.addToBattlefieldAndReturn(player2, new BerserkersOfBloodRidge());
            bigAttacker.setSummoningSick(false);
            bigAttacker.setAttacking(true);

            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

            // Should have individual "block only the biggest attacker" options
            // BerserkersOfBloodRidge (4/4) is the biggest — at battlefield index 1
            // Each blocker should get an option to solo-block it
            long singleBlockActions = actions.stream()
                    .filter(a -> a instanceof SimulationAction.DeclareBlockers db
                            && db.blockerAssignments().size() == 1)
                    .count();

            // At least one single-block-on-biggest-attacker option should exist
            assertThat(singleBlockActions).isGreaterThanOrEqualTo(1);
        }

        @Test
        @DisplayName("No single-block options when no attackers")
        void noSingleBlockOptionsWhenNoAttackers() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new SerraAngel());
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

            // No attackers on opponent's side
            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

            // Only the no-block option should exist (no best-block either since no attackers)
            assertThat(actions).hasSize(1);
            assertThat(actions.getFirst()).isInstanceOf(SimulationAction.DeclareBlockers.class);
            assertThat(((SimulationAction.DeclareBlockers) actions.getFirst()).blockerAssignments()).isEmpty();
        }

        @Test
        @DisplayName("Tapped creatures are excluded from blocker options")
        void tappedCreaturesExcludedFromBlockerOptions() {
            // One untapped blocker and one tapped blocker
            Permanent untapped = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            untapped.setSummoningSick(false);

            Permanent tapped = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
            tapped.setSummoningSick(false);
            tapped.tap();

            Permanent attacker = harness.addToBattlefieldAndReturn(player2, new BerserkersOfBloodRidge());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);

            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

            // Single-block options should only reference the untapped blocker (index 0)
            // not the tapped one (index 1)
            List<SimulationAction.DeclareBlockers> singleBlocks = actions.stream()
                    .filter(a -> a instanceof SimulationAction.DeclareBlockers db
                            && db.blockerAssignments().size() == 1)
                    .map(a -> (SimulationAction.DeclareBlockers) a)
                    .toList();

            for (SimulationAction.DeclareBlockers db : singleBlocks) {
                int blockerIdx = db.blockerAssignments().getFirst()[0];
                // Tapped SerraAngel is at index 1 — should not appear
                assertThat(blockerIdx).isNotEqualTo(1);
            }
        }

        @Test
        @DisplayName("Double-block on the biggest attacker is offered when two blockers together kill it")
        void doubleBlockOfferedWhenPairKillsBiggestAttacker() {
            // Two 2/2 blockers — combined power 4 kills the 4/4 attacker
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new GrizzlyBears());
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

            Permanent bigAttacker = harness.addToBattlefieldAndReturn(player2, new BerserkersOfBloodRidge()); // 4/4
            bigAttacker.setSummoningSick(false);
            bigAttacker.setAttacking(true);

            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction.DeclareBlockers> blockOptions =
                    simulator.getLegalActions(gd, player1.getId()).stream()
                            .filter(SimulationAction.DeclareBlockers.class::isInstance)
                            .map(SimulationAction.DeclareBlockers.class::cast)
                            .toList();

            // A double-block ganging both blockers onto the attacker (index 0) is offered
            assertThat(blockOptions).anyMatch(db -> db.blockerAssignments().size() == 2
                    && db.blockerAssignments().stream().allMatch(pair -> pair[1] == 0));

            // No two offered options have identical assignments (content-based dedupe)
            List<String> canonical = blockOptions.stream()
                    .map(GameSimulatorTest::canonicalAssignments)
                    .toList();
            assertThat(canonical).doesNotHaveDuplicates();
        }

        @Test
        @DisplayName("Blocker actions have at least 3 options with multiple blockers and attackers")
        void blockerActionsHaveMultipleOptionsWithMultipleCreatures() {
            // Two blockers
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new SerraAngel());
            gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

            // Two attackers
            Permanent att1 = harness.addToBattlefieldAndReturn(player2, new EliteVanguard());
            att1.setSummoningSick(false);
            att1.setAttacking(true);

            Permanent att2 = harness.addToBattlefieldAndReturn(player2, new BerserkersOfBloodRidge());
            att2.setSummoningSick(false);
            att2.setAttacking(true);

            setUpBlockerDeclaration(player1, player2);

            List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

            // Should have at least: no-block, best-block, and single-block options
            assertThat(actions.size()).isGreaterThanOrEqualTo(3);
        }
    }

    @Nested
    @DisplayName("Attacker candidate enumeration")
    class AttackerCandidateEnumeration {

        @Test
        @DisplayName("No attack candidate includes a negative-power creature")
        void attackerCandidatesExcludeNegativePowerCreature() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.beginAttackerDeclarationInput();

            Permanent flyer = new Permanent(new AirElemental());
            flyer.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(flyer);

            // -1/2 creature: assigns no combat damage (CR 510.1a), so neither the
            // best-attack nor the all-in candidate may send it.
            Permanent weakBears = new Permanent(new GrizzlyBears());
            TestCards.mutableCard(weakBears).setPower(-1);
            weakBears.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(weakBears);

            List<SimulationAction.DeclareAttackers> declares =
                    simulator.getLegalActions(gd, player1.getId()).stream()
                            .filter(SimulationAction.DeclareAttackers.class::isInstance)
                            .map(SimulationAction.DeclareAttackers.class::cast)
                            .toList();

            assertThat(declares).isNotEmpty();
            // Index 1 is the negative-power creature — no candidate may include it
            assertThat(declares).allSatisfy(
                    da -> assertThat(da.attackerIndices()).doesNotContain(1));
            // The flyer is still offered as an attacker in at least one candidate
            assertThat(declares).anyMatch(da -> da.attackerIndices().contains(0));
        }
    }

    @Nested
    @DisplayName("Simulated opponent policy")
    class SimulatedOpponentPolicy {

        @Test
        @DisplayName("Simulated opponent plays a land and casts a spell during its own main phase")
        void opponentPlaysLandAndCastsSpellInOwnMainPhase() {
            // player1 is the MCTS player; player2 is the simulated opponent, whose turn it is
            harness.setHand(player1, List.of(new SerraAngel()));
            harness.setHand(player2, List.of(new Forest(), new GrizzlyBears()));
            harness.addMana(player2, ManaColor.GREEN, 2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.forceActivePlayer(player2);
            gd.stack.clear();

            int oppBattlefieldBefore = gd.playerBattlefields.get(player2.getId()).size();
            Card mctsCard = gd.playerHands.get(player1.getId()).getFirst();

            // First pass: opponent plays its land and puts the creature on the stack;
            // second pass lets the MCTS player pass priority so the spell resolves.
            simulator.applyAction(gd, player1.getId(), new SimulationAction.PassPriority());
            simulator.applyAction(gd, player1.getId(), new SimulationAction.PassPriority());

            assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(oppBattlefieldBefore + 2);
            assertThat(gd.playerHands.get(player2.getId())).isEmpty();
            // The MCTS player's hand is never touched by the opponent policy
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(mctsCard);
        }

        @Test
        @DisplayName("Simulated opponent taps its lands at the payment step to cast its creature")
        void opponentTapsLandsToCastItsCreature() {
            Card oppCreature = new GrizzlyBears();
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of(oppCreature));
            harness.addToBattlefield(player2, new Forest());
            harness.addToBattlefield(player2, new Forest());
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.forceActivePlayer(player2);
            gd.stack.clear();

            simulator.applyAction(gd, player1.getId(), new SimulationAction.PassPriority());

            assertThat(gd.playerHands.get(player2.getId())).doesNotContain(oppCreature);
            assertThat(gd.playerBattlefields.get(player2.getId()))
                    .filteredOn(permanent -> permanent.getCard().getName().equals("Forest"))
                    .allMatch(Permanent::isTapped);
        }

        @Test
        @DisplayName("Simulated opponent casts nothing outside its main phase")
        void opponentCastsNothingOutsideMainPhase() {
            Card oppCreature = new GrizzlyBears();
            harness.setHand(player2, List.of(oppCreature));
            harness.addMana(player2, ManaColor.GREEN, 2);
            harness.forceStep(TurnStep.UPKEEP);
            harness.forceActivePlayer(player2);
            gd.stack.clear();

            int oppBattlefieldBefore = gd.playerBattlefields.get(player2.getId()).size();

            simulator.applyAction(gd, player1.getId(), new SimulationAction.PassPriority());

            assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(oppBattlefieldBefore);
            assertThat(gd.playerHands.get(player2.getId())).containsExactly(oppCreature);
        }

        @Test
        @DisplayName("Simulated opponent casts nothing while a spell is on the stack")
        void opponentCastsNothingWithNonEmptyStack() {
            Card oppCreature = new GrizzlyBears();
            harness.setHand(player1, List.of(new SerraAngel()));
            harness.setHand(player2, List.of(oppCreature));
            harness.addMana(player1, ManaColor.WHITE, 5);
            harness.addMana(player2, ManaColor.GREEN, 2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.forceActivePlayer(player1);
            gd.stack.clear();

            // The MCTS player casts a spell; the opponent gets priority while it is on the stack
            simulator.applyAction(gd, player1.getId(), new SimulationAction.BeginCast(0));

            assertThat(gd.playerHands.get(player2.getId())).containsExactly(oppCreature);
        }
    }

    @Test
    @DisplayName("A copy taken while a state-based death question is open answers it on its own battlefield")
    void copyAnswersPendingStateBasedDeathQuestionIndependently() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent gravebane = harness.addToBattlefieldAndReturn(player2, new GravebaneZombie());
        UUID gravebaneCardId = gravebane.getCard().getId();
        harness.castFromHand(player1, new FlayingTendrils(), "{1}{B}{B}");
        harness.passBothPriorities();

        assertThat(gd.pendingDepartureBatch).isNotNull();
        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(gravebane.getId());

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player2.getId(),
                new SimulationAction.ChooseColor("Put it into its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(gravebane.getId()));
        assertThat(copy.findExiledCard(gravebaneCardId)).isNull();
        assertThat(copy.playerGraveyards.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(gravebaneCardId));

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(gravebane.getId());
        harness.assertOnBattlefield(player2, "Gravebane Zombie");

        harness.handleListChoice(player2, "Kalitas, Traitor of Ghet");

        assertThat(gd.pendingDepartureBatch).isNull();
        assertThat(gd.findExiledCard(gravebaneCardId)).isNotNull();
    }

    @Test
    @DisplayName("A copy taken while a resolution step waits on its departure question finishes it and the next step")
    void copyFinishesAPendingStepDepartureAndResumesTheNextStep() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        Permanent dreamcatcher = harness.addToBattlefieldAndReturn(player1, new Dreamcatcher());
        Permanent wheel = harness.addToBattlefieldAndReturn(player1, new WheelOfSunAndMoon());
        wheel.setAttachedTo(player1.getId());
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Card topCard = new ArabaMothrider();
        harness.setLibrary(player1, List.of(topCard));
        UUID dreamcatcherCardId = dreamcatcher.getCard().getId();
        harness.castFromHand(player1, new SpiritualVisit(), "{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.pendingDepartureBatch.isOwnedByResolutionStep()).isTrue();
        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(dreamcatcher.getId());

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(),
                new SimulationAction.ChooseColor("Put it on the bottom of its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.playerDecks.get(player1.getId())).extracting(Card::getId).containsExactly(dreamcatcherCardId);
        assertThat(copy.playerHands.get(player1.getId())).extracting(Card::getId).containsExactly(topCard.getId());

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(dreamcatcher.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(dreamcatcher);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.handleListChoice(player1, "Kalitas, Traitor of Ghet");

        assertThat(gd.pendingDepartureBatch).isNull();
        assertThat(gd.findExiledCard(dreamcatcherCardId)).isNotNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("A copy taken while an activation asks its sacrifice cost's death replacement completes the activation on its own")
    void copyCompletesAnActivationStoppedBeforeItsSacrificeCost() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent husk = harness.addToBattlefieldAndReturn(player1, new NantukoHusk());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        harness.addToBattlefield(player1, new GrizzlyBears());
        UUID zombieCardId = zombie.getCard().getId();
        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, zombie.getId());

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.stack).isEmpty();

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(),
                new SimulationAction.ChooseColor("Put it into its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombieCardId);
        assertThat(copy.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(husk.getId()));

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
        assertThat(gd.stack).isEmpty();

        harness.handleListChoice(player1, "Kalitas, Traitor of Ghet");

        assertThat(gd.pendingDepartureBatch).isNull();
        assertThat(gd.findExiledCard(zombieCardId)).isNotNull();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A copy taken while a cast asks its sacrifice cost's death replacement casts the spell on its own")
    void copyCastsASpellStoppedBeforeItsSacrificeCost() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card splinters = new BoneSplinters();
        harness.setHand(player1, List.of(splinters));
        harness.addMana(player1, ManaColor.BLACK, 1);
        UUID zombieCardId = zombie.getCard().getId();
        harness.castSorceryWithSacrifice(player1, 0, target.getId(), zombie.getId());

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.stack).isEmpty();

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(),
                new SimulationAction.ChooseColor("Put it into its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.pendingDeathReplacementChoiceReplay).isNull();
        assertThat(copy.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombieCardId);
        assertThat(copy.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(splinters.getId()));
        assertThat(copy.playerHands.get(player1.getId())).isEmpty();

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(splinters);
        assertThat(gd.stack).isEmpty();

        harness.handleListChoice(player1, "Kalitas, Traitor of Ghet");

        assertThat(gd.pendingDepartureBatch).isNull();
        assertThat(gd.findExiledCard(zombieCardId)).isNotNull();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A copy taken while a flashback cast asks its sacrifice cost's death replacement casts the spell on its own")
    void copyCastsAGraveyardSpellStoppedBeforeItsSacrificeCost() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        Card therapy = new CabalTherapy();
        harness.setGraveyard(player1, List.of(therapy));
        UUID zombieCardId = zombie.getCard().getId();
        harness.castFlashbackWithSacrifice(player1, 0, player2.getId(), zombie.getId());

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.pendingDeathReplacementChoiceReplay).isInstanceOfSatisfying(GameData.SpellCastReplay.class,
                replay -> assertThat(replay.castSource()).isInstanceOf(CastSource.Graveyard.class));

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(),
                new SimulationAction.ChooseColor("Put it into its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.pendingDeathReplacementChoiceReplay).isNull();
        assertThat(copy.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombieCardId);
        assertThat(copy.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(therapy.getId()));
        assertThat(copy.playerGraveyards.get(player1.getId())).isEmpty();

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(therapy);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A copy taken while a cascaded spell asks its sacrifice cost's death replacement leaves the original's spell unpaid")
    void copyCompletesAFreeCastStoppedBeforeItsSacrificeCost() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new ViolentOutburst(), "{1}{R}{G}");
        Card splinters = new BoneSplinters();
        harness.setLibrary(player1, List.of(splinters));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, target.getId());
        harness.handlePermanentChosen(player1, zombie.getId());
        UUID zombieCardId = zombie.getCard().getId();

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(),
                new SimulationAction.ChooseColor("Put it into its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombieCardId);
        assertThat(copy.stack).anyMatch(entry -> entry.getCard().getId().equals(splinters.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(splinters.getId()));

        harness.handleListChoice(player1, "Kalitas, Traitor of Ghet");

        assertThat(gd.findExiledCard(zombieCardId)).isNotNull();
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getId().equals(splinters.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A copy taken while a graveyard ability asks its sacrifice cost's death replacement completes the activation on its own")
    void copyCompletesAGraveyardActivationStoppedBeforeItsSacrificeCost() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Card tymaret = new TymaretTheMurderKing();
        harness.setGraveyard(player1, List.of(tymaret));
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        harness.addMana(player1, ManaColor.BLACK, 2);
        UUID zombieCardId = zombie.getCard().getId();
        harness.activateGraveyardAbility(player1, 0);

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.stack).isEmpty();

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(),
                new SimulationAction.ChooseColor("Put it into its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.pendingDeathReplacementChoiceReplay).isNull();
        assertThat(copy.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombieCardId);
        assertThat(copy.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(tymaret.getId()));

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.pendingDeathReplacementChoiceReplay).isNotNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
        assertThat(gd.stack).isEmpty();

        harness.handleListChoice(player1, "Kalitas, Traitor of Ghet");

        assertThat(gd.pendingDepartureBatch).isNull();
        assertThat(gd.pendingDeathReplacementChoiceReplay).isNull();
        assertThat(gd.findExiledCard(zombieCardId)).isNotNull();
        assertThat(gd.stack).hasSize(1);
    }

    @Nested
    @DisplayName("Cast costs answered by the cost planner")
    class CastCostAnswers {

        @Test
        @DisplayName("A March exiles no hand card when its mana pays the whole cost")
        void marchExilesNoHandCardWhenManaPays() {
            AirElemental first = new AirElemental();
            AirElemental second = new AirElemental();
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new MarchOfSwirlingMist(), first, second));
            harness.addMana(player1, ManaColor.BLUE, 2);
            setUpMainPhase(player1);

            GameData copy = beginCastOnCopy(0);
            answer(copy, new SimulationAction.AnswerCastStep(CastStep.X, new InteractionAnswer.NumberChosen(1)));
            answer(copy, new SimulationAction.AnswerCastStep(CastStep.TARGETS,
                    new InteractionAnswer.PermanentsChosen(List.of(bears.getId()))));

            assertThat(copy.playerHands.get(player1.getId())).extracting(Card::getId)
                    .containsExactly(first.getId(), second.getId());
            assertThat(copy.stack).hasSize(1);
        }

        @Test
        @DisplayName("Every likely target is tried for a spell with one optional target")
        void triesEachTargetOfAnOptionalSingleTarget() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
            harness.setHand(player1, List.of(new MarchOfSwirlingMist()));
            harness.addMana(player1, ManaColor.BLUE, 2);
            setUpMainPhase(player1);

            GameData copy = beginCastOnCopy(0);
            answer(copy, new SimulationAction.AnswerCastStep(CastStep.X, new InteractionAnswer.NumberChosen(1)));

            assertThat(stepActions(copy)).extracting(SimulationAction.AnswerCastStep::answer)
                    .containsExactlyInAnyOrder(
                            new InteractionAnswer.PermanentsChosen(List.of(bears.getId())),
                            new InteractionAnswer.PermanentsChosen(List.of(elemental.getId())));
        }

        @Test
        @DisplayName("Optional evidence exiles the cheapest cards reaching its total, not the whole graveyard")
        void evidenceExilesTheCheapestCardsReachingItsTotal() {
            ShivanDragon dragon = new ShivanDragon();
            GrizzlyBears firstBears = new GrizzlyBears();
            GrizzlyBears secondBears = new GrizzlyBears();
            GrizzlyBears thirdBears = new GrizzlyBears();
            EliteVanguard vanguard = new EliteVanguard();
            harness.setHand(player1, List.of(new ExtractAConfession()));
            harness.setGraveyard(player1, List.of(dragon, firstBears, secondBears, thirdBears, vanguard));
            harness.addMana(player1, ManaColor.BLACK, 3);
            setUpMainPhase(player1);

            GameData copy = beginCastOnCopy(0);

            assertThat(copy.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                    .containsExactlyInAnyOrder(dragon.getId(), vanguard.getId());
            assertThat(copy.stack).hasSize(1);
        }

        @Test
        @DisplayName("A discard cost discards the least valuable hand cards, not the first ones in hand")
        void discardCostDiscardsTheLeastValuableCards() {
            ShivanDragon dragon = new ShivanDragon();
            SerraAngel angel = new SerraAngel();
            GrizzlyBears firstBears = new GrizzlyBears();
            GrizzlyBears secondBears = new GrizzlyBears();
            harness.setHand(player1, List.of(new CatharticReunion(), dragon, angel, firstBears, secondBears));
            harness.addMana(player1, ManaColor.RED, 2);
            setUpMainPhase(player1);

            GameData copy = beginCastOnCopy(0);

            assertThat(copy.playerHands.get(player1.getId())).extracting(Card::getId)
                    .containsExactly(dragon.getId(), angel.getId());
            assertThat(copy.stack).hasSize(1);
        }

        @Test
        @DisplayName("Delve exiles only the cards the mana needs, the lowest mana value first")
        void delveExilesTheFewestCheapestCards() {
            ShivanDragon dragon = new ShivanDragon();
            GrizzlyBears firstBears = new GrizzlyBears();
            GrizzlyBears secondBears = new GrizzlyBears();
            GrizzlyBears thirdBears = new GrizzlyBears();
            EliteVanguard vanguard = new EliteVanguard();
            harness.setHand(player1, List.of(new TreasureCruise()));
            harness.setGraveyard(player1, List.of(dragon, firstBears, secondBears, thirdBears, vanguard));
            harness.addMana(player1, ManaColor.BLUE, 5);
            setUpMainPhase(player1);

            GameData copy = beginCastOnCopy(0);

            assertThat(copy.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                    .containsExactlyInAnyOrder(dragon.getId(), thirdBears.getId());
            assertThat(copy.stack).hasSize(1);
        }

        @Test
        @DisplayName("A forage offered Foods and graveyard cards exiles the three cheapest cards")
        void forageExilesTheThreeCheapestGraveyardCards() {
            addFood(player1);
            addFood(player1);
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            ShivanDragon dragon = new ShivanDragon();
            GrizzlyBears bears = new GrizzlyBears();
            EliteVanguard vanguard = new EliteVanguard();
            SerraAngel angel = new SerraAngel();
            harness.setGraveyard(player1, List.of(dragon, bears, vanguard, angel));
            harness.setHand(player1, List.of(new FeedTheCycle()));
            harness.addMana(player1, ManaColor.BLACK, 2);
            setUpMainPhase(player1);

            GameData copy = beginCastOnCopy(0);
            answer(copy, new SimulationAction.AnswerCastStep(CastStep.TARGETS,
                    new InteractionAnswer.PermanentChosen(target.getId())));

            assertThat(copy.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                    .containsExactly(dragon.getId());
            assertThat(copy.stack).hasSize(1);
        }

        private void addFood(Player player) {
            Card food = new Card();
            food.setName("Food");
            food.setType(CardType.ARTIFACT);
            food.setManaCost("");
            food.setToken(true);
            food.setSubtypes(List.of(CardSubtype.FOOD));
            harness.addToBattlefieldAndReturn(player, food);
        }

        @Test
        @DisplayName("A cost tapping any number of creatures taps all of them")
        void tapAnyNumberCostTapsEveryCreature() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new BurnAtTheStake()));
            harness.addMana(player1, ManaColor.RED, 5);
            setUpMainPhase(player1);

            GameData copy = beginCastOnCopy(0);
            if (!targetActions(copy).isEmpty()) {
                answer(copy, new SimulationAction.AnswerCastStep(CastStep.TARGETS,
                        new InteractionAnswer.PermanentChosen(player2.getId())));
            }

            assertThat(copy.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(2));
            assertThat(copy.playerBattlefields.get(player1.getId()))
                    .filteredOn(permanent -> permanent.getId().equals(first.getId())
                            || permanent.getId().equals(second.getId()))
                    .allMatch(Permanent::isTapped);
        }
    }

    @Test
    @DisplayName("Applying Heirloom Epic's activation taps creatures for the mana the lands can't pay")
    void appliesActivationPaidByTappingCreatures() {
        Permanent epic = harness.addToBattlefieldAndReturn(player1, new HeirloomEpic());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Plains());
        }
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();
        SimulationAction activation = new SimulationAction.ActivateAbility(epic.getId(), 0, null, null);
        assertThat(simulator.getLegalActions(gd, player1.getId())).contains(activation);

        simulator.applyAction(gd, player1.getId(), activation);

        assertThat(epic.isTapped()).isTrue();
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Heirloom Epic isn't enumerated when a creature would have to give mana and be tapped for the cost too")
    void doesNotEnumerateActivationCountingCreatureTwice() {
        Permanent epic = harness.addToBattlefieldAndReturn(player1, new HeirloomEpic());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefieldAndReturn(player1, new LlanowarElves()).setSummoningSick(false);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .doesNotContain(new SimulationAction.ActivateAbility(epic.getId(), 0, null, null));
    }

    @Test
    @CardUsed({DiamondLion.class, VectisGloves.class, Mountain.class})
    @DisplayName("Equipping Diamond Lion is enumerated and simulated only with mana that doesn't sacrifice it")
    void equipsDiamondLionOnlyWithOtherMana() {
        harness.setHand(player1, List.of());
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent gloves = harness.addToBattlefieldAndReturn(player1, new VectisGloves());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();
        SimulationAction.ActivateAbility equipLion =
                new SimulationAction.ActivateAbility(gloves.getId(), 0, null, lion.getId());

        assertThat(simulator.getLegalActions(gd, player1.getId())).doesNotContain(equipLion);

        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        assertThat(simulator.getLegalActions(gd, player1.getId())).contains(equipLion);

        simulator.applyAction(gd, player1.getId(), equipLion);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(lion);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(lion.getId()));
    }

    @Test
    @CardUsed({WaxmaneBaku.class, GrizzlyBears.class})
    @DisplayName("Waxmane Baku is enumerated with a target only while it has a ki counter, and simulated with X 1")
    void waxmaneBakuIsActivatedForOneTarget() {
        Permanent baku = harness.addToBattlefieldAndReturn(player1, new WaxmaneBaku());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();
        SimulationAction.ActivateAbility tapBears =
                new SimulationAction.ActivateAbility(baku.getId(), 0, null, bears.getId());

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .noneMatch(SimulationAction.ActivateAbility.class::isInstance);

        baku.setCounterCount(CounterType.KI, 2);
        assertThat(simulator.getLegalActions(gd, player1.getId())).contains(tapBears)
                .doesNotContain(new SimulationAction.ActivateAbility(baku.getId(), 0, null, null));

        simulator.applyAction(gd, player1.getId(), tapBears);

        assertThat(baku.getCounterCount(CounterType.KI)).isEqualTo(1);
    }

    @Test
    @DisplayName("A two-card search goes on in a simulation copied after its first pick, and every card stays in one place")
    @CardUsed({HuntingWilds.class, Forest.class})
    void searchGoesOnInACopyMadeBetweenTwoPicks() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Card first = new Forest();
        harness.setLibrary(player1, List.of(first, new Forest(), new Forest()));
        harness.castFromHand(player1, new HuntingWilds(), "{3}{G}");
        harness.passBothPriorities();
        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        gd.status = com.github.laxika.magicalvibes.model.GameStatus.RUNNING;
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().found())
                .extracting(Card::getId).containsExactly(first.getId());

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player2.getId(), new SimulationAction.PassPriority());

        List<UUID> put = copy.playerBattlefields.get(player1.getId()).stream()
                .map(permanent -> permanent.getCard().getId()).toList();
        List<UUID> left = copy.playerDecks.get(player1.getId()).stream().map(Card::getId).toList();
        assertThat(put).contains(first.getId()).doesNotHaveDuplicates();
        assertThat(left).doesNotContainAnyElementsOf(put).hasSize(3 - put.size());
        assertThat(copy.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({DiamondLion.class, Forest.class, GrizzlyBears.class})
    @DisplayName("A spell only Diamond Lion's mana would pay for is not enumerated, and is once lands pay for it")
    void doesNotEnumerateSpellPaidWithInstantSpeedMana() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addToBattlefieldAndReturn(player1, new DiamondLion()).setSummoningSick(false);
        harness.addToBattlefield(player1, new Forest());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .noneMatch(SimulationAction.BeginCast.class::isInstance);

        harness.addToBattlefield(player1, new Forest());
        assertThat(simulator.getLegalActions(gd, player1.getId()))
                .anyMatch(SimulationAction.BeginCast.class::isInstance);
    }

    @Test
    @DisplayName("Creatures that die together trigger every ability that watches them in a simulated game (CR 603.2, 603.10a)")
    void simulatedDeathsTriggerEveryAbility() {
        harness.setHand(player1, List.of(new Pyroclasm()));
        harness.addToBattlefield(player1, new BloodArtist());
        harness.addToBattlefield(player1, new BloodArtist());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(), new SimulationAction.BeginCast(0));
        simulator.applyAction(copy, player1.getId(), new SimulationAction.PassPriority());

        assertThat(copy.stack).hasSize(6)
                .allMatch(entry -> entry.getCard().getName().equals("Blood Artist"));
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("A copy of a game that no engine is bound to is refused, not played without triggered abilities")
    void refusesACopyWithoutAnEngine() {
        GameData unbound = gd.simulationCopy();

        assertThatThrownBy(() -> simulator.applyAction(unbound, player1.getId(), new SimulationAction.PassPriority()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("trigger pipeline");
    }

    @Test
    @DisplayName("Cards put onto the battlefield within a total mana value are chosen within it in a simulated game")
    void choosesCardsWithinATotalManaValue() {
        harness.setLibrary(player1, List.of(new HillGiant(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addToBattlefield(player1, new AoTheDawnSky());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Terror()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Ao, the Dawn Sky"));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Look at the top seven cards of your library. Put any number of nonland "
                + "permanent cards with total mana value 4 or less from among them onto the battlefield. Put the rest on "
                + "the bottom of your library in a random order.");
        assertThat(gd.stack).hasSize(1);

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(), new SimulationAction.PassPriority());

        assertThat(copy.interaction.isAwaitingInput()).isFalse();
        assertThat(copy.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Hill Giant");
    }

    @Test
    @DisplayName("Cards that must have different powers are chosen with different powers in a simulated game")
    void choosesCardsWithDifferentPowers() {
        Permanent rip = harness.addToBattlefieldAndReturn(player1, new RipSpawnHunter());
        rip.tap();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new HillGiant(), new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);
        assertThat(gd.stack).hasSize(1);

        GameData copy = simulator.copyOf(gd);
        simulator.applyAction(copy, player1.getId(), new SimulationAction.PassPriority());

        assertThat(copy.interaction.isAwaitingInput()).isFalse();
        assertThat(copy.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Grizzly Bears", "Hill Giant");
    }
}
