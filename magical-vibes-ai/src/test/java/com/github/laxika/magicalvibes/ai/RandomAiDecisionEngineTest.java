package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.t.TerrorOfThePeaks;
import com.github.laxika.magicalvibes.cards.g.GlimpseTheCore;
import com.github.laxika.magicalvibes.cards.k.KillianInkDuelist;
import com.github.laxika.magicalvibes.cards.t.TalismanOfUnity;
import com.github.laxika.magicalvibes.cards.d.DimirSignet;
import com.github.laxika.magicalvibes.cards.d.DuelForDominance;
import com.github.laxika.magicalvibes.cards.k.KrrikSonOfYawgmoth;
import com.github.laxika.magicalvibes.cards.s.SilvergillMentor;
import com.github.laxika.magicalvibes.cards.w.WebOfLifeAndDestiny;
import com.github.laxika.magicalvibes.cards.w.WallOfRoots;
import com.github.laxika.magicalvibes.cards.p.PeriBrown;
import com.github.laxika.magicalvibes.cards.a.ArcumsAstrolabe;
import com.github.laxika.magicalvibes.cards.l.LeylineOfSanctity;
import com.github.laxika.magicalvibes.cards.f.FlamesOfTheFirebrand;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import com.github.laxika.magicalvibes.model.effect.GrantConvokeToNextSpellThisTurnEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.cards.f.FlockchaserPhantom;
import com.github.laxika.magicalvibes.cards.f.Farmstead;
import com.github.laxika.magicalvibes.cards.v.VizierOfTheMenagerie;
import com.github.laxika.magicalvibes.cards.i.IcehideGolem;
import com.github.laxika.magicalvibes.cards.t.TreasonousOgre;
import com.github.laxika.magicalvibes.cards.t.Trinisphere;
import com.github.laxika.magicalvibes.cards.b.BasalSliver;
import com.github.laxika.magicalvibes.cards.b.BondOfAgony;
import com.github.laxika.magicalvibes.cards.n.NeverReturn;
import com.github.laxika.magicalvibes.cards.d.DargoTheShipwrecker;
import com.github.laxika.magicalvibes.cards.g.GlitteringStockpile;
import com.github.laxika.magicalvibes.cards.g.GlassworksShatteredYard;
import com.github.laxika.magicalvibes.cards.c.CometStorm;
import com.github.laxika.magicalvibes.cards.c.CompositeGolem;
import com.github.laxika.magicalvibes.cards.d.DeadlyDispute;
import com.github.laxika.magicalvibes.cards.m.MirroredLotus;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.m.MistmeadowSkulk;
import com.github.laxika.magicalvibes.cards.w.WinterBlast;
import com.github.laxika.magicalvibes.cards.u.UrnOfGodfire;
import com.github.laxika.magicalvibes.cards.u.UnstableMutation;
import com.github.laxika.magicalvibes.cards.c.CollisionColossus;
import com.github.laxika.magicalvibes.cards.t.TeferiMageOfZhalfir;
import com.github.laxika.magicalvibes.cards.t.TalismanOfConviction;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.h.HullbreakerHorror;
import com.github.laxika.magicalvibes.cards.s.SylvanScrying;
import com.github.laxika.magicalvibes.cards.f.Fabricate;
import com.github.laxika.magicalvibes.cards.s.SpellweaverHelix;
import com.github.laxika.magicalvibes.cards.a.Attrition;
import com.github.laxika.magicalvibes.cards.g.GruulSignet;
import com.github.laxika.magicalvibes.cards.i.InspiringStatuary;
import com.github.laxika.magicalvibes.cards.w.WaterWhip;
import com.github.laxika.magicalvibes.cards.t.TurntimberBasilisk;
import com.github.laxika.magicalvibes.cards.o.OrzhovSignet;
import com.github.laxika.magicalvibes.cards.m.Meekstone;
import com.github.laxika.magicalvibes.cards.m.MageTowerReferee;
import com.github.laxika.magicalvibes.cards.p.PrismaticLens;
import com.github.laxika.magicalvibes.cards.s.StrongBack;
import com.github.laxika.magicalvibes.cards.u.UlalekFusedAtrocity;
import com.github.laxika.magicalvibes.cards.a.AvatarOfMight;
import com.github.laxika.magicalvibes.cards.p.PreyUpon;
import com.github.laxika.magicalvibes.cards.s.SkyDiamond;
import com.github.laxika.magicalvibes.cards.b.BenevolentRiverSpirit;
import com.github.laxika.magicalvibes.cards.l.LivingLands;
import com.github.laxika.magicalvibes.cards.c.CrashingWave;
import com.github.laxika.magicalvibes.cards.s.SpoilsOfWar;
import com.github.laxika.magicalvibes.cards.h.HogaakArisenNecropolis;
import com.github.laxika.magicalvibes.cards.l.LodestoneGolem;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.c.CollectiveEffort;
import com.github.laxika.magicalvibes.cards.f.FearOfExposure;
import com.github.laxika.magicalvibes.cards.p.PulseOfLlanowar;
import com.github.laxika.magicalvibes.cards.p.Panharmonicon;
import com.github.laxika.magicalvibes.cards.k.KataraWaterTribesHope;
import com.github.laxika.magicalvibes.cards.k.KazuulsCliffs;
import com.github.laxika.magicalvibes.cards.k.KazuulsFury;
import com.github.laxika.magicalvibes.cards.s.ShrapnelBlast;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.s.SinisterWaltz;
import com.github.laxika.magicalvibes.cards.t.ThwartTheGrave;
import com.github.laxika.magicalvibes.cards.m.MarchOfOtherworldlyLight;
import com.github.laxika.magicalvibes.cards.m.MarchOfBurgeoningLife;
import com.github.laxika.magicalvibes.cards.v.VectisGloves;
import com.github.laxika.magicalvibes.cards.d.DiamondLion;
import com.github.laxika.magicalvibes.cards.f.Forcefield;
import com.github.laxika.magicalvibes.cards.s.SearingBlaze;
import com.github.laxika.magicalvibes.cards.w.WhiteLotusTile;
import com.github.laxika.magicalvibes.cards.l.LongstalkBrawl;
import com.github.laxika.magicalvibes.cards.s.SublimeEpiphany;
import com.github.laxika.magicalvibes.cards.k.Kianne;
import com.github.laxika.magicalvibes.cards.s.SpikefieldCave;
import com.github.laxika.magicalvibes.cards.s.SpikefieldHazard;
import com.github.laxika.magicalvibes.cards.t.TasigurTheGoldenFang;
import com.github.laxika.magicalvibes.cards.r.RakdosSignet;
import com.github.laxika.magicalvibes.cards.h.HeirloomEpic;
import com.github.laxika.magicalvibes.cards.a.ApostlesBlessing;
import com.github.laxika.magicalvibes.cards.p.PelakkaPredation;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AllSunsDawn;
import com.github.laxika.magicalvibes.cards.o.ObeliskOfEsper;
import com.github.laxika.magicalvibes.cards.f.FenHauler;
import com.github.laxika.magicalvibes.cards.g.GraftedGrowth;
import com.github.laxika.magicalvibes.cards.d.DrownInDreams;
import com.github.laxika.magicalvibes.cards.d.DoomsdayConfluence;

