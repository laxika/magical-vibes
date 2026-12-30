package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.t.TreasureKeeper;
import com.github.laxika.magicalvibes.cards.p.PhyrexianAltar;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.cards.e.EnclaveElite;
import com.github.laxika.magicalvibes.cards.t.TerrorOfThePeaks;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.m.MizzixsMastery;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.m.MistmeadowSkulk;
import com.github.laxika.magicalvibes.cards.w.WinterBlast;
import com.github.laxika.magicalvibes.cards.t.TalismanOfConviction;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.h.HullbreakerHorror;
import com.github.laxika.magicalvibes.cards.g.GruulSignet;
import com.github.laxika.magicalvibes.cards.h.HypnoticSpecter;
import com.github.laxika.magicalvibes.cards.i.InspiringStatuary;
import com.github.laxika.magicalvibes.cards.w.WaterWhip;
import com.github.laxika.magicalvibes.cards.t.TurntimberBasilisk;
import com.github.laxika.magicalvibes.cards.o.OrzhovSignet;
import com.github.laxika.magicalvibes.cards.m.Meekstone;
import com.github.laxika.magicalvibes.cards.m.MageTowerReferee;
import com.github.laxika.magicalvibes.cards.m.Manalith;
import com.github.laxika.magicalvibes.cards.r.RakdosSignet;
import com.github.laxika.magicalvibes.cards.s.SoulBurn;
import com.github.laxika.magicalvibes.cards.a.AvatarOfMight;
import com.github.laxika.magicalvibes.cards.p.PreyUpon;
import com.github.laxika.magicalvibes.cards.l.LivingLands;
import com.github.laxika.magicalvibes.cards.c.CrashingWave;
import com.github.laxika.magicalvibes.cards.c.CodieVociferousCodex;
import com.github.laxika.magicalvibes.cards.f.FlamescrollCelebrant;
import com.github.laxika.magicalvibes.cards.s.SpoilsOfWar;
import com.github.laxika.magicalvibes.cards.n.NilsDisciplineEnforcer;
import com.github.laxika.magicalvibes.cards.k.KazuulsCliffs;
import com.github.laxika.magicalvibes.cards.k.KayasGuile;
import com.github.laxika.magicalvibes.cards.k.KazuulsFury;
import com.github.laxika.magicalvibes.cards.s.ShrapnelBlast;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.s.SinisterWaltz;
import com.github.laxika.magicalvibes.cards.t.ThwartTheGrave;
import com.github.laxika.magicalvibes.cards.m.MarchOfOtherworldlyLight;
import com.github.laxika.magicalvibes.cards.m.MarchOfBurgeoningLife;
import com.github.laxika.magicalvibes.cards.d.DiamondLion;
import com.github.laxika.magicalvibes.model.effect.CanBlockAnyNumberOfCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MaximumCombatCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachAttackingCreatureEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.l.LeylineTyrant;
import com.github.laxika.magicalvibes.cards.l.LongstalkBrawl;
import com.github.laxika.magicalvibes.cards.s.Splinterfright;
import com.github.laxika.magicalvibes.cards.t.Terminate;
import com.github.laxika.magicalvibes.cards.s.StandardBearer;
import com.github.laxika.magicalvibes.cards.s.SublimeEpiphany;
import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves;
import com.github.laxika.magicalvibes.cards.t.TheColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.w.WaxmaneBaku;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.cards.s.SpikefieldCave;
import com.github.laxika.magicalvibes.cards.s.SpikefieldHazard;
import com.github.laxika.magicalvibes.cards.t.TalismanOfIndulgence;
import com.github.laxika.magicalvibes.cards.c.ConsumeSpirit;
import com.github.laxika.magicalvibes.cards.u.UlalekFusedAtrocity;
import com.github.laxika.magicalvibes.cards.c.CovetedJewel;
import com.github.laxika.magicalvibes.cards.p.PorcelainLegionnaire;
import com.github.laxika.magicalvibes.cards.p.PelakkaPredation;
import com.github.laxika.magicalvibes.cards.o.ObeliskOfEsper;
import com.github.laxika.magicalvibes.cards.f.FenHauler;
import com.github.laxika.magicalvibes.cards.t.Tyrranax;
import com.github.laxika.magicalvibes.cards.f.FistOfSuns;
import com.github.laxika.magicalvibes.cards.h.HeliodsIntervention;
import com.github.laxika.magicalvibes.cards.e.ExaltedSunborn;
import com.github.laxika.magicalvibes.cards.c.CloseEncounter;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.condition.ControlledCommanderAsCast;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;

import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.c.CloudsLimitBreak;
import com.github.laxika.magicalvibes.cards.g.GraftedGrowth;
import com.github.laxika.magicalvibes.cards.a.AbandonHope;
import com.github.laxika.magicalvibes.cards.a.AjanisResponse;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.e.EkunduCyclops;
import com.github.laxika.magicalvibes.cards.e.EntrancingMelody;
import com.github.laxika.magicalvibes.cards.e.Errantry;
import com.github.laxika.magicalvibes.cards.e.Evangelize;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.f.FaithOfTheDevoted;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.FieryJustice;
import com.github.laxika.magicalvibes.cards.f.FinaleOfPromise;
import com.github.laxika.magicalvibes.cards.f.FlameblastDragon;
import com.github.laxika.magicalvibes.cards.d.DefilerOfVigor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HootingMandrills;
import com.github.laxika.magicalvibes.cards.h.Hipparion;
import com.github.laxika.magicalvibes.cards.h.HollowWarrior;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.b.BorrowedHostility;
import com.github.laxika.magicalvibes.cards.b.BasalThrull;
import com.github.laxika.magicalvibes.cards.b.BlindingBeam;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.ArmoredPegasus;
import com.github.laxika.magicalvibes.cards.a.AlphaAuthority;
import com.github.laxika.magicalvibes.cards.a.ArchangelOfTithes;
import com.github.laxika.magicalvibes.cards.a.AshlingsCommand;
import com.github.laxika.magicalvibes.cards.c.ChampionOfThePath;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.c.CallerOfTheHunt;
import com.github.laxika.magicalvibes.cards.c.CradleClearcutter;
import com.github.laxika.magicalvibes.cards.c.CrypticCommand;
import com.github.laxika.magicalvibes.cards.c.CostlyPlunder;
import com.github.laxika.magicalvibes.cards.c.CurseOfEchoes;
import com.github.laxika.magicalvibes.cards.c.Crawlspace;
import com.github.laxika.magicalvibes.cards.d.DampingSphere;
import com.github.laxika.magicalvibes.cards.d.Dominate;
import com.github.laxika.magicalvibes.cards.d.DauthiMercenary;
import com.github.laxika.magicalvibes.cards.d.Derelor;
import com.github.laxika.magicalvibes.cards.d.Drought;
import com.github.laxika.magicalvibes.cards.d.DreamHalls;
import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.cards.g.GhostlyPrison;
import com.github.laxika.magicalvibes.cards.g.Galvanoth;
import com.github.laxika.magicalvibes.cards.g.GuffRewritesHistory;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.IslandSanctuary;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.j.JwariDisruption;
import com.github.laxika.magicalvibes.cards.k.KjeldoranRoyalGuard;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.l.Lure;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MerfolkOfThePearlTrident;
import com.github.laxika.magicalvibes.cards.m.Mindslaver;
import com.github.laxika.magicalvibes.cards.k.KolaghansCommand;
import com.github.laxika.magicalvibes.cards.m.MishrasCommand;
import com.github.laxika.magicalvibes.cards.c.CharixTheRagingIsle;
import com.github.laxika.magicalvibes.cards.c.ConfrontThePast;
import com.github.laxika.magicalvibes.cards.k.KasminaEnigmaSage;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.o.OrcishConscripts;
import com.github.laxika.magicalvibes.cards.o.OverlaidTerrain;
import com.github.laxika.magicalvibes.cards.o.Okk;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.cards.o.OpenTheWay;
import com.github.laxika.magicalvibes.cards.o.Opportunity;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PlanarOutburst;
import com.github.laxika.magicalvibes.cards.w.WildfireHowl;
import com.github.laxika.magicalvibes.cards.s.SoaringStoneglider;
import com.github.laxika.magicalvibes.cards.p.PhyrexianPurge;
import com.github.laxika.magicalvibes.cards.p.PostmortemLunge;
import com.github.laxika.magicalvibes.cards.p.PrimitiveJustice;
import com.github.laxika.magicalvibes.cards.p.Pyrokinesis;
import com.github.laxika.magicalvibes.cards.p.PyrrhicStrike;
import com.github.laxika.magicalvibes.cards.r.ReignOfChaos;
import com.github.laxika.magicalvibes.cards.r.Ramroller;
import com.github.laxika.magicalvibes.cards.r.RatsFeast;
import com.github.laxika.magicalvibes.cards.r.RiskFactor;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.s.SufferThePast;
import com.github.laxika.magicalvibes.cards.s.SelectiveSnare;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.SheerDrop;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VoidWinnower;
import com.github.laxika.magicalvibes.cards.s.SkeletalScrying;
import com.github.laxika.magicalvibes.cards.s.SaidDone;
import com.github.laxika.magicalvibes.cards.s.SpiritFlare;
import com.github.laxika.magicalvibes.cards.s.StrengthOfTheTajuru;
import com.github.laxika.magicalvibes.cards.t.Tromokratis;
import com.github.laxika.magicalvibes.cards.t.TheFourthDoctor;
import com.github.laxika.magicalvibes.cards.t.TheTenthDoctor;
import com.github.laxika.magicalvibes.cards.t.TwiceUponATimeUnlikelyMeeting;
import com.github.laxika.magicalvibes.cards.t.TolarianScholar;
import com.github.laxika.magicalvibes.cards.t.ToralfGodOfFury;
import com.github.laxika.magicalvibes.cards.t.TorgaarFamineIncarnate;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.TorrentOfSouls;
import com.github.laxika.magicalvibes.cards.t.TroveOfTemptation;
import com.github.laxika.magicalvibes.cards.u.Unbury;
import com.github.laxika.magicalvibes.cards.u.UrgentNecropsy;
import com.github.laxika.magicalvibes.cards.v.VanishIntoEternity;
import com.github.laxika.magicalvibes.cards.v.Victimize;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityContext;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("scryfall")
@ExtendWith(MockitoExtension.class)
class EasyAiDecisionEngineTest {

    @Mock private AiGameActions messageHandler;
    @Mock private GameQueryService gameQueryService;
    @Mock private BlockLegalityService blockLegalityService;
    @Mock private CombatAttackService combatAttackService;
    @Mock private GameActionAvailabilityService actionAvailabilityService;
    @Mock private com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;
    @Mock private com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;
    @Mock private com.github.laxika.magicalvibes.service.effect.TargetValidationService targetValidationService;

    private GameData gd;
    private Player aiPlayer;
    private GameRegistry gameRegistry;

    @BeforeEach
    void setUp() {
        ActiveStaticEffectStubs.stub(gameQueryService, Mockito.mock(ConditionEvaluationService.class));
        UUID gameId = UUID.randomUUID();
        aiPlayer = new Player(UUID.randomUUID(), "AI");
        Player opponent = new Player(UUID.randomUUID(), "Opponent");

        gd = new GameData(gameId, "test", aiPlayer.getId(), "AI");
        gd.status = GameStatus.RUNNING;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        gd.activePlayerId = aiPlayer.getId();
        gd.orderedPlayerIds.add(aiPlayer.getId());
        gd.orderedPlayerIds.add(opponent.getId());
        gd.playerIdToName.put(aiPlayer.getId(), "AI");
        gd.playerIdToName.put(opponent.getId(), "Opponent");
        gd.playerHands.put(aiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(opponent.getId(), Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(aiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(opponent.getId(), Collections.synchronizedList(new ArrayList<>()));
        gd.playerManaPools.put(aiPlayer.getId(), new ManaPool());
        gd.playerManaPools.put(opponent.getId(), new ManaPool());
        gd.playerLifeTotals.put(aiPlayer.getId(), 20);
        gd.playerLifeTotals.put(opponent.getId(), 20);
        gd.playerDecks.put(aiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(opponent.getId(), Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(aiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(opponent.getId(), Collections.synchronizedList(new ArrayList<>()));

        gameRegistry = new GameRegistry();
        gameRegistry.register(gd);

        Mockito.lenient().when(combatAttackService.requirementObeyingDeclaration(any(GameData.class), any()))
                .thenAnswer(invocation -> invocation.getArgument(1));
        Mockito.lenient().doAnswer(invocation -> {
            java.util.function.Supplier<?> queries = invocation.getArgument(1);
            return queries.get();
        }).when(gameQueryService).withQueryScope(any(GameData.class), any());
    }

    private EasyAiDecisionEngine createEngine() {
        AiTestPlayabilityStub.install(actionAvailabilityService, castingCostService, gameQueryService);
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                gd.id, aiPlayer, gameRegistry, messageHandler,
                gameQueryService, blockLegalityService, combatAttackService, actionAvailabilityService,
                castingCostService, castingPermissionService,
                targetValidationService,
                new com.github.laxika.magicalvibes.service.target.TargetLegalityService(gameQueryService,
                        new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(gameQueryService),
                        targetValidationService,
                        Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class),
                        new com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService(gameQueryService,
                                new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(gameQueryService)),
                        new com.github.laxika.magicalvibes.service.target.TargetabilityService(gameQueryService),
                        new com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups(gameQueryService,
                                new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(gameQueryService),
                                Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class))));
        return engine;
    }

    @Test
    @DisplayName("Easy AI preserves Spirit Flare's untapped target while paying mana")
    void preservesUntappedSpellTargetWhilePayingMana() {
        GameTestHarness testHarness = new GameTestHarness();
        Player human = testHarness.getPlayer1();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-easy-target-payment-test");
        testHarness.getSessionManager().registerPlayer(aiConn, testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine easyAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());

        Permanent clearcutter = testHarness.addToBattlefieldAndReturn(testAiPlayer, new CradleClearcutter());
        clearcutter.setSummoningSick(false);
        List<Permanent> plains = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            plains.add(testHarness.addToBattlefieldAndReturn(testAiPlayer, new Plains()));
        }
        Permanent attacker = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        SpiritFlare spiritFlare = new SpiritFlare();
        testHarness.setHand(testAiPlayer, List.of(spiritFlare));

        testHarness.forceActivePlayer(human);
        testHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();
        testGameData.priorityPassedBy.add(human.getId());

        easyAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(spiritFlare);
        assertThat(testGameData.stack.getFirst().getTargetIds())
                .containsExactly(clearcutter.getId(), attacker.getId());
        assertThat(clearcutter.isTapped()).isFalse();
        assertThat(plains).allMatch(Permanent::isTapped);
    }

    private Card whitePlainsCreature() {
        Card card = new Card();
        card.setName("White Plains Creature");
        card.setType(CardType.LAND);
        card.setAdditionalTypes(Set.of(CardType.CREATURE));
        card.setColors(List.of(CardColor.WHITE));
        card.setSubtypes(List.of(CardSubtype.PLAINS));
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    @Test
    @DisplayName("Easy AI uses Delve cards to reduce a spell's generic mana cost")
    void castsDelveSpellWithGraveyardReduction() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();

        FakeConnection aiConnection = new FakeConnection("ai-easy-delve-test");
        testHarness.getSessionManager().registerPlayer(
                aiConnection, testAiPlayer.getId(), testAiPlayer.getUsername());
        EasyAiDecisionEngine testAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(), testHarness.getGameService(),
                testHarness.getGameQueryService(), testHarness.getBlockLegalityService(),
                testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());

        for (int i = 0; i < 4; i++) {
            Permanent forest = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Forest());
            forest.setSummoningSick(false);
        }
        HootingMandrills mandrills = new HootingMandrills();
        testHarness.setHand(testAiPlayer, List.of(mandrills));
        testHarness.setGraveyard(testAiPlayer, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        testAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(mandrills);
        assertThat(testGameData.playerGraveyards.get(testAiPlayer.getId())).hasSize(3);
        assertThat(testGameData.getPlayerExiledCards(testAiPlayer.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Easy AI pays a battlefield-imposed sacrifice tax when casting a black spell")
    void castsBlackSpellWithDroughtTax() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        Player opponent = testHarness.getPlayer1();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();

        testHarness.addToBattlefield(opponent, new Drought());
        Permanent swamp = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Swamp());
        DauthiMercenary mercenary = new DauthiMercenary();
        testHarness.setHand(testAiPlayer, List.of(mercenary));
        testHarness.addMana(testAiPlayer, ManaColor.BLACK, 1);
        testHarness.addMana(testAiPlayer, ManaColor.COLORLESS, 2);
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        EasyAiDecisionEngine testAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(), testHarness.getGameService(),
                testHarness.getGameQueryService(), testHarness.getBlockLegalityService(),
                testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());

        testAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(mercenary);
        assertThat(testGameData.playerBattlefields.get(testAiPlayer.getId())).doesNotContain(swamp);
    }

    @Test
    @DisplayName("Easy AI taps its lands for Fist of Suns' cost and names it to cast a spell whose mana cost it can't pay")
    void namesPermanentsAlternativeCostWhenManaCostIsUnpayable() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();

        testHarness.addToBattlefield(testAiPlayer, new FistOfSuns());
        Tyrranax tyrranax = new Tyrranax();
        testHarness.setHand(testAiPlayer, List.of(tyrranax));
        List<Permanent> lands = new ArrayList<>();
        for (Card land : List.of(new Plains(), new Island(), new Swamp(), new Mountain(), new Forest())) {
            lands.add(testHarness.addToBattlefieldAndReturn(testAiPlayer, land));
        }
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        EasyAiDecisionEngine testAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(), testHarness.getGameService(),
                testHarness.getGameQueryService(), testHarness.getBlockLegalityService(),
                testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());

        testAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isSameAs(tyrranax));
        assertThat(lands).allMatch(Permanent::isTapped);
        assertThat(testGameData.playerManaPools.get(testAiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Easy AI taps enough mana to pay a colored spell-cost increase")
    void paysColoredSpellCostIncrease() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();

        testHarness.addToBattlefield(testAiPlayer, new Derelor());
        List<Permanent> manaSources = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            manaSources.add(testHarness.addToBattlefieldAndReturn(testAiPlayer, new Swamp()));
        }
        FaithOfTheDevoted faith = new FaithOfTheDevoted();
        testHarness.setHand(testAiPlayer, List.of(faith));
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        EasyAiDecisionEngine testAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(), testHarness.getGameService(),
                testHarness.getGameQueryService(), testHarness.getBlockLegalityService(),
                testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());

        testAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(faith);
        assertThat(manaSources).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Easy AI supplies Torgaar's sacrifice-based cost reduction")
    void castsTorgaarWithSacrificeCostReduction() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();

        Permanent fodder = testHarness.addToBattlefieldAndReturn(testAiPlayer, new TolarianScholar());
        TorgaarFamineIncarnate torgaar = new TorgaarFamineIncarnate();
        testHarness.setHand(testAiPlayer, List.of(torgaar));
        testHarness.addMana(testAiPlayer, ManaColor.BLACK, 2);
        testHarness.addMana(testAiPlayer, ManaColor.COLORLESS, 4);
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        FakeConnection aiConnection = new FakeConnection("ai-easy-torgaar-test");
        testHarness.getSessionManager().registerPlayer(
                aiConnection, testAiPlayer.getId(), testAiPlayer.getUsername());
        EasyAiDecisionEngine testAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(), testHarness.getGameService(),
                testHarness.getGameQueryService(), testHarness.getBlockLegalityService(),
                testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());

        testAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(torgaar);
        assertThat(testGameData.playerBattlefields.get(testAiPlayer.getId())).doesNotContain(fodder);
    }

    @Test
    @DisplayName("Easy AI does not spend a Costly Plunder sacrifice target for mana")
    void doesNotSpendCostlyPlunderSacrificeTargetForMana() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();

        Permanent basalThrull = testHarness.addToBattlefieldAndReturn(testAiPlayer, new BasalThrull());
        basalThrull.setSummoningSick(false);
        Permanent swamp = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Swamp());
        swamp.setSummoningSick(false);
        CostlyPlunder costlyPlunder = new CostlyPlunder();
        testHarness.setHand(testAiPlayer, List.of(costlyPlunder));
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        EasyAiDecisionEngine testAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(), testHarness.getGameService(),
                testHarness.getGameQueryService(), testHarness.getBlockLegalityService(),
                testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());

        testAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).isEmpty();
        assertThat(testGameData.playerHands.get(testAiPlayer.getId())).containsExactly(costlyPlunder);
        assertThat(testGameData.playerBattlefields.get(testAiPlayer.getId()))
                .containsExactly(basalThrull, swamp);
        assertThat(basalThrull.isTapped()).isFalse();
        assertThat(swamp.isTapped()).isFalse();
        assertThat(testGameData.playerManaPools.get(testAiPlayer.getId()).getTotal()).isZero();

        for (int i = 0; i < 2; i++) {
            Permanent additionalSwamp = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Swamp());
            additionalSwamp.setSummoningSick(false);
        }
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        testAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(costlyPlunder);
        assertThat(testGameData.playerHands.get(testAiPlayer.getId())).doesNotContain(costlyPlunder);
        assertThat(testGameData.playerBattlefields.get(testAiPlayer.getId())).doesNotContain(basalThrull);
    }

    @Nested
    @DisplayName("Land mana replacement payment")
    class LandManaReplacementPaymentTests {

        private GameTestHarness testHarness;
        private Player human;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            human = testHarness.getPlayer1();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-land-mana-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                    testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                    testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());
        }

        @Test
        @CardUsed({OverlaidTerrain.class, DampingSphere.class, Forest.class, Plains.class, ArmoredPegasus.class})
        @DisplayName("Easy AI plans a land's granted two-mana ability as the single {C} Damping Sphere makes it")
        void plansGrantedTwoManaLandAbilityUnderDampingSphere() {
            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
            testHarness.addToBattlefield(aiTestPlayer, new OverlaidTerrain());
            testHarness.addToBattlefield(human, new DampingSphere());
            Permanent forest = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new Forest());
            Permanent plains = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new Plains());
            forest.setSummoningSick(false);
            plains.setSummoningSick(false);
            Card spell = new ArmoredPegasus();
            testHarness.setHand(aiTestPlayer, List.of(spell));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(spell);
            assertThat(forest.isTapped()).isTrue();
            assertThat(plains.isTapped()).isTrue();
        }
    }

    @Nested
    @DisplayName("Modal spell targets")
    class ModalSpellTargetTests {

        private GameTestHarness testHarness;
        private Player human;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            human = testHarness.getPlayer1();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-modal-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                    testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                    testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());
        }

        private void giveAiPriority() {
            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
        }

        private void giveManaSources(java.util.function.Supplier<? extends Card> landFactory, int count) {
            for (int i = 0; i < count; i++) {
                Permanent permanent = new Permanent(landFactory.get());
                permanent.setSummoningSick(false);
                testGd.playerBattlefields.get(aiTestPlayer.getId()).add(permanent);
            }
        }

        /**
         * An {X} "choose one or more" spell: its play request carries the mode selection (a negative
         * encoding) where X would go, and announces its X beside it as the modal X (CR 601.2b).
         */
        private Card xCostChooseOneOrMoreSpell() {
            Card card = new Card();
            card.setName("X cost choose one or more");
            card.setType(CardType.SORCERY);
            card.setManaCost("{X}{2}{U}");
            card.addSpellEffect(ChooseOneEffect.oneOrMoreWhen(List.of(
                    new ChooseOneEffect.ChooseOneOption("Draw a card", new DrawCardEffect(1)),
                    new ChooseOneEffect.ChooseOneOption("Gain 2 life", new GainLifeEffect(2))
            ), new ControlledCommanderAsCast()));
            return card;
        }

        private Card fixedCountRepeatableModalSpell() {
            Card card = new Card();
            card.setName("Repeatable modal draw");
            card.setType(CardType.SORCERY);
            card.setManaCost("{G}");
            card.addSpellEffect(ChooseOneEffect.withRepeatedModes(List.of(
                    new ChooseOneEffect.ChooseOneOption("Draw first", new DrawCardEffect(1)),
                    new ChooseOneEffect.ChooseOneOption("Draw second", new DrawCardEffect(1)),
                    new ChooseOneEffect.ChooseOneOption("Draw third", new DrawCardEffect(1))
            ), 3));
            return card;
        }

        /**
         * A "choose X" spell ("Choose X. You may choose the same mode more than once."): the cast
         * announces an X that must equal the number of chosen modes (CR 601.2b).
         */
        private Card chooseXModesSpell() {
            Card card = new Card();
            card.setName("Choose X modes");
            card.setType(CardType.SORCERY);
            card.setManaCost("{X}{B}{B}");
            card.addSpellEffect(ChooseOneEffect.withRepeatedModesForX(List.of(
                    new ChooseOneEffect.ChooseOneOption("Draw a card", new DrawCardEffect(1)),
                    new ChooseOneEffect.ChooseOneOption("Gain 2 life", new GainLifeEffect(2))
            )));
            return card;
        }

        @Test
        @DisplayName("Easy AI casts a choose-X-modes spell with the largest X it can pay and that many modes")
        void castsChooseXModesSpell() {
            giveAiPriority();
            giveManaSources(Swamp::new, 4);
            Card spell = chooseXModesSpell();
            testHarness.setHand(aiTestPlayer, List.of(spell));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(spell.getId()));
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).allMatch(Permanent::isTapped);
            testHarness.passBothPriorities();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).hasSize(1);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("Easy AI casts an {X} modal spell announcing an X its \"X target\" mode has targets for, and pays it")
        @CardUsed({HeliodsIntervention.class, Ornithopter.class, Plains.class})
        void castsXModalSpellAnnouncingX() {
            giveAiPriority();
            giveManaSources(Plains::new, 5);
            testHarness.addToBattlefield(human, new Ornithopter());
            testHarness.addToBattlefield(human, new Ornithopter());
            HeliodsIntervention intervention = new HeliodsIntervention();
            testHarness.setHand(aiTestPlayer, List.of(intervention));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(intervention.getId());
                assertThat(entry.getXValue()).isEqualTo(2);
            });
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(Permanent::isTapped).hasSize(4);
            testHarness.passBothPriorities();
            assertThat(testGd.playerBattlefields.get(human.getId()))
                    .noneMatch(permanent -> permanent.getCard().getName().equals("Ornithopter"));
        }

        @Test
        @DisplayName("Easy AI chooses the mode returning a card with mana value X or less when it can pay enough for X")
        @CardUsed({ConfrontThePast.class, KasminaEnigmaSage.class, Swamp.class})
        void choosesReturnModeWithPayableX() {
            giveAiPriority();
            giveManaSources(Swamp::new, 6);
            KasminaEnigmaSage kasmina = new KasminaEnigmaSage();
            testHarness.setGraveyard(aiTestPlayer, List.of(kasmina));
            testHarness.setHand(aiTestPlayer, List.of(new ConfrontThePast()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getXValue()).isEqualTo(5);
                assertThat(entry.getTargetCardIds()).containsExactly(kasmina.getId());
            });
        }

        @Test
        @DisplayName("Easy AI doesn't choose the mode returning a card with mana value X or less when X can't be that high")
        @CardUsed({ConfrontThePast.class, KasminaEnigmaSage.class, Swamp.class})
        void leavesReturnModeWithTooLowX() {
            giveAiPriority();
            giveManaSources(Swamp::new, 3);
            ConfrontThePast confront = new ConfrontThePast();
            testHarness.setGraveyard(aiTestPlayer, List.of(new KasminaEnigmaSage()));
            testHarness.setHand(aiTestPlayer, List.of(confront));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(confront);
        }

        @Test
        @DisplayName("Easy AI announces the X of an {X} choose-one-or-more spell beside its modes and pays the whole cost")
        void announcesXOfXCostChooseOneOrMoreSpell() {
            giveAiPriority();
            giveManaSources(Island::new, 4);
            Card spell = xCostChooseOneOrMoreSpell();
            testHarness.setHand(aiTestPlayer, List.of(spell));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement()
                    .satisfies(entry -> {
                    assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
                    assertThat(entry.getXValue()).isEqualTo(1);
                });
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(Permanent::isTapped).hasSize(4);
            testHarness.passBothPriorities();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).hasSize(1);
        }

        @Test
        @DisplayName("Easy AI casts a fixed-count modal spell whose modes may repeat")
        void castsFixedCountRepeatableModalSpell() {
            giveAiPriority();
            giveManaSources(Forest::new, 1);
            Card spell = fixedCountRepeatableModalSpell();
            testHarness.setHand(aiTestPlayer, List.of(spell));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getId()).isEqualTo(spell.getId());
            testHarness.passBothPriorities();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).hasSize(3);
        }

        @Test
        @DisplayName("Easy AI starts Evangelize by choosing the opponent")
        void startsEvangelizeWithOpponentChoice() {
            giveAiPriority();
            giveManaSources(Plains::new, 5);
            testHarness.addToBattlefield(human, new GrizzlyBears());
            Evangelize evangelize = new Evangelize();
            testHarness.setHand(aiTestPlayer, List.of(evangelize));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            PendingInteraction.PermanentChoice choice =
                    testGd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(choice.playerId()).isEqualTo(aiTestPlayer.getId());
            assertThat(choice.validIds()).containsExactly(human.getId());
            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(evangelize);
        }

        @Test
        @DisplayName("Easy AI chooses a creature type for Selective Snare")
        void castsSelectiveSnareWithCreatureTypeChoice() {
            giveAiPriority();
            giveManaSources(Island::new, 3);
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            SelectiveSnare snare = new SelectiveSnare();
            testHarness.setHand(aiTestPlayer, List.of(snare));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(snare);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
            assertThat(testGd.stack.getFirst().getChosenSubtype()).isEqualTo(CardSubtype.BEAR);

            testHarness.passBothPriorities();

            assertThat(testGd.playerBattlefields.get(human.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("Easy AI targets only creatures of one type with Selective Snare, lowering X to fit")
        void castsSelectiveSnareAtCreaturesOfOneType() {
            giveAiPriority();
            giveManaSources(Island::new, 4);
            Permanent angel = testHarness.addToBattlefieldAndReturn(human, new SerraAngel());
            Permanent firstBear = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            Permanent secondBear = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            SelectiveSnare snare = new SelectiveSnare();
            testHarness.setHand(aiTestPlayer, List.of(snare));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(snare);
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
            assertThat(testGd.stack.getFirst().getTargetIds())
                    .containsExactlyInAnyOrder(firstBear.getId(), secondBear.getId());
            assertThat(testGd.stack.getFirst().getChosenSubtype()).isEqualTo(CardSubtype.BEAR);

            testHarness.passBothPriorities();

            assertThat(testGd.playerBattlefields.get(human.getId())).containsExactly(angel);
        }

        @Test
        @DisplayName("Easy AI chooses its greatest-power creature for Close Encounter's additional cost")
        void castsCloseEncounterChoosingGreatestPowerCreature() {
            giveAiPriority();
            giveManaSources(Forest::new, 2);
            testHarness.addToBattlefield(aiTestPlayer, new GrizzlyBears());
            testHarness.addToBattlefield(aiTestPlayer, new AirElemental());
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new HillGiant());
            CloseEncounter closeEncounter = new CloseEncounter();
            testHarness.setHand(aiTestPlayer, List.of(closeEncounter));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(closeEncounter);

            testHarness.passBothPriorities();

            assertThat(testGd.playerBattlefields.get(human.getId())).doesNotContain(target);
            assertThat(testGd.playerGraveyards.get(human.getId())).anyMatch(card -> card == target.getCard());
        }

        @Test
        @DisplayName("Easy AI chooses a warped creature card it owns in exile for Close Encounter's additional cost")
        void castsCloseEncounterChoosingWarpedCreatureCard() {
            giveAiPriority();
            giveManaSources(Forest::new, 2);
            ExaltedSunborn warped = new ExaltedSunborn();
            testHarness.setExile(aiTestPlayer, List.of(warped));
            testGd.warpExileEntryVersions.put(warped.getId(),
                    testGd.exileEntryVersions.getOrDefault(warped.getId(), 0L));
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new HillGiant());
            CloseEncounter closeEncounter = new CloseEncounter();
            testHarness.setHand(aiTestPlayer, List.of(closeEncounter));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(closeEncounter);

            testHarness.passBothPriorities();

            assertThat(testGd.playerBattlefields.get(human.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("Easy AI supplies a creature type for an additional cast cost")
        void castsCallerOfTheHuntWithCreatureTypeChoice() {
            giveAiPriority();
            giveManaSources(Forest::new, 3);
            testHarness.addToBattlefield(human, new EliteVanguard());
            CallerOfTheHunt caller = new CallerOfTheHunt();
            testHarness.setHand(aiTestPlayer, List.of(caller));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(caller);
            assertThat(testGd.stack.getFirst().getBeholdChosenSubtype()).isEqualTo(CardSubtype.HUMAN);

            testHarness.passBothPriorities();

            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .anyMatch(permanent -> permanent.getCard() == caller);
        }

        @Test
        @DisplayName("Easy AI announces Risk Factor's opponent target")
        void castsRiskFactorAtOpponent() {
            giveAiPriority();
            giveManaSources(Mountain::new, 3);
            RiskFactor riskFactor = new RiskFactor();
            testHarness.setHand(aiTestPlayer, List.of(riskFactor));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(riskFactor);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(human.getId());
        }

        @Test
        @DisplayName("Easy AI limits Phyrexian Purge targets to its available life")
        void limitsPerTargetLifeCostTargets() {
            giveAiPriority();
            testHarness.setLife(aiTestPlayer, 7);
            testHarness.addMana(aiTestPlayer, ManaColor.BLACK, 2);
            testHarness.addMana(aiTestPlayer, ManaColor.RED, 2);
            testHarness.addToBattlefield(human, new SerraAngel());
            testHarness.addToBattlefield(human, new GrizzlyBears());
            testHarness.addToBattlefield(human, new LlanowarElves());
            PhyrexianPurge purge = new PhyrexianPurge();
            testHarness.setHand(aiTestPlayer, List.of(purge));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(purge);
            assertThat(testGd.stack.getFirst().getTargetIds()).hasSize(2);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(1);
        }

        @Test
        @DisplayName("Easy AI announces one target when paying no repeatable additional cost")
        void castsPrimitiveJusticeWithItsBaseTargetCount() {
            giveAiPriority();
            giveManaSources(Mountain::new, 2);
            Permanent artifact = testHarness.addToBattlefieldAndReturn(human, new Ornithopter());
            PrimitiveJustice primitiveJustice = new PrimitiveJustice();
            testHarness.setHand(aiTestPlayer, List.of(primitiveJustice));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(primitiveJustice);
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(1);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(artifact.getId());
            assertThat(testGd.stack.getFirst().getRepeatedAdditionalCosts()).isEmpty();
        }

        @Test
        @DisplayName("Easy AI spends its spare mana on X when paying no multikicker payments")
        void castsStrengthOfTheTajuruWithoutMultikicker() {
            giveAiPriority();
            testHarness.addMana(aiTestPlayer, ManaColor.GREEN, 4);
            Permanent creature = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new GrizzlyBears());
            StrengthOfTheTajuru strengthOfTheTajuru = new StrengthOfTheTajuru();
            testHarness.setHand(aiTestPlayer, List.of(strengthOfTheTajuru));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(strengthOfTheTajuru);
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(creature.getId());
            assertThat(testGd.stack.getFirst().getTargetIds()).isEmpty();
            assertThat(testGd.stack.getFirst().getRepeatedAdditionalCosts()).isEmpty();
        }

        @Test
        @CardUsed({Omniscience.class, AirElemental.class, Island.class})
        @DisplayName("Easy AI casts a spell for free under Omniscience, leaving its lands untapped")
        void castsForFreeUnderOmniscience() {
            giveAiPriority();
            testHarness.addToBattlefield(aiTestPlayer, new Omniscience());
            giveManaSources(Island::new, 5);
            AirElemental airElemental = new AirElemental();
            testHarness.setHand(aiTestPlayer, List.of(airElemental));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(airElemental);
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).getTotalAllMana()).isZero();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
        }

        @Test
        @DisplayName("Easy AI does not submit a Dream Halls-only alternate cast as a mana cast")
        void skipsDreamHallsOnlyAlternateCast() {
            giveAiPriority();
            testHarness.addToBattlefield(aiTestPlayer, new DreamHalls());
            giveManaSources(Island::new, 3);
            CurseOfEchoes curseOfEchoes = new CurseOfEchoes();
            AirElemental airElemental = new AirElemental();
            testHarness.setHand(aiTestPlayer, List.of(curseOfEchoes, airElemental));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId()))
                    .containsExactly(curseOfEchoes, airElemental);
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).getTotal()).isZero();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
        }

        @Test
        @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
        @DisplayName("Easy AI does not begin an improvise spell only an artifact tapped both for mana and for improvise could pay for")
        void skipsImproviseThatCountsAnArtifactTwice() {
            giveAiPriority();
            giveManaSources(Swamp::new, 5);
            Permanent obelisk = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new ObeliskOfEsper());
            FenHauler hauler = new FenHauler();
            testHarness.setHand(aiTestPlayer, List.of(hauler));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(hauler);
            assertThat(obelisk.isTapped()).isFalse();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).noneMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({HypnoticSpecter.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
                RakdosSignet.class, Swamp.class})
        @DisplayName("Easy AI does not begin an improvise spell whose colored mana would take a Signet's price twice")
        void skipsImproviseThatSpendsASignetsPriceTwice() {
            giveAiPriority();
            giveManaSources(Swamp::new, 1);
            testHarness.addToBattlefield(aiTestPlayer, new GruulSignet());
            testHarness.addToBattlefield(aiTestPlayer, new MageTowerReferee());
            testHarness.addToBattlefield(aiTestPlayer, new RakdosSignet());
            testHarness.addToBattlefield(aiTestPlayer, new InspiringStatuary());
            HypnoticSpecter specter = new HypnoticSpecter();
            testHarness.setHand(aiTestPlayer, List.of(specter));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(specter);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).noneMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({HypnoticSpecter.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
                Swamp.class})
        @DisplayName("Easy AI casts an improvise spell with more artifacts than it has generic mana, tapping only one of them")
        void castsImproviseWithMoreArtifactsThanGenericMana() {
            giveAiPriority();
            giveManaSources(Swamp::new, 2);
            testHarness.addToBattlefield(aiTestPlayer, new GruulSignet());
            testHarness.addToBattlefield(aiTestPlayer, new MageTowerReferee());
            testHarness.addToBattlefield(aiTestPlayer, new InspiringStatuary());
            HypnoticSpecter specter = new HypnoticSpecter();
            testHarness.setHand(aiTestPlayer, List.of(specter));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(specter));
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).filteredOn(Permanent::isTapped).hasSize(3);
        }

        @Test
        @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
        @DisplayName("Easy AI casts an improvise spell its lands and one mana artifact can pay for")
        void castsImproviseWithAnArtifactThatMakesMana() {
            giveAiPriority();
            giveManaSources(Swamp::new, 6);
            testHarness.addToBattlefield(aiTestPlayer, new ObeliskOfEsper());
            FenHauler hauler = new FenHauler();
            testHarness.setHand(aiTestPlayer, List.of(hauler));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(hauler));
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).allMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({PelakkaPredation.class, AirElemental.class, Swamp.class})
        @DisplayName("Easy AI does not begin a sorcery // land card it can only play as a land")
        void skipsSorceryOnlyItsLandFaceCouldBePlayedOf() {
            giveAiPriority();
            giveManaSources(Swamp::new, 1);
            PelakkaPredation predation = new PelakkaPredation();
            testHarness.setHand(aiTestPlayer, List.of(predation));
            testHarness.setHand(testHarness.getPlayer1(), List.of(new AirElemental()));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(predation);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .hasSize(1).allMatch(permanent -> !permanent.isTapped());
        }

        @Test
        @CardUsed({PelakkaPredation.class, AirElemental.class, Swamp.class})
        @DisplayName("Easy AI casts the sorcery of a sorcery // land card when its lands can pay for it")
        void castsSorceryFaceItCanPayFor() {
            giveAiPriority();
            giveManaSources(Swamp::new, 3);
            PelakkaPredation predation = new PelakkaPredation();
            testHarness.setHand(aiTestPlayer, List.of(predation));
            testHarness.setHand(testHarness.getPlayer1(), List.of(new AirElemental()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(predation);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).allMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({Mulldrifter.class, Island.class})
        @DisplayName("Easy AI does not begin a Mulldrifter its lands can pay only the evoke cost of")
        void skipsEvokeOnlyCast() {
            giveAiPriority();
            giveManaSources(Island::new, 3);
            Mulldrifter mulldrifter = new Mulldrifter();
            testHarness.setHand(aiTestPlayer, List.of(mulldrifter));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(mulldrifter);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .hasSize(3).allMatch(permanent -> !permanent.isTapped());
        }

        @Test
        @CardUsed({Mulldrifter.class, Island.class})
        @DisplayName("Easy AI casts Mulldrifter for its mana cost when its lands can pay it")
        void castsEvokeCreatureForItsManaCost() {
            giveAiPriority();
            giveManaSources(Island::new, 5);
            Mulldrifter mulldrifter = new Mulldrifter();
            testHarness.setHand(aiTestPlayer, List.of(mulldrifter));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(mulldrifter);
            assertThat(testGd.stack.getFirst().isAlternateCost()).isFalse();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).allMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({KayasGuile.class, GrizzlyBears.class, Plains.class, Swamp.class})
        @DisplayName("Easy AI casts a choose-two spell with entwine for exactly two modes")
        void castsEntwineSpellWithRequiredModes() {
            giveAiPriority();
            testHarness.addToBattlefield(aiTestPlayer, new Plains());
            testHarness.addToBattlefield(aiTestPlayer, new Swamp());
            testHarness.addToBattlefield(aiTestPlayer, new Swamp());
            testHarness.addToBattlefield(human, new GrizzlyBears());
            KayasGuile guile = new KayasGuile();
            testHarness.setHand(aiTestPlayer, List.of(guile));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getId()).isEqualTo(guile.getId());

            testHarness.passBothPriorities();

            assertThat(testGd.stack).isEmpty();
            testHarness.assertNotOnBattlefield(human, "Grizzly Bears");
            testHarness.assertNotOnBattlefield(aiTestPlayer, "Spirit");
            testHarness.assertLife(aiTestPlayer, 20);
        }

        @Test
        @CardUsed({CrypticCommand.class, GrizzlyBears.class, Island.class})
        @DisplayName("Easy AI casts Cryptic Command with its choose-two target")
        void castsCrypticCommandWithChooseTwoTarget() {
            giveAiPriority();
            giveManaSources(Island::new, 4);
            Permanent target = new Permanent(new GrizzlyBears());
            testGd.playerBattlefields.get(human.getId()).add(target);
            testHarness.setHand(aiTestPlayer, List.of(new CrypticCommand()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Cryptic Command");
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        }

        @Test
        @DisplayName("Easy AI supplies targets for Ashling's Command's targeted modes")
        void castsAshlingsCommandWithTargetsForEachChosenMode() {
            giveAiPriority();
            giveManaSources(Island::new, 4);
            giveManaSources(Mountain::new, 1);
            Permanent elemental = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new AirElemental());
            AshlingsCommand command = new AshlingsCommand();
            testHarness.setHand(aiTestPlayer, List.of(command));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getTargetId()).isNull();
            assertThat(testGd.stack.getFirst().getTargetIds())
                    .containsExactly(elemental.getId(), human.getId());
        }

        @Test
        @CardUsed({MishrasCommand.class, CharixTheRagingIsle.class, Mountain.class})
        @DisplayName("Easy AI leaves mana for a target's tax when it announces a modal spell's X, and pays both")
        void announcesModalXItCanPayBesideTargetingTax() {
            giveAiPriority();
            giveManaSources(Mountain::new, 8);
            Permanent charix = testHarness.addToBattlefieldAndReturn(human, new CharixTheRagingIsle());
            MishrasCommand command = new MishrasCommand();
            testHarness.setHand(aiTestPlayer, List.of(command));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(command.getId());
                assertThat(entry.getTargetIds()).contains(charix.getId());
                assertThat(entry.getXValue()).isEqualTo(5);
            });
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(Permanent::isTapped).hasSize(8);
        }

        @Test
        @CardUsed({KolaghansCommand.class, Forest.class, Swamp.class, Mountain.class})
        @DisplayName("Easy AI gives Kolaghan's Command a target for each chosen targeted mode")
        void castsKolaghansCommandWithTargetForEachChosenMode() {
            giveAiPriority();
            giveManaSources(Swamp::new, 2);
            giveManaSources(Mountain::new, 1);
            testHarness.setGraveyard(aiTestPlayer, List.of());
            testHarness.setHand(human, new ArrayList<>(List.of(new Forest())));
            testHarness.setHand(aiTestPlayer, List.of(new KolaghansCommand()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getTargetIds()).containsExactly(human.getId(), human.getId());
            testHarness.passBothPriorities();
            testHarness.handleCardChosen(human, 0);
            assertThat(testGd.getLife(human.getId())).isEqualTo(18);
            testHarness.assertInGraveyard(human, "Forest");
        }

        @Test
        @DisplayName("Easy AI validates modal player-or-planeswalker target candidates")
        void castsModalPlayerOrPlaneswalkerSpellAtPlayer() {
            giveAiPriority();
            giveManaSources(Mountain::new, 1);
            giveManaSources(Plains::new, 1);
            Permanent ordinaryPermanent = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            Card modalSpell = new Card();
            modalSpell.setName("Draw and Bolt");
            modalSpell.setType(CardType.SORCERY);
            modalSpell.setManaCost("{R}{W}");
            modalSpell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Draw and damage", List.of(
                            new DrawCardEffect(1), DealDamageEffect.toTargetPlayerOrPlaneswalker(1))),
                    new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)))));
            testHarness.setHand(aiTestPlayer, List.of(modalSpell));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(human.getId());
            assertThat(testGd.stack.getFirst().getTargetId()).isNotEqualTo(ordinaryPermanent.getId());
        }

        @Test
        @DisplayName("Easy AI chooses Wear // Tear's affordable mode")
        void choosesAffordableWearTearMode() {
            giveAiPriority();
            giveManaSources(Plains::new, 1);
            Permanent artifact = testHarness.addToBattlefieldAndReturn(human, new Ornithopter());
            Permanent enchantment = testHarness.addToBattlefieldAndReturn(human, new AngelicChorus());
            testHarness.setHand(aiTestPlayer, List.of(new WearTear()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Tear");
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(enchantment.getId());
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(Permanent::isTapped)
                    .hasSize(1);
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).get(ManaColor.RED)).isZero();
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).get(ManaColor.WHITE)).isZero();
            assertThat(testGd.playerBattlefields.get(human.getId()))
                    .extracting(permanent -> permanent.getCard().getName())
                    .containsExactly(artifact.getCard().getName(), enchantment.getCard().getName());
        }

        @Test
        @DisplayName("Easy AI announces Fire's divided damage for its selected mode")
        void castsFireWithModalDamageAssignments() {
            giveAiPriority();
            giveManaSources(Mountain::new, 2);
            FireIce fireIce = new FireIce();
            testHarness.setHand(aiTestPlayer, List.of(fireIce));
            int lifeBefore = testGd.getLife(human.getId());

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getId()).isEqualTo(fireIce.getId());
            assertThat(testGd.stack.getFirst().getDamageAssignments())
                    .containsExactlyEntriesOf(java.util.Map.of(human.getId(), 2));
            testHarness.passBothPriorities();
            assertThat(testGd.getLife(human.getId())).isEqualTo(lifeBefore - 2);
        }

        @Test
        @DisplayName("Easy AI supplies Fiery Justice's separate opponent target")
        void castsFieryJusticeWithOpponentAsBothTargets() {
            giveAiPriority();
            testHarness.addMana(aiTestPlayer, ManaColor.RED, 1);
            testHarness.addMana(aiTestPlayer, ManaColor.GREEN, 1);
            testHarness.addMana(aiTestPlayer, ManaColor.WHITE, 1);
            FieryJustice fieryJustice = new FieryJustice();
            testHarness.setHand(aiTestPlayer, List.of(fieryJustice));
            int lifeBefore = testGd.getLife(human.getId());

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            StackEntry entry = testGd.stack.getFirst();
            assertThat(entry.getCard()).isSameAs(fieryJustice);
            assertThat(entry.getTargetId()).isEqualTo(human.getId());
            assertThat(entry.getDamageAssignments())
                    .containsExactlyEntriesOf(java.util.Map.of(human.getId(), 5));
            testHarness.passBothPriorities();
            assertThat(testGd.getLife(human.getId())).isEqualTo(lifeBefore);
        }

        @Test
        @DisplayName("Easy AI pays the selected spree mode's additional mana cost")
        void castsSpreeModeWithItsAdditionalManaCost() {
            giveAiPriority();
            giveManaSources(Plains::new, 2);
            FinalShowdown finalShowdown = new FinalShowdown();
            testHarness.setHand(aiTestPlayer, List.of(finalShowdown));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getId()).isEqualTo(finalShowdown.getId());
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(Permanent::isTapped)
                    .hasSize(2);
        }

        @Test
        @DisplayName("Easy AI pays the selected tiered mode's additional mana cost")
        void castsTieredModeWithItsAdditionalManaCost() {
            giveAiPriority();
            giveManaSources(Plains::new, 3);
            CloudsLimitBreak limitBreak = new CloudsLimitBreak();
            limitBreak.addSpellEffect(new DrawCardEffect(2));
            testHarness.setHand(aiTestPlayer, List.of(limitBreak));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getId()).isEqualTo(limitBreak.getId());
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(Permanent::isTapped)
                    .hasSize(3);
        }

        @Test
        @DisplayName("Easy AI does not cast a tiered spell whose only legal mode's tier it cannot afford")
        void skipsTieredModeWhoseAdditionalManaCostIsUnaffordable() {
            giveAiPriority();
            giveManaSources(Plains::new, 2);
            CloudsLimitBreak limitBreak = new CloudsLimitBreak();
            limitBreak.addSpellEffect(new DrawCardEffect(2));
            testHarness.setHand(aiTestPlayer, List.of(limitBreak));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .noneMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({ToralfGodOfFury.class, Mountain.class, Swamp.class})
        @DisplayName("Easy AI pays for the back face of a modal double-faced card its lands can't cast the front face of")
        void paysForBackFaceOfModalDoubleFacedCard() {
            giveAiPriority();
            giveManaSources(Mountain::new, 1);
            giveManaSources(Swamp::new, 1);
            ToralfGodOfFury toralf = new ToralfGodOfFury();
            testHarness.setHand(aiTestPlayer, List.of(toralf));
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getId()).isEqualTo(toralf.getId());
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Toralf's Hammer");
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).allMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({SpikefieldHazard.class, SpikefieldCave.class, Forest.class})
        @DisplayName("Easy AI plays a spell // land card's land face when its lands can't pay for the spell face")
        void playsLandFaceWhenSpellFaceIsUnaffordable() {
            giveAiPriority();
            giveManaSources(Forest::new, 1);
            SpikefieldHazard hazard = new SpikefieldHazard();
            testHarness.setHand(aiTestPlayer, List.of(hazard));
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .anyMatch(permanent -> permanent.getCard().getName().equals("Spikefield Cave"));
        }

        @Test
        @CardUsed({SpikefieldHazard.class, Mountain.class})
        @DisplayName("Easy AI casts a spell // land card's spell face when its lands can pay for it")
        void castsSpellFaceWhenAffordable() {
            giveAiPriority();
            giveManaSources(Mountain::new, 1);
            SpikefieldHazard hazard = new SpikefieldHazard();
            testHarness.setHand(aiTestPlayer, List.of(hazard));

            assertThat(easyAi.prepareModalSpellCast(testGd, hazard).modeIndex()).isZero();
        }

        @Test
        @CardUsed({CodieVociferousCodex.class, FlamescrollCelebrant.class, Mountain.class, Plains.class})
        @DisplayName("Easy AI casts only a double-faced card's instant face while it can't cast permanent spells")
        void castsOnlyInstantFaceWhilePermanentSpellsAreProhibited() {
            giveAiPriority();
            testHarness.addToBattlefield(aiTestPlayer, new CodieVociferousCodex());
            giveManaSources(Mountain::new, 2);
            FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
            testHarness.setHand(aiTestPlayer, List.of(celebrant));
            assertThat(easyAi.prepareModalSpellCast(testGd, celebrant)).isNull();

            giveManaSources(Plains::new, 2);
            assertThat(easyAi.prepareModalSpellCast(testGd, celebrant).modeIndex()).isEqualTo(1);

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(testGd.stack).noneMatch(entry -> entry.getCard().getName().equals("Flamescroll Celebrant"));
        }

        @Test
        @CardUsed({FlamescrollCelebrant.class, Mountain.class, Plains.class})
        @DisplayName("Easy AI picks a creature // instant card's creature face only when it could cast a creature")
        void picksCreatureFaceOnlyAtSorceryTiming() {
            giveAiPriority();
            giveManaSources(Mountain::new, 2);
            giveManaSources(Plains::new, 2);
            FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
            testHarness.setHand(aiTestPlayer, List.of(celebrant));
            testHarness.forceStep(TurnStep.UPKEEP);
            assertThat(easyAi.prepareModalSpellCast(testGd, celebrant).modeIndex()).isEqualTo(1);

            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            assertThat(easyAi.prepareModalSpellCast(testGd, celebrant).modeIndex()).isZero();
        }

        @Test
        @DisplayName("Easy AI casts a targetless modal double-faced card face")
        void castsTargetlessModalDoubleFacedCardFace() {
            giveAiPriority();
            giveManaSources(Mountain::new, 4);
            ToralfGodOfFury toralf = new ToralfGodOfFury();
            testHarness.setHand(aiTestPlayer, List.of(toralf));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getId()).isEqualTo(toralf.getId());
            assertThat(testGd.stack.getFirst().getXValue()).isZero();
        }

        @Test
        @DisplayName("Easy AI does not play an instant // land card's land face during its draw step")
        void doesNotPlayModalDoubleFacedLandFaceOutsideMainPhase() {
            giveAiPriority();
            testHarness.forceStep(TurnStep.DRAW);
            giveManaSources(Island::new, 1);
            giveManaSources(Mountain::new, 1);
            JwariDisruption disruption = new JwariDisruption();
            testHarness.setHand(aiTestPlayer, List.of(disruption));

            assertThat(easyAi.prepareModalSpellCast(testGd, disruption)).isNull();

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(disruption);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .noneMatch(Permanent::isTapped)
                    .noneMatch(p -> p.getCard().getName().equals("Jwari Ruins"));
        }

        @Test
        @DisplayName("Easy AI picks an instant // land card's land face only while it has a land play left")
        void picksModalDoubleFacedLandFaceOnlyWithLandPlayLeft() {
            giveAiPriority();
            JwariDisruption disruption = new JwariDisruption();
            testHarness.setHand(aiTestPlayer, List.of(disruption));

            assertThat(easyAi.prepareModalSpellCast(testGd, disruption).modeIndex()).isEqualTo(1);

            testGd.payLandDrop(aiTestPlayer.getId());

            assertThat(easyAi.prepareModalSpellCast(testGd, disruption)).isNull();
        }

        @Test
        @DisplayName("Easy AI casts only the instant half of a sorcery // instant split card during its upkeep")
        void castsOnlyInstantHalfOfSplitCardOutsideMainPhase() {
            giveAiPriority();
            testHarness.forceStep(TurnStep.UPKEEP);
            giveManaSources(Island::new, 3);
            SaidDone saidDone = new SaidDone();
            testHarness.setHand(aiTestPlayer, List.of(saidDone));
            testHarness.setGraveyard(aiTestPlayer, List.of(new Shock()));

            assertThat(easyAi.prepareModalSpellCast(testGd, saidDone)).isNull();

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(saidDone);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).noneMatch(Permanent::isTapped);

            giveAiPriority();
            testHarness.forceStep(TurnStep.UPKEEP);
            giveManaSources(Island::new, 1);
            assertThat(easyAi.prepareModalSpellCast(testGd, saidDone).modeIndex()).isEqualTo(1);

            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            assertThat(easyAi.prepareModalSpellCast(testGd, saidDone).modeIndex()).isZero();
        }

        @Test
        @DisplayName("Easy AI supplies a matching permanent for a behold additional cost")
        void castsBeholdSpellWithMatchingPermanent() {
            giveAiPriority();
            giveManaSources(Mountain::new, 4);
            Permanent elemental = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new AirElemental());
            elemental.setSummoningSick(false);
            ChampionOfThePath champion = new ChampionOfThePath();
            testHarness.setHand(aiTestPlayer, List.of(champion));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(champion);
            assertThat(testGd.getPlayerExiledCards(aiTestPlayer.getId()))
                    .extracting(Card::getId)
                    .contains(elemental.getCard().getId());
        }

        @Test
        @DisplayName("Easy AI supplies both targets for Blinding Beam's tap mode")
        void castsBlindingBeamWithTwoTargetCreatures() {
            giveAiPriority();
            giveManaSources(Plains::new, 3);
            Permanent firstTarget = new Permanent(new GrizzlyBears());
            Permanent secondTarget = new Permanent(new GrizzlyBears());
            testGd.playerBattlefields.get(human.getId()).add(firstTarget);
            testGd.playerBattlefields.get(human.getId()).add(secondTarget);
            testHarness.setHand(aiTestPlayer, List.of(new BlindingBeam()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Blinding Beam");
            assertThat(testGd.stack.getFirst().getTargetId()).isNull();
            assertThat(testGd.stack.getFirst().getTargetIds())
                    .containsExactlyInAnyOrder(firstTarget.getId(), secondTarget.getId());
        }

        @Test
        @DisplayName("Easy AI collects evidence for Urgent Necropsy's targets")
        void castsUrgentNecropsyWithTargetEvidence() {
            giveAiPriority();
            testHarness.addMana(aiTestPlayer, ManaColor.BLACK, 1);
            testHarness.addMana(aiTestPlayer, ManaColor.GREEN, 1);
            testHarness.addMana(aiTestPlayer, ManaColor.COLORLESS, 2);
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            GrizzlyBears evidence = new GrizzlyBears();
            testHarness.setGraveyard(aiTestPlayer, List.of(evidence));
            UrgentNecropsy necropsy = new UrgentNecropsy();
            testHarness.setHand(aiTestPlayer, List.of(necropsy));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(necropsy);
            assertThat(testGd.stack.getFirst().getTargetIds()).containsExactly(target.getId());
            assertThat(testGd.getPlayerExiledCards(aiTestPlayer.getId())).containsExactly(evidence);
        }

        @Test
        @DisplayName("Easy AI allows one permanent for both Reign of Chaos targets")
        void castsReignOfChaosWithSharedTarget() {
            giveAiPriority();
            giveManaSources(Mountain::new, 4);
            Permanent target = new Permanent(whitePlainsCreature());
            testGd.playerBattlefields.get(human.getId()).add(target);
            testHarness.setHand(aiTestPlayer, List.of(new ReignOfChaos()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Reign of Chaos");
            assertThat(testGd.stack.getFirst().getTargetId()).isNull();
            assertThat(testGd.stack.getFirst().getTargetIds())
                    .containsExactly(target.getId(), target.getId());
        }

        @Test
        @DisplayName("Easy AI gives the one mode it chooses of a variable-count modal spell its target")
        void castsVariableCountModalSpellWithTargetSlot() {
            giveAiPriority();
            giveManaSources(Mountain::new, 1);
            Permanent target = new Permanent(new GrizzlyBears());
            testGd.playerBattlefields.get(human.getId()).add(target);
            testHarness.setHand(aiTestPlayer, List.of(new BorrowedHostility()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Borrowed Hostility");
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        }

        @Test
        @DisplayName("Easy AI casts Pyrrhic Strike's single mode without paying blight")
        void castsSingleModeWithoutPayingOptionalBlight() {
            giveAiPriority();
            giveManaSources(Plains::new, 3);
            Permanent blightCreature = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new HillGiant());
            Permanent artifact = testHarness.addToBattlefieldAndReturn(human, new Ornithopter());
            testHarness.setHand(aiTestPlayer, List.of(new PyrrhicStrike()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(artifact.getId());
            assertThat(blightCreature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Easy AI pays an X-discard additional cost")
        void castsAbandonHopeWithRequiredDiscardCard() {
            giveAiPriority();
            giveManaSources(Swamp::new, 3);
            AbandonHope abandonHope = new AbandonHope();
            GrizzlyBears discard = new GrizzlyBears();
            testHarness.setHand(aiTestPlayer, List.of(abandonHope, discard));
            testHarness.setHand(human, List.of(new GrizzlyBears()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(abandonHope);
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(1);
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).isEmpty();
            assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId()))
                    .containsExactly(discard);
        }

        @Test
        @DisplayName("Easy AI supplies all cards for a fixed multi-card discard cost")
        void castsCatharticReunionWithTwoDiscardCards() {
            giveAiPriority();
            giveManaSources(Mountain::new, 2);
            CatharticReunion reunion = new CatharticReunion();
            GrizzlyBears firstDiscard = new GrizzlyBears();
            GrizzlyBears secondDiscard = new GrizzlyBears();
            GrizzlyBears remainingCard = new GrizzlyBears();
            testHarness.setHand(aiTestPlayer, List.of(reunion, firstDiscard, secondDiscard, remainingCard));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(reunion);
            assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId()))
                    .containsExactlyInAnyOrder(firstDiscard, secondDiscard);
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(remainingCard);
        }

        @Test
        @DisplayName("Easy AI chooses only discard for an either-or additional cost")
        void castsEitherOrCostSpellByDiscardingWithoutSacrificing() {
            giveAiPriority();
            testHarness.addMana(aiTestPlayer, ManaColor.RED, 1);
            testHarness.addMana(aiTestPlayer, ManaColor.COLORLESS, 1);
            Permanent artifact = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new HowlingMine());
            Card spell = eitherOrCostCreature();
            GrizzlyBears discardedCard = new GrizzlyBears();
            testHarness.setHand(aiTestPlayer, List.of(spell, discardedCard));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(spell);
            assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId())).containsExactly(discardedCard);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).contains(artifact);
        }

        @Test
        @DisplayName("Easy AI pays only one alternative of a sacrifice-discard-or-life additional cost")
        void castsDuskManglerPayingOneAlternative() {
            giveAiPriority();
            testHarness.addMana(aiTestPlayer, ManaColor.BLACK, 2);
            testHarness.addMana(aiTestPlayer, ManaColor.COLORLESS, 5);
            Permanent creature = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new GrizzlyBears());
            com.github.laxika.magicalvibes.cards.d.DuskMangler mangler =
                    new com.github.laxika.magicalvibes.cards.d.DuskMangler();
            GrizzlyBears discardedCard = new GrizzlyBears();
            testHarness.setHand(aiTestPlayer, List.of(mangler, discardedCard));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).anyMatch(entry -> entry.getCard() == mangler);
            assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId())).containsExactly(discardedCard);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).contains(creature);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("Easy AI sacrifices for Final Payment rather than paying 5 life")
        void castsFinalPaymentBySacrificing() {
            giveAiPriority();
            testHarness.addMana(aiTestPlayer, ManaColor.WHITE, 1);
            testHarness.addMana(aiTestPlayer, ManaColor.BLACK, 1);
            Permanent fodder = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new GrizzlyBears());
            testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            com.github.laxika.magicalvibes.cards.f.FinalPayment payment =
                    new com.github.laxika.magicalvibes.cards.f.FinalPayment();
            testHarness.setHand(aiTestPlayer, List.of(payment));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).anyMatch(entry -> entry.getCard() == payment);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).doesNotContain(fodder);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(20);
        }

        @Test
        @CardUsed({SoaringStoneglider.class, Plains.class, Island.class, GrizzlyBears.class})
        @DisplayName("Easy AI exiles two graveyard cards for Soaring Stoneglider when its lands cover only {2}{W}")
        void castsSoaringStonegliderByExilingGraveyardCards() {
            giveAiPriority();
            giveManaSources(Plains::new, 3);
            Card first = new Island();
            Card second = new GrizzlyBears();
            testHarness.setGraveyard(aiTestPlayer, List.of(first, second));
            SoaringStoneglider stoneglider = new SoaringStoneglider();
            testHarness.setHand(aiTestPlayer, List.of(stoneglider));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).anyMatch(entry -> entry.getCard() == stoneglider);
            assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId())).isEmpty();
            assertThat(testGd.getPlayerExiledCards(aiTestPlayer.getId()))
                    .containsExactlyInAnyOrder(first, second);
        }

        @Test
        @CardUsed({SoaringStoneglider.class, Island.class})
        @DisplayName("Easy AI pays {1}{W} from its pool for Soaring Stoneglider when its graveyard holds fewer than two cards")
        void castsSoaringStonegliderByPayingManaAlternative() {
            giveAiPriority();
            testHarness.addMana(aiTestPlayer, ManaColor.WHITE, 2);
            testHarness.addMana(aiTestPlayer, ManaColor.COLORLESS, 3);
            Card lone = new Island();
            testHarness.setGraveyard(aiTestPlayer, List.of(lone));
            SoaringStoneglider stoneglider = new SoaringStoneglider();
            testHarness.setHand(aiTestPlayer, List.of(stoneglider));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).anyMatch(entry -> entry.getCard() == stoneglider);
            assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId())).containsExactly(lone);
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).getTotal()).isZero();
        }

        private Card eitherOrCostCreature() {
            Card card = new Card();
            card.setName("Either-Or Cost Creature");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}{R}");
            card.setPower(2);
            card.setToughness(2);
            card.addCastingCost(com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(
                new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null),
                new com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost(
                        new PermanentIsArtifactPredicate(), "an artifact", false)));
            return card;
        }

        @Test
        @DisplayName("Easy AI supplies untapped creatures for convoke")
        void castsConvokeSpellWithUntappedCreatures() {
            giveAiPriority();
            giveManaSources(Island::new, 2);
            Permanent firstCreature = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new GrizzlyBears());
            Permanent secondCreature = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new GrizzlyBears());
            firstCreature.setSummoningSick(false);
            secondCreature.setSummoningSick(false);

            Card convokeSpell = new Card();
            convokeSpell.setName("Convoke Test Creature");
            convokeSpell.setType(CardType.CREATURE);
            convokeSpell.setManaCost("{3}{U}");
            convokeSpell.setPower(4);
            convokeSpell.setToughness(4);
            convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
            testHarness.setHand(aiTestPlayer, List.of(convokeSpell));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(convokeSpell);
            assertThat(firstCreature.isTapped()).isTrue();
            assertThat(secondCreature.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Easy AI convokes only the creatures the cost still needs after floating mana")
        void convokesOnlyCreaturesTheCostStillNeeds() {
            giveAiPriority();
            giveManaSources(Plains::new, 2);
            List<Permanent> whiteCreatures = List.of(
                    testHarness.addToBattlefieldAndReturn(aiTestPlayer, new EliteVanguard()),
                    testHarness.addToBattlefieldAndReturn(aiTestPlayer, new EliteVanguard()),
                    testHarness.addToBattlefieldAndReturn(aiTestPlayer, new EliteVanguard()));
            List<Permanent> blueCreatures = List.of(
                    testHarness.addToBattlefieldAndReturn(aiTestPlayer, new MerfolkOfThePearlTrident()),
                    testHarness.addToBattlefieldAndReturn(aiTestPlayer, new MerfolkOfThePearlTrident()));
            whiteCreatures.forEach(creature -> creature.setSummoningSick(false));
            blueCreatures.forEach(creature -> creature.setSummoningSick(false));

            Card convokeSpell = new Card();
            convokeSpell.setName("Convoke Test Creature");
            convokeSpell.setType(CardType.CREATURE);
            convokeSpell.setManaCost("{2}{U}{U}");
            convokeSpell.setPower(3);
            convokeSpell.setToughness(4);
            convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
            testHarness.setHand(aiTestPlayer, List.of(convokeSpell));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(convokeSpell);
            assertThat(blueCreatures).allMatch(Permanent::isTapped);
            assertThat(whiteCreatures).noneMatch(Permanent::isTapped);
        }

        @Test
        @DisplayName("Easy AI does not cast Unbury when neither mode has a legal graveyard target")
        void doesNotCastUnburyWithoutCreatureInGraveyard() {
            giveAiPriority();
            giveManaSources(Swamp::new, 2);
            testGd.playerGraveyards.get(aiTestPlayer.getId()).add(new HolyDay());
            testHarness.setHand(aiTestPlayer, List.of(new Unbury()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).singleElement()
                    .isInstanceOf(Unbury.class);
        }

        @Test
        @DisplayName("Easy AI does not cast Thwart the Grave without a creature card in its graveyard")
        void doesNotCastThwartTheGraveWithoutCreatureInGraveyard() {
            giveAiPriority();
            giveManaSources(Swamp::new, 6);
            testHarness.setGraveyard(aiTestPlayer, List.of(new HolyDay()));
            ThwartTheGrave thwart = new ThwartTheGrave();
            testHarness.setHand(aiTestPlayer, List.of(thwart));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.recentRejections()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(thwart);
        }

        @Test
        @DisplayName("Easy AI casts Thwart the Grave targeting the creature card among other cards in its graveyard")
        void castsThwartTheGraveTargetingCreatureInGraveyard() {
            giveAiPriority();
            giveManaSources(Swamp::new, 6);
            GrizzlyBears bears = new GrizzlyBears();
            testHarness.setGraveyard(aiTestPlayer, List.of(new HolyDay(), bears));
            ThwartTheGrave thwart = new ThwartTheGrave();
            testHarness.setHand(aiTestPlayer, List.of(thwart));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(thwart.getId());
                assertThat(entry.getTargetCardIds()).containsExactly(bears.getId());
            });
        }

        @Test
        @CardUsed({KazuulsFury.class, Mountain.class})
        @DisplayName("Easy AI does not cast Kazuul's Fury without a creature to sacrifice")
        void doesNotCastKazuulsFuryWithoutCreature() {
            giveAiPriority();
            testHarness.forceStep(TurnStep.DRAW);
            for (int i = 0; i < 3; i++) {
                testHarness.addToBattlefield(aiTestPlayer, new Mountain());
            }
            KazuulsFury fury = new KazuulsFury();
            testHarness.setHand(aiTestPlayer, List.of(fury));
            testHarness.setLife(testHarness.getPlayer1(), 2);

            assertThat(easyAi.prepareModalSpellCast(testGd, fury)).isNull();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.recentRejections()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(fury);
        }

        @Test
        @CardUsed({KazuulsFury.class, KazuulsCliffs.class, Mountain.class})
        @DisplayName("Easy AI plays Kazuul's Fury as its land face when it has no creature to sacrifice")
        void playsKazuulsCliffsWithoutCreature() {
            giveAiPriority();
            for (int i = 0; i < 3; i++) {
                testHarness.addToBattlefield(aiTestPlayer, new Mountain());
            }
            testHarness.setHand(aiTestPlayer, List.of(new KazuulsFury()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .anyMatch(permanent -> permanent.getCard().getName().equals("Kazuul's Cliffs"));
        }

        @Test
        @CardUsed({KazuulsFury.class, GrizzlyBears.class, Mountain.class})
        @DisplayName("Easy AI casts Kazuul's Fury by sacrificing its creature")
        void castsKazuulsFuryWithCreature() {
            giveAiPriority();
            for (int i = 0; i < 3; i++) {
                testHarness.addToBattlefield(aiTestPlayer, new Mountain());
            }
            testHarness.addToBattlefield(aiTestPlayer, new GrizzlyBears());
            KazuulsFury fury = new KazuulsFury();
            testHarness.setHand(aiTestPlayer, List.of(fury));
            testHarness.setLife(testHarness.getPlayer1(), 2);

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(fury.getId()));
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .noneMatch(permanent -> permanent.getCard().getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Easy AI does not cast Shrapnel Blast when its mana needs every artifact it could sacrifice")
        void doesNotSacrificeAPetalShrapnelBlastNeedsForMana() {
            giveAiPriority();
            testHarness.addToBattlefield(aiTestPlayer, new LotusPetal());
            testHarness.addToBattlefield(aiTestPlayer, new LotusPetal());
            ShrapnelBlast blast = new ShrapnelBlast();
            testHarness.setHand(aiTestPlayer, List.of(blast));
            testHarness.setLife(testHarness.getPlayer1(), 5);

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.recentRejections()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).hasSize(2);
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(blast);
        }

        @Test
        @DisplayName("Easy AI casts Shrapnel Blast with two Lotus Petals for mana by sacrificing its other artifact")
        void sacrificesTheArtifactShrapnelBlastNeedsNoManaFrom() {
            giveAiPriority();
            testHarness.addToBattlefield(aiTestPlayer, new LotusPetal());
            testHarness.addToBattlefield(aiTestPlayer, new LotusPetal());
            testHarness.addToBattlefield(aiTestPlayer, new Ornithopter());
            ShrapnelBlast blast = new ShrapnelBlast();
            testHarness.setHand(aiTestPlayer, List.of(blast));
            testHarness.setLife(testHarness.getPlayer1(), 5);

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(blast.getId()));
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).isEmpty();
        }

        @Test
        @DisplayName("Easy AI does not cast Sinister Waltz with only two creature cards in its graveyard")
        void doesNotCastSinisterWaltzWithTwoCreatureCards() {
            giveAiPriority();
            giveManaSources(Swamp::new, 4);
            testHarness.addToBattlefield(aiTestPlayer, new Mountain());
            testHarness.setGraveyard(aiTestPlayer, List.of(new GrizzlyBears(), new HolyDay(), new GrizzlyBears()));
            SinisterWaltz waltz = new SinisterWaltz();
            testHarness.setHand(aiTestPlayer, List.of(waltz));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.recentRejections()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(waltz);
        }

        @Test
        @DisplayName("Easy AI casts Sinister Waltz targeting the three creature cards in its graveyard")
        void castsSinisterWaltzTargetingThreeCreatureCards() {
            giveAiPriority();
            giveManaSources(Swamp::new, 4);
            testHarness.addToBattlefield(aiTestPlayer, new Mountain());
            GrizzlyBears first = new GrizzlyBears();
            GrizzlyBears second = new GrizzlyBears();
            GrizzlyBears third = new GrizzlyBears();
            testHarness.setGraveyard(aiTestPlayer, List.of(first, new HolyDay(), second, third));
            SinisterWaltz waltz = new SinisterWaltz();
            testHarness.setHand(aiTestPlayer, List.of(waltz));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(waltz.getId());
                assertThat(entry.getTargetCardIds())
                        .containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId());
            });
        }

        @Test
        @DisplayName("Easy AI does not cast Victimize without two creature cards in its graveyard")
        void doesNotCastVictimizeWithoutTwoCreatureCardsInGraveyard() {
            giveAiPriority();
            giveManaSources(Swamp::new, 3);
            testGd.playerGraveyards.get(aiTestPlayer.getId()).add(new HolyDay());
            Victimize victimize = new Victimize();
            testHarness.setHand(aiTestPlayer, List.of(victimize));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(victimize);
        }

        @Test
        @DisplayName("Easy AI does not cast Suffer the Past without cards in the target graveyard")
        void doesNotCastSufferThePastWithoutCardsInTargetGraveyard() {
            giveAiPriority();
            giveManaSources(Swamp::new, 2);
            SufferThePast sufferThePast = new SufferThePast();
            testHarness.setHand(aiTestPlayer, List.of(sufferThePast));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(sufferThePast);
        }

        @Test
        @DisplayName("Easy AI does not cast Rats' Feast with positive X when graveyards are empty")
        void doesNotCastRatsFeastWithoutGraveyardTargets() {
            giveAiPriority();
            giveManaSources(Swamp::new, 2);
            RatsFeast ratsFeast = new RatsFeast();
            testHarness.setHand(aiTestPlayer, List.of(ratsFeast));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(ratsFeast);
        }

        @Test
        @DisplayName("Easy AI casts Torrent of Souls at a player without its optional graveyard target")
        void castsTorrentOfSoulsWithoutOptionalGraveyardTarget() {
            giveAiPriority();
            giveManaSources(Swamp::new, 2);
            giveManaSources(Mountain::new, 3);
            TorrentOfSouls torrentOfSouls = new TorrentOfSouls();
            testHarness.setHand(aiTestPlayer, List.of(torrentOfSouls));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(torrentOfSouls);
            StackEntry spell = testGd.stack.getFirst();
            assertThat(spell.targetSlots()).extracting(spell::targetAt).containsExactly(human.getId());
        }

        @Test
        @DisplayName("Casts a spell with one target card and gives it the most expensive one it may take")
        void targetsTheMostExpensiveCard() {
            giveAiPriority();
            giveManaSources(Mountain::new, 4);
            Shock shock = new Shock();
            Opportunity opportunity = new Opportunity();
            testHarness.setGraveyard(aiTestPlayer, List.of(shock, opportunity, new ColossalDreadmaw()));
            testHarness.setHand(aiTestPlayer, List.of(new MizzixsMastery()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getTargetCardIds()).containsExactly(opportunity.getId());
        }

        @Test
        @DisplayName("Doesn't cast a spell with one target card while no graveyard has one it may take")
        void keepsASpellWithoutATargetCard() {
            giveAiPriority();
            giveManaSources(Mountain::new, 4);
            MizzixsMastery mastery = new MizzixsMastery();
            testHarness.setGraveyard(aiTestPlayer, List.of(new ColossalDreadmaw()));
            testHarness.setHand(aiTestPlayer, List.of(mastery));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(mastery);
        }

        @Test
        @DisplayName("Announces the greatest payable X a graveyard has a card for when the target's mana value must equal X")
        void announcesAnXAGraveyardCardHas() {
            giveAiPriority();
            giveManaSources(Swamp::new, 5);
            GrizzlyBears bears = new GrizzlyBears();
            testHarness.setGraveyard(aiTestPlayer, List.of(bears, new ColossalDreadmaw()));
            testHarness.setHand(aiTestPlayer, List.of(new PostmortemLunge()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getXValue()).isEqualTo(2);
                assertThat(entry.getTargetCardIds()).containsExactly(bears.getId());
            });
        }

        @Test
        @DisplayName("Doesn't cast a spell whose target's mana value must equal X when it can't pay the X of any card")
        void keepsASpellWhoseXNoCardHas() {
            giveAiPriority();
            giveManaSources(Swamp::new, 4);
            PostmortemLunge lunge = new PostmortemLunge();
            testHarness.setGraveyard(aiTestPlayer, List.of(new ColossalDreadmaw()));
            testHarness.setHand(aiTestPlayer, List.of(lunge));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(lunge);
        }

        @Test
        @DisplayName("Easy AI limits Finale of Promise graveyard targets to the announced X")
        void castsFinaleOfPromiseWithAffordableGraveyardTargets() {
            giveAiPriority();
            giveManaSources(Mountain::new, 4);
            Opportunity tooExpensive = new Opportunity();
            Shock affordable = new Shock();
            testHarness.setGraveyard(aiTestPlayer, List.of(tooExpensive, affordable));
            FinaleOfPromise finale = new FinaleOfPromise();
            testHarness.setHand(aiTestPlayer, List.of(finale));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(finale);
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
            assertThat(testGd.stack.getFirst().getTargetId()).isNull();
            assertThat(testGd.stack.getFirst().getTargetCardIds()).containsExactly(affordable.getId());
        }

        @Test
        @DisplayName("Easy AI does not cast Ajani's Response at an unaffordable untapped target")
        void doesNotCastTargetReducedSpellAtUnaffordableTarget() {
            giveAiPriority();
            giveManaSources(Plains::new, 1);
            giveManaSources(Island::new, 2);

            Permanent ownTappedCreature = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new GrizzlyBears());
            ownTappedCreature.setSummoningSick(false);
            ownTappedCreature.tap();
            Permanent opponentCreature = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            opponentCreature.setSummoningSick(false);
            testHarness.setHand(aiTestPlayer, List.of(new AjanisResponse()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                    .allMatch(permanent -> !permanent.isTapped());
        }
    }

    // ===== Creature mana restriction =====

    @Test
    @DisplayName("Easy AI does not attempt to cast requiresCreatureMana card with only land mana")
    void doesNotCastCreatureManaCardWithLandMana() throws Exception {
        Card myrSuperion = new Card();
        myrSuperion.setName("Myr Superion");
        myrSuperion.setType(CardType.CREATURE);
        myrSuperion.setManaCost("{2}");
        myrSuperion.setPower(5);
        myrSuperion.setToughness(6);
        myrSuperion.setRequiresCreatureMana(true);
        gd.playerHands.get(aiPlayer.getId()).add(myrSuperion);

        // Only land mana available — no creature mana
        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.COLORLESS, 2);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT attempt to cast — creature mana requirement not met
        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI casts requiresCreatureMana card when creature mana is available")
    void castsCreatureManaCardWithCreatureMana() throws Exception {
        Card myrSuperion = new Card();
        myrSuperion.setName("Myr Superion");
        myrSuperion.setType(CardType.CREATURE);
        myrSuperion.setManaCost("{2}");
        myrSuperion.setPower(5);
        myrSuperion.setToughness(6);
        myrSuperion.setRequiresCreatureMana(true);
        gd.playerHands.get(aiPlayer.getId()).add(myrSuperion);

        // Creature mana available
        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.COLORLESS, 2, ManaProvenance.of(ManaSourceTrait.CREATURE));

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        // Should attempt to cast — creature mana requirement met
        verify(messageHandler).beginCast(any(), any());
    }

    // ===== Sacrifice cost restriction =====

    @Test
    @DisplayName("Easy AI does not attempt to cast spell with a sacrifice-an-artifact cost when no artifact available")
    void doesNotCastSacrificeArtifactCostWithNoArtifact() throws Exception {
        Card sacrificeSpell = new Card();
        sacrificeSpell.setName("Test Artifact Sac");
        sacrificeSpell.setType(CardType.SORCERY);
        sacrificeSpell.setManaCost("{R}");
        sacrificeSpell.addCastingCost(new SacrificePermanentCost(new PermanentIsArtifactPredicate(), "an artifact", false));
        gd.playerHands.get(aiPlayer.getId()).add(sacrificeSpell);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.RED, 1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT attempt to cast — no artifact to sacrifice
        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI does not attempt to cast spell with a sacrifice-a-creature cost when no creature available")
    void doesNotCastSacrificeACreatureSpellWithNoCreature() throws Exception {
        Card sacrificeSpell = new Card();
        sacrificeSpell.setName("Test Creature Sac");
        sacrificeSpell.setType(CardType.SORCERY);
        sacrificeSpell.setManaCost("{R}");
        sacrificeSpell.addCastingCost(SacrificePermanentCost.creature());
        gd.playerHands.get(aiPlayer.getId()).add(sacrificeSpell);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.RED, 1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT attempt to cast — no creature to sacrifice
        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    // ===== tryCastSpell silent failure recovery =====

    @Test
    @DisplayName("Easy AI passes priority when spell cast is silently rejected")
    void passesPriorityWhenSpellCastSilentlyRejected() throws Exception {
        Card creature = new Card();
        creature.setName("Test Bear");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{1}{G}");
        creature.setPower(2);
        creature.setToughness(2);
        gd.playerHands.get(aiPlayer.getId()).add(creature);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.GREEN, 1);
        pool.add(ManaColor.COLORLESS, 1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI does NOT pass priority when spell cast succeeds")
    void doesNotPassPriorityWhenSpellCastSucceeds() throws Exception {
        Card creature = new Card();
        creature.setName("Test Bear");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{1}{G}");
        creature.setPower(2);
        creature.setToughness(2);
        gd.playerHands.get(aiPlayer.getId()).add(creature);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.GREEN, 1);
        pool.add(ManaColor.COLORLESS, 1);

        Mockito.doAnswer(inv -> {
            gd.playerHands.get(aiPlayer.getId()).removeFirst();
            return null;
        }).when(messageHandler).beginCast(any(), any());

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler).beginCast(any(), any());
        verify(messageHandler, never()).handlePassPriority(any());
    }

    // ===== Identity-based cast detection (explore-refill regression) =====

    @Test
    @DisplayName("Easy AI detects cast success when ETB refills hand with a land (e.g. Explore)")
    void detectsCastSuccessWhenEtbRefillsHandWithLand() throws Exception {
        // Regression: Queen's Agent ETB triggers Explore which can refill hand with a land,
        // leaving hand.size() unchanged. The fix uses identity (hand.contains) not size.
        Card creature = new Card();
        creature.setName("Queen's Agent");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{5}{B}");
        creature.setPower(3);
        creature.setToughness(3);
        gd.playerHands.get(aiPlayer.getId()).add(creature);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.BLACK, 1);
        pool.add(ManaColor.COLORLESS, 5);

        Mockito.doAnswer(inv -> {
            // Simulate explore: remove the creature from hand, add a land (null mana cost)
            List<Card> hand = gd.playerHands.get(aiPlayer.getId());
            hand.remove(creature);
            Card revealedLand = new Card();
            revealedLand.setName("Forest");
            revealedLand.setType(CardType.LAND);
            // Lands have null manaCost — this is what triggered the downstream NPE
            hand.add(revealedLand);
            return null;
        }).when(messageHandler).beginCast(any(), any());

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler).beginCast(any(), any());
        // Cast succeeded (creature is no longer in hand) — AI must NOT pass priority
        verify(messageHandler, never()).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI still detects genuine silent failure when hand has other cards")
    void detectsGenuineFailureWhenHandHasOtherCards() throws Exception {
        // Hand has two cards — the castable creature plus a sibling.
        // Simulate a silent failure (beginCast does nothing). Size-based detection
        // would also work here, but identity detection must still see the creature in hand.
        Card creature = new Card();
        creature.setName("Test Bear");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{1}{G}");
        creature.setPower(2);
        creature.setToughness(2);
        Card sibling = new Card();
        sibling.setName("Other Card");
        sibling.setType(CardType.SORCERY);
        sibling.setManaCost("{10}{U}{U}"); // Unaffordable — AI won't pick it
        gd.playerHands.get(aiPlayer.getId()).add(creature);
        gd.playerHands.get(aiPlayer.getId()).add(sibling);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.GREEN, 1);
        pool.add(ManaColor.COLORLESS, 1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI does not throw when ETB refills hand with a null-cost land")
    void noExceptionWhenEtbRefillsHandWithNullCostLand() throws Exception {
        // Guards against NPE: before the fix, the stale-hand detection returned "failed",
        // leading downstream code paths to operate on a now-land card with null mana cost.
        Card creature = new Card();
        creature.setName("Queen's Agent");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{5}{B}");
        creature.setPower(3);
        creature.setToughness(3);
        gd.playerHands.get(aiPlayer.getId()).add(creature);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.BLACK, 1);
        pool.add(ManaColor.COLORLESS, 5);

        Mockito.doAnswer(inv -> {
            List<Card> hand = gd.playerHands.get(aiPlayer.getId());
            hand.remove(creature);
            Card revealedLand = new Card();
            revealedLand.setName("Forest");
            revealedLand.setType(CardType.LAND);
            hand.add(revealedLand);
            return null;
        }).when(messageHandler).beginCast(any(), any());

        assertThatCode(() -> createEngine().handleEvent(AiDecisionKind.GAME_STATE))
                .doesNotThrowAnyException();
    }

    // ===== Blocker eligibility uses canBlock =====

    @Test
    @DisplayName("Easy AI skips creatures that canBlock() returns false for when declaring blockers")
    void skipsCreaturesThatCannotBlock() throws Exception {
        UUID opponentId = gd.orderedPlayerIds.get(1);

        // Opponent has a 3/3 attacking creature
        Card attackerCard = new Card();
        attackerCard.setName("Opponent Bear");
        attackerCard.setType(CardType.CREATURE);
        attackerCard.setPower(3);
        attackerCard.setToughness(3);
        Permanent attacker = new Permanent(attackerCard);
        attacker.setAttacking(true);
        gd.playerBattlefields.get(opponentId).add(attacker);

        // AI has a 4/4 creature that cannot block (e.g. has CantBlockEffect)
        Card cantBlockCard = new Card();
        cantBlockCard.setName("Restricted Creature");
        cantBlockCard.setType(CardType.CREATURE);
        cantBlockCard.setPower(4);
        cantBlockCard.setToughness(4);
        Permanent cantBlocker = new Permanent(cantBlockCard);
        gd.playerBattlefields.get(aiPlayer.getId()).add(cantBlocker);

        // block legality returns false for the restricted creature
        when(blockLegalityService.canBlock(nullable(BlockLegalityContext.class), eq(cantBlocker))).thenReturn(false);

        gd.interaction.beginInteraction(new PendingInteraction.BlockerDeclaration(aiPlayer.getId()));
        createEngine().handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        // Should declare no blockers since the only creature can't block
        ArgumentCaptor<DeclareBlockersRequest> captor = ArgumentCaptor.forClass(DeclareBlockersRequest.class);
        verify(messageHandler).handleDeclareBlockers(captor.capture());
        assertThat(captor.getValue().blockerAssignments()).isEmpty();
    }

    @Test
    @DisplayName("Easy AI ignores a blocker-declaration event for another player")
    void ignoresBlockerDeclarationForAnotherPlayer() {
        UUID opponentId = gd.orderedPlayerIds.get(1);
        gd.interaction.beginInteraction(new PendingInteraction.BlockerDeclaration(opponentId));

        createEngine().handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        verify(messageHandler, never()).handleDeclareBlockers(any());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class).decidingPlayerId())
                .isEqualTo(opponentId);
    }

    // ===== Spell casting restrictions (cost modifiers, spell limits) =====

    @Test
    @DisplayName("Easy AI does not cast spell when cost modifier makes it unaffordable")
    void doesNotCastWhenCostModifierMakesUnaffordable() throws Exception {
        Card creature = new Card();
        creature.setName("Test Bear");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{1}{G}");
        creature.setPower(2);
        creature.setToughness(2);
        gd.playerHands.get(aiPlayer.getId()).add(creature);

        // Exactly enough mana for base cost {1}{G} = 2 total
        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.GREEN, 1);
        pool.add(ManaColor.COLORLESS, 1);

        // Cost modifier adds 1 (e.g. opponent has Thalia) — now needs 3 total
        when(castingCostService.getCastCostModifier(any(), any(), any())).thenReturn(1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT attempt to cast — can't afford with cost increase
        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI casts spell when cost modifier is negative (cost reduction)")
    void castsSpellWithCostReduction() throws Exception {
        Card creature = new Card();
        creature.setName("Expensive Creature");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{3}{G}");
        creature.setPower(4);
        creature.setToughness(4);
        gd.playerHands.get(aiPlayer.getId()).add(creature);

        // Only 3 mana available — normally can't afford {3}{G} (4 total)
        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.GREEN, 1);
        pool.add(ManaColor.COLORLESS, 2);

        // Cost reduction of 1 — now only needs 3 total
        when(castingCostService.getCastCostModifier(any(), any(), any())).thenReturn(-1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        // Should attempt to cast — affordable with cost reduction
        verify(messageHandler).beginCast(any(), any());
    }

    @Test
    @DisplayName("Easy AI does not cast spell when the engine playability check returns false")
    void doesNotCastWhenSpellCastingNotAllowed() throws Exception {
        Card creature = new Card();
        creature.setName("Test Bear");
        creature.setType(CardType.CREATURE);
        creature.setManaCost("{1}{G}");
        creature.setPower(2);
        creature.setToughness(2);
        gd.playerHands.get(aiPlayer.getId()).add(creature);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.GREEN, 1);
        pool.add(ManaColor.COLORLESS, 1);

        // Engine says not playable (e.g. spell limit reached, type restricted, silenced)
        AiTestPlayabilityStub.installPotentialManaService(actionAvailabilityService, gameQueryService);
        when(actionAvailabilityService.isCardPlayable(any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt()))
                .thenReturn(false);

        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                gd.id, aiPlayer, gameRegistry, messageHandler,
                gameQueryService, blockLegalityService, combatAttackService, actionAvailabilityService,
                castingCostService, castingPermissionService,
                targetValidationService,
                new com.github.laxika.magicalvibes.service.target.TargetLegalityService(gameQueryService,
                        new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(gameQueryService),
                        targetValidationService,
                        Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class),
                        new com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService(gameQueryService,
                                new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(gameQueryService)),
                        new com.github.laxika.magicalvibes.service.target.TargetabilityService(gameQueryService),
                        new com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups(gameQueryService,
                                new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(gameQueryService),
                                Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class))));
        engine.handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT attempt to cast — spell casting restricted
        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    // ===== Divided damage spells =====

    @Test
    @DisplayName("Easy AI does not cast divided damage spell when no valid targets exist")
    void doesNotCastDividedDamageSpellWithNoValidTargets() throws Exception {
        Card spell = new Card();
        spell.setName("Test Divided Damage");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{1}{R}");
        spell.target(null, 1, 3)
                .addSpellEffect(DealDividedDamageEffect.chosenAmongTargetCreatures(3));
        gd.playerHands.get(aiPlayer.getId()).add(spell);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.RED, 1);
        pool.add(ManaColor.COLORLESS, 1);

        // No creatures on opponent's battlefield

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    // ===== X-spell cost modifier handling =====

    @Test
    @DisplayName("Easy AI does not cast X-spell when cost modifier makes X=0")
    void doesNotCastXSpellWhenCostModifierMakesXZero() throws Exception {
        // X-cost sorcery: {X}{B}{B}
        Card xSpell = new Card();
        xSpell.setName("Test X Spell");
        xSpell.setType(CardType.SORCERY);
        xSpell.setManaCost("{X}{B}{B}");
        gd.playerHands.get(aiPlayer.getId()).add(xSpell);

        // 4 black mana → without modifier maxX=2, with modifier +2 maxX=0
        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.BLACK, 4);

        // Cost modifier +2 — no X value is affordable
        when(castingCostService.getCastCostModifier(any(), any(), any())).thenReturn(2);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT attempt to cast — maxX is 0
        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Nested
    @DisplayName("Attacker declaration regressions")
    class AttackerDeclarationRegressionTests {

        private GameTestHarness combatHarness;
        private Player opponent;
        private Player combatAiPlayer;
        private GameData combatGd;
        private EasyAiDecisionEngine combatAi;

        @BeforeEach
        void setUpCombatHarness() {
            combatHarness = new GameTestHarness();
            opponent = combatHarness.getPlayer1();
            combatAiPlayer = combatHarness.getPlayer2();
            combatGd = combatHarness.getGameData();
            combatHarness.skipMulligan();
            combatHarness.clearMessages();
            FakeConnection aiConn = new FakeConnection("ai-easy-attacker-regression-test");
            combatHarness.getSessionManager().registerPlayer(aiConn, combatAiPlayer.getId(), "Bob");
            combatAi = new EasyAiDecisionEngine(combatGd.id, combatAiPlayer, combatHarness.getGameRegistry(),
                    combatHarness.getGameService(), combatHarness.getGameQueryService(),
                    combatHarness.getBlockLegalityService(), combatHarness.getCombatAttackService(),
                    combatHarness.getGameActionAvailabilityService(), combatHarness.getCastingCostService(),
                    combatHarness.getCastingPermissionService(), combatHarness.getTargetValidationService(),
                    combatHarness.getTargetLegalityService());
        }

        @Test
        @DisplayName("Easy AI declares a blocker required to block if able")
        void honorsMustBlockIfAbleRequirement() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent blocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            blocker.setSummoningSick(false);
            combatGd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new MustBlockEachCombatEffect(), blocker.getId(), Duration.UNTIL_END_OF_TURN));

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            combatAi.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

            assertThat(blocker.isBlocking()).isTrue();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI reserves a creature to pay Hollow Warrior's block cost")
        void reservesCreatureForBlockTapCost() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent warrior = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new HollowWarrior());
            warrior.setSummoningSick(false);
            Permanent support = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            support.setSummoningSick(false);

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            int attackerIndex = combatGd.playerBattlefields.get(opponent.getId()).indexOf(attacker);
            int warriorIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(warrior);
            int supportIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(support);
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                        new BlockerAssignment(warriorIndex, attackerIndex),
                        new BlockerAssignment(supportIndex, attackerIndex))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(warrior.isBlocking()).isTrue();
            assertThat(support.isBlocking()).isFalse();
            assertThat(support.isTapped()).isTrue();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI reassigns an existing blocker to a Lure attacker")
        void reassignsExistingBlockerToLureAttacker() {
            Permanent lureAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            lureAttacker.setSummoningSick(false);
            lureAttacker.setAttacking(true);
            Permanent lure = combatHarness.addToBattlefieldAndReturn(opponent, new Lure());
            lure.setAttachedTo(lureAttacker.getId());
            Permanent otherAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            otherAttacker.setSummoningSick(false);
            otherAttacker.setAttacking(true);
            Permanent blocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new HillGiant());
            blocker.setSummoningSick(false);

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            int otherAttackerIndex = combatGd.playerBattlefields.get(opponent.getId()).indexOf(otherAttacker);
            int blockerIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(blocker);
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(
                        List.of(new BlockerAssignment(blockerIndex, otherAttackerIndex))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(blocker.getBlockingTargetIds()).containsExactly(lureAttacker.getId());
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @CardUsed({GrizzlyBears.class, HillGiant.class})
        @DisplayName("Easy AI blocks every attacker with a creature that must block each attacking creature, keeping its other block")
        void blocksEachAttackerWhenRequired() {
            Permanent firstAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            firstAttacker.setSummoningSick(false);
            firstAttacker.setAttacking(true);
            Permanent secondAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new HillGiant());
            secondAttacker.setSummoningSick(false);
            secondAttacker.setAttacking(true);
            Permanent requiredBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            requiredBlocker.setSummoningSick(false);
            Permanent otherBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            otherBlocker.setSummoningSick(false);
            combatGd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, opponent.getId(),
                    new CanBlockAnyNumberOfCreaturesEffect(), requiredBlocker.getId(), Duration.UNTIL_END_OF_TURN));
            combatGd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, opponent.getId(),
                    new MustBlockEachAttackingCreatureEffect(), requiredBlocker.getId(), Duration.UNTIL_END_OF_TURN));

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            List<Permanent> attackers = combatGd.playerBattlefields.get(opponent.getId());
            List<Permanent> blockers = combatGd.playerBattlefields.get(combatAiPlayer.getId());
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(new BlockerAssignment(
                        blockers.indexOf(otherBlocker), attackers.indexOf(secondAttacker)))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(requiredBlocker.getBlockingTargetIds())
                    .containsExactlyInAnyOrder(firstAttacker.getId(), secondAttacker.getId());
            assertThat(otherBlocker.getBlockingTargetIds()).containsExactly(secondAttacker.getId());
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        }

        @Test
        @CardUsed(GrizzlyBears.class)
        @DisplayName("Easy AI declares the only attacker blocked when its strategy declines a block it must make")
        void repairsEmptyDeclarationWhenEachAttackerMustBeBlocked() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent blocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            blocker.setSummoningSick(false);
            combatGd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, opponent.getId(),
                    new MustBlockEachAttackingCreatureEffect(), blocker.getId(), Duration.UNTIL_END_OF_TURN));

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of()));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        }

        @Test
        @CardUsed({GrizzlyBears.class, HillGiant.class})
        @DisplayName("Easy AI keeps only the block on the strongest attacker when it can block with one creature this combat")
        void capsBlockersAcrossAttackers() {
            Permanent weakAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            weakAttacker.setSummoningSick(false);
            weakAttacker.setAttacking(true);
            Permanent strongAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new HillGiant());
            strongAttacker.setSummoningSick(false);
            strongAttacker.setAttacking(true);
            Permanent firstBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            firstBlocker.setSummoningSick(false);
            Permanent secondBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            secondBlocker.setSummoningSick(false);
            combatGd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Mirri, Weatherlight Duelist", null, opponent.getId(),
                    new MaximumCombatCreaturesEffect(Integer.MAX_VALUE, 1), combatAiPlayer.getId(), Duration.UNTIL_END_OF_COMBAT));

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            List<Permanent> attackers = combatGd.playerBattlefields.get(opponent.getId());
            List<Permanent> blockers = combatGd.playerBattlefields.get(combatAiPlayer.getId());
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                        new BlockerAssignment(blockers.indexOf(firstBlocker), attackers.indexOf(weakAttacker)),
                        new BlockerAssignment(blockers.indexOf(secondBlocker), attackers.indexOf(strongAttacker)))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(firstBlocker.isBlocking()).isFalse();
            assertThat(secondBlocker.getBlockingTargetIds()).containsExactly(strongAttacker.getId());
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        }

        @Test
        @CardUsed({GrizzlyBears.class, HillGiant.class, Lure.class})
        @DisplayName("Easy AI gives its only permitted block to a Lure attacker over a stronger one")
        void blockerCapKeepsRequiredBlock() {
            Permanent lureAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            lureAttacker.setSummoningSick(false);
            lureAttacker.setAttacking(true);
            Permanent lure = combatHarness.addToBattlefieldAndReturn(opponent, new Lure());
            lure.setAttachedTo(lureAttacker.getId());
            Permanent strongAttacker = combatHarness.addToBattlefieldAndReturn(opponent, new HillGiant());
            strongAttacker.setSummoningSick(false);
            strongAttacker.setAttacking(true);
            Permanent firstBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            firstBlocker.setSummoningSick(false);
            Permanent secondBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            secondBlocker.setSummoningSick(false);
            combatGd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Mirri, Weatherlight Duelist", null, opponent.getId(),
                    new MaximumCombatCreaturesEffect(Integer.MAX_VALUE, 1), combatAiPlayer.getId(), Duration.UNTIL_END_OF_COMBAT));

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            List<Permanent> attackers = combatGd.playerBattlefields.get(opponent.getId());
            List<Permanent> blockers = combatGd.playerBattlefields.get(combatAiPlayer.getId());
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                        new BlockerAssignment(blockers.indexOf(firstBlocker), attackers.indexOf(lureAttacker)),
                        new BlockerAssignment(blockers.indexOf(secondBlocker), attackers.indexOf(strongAttacker)))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(List.of(firstBlocker, secondBlocker)).filteredOn(Permanent::isBlocking).singleElement()
                    .satisfies(blocker -> assertThat(blocker.getBlockingTargetIds())
                            .containsExactly(lureAttacker.getId()));
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        }

        @Test
        @DisplayName("Easy AI caps Lure blocks to an aura-granted maximum")
        void capsLureBlocksToAuraGrantedMaximum() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new KjeldoranRoyalGuard());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent authority = combatHarness.addToBattlefieldAndReturn(opponent, new AlphaAuthority());
            authority.setAttachedTo(attacker.getId());
            Permanent lure = combatHarness.addToBattlefieldAndReturn(opponent, new Lure());
            lure.setAttachedTo(attacker.getId());
            Permanent firstBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            firstBlocker.setSummoningSick(false);
            Permanent secondBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            secondBlocker.setSummoningSick(false);

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            int attackerIndex = combatGd.playerBattlefields.get(opponent.getId()).indexOf(attacker);
            int firstBlockerIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(firstBlocker);
            int secondBlockerIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(secondBlocker);
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                        new BlockerAssignment(firstBlockerIndex, attackerIndex),
                        new BlockerAssignment(secondBlockerIndex, attackerIndex))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(List.of(firstBlocker, secondBlocker)).filteredOn(Permanent::isBlocking).hasSize(1);
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI drops a partial Tromokratis block without rejection")
        void dropsPartialTromokratisBlockWithoutRejection() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new Tromokratis());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent firstBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            firstBlocker.setSummoningSick(false);
            Permanent secondBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new HillGiant());
            secondBlocker.setSummoningSick(false);

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            int firstBlockerIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(firstBlocker);
            int attackerIndex = combatGd.playerBattlefields.get(opponent.getId()).indexOf(attacker);
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                        new BlockerAssignment(firstBlockerIndex, attackerIndex))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(firstBlocker.isBlocking()).isFalse();
            assertThat(secondBlocker.isBlocking()).isFalse();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @CardUsed({HillGiant.class, Okk.class, Hipparion.class})
        @DisplayName("Easy AI drops Okk when its greater-power partner is unaffordable")
        void dropsOkkWhenGreaterPowerPartnerIsUnaffordable() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new HillGiant());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent okk = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new Okk());
            okk.setSummoningSick(false);
            TestCards.mutableCard(okk).setPower(2);
            Permanent partner = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new Hipparion());
            partner.setSummoningSick(false);
            TestCards.mutableCard(partner).setPower(4);

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            int attackerIndex = combatGd.playerBattlefields.get(opponent.getId()).indexOf(attacker);
            int okkIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(okk);
            int partnerIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(partner);
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                        new BlockerAssignment(okkIndex, attackerIndex),
                        new BlockerAssignment(partnerIndex, attackerIndex))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(okk.isBlocking()).isFalse();
            assertThat(partner.isBlocking()).isFalse();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI leaves Tromokratis unblocked when a defending creature cannot block")
        void leavesTromokratisUnblockedWhenADefendingCreatureCannotBlock() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new Tromokratis());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent firstBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            firstBlocker.setSummoningSick(false);
            Permanent secondBlocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new HillGiant());
            secondBlocker.setSummoningSick(false);
            secondBlocker.tap();

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            int firstBlockerIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(firstBlocker);
            int attackerIndex = combatGd.playerBattlefields.get(opponent.getId()).indexOf(attacker);
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                        new BlockerAssignment(firstBlockerIndex, attackerIndex))));
                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(firstBlocker.isBlocking()).isFalse();
            assertThat(secondBlocker.isBlocking()).isFalse();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI does not submit an unaffordable block tax from an attacking Archangel")
        void dropsUnaffordableGlobalBlockTax() {
            Permanent archangel = combatHarness.addToBattlefieldAndReturn(opponent, new ArchangelOfTithes());
            archangel.setSummoningSick(false);
            archangel.setAttacking(true);
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            Permanent blocker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new HillGiant());
            blocker.setSummoningSick(false);

            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.DECLARE_BLOCKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginBlockerDeclarationInput();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(new BlockerAssignment(
                        combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(blocker),
                        combatGd.playerBattlefields.get(opponent.getId()).indexOf(attacker)))));

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(blocker.isBlocking()).isFalse();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI removes a creature that can only attack alone from a larger group")
        void removesCanOnlyAttackAloneCreature() {
            Permanent restricted = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            restricted.setSummoningSick(false);
            Permanent aura = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new Errantry());
            aura.setAttachedTo(restricted.getId());
            Permanent unrestricted = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            unrestricted.setSummoningSick(false);
            combatHarness.forceActivePlayer(combatAiPlayer);

            List<Integer> result = List.copyOf(
                    combatAi.combatTax.affordableAttackers(combatGd, List.of(0, 2), true).keySet());

            assertThat(result).containsExactly(2);
        }

        @Test
        @DisplayName("Easy AI keeps one creature when every selected creature can only attack alone")
        void keepsOneWhenAllCanOnlyAttackAlone() {
            Permanent firstRestricted = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            firstRestricted.setSummoningSick(false);
            Permanent firstAura = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new Errantry());
            firstAura.setAttachedTo(firstRestricted.getId());
            Permanent secondRestricted = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            secondRestricted.setSummoningSick(false);
            Permanent secondAura = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new Errantry());
            secondAura.setAttachedTo(secondRestricted.getId());
            combatHarness.forceActivePlayer(combatAiPlayer);

            List<Integer> result = List.copyOf(
                    combatAi.combatTax.affordableAttackers(combatGd, List.of(0, 2), true).keySet());

            assertThat(result).containsExactly(0);
        }

        @Test
        @DisplayName("Easy AI includes an attack-if-another-attacks creature")
        void includesConditionalAttackRequirement() {
            combatGd.playerLifeTotals.put(opponent.getId(), 5);
            Permanent cyclops = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new EkunduCyclops());
            cyclops.setSummoningSick(false);
            Permanent bears = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            bears.setSummoningSick(false);

            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.inMutationScope(() ->
                    combatHarness.getCombatAttackService().handleDeclareAttackersStep(combatGd));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(cyclops.isAttacking()).isTrue();
            assertThat(bears.isAttacking()).isTrue();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI chooses a legal attacker when forced and the first candidate is restricted")
        void doesNotDeclareOrcishConscriptsWithoutEnoughOtherAttackers() {
            Permanent conscripts = combatHarness.addToBattlefieldAndReturn(combatAiPlayer,
                    new OrcishConscripts());
            conscripts.setSummoningSick(false);
            Permanent ally = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            ally.setSummoningSick(false);
            Permanent trove = combatHarness.addToBattlefieldAndReturn(opponent, new TroveOfTemptation());
            trove.setSummoningSick(false);
            Permanent blocker = combatHarness.addToBattlefieldAndReturn(opponent, new AirElemental());
            blocker.setSummoningSick(false);

            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginAttackerDeclarationInput();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), conscripts.getId())).isFalse();
            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), ally.getId())).isTrue();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI ignores a stale attacker-declaration event")
        void ignoresStaleAttackerDeclarationEvent() {
            Permanent attacker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            attacker.setSummoningSick(false);
            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginAttackerDeclarationInput();

            combatAi.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            TurnStep stepAfterDeclaration = combatGd.currentStep;
            int lifeAfterDeclaration = combatGd.getLife(opponent.getId());

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(lifeAfterDeclaration).isEqualTo(18);
            assertThat(combatGd.currentStep).isEqualTo(stepAfterDeclaration);
            assertThat(combatGd.getLife(opponent.getId())).isEqualTo(lifeAfterDeclaration);
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        }

        @Test
        @DisplayName("Easy AI does not submit a creature barred by Island Sanctuary")
        void doesNotSubmitCreatureBarredByIslandSanctuary() {
            combatHarness.addToBattlefield(opponent, new IslandSanctuary());
            combatGd.turnNumber = 2;
            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.UPKEEP);
            combatHarness.clearPriorityPassed();
            combatHarness.passBothPriorities();
            combatHarness.handleMayAbilityChosen(opponent, true);

            Permanent attacker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            attacker.setSummoningSick(false);
            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginAttackerDeclarationInput();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(attacker.isAttacking()).isFalse();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        }

        @Test
        @DisplayName("Easy AI sends a required attacker to an available planeswalker")
        void sendsRequiredAttackerToAvailablePlaneswalker() {
            combatHarness.addToBattlefield(opponent, new IslandSanctuary());
            Permanent planeswalker = combatHarness.addToBattlefieldAndReturn(opponent, new JaceBeleren());
            planeswalker.setCounterCount(CounterType.LOYALTY, 3);
            Permanent blocker = combatHarness.addToBattlefieldAndReturn(opponent, new GrizzlyBears());
            blocker.setSummoningSick(false);
            combatGd.turnNumber = 2;
            combatHarness.forceActivePlayer(opponent);
            combatHarness.forceStep(TurnStep.UPKEEP);
            combatHarness.clearPriorityPassed();
            combatHarness.passBothPriorities();
            combatHarness.handleMayAbilityChosen(opponent, true);

            Permanent attacker = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new Ramroller());
            attacker.setSummoningSick(false);
            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.inMutationScope(() ->
                    combatHarness.getCombatAttackService().handleDeclareAttackersStep(combatGd));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(attacker.isAttacking()).isTrue();
            assertThat(attacker.getAttackTarget()).isEqualTo(planeswalker.getId());
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                    .isNull();
        }

        @Test
        @CardUsed({GideonJura.class, GrizzlyBears.class})
        @DisplayName("Easy AI attacks Gideon Jura with a creature his +2 requires to attack him")
        void attacksGideonJuraWhenTauntedByHisPlusTwo() {
            Permanent gideon = combatHarness.addToBattlefieldAndReturn(opponent, new GideonJura());
            gideon.setCounterCount(CounterType.LOYALTY, 6);
            Permanent bear = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            bear.setSummoningSick(false);
            FloatingCombatRules.taunt(combatGd, opponent.getId(), combatAiPlayer.getId(), gideon.getId());

            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.inMutationScope(() -> combatHarness.getCombatAttackService().handleDeclareAttackersStep(combatGd));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }
            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), bear.getId())).isTrue();
            assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
            assertThat(combatGd.getLife(opponent.getId())).isEqualTo(20);
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        }

        @Test
        @DisplayName("Easy AI respects a controller-scoped attacker limit")
        void respectsControllerScopedAttackerLimit() {
            combatGd.playerLifeTotals.put(opponent.getId(), 20);
            Permanent limit = combatHarness.addToBattlefieldAndReturn(opponent, new Crawlspace());
            limit.setSummoningSick(false);
            Permanent first = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            first.setSummoningSick(false);
            Permanent second = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            second.setSummoningSick(false);
            Permanent third = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            third.setSummoningSick(false);

            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginAttackerDeclarationInput();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(0, 1, 2), null));

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(combatGd.getLife(opponent.getId())).isEqualTo(16);
            assertThat(combatGd.gameLog.stream().map(entry -> entry.plainText()))
                    .anyMatch(log -> log.contains("declares 2 attackers."));
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("Easy AI keeps an attacker group payable when one attacker has a creature-tap cost")
        void keepsCreatureTapAttackCostPayable() {
            Permanent warrior = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new HollowWarrior());
            warrior.setSummoningSick(false);
            Permanent support = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            support.setSummoningSick(false);

            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginAttackerDeclarationInput();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(0, 1), null));

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), warrior.getId())).isTrue();
            assertThat(support.isTapped()).isTrue();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                    .isNull();
        }

        @Test
        @CardUsed({LotusPetal.class, GhostlyPrison.class, GrizzlyBears.class})
        @DisplayName("Easy AI attacks with the creature it chose after sacrificing artifacts for the attack tax")
        void attacksWithChosenCreatureAfterSacrificingForAttackTax() {
            combatHarness.addToBattlefield(opponent, new GhostlyPrison());
            combatHarness.addToBattlefield(combatAiPlayer, new LotusPetal());
            combatHarness.addToBattlefield(combatAiPlayer, new LotusPetal());
            Permanent chosen = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            chosen.setSummoningSick(false);
            combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears()).setSummoningSick(false);
            Permanent atChosenIndexAfterPaying = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            atChosenIndexAfterPaying.setSummoningSick(false);
            int chosenIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(chosen);

            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.beginAttackerDeclarationInput();

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(chosenIndex), null));

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), chosen.getId())).isTrue();
            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), atChosenIndexAfterPaying.getId())).isFalse();
            assertThat(combatGd.playerBattlefields.get(combatAiPlayer.getId()))
                    .noneMatch(permanent -> permanent.getCard() instanceof LotusPetal);
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        }

        @Test
        @CardUsed({BerserkersOfBloodRidge.class, Errantry.class, GrizzlyBears.class})
        @DisplayName("Easy AI attacks alone with a must-attack creature that can only attack alone")
        void attacksAloneWithRequiredCreatureThatCanOnlyAttackAlone() {
            Permanent berserkers = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new BerserkersOfBloodRidge());
            berserkers.setSummoningSick(false);
            Permanent aura = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new Errantry());
            aura.setAttachedTo(berserkers.getId());
            Permanent bears = combatHarness.addToBattlefieldAndReturn(combatAiPlayer, new GrizzlyBears());
            bears.setSummoningSick(false);
            int bearsIndex = combatGd.playerBattlefields.get(combatAiPlayer.getId()).indexOf(bears);

            combatHarness.forceActivePlayer(combatAiPlayer);
            combatHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            combatHarness.clearPriorityPassed();
            combatHarness.inMutationScope(() -> combatHarness.getCombatAttackService().handleDeclareAttackersStep(combatGd));

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                combatAi.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(bearsIndex), null));

                assertThat(watcher.drainFailures()).isEmpty();
            } finally {
                watcher.uninstall();
            }

            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), berserkers.getId())).isTrue();
            assertThat(AttackHistory.creatureAttacked(combatGd.turnHistory(), bears.getId())).isFalse();
            assertThat(combatGd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        }
    }

    // ===== Attack tax handling =====

    @Test
    @DisplayName("Easy AI caps attackers to affordable count when attack tax is present")
    void capsAttackersWhenAttackTaxPresent() throws Exception {
        gd.currentStep = TurnStep.DECLARE_ATTACKERS;
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

        // 3 creatures on the AI battlefield
        for (int i = 0; i < 3; i++) {
            Permanent creature = new Permanent(new Card());
            TestCards.mutableCard(creature).setName("Bear " + i);
            TestCards.mutableCard(creature).setType(CardType.CREATURE);
            TestCards.mutableCard(creature).setPower(2);
            TestCards.mutableCard(creature).setToughness(2);
            creature.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(creature);
        }

        // AI has 2 mana in pool — tax is {1} per creature, so can afford at most 2
        gd.playerManaPools.get(aiPlayer.getId()).add(ManaColor.COLORLESS, 2);

        when(combatAttackService.getAttackableCreatureIndices(gd, aiPlayer.getId()))
                .thenReturn(List.of(0, 1, 2));
        when(combatAttackService.getMustAttackIndices(eq(gd), eq(aiPlayer.getId()), any()))
                .thenReturn(List.of());
        when(castingCostService.getAttackPaymentPerCreature(
                eq(gd), eq(aiPlayer.getId()), eq(gd.orderedPlayerIds.get(1)), any()))
                .thenReturn(1);
        when(gameQueryService.getEffectivePower(eq(gd), any())).thenReturn(2);
        when(gameQueryService.getEffectiveToughness(eq(gd), any())).thenReturn(2);

        createEngine().handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        ArgumentCaptor<DeclareAttackersRequest> captor = ArgumentCaptor.forClass(DeclareAttackersRequest.class);
        verify(messageHandler).handleDeclareAttackers(captor.capture());

        assertThat(captor.getValue().attackerIndices()).hasSizeLessThanOrEqualTo(2);
    }

    // ===== Rejected attacker declarations =====

    /**
     * Two 2/2s facing an empty board, so the Easy AI's own pick is the whole team and the
     * fallback ladder is what changes the declaration.
     */
    private void giveAiTwoUnopposedAttackers() {
        gd.currentStep = TurnStep.DECLARE_ATTACKERS;
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

        for (int i = 0; i < 2; i++) {
            Permanent creature = new Permanent(new Card());
            TestCards.mutableCard(creature).setName("Bear " + i);
            TestCards.mutableCard(creature).setType(CardType.CREATURE);
            TestCards.mutableCard(creature).setPower(2);
            TestCards.mutableCard(creature).setToughness(2);
            creature.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(creature);
        }

        when(combatAttackService.getAttackableCreatureIndices(gd, aiPlayer.getId()))
                .thenReturn(List.of(0, 1));
        when(combatAttackService.getMustAttackIndices(eq(gd), eq(aiPlayer.getId()), any()))
                .thenReturn(List.of());
        when(gameQueryService.getEffectivePower(eq(gd), any())).thenReturn(2);
        when(gameQueryService.getEffectiveToughness(eq(gd), any())).thenReturn(2);
    }

    @Test
    @DisplayName("A rejected attacker declaration falls back to attacking with nothing")
    void fallsBackToNoAttackersWhenDeclarationRejected() throws Exception {
        giveAiTwoUnopposedAttackers();

        AtomicInteger attempts = new AtomicInteger();
        when(messageHandler.handleDeclareAttackers(any()))
                .thenAnswer(invocation -> attempts.incrementAndGet() == 1 ? "Okk can't attack" : null);

        createEngine().handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        ArgumentCaptor<DeclareAttackersRequest> captor = ArgumentCaptor.forClass(DeclareAttackersRequest.class);
        verify(messageHandler, times(2)).handleDeclareAttackers(captor.capture());
        assertThat(captor.getAllValues().get(0).attackerIndices()).isNotEmpty();
        assertThat(captor.getAllValues().get(1).attackerIndices()).isEmpty();
    }

    @Test
    @DisplayName("The AI declares what the engine makes of its choice, and of attacking with nothing once that is rejected")
    void declaresTheAttackTheEngineMakesOfItsChoice() throws Exception {
        giveAiTwoUnopposedAttackers();
        UUID opponentId = gd.orderedPlayerIds.get(1);
        UUID planeswalkerId = UUID.randomUUID();
        when(combatAttackService.requirementObeyingDeclaration(gd, Map.of(0, opponentId, 1, opponentId)))
                .thenReturn(Map.of(1, planeswalkerId));
        when(combatAttackService.requirementObeyingDeclaration(gd, Map.of())).thenReturn(Map.of(0, opponentId));
        when(messageHandler.handleDeclareAttackers(any())).thenReturn("Not enough mana to pay attack tax", (String) null);

        createEngine().handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        ArgumentCaptor<DeclareAttackersRequest> captor = ArgumentCaptor.forClass(DeclareAttackersRequest.class);
        verify(messageHandler, times(2)).handleDeclareAttackers(captor.capture());
        assertThat(captor.getAllValues()).containsExactly(
                new DeclareAttackersRequest(List.of(1), Map.of(1, planeswalkerId.toString())),
                new DeclareAttackersRequest(List.of(0), Map.of(0, opponentId.toString())));
    }

    // ===== ExileCardsFromGraveyardCost (e.g. Skaab Ruinator) =====

    // ===== Mass damage spell evaluation =====

    @Test
    @DisplayName("Easy AI does not cast mass damage spell when no creatures are on the battlefield")
    void doesNotCastMassDamageWithNoCreatures() throws Exception {
        Card pyroclasm = new Card();
        pyroclasm.setName("Pyroclasm");
        pyroclasm.setType(CardType.SORCERY);
        pyroclasm.setManaCost("{1}{R}");
        pyroclasm.addSpellEffect(DealDamageEffect.toEachCreature(2));
        gd.playerHands.get(aiPlayer.getId()).add(pyroclasm);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.RED, 1);
        pool.add(ManaColor.COLORLESS, 1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI does not cast mass damage spell when it kills equal numbers of creatures on each side")
    void doesNotCastMassDamageOnEvenTrade() throws Exception {
        Card pyroclasm = new Card();
        pyroclasm.setName("Pyroclasm");
        pyroclasm.setType(CardType.SORCERY);
        pyroclasm.setManaCost("{1}{R}");
        pyroclasm.addSpellEffect(DealDamageEffect.toEachCreature(2));
        gd.playerHands.get(aiPlayer.getId()).add(pyroclasm);

        UUID opponentId = gd.orderedPlayerIds.get(1);

        Card oppCard = new Card();
        oppCard.setName("Opp 2/2");
        oppCard.setType(CardType.CREATURE);
        oppCard.setPower(2);
        oppCard.setToughness(2);
        Permanent oppCreature = new Permanent(oppCard);
        gd.playerBattlefields.get(opponentId).add(oppCreature);

        Card aiCard = new Card();
        aiCard.setName("AI 2/2");
        aiCard.setType(CardType.CREATURE);
        aiCard.setPower(2);
        aiCard.setToughness(2);
        Permanent aiCreature = new Permanent(aiCard);
        gd.playerBattlefields.get(aiPlayer.getId()).add(aiCreature);

        when(gameQueryService.isCreature(gd, oppCreature)).thenReturn(true);
        when(gameQueryService.isCreature(gd, aiCreature)).thenReturn(true);
        when(gameQueryService.getEffectiveToughness(gd, oppCreature)).thenReturn(2);
        when(gameQueryService.getEffectiveToughness(gd, aiCreature)).thenReturn(2);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.RED, 1);
        pool.add(ManaColor.COLORLESS, 1);

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler, never()).beginCast(any(), any());
        verify(messageHandler).handlePassPriority(any());
    }

    @Test
    @DisplayName("Easy AI casts mass damage spell when it kills more opponent creatures than own")
    void castsMassDamageWhenKillsMoreOpponentCreatures() throws Exception {
        Card pyroclasm = new Card();
        pyroclasm.setName("Pyroclasm");
        pyroclasm.setType(CardType.SORCERY);
        pyroclasm.setManaCost("{1}{R}");
        pyroclasm.addSpellEffect(DealDamageEffect.toEachCreature(2));
        gd.playerHands.get(aiPlayer.getId()).add(pyroclasm);

        UUID opponentId = gd.orderedPlayerIds.get(1);

        Card oppCard = new Card();
        oppCard.setName("Opp 2/2");
        oppCard.setType(CardType.CREATURE);
        oppCard.setPower(2);
        oppCard.setToughness(2);
        Permanent oppCreature = new Permanent(oppCard);
        gd.playerBattlefields.get(opponentId).add(oppCreature);

        when(gameQueryService.isCreature(gd, oppCreature)).thenReturn(true);
        when(gameQueryService.getEffectiveToughness(gd, oppCreature)).thenReturn(2);

        ManaPool pool = gd.playerManaPools.get(aiPlayer.getId());
        pool.add(ManaColor.RED, 1);
        pool.add(ManaColor.COLORLESS, 1);

        Mockito.doAnswer(inv -> {
            gd.playerHands.get(aiPlayer.getId()).removeFirst();
            return null;
        }).when(messageHandler).beginCast(any(), any());

        createEngine().handleEvent(AiDecisionKind.GAME_STATE);

        verify(messageHandler).beginCast(any(), any());
    }

    // ===== Entrancing Melody (PermanentManaValueEqualsXPredicate) — harness-based =====

    @Nested
    @DisplayName("X choice under mana-value casting restrictions")
    class ManaValueRestrictedXTests {

        private GameTestHarness testHarness;
        private Player human;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            human = testHarness.getPlayer1();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                    testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());

            testHarness.addToBattlefield(human, new VoidWinnower());
            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
        }

        @Test
        @DisplayName("Easy AI lowers X to the largest value whose mana value Void Winnower allows")
        void lowersXBelowEvenManaValue() {
            testHarness.setGraveyard(aiTestPlayer, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
            SkeletalScrying scrying = new SkeletalScrying();
            testHarness.setHand(aiTestPlayer, List.of(scrying));
            testHarness.addMana(aiTestPlayer, ManaColor.BLACK, 4); // X=3 affordable, but mana value 4 is even

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
                assertThat(testGd.stack).hasSize(1);
                assertThat(testGd.stack.getFirst().getCard()).isSameAs(scrying);
                assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
                assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId())).hasSize(1);
            } finally {
                watcher.uninstall();
            }
        }

        @Test
        @DisplayName("Easy AI does not announce an X that Void Winnower forbids when no smaller X is allowed")
        void skipsSpellWhenEveryAffordableXIsForbidden() {
            testHarness.setGraveyard(aiTestPlayer, List.of(new GrizzlyBears()));
            SkeletalScrying scrying = new SkeletalScrying();
            testHarness.setHand(aiTestPlayer, List.of(scrying));
            testHarness.addMana(aiTestPlayer, ManaColor.BLACK, 2); // only X=1, mana value 2

            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                assertThat(watcher.drainFailures()).isEmpty();
                assertThat(testGd.stack).isEmpty();
                assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(scrying);
                assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId())).hasSize(1);
            } finally {
                watcher.uninstall();
            }
        }
    }

    @Nested
    @DisplayName("Entrancing Melody co-selection of X and target")
    class EntrancingMelodyTests {

        private GameTestHarness testHarness;
        private Player human;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            human = testHarness.getPlayer1();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                    testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());
        }

        private void giveAiPriorityLocal() {
            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
        }

        private void giveAiIslandsLocal(int count) {
            for (int i = 0; i < count; i++) {
                Permanent island = new Permanent(new Island());
                island.setSummoningSick(false);
                testGd.playerBattlefields.get(aiTestPlayer.getId()).add(island);
            }
        }

        @Test
        @DisplayName("Easy AI uses Pyrokinesis's hand-exile alternate cost")
        void usesHandExileAlternateCost() {
            giveAiPriorityLocal();
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            target.setSummoningSick(false);
            Pyrokinesis pyrokinesis = new Pyrokinesis();
            LightningBolt redCard = new LightningBolt();
            testHarness.setHand(aiTestPlayer, List.of(pyrokinesis, redCard));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(pyrokinesis);
            assertThat(testGd.getPlayerExiledCards(aiTestPlayer.getId())).containsExactly(redCard);
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).get(ManaColor.RED)).isZero();
        }

        @Test
        @DisplayName("Easy AI taps a land for the cost increase its hand-exile alternate cost still pays")
        void tapsLandForCostIncreaseOnAlternateCost() {
            giveAiPriorityLocal();
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            target.setSummoningSick(false);
            testHarness.addToBattlefield(human, new ThaliaGuardianOfThraben());
            Permanent mountain = new Permanent(new Mountain());
            mountain.setSummoningSick(false);
            testGd.playerBattlefields.get(aiTestPlayer.getId()).add(mountain);
            Pyrokinesis pyrokinesis = new Pyrokinesis();
            LightningBolt redCard = new LightningBolt();
            testHarness.setHand(aiTestPlayer, List.of(pyrokinesis, redCard));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(pyrokinesis);
            assertThat(testGd.getPlayerExiledCards(aiTestPlayer.getId())).containsExactly(redCard);
            assertThat(mountain.isTapped()).isTrue();
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Easy AI doesn't choose a hand-exile alternate cost its targets' tax leaves unpayable")
        void skipsAlternateCostItsTargetingTaxMakesUnpayable() {
            giveAiPriorityLocal();
            testHarness.addToBattlefield(human, new KopalaWardenOfWaves());
            Pyrokinesis pyrokinesis = new Pyrokinesis();
            testHarness.setHand(aiTestPlayer, List.of(pyrokinesis, new Incinerate()));

            assertThat(easyAi.isSpellCastable(testGd, pyrokinesis, new ManaPool())).isTrue();
            assertThat(easyAi.buildSpellCastingPlan(testGd, 0, null, false)).isNull();

            testHarness.addToBattlefield(aiTestPlayer, new Island());
            testHarness.addToBattlefield(aiTestPlayer, new Island());

            assertThat(easyAi.buildSpellCastingPlan(testGd, 0, null, false).alternativeCostId())
                    .isEqualTo(HandAlternativeCost.PRINTED_ID);
        }

        @Test
        @DisplayName("Easy AI exiles only cards matching an ExileX graveyard cost")
        void exilesOnlyMatchingCardsForExileXCost() {
            giveAiPriorityLocal();

            Card spell = new Card();
            spell.setName("Mixed Graveyard Spell");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{B}");
            spell.addCastingCost(com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost.x(CardType.CREATURE));

            testHarness.setGraveyard(aiTestPlayer, List.of(
                    new HolyDay(), new GrizzlyBears(), new HolyDay()));
            testHarness.setHand(aiTestPlayer, List.of(spell));
            testHarness.addMana(aiTestPlayer, ManaColor.BLACK, 1);

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.getPlayerExiledCards(aiTestPlayer.getId()))
                    .extracting(Card::getName)
                    .containsExactly("Grizzly Bears");
            assertThat(testGd.playerGraveyards.get(aiTestPlayer.getId()))
                    .extracting(Card::getName)
                    .containsExactly("Holy Day", "Holy Day");
        }

        @Test
        @DisplayName("Easy AI casts Entrancing Melody with X matching target's mana value")
        void castsEntrancingMelodyWithCorrectX() {
            giveAiPriorityLocal();
            giveAiIslandsLocal(4); // maxX = 2

            Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
            bears.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(bears);

            testHarness.setHand(aiTestPlayer, List.of(new EntrancingMelody()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Entrancing Melody");
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
        }

        @Test
        @DisplayName("Easy AI casts Dominate with a target within the announced X")
        void castsDominateWithTargetWithinAnnouncedX() {
            giveAiPriorityLocal();
            giveAiIslandsLocal(6); // maxX = 3; the target determines X=2

            Permanent tooExpensive = new Permanent(new HillGiant()); // MV=4
            tooExpensive.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(tooExpensive);

            Permanent target = new Permanent(new GrizzlyBears()); // MV=2
            target.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(target);

            Dominate dominate = new Dominate();
            testHarness.setHand(aiTestPlayer, List.of(dominate));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(dominate);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
            assertThat(testGd.stack.getFirst().getTargetId()).isNotEqualTo(tooExpensive.getId());
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
        }

        @Test
        @DisplayName("Easy AI announces an X greater than the mana value of a target that must have less than X")
        void castsLessThanXSpellWithXAboveTargetManaValue() {
            giveAiPriorityLocal();
            testHarness.addMana(aiTestPlayer, ManaColor.GREEN, 5); // X of at most 4
            testHarness.addToBattlefield(human, new HillGiant()); // MV=4, out of reach
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears()); // MV=2
            MarchOfBurgeoningLife march = new MarchOfBurgeoningLife();
            testHarness.setHand(aiTestPlayer, List.of(march));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(march);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(3);
        }

        @Test
        @DisplayName("Easy AI targets only a permanent within reach when its mana value may be at most X")
        void castsMaxXSpellWithTargetWithinAnnouncedX() {
            giveAiPriorityLocal();
            testHarness.addMana(aiTestPlayer, ManaColor.WHITE, 4); // X of at most 3
            testHarness.addToBattlefield(human, new HillGiant()); // MV=4, out of reach
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears()); // MV=2
            MarchOfOtherworldlyLight march = new MarchOfOtherworldlyLight();
            testHarness.setHand(aiTestPlayer, List.of(march));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(march);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
        }

        @Test
        @DisplayName("Easy AI picks highest affordable target for Entrancing Melody")
        void picksHighestAffordableTarget() {
            giveAiPriorityLocal();
            giveAiIslandsLocal(4); // maxX = 2

            Permanent vanguard = new Permanent(new EliteVanguard()); // MV=1
            vanguard.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(vanguard);

            Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
            bears.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(bears);

            testHarness.setHand(aiTestPlayer, List.of(new EntrancingMelody()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
        }

        @Test
        @DisplayName("Easy AI skips Entrancing Melody when target too expensive")
        void skipsEntrancingMelodyWhenTooExpensive() {
            giveAiPriorityLocal();
            giveAiIslandsLocal(3); // maxX = 1

            Permanent bears = new Permanent(new GrizzlyBears()); // MV=2, unaffordable
            bears.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(bears);

            testHarness.setHand(aiTestPlayer, List.of(new EntrancingMelody()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
        }

        @Test
        @DisplayName("Easy AI caps Open the Way at the number of players")
        void capsOpenTheWayAtTheNumberOfPlayers() {
            giveAiPriorityLocal();
            testHarness.addMana(aiTestPlayer, ManaColor.GREEN, 4);
            OpenTheWay openTheWay = new OpenTheWay();
            testHarness.setHand(aiTestPlayer, List.of(openTheWay));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard()).isSameAs(openTheWay);
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
        }

        @Test
        @DisplayName("Easy AI respects a binding X value cap instead of attempting an illegal cast")
        void respectsBindingXValueCap() {
            FuzzLogWatcher watcher = FuzzLogWatcher.install();
            try {
                giveAiPriorityLocal();
                giveAiIslandsLocal(4); // maxX = 2 on mana alone

                Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
                bears.setSummoningSick(false);
                testGd.playerBattlefields.get(human.getId()).add(bears);

                // Hypothetical "X can't be greater than the number of snow lands you control"
                // (the shape Winter's Chill uses). The AI controls plain Islands, so the cap is 0.
                EntrancingMelody capped = new EntrancingMelody();
                capped.setXValueCap(new PermanentCount(
                        new PermanentHasSupertypePredicate(CardSupertype.SNOW), CountScope.CONTROLLER));
                testHarness.setHand(aiTestPlayer, List.of(capped));

                easyAi.handleEvent(AiDecisionKind.GAME_STATE);

                // The spell is uncastable either way, so an empty stack proves nothing on its own.
                // What the clamp changes is whether the AI ANNOUNCES an illegal X=2 and has
                // SpellCastingService reject it ("X can't be greater than 0"), burning its
                // priority. That rejection surfaces as a "PlayCard failed silently" disagreement.
                assertThat(watcher.drainFailures()).isEmpty();
                assertThat(testGd.stack).isEmpty();
            } finally {
                watcher.uninstall();
            }
        }

        @Test
        @DisplayName("Easy AI still casts when the X value cap is not binding")
        void castsWhenXValueCapNotBinding() {
            giveAiPriorityLocal();
            giveAiIslandsLocal(4); // maxX = 2

            Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
            bears.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(bears);

            // Cap counts lands you control (4) — above the affordable X, so it must not restrict.
            EntrancingMelody capped = new EntrancingMelody();
            capped.setXValueCap(
                    new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER));
            testHarness.setHand(aiTestPlayer, List.of(capped));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
            assertThat(testGd.stack.getFirst().getXValue()).isEqualTo(2);
        }
    }

    @Test
    @DisplayName("Easy AI attacks with at least one creature when forced by opponent effect")
    void attacksWithAtLeastOneWhenForcedByOpponentEffect() throws Exception {
        gd.currentStep = TurnStep.DECLARE_ATTACKERS;
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

        // AI has a 2/2
        Permanent creature = new Permanent(new Card());
        TestCards.mutableCard(creature).setName("Bear");
        TestCards.mutableCard(creature).setType(CardType.CREATURE);
        TestCards.mutableCard(creature).setPower(2);
        TestCards.mutableCard(creature).setToughness(2);
        creature.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(creature);

        // Opponent has a 5/5 blocker — AI would normally choose not to attack
        UUID opponentId = gd.orderedPlayerIds.get(1);
        Permanent blocker = new Permanent(new Card());
        TestCards.mutableCard(blocker).setName("Big Blocker");
        TestCards.mutableCard(blocker).setType(CardType.CREATURE);
        TestCards.mutableCard(blocker).setPower(5);
        TestCards.mutableCard(blocker).setToughness(5);
        blocker.setSummoningSick(false);
        gd.playerBattlefields.get(opponentId).add(blocker);

        when(combatAttackService.getAttackableCreatureIndices(gd, aiPlayer.getId()))
                .thenReturn(List.of(0));
        when(combatAttackService.getMustAttackIndices(eq(gd), eq(aiPlayer.getId()), any()))
                .thenReturn(List.of());
        when(combatAttackService.requirementObeyingDeclaration(gd, Map.of())).thenReturn(Map.of(0, opponentId));
        when(castingCostService.getAttackPaymentPerCreature(
                eq(gd), eq(aiPlayer.getId()), eq(gd.orderedPlayerIds.get(1)), any()))
                .thenReturn(0);
        when(gameQueryService.getEffectivePower(eq(gd), any())).thenReturn(2);
        when(gameQueryService.getEffectiveToughness(eq(gd), any())).thenReturn(2);
        when(blockLegalityService.canBlock(nullable(BlockLegalityContext.class), eq(blocker))).thenReturn(true);
        when(blockLegalityService.canBlockAttacker(any(), eq(blocker), any())).thenReturn(true);
        when(gameQueryService.getEffectivePower(gd, blocker)).thenReturn(5);
        when(gameQueryService.getEffectiveToughness(gd, blocker)).thenReturn(5);

        createEngine().handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        ArgumentCaptor<DeclareAttackersRequest> captor = ArgumentCaptor.forClass(DeclareAttackersRequest.class);
        verify(messageHandler).handleDeclareAttackers(captor.capture());

        // Must declare at least one attacker despite unfavorable board
        assertThat(captor.getValue().attackerIndices()).isNotEmpty();
    }

    @Test
    @DisplayName("Easy AI can declare zero attackers when not forced by opponent effect")
    void canDeclareZeroAttackersWhenNotForced() throws Exception {
        gd.currentStep = TurnStep.DECLARE_ATTACKERS;
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

        // AI has a 2/2 but strong opponent blocker — Easy AI should choose not to attack
        Permanent creature = new Permanent(new Card());
        TestCards.mutableCard(creature).setName("Bear");
        TestCards.mutableCard(creature).setType(CardType.CREATURE);
        TestCards.mutableCard(creature).setPower(2);
        TestCards.mutableCard(creature).setToughness(2);
        creature.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(creature);

        UUID opponentId = gd.orderedPlayerIds.get(1);
        Permanent blocker = new Permanent(new Card());
        TestCards.mutableCard(blocker).setName("Big Blocker");
        TestCards.mutableCard(blocker).setType(CardType.CREATURE);
        TestCards.mutableCard(blocker).setPower(5);
        TestCards.mutableCard(blocker).setToughness(5);
        blocker.setSummoningSick(false);
        gd.playerBattlefields.get(opponentId).add(blocker);

        when(combatAttackService.getAttackableCreatureIndices(gd, aiPlayer.getId()))
                .thenReturn(List.of(0));
        when(combatAttackService.getMustAttackIndices(eq(gd), eq(aiPlayer.getId()), any()))
                .thenReturn(List.of());
        when(gameQueryService.getEffectivePower(eq(gd), any())).thenReturn(2);
        when(gameQueryService.getEffectiveToughness(eq(gd), any())).thenReturn(2);
        when(blockLegalityService.canBlock(nullable(BlockLegalityContext.class), eq(blocker))).thenReturn(true);
        when(blockLegalityService.canBlockAttacker(any(), eq(blocker), any())).thenReturn(true);
        when(gameQueryService.getEffectivePower(gd, blocker)).thenReturn(5);
        when(gameQueryService.getEffectiveToughness(gd, blocker)).thenReturn(5);

        createEngine().handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        ArgumentCaptor<DeclareAttackersRequest> captor = ArgumentCaptor.forClass(DeclareAttackersRequest.class);
        verify(messageHandler).handleDeclareAttackers(captor.capture());

        // Without forced attack, AI should choose zero attackers (unfavorable trade)
        assertThat(captor.getValue().attackerIndices()).isEmpty();
    }

    // ===== tapManaForSpell awaiting input (mana ability triggers color choice) =====

    // ===== Targeting tax handling — harness-based =====

    @Nested
    @DisplayName("Targeting tax (Kopala, Warden of Waves)")
    class TargetingTaxTests {

        private GameTestHarness testHarness;
        private Player human;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            human = testHarness.getPlayer1();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                    testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());
        }

        private void giveAiPriorityLocal() {
            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
        }

        private void giveAiPlainsLocal(int count) {
            for (int i = 0; i < count; i++) {
                Permanent plains = new Permanent(plains());
                plains.setSummoningSick(false);
                testGd.playerBattlefields.get(aiTestPlayer.getId()).add(plains);
            }
        }

        private void giveAiMountainsLocal(int count) {
            for (int i = 0; i < count; i++) {
                Permanent mountain = new Permanent(new com.github.laxika.magicalvibes.cards.m.Mountain());
                mountain.setSummoningSick(false);
                testGd.playerBattlefields.get(aiTestPlayer.getId()).add(mountain);
            }
        }

        @Test
        @DisplayName("Easy AI does not cast Pacifism when targeting tax makes it unaffordable")
        void doesNotCastPacifismWhenTargetingTaxMakesUnaffordable() {
            giveAiPriorityLocal();
            giveAiPlainsLocal(2); // Only 2 mana — Pacifism costs {1}{W} but Kopala adds {2}

            Permanent kopala = new Permanent(new com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves());
            kopala.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(kopala);

            testHarness.setHand(aiTestPlayer, List.of(new com.github.laxika.magicalvibes.cards.p.Pacifism()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            // Should NOT cast — can't afford {1}{W} + {2} tax = 4 mana with only 2 Plains
            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                    .allMatch(permanent -> !permanent.isTapped());
        }

        @Test
        @CardUsed({Pacifism.class, TerrorOfThePeaks.class})
        @DisplayName("Easy AI does not cast at a creature whose targeting life cost it can't pay, and does once it can")
        void castsAtTerrorOfThePeaksOnlyWithTheLifeForIt() {
            giveAiPriorityLocal();
            giveAiPlainsLocal(2);
            testHarness.addToBattlefield(human, new TerrorOfThePeaks());
            Pacifism pacifism = new Pacifism();
            testHarness.setHand(aiTestPlayer, List.of(pacifism));
            testHarness.setLife(aiTestPlayer, 2);

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(pacifism);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId())).noneMatch(Permanent::isTapped);

            testHarness.setLife(aiTestPlayer, 20);
            testHarness.clearPriorityPassed();
            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).anyMatch(entry -> entry.getCard() == pacifism);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(17);
        }

        @Test
        @DisplayName("Easy AI casts Pacifism when it can afford targeting tax")
        void castsPacifismWhenCanAffordTargetingTax() {
            giveAiPriorityLocal();
            giveAiPlainsLocal(4); // 4 mana — enough for {1}{W} + {2} tax

            Permanent kopala = new Permanent(new com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves());
            kopala.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(kopala);

            testHarness.setHand(aiTestPlayer, List.of(new com.github.laxika.magicalvibes.cards.p.Pacifism()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Pacifism");
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                    .allMatch(Permanent::isTapped);
        }

        @Test
        @DisplayName("Easy AI leaves mana untapped when its chosen target adds an unaffordable surcharge")
        void leavesManaUntappedWhenChosenTargetAddsOwnSurcharge() {
            giveAiPriorityLocal();
            giveAiPlainsLocal(3);

            Card relicCard = new Card();
            relicCard.setName("Relic");
            relicCard.setType(CardType.ARTIFACT);
            testHarness.addToBattlefield(human, relicCard);
            testHarness.addToBattlefield(human, new SerraAngel());
            VanishIntoEternity vanish = new VanishIntoEternity();
            testHarness.setHand(aiTestPlayer, List.of(vanish));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(vanish);
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                    .allMatch(permanent -> !permanent.isTapped());
        }

        @Test
        @DisplayName("Easy AI does not cast instant when targeting tax makes it unaffordable")
        void doesNotCastInstantWhenTargetingTaxMakesUnaffordable() {
            // Set up on opponent's turn outside main phase so the instant path is triggered
            testHarness.forceActivePlayer(human);
            testHarness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();

            giveAiMountainsLocal(1); // Only 1 mana — Bolt costs {R} but Kopala adds {2}

            Permanent kopala = new Permanent(new com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves());
            kopala.setSummoningSick(false);
            testGd.playerBattlefields.get(human.getId()).add(kopala);

            testHarness.setHand(aiTestPlayer, List.of(new com.github.laxika.magicalvibes.cards.l.LightningBolt()));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            // Should NOT cast — can't afford {R} + {2} tax = 3 mana with only 1 Mountain
            assertThat(testGd.stack).isEmpty();
        }
    }

    // ===== May-pay mana floating (base AiDecisionEngine behavior) =====

    @Nested
    @DisplayName("May-pay mana floating")
    class MayPayFloatingTests {

        private GameTestHarness testHarness;
        private Player human;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            human = testHarness.getPlayer1();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                    testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());
        }

        /** Human casts a red spell so the AI's Iron Star trigger resolves into the may-pay prompt. */
        private void fireIronStarTrigger() {
            testHarness.forceActivePlayer(human);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testHarness.setHand(human, List.of(new com.github.laxika.magicalvibes.cards.b.BogardanFirefiend()));
            testHarness.addMana(human, ManaColor.RED, 3);
            testHarness.castCreature(human, 0);
            testHarness.passBothPriorities();
            assertThat(testGd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                    .isEqualTo(aiTestPlayer.getId());
        }

        @Test
        @DisplayName("Easy AI taps a land to pay a may-cost instead of accepting into a fizzle")
        void tapsLandToPayMayCost() {
            testHarness.addToBattlefield(aiTestPlayer, new com.github.laxika.magicalvibes.cards.i.IronStar());
            Permanent mountain = new Permanent(new com.github.laxika.magicalvibes.cards.m.Mountain());
            mountain.setSummoningSick(false);
            testGd.playerBattlefields.get(aiTestPlayer.getId()).add(mountain);

            int lifeBefore = testGd.playerLifeTotals.get(aiTestPlayer.getId());
            fireIronStarTrigger();

            easyAi.handleEvent(AiDecisionKind.INTERACTION);

            assertThat(testGd.playerLifeTotals.get(aiTestPlayer.getId())).isEqualTo(lifeBefore + 1);
            assertThat(mountain.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Easy AI isn't asked a may-cost it has no way at all to pay")
        void notAskedAnUnpayableMayCost() {
            testHarness.addToBattlefield(aiTestPlayer, new com.github.laxika.magicalvibes.cards.i.IronStar());

            int lifeBefore = testGd.playerLifeTotals.get(aiTestPlayer.getId());
            testHarness.forceActivePlayer(human);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testHarness.setHand(human, List.of(new com.github.laxika.magicalvibes.cards.b.BogardanFirefiend()));
            testHarness.addMana(human, ManaColor.RED, 3);
            testHarness.castCreature(human, 0);
            testHarness.passBothPriorities();

            assertThat(testGd.playerLifeTotals.get(aiTestPlayer.getId())).isEqualTo(lifeBefore);
            assertThat(testGd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        }

        @Test
        @DisplayName("Easy AI chooses a legal X when a pay-X trigger has a fixed mana component")
        void choosesLegalXForFlameblastDragon() {
            Permanent dragon = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new FlameblastDragon());
            dragon.setSummoningSick(false);
            for (int i = 0; i < 4; i++) {
                Permanent mountain = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new Mountain());
                mountain.setSummoningSick(false);
            }
            Permanent target = testHarness.addToBattlefieldAndReturn(human, new AirElemental());
            target.setSummoningSick(false);
            testHarness.setHand(aiTestPlayer, List.of());

            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testHarness.beginAttackerDeclarationInput();

            int dragonIndex = testGd.playerBattlefields.get(aiTestPlayer.getId()).indexOf(dragon);
            testHarness.getGameService().declareAttackers(testGd, aiTestPlayer, List.of(dragonIndex), null, null);
            testHarness.handlePermanentChosen(aiTestPlayer, target.getId());
            testHarness.passBothPriorities();

            assertThat(testGd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

            easyAi.handleEvent(AiDecisionKind.INTERACTION);

            assertThat(target.getMarkedDamage()).isEqualTo(3);
            assertThat(testGd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).getTotal()).isZero();
        }
    }

    @Nested
    @DisplayName("Cast-only-if conditions (Twice Upon a Time)")
    class CastConditionTests {

        private GameTestHarness testHarness;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-cast-condition-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                    testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                    testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                    testHarness.getTargetLegalityService());

            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
            for (int i = 0; i < 6; i++) {
                testHarness.addToBattlefieldAndReturn(aiTestPlayer, new Island()).setSummoningSick(false);
            }
        }

        @Test
        @CardUsed({TwiceUponATimeUnlikelyMeeting.class, Island.class})
        @DisplayName("Easy AI does not cast Twice Upon a Time without two Doctors even though its Adventure is castable")
        void doesNotCastMainFaceWhoseCastConditionFails() {
            TwiceUponATimeUnlikelyMeeting twice = new TwiceUponATimeUnlikelyMeeting();
            testHarness.setHand(aiTestPlayer, List.of(twice));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(twice);
            assertThat(testGd.playerManaPools.get(aiTestPlayer.getId()).getTotal()).isZero();
            assertThat(testGd.playerBattlefields.get(aiTestPlayer.getId()))
                    .allMatch(permanent -> !permanent.isTapped());
        }

        @Test
        @CardUsed({TwiceUponATimeUnlikelyMeeting.class, TheFourthDoctor.class, TheTenthDoctor.class,
                Island.class})
        @DisplayName("Easy AI casts Twice Upon a Time while it controls two Doctors")
        void castsMainFaceWhenCastConditionHolds() {
            testHarness.addToBattlefield(aiTestPlayer, new TheFourthDoctor());
            testHarness.addToBattlefield(aiTestPlayer, new TheTenthDoctor());
            TwiceUponATimeUnlikelyMeeting twice = new TwiceUponATimeUnlikelyMeeting();
            testHarness.setHand(aiTestPlayer, List.of(twice));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).hasSize(1);
            assertThat(testGd.stack.getFirst().getCard().getName()).isEqualTo("Twice Upon a Time");
        }
    }

    @Nested
    @DisplayName("Defiler of Vigor's pay-life cost reduction")
    class PayLifeCostReductionTests {

        private GameTestHarness testHarness;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-defiler-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                    testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                    testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                    testHarness.getTargetLegalityService());

            testHarness.forceActivePlayer(aiTestPlayer);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
            testHarness.addToBattlefield(aiTestPlayer, new DefilerOfVigor());
        }

        private List<Permanent> giveForests(int count) {
            List<Permanent> forests = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Permanent forest = testHarness.addToBattlefieldAndReturn(aiTestPlayer, new Forest());
                forest.setSummoningSick(false);
                forests.add(forest);
            }
            return forests;
        }

        @Test
        @DisplayName("Easy AI pays 2 life to cast a green creature it can afford only with the reduction")
        void paysLifeWhenOnlyTheReducedCostIsAffordable() {
            List<Permanent> forests = giveForests(1);
            GrizzlyBears bears = new GrizzlyBears();
            testHarness.setHand(aiTestPlayer, List.of(bears));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).anyMatch(entry -> entry.getCard() == bears);
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).doesNotContain(bears);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(18);
            assertThat(forests).allMatch(Permanent::isTapped);
        }

        @Test
        @DisplayName("Easy AI at 2 life pays the full mana cost instead of the life")
        void paysFullManaCostWhenLifeWouldDropToZero() {
            testHarness.setLife(aiTestPlayer, 2);
            List<Permanent> forests = giveForests(2);
            GrizzlyBears bears = new GrizzlyBears();
            testHarness.setHand(aiTestPlayer, List.of(bears));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).anyMatch(entry -> entry.getCard() == bears);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(2);
            assertThat(forests).allMatch(Permanent::isTapped);
        }

        @Test
        @DisplayName("Easy AI at 2 life does not try to cast a green creature only the reduction makes affordable")
        void skipsSpellWhenOnlyTheLifePaymentWouldMakeItAffordable() {
            testHarness.setLife(aiTestPlayer, 2);
            giveForests(1);
            GrizzlyBears bears = new GrizzlyBears();
            testHarness.setHand(aiTestPlayer, List.of(bears));

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerHands.get(aiTestPlayer.getId())).containsExactly(bears);
            assertThat(testGd.getLife(aiTestPlayer.getId())).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Mindslaver-controlled turn")
    class MindslaveredTurnTests {

        private GameTestHarness testHarness;
        private Player human;
        private Player aiTestPlayer;
        private GameData testGd;
        private EasyAiDecisionEngine easyAi;

        @BeforeEach
        void setUpHarness() {
            testHarness = new GameTestHarness();
            human = testHarness.getPlayer1();
            aiTestPlayer = testHarness.getPlayer2();
            testGd = testHarness.getGameData();
            testHarness.skipMulligan();
            testHarness.clearMessages();

            FakeConnection aiConn = new FakeConnection("ai-easy-mindslaver-test");
            testHarness.getSessionManager().registerPlayer(aiConn, aiTestPlayer.getId(), "Bob");
            easyAi = new EasyAiDecisionEngine(testGd.id, aiTestPlayer, testHarness.getGameRegistry(),
                    testHarness.getGameService(), testHarness.getGameQueryService(),
                    testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(), testHarness.getGameActionAvailabilityService(),
                    testHarness.getCastingCostService(), testHarness.getCastingPermissionService(),
                    testHarness.getTargetValidationService(), testHarness.getTargetLegalityService());
        }

        /**
         * Has {@code controller} take control of {@code controlled}'s next turn through a real
         * Mindslaver activation and stops in that turn's precombat main phase, where the controlled
         * player holds priority with an empty stack. The controlled player is then given a land and
         * a castable Grizzly Bears in hand plus two untapped Forests.
         */
        private void mindslaveredMainPhase(Player controller, Player controlled) {
            Set<TurnStep> mainPhaseStops = Set.of(TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN);
            for (Player player : List.of(controller, controlled)) {
                testGd.playerAutoStopSteps.put(player.getId(), ConcurrentHashMap.newKeySet());
                testGd.playerAutoStopSteps.get(player.getId()).addAll(mainPhaseStops);
            }

            testHarness.forceActivePlayer(controller);
            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.addToBattlefield(controller, new Mindslaver());
            testHarness.addMana(controller, ManaColor.COLORLESS, 4);
            testHarness.activateAbility(controller, 0, null, controlled.getId());
            testHarness.passBothPriorities();

            testHarness.forceStep(TurnStep.CLEANUP);
            testHarness.passBothPriorities();
            assertThat(testGd.activePlayerId).isEqualTo(controlled.getId());
            assertThat(testGd.mindControlledPlayerId()).isEqualTo(controlled.getId());
            assertThat(testGd.mindControllerPlayerId()).isEqualTo(controller.getId());

            testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
            testHarness.clearPriorityPassed();
            testGd.status = GameStatus.RUNNING;
            testGd.interaction.clearAwaitingInput();
            testGd.stack.clear();
            testHarness.setHand(controlled, List.of(new Forest(), new GrizzlyBears()));
            for (int i = 0; i < 2; i++) {
                Permanent forest = new Permanent(new Forest());
                forest.setSummoningSick(false);
                testGd.playerBattlefields.get(controlled.getId()).add(forest);
            }
            assertThat(testGd.currentPriorityPlayerId()).isEqualTo(controlled.getId());
        }

        private void assertControlledPlayerMadeNoPlay(Player controlled) {
            assertThat(testGd.playerHands.get(controlled.getId())).extracting(Card::getName)
                    .containsExactlyInAnyOrder("Forest", "Grizzly Bears");
            assertThat(testGd.stack).isEmpty();
            assertThat(testGd.playerBattlefields.get(controlled.getId())).noneMatch(Permanent::isTapped);
        }

        @Test
        @DisplayName("Easy AI whose turn another player controls neither plays, taps mana nor passes for itself")
        void controlledSeatMakesNoDecisionOnItsControlledTurn() {
            mindslaveredMainPhase(human, aiTestPlayer);

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertControlledPlayerMadeNoPlay(aiTestPlayer);
            assertThat(testGd.priorityPassedBy).isEmpty();
            assertThat(testGd.currentPriorityPlayerId()).isEqualTo(aiTestPlayer.getId());
        }

        @Test
        @DisplayName("Easy AI controlling another player's turn passes that player's priority for them")
        void controllerPassesPriorityForControlledPlayer() {
            mindslaveredMainPhase(aiTestPlayer, human);

            easyAi.handleEvent(AiDecisionKind.GAME_STATE);

            assertControlledPlayerMadeNoPlay(human);
            assertThat(testGd.priorityPassedBy).containsExactly(human.getId());
            assertThat(testGd.currentPriorityPlayerId()).isEqualTo(aiTestPlayer.getId());
        }
    }

    /**
     * A Plains whose land type is set here: these mock-wired tests load no oracle data, and a land's mana ability
     * comes from its basic land type (CR 305.6).
     */
    private static Card plains() {
        Card plains = new Plains();
        plains.setType(CardType.LAND);
        plains.setSubtypes(List.of(CardSubtype.PLAINS));
        return plains;
    }

    @Test
    @DisplayName("Easy AI casts Sheer Drop for its mana cost without choosing awaken's land target")
    void castsSheerDropWithoutAwakenLandTarget() {
        GameTestHarness testHarness = new GameTestHarness();
        Player human = testHarness.getPlayer1();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-easy-awaken-test");
        testHarness.getSessionManager().registerPlayer(aiConn, testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine easyAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());

        for (int i = 0; i < 6; i++) {
            testHarness.addToBattlefieldAndReturn(testAiPlayer, new Plains()).setSummoningSick(false);
        }
        Permanent angel = testHarness.addToBattlefieldAndReturn(human, new SerraAngel());
        angel.tap();
        SheerDrop sheerDrop = new SheerDrop();
        testHarness.setHand(testAiPlayer, List.of(sheerDrop));

        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        easyAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(sheerDrop);
        assertThat(testGameData.stack.getFirst().getTargetIds()).containsExactly(angel.getId());
        assertThat(testGameData.stack.getFirst().isAlternateCost()).isFalse();
    }

    @Test
    @DisplayName("Easy AI casts Planar Outburst for its mana cost with no target, not awaken's land target")
    void castsPlanarOutburstWithoutAwakenLandTarget() {
        GameTestHarness testHarness = new GameTestHarness();
        Player human = testHarness.getPlayer1();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-easy-awaken-only-test");
        testHarness.getSessionManager().registerPlayer(aiConn, testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine easyAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());

        for (int i = 0; i < 5; i++) {
            testHarness.addToBattlefieldAndReturn(testAiPlayer, new Plains()).setSummoningSick(false);
        }
        Permanent angel = testHarness.addToBattlefieldAndReturn(human, new SerraAngel());
        Permanent bears = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        PlanarOutburst outburst = new PlanarOutburst();
        testHarness.setHand(testAiPlayer, List.of(outburst));

        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        easyAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        StackEntry entry = testGameData.stack.getFirst();
        assertThat(entry.getCard()).isSameAs(outburst);
        assertThat(entry.getTargetId()).isNull();
        assertThat(entry.getTargetIds()).isEmpty();
        assertThat(entry.isAlternateCost()).isFalse();

        testHarness.passBothPriorities();

        assertThat(testGameData.playerBattlefields.get(human.getId()))
                .doesNotContain(angel, bears);
    }

    @Test
    @DisplayName("Easy AI casts Longstalk Brawl without the gift, choosing both creatures that fight")
    void castsLongstalkBrawlWithBothTargetsWithoutGift() {
        GameTestHarness testHarness = new GameTestHarness();
        Player human = testHarness.getPlayer1();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-easy-gift-fight-test");
        testHarness.getSessionManager().registerPlayer(aiConn, testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine easyAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());

        testHarness.addToBattlefield(testAiPlayer, new Forest());
        Permanent giant = testHarness.addToBattlefieldAndReturn(testAiPlayer, new HillGiant());
        Permanent bears = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        LongstalkBrawl brawl = new LongstalkBrawl();
        testHarness.setHand(testAiPlayer, List.of(brawl));

        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        easyAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(testGameData.stack.getFirst().getCard()).isSameAs(brawl);
        assertThat(testGameData.stack.getFirst().getTargetIds()).containsExactly(giant.getId(), bears.getId());

        testHarness.passBothPriorities();

        assertThat(testGameData.playerBattlefields.get(human.getId())).doesNotContain(bears);
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Easy AI casts Wildfire Howl with no target, not the any-target only a promised gift allows")
    void castsWildfireHowlWithoutGiftOnlyTarget() {
        GameTestHarness testHarness = new GameTestHarness();
        Player human = testHarness.getPlayer1();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-easy-gift-target-test");
        testHarness.getSessionManager().registerPlayer(aiConn, testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine easyAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());

        for (int i = 0; i < 3; i++) {
            testHarness.addToBattlefieldAndReturn(testAiPlayer, new Mountain()).setSummoningSick(false);
        }
        Permanent firstBears = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        Permanent secondBears = testHarness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        WildfireHowl howl = new WildfireHowl();
        testHarness.setHand(testAiPlayer, List.of(howl));

        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();
        int opponentLife = testGameData.getLife(human.getId());

        easyAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).hasSize(1);
        StackEntry entry = testGameData.stack.getFirst();
        assertThat(entry.getCard()).isSameAs(howl);
        assertThat(entry.getTargetId()).isNull();
        assertThat(entry.getTargetIds()).isEmpty();

        testHarness.passBothPriorities();

        assertThat(testGameData.playerBattlefields.get(human.getId())).doesNotContain(firstBears, secondBears);
        assertThat(testGameData.getLife(human.getId())).isEqualTo(opponentLife);
    }

    @Test
    @DisplayName("Easy AI casts Grafted Growth on its own land without its ETB trigger's creature target")
    void castsGraftedGrowthWithOnlyItsEnchantTarget() {
        GameTestHarness testHarness = new GameTestHarness();
        Player human = testHarness.getPlayer1();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-easy-aura-trigger-target-test");
        testHarness.getSessionManager().registerPlayer(aiConn, testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine easyAi = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());

        testHarness.addToBattlefield(human, new Forest());
        testHarness.addToBattlefieldAndReturn(testAiPlayer, new GrizzlyBears()).setSummoningSick(false);
        List<UUID> ownForestIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Permanent forest = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Forest());
            forest.setSummoningSick(false);
            ownForestIds.add(forest.getId());
        }
        GraftedGrowth graftedGrowth = new GraftedGrowth();
        testHarness.setHand(testAiPlayer, List.of(graftedGrowth));
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testGameData.interaction.clearAwaitingInput();
        testGameData.stack.clear();

        easyAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(graftedGrowth);
            assertThat(entry.getTargetId()).isIn(ownForestIds);
            assertThat(entry.getTargetIds()).isNullOrEmpty();
        });
    }

    @Test
    @CardUsed({PorcelainLegionnaire.class, Forest.class})
    @DisplayName("Easy AI begins a Phyrexian mana spell only when it can pay it without its last life")
    void castsPhyrexianManaSpellOnlyWithLifeToSpare() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        testHarness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-phyrexian-test"),
                testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.addToBattlefield(testAiPlayer, new Forest());
        testHarness.addToBattlefield(testAiPlayer, new Forest());
        PorcelainLegionnaire legionnaire = new PorcelainLegionnaire();
        testHarness.setHand(testAiPlayer, List.of(legionnaire));

        for (int life : new int[]{1, 2}) {
            testHarness.setLife(testAiPlayer, life);
            assertThat(ai.isSpellCastable(testGameData, legionnaire,
                    ai.manaManager.buildVirtualManaPool(testGameData, testAiPlayer.getId()))).as("at %d life", life).isFalse();
        }

        testHarness.setLife(testAiPlayer, 3);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).anyMatch(entry -> entry.getCard() == legionnaire);
        assertThat(testGameData.getLife(testAiPlayer.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed({UlalekFusedAtrocity.class, CovetedJewel.class, Forest.class, Swamp.class, Island.class, Mountain.class})
    @DisplayName("Easy AI begins a five-color spell only when three mana of any one color leaves no color short")
    void countsManaOfAnyOneColorAsOneColor() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        testHarness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-one-color-test"),
                testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.addToBattlefield(testAiPlayer, new CovetedJewel());
        for (int i = 0; i < 5; i++) {
            testHarness.addToBattlefield(testAiPlayer, new Forest());
        }
        testHarness.addToBattlefield(testAiPlayer, new Swamp());
        testHarness.addToBattlefield(testAiPlayer, new Swamp());
        UlalekFusedAtrocity ulalek = new UlalekFusedAtrocity();
        testHarness.setHand(testAiPlayer, List.of(ulalek));

        assertThat(ai.isSpellCastable(testGameData, ulalek,
                ai.manaManager.buildVirtualManaPool(testGameData, testAiPlayer.getId()))).isFalse();

        testHarness.addToBattlefield(testAiPlayer, new Island());
        testHarness.addToBattlefield(testAiPlayer, new Mountain());
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).anyMatch(entry -> entry.getCard() == ulalek);
    }

    @Test
    @CardUsed({ConsumeSpirit.class, TalismanOfIndulgence.class, Swamp.class, Forest.class})
    @DisplayName("Easy AI taps a source of several colors for the color a restricted X needs")
    void tapsSourceOfSeveralColorsForRestrictedX() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        testHarness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-restricted-x-test"),
                testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.addToBattlefield(testAiPlayer, new TalismanOfIndulgence());
        testHarness.addToBattlefield(testAiPlayer, new Forest());
        testHarness.addToBattlefield(testAiPlayer, new Swamp());
        testHarness.addToBattlefield(testAiPlayer, new Swamp());
        ConsumeSpirit consumeSpirit = new ConsumeSpirit();
        testHarness.setHand(testAiPlayer, List.of(consumeSpirit));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).anyMatch(entry -> entry.getCard() == consumeSpirit && entry.getXValue() == 2);
        assertThat(testGameData.playerManaPools.get(testAiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({SublimeEpiphany.class, StandardBearer.class, HillGiant.class, Island.class})
    @DisplayName("Easy AI targets an opponent's Flagbearer with the mode it picks for a modal spell")
    void targetsFlagbearerWithModalSpell() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        testHarness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-flagbearer-test"),
                testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.addToBattlefield(testHarness.getPlayer1(), new HillGiant());
        Permanent flagbearer = testHarness.addToBattlefieldAndReturn(testHarness.getPlayer1(), new StandardBearer());
        for (int i = 0; i < 6; i++) {
            testHarness.addToBattlefield(testAiPlayer, new Island());
        }
        SublimeEpiphany epiphany = new SublimeEpiphany();
        testHarness.setHand(testAiPlayer, List.of(epiphany));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(epiphany.getId());
            assertThat(entry.getTargetId()).isEqualTo(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({Terminate.class, StandardBearer.class, HillGiant.class, Swamp.class, Mountain.class})
    @DisplayName("Easy AI aims removal at an opponent's Flagbearer rather than at a greater threat")
    void targetsFlagbearerWithSingleTargetRemoval() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        testHarness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-flagbearer-test"),
                testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.addToBattlefield(testHarness.getPlayer1(), new HillGiant());
        Permanent flagbearer = testHarness.addToBattlefieldAndReturn(testHarness.getPlayer1(), new StandardBearer());
        testHarness.addToBattlefield(testAiPlayer, new Swamp());
        testHarness.addToBattlefield(testAiPlayer, new Mountain());
        Terminate terminate = new Terminate();
        testHarness.setHand(testAiPlayer, List.of(terminate));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(terminate);
            assertThat(entry.getTargetId()).isEqualTo(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({PreyUpon.class, StandardBearer.class, HillGiant.class, AvatarOfMight.class, Forest.class})
    @DisplayName("Easy AI fights an opponent's Flagbearer when its spell has a target on each side")
    void targetsFlagbearerWithMultiTargetSpell() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        testHarness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-multi-target-flagbearer-test"),
                testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.addToBattlefield(testHarness.getPlayer1(), new HillGiant());
        Permanent flagbearer = testHarness.addToBattlefieldAndReturn(testHarness.getPlayer1(), new StandardBearer());
        Permanent fighter = testHarness.addToBattlefieldAndReturn(testAiPlayer, new AvatarOfMight());
        testHarness.addToBattlefield(testAiPlayer, new Forest());
        PreyUpon preyUpon = new PreyUpon();
        testHarness.setHand(testAiPlayer, List.of(preyUpon));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(preyUpon);
            assertThat(entry.getTargetIds()).containsExactly(fighter.getId(), flagbearer.getId());
        });
    }

    @Test
    @CardUsed({LeylineTyrant.class, Forest.class, Mountain.class})
    @DisplayName("Easy AI pays \"any amount of {R}\" with its red mana only, leaving other mana alone")
    void paysAnyAmountOfRedWithRedManaOnly() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        testHarness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-red-payment-test"),
                testAiPlayer.getId(), "Bob");
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testGameData.status = GameStatus.RUNNING;
        testHarness.setHand(testAiPlayer, List.of());
        testHarness.setHand(testHarness.getPlayer1(), List.of());
        Permanent forest = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Forest());
        Permanent firstMountain = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Mountain());
        Permanent secondMountain = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Mountain());
        testHarness.addMana(testAiPlayer, ManaColor.GREEN, 1);
        Permanent tyrant = testHarness.addToBattlefieldAndReturn(testAiPlayer, new LeylineTyrant());
        tyrant.setMarkedDamage(5);
        testHarness.runStateBasedActions();
        testHarness.passBothPriorities();
        assertThat(testGameData.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(testGameData.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
        assertThat(forest.isTapped()).isFalse();
        assertThat(firstMountain.isTapped()).isTrue();
        assertThat(secondMountain.isTapped()).isTrue();
        assertThat(testGameData.playerManaPools.get(testAiPlayer.getId()).get(ManaColor.RED)).isZero();
        assertThat(testGameData.playerManaPools.get(testAiPlayer.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(testGameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @CardUsed({WaxmaneBaku.class, GrizzlyBears.class})
    @DisplayName("Easy AI removes one ki counter for the one creature it targeted with Waxmane Baku")
    void announcesAsManyTargetsAsXForWaxmaneBaku() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.setHand(testAiPlayer, List.of());
        testHarness.setHand(testHarness.getPlayer1(), List.of());
        Permanent baku = testHarness.addToBattlefieldAndReturn(testAiPlayer, new WaxmaneBaku());
        baku.setCounterCount(CounterType.KI, 2);
        Permanent bears = testHarness.addToBattlefieldAndReturn(testHarness.getPlayer1(), new GrizzlyBears());
        testHarness.addMana(testAiPlayer, ManaColor.COLORLESS, 1);
        int bakuIndex = testGameData.playerBattlefields.get(testAiPlayer.getId()).indexOf(baku);
        testHarness.activateAbility(testAiPlayer, bakuIndex, null, bears.getId());
        assertThat(testGameData.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(testGameData.stack).hasSize(1);
        assertThat(baku.getCounterCount(CounterType.KI)).isEqualTo(1);
        testHarness.passBothPriorities();
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @CardUsed({TheColossalDreadmaw.class, ColossalDreadmaw.class, Splinterfright.class, Forest.class})
    @DisplayName("Easy AI casts a creature as itself when it can't pay to cast it as Colossal Dreadmaw")
    void castsCreatureAsItselfWithTheColossalDreadmaw() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.setHand(testHarness.getPlayer1(), List.of());
        testHarness.setHand(testAiPlayer, List.of(new Splinterfright()));
        Permanent source = testHarness.addToBattlefieldAndReturn(testAiPlayer, new TheColossalDreadmaw());
        source.tap();
        for (int i = 0; i < 4; i++) {
            testHarness.addToBattlefield(testAiPlayer, new Forest());
        }

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(testGameData.stack).singleElement()
                .satisfies(spell -> assertThat(spell.getCard().getName()).isEqualTo("Splinterfright"));
        assertThat(testGameData.playerBattlefields.get(testAiPlayer.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof Forest && permanent.isTapped())).hasSize(3);
    }

    @Test
    @CardUsed({DiamondLion.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Easy AI doesn't count on Diamond Lion's mana, which can't be made while casting, for a creature in hand")
    void doesNotCountInstantSpeedManaForSpell() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.PRECOMBAT_MAIN);
        testHarness.clearPriorityPassed();
        testHarness.setHand(testHarness.getPlayer1(), List.of());
        GrizzlyBears bears = new GrizzlyBears();
        testHarness.setHand(testAiPlayer, List.of(bears));
        Permanent lion = testHarness.addToBattlefieldAndReturn(testAiPlayer, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent forest = testHarness.addToBattlefieldAndReturn(testAiPlayer, new Forest());

        assertThat(ai.buildSpellCastingPlan(testGameData, 0, null, false)).isNull();
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(testGameData.stack).isEmpty();
        assertThat(testGameData.playerHands.get(testAiPlayer.getId())).containsExactly(bears);
        assertThat(testGameData.playerBattlefields.get(testAiPlayer.getId())).contains(lion, forest);
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @CardUsed({NilsDisciplineEnforcer.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Easy AI holds back a creature with a counter when it can't pay Nils, Discipline Enforcer's tax")
    void holdsBackCounteredCreatureWhenNilsTaxIsUnaffordable() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        Permanent nils = testHarness.addToBattlefieldAndReturn(testHarness.getPlayer1(), new NilsDisciplineEnforcer());
        nils.tap();
        Permanent attacker = testHarness.addToBattlefieldAndReturn(testAiPlayer, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
        testHarness.clearPriorityPassed();
        testGameData.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(testAiPlayer.getId()));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(testGameData.turnHistory(), attacker.getId())).isFalse();
    }

    @Test
    @CardUsed({NilsDisciplineEnforcer.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Easy AI pays Nils, Discipline Enforcer's tax of one mana for each counter on the attacker")
    void paysNilsTaxForEachCounterOnAttacker() {
        GameTestHarness testHarness = new GameTestHarness();
        Player testAiPlayer = testHarness.getPlayer2();
        GameData testGameData = testHarness.getGameData();
        testHarness.skipMulligan();
        testHarness.clearMessages();
        EasyAiDecisionEngine ai = new EasyAiDecisionEngine(
                testGameData.id, testAiPlayer, testHarness.getGameRegistry(),
                testHarness.getGameService(), testHarness.getGameQueryService(),
                testHarness.getBlockLegalityService(), testHarness.getCombatAttackService(),
                testHarness.getGameActionAvailabilityService(), testHarness.getCastingCostService(),
                testHarness.getCastingPermissionService(), testHarness.getTargetValidationService(),
                testHarness.getTargetLegalityService());
        Permanent nils = testHarness.addToBattlefieldAndReturn(testHarness.getPlayer1(), new NilsDisciplineEnforcer());
        nils.tap();
        Permanent attacker = testHarness.addToBattlefieldAndReturn(testAiPlayer, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        for (int i = 0; i < 3; i++) {
            testHarness.addToBattlefield(testAiPlayer, new Forest());
        }
        testHarness.forceActivePlayer(testAiPlayer);
        testHarness.forceStep(TurnStep.DECLARE_ATTACKERS);
        testHarness.clearPriorityPassed();
        testGameData.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(testAiPlayer.getId()));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(testGameData.turnHistory(), attacker.getId())).isTrue();
        assertThat(testGameData.playerBattlefields.get(testAiPlayer.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof Forest && permanent.isTapped())).hasSize(2);
    }

    @Test
    @CardUsed({SpoilsOfWar.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("Easy AI holds Spoils of War when it can't pay for the X its text defines")
    void holdsSpoilsOfWarWhenDefinedXIsUnaffordable() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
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
    @DisplayName("Easy AI casts Spoils of War for exactly the X its text defines, whatever more it could pay")
    void castsSpoilsOfWarForDefinedX() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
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
    @DisplayName("Easy AI taps its creatures and artifacts once each for a waterbend cost and improvise")
    void waterbendsBesideImprovise() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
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
            var plan = engine.buildSpellCastingPlan(game, 0, null, false);
            assertThat(plan).isNotNull();
            assertThat(engine.executeSpellCast(game, plan, "AI (Easy)")).isTrue();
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
    @DisplayName("Easy AI doesn't begin a waterbend cast payable only by tapping an artifact for improvise too")
    void holdsWaterbendSpellPayableOnlyByTappingArtifactTwice() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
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
            assertThat(engine.buildSpellCastingPlan(game, 0, null, false)).isNull();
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
    @DisplayName("Easy AI waterbends for the greatest X it can pay, counting an animated Forest only once")
    void waterbendsWithoutCountingAnimatedForestTwice() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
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
            var plan = engine.buildSpellCastingPlan(game, 0, null, false);
            assertThat(plan).isNotNull();
            assertThat(engine.executeSpellCast(game, plan, "AI (Easy)")).isTrue();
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
    @CardUsed({SoulBurn.class, Manalith.class, Swamp.class, Plains.class})
    @DisplayName("Easy AI announces no more X than its sources of the colors that may pay X can make")
    void announcesRestrictedXWithinItsColoredSources() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
        harness.setHand(human, List.of());
        for (Card card : List.of(new Swamp(), new Swamp(), new Plains(), new Plains(), new Plains(),
                new Manalith(), new Manalith())) {
            harness.addToBattlefield(caster, card);
        }
        SoulBurn soulBurn = new SoulBurn();
        harness.setHand(caster, List.of(soulBurn));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            var plan = engine.buildSpellCastingPlan(game, 0, human.getId(), false);
            assertThat(plan).isNotNull();
            assertThat(engine.executeSpellCast(game, plan, "AI (Easy)")).isTrue();
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(soulBurn);
            assertThat(entry.getXValue()).isEqualTo(3);
        });
    }

    @Test
    @CardUsed({GuffRewritesHistory.class, Galvanoth.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Easy AI casting a one-target-per-player spell for free targets one permanent of each player")
    void freeCastTargetsOnePermanentOfEachPlayer() {
        GameTestHarness harness = new GameTestHarness();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
        for (Card card : List.of(new GrizzlyBears(), new Galvanoth(), new GrizzlyBears())) {
            harness.addToBattlefield(human, card);
        }
        Permanent ownGalvanoth = harness.addToBattlefieldAndReturn(caster, new Galvanoth());
        GuffRewritesHistory guff = new GuffRewritesHistory();
        harness.setHand(human, List.of());
        harness.setHand(caster, List.of());
        harness.setLibrary(caster, List.of(guff, new Forest(), new Forest()));
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntilWithNoAttackers(caster, TurnStep.UPKEEP);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(caster, true);
        harness.handleCardChosen(caster, 0);
        assertThat(game.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engine.handleEvent(AiDecisionKind.INTERACTION);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(game.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        assertThat(game.stack).filteredOn(entry -> entry.getCard() == guff).singleElement().satisfies(entry -> {
            assertThat(entry.getTargetIds()).hasSize(2).contains(ownGalvanoth.getId());
            assertThat(entry.getTargetIds()).filteredOn(id -> !id.equals(ownGalvanoth.getId())).singleElement()
                    .satisfies(id -> assertThat(harness.getGameQueryService().findPermanentController(game, id))
                            .isEqualTo(human.getId()));
        });
    }

    @Test
    @CardUsed({HullbreakerHorror.class, SolRing.class, TalismanOfConviction.class, Forest.class})
    @DisplayName("Easy AI chooses no mode for Hullbreaker Horror when it could only return its own permanents")
    void declinesHullbreakerHorrorModeThatOnlyHitsItself() {
        GameTestHarness harness = new GameTestHarness();
        Player opponent = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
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
    @DisplayName("Easy AI returns an opponent's permanent with Hullbreaker Horror, not its own")
    void returnsOpponentsPermanentWithHullbreakerHorror() {
        GameTestHarness harness = new GameTestHarness();
        Player opponent = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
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
    @CardUsed({WinterBlast.class, MistmeadowSkulk.class, SuntailHawk.class})
    @DisplayName("Easy AI lowers X when the spell's mana value at a greater X would leave too few legal targets")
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
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());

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
    @CardUsed({Blaze.class, MistmeadowSkulk.class})
    @DisplayName("Easy AI plans an X whose mana value the chosen target has no protection from")
    void lowersXOfSingleTargetSpellForProtectionFromManaValue() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Player opponent = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        GameData game = harness.getGameData();
        Permanent skulk = harness.addToBattlefieldAndReturn(opponent, new MistmeadowSkulk());
        skulk.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(caster, List.of(new Blaze()));
        harness.addMana(caster, ManaColor.RED, 4); // X=3 affordable, but only X=1 can target the Skulk
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                game.id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());

        AiDecisionEngine.SpellCastingPlan plan = engine.buildSpellCastingPlan(game, 0, skulk.getId(), true);

        assertThat(plan).isNotNull();
        assertThat(plan.targetId()).isEqualTo(skulk.getId());
        assertThat(plan.xValue()).isEqualTo(1);
    }

    @Test
    @CardUsed({EnclaveElite.class, Forest.class, GlacialWall.class, Island.class, PhyrexianAltar.class,
            Terminate.class, TreasureKeeper.class})
    @DisplayName("Easy AI casts a free spell unkicked when only a creature it keeps could pay the multikicker")
    void castsAFreeSpellUnkickedWhenItWontPay() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                harness.getGameData().id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
        FreeMultikickerCast.assertKicked(harness, engine, caster, human, 1, 0);
    }

    @Test
    @CardUsed({EnclaveElite.class, Forest.class, GlacialWall.class, Island.class, PhyrexianAltar.class,
            Terminate.class, TreasureKeeper.class})
    @DisplayName("Easy AI kicks a free spell as often as its lands pay for")
    void kicksAFreeSpellAsOftenAsItPays() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        Player human = harness.getPlayer1();
        Player caster = harness.getPlayer2();
        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                harness.getGameData().id, caster, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(),
                harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
        FreeMultikickerCast.assertKicked(harness, engine, caster, human, 4, 2);
    }
}
