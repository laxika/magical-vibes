package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.d.Derelor;
import com.github.laxika.magicalvibes.cards.d.DiregrafGhoul;
import com.github.laxika.magicalvibes.cards.k.KrrikSonOfYawgmoth;
import com.github.laxika.magicalvibes.cards.t.Trinisphere;
import com.github.laxika.magicalvibes.cards.s.SilvergillMentor;
import com.github.laxika.magicalvibes.cards.i.InspiringStatuary;
import com.github.laxika.magicalvibes.cards.s.SilvergillAdept;
import com.github.laxika.magicalvibes.cards.s.SoulbrightSeeker;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.d.DeathPulse;
import com.github.laxika.magicalvibes.cards.e.EarthRumble;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.cards.p.PhyrexianAltar;
import com.github.laxika.magicalvibes.cards.s.SiegeWurm;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.a.AgadeemsAwakening;
import com.github.laxika.magicalvibes.cards.f.FenHauler;
import com.github.laxika.magicalvibes.cards.a.ApexHawks;
import com.github.laxika.magicalvibes.cards.a.ArcLightning;
import com.github.laxika.magicalvibes.cards.b.BasalThrull;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.c.CityOfBrass;
import com.github.laxika.magicalvibes.cards.c.Corrupt;
import com.github.laxika.magicalvibes.cards.c.CostlyPlunder;
import com.github.laxika.magicalvibes.cards.d.DanceOfTheManse;
import com.github.laxika.magicalvibes.cards.d.DefilerOfVigor;
import com.github.laxika.magicalvibes.cards.d.DesolationGiant;
import com.github.laxika.magicalvibes.cards.d.DevastatingDreams;
import com.github.laxika.magicalvibes.cards.d.Dismember;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.Drought;
import com.github.laxika.magicalvibes.cards.e.EliminateTheCompetition;
import com.github.laxika.magicalvibes.cards.e.Evangelize;
import com.github.laxika.magicalvibes.cards.e.EvendoBrushrazer;
import com.github.laxika.magicalvibes.cards.e.EvilPresence;
import com.github.laxika.magicalvibes.cards.f.FamiliarsRuse;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GammaGrotesque;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HulksThunderclap;
import com.github.laxika.magicalvibes.cards.i.ImprisonedInTheMoon;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LethalSting;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MarchOfSwirlingMist;
import com.github.laxika.magicalvibes.cards.m.MeteorSwarm;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PrimitiveJustice;
import com.github.laxika.magicalvibes.cards.s.SelflessSafewright;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SiegeGangCommander;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.Terrarion;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.TrystansCommand;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("Every AI difficulty answers the steps of the casts it makes from hand")
class AiHandCastStepsTest {

    enum Difficulty { EASY, MEDIUM, HARD }

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;
    private AiDecisionEngine ai;

    @BeforeEach
    void playerOnesSecondMainPhase() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void hand(Card... cards) {
        harness.setHand(player1, List.of(cards));
    }

