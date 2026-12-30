package com.github.laxika.magicalvibes.ai.cost;

import com.github.laxika.magicalvibes.cards.t.TreasonousOgre;
import com.github.laxika.magicalvibes.cards.b.BondOfAgony;
import com.github.laxika.magicalvibes.cards.d.DargoTheShipwrecker;
import com.github.laxika.magicalvibes.cards.g.GlitteringStockpile;
import com.github.laxika.magicalvibes.cards.b.BoomBust;
import com.github.laxika.magicalvibes.cards.g.GlassworksShatteredYard;
import com.github.laxika.magicalvibes.cards.c.CompositeGolem;
import com.github.laxika.magicalvibes.cards.d.DeadlyDispute;
import com.github.laxika.magicalvibes.cards.m.MirroredLotus;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SupremeVerdict;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.k.KillianInkDuelist;
import com.github.laxika.magicalvibes.cards.m.Manalith;
import com.github.laxika.magicalvibes.cards.s.SoulBurn;
import com.github.laxika.magicalvibes.cards.b.BetrayalOfFlesh;
import com.github.laxika.magicalvibes.cards.c.CollectiveEffort;
import com.github.laxika.magicalvibes.cards.m.MoxSapphire;
import com.github.laxika.magicalvibes.cards.d.DisruptionProtocol;
import com.github.laxika.magicalvibes.cards.b.BasalSliver;
import com.github.laxika.magicalvibes.cards.b.BasalThrull;
import com.github.laxika.magicalvibes.cards.n.NeverReturn;
import com.github.laxika.magicalvibes.cards.k.KazuulsFury;
import com.github.laxika.magicalvibes.cards.r.Reshape;
import com.github.laxika.magicalvibes.cards.d.DemandAnswers;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.s.ShrapnelBlast;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.u.UlalekFusedAtrocity;
import com.github.laxika.magicalvibes.cards.c.CovetedJewel;
import com.github.laxika.magicalvibes.cards.c.CorrosiveGale;
import com.github.laxika.magicalvibes.cards.p.PorcelainLegionnaire;
import com.github.laxika.magicalvibes.ai.AiManaManager;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.b.BaneslayerAngel;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.d.DefilerOfVigor;
import com.github.laxika.magicalvibes.cards.f.FenHauler;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JodahArchmageEternal;
import com.github.laxika.magicalvibes.cards.k.KrosanCloudscraper;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LightUpTheStage;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMultitudes;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.o.ObeliskOfEsper;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Which cost an AI pays for a cast")
class CastCostChoiceTest extends BaseCardTest {

    private CastCostChoice choice;
    private AiManaManager manaManager;

