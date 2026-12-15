package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.a.AbandonHope;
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
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.e.EntrancingMelody;
import com.github.laxika.magicalvibes.cards.f.FitOfRage;
import com.github.laxika.magicalvibes.cards.f.FlayingTendrils;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GriffinCanyon;
import com.github.laxika.magicalvibes.cards.g.GriffinSentinel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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
import com.github.laxika.magicalvibes.cards.t.TragedyFeaster;
import com.github.laxika.magicalvibes.cards.v.ViolentOutburst;
import com.github.laxika.magicalvibes.cards.w.WalkingSponge;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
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

        // Should have at least one PlayCard and one PassPriority
        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard);
        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PassPriority);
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

        assertThat(actions).contains(new SimulationAction.PlayCard(0, null, 0, null, player2.getId()));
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

        assertThat(actions).noneMatch(SimulationAction.PlayCard.class::isInstance);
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

        assertThat(actions).contains(new SimulationAction.PlayCard(0, null, 0, null, null),
                new SimulationAction.PlayCard(0, null, 0, null, player2.getId()));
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

        simulator.applyAction(gd, player1.getId(), new SimulationAction.PlayCard(0, null, 0, null, player2.getId()));

        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(bears);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownCard);
        assertThat(gd.stack).anySatisfy(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(bears.getId());
            assertThat(entry.getControllerId()).isEqualTo(player1.getId());
            assertThat(entry.getOwnerId()).isEqualTo(player2.getId());
        });
    }

    @Test
    @DisplayName("Auto-resolving a library reveal honors a zero maximum")
    void autoResolvesLibraryRevealWithZeroMaximum() {
        Card eligible = new GrizzlyBears();
        gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                player2.getId(), List.of(eligible), List.of(eligible.getId()), false, false,
                false, true, false, 0, null, 0, "Choose up to zero cards."));

        simulator.applyAction(gd, player1.getId(), new SimulationAction.PassPriority());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).contains(eligible);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard() == eligible);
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
        assertThat(actions).noneMatch(a -> a instanceof SimulationAction.PlayCard);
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

        // Should include PlayCard for Myr Superion
        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard);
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
    @DisplayName("Entrancing Melody is enumerated with X equal to the target's mana value")
    void enumeratesManaValueEqualsXSpellWithTargetsManaValue() {
        harness.setHand(player1, List.of(new EntrancingMelody()));
        harness.addMana(player1, ManaColor.BLUE, 8); // {X}{U}{U} leaves maxX = 6
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        // 5/5 for {4}{R}{R}: announcing X = toughness would make the cast illegal
        harness.addToBattlefieldAndReturn(player2, new ShivanDragon());

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions)
                .filteredOn(SimulationAction.PlayCard.class::isInstance)
                .extracting(action -> ((SimulationAction.PlayCard) action).xValue())
                .containsExactly(6);
    }

    @Test
    @DisplayName("Entrancing Melody is not enumerated when no target's mana value is affordable")
    void skipsManaValueEqualsXSpellWhenNoTargetIsAffordable() {
        harness.setHand(player1, List.of(new EntrancingMelody()));
        harness.addMana(player1, ManaColor.BLUE, 3); // {X}{U}{U} leaves maxX = 1
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // MV=2, out of reach

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).noneMatch(SimulationAction.PlayCard.class::isInstance);
    }

    @Test
    @DisplayName("Open the Way is enumerated with X capped at the number of players")
    void enumeratesOpenTheWayWithPlayerCountCap() {
        OpenTheWay openTheWay = new OpenTheWay();
        harness.setHand(player1, List.of(openTheWay));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction.PlayCard cast = actionsForHandCard(0).getFirst();

        assertThat(cast.xValue()).isEqualTo(2);

        GameData copy = gd.simulationCopy();
        simulator.applyAction(copy, player1.getId(), cast);

        assertThat(copy.stack).hasSize(1);
        assertThat(copy.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("X-discard spell is capped by the cards available to discard")
    void capsXDiscardSpellByAvailableDiscardCards() {
        AbandonHope abandonHope = new AbandonHope();
        GrizzlyBears discard = new GrizzlyBears();
        harness.setHand(player1, List.of(abandonHope, discard));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        SimulationAction.PlayCard cast = actionsForHandCard(0).getFirst();

        assertThat(cast.targetId()).isEqualTo(player2.getId());
        assertThat(cast.xValue()).isEqualTo(1);

        GameData copy = gd.simulationCopy();
        simulator.applyAction(copy, player1.getId(), cast);

        assertThat(copy.playerHands.get(player1.getId())).isEmpty();
        assertThat(copy.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(copy.stack).hasSize(1);
        assertThat(copy.stack.getFirst().getXValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("Applying a fixed multi-card discard spell supplies every discard index")
    void appliesFixedMultiCardDiscardSpell() {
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

        SimulationAction.PlayCard cast = actionsForHandCard(0).getFirst();
        GameData copy = gd.simulationCopy();
        simulator.applyAction(copy, player1.getId(), cast);

        assertThat(copy.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactly(remainingCard.getId());
        assertThat(copy.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(firstDiscard.getId(), secondDiscard.getId());
        assertThat(copy.stack).hasSize(1);
    }

    private List<SimulationAction.PlayCard> actionsForHandCard(int handIndex) {
        return simulator.getLegalActions(gd, player1.getId()).stream()
                .filter(SimulationAction.PlayCard.class::isInstance)
                .map(SimulationAction.PlayCard.class::cast)
                .filter(action -> action.handIndex() == handIndex)
                .toList();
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

        assertThat(actions).containsExactly(new SimulationAction.ActivateAbility(pentacle.getId(), 0, null));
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
                new SimulationAction.ActivateAbility(rod.getId(), 0, player2.getId()));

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
        GameData copy = gd.simulationCopy();
        simulator.applyAction(copy, player1.getId(), new SimulationAction.PlayCard(0, null, 0));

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
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        List<SimulationAction.PlayCard> casts = actions.stream()
                .filter(SimulationAction.PlayCard.class::isInstance)
                .map(SimulationAction.PlayCard.class::cast)
                .toList();
        assertThat(casts).isNotEmpty();
        assertThat(casts).allSatisfy(pc -> assertThat(pc.targetId()).isEqualTo(player2.getId()));
    }

    @Test
    @DisplayName("Fireball ranks the opponent's creature first and never aims at lands")
    void fireballPrefersOpponentCreature() {
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.f.Fireball()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent plains = harness.addToBattlefieldAndReturn(player2,
                new com.github.laxika.magicalvibes.cards.p.Plains());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        Permanent bears = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Grizzly Bears"))
                .findFirst().orElseThrow();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        List<SimulationAction.PlayCard> casts = actions.stream()
                .filter(SimulationAction.PlayCard.class::isInstance)
                .map(SimulationAction.PlayCard.class::cast)
                .toList();
        assertThat(casts).isNotEmpty();
        // The creature is the best-ranked candidate; the face may be offered too, lands never
        assertThat(casts.getFirst().targetId()).isEqualTo(bears.getId());
        assertThat(casts).noneMatch(pc -> plains.getId().equals(pc.targetId()));
    }

    // ===== Multi-target candidate enumeration =====

    @Test
    @DisplayName("Any-target damage spell enumerates multiple candidates: top creatures and the opponent's face")
    void anyTargetSpellEnumeratesMultipleTargetCandidates() {
        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.f.Fireball()));
        harness.addMana(player1, ManaColor.RED, 5);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // 2/2
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());   // 4/4
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        List<SimulationAction.PlayCard> casts = actions.stream()
                .filter(SimulationAction.PlayCard.class::isInstance)
                .map(SimulationAction.PlayCard.class::cast)
                .filter(pc -> pc.handIndex() == 0)
                .toList();
        List<UUID> targetIds = casts.stream().map(SimulationAction.PlayCard::targetId).toList();

        // One action per candidate target, all distinct, capped at MAX_TARGET_CANDIDATES (3)
        assertThat(casts).hasSizeGreaterThan(1);
        assertThat(casts).hasSizeLessThanOrEqualTo(3);
        assertThat(targetIds).doesNotHaveDuplicates();
        // Both creatures and the opponent's face are offered
        assertThat(targetIds).containsExactlyInAnyOrder(angel.getId(), bears.getId(), player2.getId());
    }

    @Test
    @DisplayName("Untargeted spell still enumerates exactly one PlayCard action")
    void untargetedSpellEnumeratesSingleAction() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        List<SimulationAction.PlayCard> casts = actions.stream()
                .filter(SimulationAction.PlayCard.class::isInstance)
                .map(SimulationAction.PlayCard.class::cast)
                .toList();
        assertThat(casts).hasSize(1);
        assertThat(casts.getFirst().targetId()).isNull();
    }

    // ===== Aura targeting =====

    private void setUpMainPhase(Player activePlayer) {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(activePlayer);
        gd.stack.clear();
    }

    @Test
    @DisplayName("Beneficial aura targets own creature, not opponent's")
    void beneficialAuraTargetsOwnCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArmoredAscension()));
        harness.addMana(player1, ManaColor.WHITE, 5); // 4W
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId().equals(ownCreature.getId()));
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

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId().equals(serraAngel.getId()));
    }

    @Test
    @DisplayName("Beneficial aura generates no PlayCard action when AI has no creatures")
    void beneficialAuraNoActionWhenNoOwnCreatures() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArmoredAscension()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).noneMatch(a -> a instanceof SimulationAction.PlayCard);
    }

    @Test
    @DisplayName("Beneficial pump sorcery (Fit of Rage) targets own creature, not opponent's")
    void beneficialPumpSpellTargetsOwnCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent oppCreature = harness.addToBattlefieldAndReturn(player2, new SerraAngel());

        harness.setHand(player1, List.of(new FitOfRage()));
        harness.addMana(player1, ManaColor.RED, 2); // 1R
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId().equals(ownCreature.getId()));
        assertThat(actions).noneMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId().equals(oppCreature.getId()));
    }

    @Test
    @DisplayName("Beneficial pump sorcery generates no PlayCard when AI has no creatures")
    void beneficialPumpSpellNoActionWhenNoOwnCreatures() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new FitOfRage()));
        harness.addMana(player1, ManaColor.RED, 2);
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).noneMatch(a -> a instanceof SimulationAction.PlayCard);
    }

    @Test
    @DisplayName("Pump offers opponent target when it enables size-gated removal (Smite the Monstrous)")
    void pumpOffersOpponentTargetWhenItEnablesSizeGatedRemoval() {
        Permanent oppCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // 2/2

        harness.setHand(player1, List.of(new FitOfRage(), new SmiteTheMonstrous()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 4);
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard pc
                && gd.playerHands.get(player1.getId()).get(pc.handIndex()).getName().equals("Fit of Rage")
                && pc.targetId().equals(oppCreature.getId()));
    }

    @Test
    @DisplayName("Pump does not offer opponent target without a size-gated follow-up")
    void pumpDoesNotOfferOpponentWithoutSizeGatedFollowUp() {
        Permanent oppCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new FitOfRage()));
        harness.addMana(player1, ManaColor.RED, 2);
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).noneMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId() != null && pc.targetId().equals(oppCreature.getId()));
    }

    @Test
    @DisplayName("Detrimental aura targets opponent's creature, not own")
    void detrimentalAuraTargetsOpponentCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new Pacifism()));
        harness.addMana(player1, ManaColor.WHITE, 2); // 1W
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId().equals(opponentCreature.getId()));
    }

    @Test
    @DisplayName("Mana-ramp land aura enchants the AI's own land, never the opponent's")
    void manaRampLandAuraTargetsOwnLand() {
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.f.FertileGround()));
        harness.addMana(player1, ManaColor.GREEN, 2); // 1G
        setUpMainPhase(player1);

        List<SimulationAction> actions = simulator.getLegalActions(gd, player1.getId());

        assertThat(actions).anyMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId().equals(ownLand.getId()));
        assertThat(actions).noneMatch(a -> a instanceof SimulationAction.PlayCard pc
                && pc.targetId().equals(opponentLand.getId()));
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
            simulator.applyAction(gd, player1.getId(), new SimulationAction.PlayCard(0, null, 0));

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

        GameData copy = gd.simulationCopy();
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

        GameData copy = gd.simulationCopy();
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

        GameData copy = gd.simulationCopy();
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

        GameData copy = gd.simulationCopy();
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

        GameData copy = gd.simulationCopy();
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

        GameData copy = gd.simulationCopy();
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

        GameData copy = gd.simulationCopy();
        simulator.applyAction(copy, player1.getId(),
                new SimulationAction.ChooseColor("Put it into its owner's library"));

        assertThat(copy.pendingDepartureBatch).isNull();
        assertThat(copy.pendingDeathReplacementChoiceReplay).isNull();
        assertThat(copy.pendingActivationCostSacrificeIds).isEmpty();
        assertThat(copy.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombieCardId);
        assertThat(copy.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(tymaret.getId()));

        assertThat(gd.pendingDepartureBatch.awaitingAnswerIds()).containsExactly(zombie.getId());
        assertThat(gd.pendingActivationCostSacrificeIds).containsExactly(zombie.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
        assertThat(gd.stack).isEmpty();

        harness.handleListChoice(player1, "Kalitas, Traitor of Ghet");

        assertThat(gd.pendingDepartureBatch).isNull();
        assertThat(gd.pendingActivationCostSacrificeIds).isEmpty();
        assertThat(gd.findExiledCard(zombieCardId)).isNotNull();
        assertThat(gd.stack).hasSize(1);
    }
}