import com.github.laxika.magicalvibes.cards.a.ArmoredPegasus;
import com.github.laxika.magicalvibes.cards.a.AwesomePresence;
import com.github.laxika.magicalvibes.cards.a.AfterlifeFromTheLoam;
import com.github.laxika.magicalvibes.cards.a.AlphaAuthority;
import com.github.laxika.magicalvibes.cards.a.AbandonHope;
import com.github.laxika.magicalvibes.cards.a.AladdinsRing;
import com.github.laxika.magicalvibes.cards.b.BackFromTheBrink;
import com.github.laxika.magicalvibes.cards.b.BalmOfRestoration;
import com.github.laxika.magicalvibes.cards.b.BairdStewardOfArgive;
import com.github.laxika.magicalvibes.cards.c.Confiscate;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.c.ChokingVines;
import com.github.laxika.magicalvibes.cards.c.Cooperation;
import com.github.laxika.magicalvibes.cards.c.Corpseweft;
import com.github.laxika.magicalvibes.cards.c.CradleClearcutter;
import com.github.laxika.magicalvibes.cards.c.CulturalExchange;
import com.github.laxika.magicalvibes.cards.d.DigThroughTime;
import com.github.laxika.magicalvibes.cards.d.DerangedAssistant;
import com.github.laxika.magicalvibes.cards.d.Derelor;
import com.github.laxika.magicalvibes.cards.d.DeathsDuet;
import com.github.laxika.magicalvibes.cards.d.DuelingGrounds;
import com.github.laxika.magicalvibes.cards.d.DauthiMercenary;
import com.github.laxika.magicalvibes.cards.d.DampingSphere;
import com.github.laxika.magicalvibes.cards.d.Dominate;
import com.github.laxika.magicalvibes.cards.d.Drought;
import com.github.laxika.magicalvibes.cards.e.EnragingLicid;
import com.github.laxika.magicalvibes.cards.e.Errantry;
import com.github.laxika.magicalvibes.cards.e.Evangelize;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FaithOfTheDevoted;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.FieryJustice;
import com.github.laxika.magicalvibes.cards.f.FinaleOfPromise;
import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.cards.w.WaxmaneBaku;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GoblinBarrage;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.h.HeartlessSummoning;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.Hipparion;
import com.github.laxika.magicalvibes.cards.h.HollowWarrior;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.h.HulksThunderclap;
import com.github.laxika.magicalvibes.cards.i.Indicate;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.IslandSanctuary;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.d.DefenseGrid;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.j.JwariDisruption;
import com.github.laxika.magicalvibes.cards.j.JacesSanctum;
import com.github.laxika.magicalvibes.cards.k.KjeldoranRoyalGuard;
import com.github.laxika.magicalvibes.cards.l.LavaAxe;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.l.LivingInferno;
import com.github.laxika.magicalvibes.cards.l.LonghornSharpshooter;
import com.github.laxika.magicalvibes.cards.l.LuminousRebuke;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LilianasIndignation;
import com.github.laxika.magicalvibes.cards.l.Lure;
import com.github.laxika.magicalvibes.cards.m.MagneticWeb;
import com.github.laxika.magicalvibes.cards.m.Mathemagics;
import com.github.laxika.magicalvibes.cards.m.MagmaOpus;
import com.github.laxika.magicalvibes.cards.m.MasumaroFirstToLive;
import com.github.laxika.magicalvibes.cards.m.Mindslaver;
import com.github.laxika.magicalvibes.cards.m.MishrasBauble;
import com.github.laxika.magicalvibes.cards.m.MogissMarauder;
import com.github.laxika.magicalvibes.cards.m.MoorlandRescuer;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.m.MultanisHarmony;
import com.github.laxika.magicalvibes.cards.m.MysteriousStranger;
import com.github.laxika.magicalvibes.cards.n.NahirisWarcrafting;
import com.github.laxika.magicalvibes.cards.o.Okk;
import com.github.laxika.magicalvibes.cards.o.OpenTheWay;
import com.github.laxika.magicalvibes.cards.o.Opportunity;
import com.github.laxika.magicalvibes.cards.o.OrcishConscripts;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.o.OverlaidTerrain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PullFromTheDeep;
import com.github.laxika.magicalvibes.cards.p.PhyrexianTribute;
import com.github.laxika.magicalvibes.cards.p.PhyrexianPurge;
import com.github.laxika.magicalvibes.cards.p.PedanticLearning;
import com.github.laxika.magicalvibes.cards.p.PrimitiveJustice;
import com.github.laxika.magicalvibes.cards.p.Pyrokinesis;
import com.github.laxika.magicalvibes.cards.p.PyrrhicStrike;
import com.github.laxika.magicalvibes.cards.q.QuandrixCommand;
import com.github.laxika.magicalvibes.cards.r.ReturnToTheRanks;
import com.github.laxika.magicalvibes.cards.r.Ramroller;
import com.github.laxika.magicalvibes.cards.r.RatsFeast;
import com.github.laxika.magicalvibes.cards.r.RazorGolem;
import com.github.laxika.magicalvibes.cards.r.RiskFactor;
import com.github.laxika.magicalvibes.cards.r.RiseFromTheWreck;
import com.github.laxika.magicalvibes.cards.s.SchemingSymmetry;
import com.github.laxika.magicalvibes.cards.s.SelectiveSnare;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.SetessanTactics;
import com.github.laxika.magicalvibes.cards.s.SevinnesReclamation;
import com.github.laxika.magicalvibes.cards.s.SoldeviAdnate;
import com.github.laxika.magicalvibes.cards.s.SoulsOfTheLost;
import com.github.laxika.magicalvibes.cards.s.SpiritFlare;
import com.github.laxika.magicalvibes.cards.s.SpringMind;
import com.github.laxika.magicalvibes.cards.s.StandardBearer;
import com.github.laxika.magicalvibes.cards.s.StensiaBanquet;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VoidWinnower;
import com.github.laxika.magicalvibes.cards.s.SkeletalScrying;
import com.github.laxika.magicalvibes.cards.s.StormCauldron;
import com.github.laxika.magicalvibes.cards.s.StirTheGrave;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.s.SufferThePast;
import com.github.laxika.magicalvibes.cards.s.SurvivorsMedKit;
import com.github.laxika.magicalvibes.cards.s.StrengthOfTheTajuru;
import com.github.laxika.magicalvibes.cards.t.TorrentOfSouls;
import com.github.laxika.magicalvibes.cards.t.TilonallisSummoner;
import com.github.laxika.magicalvibes.cards.t.TolarianScholar;
import com.github.laxika.magicalvibes.cards.t.ToralfGodOfFury;
import com.github.laxika.magicalvibes.cards.t.TorgaarFamineIncarnate;
import com.github.laxika.magicalvibes.cards.t.TheIndomitable;
import com.github.laxika.magicalvibes.cards.t.TectonicSplit;
import com.github.laxika.magicalvibes.cards.t.TheSkullsporeNexus;
import com.github.laxika.magicalvibes.cards.u.UrgentNecropsy;
import com.github.laxika.magicalvibes.cards.v.VanishIntoEternity;
import com.github.laxika.magicalvibes.cards.v.Victimize;
import com.github.laxika.magicalvibes.cards.w.WidowsBite;
import com.github.laxika.magicalvibes.cards.w.WintersChill;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceLandManaWithColorEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class RandomAiDecisionEngineTest {

    @Test
    void paysForDynamicReductionAfterSpellLeavesHand() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Card uncastableCard = new Card();
        uncastableCard.setName("Uncastable test card");
        uncastableCard.setType(CardType.CREATURE);

        harness.addToBattlefield(aiPlayer, new MasumaroFirstToLive());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        TheSkullsporeNexus nexus = new TheSkullsporeNexus();
        harness.setHand(aiPlayer, List.of(nexus, uncastableCard));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard()).isSameAs(nexus));
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                    .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                    .hasSize(6)
                    .allMatch(Permanent::isTapped);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Random AI casts with a land's granted two-mana ability planned as the single {C} Damping Sphere makes it")
    void castsWithGrantedTwoManaLandAbilityUnderDampingSphere() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.addToBattlefield(aiPlayer, new OverlaidTerrain());
        harness.addToBattlefield(harness.getPlayer1(), new DampingSphere());
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
        Permanent plains = harness.addToBattlefieldAndReturn(aiPlayer, new Plains());
        Card pegasus = new ArmoredPegasus();
        harness.setHand(aiPlayer, List.of(pegasus));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard()).isSameAs(pegasus));
            assertThat(forest.isTapped()).isTrue();
            assertThat(plains.isTapped()).isTrue();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsSpellUsingManaColorReplacedForItsLandsThisTurn() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Card blueSpell = new Card();
        blueSpell.setName("Blue test spell");
        blueSpell.setType(CardType.CREATURE);
        blueSpell.setManaCost("{U}");

        Permanent swamp = harness.addToBattlefieldAndReturn(aiPlayer, new Swamp());
        harness.setHand(aiPlayer, List.of(blueSpell));
        gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, aiPlayer.getId(),
                new ReplaceLandManaWithColorEffect(ManaColor.BLUE).youControl().whenYouTap()
                        .lasting(Duration.UNTIL_END_OF_TURN), null, Duration.UNTIL_END_OF_TURN));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard()).isSameAs(blueSpell));
            assertThat(swamp.isTapped()).isTrue();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void preservesUntappedSpellTargetWhilePayingMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent clearcutter = harness.addToBattlefieldAndReturn(aiPlayer, new CradleClearcutter());
        clearcutter.setSummoningSick(false);
        List<Permanent> plains = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            plains.add(harness.addToBattlefieldAndReturn(aiPlayer, new Plains()));
        }
        Permanent attacker = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        SpiritFlare spiritFlare = new SpiritFlare();
        harness.setHand(aiPlayer, List.of(spiritFlare));

        harness.forceActivePlayer(opponent);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gameData.priorityPassedBy.add(opponent.getId());

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(spiritFlare);
        assertThat(gameData.stack.getFirst().getTargetIds())
                .containsExactly(clearcutter.getId(), attacker.getId());
        assertThat(clearcutter.isTapped()).isFalse();
        assertThat(plains).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Paying to end a Licid's Aura effect counts as a taken action, not a silent activation failure")
    void endsLicidAuraEffectAsSpecialActionWithoutSilentFailure() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent licid = harness.addToBattlefieldAndReturn(aiPlayer, new EnragingLicid());
        licid.setSummoningSick(false);
        Permanent host = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        Permanent mountain = harness.addToBattlefieldAndReturn(aiPlayer, new Mountain());
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.activateAbility(aiPlayer,
                gameData.playerBattlefields.get(aiPlayer.getId()).indexOf(licid), null, host.getId());
        harness.passBothPriorities();
        assertThat(licid.getAttachedTo()).isEqualTo(host.getId());
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).isEmpty();
            assertThat(licid.getAttachedTo()).isNull();
            assertThat(licid.getCard().isAura()).isFalse();
            assertThat(mountain.isTapped()).isTrue();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsFireWithModalDamageAssignments() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        FireIce fireIce = new FireIce();

        harness.setHand(aiPlayer, List.of(fireIce));
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard().getId()).isEqualTo(fireIce.getId());
            assertThat(gameData.stack.getFirst().getDamageAssignments())
                    .containsExactlyEntriesOf(java.util.Map.of(opponent.getId(), 2));
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsFieryJusticeWithOpponentAsBothTargets() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        FieryJustice fieryJustice = new FieryJustice();

        harness.setHand(aiPlayer, List.of(fieryJustice));
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.WHITE, 1);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        int lifeBefore = gameData.getLife(opponent.getId());

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            StackEntry entry = gameData.stack.getFirst();
            assertThat(entry.getCard()).isSameAs(fieryJustice);
            assertThat(entry.getTargetId()).isEqualTo(opponent.getId());
            assertThat(entry.getDamageAssignments())
                    .containsExactlyEntriesOf(java.util.Map.of(opponent.getId(), 5));

            harness.passBothPriorities();

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.getLife(opponent.getId())).isEqualTo(lifeBefore);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void paysAffordableTilonallisSummonerXWhileHoldingCastableSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent summoner = harness.addToBattlefieldAndReturn(aiPlayer, new TilonallisSummoner());
        summoner.setSummoningSick(false);
        List<Permanent> mountains = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            mountains.add(harness.addToBattlefieldAndReturn(aiPlayer, new Mountain()));
        }
        LightningBolt heldSpell = new LightningBolt();
        harness.setHand(aiPlayer, List.of(heldSpell));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        int summonerIndex = gameData.playerBattlefields.get(aiPlayer.getId()).indexOf(summoner);
        harness.getGameService().declareAttackers(gameData, aiPlayer, List.of(summonerIndex), null, null);
        harness.passBothPriorities();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.INTERACTION);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                    .filteredOn(permanent -> "Elemental".equals(permanent.getCard().getName()))
                    .hasSize(2);
            assertThat(mountains).filteredOn(Permanent::isTapped).hasSize(3);
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(heldSpell);
            assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void leavesManaUnspentWhenChosenTargetAddsOwnSurcharge() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        Card relicCard = new Card();
        relicCard.setName("Relic");
        relicCard.setType(CardType.ARTIFACT);
        harness.addToBattlefield(opponent, relicCard);
        harness.addToBattlefield(opponent, new SerraAngel());
        VanishIntoEternity vanish = new VanishIntoEternity();

        harness.setHand(aiPlayer, List.of(vanish));
        harness.addMana(aiPlayer, ManaColor.WHITE, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(vanish);
            assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotalAllMana()).isEqualTo(3);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsNahirisWarcraftingAtPermanentInsteadOfPlayer() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        NahirisWarcrafting warcrafting = new NahirisWarcrafting();

        harness.setHand(aiPlayer, List.of(warcrafting));
        harness.addMana(aiPlayer, ManaColor.RED, 3);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(warcrafting);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsNonKickedGoblinBarrageAtCreature() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        GoblinBarrage barrage = new GoblinBarrage();

        harness.setHand(aiPlayer, List.of(barrage));
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(barrage);
            assertThat(gameData.stack.getFirst().isKicked()).isFalse();
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        } finally {
            watcher.uninstall();
        }

        harness.passBothPriorities();

        assertThat(gameData.playerBattlefields.get(opponent.getId())).doesNotContain(target);
        assertThat(gameData.playerGraveyards.get(opponent.getId()))
                .anyMatch(card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    void paysColoredSpellCostIncrease() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(aiPlayer, new Derelor());
        List<Permanent> manaSources = List.of(
                harness.addToBattlefieldAndReturn(aiPlayer, new Swamp()),
                harness.addToBattlefieldAndReturn(aiPlayer, new Swamp()),
                harness.addToBattlefieldAndReturn(aiPlayer, new Swamp()),
                harness.addToBattlefieldAndReturn(aiPlayer, new Swamp()));
        FaithOfTheDevoted faith = new FaithOfTheDevoted();
        harness.setHand(aiPlayer, List.of(faith));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(faith);
            assertThat(manaSources).allMatch(Permanent::isTapped);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void startsEvangelizeByChoosingTheOpponent() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new GrizzlyBears());
        Evangelize evangelize = new Evangelize();
        harness.setHand(aiPlayer, List.of(evangelize));
        harness.addMana(aiPlayer, ManaColor.WHITE, 5);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            PendingInteraction.PermanentChoice choice =
                    gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(choice.playerId()).isEqualTo(aiPlayer.getId());
            assertThat(choice.validIds()).containsExactly(opponent.getId());
            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(evangelize);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsQuandrixCommandWithOneCreatureForTwoTargetedModes() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        QuandrixCommand command = new QuandrixCommand();
        harness.setHand(aiPlayer, List.of(command));
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.BLUE, 1);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard().getId()).isEqualTo(command.getId());
            assertThat(gameData.stack.getFirst().getTargetIds())
                    .containsExactly(target.getId(), target.getId());
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsFinaleOfPromiseWithTargetsLegalForItsRandomX() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Opportunity tooExpensive = new Opportunity();
        Shock affordable = new Shock();
        harness.setGraveyard(aiPlayer, List.of(tooExpensive, affordable));
        FinaleOfPromise finale = new FinaleOfPromise();
        harness.setHand(aiPlayer, List.of(finale));
        harness.addMana(aiPlayer, ManaColor.RED, 4);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(finale);
            assertThat(gameData.stack.getFirst().getXValue()).isBetween(1, 2);
            assertThat(gameData.stack.getFirst().getTargetId()).isNull();
            assertThat(gameData.stack.getFirst().getTargetCardIds()).containsExactly(affordable.getId());
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void targetsOpposingFlagbearerWhenCastingAura() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent flagbearer = harness.addToBattlefieldAndReturn(opponent, new StandardBearer());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        Cooperation cooperation = new Cooperation();
        harness.setHand(aiPlayer, List.of(cooperation));
        harness.addMana(aiPlayer, ManaColor.WHITE, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(cooperation);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(flagbearer.getId());
            assertThat(gameData.stack.getFirst().getTargetId()).isNotEqualTo(ownCreature.getId());
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void reducesUrgentNecropsyTargetsToAvailableEvidence() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addMana(aiPlayer, ManaColor.BLACK, 1);
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        harness.addToBattlefield(opponent, new HillGiant());
        GrizzlyBears insufficientEvidence = new GrizzlyBears();
        harness.setGraveyard(aiPlayer, List.of(insufficientEvidence));
        UrgentNecropsy necropsy = new UrgentNecropsy();
        harness.setHand(aiPlayer, List.of(necropsy));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(necropsy);
            assertThat(gameData.stack.getFirst().getTargetIds()).isEmpty();
            assertThat(gameData.playerGraveyards.get(aiPlayer.getId()))
                    .containsExactly(insufficientEvidence);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Does not play an instant // land card's land face during its draw step")
    void doesNotPlayModalDoubleFacedLandFaceOutsideMainPhase() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        for (Card land : List.of(new Island(), new Mountain())) {
            Permanent permanent = new Permanent(land);
            permanent.setSummoningSick(false);
            gameData.playerBattlefields.get(aiPlayer.getId()).add(permanent);
        }
        JwariDisruption disruption = new JwariDisruption();
        harness.setHand(aiPlayer, List.of(disruption));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(disruption);
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                    .noneMatch(p -> p.getCard().getName().equals("Jwari Ruins"));
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @CardUsed({FlamesOfTheFirebrand.class, LeylineOfSanctity.class, GrizzlyBears.class, Mountain.class})
    @DisplayName("Random AI divides damage among creatures only while the opponent has hexproof")
    void dividesDamageOnlyAmongLegalTargetsAgainstHexproofOpponent() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.addToBattlefield(harness.getPlayer1(), new LeylineOfSanctity());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        FlamesOfTheFirebrand flames = new FlamesOfTheFirebrand();
        harness.setHand(aiPlayer, List.of(flames));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(flames);

            Permanent bears = harness.addToBattlefieldAndReturn(harness.getPlayer1(), new GrizzlyBears());
            harness.forceActivePlayer(aiPlayer);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(flames);
                assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(bears.getId(), 3));
            });
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @CardUsed({SpringMind.class, Forest.class})
    @DisplayName("Random AI casts the sorcery half of an aftermath card from hand in its main phase, not its draw step")
    void castsAftermathSorceryHalfOnlyInMainPhase() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        SpringMind springMind = new SpringMind();
        harness.setHand(aiPlayer, List.of(springMind));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(springMind);

            harness.forceActivePlayer(aiPlayer);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(springMind.getId()));
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @CardUsed({NeverReturn.class, BasalSliver.class, Forest.class, Swamp.class})
    @DisplayName("Random AI doesn't begin an aftermath cast only a creature worth as much as the half cast could pay for")
    void beginsNoAftermathCastItWouldNotPayFor() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent sliver = harness.addToBattlefieldAndReturn(aiPlayer, new BasalSliver());
        harness.addToBattlefield(aiPlayer, new Swamp());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        NeverReturn never = new NeverReturn();
        harness.setHand(aiPlayer, List.of(never));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random(0));
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(never);
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).contains(sliver);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Random AI announces only an X whose mana value the opponent's Void Winnower allows")
    void picksXAllowedByOpponentsManaValueParityRestriction() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new VoidWinnower());
        harness.setGraveyard(aiPlayer, List.of(new GrizzlyBears(), new GrizzlyBears()));
        SkeletalScrying scrying = new SkeletalScrying();
        harness.setHand(aiPlayer, List.of(scrying));
        harness.addMana(aiPlayer, ManaColor.BLACK, 3);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        // Always picking the first option would announce X=1 (mana value 2) if barred values were offered.
        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(scrying);
            assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(2);
            assertThat(gameData.playerGraveyards.get(aiPlayer.getId())).isEmpty();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @CardUsed({ToralfGodOfFury.class, Mountain.class, Swamp.class})
    @DisplayName("Random AI pays for the back face of a modal double-faced card its lands can't cast the front face of")
    void paysForBackFaceOfModalDoubleFacedCard() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.addToBattlefield(aiPlayer, new Swamp());
        ToralfGodOfFury toralf = new ToralfGodOfFury();
        harness.setHand(aiPlayer, List.of(toralf));
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard().getId()).isEqualTo(toralf.getId());
        assertThat(gameData.stack.getFirst().getCard().getName()).isEqualTo("Toralf's Hammer");
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({SpikefieldHazard.class, SpikefieldCave.class, Forest.class})
    @DisplayName("Random AI plays a spell // land card's land face when its lands can't pay for the spell face")
    void playsLandFaceWhenSpellFaceIsUnaffordable() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.addToBattlefield(aiPlayer, new Forest());
        SpikefieldHazard hazard = new SpikefieldHazard();
        harness.setHand(aiPlayer, List.of(hazard));
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Spikefield Cave"));
    }

    @Test
    @CardUsed({SpikefieldHazard.class, Mountain.class})
    @DisplayName("Random AI casts a spell // land card's spell face when its lands can pay for it")
    void castsSpellFaceWhenAffordable() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.addToBattlefield(aiPlayer, new Mountain());
        SpikefieldHazard hazard = new SpikefieldHazard();
        harness.setHand(aiPlayer, List.of(hazard));

        assertThat(engine.prepareModalSpellCast(gameData, hazard).modeIndex()).isZero();
    }

    @Test
    @CardUsed({Kianne.class, Island.class})
    @DisplayName("Random AI casts the back face of a modal double-faced card when only that face's cost is payable")
    void castsBackFaceWhenOnlyItIsAffordable() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        harness.setHand(aiPlayer, List.of(new Kianne()));
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Imbraham, Dean of Theory"));
    }

    @Test
    void castsTargetlessModalDoubleFacedCardFace() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addMana(aiPlayer, ManaColor.RED, 4);
        ToralfGodOfFury toralf = new ToralfGodOfFury();
        harness.setHand(aiPlayer, List.of(toralf));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard().getId()).isEqualTo(toralf.getId());
            assertThat(gameData.stack.getFirst().getXValue()).isZero();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsPlotCardNormallyWhenOnlyManaCostIsAffordable() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.GREEN, 2);
        LonghornSharpshooter sharpshooter = new LonghornSharpshooter();
        harness.setHand(aiPlayer, List.of(sharpshooter));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(sharpshooter);
            assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
            assertThat(gameData.getPlayerExiledCards(aiPlayer.getId())).isEmpty();
            assertThat(gameData.plottedCardIds).doesNotContain(sharpshooter.getId());
            assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void suppliesTargetForNestedMillFollowUpSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.setLibrary(aiPlayer, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(aiPlayer, ManaColor.BLACK, 4);
        harness.setHand(aiPlayer, List.of(new LilianasIndignation()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getTargetId())
                    .isIn(aiPlayer.getId(), opponent.getId());
            UUID targetId = gameData.stack.getFirst().getTargetId();
            int xValue = gameData.stack.getFirst().getXValue();
            int targetLifeBefore = gameData.getLife(targetId);

            harness.passBothPriorities();

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.getLife(targetId)).isEqualTo(targetLifeBefore - 2 * xValue);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsMagmaOpusWithSeparateDamageAndTapTargets() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(opponent, new GrizzlyBears());
        }
        harness.addMana(aiPlayer, ManaColor.BLUE, 1);
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 6);
        MagmaOpus magmaOpus = new MagmaOpus();
        harness.setHand(aiPlayer, List.of(magmaOpus));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        StackEntry entry = gameData.stack.getFirst();
        assertThat(entry.getCard()).isSameAs(magmaOpus);
        assertThat(entry.getDamageAssignments()).hasSize(2);
        assertThat(entry.getTargetGroupSizes()).containsExactly(2, 2);
        assertThat(entry.getTargetIds()).hasSize(4);
        assertThat(entry.targetsForGroup(0)).hasSize(2).doesNotHaveDuplicates();
        assertThat(entry.targetsForGroup(1)).hasSize(2).doesNotHaveDuplicates();
    }

    @Test
    void suppliesTargetForFilterOnlyActivatedAbility() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent bauble = harness.addToBattlefieldAndReturn(aiPlayer, new MishrasBauble());
        bauble.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(opponent.getId());
    }

    @Test
    @DisplayName("Crews a Vehicle with only as many creatures as its crew power needs")
    void crewsVehicleWithoutTappingSurplusCreatures() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Permanent vehicle = harness.addToBattlefieldAndReturn(aiPlayer, new TheIndomitable());
        List<Permanent> bears = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Permanent bear = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
            bear.setSummoningSick(false);
            bears.add(bear);
        }
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            for (int i = 0; i < bears.size() && gameData.interaction.activeInteraction() != null; i++) {
                engine.handleEvent(AiDecisionKind.INTERACTION);
            }

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.interaction.activeInteraction()).isNull();
        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isSameAs(vehicle.getCard()));
        assertThat(bears).filteredOn(Permanent::isTapped).hasSize(2);
    }

    @Test
    @DisplayName("Crews a Vehicle without a creature whose negative power would make the crew cost unpayable")
    void crewsVehicleWithoutUnpayableNegativePower() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Permanent vehicle = harness.addToBattlefieldAndReturn(aiPlayer, new TheIndomitable());
        Permanent weakened = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        PermanentGrants.boostUntilEndOfTurn(gameData, weakened, -4, 0);
        List<Permanent> bears = List.of(harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()));
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            for (int i = 0; i < 3 && gameData.interaction.activeInteraction() != null; i++) {
                engine.handleEvent(AiDecisionKind.INTERACTION);
            }

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isSameAs(vehicle.getCard()));
        assertThat(bears).allMatch(Permanent::isTapped);
        assertThat(weakened.isTapped()).isFalse();
    }

    @Test
    void skipsActivatedAbilityThatRequiresDamageAssignments() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent inferno = harness.addToBattlefieldAndReturn(aiPlayer, new LivingInferno());
        inferno.setSummoningSick(false);
        harness.addToBattlefield(opponent, new GrizzlyBears());
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(inferno.isTapped()).isFalse();
        assertThat(gameData.priorityPassedBy).containsExactly(aiPlayer.getId());
    }

    @Test
    void selectsModeBeforeActivatingModalAbility() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new BalmOfRestoration());
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        harness.setHand(aiPlayer, List.of());
        int lifeBefore = gameData.getLife(aiPlayer.getId());

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getXValue()).isZero();

        harness.passBothPriorities();

        assertThat(gameData.getLife(aiPlayer.getId())).isEqualTo(lifeBefore + 2);
        harness.assertInGraveyard(aiPlayer, "Balm of Restoration");
    }

    @Test
    void doesNotRetryCastAfterLibraryMovingManaAbilityOpensStack() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new PedanticLearning());
        Permanent assistant = harness.addToBattlefieldAndReturn(aiPlayer, new DerangedAssistant());
        assistant.setSummoningSick(false);
        for (int i = 0; i < 7; i++) {
            Permanent island = harness.addToBattlefieldAndReturn(aiPlayer, new Island());
            island.setSummoningSick(false);
        }
        harness.setLibrary(aiPlayer, List.of(new Forest()));
        AladdinsRing ring = new AladdinsRing();
        harness.setHand(aiPlayer, List.of(ring));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(ring);
        assertThat(gameData.stack).isNotEmpty();
        assertThat(gameData.stack).noneMatch(entry -> entry.getCard() == ring);
        assertThat(assistant.isTapped()).isTrue();
    }

    @Test
    void castsRepeatedXSpellWithGenericCostReduction() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new JacesSanctum());
        harness.addMana(aiPlayer, ManaColor.BLUE, 8);
        Mathemagics mathemagics = new Mathemagics();
        harness.setHand(aiPlayer, List.of(mathemagics));

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        StackEntry spell = gameData.stack.stream()
                .filter(entry -> entry.getCard() == mathemagics)
                .findFirst()
                .orElseThrow();
        assertThat(spell.getXValue()).isEqualTo(3);
    }

    @Test
    void castsPrimitiveJusticeWithItsBaseTargetCount() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent artifact = harness.addToBattlefieldAndReturn(opponent, new Ornithopter());
        harness.addMana(aiPlayer, ManaColor.RED, 2);
        PrimitiveJustice primitiveJustice = new PrimitiveJustice();
        harness.setHand(aiPlayer, List.of(primitiveJustice));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(primitiveJustice);
        assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(artifact.getId());
        assertThat(gameData.stack.getFirst().getRepeatedAdditionalCosts()).isEmpty();
    }

    @Test
    void castsRiskFactorAtItsOpponent() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        RiskFactor riskFactor = new RiskFactor();
        harness.setHand(aiPlayer, List.of(riskFactor));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(riskFactor);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(opponent.getId());
    }

    @Test
    void castsStrengthOfTheTajuruWithoutMultikicker() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent creature = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        harness.addMana(aiPlayer, ManaColor.GREEN, 4);
        StrengthOfTheTajuru strengthOfTheTajuru = new StrengthOfTheTajuru();
        harness.setHand(aiPlayer, List.of(strengthOfTheTajuru));

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(strengthOfTheTajuru);
        assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(2);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(creature.getId());
        assertThat(gameData.stack.getFirst().getTargetIds()).isEmpty();
        assertThat(gameData.stack.getFirst().getRepeatedAdditionalCosts()).isEmpty();
    }

    @Test
    void castsBlackSpellWithDroughtTax() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new Drought());
        Permanent swamp = harness.addToBattlefieldAndReturn(aiPlayer, new Swamp());
        harness.addMana(aiPlayer, ManaColor.BLACK, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        DauthiMercenary mercenary = new DauthiMercenary();
        harness.setHand(aiPlayer, List.of(mercenary));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(mercenary);
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).doesNotContain(swamp);
    }

    @Test
    void castsCulturalExchangeWithDistinctPlayerTargets() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLUE, 2);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 4);
        CulturalExchange culturalExchange = new CulturalExchange();
        harness.setHand(aiPlayer, List.of(culturalExchange));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(culturalExchange);
        assertThat(gameData.stack.getFirst().getTargetIds())
                .containsExactly(opponent.getId(), aiPlayer.getId());
    }

    @Test
    void limitsPerTargetLifeCostTargets() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setLife(aiPlayer, 7);
        harness.addMana(aiPlayer, ManaColor.BLACK, 2);
        harness.addMana(aiPlayer, ManaColor.RED, 2);
        harness.addToBattlefield(harness.getPlayer1(), new GrizzlyBears());
        harness.addToBattlefield(harness.getPlayer1(), new GrizzlyBears());
        harness.addToBattlefield(harness.getPlayer1(), new GrizzlyBears());
        PhyrexianPurge purge = new PhyrexianPurge();
        harness.setHand(aiPlayer, List.of(purge));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(purge);
        assertThat(gameData.stack.getFirst().getTargetIds()).hasSize(2);
        assertThat(gameData.getLife(aiPlayer.getId())).isEqualTo(1);
    }

    @Test
    void castsStriveSpellWithOnlyTheTargetsItsManaCovers() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        SetessanTactics tactics = new SetessanTactics();
        harness.setHand(aiPlayer, List.of(tactics));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(tactics);
        assertThat(gameData.stack.getFirst().getTargetIds()).hasSize(1);
    }

    @Test
    void castsSchemingSymmetryWithBothPlayerTargets() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 1);
        SchemingSymmetry schemingSymmetry = new SchemingSymmetry();
        harness.setHand(aiPlayer, List.of(schemingSymmetry));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(schemingSymmetry);
        assertThat(gameData.stack.getFirst().getTargetIds())
                .containsExactly(opponent.getId(), aiPlayer.getId());
    }

    @Test
    void castsColoredCreatureWithHeartlessSummoningReduction() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new HeartlessSummoning());
        harness.addMana(aiPlayer, ManaColor.BLACK, 1);
        SoldeviAdnate adnate = new SoldeviAdnate();
        harness.setHand(aiPlayer, List.of(adnate));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(adnate);
        assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({TasigurTheGoldenFang.class, RakdosSignet.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("Random AI delves only the cards for the mana its lands and a Signet don't make")
    void delvesOnlyWhatASignetLeavesUnpaid() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
        }
        harness.addToBattlefield(aiPlayer, new RakdosSignet());
        TasigurTheGoldenFang tasigur = new TasigurTheGoldenFang();
        harness.setHand(aiPlayer, List.of(tasigur));
        harness.setGraveyard(aiPlayer, List.of(new GrizzlyBears(), new GrizzlyBears()));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isSameAs(tasigur));
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId())).hasSize(1);
        assertThat(gameData.getPlayerExiledCards(aiPlayer.getId())).hasSize(1);
    }

    @Test
    void castsDigThroughTimeUsingDelve() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        DigThroughTime digThroughTime = new DigThroughTime();
        harness.setHand(aiPlayer, List.of(digThroughTime));
        harness.setGraveyard(aiPlayer, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(digThroughTime);
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId())).hasSize(4);
        assertThat(gameData.getPlayerExiledCards(aiPlayer.getId())).hasSize(4);
    }

    @Test
    @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
    @DisplayName("Random AI does not begin an improvise spell only an artifact tapped both for mana and for improvise could pay for")
    void skipsImproviseThatCountsAnArtifactTwice() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
        }
        Permanent obelisk = harness.addToBattlefieldAndReturn(aiPlayer, new ObeliskOfEsper());
        FenHauler hauler = new FenHauler();
        harness.setHand(aiPlayer, List.of(hauler));
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(hauler);
        assertThat(obelisk.isTapped()).isFalse();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({Attrition.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
            RakdosSignet.class, Swamp.class})
    @DisplayName("Random AI does not begin an improvise spell whose colored mana would take a Signet's price twice")
    void skipsImproviseThatSpendsASignetsPriceTwice() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new GruulSignet());
        harness.addToBattlefield(aiPlayer, new MageTowerReferee());
        harness.addToBattlefield(aiPlayer, new RakdosSignet());
        harness.addToBattlefield(aiPlayer, new InspiringStatuary());
        Attrition attrition = new Attrition();
        harness.setHand(aiPlayer, List.of(attrition));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(attrition);
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({Attrition.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
            Swamp.class})
    @DisplayName("Random AI casts an improvise spell with more artifacts than it has generic mana, tapping only one of them")
    void castsImproviseWithMoreArtifactsThanGenericMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new GruulSignet());
        harness.addToBattlefield(aiPlayer, new MageTowerReferee());
        harness.addToBattlefield(aiPlayer, new InspiringStatuary());
        Attrition attrition = new Attrition();
        harness.setHand(aiPlayer, List.of(attrition));

        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(attrition));
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).filteredOn(Permanent::isTapped).hasSize(3);
    }

    @Test
    @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
    @DisplayName("Random AI casts an improvise spell its lands and one mana artifact can pay for")
    void castsImproviseWithAnArtifactThatMakesMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
        }
        harness.addToBattlefield(aiPlayer, new ObeliskOfEsper());
        FenHauler hauler = new FenHauler();
        harness.setHand(aiPlayer, List.of(hauler));
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(hauler));
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({PelakkaPredation.class, AirElemental.class, Swamp.class})
    @DisplayName("Random AI does not begin a sorcery // land card it can only play as a land")
    void skipsSorceryOnlyItsLandFaceCouldBePlayedOf() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new Swamp());
        PelakkaPredation predation = new PelakkaPredation();
        harness.setHand(aiPlayer, List.of(predation));
        harness.setHand(harness.getPlayer1(), List.of(new AirElemental()));
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(predation);
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .hasSize(1).allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({PelakkaPredation.class, AirElemental.class, Swamp.class})
    @DisplayName("Random AI casts the sorcery of a sorcery // land card when its lands can pay for it")
    void castsSorceryFaceItCanPayFor() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
        }
        PelakkaPredation predation = new PelakkaPredation();
        harness.setHand(aiPlayer, List.of(predation));
        harness.setHand(harness.getPlayer1(), List.of(new AirElemental()));
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(predation);
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({Mulldrifter.class, Island.class})
    @DisplayName("Random AI does not begin a Mulldrifter its lands can pay only the evoke cost of")
    void skipsEvokeOnlyCast() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(aiPlayer, List.of(mulldrifter));
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(mulldrifter);
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .hasSize(3).allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({Mulldrifter.class, Island.class})
    @DisplayName("Random AI casts Mulldrifter for its mana cost when its lands can pay it")
    void castsEvokeCreatureForItsManaCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(aiPlayer, List.of(mulldrifter));
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(mulldrifter);
        assertThat(gameData.stack.getFirst().isAlternateCost()).isFalse();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    void castsPyrokinesisWithItsHandExileAlternateCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        target.setSummoningSick(false);
        Pyrokinesis pyrokinesis = new Pyrokinesis();
        LightningBolt redCard = new LightningBolt();
        harness.setHand(aiPlayer, List.of(pyrokinesis, redCard));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(pyrokinesis);
        assertThat(gameData.getPlayerExiledCards(aiPlayer.getId())).containsExactly(redCard);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Skips Pyrokinesis's hand-exile alternative cost when Defense Grid's increase is unaffordable")
    void skipsPyrokinesisAlternateCostWhenDefenseGridIncreaseIsUnaffordable() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(opponent);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gameData.priorityPassedBy.add(opponent.getId());

        harness.addToBattlefield(aiPlayer, new DefenseGrid());
        harness.addToBattlefield(aiPlayer, new Plains());
        harness.addToBattlefield(aiPlayer, new Plains());
        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        target.setSummoningSick(false);
        Pyrokinesis pyrokinesis = new Pyrokinesis();
        LightningBolt redCard = new LightningBolt();
        harness.setHand(aiPlayer, List.of(pyrokinesis, redCard));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(pyrokinesis, redCard);
        assertThat(gameData.getPlayerExiledCards(aiPlayer.getId())).isEmpty();
    }

    @Test
    void skipsTargetDependentSpellWhenSelectedTargetCannotPayFullCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.WHITE, 1);
        harness.addMana(aiPlayer, ManaColor.RED, 2);
        Permanent untappedCreature = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        untappedCreature.setSummoningSick(false);
        LuminousRebuke luminousRebuke = new LuminousRebuke();
        harness.setHand(aiPlayer, List.of(luminousRebuke));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(luminousRebuke);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    void castsDominateWithTargetWithinAnnouncedX() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLUE, 6);
        Permanent tooExpensive = harness.addToBattlefieldAndReturn(opponent, new HillGiant());
        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        Dominate dominate = new Dominate();
        harness.setHand(aiPlayer, List.of(dominate));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(dominate);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gameData.stack.getFirst().getTargetId()).isNotEqualTo(tooExpensive.getId());
        assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Random AI announces an X greater than the mana value of a target that must have less than X")
    void castsLessThanXSpellWithXAboveTargetManaValue() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.GREEN, 5); // X of at most 4
        harness.addToBattlefield(opponent, new HillGiant()); // MV=4, out of reach
        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears()); // MV=2
        MarchOfBurgeoningLife march = new MarchOfBurgeoningLife();
        harness.setHand(aiPlayer, List.of(march));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(march);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("Random AI targets only a permanent within reach when its mana value may be at most X")
    void castsMaxXSpellWithTargetWithinAnnouncedX() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.WHITE, 4); // X of at most 3
        harness.addToBattlefield(opponent, new HillGiant()); // MV=4, out of reach
        Permanent target = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears()); // MV=2
        MarchOfOtherworldlyLight march = new MarchOfOtherworldlyLight();
        harness.setHand(aiPlayer, List.of(march));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(march);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    void castsXSpellWithAllRequiredDiscardCards() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 3);
        AbandonHope abandonHope = new AbandonHope();
        GrizzlyBears discard = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(abandonHope, discard));
        harness.setHand(opponent, List.of(new GrizzlyBears()));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(abandonHope);
        assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId()))
                .containsExactly(discard);
    }

    @Test
    void castsFixedMultiCardDiscardSpellWithAllRequiredDiscardCards() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        CatharticReunion reunion = new CatharticReunion();
        GrizzlyBears firstDiscard = new GrizzlyBears();
        GrizzlyBears secondDiscard = new GrizzlyBears();
        GrizzlyBears remainingCard = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(reunion, firstDiscard, secondDiscard, remainingCard));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(reunion);
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId()))
                .containsExactlyInAnyOrder(firstDiscard, secondDiscard);
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(remainingCard);
    }

    @Test
    void castsPyrrhicStrikeWithoutOptionalBlightForSingleMode() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.WHITE, 3);
        Permanent blightCreature = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        Permanent artifact = harness.addToBattlefieldAndReturn(opponent, new Ornithopter());
        harness.setHand(aiPlayer, List.of(new PyrrhicStrike()));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(artifact.getId());
        assertThat(blightCreature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Random AI casts Widow's Bite for a single mode without tapping creatures for teamwork")
    void castsWidowsBiteWithoutTeamworkForSingleMode() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 2);
        Permanent teammate = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        WidowsBite widowsBite = new WidowsBite();
        harness.setHand(aiPlayer, List.of(widowsBite));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard().getId()).isEqualTo(widowsBite.getId());
        assertThat(teammate.isTapped()).isFalse();
    }

    @Test
    void castsTorrentOfSoulsWithoutOptionalGraveyardTarget() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 2);
        harness.addMana(aiPlayer, ManaColor.RED, 3);
        TorrentOfSouls torrentOfSouls = new TorrentOfSouls();
        harness.setHand(aiPlayer, List.of(torrentOfSouls));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(torrentOfSouls);
        StackEntry spell = gameData.stack.getFirst();
        assertThat(spell.targetSlots()).extracting(spell::targetAt).hasSize(1)
                .isSubsetOf(opponent.getId(), aiPlayer.getId());
    }

    @Test
    @DisplayName("Random AI does not cast Thwart the Grave without a creature card in its graveyard")
    void doesNotCastThwartTheGraveWithoutCreatureInGraveyard() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 6);
        gameData.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        ThwartTheGrave thwart = new ThwartTheGrave();
        harness.setHand(aiPlayer, List.of(thwart));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(thwart);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isEqualTo(6);
    }

    @Test
    @CardUsed({KazuulsFury.class, Mountain.class})
    @DisplayName("Random AI does not cast Kazuul's Fury without a creature to sacrifice")
    void doesNotCastKazuulsFuryWithoutCreature() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.forceStep(TurnStep.DRAW);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        KazuulsFury fury = new KazuulsFury();
        harness.setHand(aiPlayer, List.of(fury));
        harness.setLife(harness.getPlayer1(), 2);

        assertThat(engine.prepareModalSpellCast(gameData, fury)).isNull();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(fury);
    }

    @Test
    @CardUsed({KazuulsFury.class, KazuulsCliffs.class, Mountain.class})
    @DisplayName("Random AI plays Kazuul's Fury as its land face when it has no creature to sacrifice")
    void playsKazuulsCliffsWithoutCreature() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        harness.setHand(aiPlayer, List.of(new KazuulsFury()));

        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Kazuul's Cliffs"));
    }

    @Test
    @CardUsed({KazuulsFury.class, GrizzlyBears.class, Mountain.class})
    @DisplayName("Random AI casts Kazuul's Fury by sacrificing its creature")
    void castsKazuulsFuryWithCreature() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        KazuulsFury fury = new KazuulsFury();
        harness.setHand(aiPlayer, List.of(fury));
        harness.setLife(harness.getPlayer1(), 2);

        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(fury.getId()));
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Random AI casts Collective Effort for one mode when it has no creature to tap for escalate")
    void castsCollectiveEffortWithNoCreatureToTap() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int plains = 0; plains < 3; plains++) {
            harness.addToBattlefield(aiPlayer, new Plains());
        }
        harness.addToBattlefield(harness.getPlayer1(), new ShivanDragon());
        CollectiveEffort effort = new CollectiveEffort();
        harness.setHand(aiPlayer, List.of(effort));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(effort.getId()));
    }

    @Test
    @DisplayName("Random AI does not cast Fear of Exposure when its mana needs the lands it would tap for the cost")
    void doesNotTapLandsFearOfExposureNeedsForMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.addToBattlefield(aiPlayer, new Swamp());
        FearOfExposure fear = new FearOfExposure();
        harness.setHand(aiPlayer, List.of(fear));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(fear);
    }

    @Test
    @DisplayName("Random AI does not cast Shrapnel Blast when its mana needs every artifact it could sacrifice")
    void doesNotSacrificeAPetalShrapnelBlastNeedsForMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        ShrapnelBlast blast = new ShrapnelBlast();
        harness.setHand(aiPlayer, List.of(blast));
        harness.setLife(harness.getPlayer1(), 5);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).hasSize(2);
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(blast);
    }

    @Test
    @DisplayName("Random AI casts Shrapnel Blast with two Lotus Petals for mana by sacrificing its other artifact")
    void sacrificesTheArtifactShrapnelBlastNeedsNoManaFrom() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        harness.addToBattlefield(aiPlayer, new Ornithopter());
        ShrapnelBlast blast = new ShrapnelBlast();
        harness.setHand(aiPlayer, List.of(blast));
        harness.setLife(harness.getPlayer1(), 5);

        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(blast.getId()));
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    @DisplayName("Random AI does not cast Deadly Dispute when the only artifact it could sacrifice exiles itself for its mana")
    void doesNotSacrificeALotusDeadlyDisputeNeedsForMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new MirroredLotus());
        DeadlyDispute dispute = new DeadlyDispute();
        harness.setHand(aiPlayer, List.of(dispute));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).hasSize(1);
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(dispute);
    }

    @Test
    @DisplayName("Random AI doesn't begin a Room cast whose chosen half isn't worth the creature it would sacrifice for mana")
    void doesNotBeginARoomCastItWouldNotPayFor() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.addToBattlefield(aiPlayer, new CompositeGolem());
        GlassworksShatteredYard room = new GlassworksShatteredYard();
        harness.setHand(aiPlayer, List.of(room));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).hasSize(3);
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(room);
    }

    @Test
    @DisplayName("Random AI casts Deadly Dispute with Mirrored Lotus mana by sacrificing its other artifact")
    void sacrificesTheArtifactDeadlyDisputeNeedsNoManaFrom() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new MirroredLotus());
        harness.addToBattlefield(aiPlayer, new Ornithopter());
        DeadlyDispute dispute = new DeadlyDispute();
        harness.setHand(aiPlayer, List.of(dispute));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(dispute.getId()));
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    @DisplayName("Random AI taps Glittering Stockpile for mana and then sacrifices it to reduce the cost of Dargo")
    void sacrificesTheStockpileThatGaveDargoItsMana() {
        GameTestHarness harness = new GameTestHarness();
        DargoTheShipwrecker dargo = new DargoTheShipwrecker();

        castDargoWithFourMountainsAnd(harness, dargo, new GlitteringStockpile());

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(dargo.getId()));
        harness.assertInGraveyard(harness.getPlayer2(), "Glittering Stockpile");
        assertThat(gameData.playerBattlefields.get(harness.getPlayer2().getId())).hasSize(4)
                .allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Random AI does not cast Dargo when the only artifact reducing its cost must sacrifice itself for the mana")
    void doesNotCastDargoNeedingAPetalTwice() {
        GameTestHarness harness = new GameTestHarness();
        DargoTheShipwrecker dargo = new DargoTheShipwrecker();

        castDargoWithFourMountainsAnd(harness, dargo, new LotusPetal());

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(harness.getPlayer2().getId())).containsExactly(dargo);
    }

    @Test
    @DisplayName("Random AI sacrifices both artifacts to Dargo rather than one it then lacks the mana of")
    void sacrificesEnoughToCastDargoWithoutThePetalsMana() {
        GameTestHarness harness = new GameTestHarness();
        DargoTheShipwrecker dargo = new DargoTheShipwrecker();

        castDargoWithFourMountainsAnd(harness, dargo, new LotusPetal(), new Ornithopter());

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(dargo.getId()));
        harness.assertInGraveyard(harness.getPlayer2(), "Ornithopter");
        harness.assertInGraveyard(harness.getPlayer2(), "Lotus Petal");
    }

    /** Has a random AI that always acts play its main phase with {@code dargo} in hand, and no cast of it fail. */
    private void castDargoWithFourMountainsAnd(GameTestHarness harness, Card dargo, Card... artifacts) {
        harness.skipMulligan();
        Player aiPlayer = harness.getPlayer2();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        for (Card artifact : artifacts) {
            harness.addToBattlefield(aiPlayer, artifact);
        }
        harness.setHand(aiPlayer, List.of(dargo));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Random AI does not cast Sinister Waltz with only two creature cards in its graveyard")
    void doesNotCastSinisterWaltzWithTwoCreatureCards() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 4);
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.setGraveyard(aiPlayer, List.of(new GrizzlyBears(), new GrizzlyBears()));
        SinisterWaltz waltz = new SinisterWaltz();
        harness.setHand(aiPlayer, List.of(waltz));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(waltz);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isEqualTo(5);
    }

    @Test
    void doesNotCastVictimizeWithoutTwoCreatureCardsInGraveyard() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 3);
        gameData.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        Victimize victimize = new Victimize();
        harness.setHand(aiPlayer, List.of(victimize));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(victimize);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    void castsDynamicUpToSpellWithNoAvailableTargets() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.BLACK, 3);
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        MogissMarauder marauder = new MogissMarauder();
        harness.setHand(aiPlayer, List.of(marauder));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(marauder);
        assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    void excludesCanOnlyAttackAloneCreatureAndIgnoresStaleRetry() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.setLife(opponent, 20);

        Permanent restricted = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        restricted.setSummoningSick(false);
        Permanent aura = harness.addToBattlefieldAndReturn(aiPlayer, new Errantry());
        aura.setAttachedTo(restricted.getId());
        Permanent unrestricted = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        unrestricted.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gameData));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            TurnStep stepAfterDeclaration = gameData.currentStep;

            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.currentStep).isEqualTo(stepAfterDeclaration);
        } finally {
            watcher.uninstall();
        }

        assertThat(restricted.isAttacking()).isFalse();
        assertThat(gameData.getLife(opponent.getId())).isEqualTo(18);
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    void respectsBattlefieldWideAttackerLimit() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.setLife(opponent, 2);

        harness.addToBattlefield(opponent, new DuelingGrounds());
        Permanent first = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        first.setSummoningSick(false);
        Permanent second = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        second.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(List.of(first, second).stream().filter(Permanent::isAttacking).count()).isEqualTo(1);
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                .isNull();
    }

    @Test
    void preservesAttackerPromptWhenGrantedManaAbilityRequiresColorChoice() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new BairdStewardOfArgive());
        Card batCard = new Card();
        batCard.setName("Bat");
        batCard.setType(CardType.CREATURE);
        batCard.setPower(1);
        batCard.setToughness(1);
        Permanent bat = harness.addToBattlefieldAndReturn(aiPlayer, batCard);
        bat.setSummoningSick(false);
        Permanent harmony = harness.addToBattlefieldAndReturn(aiPlayer, new MultanisHarmony());
        harmony.setAttachedTo(bat.getId());

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(bat.isTapped()).isFalse();
        assertThat(gameData.interaction.activeInteraction()).isNull();
    }

    @Test
    void declaresMagnetCounterCreaturesTogether() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.setLife(opponent, 20);

        harness.addToBattlefield(aiPlayer, new MagneticWeb());
        Permanent first = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        first.setSummoningSick(false);
        second.setSummoningSick(false);
        first.setCounterCount(CounterType.MAGNET, 1);
        second.setCounterCount(CounterType.MAGNET, 1);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            private int decisions;

            @Override
            public boolean nextBoolean() {
                return decisions++ == 0;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(first.isAttacking()).isTrue();
        assertThat(second.isAttacking()).isTrue();
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                .isNull();
    }

    @Test
    void doesNotDeclareOrcishConscriptsWithoutTwoOtherAttackers() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Permanent conscripts = harness.addToBattlefieldAndReturn(aiPlayer, new OrcishConscripts());
        conscripts.setSummoningSick(false);
        Permanent ally = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        ally.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gameData.turnHistory(), conscripts.getId())).isFalse();
        assertThat(AttackHistory.creatureAttacked(gameData.turnHistory(), ally.getId())).isTrue();
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    void sendsRequiredAttackerToAvailablePlaneswalker() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new IslandSanctuary());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(opponent, new JaceBeleren());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);
        Permanent blocker = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        blocker.setSummoningSick(false);
        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new Ramroller());
        attacker.setSummoningSick(false);
        gameData.turnNumber = 2;

        harness.forceActivePlayer(opponent);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(opponent, true);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gameData));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(attacker.isAttacking()).isTrue();
        assertThat(attacker.getAttackTarget()).isEqualTo(planeswalker.getId());
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                .isNull();
    }

    @Test
    @CardUsed({GideonJura.class, GrizzlyBears.class})
    @DisplayName("Random AI attacks Gideon Jura with a creature his +2 requires to attack him")
    void attacksGideonJuraWhenTauntedByHisPlusTwo() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent gideon = harness.addToBattlefieldAndReturn(opponent, new GideonJura());
        gideon.setCounterCount(CounterType.LOYALTY, 6);
        Permanent bear = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bear.setSummoningSick(false);
        FloatingCombatRules.taunt(gameData, opponent.getId(), aiPlayer.getId(), gideon.getId());

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gameData));

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gameData.turnHistory(), bear.getId())).isTrue();
        assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(gameData.getLife(opponent.getId())).isEqualTo(20);
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                .isNull();
    }

    @Test
    void acceptsUnfulfillableMustAttackRequirementForOrcishConscripts() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Permanent conscripts = harness.addToBattlefieldAndReturn(aiPlayer, new OrcishConscripts());
        conscripts.setSummoningSick(false);
        gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustAttackEffect(), conscripts.getId(), Duration.UNTIL_END_OF_TURN));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(conscripts.isAttacking()).isFalse();
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({GrizzlyBears.class, Okk.class})
    void doesNotDeclareOkkWithoutGreaterPowerBlocker() {
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Permanent okk = blockScenario(harness, new GrizzlyBears(), new Okk());

        declareBlockersAsRandomAi(harness);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(okk.isBlocking()).isFalse();
    }

    @Test
    @CardUsed({GrizzlyBears.class, Okk.class})
    void acceptsUnfulfillableMustBlockRequirementForOkk() {
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Permanent attacker = harness.addToBattlefieldAndReturn(harness.getPlayer1(), new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent okk = harness.addToBattlefieldAndReturn(harness.getPlayer2(), new Okk());
        okk.setSummoningSick(false);
        gameData.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPermanent("", null,
                harness.getPlayer1().getId(),
                new com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect(attacker.getId()), okk.getId(),
                com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

        declareBlockersAsRandomAi(harness);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(okk.isBlocking()).isFalse();
    }

    @Test
    void doesNotDeclareOrcishConscriptsWithoutTwoOtherBlockers() {
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Permanent conscripts = blockScenario(harness, new HillGiant(), new OrcishConscripts());

        declareBlockersAsRandomAi(harness);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(conscripts.isBlocking()).isFalse();
    }

    @Test
    void doesNotBlockHighPowerAttackerWithHipparionItCannotPayFor() {
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Permanent hipparion = blockScenario(harness, new HillGiant(), new Hipparion());

        declareBlockersAsRandomAi(harness);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(hipparion.isBlocking()).isFalse();
    }

    @Test
    void blocksHighPowerAttackerWithHipparionWhenTheBlockCostIsPaid() {
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Permanent hipparion = blockScenario(harness, new HillGiant(), new Hipparion());
        harness.addMana(harness.getPlayer2(), ManaColor.WHITE, 1);

        declareBlockersAsRandomAi(harness);

        assertThat(hipparion.isBlocking()).isTrue();
        assertThat(gameData.playerManaPools.get(harness.getPlayer2().getId()).getTotal()).isZero();
    }

    @Test
    void doesNotBlockAttackerTaxedByAnAuraItCannotPayFor() {
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Permanent blocker = blockScenario(harness, new HillGiant(), new GrizzlyBears());
        enchantAttackerWithAwesomePresence(harness);

        declareBlockersAsRandomAi(harness);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(blocker.isBlocking()).isFalse();
    }

    @Test
    void blocksAttackerTaxedByAnAuraWhenTheBlockCostIsPaid() {
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Permanent blocker = blockScenario(harness, new HillGiant(), new GrizzlyBears());
        enchantAttackerWithAwesomePresence(harness);
        harness.addMana(harness.getPlayer2(), ManaColor.GREEN, 3);

        declareBlockersAsRandomAi(harness);

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(gameData.playerManaPools.get(harness.getPlayer2().getId()).getTotal()).isZero();
    }

    @Test
    void blocksWithHipparionForFreeBelowItsPowerThreshold() {
        GameTestHarness harness = new GameTestHarness();
        Permanent hipparion = blockScenario(harness, new GrizzlyBears(), new Hipparion());

        declareBlockersAsRandomAi(harness);

        assertThat(hipparion.isBlocking()).isTrue();
    }

    @Test
    void capsLureBlocksToAuraGrantedMaximum() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Permanent attacker = harness.addToBattlefieldAndReturn(harness.getPlayer1(), new KjeldoranRoyalGuard());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent authority = harness.addToBattlefieldAndReturn(harness.getPlayer1(), new AlphaAuthority());
        authority.setAttachedTo(attacker.getId());
        Permanent lure = harness.addToBattlefieldAndReturn(harness.getPlayer1(), new Lure());
        lure.setAttachedTo(attacker.getId());
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(harness.getPlayer2(), new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(harness.getPlayer2(), new GrizzlyBears());
        secondBlocker.setSummoningSick(false);

        declareBlockersAsRandomAi(harness);

        assertThat(List.of(firstBlocker, secondBlocker)).filteredOn(Permanent::isBlocking).hasSize(1);
        assertThat(harness.getGameData().interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                .isNull();
    }

    @Test
    void keepsSpellTargetWhileStormCauldronTriggersWaitForTheCast() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new GrizzlyBears());
        harness.addToBattlefield(aiPlayer, new StormCauldron());
        harness.addToBattlefield(aiPlayer, new Island());
        harness.addToBattlefield(aiPlayer, new Island());
        harness.addToBattlefield(aiPlayer, new Island());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        harness.setHand(aiPlayer, List.of(new Confiscate()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = new RandomAiDecisionEngine(
                gameData.id,
                aiPlayer,
                harness.getGameRegistry(),
                harness.getGameService(),
                harness.getGameQueryService(),
                harness.getBlockLegalityService(),
                harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(),
                harness.getCastingPermissionService(),
                harness.getTargetValidationService(),
                harness.getTargetLegalityService(),
                new Random() {
                    @Override
                    public int nextInt(int bound) {
                        return bound > 2 ? 2 : 0;
                    }
                },
                new FuzzTelemetry());

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSizeGreaterThan(1);
            assertThat(gameData.stack)
                    .filteredOn(entry -> entry.getCard().getName().equals("Confiscate"))
                    .singleElement()
                    .satisfies(entry -> assertThat(harness.getGameQueryService()
                            .findPermanentById(gameData, entry.getTargetId())).isNotNull());
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void doesNotSubmitBattlefieldPermanentAsGraveyardTarget() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        GrizzlyBears graveyardCreature = new GrizzlyBears();

        harness.addToBattlefield(opponent, new GrizzlyBears());
        harness.addMana(aiPlayer, ManaColor.WHITE, 3);
        harness.setGraveyard(aiPlayer, List.of(graveyardCreature));
        harness.setHand(aiPlayer, List.of(new ReturnToTheRanks()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(entry ->
                assertThat(entry.getTargetCardIds()).containsExactly(graveyardCreature.getId()));
    }

    @Test
    void choosesAtMostOneCardOfEachTypeForPullFromTheDeep() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        HolyDay firstInstant = new HolyDay();
        HolyDay secondInstant = new HolyDay();
        LavaAxe sorcery = new LavaAxe();
        PullFromTheDeep spell = new PullFromTheDeep();

        harness.setGraveyard(aiPlayer, List.of(firstInstant, secondInstant, sorcery));
        harness.setHand(aiPlayer, List.of(spell));
        harness.addMana(aiPlayer, ManaColor.BLUE, 4);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return false;
            }

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        StackEntry stackEntry = gameData.stack.stream()
                .filter(entry -> entry.getCard() == spell)
                .findFirst()
                .orElseThrow();
        assertThat(stackEntry.getTargetCardIds())
                .containsExactlyInAnyOrder(firstInstant.getId(), sorcery.getId());
        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Targets at most one creature card in each graveyard for Afterlife from the Loam")
    void targetsAtMostOneCardPerGraveyardForAfterlifeFromTheLoam() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        GrizzlyBears ownFirst = new GrizzlyBears();
        HillGiant ownSecond = new HillGiant();
        GrizzlyBears opponentFirst = new GrizzlyBears();
        HillGiant opponentSecond = new HillGiant();
        AfterlifeFromTheLoam spell = new AfterlifeFromTheLoam();

        harness.setGraveyard(aiPlayer, List.of(ownFirst, ownSecond));
        harness.setGraveyard(opponent, List.of(opponentFirst, opponentSecond));
        harness.setHand(aiPlayer, List.of(spell));
        harness.addMana(aiPlayer, ManaColor.BLACK, 8);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return false;
            }

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        StackEntry stackEntry = gameData.stack.stream()
                .filter(entry -> entry.getCard() == spell)
                .findFirst()
                .orElseThrow();
        assertThat(stackEntry.getTargetCardIds())
                .containsExactlyInAnyOrder(ownFirst.getId(), opponentFirst.getId());
        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void doesNotCastGraveyardReturnSpellWhenGroundSealBlocksTargets() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        DeathsDuet spell = new DeathsDuet();

        harness.addToBattlefield(opponent, new GroundSeal());
        harness.setGraveyard(aiPlayer, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(aiPlayer, List.of(spell));
        harness.addMana(aiPlayer, ManaColor.BLACK, 3);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(spell);
        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void doesNotSubmitSufferThePastWhenTargetGraveyardIsEmpty() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        SufferThePast spell = new SufferThePast();

        harness.setHand(aiPlayer, List.of(spell));
        harness.addMana(aiPlayer, ManaColor.BLACK, 2);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(spell);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isEqualTo(2);
        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void castsAffinitySpellBeforeStormCauldronReturnsTappedPlains() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(aiPlayer, new StormCauldron());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Plains());
        }
        harness.setHand(aiPlayer, List.of(new RazorGolem()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).anySatisfy(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo("Razor Golem"));
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void doesNotCastRatsFeastWithPositiveXWhenGraveyardsAreEmpty() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        RatsFeast ratsFeast = new RatsFeast();

        harness.setHand(aiPlayer, List.of(ratsFeast));
        harness.addMana(aiPlayer, ManaColor.BLACK, 2);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(ratsFeast);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    void suppliesUntappedCreaturesForConvokeSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(aiPlayer, new Island());
        harness.addToBattlefield(aiPlayer, new Island());
        Permanent firstCreature = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        firstCreature.setSummoningSick(false);
        secondCreature.setSummoningSick(false);

        Card convokeSpell = new Card();
        convokeSpell.setName("Convoke Test Creature");
        convokeSpell.setType(CardType.CREATURE);
        convokeSpell.setManaCost("{3}{U}");
        convokeSpell.setPower(4);
        convokeSpell.setToughness(4);
        convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
        harness.setHand(aiPlayer, List.of(convokeSpell));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(convokeSpell);
        assertThat(firstCreature.isTapped()).isTrue();
        assertThat(secondCreature.isTapped()).isTrue();
    }

    @Test
    void suppliesUntappedCreatureForHybridConvokeSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        Permanent creature = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());

        Card convokeSpell = new Card();
        convokeSpell.setName("Hybrid Convoke Test Creature");
        convokeSpell.setType(CardType.CREATURE);
        convokeSpell.setManaCost("{3}{W/U}{W/U}");
        convokeSpell.setPower(2);
        convokeSpell.setToughness(2);
        convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
        harness.setHand(aiPlayer, List.of(convokeSpell));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(convokeSpell);
        assertThat(creature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Random AI pays a Hogaak made more expensive by delving its whole graveyard and convoking every creature")
    void delvesAndConvokesForASpellManaCannotPay() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Forest());
        List<Permanent> creatures = List.of(
                harness.addToBattlefieldAndReturn(aiPlayer, new LodestoneGolem()),
                harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()));
        Card hogaak = new HogaakArisenNecropolis();
        harness.setHand(aiPlayer, List.of(hogaak));
        harness.setGraveyard(aiPlayer, List.of(new Shock(), new Shock(), new Shock()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(hogaak);
        assertThat(creatures).allMatch(Permanent::isTapped);
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    void skipsXSpellWhenItsDynamicCapIsZero() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        harness.setHand(aiPlayer, List.of(new WintersChill()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId()))
                .extracting(Card::getName)
                .containsExactly("Winter's Chill");
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Island"))
                .allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    void capsOpenTheWayAtTheNumberOfPlayers() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addMana(aiPlayer, ManaColor.GREEN, 4);
        OpenTheWay openTheWay = new OpenTheWay();
        harness.setHand(aiPlayer, List.of(openTheWay));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(openTheWay);
            assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(2);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void coSelectsStirTheGraveTargetAndX() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        GrizzlyBears target = new GrizzlyBears();

        harness.addMana(aiPlayer, ManaColor.BLACK, 3);
        harness.setGraveyard(aiPlayer, List.of(target));
        harness.setHand(aiPlayer, List.of(new StirTheGrave()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getTargetCardIds()).containsExactly(target.getId());
        assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    void passesPriorityWhenNoGraveyardCreatureManaCostIsPayable() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(aiPlayer, new BackFromTheBrink());
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
        forest.tap();
        harness.setGraveyard(aiPlayer, List.of(new LlanowarElves()));
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);

        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(gameData.priorityPassedBy).contains(aiPlayer.getId());
    }

    @Test
    void paysForAndExilesTheAffordableGraveyardCreature() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        LlanowarElves affordableCreature = new LlanowarElves();

        harness.addToBattlefield(aiPlayer, new BackFromTheBrink());
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
        harness.setGraveyard(aiPlayer, List.of(affordableCreature, new GrizzlyBears()));
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);

        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(forest.isTapped()).isTrue();
        assertThat(gameData.interaction.isAwaitingInput()).isTrue();

        engine.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId()))
                .extracting(Card::getId)
                .doesNotContain(affordableCreature.getId());
        assertThat(gameData.stack).hasSize(1);
    }

    @Test
    void castsSoulsOfTheLostByDiscardingWithoutAlsoSacrificing() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        harness.addMana(aiPlayer, ManaColor.BLACK, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        Permanent permanent = harness.addToBattlefieldAndReturn(aiPlayer, new HowlingMine());
        SoulsOfTheLost soulsOfTheLost = new SoulsOfTheLost();
        GrizzlyBears discardedCard = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(soulsOfTheLost, discardedCard));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard()).isSameAs(soulsOfTheLost);
            assertThat(gameData.playerGraveyards.get(aiPlayer.getId())).containsExactly(discardedCard);
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).contains(permanent);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsSpellWithMultiPermanentSacrificeCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new HowlingMine());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
        }
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        harness.setHand(aiPlayer, List.of(new PhyrexianTribute()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getCard().getName()).isEqualTo("Phyrexian Tribute");
            assertThat(gameData.playerGraveyards.get(aiPlayer.getId()))
                    .extracting(Card::getName)
                    .containsExactly("Grizzly Bears", "Grizzly Bears");
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Sacrifices half its lands, rounded up, as the additional cost of casting Tectonic Split")
    void castsSpellWithFractionRoundedUpLandSacrificeCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        harness.setHand(aiPlayer, List.of(new TectonicSplit()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Tectonic Split"));
            assertThat(gameData.playerGraveyards.get(aiPlayer.getId()))
                    .hasSize(4)
                    .allMatch(card -> card.hasType(CardType.LAND));
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                    .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                    .hasSize(3);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsTorgaarWithSacrificeCostReduction() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Permanent fodder = harness.addToBattlefieldAndReturn(aiPlayer, new TolarianScholar());
        harness.addMana(aiPlayer, ManaColor.BLACK, 2);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 4);
        TorgaarFamineIncarnate torgaar = new TorgaarFamineIncarnate();
        harness.setHand(aiPlayer, List.of(torgaar));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getCard()).isSameAs(torgaar);
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).doesNotContain(fodder);
    }

    @Test
    void declaresAttackersForMindslaveredPlayer() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player controlled = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent berserkers = mindslavedAttackerDeclaration(harness);

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(berserkers.isAttacking()).isTrue();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isAttacking);
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        assertThat(controlled.getId()).isEqualTo(gameData.activePlayerId);
    }

    @Test
    void declaresBlockersAfterMindslaveredPlayerAttacks() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();

        Permanent berserkers = mindslavedAttackerDeclaration(harness);
        Permanent blocker = gameData.playerBattlefields.get(aiPlayer.getId()).getLast();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            assertThat(berserkers.isAttacking()).isTrue();
            assertThat(gameData.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNotNull();

            engine.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    void assignsRiseFromTheWreckCardsToDistinctTargetGroups() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new HillGiant();
        Card thirdCreature = new TolarianScholar();
        RiseFromTheWreck spell = new RiseFromTheWreck();

        harness.setGraveyard(aiPlayer, List.of(firstCreature, secondCreature, thirdCreature));
        harness.setHand(aiPlayer, List.of(spell));
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            engine.handleEvent(AiDecisionKind.INTERACTION);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.interaction.isAwaitingInput()).isFalse();
            assertThat(gameData.stack).hasSize(1);
            StackEntry entry = gameData.stack.getFirst();
            assertThat(entry.getCard()).isSameAs(spell);
            assertThat(entry.getTargetCardIds())
                    .hasSize(2)
                    .isSubsetOf(firstCreature.getId(), secondCreature.getId(), thirdCreature.getId());
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void castsChokingVinesAtAlreadyBlockedAttackerWithGroupedTarget() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player defender = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(defender, new GrizzlyBears());
        blocker.setBlocking(true);
        blocker.addBlockingTargetId(attacker.getId());

        ChokingVines chokingVines = new ChokingVines();
        harness.setHand(aiPlayer, List.of(chokingVines));
        harness.addMana(aiPlayer, ManaColor.GREEN, 3);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).hasSize(1);
            StackEntry entry = gameData.stack.getFirst();
            assertThat(entry.getCard()).isSameAs(chokingVines);
            assertThat(entry.getXValue()).isEqualTo(1);
            assertThat(entry.getTargetId()).isEqualTo(attacker.getId());
            harness.passBothPriorities();
            assertThat(attacker.getMarkedDamage()).isEqualTo(1);
        } finally {
            watcher.uninstall();
        }
    }

    /**
     * Hands the AI seat control of player1's turn through a real Mindslaver activation and stops in
     * that turn's declare-attackers step, returning the controlled player's must-attack creature.
     *
     * <p>The engine addresses the attacker decision to the controller while the interaction stays
     * owned by the controlled player, so the AI has to declare from a battlefield that is not its
     * own. The controlled player is deliberately given more permanents than the AI seat and the
     * must-attack creature is put last, so an engine reading its own battlefield can only produce
     * indices that name something else — or nothing at all.
     */
    private Permanent mindslavedAttackerDeclaration(GameTestHarness harness) {
        GameData gameData = harness.getGameData();
        Player controlled = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Set<TurnStep> mainPhaseStops = Set.of(TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN);
        for (Player player : List.of(controlled, aiPlayer)) {
            gameData.playerAutoStopSteps.put(player.getId(), ConcurrentHashMap.newKeySet());
            gameData.playerAutoStopSteps.get(player.getId()).addAll(mainPhaseStops);
        }

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(aiPlayer, new Mindslaver());
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 4);
        harness.activateAbility(aiPlayer, 0, null, controlled.getId());
        harness.passBothPriorities();

        // Roll into the controlled player's turn, where the control actually takes effect.
        harness.forceStep(TurnStep.CLEANUP);
        harness.passBothPriorities();
        assertThat(gameData.activePlayerId).isEqualTo(controlled.getId());
        assertThat(gameData.mindControlledPlayerId()).isEqualTo(controlled.getId());
        assertThat(gameData.mindControllerPlayerId()).isEqualTo(aiPlayer.getId());

        Permanent ownBears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        ownBears.setSummoningSick(false);

        for (int i = 0; i < 3; i++) {
            harness.addToBattlefieldAndReturn(controlled, new Forest()).setSummoningSick(false);
        }
        Permanent berserkers = harness.addToBattlefieldAndReturn(controlled, new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        return berserkers;
    }

    /**
     * Sets up a one-attacker combat: {@code attackerCard} attacking for {@link GameTestHarness#getPlayer1()},
     * {@code blockerCard} untapped for the AI seat. Returns the blocker so the test can assert on it.
     */
    private Permanent blockScenario(GameTestHarness harness, Card attackerCard, Card blockerCard) {
        Permanent attacker = harness.addToBattlefieldAndReturn(harness.getPlayer1(), attackerCard);
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(harness.getPlayer2(), blockerCard);
        blocker.setSummoningSick(false);
        return blocker;
    }

    /**
     * Attaches an Awesome Presence controlled by the attacking player to the sole attacker, so
     * every blocker declared against it costs the AI an extra {3}.
     */
    private void enchantAttackerWithAwesomePresence(GameTestHarness harness) {
        Permanent attacker = harness.getGameData().playerBattlefields.get(harness.getPlayer1().getId()).stream()
                .filter(Permanent::isAttacking)
                .findFirst()
                .orElseThrow();
        Permanent aura = harness.addToBattlefieldAndReturn(harness.getPlayer1(), new AwesomePresence());
        aura.setAttachedTo(attacker.getId());
    }

    /**
     * Opens blocker declaration and lets the Random AI declare, asserting the engine took the
     * declaration as sent. The AI answers "yes" to every optional decision, so it declares every
     * block it believes legal; the engine rejecting one is only logged before the AI falls back to
     * no blockers, so declining to block and being refused a block are indistinguishable on the
     * board and the log is the only place they differ.
     */
    private void declareBlockersAsRandomAi(GameTestHarness harness) {
        harness.forceActivePlayer(harness.getPlayer1());
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, harness.getPlayer2());
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    void keepsRandomAttackerGroupPayableWhenOneAttackerHasCreatureTapCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent support = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        support.setSummoningSick(false);
        Permanent warrior = harness.addToBattlefieldAndReturn(aiPlayer, new HollowWarrior());
        warrior.setSummoningSick(false);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gameData.turnHistory(), support.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gameData.turnHistory(), warrior.getId())).isFalse();
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Casts an effectless spell that only declares a target with a legal target")
    void castsEffectlessTargetedSpellWithATarget() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        Permanent bears = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        Indicate indicate = new Indicate();
        harness.setHand(aiPlayer, List.of(indicate));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(indicate);
                List<UUID> permanentIds = new ArrayList<>(List.of(bears.getId()));
                gameData.playerBattlefields.get(aiPlayer.getId())
                        .forEach(permanent -> permanentIds.add(permanent.getId()));
                assertThat(entry.getTargetId()).isIn(permanentIds);
            });
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Casts Grafted Growth with only a land target, leaving its ETB creature target to the trigger")
    void castsAuraWithTriggerTargetGroupWithOnlyItsEnchantTarget() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();

        harness.addToBattlefield(opponent, new Forest());
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        GraftedGrowth graftedGrowth = new GraftedGrowth();
        harness.setHand(aiPlayer, List.of(graftedGrowth));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            List<UUID> landIds = new ArrayList<>();
            gameData.forEachPermanent((playerId, permanent) -> {
                if (permanent.getCard().hasType(CardType.LAND)) {
                    landIds.add(permanent.getId());
                }
            });
            assertThat(gameData.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(graftedGrowth);
                assertThat(entry.getTargetId()).isIn(landIds);
                assertThat(entry.getTargetIds()).isNullOrEmpty();
            });
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Casts Drown in Dreams announcing its X beside its modes and pays the whole cost")
    @CardUsed({DrownInDreams.class, Island.class})
    void paysFullCostOfXCostModalSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        DrownInDreams drownInDreams = new DrownInDreams();
        harness.setHand(aiPlayer, List.of(drownInDreams));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(drownInDreams.getId());
                assertThat(entry.getXValue()).isEqualTo(1);
            });
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                    .filteredOn(Permanent::isTapped)
                    .hasSize(4);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Casts Doomsday Confluence announcing an X equal to its number of modes and pays both X")
    @CardUsed({DoomsdayConfluence.class, Swamp.class})
    void castsChooseXModesSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
        }
        DoomsdayConfluence doomsdayConfluence = new DoomsdayConfluence();
        harness.setHand(aiPlayer, List.of(doomsdayConfluence));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(doomsdayConfluence.getId()));
            // {X}{X}{B} with four Swamps: X = 1, so three Swamps pay for it.
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                    .filteredOn(Permanent::isTapped)
                    .hasSize(3);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Casts Doomsday Confluence with X equal to its number of modes while an opponent controls Trinisphere")
    @CardUsed({DoomsdayConfluence.class, Swamp.class, Trinisphere.class})
    void castsChooseXModesSpellUnderMinimumTotalCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.addToBattlefield(harness.getPlayer1(), new Trinisphere());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
        }
        DoomsdayConfluence doomsdayConfluence = new DoomsdayConfluence();
        harness.setHand(aiPlayer, List.of(doomsdayConfluence));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(doomsdayConfluence.getId()));
            // {X}{X}{B} with X = 1 costs three, so Trinisphere adds nothing to it.
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                    .filteredOn(Permanent::isTapped)
                    .hasSize(3);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Casts Silvergill Mentor for its {2} with exactly four lands while an opponent controls Trinisphere")
    @CardUsed({SilvergillMentor.class, Island.class, Trinisphere.class})
    void castsBeholdOrPaySpellUnderMinimumTotalCost() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.addToBattlefield(harness.getPlayer1(), new Trinisphere());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        SilvergillMentor mentor = new SilvergillMentor();
        harness.setHand(aiPlayer, List.of(mentor));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(mentor.getId()));
            assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Casts Sevinne's Reclamation from hand with its graveyard target and returns that card")
    @CardUsed({SevinnesReclamation.class, GrizzlyBears.class, Plains.class})
    void castsSpellWithBoundGraveyardTargetGroupFromHand() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Plains());
        }
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(aiPlayer, List.of(bears));
        SevinnesReclamation reclamation = new SevinnesReclamation();
        harness.setHand(aiPlayer, List.of(reclamation));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard()).isSameAs(reclamation));
        } finally {
            watcher.uninstall();
        }

        harness.passBothPriorities();

        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(bears.getId());
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId())).containsExactly(reclamation);
    }

    @Test
    @DisplayName("Returns creature cards within Moorland Rescuer's total power limit instead of getting stuck")
    @CardUsed({MoorlandRescuer.class, HillGiant.class, GrizzlyBears.class, LlanowarElves.class, WrathOfGod.class})
    void choosesCardsWithinMoorlandRescuersTotalPower() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Card giant = new HillGiant();
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Permanent rescuer = harness.addToBattlefieldAndReturn(aiPlayer, new MoorlandRescuer());
        harness.setGraveyard(aiPlayer, List.of(giant, bears, elves));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(aiPlayer, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gameData.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNotNull();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        engine.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrder(giant.getId(), elves.getId());
        assertThat(gameData.playerGraveyards.get(aiPlayer.getId())).contains(bears);
        assertThat(gameData.getPlayerExiledCards(aiPlayer.getId())).contains(rescuer.getCard());
    }

    @Test
    @DisplayName("Targets two sorcery cards of the same graveyard for Spellweaver Helix's ETB")
    @CardUsed({SpellweaverHelix.class, Fabricate.class, SylvanScrying.class})
    void targetsCardsOfOneGraveyardForSpellweaverHelix() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        List<Card> own = List.of(new Fabricate(), new SylvanScrying(), new Fabricate());
        harness.setGraveyard(opponent, List.of(new Fabricate(), new SylvanScrying()));
        harness.setGraveyard(aiPlayer, own);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(aiPlayer, new SpellweaverHelix(), "{3}");
        harness.passBothPriorities();

        assertThat(gameData.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .hasSize(5);

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.INTERACTION);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.interaction.isAwaitingInput()).isFalse();
            assertThat(gameData.stack).singleElement().satisfies(entry -> assertThat(entry.getTargetCardIds())
                    .containsExactly(own.get(0).getId(), own.get(1).getId()));
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Targets exactly one instant or sorcery card in each graveyard for Mysterious Stranger's ETB")
    @CardUsed({MysteriousStranger.class, Shock.class, LightningBolt.class})
    void targetsOneCardPerGraveyardForMysteriousStranger() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        Shock ownFirst = new Shock();
        LightningBolt ownSecond = new LightningBolt();
        Shock opponentFirst = new Shock();
        LightningBolt opponentSecond = new LightningBolt();
        harness.setGraveyard(aiPlayer, List.of(ownFirst, ownSecond));
        harness.setGraveyard(opponent, List.of(opponentFirst, opponentSecond));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(aiPlayer, new MysteriousStranger(), "{2}{R}{R}");
        harness.passBothPriorities();

        assertThat(gameData.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNotNull();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.INTERACTION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        StackEntry trigger = gameData.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Mysterious Stranger"))
                .findFirst()
                .orElseThrow();
        assertThat(trigger.getTargetCardIds())
                .containsExactlyInAnyOrder(ownFirst.getId(), opponentFirst.getId());
    }

    @Test
    @CardUsed({BondOfAgony.class, Swamp.class, Mountain.class, TreasonousOgre.class})
    @DisplayName("Pays Bond of Agony's X life after making its mana with Treasonous Ogre")
    void leavesLifeForBondOfAgony() {
        for (int seed = 0; seed < 5; seed++) {
            GameTestHarness harness = new GameTestHarness();
            harness.skipMulligan();
            Player aiPlayer = harness.getPlayer1();
            GameData gameData = harness.getGameData();
            harness.addToBattlefield(aiPlayer, new Swamp());
            harness.addToBattlefield(aiPlayer, new Mountain());
            harness.addToBattlefield(aiPlayer, new TreasonousOgre());
            BondOfAgony bond = new BondOfAgony();
            harness.setHand(aiPlayer, List.of(bond));
            harness.setLife(aiPlayer, 19);
            harness.forceActivePlayer(aiPlayer);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random(seed) {
                @Override
                public int nextInt(int bound) {
                    return bound - 1;
                }
            });
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                engine.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(gameData.stack).anyMatch(entry -> entry.getCard() == bond && entry.getXValue() == 5);
            // Four {R} for 12 life, and 5 life for X.
            assertThat(gameData.getLife(aiPlayer.getId())).isEqualTo(2);
        }
    }

    @Test
    @CardUsed({GlimpseTheCore.class, TalismanOfUnity.class, DimirSignet.class, StrongBack.class, KillianInkDuelist.class,
            GrizzlyBears.class, Forest.class})
    @DisplayName("Does not begin a targetless mode it can't pay for because of a cost reduction for targeting")
    void doesNotCountOnTargetingReductionForTargetlessMode() {
        for (boolean reducesOnlyAuras : List.of(true, false)) {
            for (boolean payable : List.of(false, true)) {
                GameTestHarness harness = new GameTestHarness();
                harness.skipMulligan();
                Player aiPlayer = harness.getPlayer1();
                GameData gameData = harness.getGameData();
                if (reducesOnlyAuras) {
                    Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
                    harness.addToBattlefieldAndReturn(aiPlayer, new StrongBack()).setAttachedTo(bears.getId());
                } else {
                    harness.addToBattlefield(aiPlayer, new KillianInkDuelist());
                }
                // The Signet takes the Talisman's one mana, so the two never make {1}{G} together.
                harness.addToBattlefield(aiPlayer, new TalismanOfUnity());
                harness.addToBattlefield(aiPlayer, new DimirSignet());
                if (payable) {
                    harness.addToBattlefield(aiPlayer, new Forest());
                }
                GlimpseTheCore glimpse = new GlimpseTheCore();
                harness.setHand(aiPlayer, List.of(glimpse));
                harness.setLibrary(aiPlayer, List.of(new Forest()));
                harness.forceActivePlayer(aiPlayer);
                harness.forceStep(TurnStep.PRECOMBAT_MAIN);
                harness.clearPriorityPassed();
                RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random(0));
                FuzzLogWatcher watcher = FuzzLogWatcher.install();
                try {
                    engine.handleEvent(AiDecisionKind.GAME_STATE);

                    assertThat(watcher.drainFailures()).isEmpty();
                } finally {
                    watcher.uninstall();
                }
                if (payable) {
                    assertThat(gameData.stack).hasSize(1);
                    assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
                } else {
                    assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(glimpse);
                    assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);
                }
            }
        }
    }

    @Test
    @CardUsed({DuelForDominance.class, Forest.class, GrizzlyBears.class, TerrorOfThePeaks.class})
    @DisplayName("Does not begin Duel for Dominance at Terror of the Peaks without the 3 life targeting it costs")
    void doesNotTargetTerrorOfThePeaksWithoutTheLife() {
        for (int life : List.of(2, 3)) {
            GameTestHarness harness = new GameTestHarness();
            harness.skipMulligan();
            Player aiPlayer = harness.getPlayer1();
            GameData gameData = harness.getGameData();
            harness.addToBattlefield(aiPlayer, new Forest());
            harness.addToBattlefield(aiPlayer, new Forest());
            harness.addToBattlefield(aiPlayer, new GrizzlyBears());
            harness.addToBattlefield(harness.getPlayer2(), new TerrorOfThePeaks());
            DuelForDominance duel = new DuelForDominance();
            harness.setHand(aiPlayer, List.of(duel));
            harness.setLife(aiPlayer, life);
            harness.forceActivePlayer(aiPlayer);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random(0));
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                engine.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            if (life < 3) {
                assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(duel);
                assertThat(gameData.getLife(aiPlayer.getId())).isEqualTo(life);
            } else {
                assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
                assertThat(gameData.getLife(aiPlayer.getId())).isZero();
            }
        }
    }

    @Test
    @CardUsed({IcehideGolem.class, VizierOfTheMenagerie.class, Forest.class})
    @DisplayName("Does not try to pay {S} with nonsnow mana under Vizier of the Menagerie")
    void doesNotCastSnowCostWithoutSnowMana() {
        for (int seed = 0; seed < 5; seed++) {
            GameTestHarness harness = new GameTestHarness();
            harness.skipMulligan();
            Player aiPlayer = harness.getPlayer1();
            GameData gameData = harness.getGameData();
            harness.addToBattlefield(aiPlayer, new VizierOfTheMenagerie());
            harness.addToBattlefield(aiPlayer, new Forest());
            harness.addToBattlefield(aiPlayer, new Forest());
            harness.setLibrary(aiPlayer, List.of(new Forest()));
            IcehideGolem golem = new IcehideGolem();
            harness.setHand(aiPlayer, List.of(golem));
            harness.forceActivePlayer(aiPlayer);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random(seed));
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                engine.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(golem);
        }
    }

    @Test
    @CardUsed({Farmstead.class, FlockchaserPhantom.class, OrzhovSignet.class, Plains.class, Swamp.class})
    @DisplayName("Casts a spell with granted convoke, tapping a creature beside a mana source that costs mana")
    void castsSpellWithGrantedConvokeBesideSignet() {
        for (int seed = 0; seed < 5; seed++) {
            GameTestHarness harness = new GameTestHarness();
            harness.skipMulligan();
            Player aiPlayer = harness.getPlayer1();
            GameData gameData = harness.getGameData();
            harness.addToBattlefield(aiPlayer, new Plains());
            harness.addToBattlefield(aiPlayer, new Swamp());
            harness.addToBattlefield(aiPlayer, new OrzhovSignet());
            Permanent phantom = harness.addToBattlefieldAndReturn(aiPlayer, new FlockchaserPhantom());
            gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer("Flockchaser Phantom", null, aiPlayer.getId(),
                    new GrantConvokeToNextSpellThisTurnEffect(), aiPlayer.getId(), Duration.UNTIL_MATCHING_SPELL_CAST));
            harness.setHand(aiPlayer, List.of(new Farmstead()));
            harness.forceActivePlayer(aiPlayer);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.clearPriorityPassed();
            RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random(seed));
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                engine.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(phantom.isTapped()).as("seed %d", seed).isTrue();
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @CardUsed({FlockchaserPhantom.class, Plains.class, Island.class})
    @DisplayName("A multicolored creature convokes the color its caster's lands can't make")
    void multicoloredCreatureConvokesTheMissingColor(boolean plains) {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Player aiPlayer = harness.getPlayer1();
        harness.addToBattlefield(aiPlayer, plains ? new Plains() : new Island());
        Permanent phantom = harness.addToBattlefieldAndReturn(aiPlayer, new FlockchaserPhantom());
        Card spell = new Card();
        spell.setName("Convoke Test Creature");
        spell.setType(CardType.CREATURE);
        spell.setManaCost("{W}{U}");
        spell.setPower(2);
        spell.setToughness(2);
        spell.setKeywords(EnumSet.of(Keyword.CONVOKE));
        harness.setHand(aiPlayer, List.of(spell));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createEngine(harness, aiPlayer, new Random(0));
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(phantom.isTapped()).isTrue();
    }

    private RandomAiDecisionEngine createAlwaysActivateEngine(
            GameTestHarness harness, Player aiPlayer) {
        return createEngine(harness, aiPlayer, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }
        });
    }

    private RandomAiDecisionEngine createEngine(
            GameTestHarness harness, Player aiPlayer, Random random) {
        return new RandomAiDecisionEngine(
                harness.getGameData().id,
                aiPlayer,
                harness.getGameRegistry(),
                harness.getGameService(),
                harness.getGameQueryService(),
                harness.getBlockLegalityService(),
                harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(),
                harness.getCastingPermissionService(),
                harness.getTargetValidationService(),
                harness.getTargetLegalityService(),
                random,
                new FuzzTelemetry());
    }

    @Test
    @CardUsed({ApostlesBlessing.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Doesn't begin Apostle's Blessing at 1 life without white mana")
    void skipsPhyrexianManaSpellItCannotPayFor() {
        GameTestHarness harness = new GameTestHarness();
        Player aiPlayer = harness.getPlayer1();
        GameData gameData = harness.getGameData();
        harness.skipMulligan();
        RandomAiDecisionEngine engine = new RandomAiDecisionEngine(gameData.id, aiPlayer, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService(), new Random(1), new FuzzTelemetry());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        ApostlesBlessing blessing = new ApostlesBlessing();
        harness.setHand(aiPlayer, List.of(blessing));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.setLife(aiPlayer, 1);
        assertThat(engine.isSpellCastable(gameData, blessing,
                engine.manaManager.buildVirtualManaPool(gameData, aiPlayer.getId()))).isFalse();

        harness.setLife(aiPlayer, 3);
        assertThat(engine.isSpellCastable(gameData, blessing,
                engine.manaManager.buildVirtualManaPool(gameData, aiPlayer.getId()))).isTrue();
    }

    @Test
    @CardUsed({KrrikSonOfYawgmoth.class, Derelor.class, Swamp.class, Island.class})
    @DisplayName("Completes a Phyrexian mana cast whose cost Derelor increases by black mana")
    void castsPhyrexianManaSpellBesideColoredCostIncrease() {
        GameTestHarness harness = new GameTestHarness();
        Player aiPlayer = harness.getPlayer1();
        GameData gameData = harness.getGameData();
        harness.skipMulligan();
        RandomAiDecisionEngine engine = new RandomAiDecisionEngine(gameData.id, aiPlayer, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService(), new Random(1), new FuzzTelemetry());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Swamp());
            harness.addToBattlefield(aiPlayer, new Island());
        }
        harness.addToBattlefield(aiPlayer, new Derelor());
        KrrikSonOfYawgmoth krrik = new KrrikSonOfYawgmoth();
        harness.setHand(aiPlayer, List.of(krrik));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThat(engine.beginPlannedCast(gameData, engine.buildSpellCastingPlan(gameData, 0, null, false))).isTrue();

        assertThat(gameData.interaction.activeInteraction()).isNull();
        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(krrik.getId()));
        harness.assertLife(aiPlayer, 16);
    }

    @Test
    @CardUsed({HeirloomEpic.class, Plains.class, GrizzlyBears.class})
    @DisplayName("Taps a creature for the mana of Heirloom Epic's cost its lands can't pay")
    void tapsCreatureForManaItsLandsCannotPay() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent epic = harness.addToBattlefieldAndReturn(aiPlayer, new HeirloomEpic());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Plains());
        }
        List<Permanent> bears = List.of(harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()),
                harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()));
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).hasSize(1);
        assertThat(epic.isTapped()).isTrue();
        assertThat(bears.stream().filter(Permanent::isTapped)).hasSize(1);
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({HeirloomEpic.class, Plains.class, LlanowarElves.class})
    @DisplayName("Doesn't count a creature as both mana and a tap for Heirloom Epic, and taps no land in vain")
    void doesNotCountCreatureAsBothManaAndTap() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.addToBattlefield(aiPlayer, new HeirloomEpic());
        harness.addToBattlefield(aiPlayer, new Plains());
        harness.addToBattlefield(aiPlayer, new Plains());
        harness.addToBattlefieldAndReturn(aiPlayer, new LlanowarElves()).setSummoningSick(false);
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);
        assertThat(gameData.priorityPassedBy).contains(aiPlayer.getId());
    }

    @Test
    @CardUsed(SurvivorsMedKit.class)
    @DisplayName("Random AI announces the next mode once the first of \"choose one that hasn't been chosen\" is used")
    void choosesUnusedModeOfModalAbility() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent kit = harness.addToBattlefieldAndReturn(aiPlayer, new SurvivorsMedKit());
        kit.getChosenModeLabels().addAll(List.of("Stimpak — Draw a card."));
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(kit.getChosenModeLabels()).containsExactlyInAnyOrder(
                "Stimpak — Draw a card.", "Fancy Lads Snack Cakes — Create a Food token.");
    }

    @Test
    @CardUsed(SurvivorsMedKit.class)
    @DisplayName("Random AI targets a player for the last unused mode when only that mode targets")
    void targetsPlayerForLastUnusedMode() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent kit = harness.addToBattlefieldAndReturn(aiPlayer, new SurvivorsMedKit());
        kit.getChosenModeLabels().addAll(List.of("Stimpak — Draw a card.",
                "Fancy Lads Snack Cakes — Create a Food token."));
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getTargetId()).isIn(gameData.playerIds);
        assertThat(kit.getChosenModeLabels()).contains(
                "RadAway — Target player loses all rad counters. Sacrifice this artifact.");
    }

    @Test
    @CardUsed(SurvivorsMedKit.class)
    @DisplayName("Random AI passes instead of activating a modal ability whose modes were all chosen")
    void skipsModalAbilityWithoutUnusedMode() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent kit = harness.addToBattlefieldAndReturn(aiPlayer, new SurvivorsMedKit());
        kit.getChosenModeLabels().addAll(List.of("Stimpak — Draw a card.",
                "Fancy Lads Snack Cakes — Create a Food token.",
                "RadAway — Target player loses all rad counters. Sacrifice this artifact."));
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(kit.isTapped()).isFalse();
        assertThat(gameData.priorityPassedBy).contains(aiPlayer.getId());
    }

    @Test
    @CardUsed({Corpseweft.class, Swamp.class, Shock.class})
    @DisplayName("Random AI passes with its lands untapped when Corpseweft has no creature card to exile")
    void skipsCorpseweftWithoutCreatureCardInGraveyard() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.addToBattlefield(aiPlayer, new Corpseweft());
        Permanent firstSwamp = harness.addToBattlefieldAndReturn(aiPlayer, new Swamp());
        Permanent secondSwamp = harness.addToBattlefieldAndReturn(aiPlayer, new Swamp());
        harness.setGraveyard(aiPlayer, List.of(new Shock()));
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(firstSwamp.isTapped()).isFalse();
        assertThat(secondSwamp.isTapped()).isFalse();
        assertThat(gameData.priorityPassedBy).contains(aiPlayer.getId());
    }

    @Test
    @CardUsed({AllSunsDawn.class, Swamp.class, Shock.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Random AI casts All Suns' Dawn with at most one card of each color from a graveyard that also holds lands")
    void castsAllSunsDawnWithTargetsOfTheRightColors() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        Shock red = new Shock();
        Shock otherRed = new Shock();
        GrizzlyBears green = new GrizzlyBears();
        GrizzlyBears otherGreen = new GrizzlyBears();
        harness.setGraveyard(aiPlayer, List.of(new Swamp(), new Swamp(), red, otherRed, green, otherGreen));
        AllSunsDawn allSunsDawn = new AllSunsDawn();
        harness.setHand(aiPlayer, List.of(allSunsDawn));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            for (int i = 0; i < 5 && gameData.interaction.activeInteraction() != null; i++) {
                engine.handleEvent(AiDecisionKind.INTERACTION);
            }

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(spell -> {
            assertThat(spell.getCard()).isSameAs(allSunsDawn);
            assertThat(spell.getTargetCardIds()).isSubsetOf(red.getId(), otherRed.getId(), green.getId(), otherGreen.getId())
                    .doesNotContainSequence(red.getId(), otherRed.getId())
                    .doesNotContainSequence(otherRed.getId(), red.getId())
                    .doesNotContainSequence(green.getId(), otherGreen.getId())
                    .doesNotContainSequence(otherGreen.getId(), green.getId());
        });
    }

    @Test
    @CardUsed({SublimeEpiphany.class, StandardBearer.class, HillGiant.class, Island.class})
    @DisplayName("Random AI targets an opponent's Flagbearer with the mode it picks for a modal spell")
    void targetsFlagbearerWithModalSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(opponent, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(opponent, new StandardBearer());
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        SublimeEpiphany epiphany = new SublimeEpiphany();
        harness.setHand(aiPlayer, List.of(epiphany));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(epiphany.getId());
            assertThat(entry.getTargetId()).isEqualTo(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({PreyUpon.class, StandardBearer.class, HillGiant.class, AvatarOfMight.class, Forest.class})
    @DisplayName("Random AI fights an opponent's Flagbearer when its spell has a target on each side")
    void targetsFlagbearerWithMultiTargetSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(opponent, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(opponent, new StandardBearer());
        Permanent fighter = harness.addToBattlefieldAndReturn(aiPlayer, new AvatarOfMight());
        harness.addToBattlefield(aiPlayer, new Forest());
        PreyUpon preyUpon = new PreyUpon();
        harness.setHand(aiPlayer, List.of(preyUpon));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(preyUpon);
            assertThat(entry.getTargetIds()).containsExactly(fighter.getId(), flagbearer.getId());
        });
    }

    @Test
    @CardUsed({CometStorm.class, StandardBearer.class, HillGiant.class, Mountain.class})
    @DisplayName("Random AI aims an unkicked Comet Storm at an opponent's Flagbearer, its only target")
    void targetsFlagbearerWithUnkickedCometStorm() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 20; i++) {
            harness.addToBattlefield(opponent, new HillGiant());
        }
        Permanent flagbearer = harness.addToBattlefieldAndReturn(opponent, new StandardBearer());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        CometStorm cometStorm = new CometStorm();
        harness.setHand(aiPlayer, List.of(cometStorm));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(cometStorm);
            assertThat(entry.getTargetId() != null ? List.of(entry.getTargetId()) : entry.getTargetIds())
                    .containsExactly(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({LongstalkBrawl.class, HillGiant.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Random AI casts Longstalk Brawl without the gift, choosing both creatures that fight")
    void castsLongstalkBrawlWithBothTargetsWithoutGift() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefield(aiPlayer, new Forest());
        Permanent giant = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        LongstalkBrawl brawl = new LongstalkBrawl();
        harness.setHand(aiPlayer, List.of(brawl));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(brawl.getId());
            assertThat(entry.getTargetIds()).containsExactly(giant.getId(), bears.getId());
        });
    }

    @Test
    @CardUsed({WaxmaneBaku.class, GrizzlyBears.class, Plains.class})
    @DisplayName("Random AI passes priority when Waxmane Baku has no ki counters to remove")
    void passesPriorityWithoutWaxmaneBakuCounters() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.setHand(aiPlayer, List.of());
        harness.setHand(harness.getPlayer1(), List.of());
        Permanent baku = harness.addToBattlefieldAndReturn(aiPlayer, new WaxmaneBaku());
        baku.setCounterCount(CounterType.KI, 0);
        harness.addToBattlefield(aiPlayer, new Plains());
        harness.addToBattlefield(harness.getPlayer1(), new GrizzlyBears());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);

        engine.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gameData.interaction.activeInteraction()).isNull();
        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.priorityPassedBy).contains(aiPlayer.getId());
    }

    @Test
    @CardUsed({WaxmaneBaku.class, GrizzlyBears.class, Plains.class})
    @DisplayName("Random AI activates Waxmane Baku with X equal to the one creature it targets")
    void activatesWaxmaneBakuForOneTarget() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.setHand(aiPlayer, List.of());
        harness.setHand(harness.getPlayer1(), List.of());
        Permanent baku = harness.addToBattlefieldAndReturn(aiPlayer, new WaxmaneBaku());
        baku.setCounterCount(CounterType.KI, 2);
        harness.addToBattlefield(aiPlayer, new Plains());
        harness.addToBattlefield(harness.getPlayer1(), new GrizzlyBears());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);

        engine.handleEvent(AiDecisionKind.GAME_STATE);
        engine.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gameData.stack).hasSize(1);
        assertThat(baku.getCounterCount(CounterType.KI)).isEqualTo(1);
    }

    @Test
    @CardUsed({SearingBlaze.class, GrizzlyBears.class, Mountain.class})
    @DisplayName("Random AI casts Searing Blaze at the opponent and their creature while it controls no creature itself")
    void castsSearingBlazeWithoutCreatureOfItsOwn() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer1();
        Player opponent = harness.getPlayer2();
        Permanent bears = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.addToBattlefield(aiPlayer, new Mountain());
        SearingBlaze blaze = new SearingBlaze();
        harness.setHand(aiPlayer, List.of(blaze));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(blaze.getId());
            assertThat(entry.getTargetIds()).containsExactly(opponent.getId(), bears.getId());
        });
    }

    @Test
    @CardUsed({HulksThunderclap.class, GrizzlyBears.class, HowlingMine.class, Forest.class})
    @DisplayName("Random AI casts a spell whose last target needs a behold it can't pay, without that target")
    void castsHulksThunderclapWithoutBeholding() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer1();
        Player opponent = harness.getPlayer2();
        Permanent source = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        harness.addToBattlefield(opponent, new HowlingMine());
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.addToBattlefield(aiPlayer, new Forest());
        HulksThunderclap thunderclap = new HulksThunderclap();
        harness.setHand(aiPlayer, List.of(thunderclap));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(thunderclap.getId());
            assertThat(entry.getTargetIds()).containsExactly(source.getId(), victim.getId());
        });
    }

    @Test
    @CardUsed({Forcefield.class, WhiteLotusTile.class, GrizzlyBears.class})
    @DisplayName("Random AI keeps priority to activate an ability after choosing the color of the mana that pays for it")
    void activatesForcefieldWithManaOfAChosenColor() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        gameData.aiPlayerIds.add(aiPlayer.getId());
        harness.setHand(opponent, List.of());
        harness.setHand(aiPlayer, List.of());
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        harness.addToBattlefield(aiPlayer, new WhiteLotusTile());
        harness.addToBattlefield(aiPlayer, new Forcefield());
        harness.forceActivePlayer(opponent);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        gameData.priorityPassedBy.add(opponent.getId());

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            createAlwaysActivateEngine(harness, aiPlayer).handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isInstanceOf(Forcefield.class));
    }

    @Test
    @CardUsed({DiamondLion.class, VectisGloves.class})
    @DisplayName("Random AI does not sacrifice Diamond Lion for the mana to equip it")
    void doesNotSacrificeEquipTargetForItsMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.setHand(aiPlayer, List.of());
        harness.setHand(harness.getPlayer1(), List.of());
        Permanent lion = harness.addToBattlefieldAndReturn(aiPlayer, new DiamondLion());
        lion.setSummoningSick(false);
        harness.addToBattlefield(aiPlayer, new VectisGloves());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).contains(lion);
        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
        assertThat(gameData.priorityPassedBy).contains(aiPlayer.getId());
    }

    @Test
    @CardUsed({DiamondLion.class, VectisGloves.class, Mountain.class})
    @DisplayName("Random AI taps its lands to equip Diamond Lion")
    void equipsManaSacrificeCreatureWithOtherMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.setHand(aiPlayer, List.of());
        harness.setHand(harness.getPlayer1(), List.of());
        Permanent lion = harness.addToBattlefieldAndReturn(aiPlayer, new DiamondLion());
        lion.setSummoningSick(false);
        harness.addToBattlefield(aiPlayer, new VectisGloves());
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).contains(lion);
        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(lion.getId()));
    }

    @Test
    @CardUsed({DiamondLion.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Random AI doesn't count on Diamond Lion's mana, which can't be made while casting, for a creature in hand")
    void doesNotCountInstantSpeedManaForSpell() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.setHand(harness.getPlayer1(), List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(bears));
        Permanent lion = harness.addToBattlefieldAndReturn(aiPlayer, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());

        assertThat(engine.buildSpellCastingPlan(gameData, 0, null, false)).isNull();
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.playerHands.get(aiPlayer.getId())).containsExactly(bears);
        assertThat(gameData.playerBattlefields.get(aiPlayer.getId())).contains(lion, forest);
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @CardUsed({PulseOfLlanowar.class, Panharmonicon.class, Forest.class})
    @DisplayName("Random AI pays for a spell with basic lands whose mana Pulse of Llanowar makes a color of its choice")
    void paysWithLandsProducingAColorOfItsChoice() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.setHand(harness.getPlayer1(), List.of());
        Panharmonicon panharmonicon = new Panharmonicon();
        harness.setHand(aiPlayer, List.of(panharmonicon));
        harness.addToBattlefield(aiPlayer, new PulseOfLlanowar());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isSameAs(panharmonicon));
        assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({SpoilsOfWar.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("Random AI holds Spoils of War when it can't pay for the X its text defines")
    void holdsSpoilsOfWarWhenDefinedXIsUnaffordable() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, caster);
        harness.setHand(human, List.of());
        harness.setGraveyard(human, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        Permanent bears = harness.addToBattlefieldAndReturn(caster, new GrizzlyBears());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(caster, new Swamp());
        }
        SpoilsOfWar spoils = new SpoilsOfWar();
        harness.setHand(caster, List.of(spoils));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).isEmpty();
        assertThat(game.playerHands.get(caster.getId())).containsExactly(spoils);
        assertThat(game.playerBattlefields.get(caster.getId())).noneMatch(Permanent::isTapped);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed({SpoilsOfWar.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("Random AI casts Spoils of War for exactly the X its text defines, whatever more it could pay")
    void castsSpoilsOfWarForDefinedX() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, caster);
        harness.setHand(human, List.of());
        harness.setGraveyard(human, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        Permanent bears = harness.addToBattlefieldAndReturn(caster, new GrizzlyBears());
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(caster, new Swamp());
        }
        SpoilsOfWar spoils = new SpoilsOfWar();
        harness.setHand(caster, List.of(spoils));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(spoils);
            assertThat(entry.getXValue()).isEqualTo(3);
            assertThat(entry.getDamageAssignments()).isEqualTo(java.util.Map.of(bears.getId(), 3));
        });
        assertThat(game.playerBattlefields.get(caster.getId()).stream().filter(Permanent::isTapped)).hasSize(4);
    }

    @Test
    @CardUsed({WaterWhip.class, InspiringStatuary.class, Meekstone.class, OrzhovSignet.class, GrizzlyBears.class,
            TurntimberBasilisk.class, Island.class})
    @DisplayName("Random AI taps its creatures and artifacts once each for a waterbend cost and improvise")
    void waterbendsBesideImprovise() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, caster);
        harness.setHand(human, List.of());
        Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        List<Permanent> payers = new java.util.ArrayList<>();
        for (Card card : List.of(new Island(), new Island(), new InspiringStatuary(), new Meekstone(),
                new OrzhovSignet(), new GrizzlyBears(), new TurntimberBasilisk())) {
            Permanent payer = harness.addToBattlefieldAndReturn(caster, card);
            payer.setSummoningSick(false);
            payers.add(payer);
        }
        WaterWhip whip = new WaterWhip();
        harness.setHand(caster, List.of(whip));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(whip));
        assertThat(target.isTapped()).isFalse();
        assertThat(payers).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({WaterWhip.class, InspiringStatuary.class, Meekstone.class, OrzhovSignet.class, GrizzlyBears.class,
            Island.class})
    @DisplayName("Random AI doesn't begin a waterbend cast payable only by tapping an artifact for improvise too")
    void holdsWaterbendSpellPayableOnlyByTappingArtifactTwice() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, caster);
        harness.setHand(human, List.of());
        Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        List<Permanent> payers = new java.util.ArrayList<>();
        for (Card card : List.of(new Island(), new Island(), new InspiringStatuary(), new Meekstone(),
                new OrzhovSignet(), new GrizzlyBears())) {
            Permanent payer = harness.addToBattlefieldAndReturn(caster, card);
            payer.setSummoningSick(false);
            payers.add(payer);
        }
        WaterWhip whip = new WaterWhip();
        harness.setHand(caster, List.of(whip));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).isEmpty();
        assertThat(game.playerHands.get(caster.getId())).containsExactly(whip);
        assertThat(target.isTapped()).isFalse();
        assertThat(payers).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({CrashingWave.class, LivingLands.class, GrizzlyBears.class, Island.class, Mountain.class, Forest.class})
    @DisplayName("Random AI waterbends for the greatest X it can pay, counting an animated Forest only once")
    void waterbendsWithoutCountingAnimatedForestTwice() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, caster);
        harness.setHand(human, List.of());
        harness.addToBattlefield(human, new GrizzlyBears());
        harness.addToBattlefield(caster, new LivingLands());
        List<Permanent> payers = new java.util.ArrayList<>();
        for (Card card : List.of(new Island(), new Island(), new Mountain(), new Forest(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears())) {
            payers.add(harness.addToBattlefieldAndReturn(caster, card));
        }
        payers.forEach(payer -> payer.setSummoningSick(false));
        CrashingWave wave = new CrashingWave();
        harness.setHand(caster, List.of(wave));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(wave);
            assertThat(entry.getXValue()).isEqualTo(5);
        });
        assertThat(payers).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({BenevolentRiverSpirit.class, SkyDiamond.class, LlanowarElves.class, GrizzlyBears.class, Island.class})
    @DisplayName("Random AI doesn't begin a waterbend {5} cast payable only by tapping a mana creature twice")
    void holdsWaterbendSpellPayableOnlyByTappingCreatureTwice() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, caster);
        harness.setHand(human, List.of());
        for (Card card : List.of(new Island(), new SkyDiamond(), new LlanowarElves(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears())) {
            harness.addToBattlefieldAndReturn(caster, card).setSummoningSick(false);
        }
        BenevolentRiverSpirit spirit = new BenevolentRiverSpirit();
        harness.setHand(caster, List.of(spirit));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).isEmpty();
        assertThat(game.playerHands.get(caster.getId())).containsExactly(spirit);
        assertThat(game.playerBattlefields.get(caster.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({KataraWaterTribesHope.class, Island.class})
    @DisplayName("Random AI announces X 1, not 0, for an ability whose X can't be 0")
    void announcesLeastLegalXForAbility() {
        GameTestHarness harness = new GameTestHarness();
        Player activator = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, activator);
        Permanent katara = harness.addToBattlefieldAndReturn(activator, new KataraWaterTribesHope());
        harness.addToBattlefield(activator, new Island());
        harness.setHand(activator, List.of());
        harness.forceActivePlayer(activator);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            if (game.interaction.isAwaitingInput()) {
                engine.handleEvent(AiDecisionKind.INTERACTION);
            }
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(katara.getCard());
            assertThat(entry.getXValue()).isEqualTo(1);
        });
    }

    @Test
    @CardUsed({SelectiveSnare.class, SerraAngel.class, GrizzlyBears.class, HillGiant.class, Island.class})
    @DisplayName("Random AI casts Selective Snare only at creatures that share the type it chooses")
    void castsSelectiveSnareAtCreaturesOfOneType() {
        GameTestHarness harness = new GameTestHarness();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createEngine(harness, caster, new Random() {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        harness.addToBattlefield(harness.getPlayer1(), new SerraAngel());
        harness.addToBattlefield(harness.getPlayer1(), new GrizzlyBears());
        harness.addToBattlefield(harness.getPlayer1(), new HillGiant());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(caster, new Island());
        }
        SelectiveSnare snare = new SelectiveSnare();
        harness.setHand(caster, List.of(snare));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(snare);
            assertThat(entry.getXValue()).isEqualTo(1);
        });
    }

    @Test
    @CardUsed({StensiaBanquet.class, Mountain.class})
    @DisplayName("Random AI targets an opponent, never itself, with a spell that targets an opponent or planeswalker")
    void targetsOnlyOpponentWithStensiaBanquet() {
        GameTestHarness harness = new GameTestHarness();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        // Picks the caster whenever both players are offered, whatever their order.
        int casterIndex = new ArrayList<>(game.playerIds).indexOf(caster.getId());
        RandomAiDecisionEngine engine = createEngine(harness, caster, new Random() {
            @Override
            public int nextInt(int bound) {
                return Math.min(casterIndex, bound - 1);
            }
        });
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(caster, new Mountain());
        }
        StensiaBanquet banquet = new StensiaBanquet();
        harness.setHand(caster, List.of(banquet));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(banquet);
            assertThat(entry.getTargetId()).isEqualTo(harness.getPlayer1().getId());
        });
    }

    @Test
    @CardUsed({UlalekFusedAtrocity.class, StrongBack.class, PrismaticLens.class, GrizzlyBears.class, Forest.class,
            Mountain.class})
    @DisplayName("Random AI with an Aura that makes other Auras cheaper begins no untargeted cast its mana can't pay")
    void beginsNoUnpayableUntargetedCastBesideTargetingReduction() {
        GameTestHarness harness = new GameTestHarness();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createEngine(harness, caster, new Random(1));
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(caster, new Mountain());
            harness.addToBattlefield(caster, new Forest());
        }
        harness.addToBattlefield(caster, new PrismaticLens());
        Permanent bears = harness.addToBattlefieldAndReturn(caster, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(caster, new StrongBack()).setAttachedTo(bears.getId());
        UlalekFusedAtrocity ulalek = new UlalekFusedAtrocity();
        harness.setHand(caster, List.of(ulalek));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).isEmpty();
        assertThat(game.playerHands.get(caster.getId())).containsExactly(ulalek);
    }

    @Test
    @CardUsed({HullbreakerHorror.class, SolRing.class, TalismanOfConviction.class, Forest.class})
    @DisplayName("Random AI chooses no mode for Hullbreaker Horror when it could only return its own permanents")
    void declinesHullbreakerHorrorModeThatOnlyHitsItself() {
        GameTestHarness harness = new GameTestHarness();
        Player opponent = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createEngine(harness, caster, new Random(1));
        harness.addToBattlefield(caster, new HullbreakerHorror());
        Permanent talisman = harness.addToBattlefieldAndReturn(caster, new TalismanOfConviction());
        harness.addToBattlefield(opponent, new Forest());
        castSolRing(harness, caster);

        engine.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(game.interaction.activeInteraction()).isNull();
        assertThat(game.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isInstanceOf(SolRing.class));
        assertThat(game.playerBattlefields.get(caster.getId())).contains(talisman);
    }

    @Test
    @CardUsed({HullbreakerHorror.class, SolRing.class, TalismanOfConviction.class, GrizzlyBears.class})
    @DisplayName("Random AI returns an opponent's permanent with Hullbreaker Horror, not its own")
    void returnsOpponentsPermanentWithHullbreakerHorror() {
        GameTestHarness harness = new GameTestHarness();
        Player opponent = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        RandomAiDecisionEngine engine = createEngine(harness, caster, new Random(1));
        harness.addToBattlefield(caster, new HullbreakerHorror());
        Permanent talisman = harness.addToBattlefieldAndReturn(caster, new TalismanOfConviction());
        Permanent bears = harness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
        castSolRing(harness, caster);

        engine.handleEvent(AiDecisionKind.INTERACTION);
        engine.handleEvent(AiDecisionKind.INTERACTION);
        harness.passBothPriorities();

        assertThat(game.playerBattlefields.get(opponent.getId())).doesNotContain(bears);
        assertThat(game.playerHands.get(opponent.getId())).contains(bears.getCard());
        assertThat(game.playerBattlefields.get(caster.getId())).contains(talisman);
    }

    /** Has {@code caster} cast Sol Ring in its main phase, so that its Hullbreaker Horror asks for a mode. */
    private static void castSolRing(GameTestHarness harness, Player caster) {
        harness.setHand(caster, List.of(new SolRing()));
        harness.addMana(caster, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castArtifact(caster, 0);
        assertThat(harness.getGameData().interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.ColorChoice.class);
    }

    @Test
    @CardUsed({UrnOfGodfire.class, UnstableMutation.class, GrizzlyBears.class})
    @DisplayName("Random AI pays {U} by turning its floating {R}{R} into blue mana with Urn of Godfire")
    void castsByConvertingItsFloatingMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        harness.addToBattlefield(aiPlayer, new UrnOfGodfire());
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        Card mutation = new UnstableMutation();
        harness.setHand(aiPlayer, List.of(mutation));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(aiPlayer, ManaColor.RED, 2);

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gameData.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard()).isSameAs(mutation));
            assertThat(gameData.playerManaPools.get(aiPlayer.getId()).getTotalAllMana()).isZero();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @CardUsed({WinterBlast.class, MistmeadowSkulk.class, SuntailHawk.class})
    @DisplayName("Random AI lowers X when the spell's mana value at a greater X would leave too few legal targets")
    void lowersXOfXTargetSpellForProtectionFromManaValue() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Player opponent = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        Permanent hawk = harness.addToBattlefieldAndReturn(opponent, new SuntailHawk());
        Permanent skulk = harness.addToBattlefieldAndReturn(opponent, new MistmeadowSkulk());
        WinterBlast blast = new WinterBlast();
        harness.setHand(caster, List.of(blast));
        harness.addMana(caster, ManaColor.GREEN, 3); // X=2 affordable, but mana value 3 can't target the Skulk
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        RandomAiDecisionEngine engine = createEngine(harness, caster, new Random() {
            @Override
            public boolean nextBoolean() {
                return true;
            }

            @Override
            public int nextInt(int bound) {
                return bound - 1; // the greatest X on offer
            }
        });

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(game.stack).hasSize(1);
        assertThat(game.stack.getFirst().getCard()).isSameAs(blast);
        assertThat(game.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(game.stack.getFirst().getTargetId()).isIn(hawk.getId(), skulk.getId());
    }

    @Test
    @CardUsed({CollisionColossus.class, TeferiMageOfZhalfir.class, Forest.class, Mountain.class})
    @DisplayName("Random AI casts a split card's half in its main phase while an opponent's Teferi holds it to sorcery timing")
    void castsSplitHalfAtSorceryTimingUnderOpposingTeferi() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent teferi = harness.addToBattlefieldAndReturn(harness.getPlayer1(), new TeferiMageOfZhalfir());
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.addToBattlefield(aiPlayer, new Mountain());
        CollisionColossus collisionColossus = new CollisionColossus();
        harness.setHand(aiPlayer, List.of(collisionColossus));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(gameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(collisionColossus.getId());
            assertThat(entry.getTargetId()).isEqualTo(teferi.getId());
        });
    }

    @Test
    @CardUsed({ArcumsAstrolabe.class, PeriBrown.class, Plains.class})
    @DisplayName("Random AI doesn't try a snow-cost spell that only convoke and nonsnow lands could pay for")
    void doesNotConvokeSnowSymbol() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent peri = harness.addToBattlefieldAndReturn(aiPlayer, new PeriBrown());
        harness.addToBattlefield(aiPlayer, new Plains());
        harness.setHand(aiPlayer, List.of(new ArcumsAstrolabe()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(gameData.playerHands.get(aiPlayer.getId())).hasSize(1);
        assertThat(peri.isTapped()).isFalse();
    }

    @Test
    @CardUsed({WebOfLifeAndDestiny.class, WallOfRoots.class, Mountain.class, Forest.class})
    @DisplayName("Random AI convokes a creature that has a mana ability of its own for the colored mana its lands lack")
    void convokesManaCreatureForColoredMana() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        GameData gameData = harness.getGameData();
        Player aiPlayer = harness.getPlayer2();
        Permanent wall = harness.addToBattlefieldAndReturn(aiPlayer, new WallOfRoots());
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.setHand(aiPlayer, List.of(new WebOfLifeAndDestiny()));
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        RandomAiDecisionEngine engine = createAlwaysActivateEngine(harness, aiPlayer);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(gameData.playerHands.get(aiPlayer.getId())).isEmpty();
        assertThat(wall.isTapped()).isTrue();
    }
}