    @BeforeEach
    void mainPhase() {
        var gameQueryService = harness.getGameQueryService();
        var availability = GameTestEngineContext.get().getBean(GameActionAvailabilityService.class);
        manaManager = new AiManaManager(gameQueryService, availability.potentialManaService(),
                availability.manaSpendRules());
        choice = new CastCostChoice(gameQueryService, availability, harness.getCastingCostService(),
                new AiCostPlanner(gameQueryService, harness.getCastingCostService(), manaManager,
                        CostValuation.byValue(null)), false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Is the mana cost whenever that can be paid, whatever other cost the card has")
    @CardUsed({Mulldrifter.class})
    void manaCostFirst() {
        assertThat(costOf(new Mulldrifter(), mana(ManaColor.BLUE, 5))).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is none when only evoking the creature could be paid for")
    @CardUsed({Mulldrifter.class})
    void declinesEvoke() {
        assertThat(costOf(new Mulldrifter(), mana(ManaColor.BLUE, 3))).isEmpty();
    }

    @Test
    @DisplayName("Is none when only a face-down cast could be paid for")
    @CardUsed({KrosanCloudscraper.class})
    void declinesMorph() {
        assertThat(costOf(new KrosanCloudscraper(), mana(ManaColor.GREEN, 3))).isEmpty();
    }

    @Test
    @DisplayName("Is a permanent's alternative mana cost when the spell's own can't be paid")
    @CardUsed({JodahArchmageEternal.class, BaneslayerAngel.class})
    void namesAPermanentsCost() {
        Permanent jodah = harness.addToBattlefieldAndReturn(player1, new JodahArchmageEternal());
        ManaPool wubrg = new ManaPool();
        ManaColor.COLORS.forEach(color -> wubrg.add(color, 1));

        assertThat(costOf(new BaneslayerAngel(), wubrg)).contains(
                new CastCostChoice.PaidCost(HandAlternativeCost.permanentCostId(jodah.getId())));
    }

    @Test
    @DisplayName("Never counts on the AI's last life for the mana a permanent takes life instead of")
    @CardUsed({DefilerOfVigor.class, GrizzlyBears.class})
    void keepsTheLastLife() {
        harness.addToBattlefield(player1, new DefilerOfVigor());

        harness.setLife(player1, 3);
        assertThat(costOf(new GrizzlyBears(), mana(ManaColor.GREEN, 1))).isPresent();

        harness.setLife(player1, 2);
        assertThat(costOf(new GrizzlyBears(), mana(ManaColor.GREEN, 1))).isEmpty();
        assertThat(costOf(new GrizzlyBears(), mana(ManaColor.GREEN, 2))).isPresent();
    }

    @Test
    @DisplayName("Is no alternative cost for a spell with X, which would make X 0")
    @CardUsed({JodahArchmageEternal.class, Blaze.class})
    void namesNoneForX() {
        harness.addToBattlefield(player1, new JodahArchmageEternal());
        ManaPool pool = new ManaPool();
        List.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.GREEN).forEach(color -> pool.add(color, 1));

        assertThat(costOf(new Blaze(), pool)).isEmpty();
    }

    @Test
    @DisplayName("Is a spectacle cost only once an opponent lost life this turn")
    @CardUsed({LightUpTheStage.class, Shock.class})
    void namesSpectacle() {
        ManaPool red = mana(ManaColor.RED, 1);
        assertThat(costOf(new LightUpTheStage(), red)).isEmpty();

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(costOf(new LightUpTheStage(), red))
                .contains(new CastCostChoice.PaidCost(HandAlternativeCost.PRINTED_ID));
    }

    @Test
    @DisplayName("Never counts on the AI's last life for Phyrexian mana, nor its greatest X on it")
    @CardUsed({PorcelainLegionnaire.class, CorrosiveGale.class, Forest.class})
    void paysPhyrexianManaWithLifeToSpare() {
        for (int forest = 0; forest < 3; forest++) {
            harness.addToBattlefield(player1, new Forest());
        }
        CastCandidate gale = new CastCandidate(player1.getId(), new CorrosiveGale(), Zone.HAND);

        harness.setLife(player1, 2);
        assertThat(costOf(new PorcelainLegionnaire(), ownMana())).isEmpty();
        assertThat(choice.greatestX(gd, gale, CastRequest.builder().build(), ownMana())).hasValue(2);

        harness.setLife(player1, 3);
        assertThat(costOf(new PorcelainLegionnaire(), ownMana())).contains(new CastCostChoice.PaidCost(null));
        assertThat(choice.greatestX(gd, gale, CastRequest.builder().build(), ownMana())).hasValue(3);
    }

    @Test
    @DisplayName("Is none when only a source giving the mana of two of its options at once could pay")
    @CardUsed({UlalekFusedAtrocity.class, CovetedJewel.class, Forest.class, Island.class, Mountain.class, Swamp.class})
    void countsASourceForOneOfItsOptions() {
        harness.addToBattlefield(player1, new CovetedJewel());
        for (int land = 0; land < 5; land++) {
            harness.addToBattlefield(player1, new Forest());
        }
        harness.addToBattlefield(player1, new Swamp());
        assertThat(costOf(new UlalekFusedAtrocity(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Mountain());
        assertThat(costOf(new UlalekFusedAtrocity(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Counts a source for one of its options for a spell without targets while spells with targets cost less")
    @CardUsed({UlalekFusedAtrocity.class, SupremeVerdict.class, KillianInkDuelist.class, Manalith.class, Forest.class,
            Island.class, Mountain.class, Plains.class})
    void countsASourceForOneOfItsOptionsBesideTargetingReduction() {
        harness.addToBattlefield(player1, new KillianInkDuelist());
        List.of(new Manalith(), new Plains(), new Forest(), new Mountain())
                .forEach(source -> harness.addToBattlefield(player1, source));
        assertThat(costOf(new SupremeVerdict(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new Forest());
        assertThat(costOf(new UlalekFusedAtrocity(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new Island());
        assertThat(costOf(new SupremeVerdict(), ownMana())).contains(new CastCostChoice.PaidCost(null));
        assertThat(costOf(new UlalekFusedAtrocity(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is the mana cost of an Aura that only a reduction for its target makes payable")
    @CardUsed({Pacifism.class, KillianInkDuelist.class, Manalith.class})
    void keepsATargetingReductionOpenForAnAura() {
        harness.addToBattlefield(player1, new Manalith());
        assertThat(costOf(new Pacifism(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new KillianInkDuelist());
        assertThat(costOf(new Pacifism(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is none when a cost could only tap an artifact the mana needs, unless mana can pay it instead")
    @CardUsed({DisruptionProtocol.class, MoxSapphire.class, Island.class, Forest.class})
    void tapsNoArtifactItsManaNeeds() {
        harness.addToBattlefield(player1, new MoxSapphire());
        harness.addToBattlefield(player1, new Island());
        assertThat(costOf(new DisruptionProtocol(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new Forest());
        assertThat(costOf(new DisruptionProtocol(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is the mana cost of a modal spell whose modes aren't chosen, though more modes would tap or sacrifice")
    @CardUsed({CollectiveEffort.class, BetrayalOfFlesh.class, GrizzlyBears.class, LotusPetal.class, Plains.class,
            Swamp.class})
    void modesNotChosenOweNoEscalateOrEntwine() {
        for (int land = 0; land < 3; land++) {
            harness.addToBattlefield(player1, new Plains());
        }
        assertThat(costOf(new CollectiveEffort(), ownMana())).contains(new CastCostChoice.PaidCost(null));

        harness.addToBattlefield(player1, new LotusPetal());
        for (int land = 0; land < 3; land++) {
            harness.addToBattlefield(player1, new Swamp());
        }
        harness.addToBattlefield(player2, new GrizzlyBears());
        assertThat(costOf(new BetrayalOfFlesh(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is none when only an artifact tapped both for mana and for improvise could pay")
    @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
    void tapsNoArtifactTwice() {
        harness.addToBattlefield(player1, new ObeliskOfEsper());
        for (int swamp = 0; swamp < 5; swamp++) {
            harness.addToBattlefield(player1, new Swamp());
        }
        assertThat(costOf(new FenHauler(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new Swamp());
        assertThat(costOf(new FenHauler(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is none when a cost could only sacrifice an artifact that sacrifices itself for mana the spell needs")
    @CardUsed({ShrapnelBlast.class, LotusPetal.class, Mountain.class})
    void sacrificesNoManaSourceTwice() {
        harness.addToBattlefield(player1, new LotusPetal());
        harness.addToBattlefield(player1, new LotusPetal());
        assertThat(costOf(new ShrapnelBlast(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new Mountain());
        assertThat(costOf(new ShrapnelBlast(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is none when a cost could only sacrifice an artifact that exiles itself for mana the spell needs")
    @CardUsed({DeadlyDispute.class, MirroredLotus.class, Ornithopter.class})
    void sacrificesNoManaSourceThatExilesItself() {
        harness.addToBattlefield(player1, new MirroredLotus());
        assertThat(costOf(new DeadlyDispute(), ownMana())).isEmpty();

        harness.addToBattlefield(player1, new Ornithopter());
        assertThat(costOf(new DeadlyDispute(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Weighs a creature given up for a Room's mana against the half being cast, not the whole card")
    @CardUsed({GlassworksShatteredYard.class, CompositeGolem.class, Mountain.class})
    void weighsManaAgainstTheRoomHalfCast() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new CompositeGolem());
        CastCandidate room = new CastCandidate(player1.getId(), new GlassworksShatteredYard(), Zone.HAND);
        CastRequest firstDoor = CastRequest.builder().xValue(0).build();
        CastRequest secondDoor = CastRequest.builder().xValue(1).build();
        assertThat(choice.ofAnnounced(gd, room, firstDoor, ownCastMana())).isEmpty();
        assertThat(choice.ofAnnounced(gd, room, secondDoor, ownCastMana())).isEmpty();

        harness.addToBattlefield(player1, new Mountain());
        assertThat(choice.ofAnnounced(gd, room, firstDoor, ownCastMana())).contains(new CastCostChoice.PaidCost(null));
        assertThat(choice.ofAnnounced(gd, room, secondDoor, ownCastMana())).isEmpty();
    }

    @Test
    @DisplayName("Weighs a creature given up for a split card's mana against the half being cast, not the whole card")
    @CardUsed({BoomBust.class, CompositeGolem.class, Mountain.class})
    void weighsManaAgainstTheSplitHalfCast() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new CompositeGolem());
        CastCandidate boomBust = new CastCandidate(player1.getId(), new BoomBust(), Zone.HAND);
        CastRequest boom = CastRequest.builder().xValue(0).build();
        assertThat(choice.ofAnnounced(gd, boomBust, boom, ownCastMana())).isEmpty();

        harness.addToBattlefield(player1, new Mountain());
        assertThat(choice.ofAnnounced(gd, boomBust, boom, ownCastMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is none when the only artifact that could reduce the cost sacrifices itself for mana the rest needs")
    @CardUsed({DargoTheShipwrecker.class, LotusPetal.class, GlitteringStockpile.class, Mountain.class})
    void reducesNoCostWithAManaSourceItNeeds() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        harness.addToBattlefield(player1, new LotusPetal());
        assertThat(costOf(new DargoTheShipwrecker(), ownCastMana())).isEmpty();

        gd.playerBattlefields.get(player1.getId()).clear();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        harness.addToBattlefield(player1, new GlitteringStockpile());
        assertThat(costOf(new DargoTheShipwrecker(), ownCastMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Is none when a mode's cost could only sacrifice a creature that sacrifices itself for needed mana")
    @CardUsed({KazuulsFury.class, BasalThrull.class, GrizzlyBears.class, Mountain.class})
    void sacrificesNoManaSourceTwiceForAModesCost() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefieldAndReturn(player1, new BasalThrull()).setSummoningSick(false);
        CastCandidate fury = new CastCandidate(player1.getId(), new KazuulsFury(), Zone.HAND);
        CastRequest spellFace = CastRequest.builder().xValue(0).targetId(player2.getId()).build();
        assertThat(choice.ofAnnounced(gd, fury, spellFace, ownMana())).isEmpty();

        harness.addToBattlefield(player1, new GrizzlyBears());
        assertThat(choice.ofAnnounced(gd, fury, spellFace, ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Counts the mana of an artifact that stays when tapped for it, though a cost then sacrifices it")
    @CardUsed({ShrapnelBlast.class, MindStone.class, Mountain.class})
    void sacrificesATappedManaSource() {
        harness.addToBattlefield(player1, new MindStone());
        harness.addToBattlefield(player1, new Mountain());

        assertThat(costOf(new ShrapnelBlast(), ownMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Judges a discard or sacrifice cost by whichever side can be paid")
    @CardUsed({DemandAnswers.class, LotusPetal.class, Shock.class})
    void judgesEachSideOfAnAnyOfCost() {
        harness.addToBattlefield(player1, new LotusPetal());
        harness.addToBattlefield(player1, new LotusPetal());
        assertThat(costOf(new DemandAnswers(), ownMana())).isEmpty();

        Card answers = new DemandAnswers();
        harness.setHand(player1, List.of(answers, new Shock()));
        assertThat(choice.beforeChoices(gd, new CastCandidate(player1.getId(), answers, Zone.HAND), ownMana(), 0))
                .contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("The greatest X leaves out the mana of the artifact the spell's cost sacrifices")
    @CardUsed({Reshape.class, LotusPetal.class, Island.class})
    void greatestXSparesTheSacrificedManaSource() {
        harness.addToBattlefield(player1, new LotusPetal());
        for (int island = 0; island < 3; island++) {
            harness.addToBattlefield(player1, new Island());
        }
        CastCandidate reshape = new CastCandidate(player1.getId(), new Reshape(), Zone.HAND);
        harness.setHand(player1, List.of(reshape.face()));

        assertThat(choice.greatestX(gd, reshape, CastRequest.builder().build(), ownMana())).hasValue(1);
    }

    @Test
    @DisplayName("The greatest X counts a creature for its mana or for convoke, not for both")
    @CardUsed({MarchOfTheMultitudes.class, LlanowarElves.class, Forest.class, Plains.class})
    void greatestXTapsNoCreatureTwice() {
        harness.addToBattlefieldAndReturn(player1, new LlanowarElves()).setSummoningSick(false);
        List.of(new Forest(), new Plains(), new Plains()).forEach(land -> harness.addToBattlefield(player1, land));
        CastCandidate march = new CastCandidate(player1.getId(), new MarchOfTheMultitudes(), Zone.HAND);
        harness.setHand(player1, List.of(march.face()));

        assertThat(choice.greatestX(gd, march, CastRequest.builder().build(), ownMana())).hasValue(1);
    }

    @Test
    @DisplayName("The search begins the same cast naming the same cost, and the cast is made")
    @CardUsed({JodahArchmageEternal.class, BaneslayerAngel.class})
    void searchNamesTheCost() {
        Permanent jodah = harness.addToBattlefieldAndReturn(player1, new JodahArchmageEternal());
        Card angel = new BaneslayerAngel();
        harness.setHand(player1, List.of(angel));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        var simulator = HeadlessSimulationContext.getSimulator();
        var begin = new SimulationAction.BeginCast(0, null, null,
                HandAlternativeCost.permanentCostId(jodah.getId()));

        assertThat(simulator.getLegalActions(gd, player1.getId())).contains(begin);
        simulator.applyAction(gd, player1.getId(), begin);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private Optional<CastCostChoice.PaidCost> costOf(Card card, ManaPool pool) {
        harness.setHand(player1, List.of(card));
        return choice.beforeChoices(gd, new CastCandidate(player1.getId(), card, Zone.HAND), pool, 0);
    }

    private ManaPool ownMana() {
        return manaManager.buildVirtualManaPool(gd, player1.getId());
    }

    private ManaPool ownCastMana() {
        return manaManager.buildVirtualManaPoolForCast(gd, player1.getId());
    }

    private static ManaPool mana(ManaColor color, int amount) {
        ManaPool pool = new ManaPool();
        pool.add(color, amount);
        return pool;
    }

    @Test
    @DisplayName("The greatest X counts only sources of the colors that may pay it, each once")
    @CardUsed({SoulBurn.class, Manalith.class, Swamp.class, Plains.class})
    void greatestXOfRestrictedColors() {
        List.of(new Swamp(), new Swamp(), new Plains(), new Plains(), new Plains(), new Manalith(), new Manalith())
                .forEach(source -> harness.addToBattlefield(player1, source));
        CastCandidate soulBurn = new CastCandidate(player1.getId(), new SoulBurn(), Zone.HAND);
        harness.setHand(player1, List.of(soulBurn.face()));

        assertThat(choice.greatestX(gd, soulBurn, CastRequest.builder().build(), ownMana())).hasValue(3);
        assertThat(choice.ofAnnounced(gd, soulBurn, CastRequest.builder().xValue(3).build(), ownMana())).isPresent();
        assertThat(choice.ofAnnounced(gd, soulBurn, CastRequest.builder().xValue(4).build(), ownMana())).isEmpty();
    }

    @Test
    @DisplayName("Never counts on life for mana that a spell's own cost of X life needs")
    @CardUsed({BondOfAgony.class, Swamp.class, TreasonousOgre.class})
    void greatestXLeavesLifeForItsOwnCost() {
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new TreasonousOgre());
        CastCandidate bond = new CastCandidate(player1.getId(), new BondOfAgony(), Zone.HAND);

        // Each {R} for X takes 3 life beside the 1 life X itself does.
        harness.setLife(player1, 9);
        assertThat(choice.greatestX(gd, bond, CastRequest.builder().build(), ownCastMana())).hasValue(2);
        assertThat(choice.ofAnnounced(gd, bond, CastRequest.builder().xValue(3).build(), ownCastMana())).isEmpty();

        harness.setLife(player1, 8);
        assertThat(choice.greatestX(gd, bond, CastRequest.builder().build(), ownCastMana())).hasValue(1);

        harness.setLife(player1, 4);
        assertThat(choice.greatestX(gd, bond, CastRequest.builder().build(), ownCastMana())).hasValue(0);
    }

    @Test
    @DisplayName("Never counts the same life for a mana ability and a Phyrexian symbol")
    @CardUsed({PorcelainLegionnaire.class, TreasonousOgre.class})
    void phyrexianLifeIsNotSpentOnManaToo() {
        harness.addToBattlefield(player1, new TreasonousOgre());

        harness.setLife(player1, 8);
        assertThat(costOf(new PorcelainLegionnaire(), ownCastMana())).isEmpty();

        harness.setLife(player1, 9);
        assertThat(costOf(new PorcelainLegionnaire(), ownCastMana())).contains(new CastCostChoice.PaidCost(null));
    }

    @Test
    @DisplayName("Weighs a creature given up for mana against the aftermath card's half being cast, not both halves")
    @CardUsed({NeverReturn.class, BasalSliver.class, Forest.class, Swamp.class})
    void aftermathCardIsWorthTheHalfCast() {
        Permanent sliver = harness.addToBattlefieldAndReturn(player1, new BasalSliver());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Forest());
        CastCandidate never = new CastCandidate(player1.getId(), new NeverReturn(), Zone.HAND);
        CastRequest atSliver = CastRequest.builder().targetId(sliver.getId()).build();

        assertThat(costOf(never.face(), ownCastMana())).isEmpty();
        assertThat(choice.ofAnnounced(gd, never, atSliver, ownCastMana())).isEmpty();

        harness.addToBattlefield(player1, new Swamp());
        assertThat(costOf(never.face(), ownCastMana())).contains(new CastCostChoice.PaidCost(null));
        assertThat(choice.ofAnnounced(gd, never, atSliver, ownCastMana()))
                .contains(new CastCostChoice.PaidCost(null));
    }
}