    private void lands(int count, Supplier<Card> land) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, land.get());
        }
    }

    private Permanent put(Player player, Card card) {
        return harness.addToBattlefieldAndReturn(player, card);
    }

    private long tappedLands() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.isTapped() && permanent.getCard().hasType(CardType.LAND)).count();
    }

    /** Lets the AI act once: it takes its priority and answers what its cast asks. */
    private void act(Difficulty difficulty) {
        if (ai == null) {
            ai = create(difficulty);
        }
        ai.handleEvent(AiDecisionKind.GAME_STATE);
        for (int i = 0; i < 20 && gd.interaction.activeInteraction() != null
                && player1.getId().equals(gd.interaction.activeInteraction().decidingPlayerId()); i++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
    }

    private AiDecisionEngine create(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> new EasyAiDecisionEngine(gd.id, player1, harness.getGameRegistry(), harness.getGameService(),
                    harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                    harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                    harness.getCastingPermissionService(), harness.getTargetValidationService(),
                    harness.getTargetLegalityService());
            case MEDIUM -> new MediumAiDecisionEngine(gd.id, player1, harness.getGameRegistry(),
                    harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case HARD -> {
                HardAiDecisionEngine hard = new HardAiDecisionEngine(gd.id, player1, harness.getGameRegistry(),
                        harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                        harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                        harness.getCastingCostService(), harness.getCastingPermissionService(),
                        harness.getTargetValidationService(), harness.getTargetLegalityService());
                hard.setMctsEngine(new MCTSEngine(HeadlessSimulationContext.getSimulator(), 42L, 25));
                yield hard;
            }
        };
    }

    /** Has the AI make the cast it plans for the one card in its hand, whether or not it would hold it back. */
    private void castPlanned(Difficulty difficulty) {
        ai = create(difficulty);
        assertThat(ai.beginPlannedCast(gd, ai.buildSpellCastingPlan(gd, 0, null, false))).isTrue();
    }

    private StackEntry cast(Card spell) {
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(spell.getId()));
        return gd.stack.getFirst();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({ArcLightning.class, Mountain.class, LlanowarElves.class, GrizzlyBears.class})
    @DisplayName("Divides a spell's damage so that each creature it can kill gets just enough")
    void dividesDamage(Difficulty difficulty) {
        lands(3, Mountain::new);
        Permanent elves = put(player2, new LlanowarElves());
        Permanent bears = put(player2, new GrizzlyBears());
        ArcLightning lightning = new ArcLightning();
        hand(lightning);

        castPlanned(difficulty);

        assertThat(cast(lightning).getDamageAssignments())
                .containsOnly(Map.entry(elves.getId(), 1), Map.entry(bears.getId(), 2));
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({MeteorSwarm.class, Mountain.class, HillGiant.class})
    @DisplayName("Announces as large an X as it has mana for, then divides the damage among X targets")
    void dividesAmongXTargets(Difficulty difficulty) {
        lands(5, Mountain::new);
        Permanent first = put(player2, new HillGiant());
        Permanent second = put(player2, new HillGiant());
        MeteorSwarm swarm = new MeteorSwarm();
        hand(swarm);

        act(difficulty);

        StackEntry spell = cast(swarm);
        assertThat(spell.getXValue()).isEqualTo(2);
        assertThat(spell.getDamageAssignments()).containsOnlyKeys(first.getId(), second.getId());
        assertThat(spell.getDamageAssignments().values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(8);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Blaze.class, Mountain.class, ThaliaGuardianOfThraben.class})
    @DisplayName("Announces an X that leaves the mana a cost increase takes")
    void leavesTheManaOfACostIncrease(Difficulty difficulty) {
        lands(6, Mountain::new);
        put(player1, new ThaliaGuardianOfThraben());
        harness.setLife(player2, 4);
        Blaze blaze = new Blaze();
        hand(blaze);

        act(difficulty);

        assertThat(cast(blaze).getXValue()).isEqualTo(4);
        assertThat(cast(blaze).getTargetId()).isEqualTo(player2.getId());
        assertThat(tappedLands()).isEqualTo(6);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({LethalSting.class, Swamp.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("Puts the counter a cost asks for on a creature of its own")
    void paysACounterCost(Difficulty difficulty) {
        lands(3, Swamp::new);
        Permanent own = put(player1, new GrizzlyBears());
        Permanent giant = put(player2, new HillGiant());
        LethalSting sting = new LethalSting();
        hand(sting);

        act(difficulty);

        assertThat(cast(sting).getTargetId()).isEqualTo(giant.getId());
        assertThat(own.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({FamiliarsRuse.class, Island.class, LlanowarElves.class, SiegeGangCommander.class})
    @DisplayName("Returns a creature it controls to hand to counter a spell")
    void paysAReturnCost(Difficulty difficulty) {
        lands(2, Island::new);
        put(player1, new LlanowarElves());
        FamiliarsRuse ruse = new FamiliarsRuse();
        hand(ruse);
        harness.forceActivePlayer(player2);
        SiegeGangCommander commander = new SiegeGangCommander();
        harness.setHand(player2, List.of(commander));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);

        castPlanned(difficulty);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(ruse.getId());
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(gd.stack.getFirst().getTargetableId());
        harness.assertInHand(player1, "Llanowar Elves");
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({CostlyPlunder.class, Swamp.class, BasalThrull.class})
    @DisplayName("Taps nothing for a spell it can't pay for once a cost takes one of its mana sources")
    void tapsNothingForAnUnpayableCast(Difficulty difficulty) {
        lands(1, Swamp::new);
        Permanent thrull = put(player1, new BasalThrull());
        CostlyPlunder plunder = new CostlyPlunder();
        hand(plunder);

        act(difficulty);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(tappedLands()).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(thrull);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(plunder);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({CostlyPlunder.class, Swamp.class, LlanowarElves.class})
    @DisplayName("Taps a creature for mana before it sacrifices it for the same spell")
    void tapsWhatItSacrifices(Difficulty difficulty) {
        lands(1, Swamp::new);
        put(player1, new LlanowarElves()).setSummoningSick(false);
        CostlyPlunder plunder = new CostlyPlunder();
        hand(plunder);

        castPlanned(difficulty);

        cast(plunder);
        harness.assertInGraveyard(player1, "Llanowar Elves");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Corrupt.class, Drought.class, Swamp.class, Mountain.class, HillGiant.class})
    @DisplayName("Taps its only Swamp for mana before it sacrifices it to the cost Drought imposes")
    void tapsTheSwampDroughtTakes(Difficulty difficulty) {
        put(player2, new Drought());
        put(player2, new HillGiant());
        lands(5, Mountain::new);
        Permanent swamp = put(player1, new Swamp());
        Corrupt corrupt = new Corrupt();
        hand(corrupt);

        castPlanned(difficulty);

        cast(corrupt);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(swamp);
        harness.assertInGraveyard(player1, "Swamp");
        assertThat(tappedLands()).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Dismember.class, Swamp.class, HillGiant.class})
    @DisplayName("Pays Phyrexian mana with mana when it has it")
    void paysPhyrexianManaWithMana(Difficulty difficulty) {
        lands(3, Swamp::new);
        put(player2, new HillGiant());
        Dismember dismember = new Dismember();
        hand(dismember);

        castPlanned(difficulty);

        cast(dismember);
        harness.assertLife(player1, 20);
        assertThat(tappedLands()).isEqualTo(3);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Dismember.class, Plains.class, HillGiant.class})
    @DisplayName("Pays Phyrexian mana with life when it has no such mana")
    void paysPhyrexianManaWithLife(Difficulty difficulty) {
        lands(1, Plains::new);
        put(player2, new HillGiant());
        Dismember dismember = new Dismember();
        hand(dismember);

        castPlanned(difficulty);

        cast(dismember);
        harness.assertLife(player1, 16);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({KrrikSonOfYawgmoth.class, Derelor.class, Swamp.class, Island.class})
    @DisplayName("Pays life for the Phyrexian mana a colored cost increase leaves no mana for")
    void paysPhyrexianManaWithLifeBesideColoredCostIncrease(Difficulty difficulty) {
        lands(3, Swamp::new);
        lands(3, Island::new);
        put(player1, new Derelor());
        KrrikSonOfYawgmoth krrik = new KrrikSonOfYawgmoth();
        hand(krrik);

        castPlanned(difficulty);

        // {4}{B/P}{B/P}{B/P} and Derelor's {B} from six lands: two symbols are paid with life.
        cast(krrik);
        harness.assertLife(player1, 16);
        assertThat(tappedLands()).isEqualTo(6);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({KrrikSonOfYawgmoth.class, Derelor.class, DiregrafGhoul.class})
    @DisplayName("Pays life for the black mana of both the mana cost and a cost increase when it has no mana")
    void paysColoredCostIncreaseWithLife(Difficulty difficulty) {
        put(player1, new KrrikSonOfYawgmoth());
        put(player1, new Derelor());
        DiregrafGhoul ghoul = new DiregrafGhoul();
        hand(ghoul);

        castPlanned(difficulty);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(ghoul.getId()));
        harness.assertLife(player1, 16);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Shock.class, CityOfBrass.class, GrizzlyBears.class})
    @DisplayName("Chooses the colour a land asks for while it pays, whose trigger waits until the spell is cast")
    void answersAManaColorWhilePaying(Difficulty difficulty) {
        lands(1, CityOfBrass::new);
        Permanent bears = put(player2, new GrizzlyBears());
        Shock shock = new Shock();
        hand(shock);

        castPlanned(difficulty);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(shock.getId());
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({DefilerOfVigor.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Doesn't cast a creature it could pay for only with its last life")
    void keepsItsLastLife(Difficulty difficulty) {
        lands(1, Forest::new);
        put(player1, new DefilerOfVigor());
        harness.setLife(player1, 2);
        hand(new GrizzlyBears());

        act(difficulty);

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 2);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Evangelize.class, Plains.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("Lets the opponent choose the creature of a spell that says so, then pays for the spell")
    void letsTheOpponentChoose(Difficulty difficulty) {
        lands(5, Plains::new);
        UUID bears = put(player2, new GrizzlyBears()).getId();
        put(player2, new HillGiant());
        Evangelize evangelize = new Evangelize();
        hand(evangelize);

        act(difficulty);
        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.stack).isEmpty();
        harness.handlePermanentChosen(player2, bears);
        act(difficulty);

        assertThat(cast(evangelize).getTargetId()).isEqualTo(bears);
        assertThat(cast(evangelize).getOpponentChosenTargetPlayerId()).isEqualTo(player2.getId());
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({ApexHawks.class, Plains.class})
    @DisplayName("Pays a multikicker as often as its mana allows, leaving none of it floating")
    void paysAMultikicker(Difficulty difficulty) {
        lands(7, Plains::new);
        ApexHawks hawks = new ApexHawks();
        hand(hawks);

        castPlanned(difficulty);

        cast(hawks);
        assertThat(tappedLands()).isEqualTo(7);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getId().equals(hawks.getId())).singleElement()
                .satisfies(permanent -> assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                        .isEqualTo(2));
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({PrimitiveJustice.class, Mountain.class, Ornithopter.class})
    @DisplayName("Pays for no further target of a removal spell when only its own permanent is left")
    void paysForNoTargetOfItsOwn(Difficulty difficulty) {
        lands(8, Mountain::new);
        Permanent own = put(player1, new Ornithopter());
        Permanent opposing = put(player2, new Ornithopter());
        PrimitiveJustice justice = new PrimitiveJustice();
        hand(justice);

        castPlanned(difficulty);

        cast(justice);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(own);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposing);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({DesolationGiant.class, PhyrexianAltar.class, Ornithopter.class, Mountain.class})
    @DisplayName("Casts a spell unkicked when only creatures it would have to sacrifice for mana pay the kicker")
    void leavesOutAKickerItCannotPay(Difficulty difficulty) {
        lands(4, Mountain::new);
        put(player1, new PhyrexianAltar());
        put(player1, new Ornithopter());
        put(player1, new Ornithopter());
        DesolationGiant giant = new DesolationGiant();
        hand(giant);

        castPlanned(difficulty);

        assertThat(cast(giant).isKicked()).isFalse();
        assertThat(tappedLands()).isEqualTo(4);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({DesolationGiant.class, Terrarion.class, Mountain.class, Island.class})
    @DisplayName("Pays a kicker with a mana ability that turns mana into other colors")
    void kicksWithConvertedMana(Difficulty difficulty) {
        lands(4, Mountain::new);
        lands(2, Island::new);
        put(player1, new Terrarion());
        DesolationGiant giant = new DesolationGiant();
        hand(giant);

        castPlanned(difficulty);

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getId().equals(giant.getId())).singleElement()
                .satisfies(entry -> assertThat(entry.isKicked()).isTrue());
        assertThat(tappedLands()).isEqualTo(6);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({SelflessSafewright.class, AshnodsAltar.class, GrizzlyBears.class, Plains.class, Forest.class})
    @DisplayName("Taps a creature for convoke rather than sacrifice it for mana")
    void convokesInsteadOfSacrificing(Difficulty difficulty) {
        lands(3, Plains::new);
        lands(1, Forest::new);
        put(player1, new AshnodsAltar());
        Permanent bears = put(player1, new GrizzlyBears());
        SelflessSafewright safewright = new SelflessSafewright();
        hand(safewright);

        castPlanned(difficulty);

        cast(safewright);
        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isTapped).hasSize(5);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({AgadeemsAwakening.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("Plays the land a modal double-faced card's mode stands for when its spell can't be paid for")
    void playsTheLandFaceItsModeChooses(Difficulty difficulty) {
        lands(1, Swamp::new);
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        AgadeemsAwakening awakening = new AgadeemsAwakening();
        hand(awakening);

        ai = create(difficulty);
        assertThat(ai.isSpellCastable(gd, awakening, ai.manaManager.buildVirtualManaPool(gd, player1.getId()))).isTrue();

        castPlanned(difficulty);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({FenHauler.class, SolRing.class, Ornithopter.class, Swamp.class})
    @DisplayName("Taps for improvise the artifact that makes no mana, so the other one's mana pays too")
    void improvisesWithTheArtifactThatMakesNoMana(Difficulty difficulty) {
        put(player1, new SolRing());
        put(player1, new Ornithopter());
        lands(4, Swamp::new);
        FenHauler hauler = new FenHauler();
        hand(hauler);

        castPlanned(difficulty);

        cast(hauler);
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({SilvergillAdept.class, InspiringStatuary.class, Island.class})
    @DisplayName("Taps an artifact for improvise to pay the mana side of an additional cost it can't pay otherwise")
    void improvisesForTheManaSideOfAnAdditionalCost(Difficulty difficulty) {
        put(player1, new InspiringStatuary());
        lands(4, Island::new);
        SilvergillAdept adept = new SilvergillAdept();
        hand(adept);

        castPlanned(difficulty);

        cast(adept);
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({SilvergillMentor.class, Trinisphere.class, Island.class})
    @DisplayName("Pays the mana it owes for beholding nothing under an opponent's minimum total cost")
    void paysForADeclinedBeholdUnderMinimumTotalCost(Difficulty difficulty) {
        put(player2, new Trinisphere());
        lands(4, Island::new);
        SilvergillMentor mentor = new SilvergillMentor();
        hand(mentor);

        castPlanned(difficulty);

        cast(mentor);
        assertThat(tappedLands()).isEqualTo(4);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({SoulbrightSeeker.class, InspiringStatuary.class, Mountain.class})
    @DisplayName("Taps an artifact for improvise to pay the mana it owes for beholding nothing")
    void improvisesForADeclinedBehold(Difficulty difficulty) {
        put(player1, new InspiringStatuary());
        lands(2, Mountain::new);
        SoulbrightSeeker seeker = new SoulbrightSeeker();
        hand(seeker);

        castPlanned(difficulty);

        cast(seeker);
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({SiegeWurm.class, LlanowarElves.class, Forest.class})
    @DisplayName("Doesn't begin a convoke spell only a creature tapped both for mana and for convoke could pay for")
    void skipsConvokeThatCountsACreatureTwice(Difficulty difficulty) {
        put(player1, new LlanowarElves()).setSummoningSick(false);
        lands(5, Forest::new);
        SiegeWurm wurm = new SiegeWurm();
        hand(wurm);

        ai = create(difficulty);

        assertThat(ai.isSpellCastable(gd, wurm, ai.manaManager.buildVirtualManaPool(gd, player1.getId()))).isFalse();
        lands(1, Forest::new);
        assertThat(ai.isSpellCastable(gd, wurm, ai.manaManager.buildVirtualManaPool(gd, player1.getId()))).isTrue();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({ShivanDragon.class, EvendoBrushrazer.class, Mountain.class})
    @DisplayName("Sacrifices a land it has tapped for mana to a mana ability that pays for its spell")
    void sacrificesATappedLandForMana(Difficulty difficulty) {
        put(player1, new EvendoBrushrazer()).setSummoningSick(false);
        lands(4, Mountain::new);
        ShivanDragon dragon = new ShivanDragon();
        hand(dragon);

        act(difficulty);

        assertThat(gd.stack).extracting(entry -> entry.getCard().getId()).contains(dragon.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({ShivanDragon.class, EvendoBrushrazer.class, Mountain.class})
    @DisplayName("Doesn't begin a spell that several mana abilities would have to sacrifice the same land for")
    void countsALandToSacrificeOnce(Difficulty difficulty) {
        for (int i = 0; i < 3; i++) {
            put(player1, new EvendoBrushrazer()).setSummoningSick(false);
        }
        lands(1, Mountain::new);
        ShivanDragon dragon = new ShivanDragon();
        hand(dragon);

        act(difficulty);

        assertThat(gd.playerHands.get(player1.getId())).contains(dragon);
        assertThat(tappedLands()).isZero();
        assertThat(gd.priorityPassedBy).contains(player1.getId());
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({DevastatingDreams.class, Mountain.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("Discards half its hand, not all of it, to a cost that discards X cards")
    void keepsHalfItsHand(Difficulty difficulty) {
        lands(2, Mountain::new);
        put(player2, new HillGiant());
        DevastatingDreams dreams = new DevastatingDreams();
        hand(dreams, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());

        castPlanned(difficulty);

        assertThat(cast(dreams).getXValue()).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({EliminateTheCompetition.class, Swamp.class, LlanowarElves.class, HillGiant.class})
    @DisplayName("Sacrifices one creature for one target to a cost whose number of creatures is X")
    void sacrificesOneForOne(Difficulty difficulty) {
        lands(5, Swamp::new);
        put(player1, new LlanowarElves());
        Permanent giant = put(player2, new HillGiant());
        EliminateTheCompetition eliminate = new EliminateTheCompetition();
        hand(eliminate);

        castPlanned(difficulty);

        cast(eliminate);
        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(giant);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({TrystansCommand.class, Swamp.class, Forest.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("Chooses the targets of both modes, graveyard cards for one and a creature for the other")
    void choosesTargetsForBothModes(Difficulty difficulty) {
        lands(3, Swamp::new);
        lands(3, Forest::new);
        Permanent giant = put(player2, new HillGiant());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        TrystansCommand command = new TrystansCommand();
        hand(command);

        castPlanned(difficulty);

        cast(command);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(giant);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({MarchOfSwirlingMist.class, Island.class, Divination.class, HillGiant.class})
    @DisplayName("Exiles a hand card for a greater X than its mana pays")
    void exilesAHandCardForX(Difficulty difficulty) {
        lands(1, Island::new);
        put(player2, new HillGiant());
        MarchOfSwirlingMist march = new MarchOfSwirlingMist();
        hand(march, new Divination());

        castPlanned(difficulty);

        assertThat(cast(march).getXValue()).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Shock.class, Mountain.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("Gives up a cast whose target is gone, without beginning it again until the board changes")
    void givesUpACastWithoutItsTarget(Difficulty difficulty) {
        lands(1, Mountain::new);
        Permanent bears = put(player2, new GrizzlyBears());
        Shock shock = new Shock();
        hand(shock);
        ai = create(difficulty);
        AiDecisionEngine.SpellCastingPlan plan = ai.buildSpellCastingPlan(gd, 0, null, false);
        assertThat(plan.targetId()).isEqualTo(bears.getId());
        gd.playerBattlefields.get(player2.getId()).remove(bears);

        assertThat(ai.beginPlannedCast(gd, plan)).isFalse();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(tappedLands()).isZero();
        assertThat(ai.wasGivenUp(gd, shock)).isTrue();

        put(player2, new HillGiant());
        assertThat(ai.wasGivenUp(gd, shock)).isFalse();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({DanceOfTheManse.class, Plains.class, Island.class, GrizzlyBears.class, Ornithopter.class})
    @DisplayName("Doesn't plan a spell that returns up to X cards when its graveyard has none for it")
    void doesNotReturnNothing(Difficulty difficulty) {
        lands(2, Plains::new);
        lands(2, Island::new);
        hand(new DanceOfTheManse());
        ai = create(difficulty);

        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        assertThat(ai.buildSpellCastingPlan(gd, 0, null, false)).isNull();

        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Ornithopter()));
        assertThat(ai.buildSpellCastingPlan(gd, 0, null, false).xValue()).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({EarthRumble.class, Forest.class, HillGiant.class, GrizzlyBears.class})
    @DisplayName("Casts a spell with its own target alone, leaving its reflexive ability's targets for later")
    void leavesReflexiveTargetsForLater(Difficulty difficulty) {
        lands(4, Forest::new);
        put(player1, new HillGiant());
        put(player2, new GrizzlyBears());
        EarthRumble rumble = new EarthRumble();
        hand(rumble);

        castPlanned(difficulty);
        answerPrompts();

        assertThat(cast(rumble).getTargetId()).isIn(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.LAND)).map(Permanent::getId).toList());
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({DeathPulse.class, Swamp.class, HillGiant.class, GrizzlyBears.class})
    @DisplayName("Casts a spell with one target when its cycling ability has a target of its own")
    void leavesCyclingTargetOut(Difficulty difficulty) {
        lands(4, Swamp::new);
        Permanent giant = put(player2, new HillGiant());
        put(player2, new GrizzlyBears());
        DeathPulse pulse = new DeathPulse();
        hand(pulse);

        castPlanned(difficulty);
        answerPrompts();

        assertThat(cast(pulse).getTargetId()).isEqualTo(giant.getId());
    }

    private void answerPrompts() {
        for (int i = 0; i < 20 && gd.interaction.activeInteraction() != null; i++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
    }

    @Test
    @CardUsed({HulksThunderclap.class, HillGiant.class, GrizzlyBears.class, SolRing.class, Forest.class})
    @DisplayName("Hulk's Thunderclap is cast without its destruction target when no Gamma can be beheld")
    void castsHulksThunderclapWithoutBeholding() {
        hand(new HulksThunderclap());
        lands(2, Forest::new);
        put(player1, new HillGiant());
        put(player2, new GrizzlyBears());
        Permanent ring = put(player2, new SolRing());

        act(Difficulty.EASY);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isInstanceOf(HulksThunderclap.class);
            assertThat(entry.getTargetIds()).hasSize(2).doesNotContain(ring.getId());
        });
    }

    @Test
    @CardUsed({HulksThunderclap.class, GammaGrotesque.class, GrizzlyBears.class, SolRing.class, Forest.class})
    @DisplayName("Hulk's Thunderclap beholding a Gamma also targets the opponent's artifact")
    void castsHulksThunderclapBeholdingGamma() {
        hand(new HulksThunderclap());
        lands(2, Forest::new);
        put(player1, new GammaGrotesque());
        put(player2, new GrizzlyBears());
        Permanent ring = put(player2, new SolRing());

        act(Difficulty.EASY);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.isBeholdCostPaid()).isTrue();
            assertThat(entry.getTargetIds()).hasSize(3).last().isEqualTo(ring.getId());
        });
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({HillGiant.class, Mountain.class, EvilPresence.class, ImprisonedInTheMoon.class})
    @DisplayName("Pays with the colorless mana of a land made a Swamp that lost its abilities")
    void paysWithImprisonedLandMadeASwamp(Difficulty difficulty) {
        imprisonedSwamp();
        lands(3, Mountain::new);
        HillGiant giant = new HillGiant();
        hand(giant);

        castPlanned(difficulty);

        cast(giant);
        assertThat(tappedLands()).isEqualTo(4);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({DeathPulse.class, Mountain.class, Swamp.class, EvilPresence.class, ImprisonedInTheMoon.class,
            GrizzlyBears.class})
    @DisplayName("Doesn't count on black mana from a land made a Swamp that lost its abilities")
    void countsNoBlackManaFromImprisonedLandMadeASwamp(Difficulty difficulty) {
        imprisonedSwamp();
        lands(1, Swamp::new);
        lands(2, Mountain::new);
        put(player2, new GrizzlyBears());
        hand(new DeathPulse());

        act(difficulty);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(tappedLands()).isZero();
    }

    private void imprisonedSwamp() {
        Permanent land = put(player1, new Mountain());
        put(player2, new EvilPresence()).setAttachedTo(land.getId());
        put(player2, new ImprisonedInTheMoon()).setAttachedTo(land.getId());
    }
}
