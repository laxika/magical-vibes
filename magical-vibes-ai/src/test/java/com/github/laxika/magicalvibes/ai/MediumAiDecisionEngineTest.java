package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.t.TreasureKeeper;
import com.github.laxika.magicalvibes.cards.p.PhyrexianAltar;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.cards.e.EnclaveElite;
import com.github.laxika.magicalvibes.cards.t.TerrorOfThePeaks;
import com.github.laxika.magicalvibes.cards.t.TreasonousOgre;
import com.github.laxika.magicalvibes.cards.b.BondOfAgony;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.m.MistmeadowSkulk;
import com.github.laxika.magicalvibes.cards.w.WinterBlast;
import com.github.laxika.magicalvibes.cards.t.TalismanOfConviction;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.h.HullbreakerHorror;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.g.GladeOfThePumpSpells;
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
import com.github.laxika.magicalvibes.cards.r.RecklessSpite;
import com.github.laxika.magicalvibes.cards.a.AvatarOfMight;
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
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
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
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.k.KazanduValley;
import com.github.laxika.magicalvibes.cards.s.SpikefieldHazard;
import com.github.laxika.magicalvibes.cards.t.TalismanOfIndulgence;
import com.github.laxika.magicalvibes.cards.c.ConsumeSpirit;
import com.github.laxika.magicalvibes.cards.t.TheColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.u.UlalekFusedAtrocity;
import com.github.laxika.magicalvibes.cards.c.CovetedJewel;
import com.github.laxika.magicalvibes.cards.p.PorcelainLegionnaire;
import com.github.laxika.magicalvibes.cards.c.CorrosiveGale;
import com.github.laxika.magicalvibes.cards.u.UmaraWizard;
import com.github.laxika.magicalvibes.cards.o.ObeliskOfEsper;
import com.github.laxika.magicalvibes.cards.f.FenHauler;
import com.github.laxika.magicalvibes.cards.c.CloseEncounter;
import com.github.laxika.magicalvibes.cards.w.WaxmaneBaku;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.condition.ControlledCommanderAsCast;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;

import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.c.CloudsLimitBreak;
import com.github.laxika.magicalvibes.cards.g.GraftedGrowth;
import com.github.laxika.magicalvibes.cards.a.AetherTide;
import com.github.laxika.magicalvibes.cards.a.AjanisResponse;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.a.ArchangelOfTithes;
import com.github.laxika.magicalvibes.cards.a.AlphaAuthority;
import com.github.laxika.magicalvibes.cards.t.TroveOfTemptation;
import com.github.laxika.magicalvibes.cards.t.Tromokratis;
import com.github.laxika.magicalvibes.cards.t.TolarianScholar;
import com.github.laxika.magicalvibes.cards.t.ToralfGodOfFury;
import com.github.laxika.magicalvibes.cards.t.TorgaarFamineIncarnate;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.ArmoredPegasus;
import com.github.laxika.magicalvibes.cards.b.BasalThrull;
import com.github.laxika.magicalvibes.cards.b.BairdStewardOfArgive;
import com.github.laxika.magicalvibes.cards.b.BlindingBeam;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.b.BlazingArchon;
import com.github.laxika.magicalvibes.cards.c.ChampionOfThePath;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.c.CradleClearcutter;
import com.github.laxika.magicalvibes.cards.c.CrypticCommand;
import com.github.laxika.magicalvibes.cards.c.CostlyPlunder;
import com.github.laxika.magicalvibes.cards.c.CurseOfEchoes;
import com.github.laxika.magicalvibes.cards.c.Crawlspace;
import com.github.laxika.magicalvibes.cards.c.CavernsOfDespair;
import com.github.laxika.magicalvibes.cards.d.DampingSphere;
import com.github.laxika.magicalvibes.cards.d.Dominate;
import com.github.laxika.magicalvibes.cards.o.OverlaidTerrain;
import com.github.laxika.magicalvibes.cards.d.DauthiMercenary;
import com.github.laxika.magicalvibes.cards.d.Derelor;
import com.github.laxika.magicalvibes.cards.d.Drought;
import com.github.laxika.magicalvibes.cards.d.DreamHalls;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.e.EkunduCyclops;
import com.github.laxika.magicalvibes.cards.e.EntrancingMelody;
import com.github.laxika.magicalvibes.cards.c.CanopyStalker;
import com.github.laxika.magicalvibes.cards.e.Errantry;
import com.github.laxika.magicalvibes.cards.e.Evangelize;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.FieryJustice;
import com.github.laxika.magicalvibes.cards.f.FloodtideSerpent;
import com.github.laxika.magicalvibes.cards.f.FinaleOfPromise;
import com.github.laxika.magicalvibes.cards.d.DefilerOfVigor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.cards.g.GhostlyPrison;
import com.github.laxika.magicalvibes.cards.g.Galvanoth;
import com.github.laxika.magicalvibes.cards.g.GuffRewritesHistory;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.Hipparion;
import com.github.laxika.magicalvibes.cards.h.HollowWarrior;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.h.HootingMandrills;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.m.MerfolkOfThePearlTrident;
import com.github.laxika.magicalvibes.cards.m.Mindslaver;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.IslandSanctuary;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.j.JwariDisruption;
import com.github.laxika.magicalvibes.cards.k.KjeldoranRoyalGuard;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.l.Lure;
import com.github.laxika.magicalvibes.cards.k.KuldothaRebirth;
import com.github.laxika.magicalvibes.cards.s.SilentArbiter;
import com.github.laxika.magicalvibes.cards.s.Slagstorm;
import com.github.laxika.magicalvibes.cards.s.SteelSabotage;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TorrentOfSouls;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.k.KolaghansCommand;
import com.github.laxika.magicalvibes.cards.m.MishrasCommand;
import com.github.laxika.magicalvibes.cards.c.CharixTheRagingIsle;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.a.AlphaMyr;
import com.github.laxika.magicalvibes.cards.s.StormtideLeviathan;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PlanarOutburst;
import com.github.laxika.magicalvibes.cards.w.WildfireHowl;
import com.github.laxika.magicalvibes.cards.s.SoaringStoneglider;
import com.github.laxika.magicalvibes.cards.p.Pyrokinesis;
import com.github.laxika.magicalvibes.cards.p.PyrrhicStrike;
import com.github.laxika.magicalvibes.cards.r.ReignOfChaos;
import com.github.laxika.magicalvibes.cards.r.Ramroller;
import com.github.laxika.magicalvibes.cards.r.RatsFeast;
import com.github.laxika.magicalvibes.cards.r.RiskFactor;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.SheerDrop;
import com.github.laxika.magicalvibes.cards.s.SelectiveSnare;
import com.github.laxika.magicalvibes.cards.o.OrcishConscripts;
import com.github.laxika.magicalvibes.cards.o.Okk;
import com.github.laxika.magicalvibes.cards.o.Opportunity;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.m.MindSpring;
import com.github.laxika.magicalvibes.cards.v.VoidWinnower;
import com.github.laxika.magicalvibes.cards.s.SaidDone;
import com.github.laxika.magicalvibes.cards.u.Unbury;
import com.github.laxika.magicalvibes.cards.u.UrgentNecropsy;
import com.github.laxika.magicalvibes.cards.v.VanishIntoEternity;
import com.github.laxika.magicalvibes.cards.v.Victimize;
import com.github.laxika.magicalvibes.cards.w.WearTear;

import com.github.laxika.magicalvibes.cards.v.Vivisection;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastGrants;
import com.github.laxika.magicalvibes.service.battlefield.TriggerCounts;
import com.github.laxika.magicalvibes.service.battlefield.ProtectionRules;
import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.DamageModifiers;
import com.github.laxika.magicalvibes.service.combat.CombatTaxes;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("scryfall")
class MediumAiDecisionEngineTest {

    private GameTestHarness harness;
    private Player human;
    private Player aiPlayer;
    private GameData gd;
    private MediumAiDecisionEngine ai;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        human = harness.getPlayer1();
        aiPlayer = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-medium-test");
        harness.getSessionManager().registerPlayer(aiConn, aiPlayer.getId(), "Bob");
        ai = new MediumAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
    }

    private void giveAiPriority() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
    }

    private void giveAiPlains(int count) {
        for (int i = 0; i < count; i++) {
            Permanent plains = new Permanent(plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(plains);
        }
    }

    private void giveAiIslands(int count) {
        for (int i = 0; i < count; i++) {
            Permanent island = new Permanent(new Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(island);
        }
    }

    private void giveAiMountains(int count) {
        for (int i = 0; i < count; i++) {
            Permanent mountain = new Permanent(new Mountain());
            mountain.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(mountain);
        }
    }

    /**
     * An Adventure card whose main face ({3}{U}: draw two) may be cast only while its caster controls
     * a creature, and whose Adventure face ({U}: draw a card) has no such condition — the engine's
     * playability query accepts it through the Adventure face even when the main face is barred.
     */
    private static Card creatureGatedAdventureCard() {
        Card adventure = new Card();
        adventure.setName("Small Insight");
        adventure.setType(CardType.SORCERY);
        adventure.setManaCost("{U}");
        adventure.addSpellEffect(new DrawCardEffect(1));

        Card card = new Card();
        card.setName("Gated Insight");
        card.setType(CardType.SORCERY);
        card.setManaCost("{3}{U}");
        card.setBackFaceCard(adventure);
        card.addCastingOption(new AdventureCast("{U}"));
        card.setCastCondition(Conditions.controlsAtLeast(1, new PermanentIsCreaturePredicate()));
        card.addSpellEffect(new DrawCardEffect(2));
        return card;
    }

    @Test
    @CardUsed(Island.class)
    @DisplayName("Medium AI does not cast a main face whose cast condition fails even though its Adventure is castable")
    void doesNotCastMainFaceWhoseCastConditionFails() {
        giveAiPriority();
        giveAiIslands(4);
        Card gated = creatureGatedAdventureCard();
        harness.setHand(aiPlayer, List.of(gated));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(gated);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({GrizzlyBears.class, Island.class})
    @DisplayName("Medium AI casts a main face once its cast condition holds")
    void castsMainFaceWhenCastConditionHolds() {
        giveAiPriority();
        giveAiIslands(4);
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        Card gated = creatureGatedAdventureCard();
        harness.setHand(aiPlayer, List.of(gated));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(gated);
    }

    @Test
    @CardUsed({OverlaidTerrain.class, DampingSphere.class, Forest.class, Plains.class, ArmoredPegasus.class})
    @DisplayName("Medium AI plans a land's granted two-mana ability as the single {C} Damping Sphere makes it")
    void plansGrantedTwoManaLandAbilityUnderDampingSphere() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new OverlaidTerrain());
        harness.addToBattlefield(human, new DampingSphere());
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
        Permanent plains = harness.addToBattlefieldAndReturn(aiPlayer, new Plains());
        forest.setSummoningSick(false);
        plains.setSummoningSick(false);
        Card spell = new ArmoredPegasus();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(forest.isTapped()).isTrue();
        assertThat(plains.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Medium AI preserves an untapped spell target while paying mana")
    void preservesUntappedSpellTargetWhilePayingMana() {
        Permanent clearcutter = harness.addToBattlefieldAndReturn(aiPlayer, new CradleClearcutter());
        clearcutter.setSummoningSick(false);
        List<Permanent> plains = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            plains.add(harness.addToBattlefieldAndReturn(aiPlayer, new Plains()));
        }
        Card spell = new Card();
        spell.setName("Targeted Inspiration");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{3}{W}");
        spell.target(new ControlledPermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsTappedPredicate()))),
                "Target must be an untapped creature you control"))
                .addSpellEffect(BoostEffect.target(1, 1))
                .addSpellEffect(new DrawCardEffect(2));
        harness.setHand(aiPlayer, List.of(spell));

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(clearcutter.getId());
        assertThat(clearcutter.isTapped()).isFalse();
        assertThat(plains).allMatch(Permanent::isTapped);
    }

    /**
     * An ordinary {X} modal sorcery ("Choose one — X damage to any target; or draw a card"): its play
     * request carries the chosen mode where X would go and announces its X beside it (CR 601.2b).
     */
    private Card xDamageModalSpell() {
        Card card = new Card();
        card.setName("X damage or draw");
        card.setType(CardType.SORCERY);
        card.setManaCost("{X}{R}");
        card.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Deal X damage to any target",
                        DealDamageEffect.toAnyTarget(new XValue())),
                new ChooseOneEffect.ChooseOneOption("Draw a card", new DrawCardEffect(1))
        )));
        return card;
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

    private void giveAiSwamps(int count) {
        for (int i = 0; i < count; i++) {
            Permanent swamp = new Permanent(new Swamp());
            swamp.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(swamp);
        }
    }

    private Card chooseTwoWithExplicitOptionFilters() {
        Card card = new Card();
        card.setName("Choose Two with Explicit Option Filters");
        card.setType(CardType.INSTANT);
        card.setManaCost("{3}{U}{R}");
        card.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Draw with a permanent target", new DrawCardEffect(1),
                        TargetFilters.creatureYouControl()),
                new ChooseOneEffect.ChooseOneOption(
                        "Draw with a player target", new DrawCardEffect(1),
                        new PlayerPredicateTargetFilter(
                                new PlayerRelationPredicate(PlayerRelation.ANY),
                                "Target must be a player"))), 2));
        return card;
    }

    private Card creatureWithCreatureTypeAdditionalCost() {
        Card card = new Card();
        card.setName("Creature with creature type additional cost");
        card.setType(CardType.CREATURE);
        card.setManaCost("{2}{G}");
        card.setPower(2);
        card.setToughness(2);
        card.addCastingCost(new ChooseCreatureTypeCost());
        return card;
    }

    @Test
    @DisplayName("Medium AI starts Evangelize by choosing the opponent")
    void startsEvangelizeWithOpponentChoice() {
        giveAiPriority();
        giveAiPlains(5);
        harness.addToBattlefield(human, new GrizzlyBears());
        Evangelize evangelize = new Evangelize();
        harness.setHand(aiPlayer, List.of(evangelize));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(aiPlayer.getId());
        assertThat(choice.validIds()).containsExactly(human.getId());
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(evangelize);
    }

    @Test
    @DisplayName("Medium AI chooses a creature type for Selective Snare")
    void castsSelectiveSnareWithCreatureTypeChoice() {
        giveAiPriority();
        giveAiIslands(3);
        Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        SelectiveSnare snare = new SelectiveSnare();
        harness.setHand(aiPlayer, List.of(snare));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(snare);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getChosenSubtype()).isEqualTo(CardSubtype.BEAR);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Medium AI targets only creatures of one type with Selective Snare, lowering X to fit")
    void castsSelectiveSnareAtCreaturesOfOneType() {
        giveAiPriority();
        giveAiIslands(4);
        Permanent angel = harness.addToBattlefieldAndReturn(human, new SerraAngel());
        Permanent firstBear = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        Permanent secondBear = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        SelectiveSnare snare = new SelectiveSnare();
        harness.setHand(aiPlayer, List.of(snare));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(snare);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactlyInAnyOrder(firstBear.getId(), secondBear.getId());
        assertThat(gd.stack.getFirst().getChosenSubtype()).isEqualTo(CardSubtype.BEAR);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(human.getId())).containsExactly(angel);
    }

    @Test
    @DisplayName("Medium AI supplies a creature type for an additional cast cost")
    void castsCreatureWithCreatureTypeAdditionalCost() {
        giveAiPriority();
        for (int i = 0; i < 3; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
            forest.setSummoningSick(false);
        }
        harness.addToBattlefield(human, new EliteVanguard());
        Card creature = creatureWithCreatureTypeAdditionalCost();
        harness.setHand(aiPlayer, List.of(creature));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(creature);
        assertThat(gd.stack.getFirst().getBeholdChosenSubtype()).isEqualTo(CardSubtype.HUMAN);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .anyMatch(permanent -> permanent.getCard() == creature);
    }

    @Test
    @DisplayName("Medium AI announces Risk Factor's opponent target")
    void castsRiskFactorAtOpponent() {
        giveAiPriority();
        giveAiMountains(3);
        RiskFactor riskFactor = new RiskFactor();
        harness.setHand(aiPlayer, List.of(riskFactor));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(riskFactor);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(human.getId());
    }

    private Card multiTargetRemovalWithPerTargetLifeCost() {
        Card card = new Card();
        card.setName("Multi-target removal with a life cost");
        card.setType(CardType.SORCERY);
        card.setManaCost("{2}{B}{R}");
        card.setAdditionalLifeCostPerTarget(3);
        for (int targetGroup = 0; targetGroup < 3; targetGroup++) {
            PermanentPredicateTargetFilter creatureTarget = new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Target must be a creature");
            card.target(creatureTarget, 0, 1)
                    .addSpellEffect(DestroyTargetPermanentEffect.forTargetGroup(targetGroup));
        }
        return card;
    }

    private Card repeatableArtifactRemoval() {
        Card card = new Card();
        card.setName("Repeatable artifact removal");
        card.setType(CardType.SORCERY);
        card.setManaCost("{X}{R}");
        card.addCastingCost(new RepeatableAdditionalManaCost(List.of("{1}{R}", "{1}{G}")));
        card.targetX(new PermanentPredicateTargetFilter(
                new PermanentIsArtifactPredicate(), "Targets must be artifacts"), 100)
                .addSpellEffect(new DestroyTargetPermanentEffect());
        return card;
    }

    @Test
    @DisplayName("Medium AI limits multi-target life costs to its available life")
    void limitsPerTargetLifeCostTargets() {
        giveAiPriority();
        giveAiSwamps(2);
        giveAiMountains(2);
        harness.setLife(aiPlayer, 7);
        harness.addToBattlefield(human, new SerraAngel());
        harness.addToBattlefield(human, new GrizzlyBears());
        harness.addToBattlefield(human, new LlanowarElves());
        Card spell = multiTargetRemovalWithPerTargetLifeCost();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.stack.getFirst().getTargetIds()).hasSize(2);
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Medium AI pays a battlefield-imposed sacrifice tax when casting a black spell")
    void castsBlackSpellWithDroughtTax() {
        harness.addToBattlefield(human, new Drought());
        Permanent swamp = harness.addToBattlefieldAndReturn(aiPlayer, new Swamp());
        DauthiMercenary mercenary = new DauthiMercenary();
        harness.setHand(aiPlayer, List.of(mercenary));
        harness.addMana(aiPlayer, ManaColor.BLACK, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        giveAiPriority();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(mercenary);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).doesNotContain(swamp);
    }

    @Test
    @DisplayName("Medium AI supplies Torgaar's sacrifice-based cost reduction")
    void castsTorgaarWithSacrificeCostReduction() {
        Permanent fodder = harness.addToBattlefieldAndReturn(aiPlayer, new TolarianScholar());
        TorgaarFamineIncarnate torgaar = new TorgaarFamineIncarnate();
        harness.setHand(aiPlayer, List.of(torgaar));
        harness.addMana(aiPlayer, ManaColor.BLACK, 2);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 4);
        giveAiPriority();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(torgaar);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).doesNotContain(fodder);
    }

    @Test
    @DisplayName("Medium AI does not spend a Costly Plunder sacrifice target for mana")
    void doesNotSpendCostlyPlunderSacrificeTargetForMana() {
        Permanent basalThrull = harness.addToBattlefieldAndReturn(aiPlayer, new BasalThrull());
        basalThrull.setSummoningSick(false);
        Permanent swamp = harness.addToBattlefieldAndReturn(aiPlayer, new Swamp());
        swamp.setSummoningSick(false);
        CostlyPlunder costlyPlunder = new CostlyPlunder();
        harness.setHand(aiPlayer, List.of(costlyPlunder));
        giveAiPriority();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(costlyPlunder);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .containsExactly(basalThrull, swamp);
        assertThat(basalThrull.isTapped()).isFalse();
        assertThat(swamp.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Medium AI announces one target when paying no repeatable additional cost")
    void castsRepeatableTargetSpellWithItsBaseTargetCount() {
        giveAiPriority();
        harness.addMana(aiPlayer, ManaColor.RED, 3);
        Permanent artifact = harness.addToBattlefieldAndReturn(human, new Ornithopter());
        Card spell = repeatableArtifactRemoval();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(artifact.getId());
        assertThat(gd.stack.getFirst().getRepeatedAdditionalCosts()).isEmpty();
    }

    @Test
    @DisplayName("Medium AI uses Delve cards to reduce a spell's generic mana cost")
    void castsDelveSpellWithGraveyardReduction() {
        giveAiPriority();
        for (int i = 0; i < 4; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(forest);
        }

        HootingMandrills mandrills = new HootingMandrills();
        harness.setHand(aiPlayer, List.of(mandrills));
        harness.setGraveyard(aiPlayer, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(mandrills);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).hasSize(3);
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Medium AI does not submit a Dream Halls-only alternate cast as a mana cast")
    void skipsDreamHallsOnlyAlternateCast() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new DreamHalls());
        giveAiIslands(3);
        CurseOfEchoes curseOfEchoes = new CurseOfEchoes();
        AirElemental airElemental = new AirElemental();
        harness.setHand(aiPlayer, List.of(curseOfEchoes, airElemental));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId()))
                .containsExactly(curseOfEchoes, airElemental);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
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
    @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
    @DisplayName("Medium AI does not begin an improvise spell only an artifact tapped both for mana and for improvise could pay for")
    void skipsImproviseThatCountsAnArtifactTwice() {
        giveAiPriority();
        giveAiSwamps(5);
        Permanent obelisk = harness.addToBattlefieldAndReturn(aiPlayer, new ObeliskOfEsper());
        FenHauler hauler = new FenHauler();
        harness.setHand(aiPlayer, List.of(hauler));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(hauler);
        assertThat(obelisk.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({HypnoticSpecter.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
            RakdosSignet.class, Swamp.class})
    @DisplayName("Medium AI does not begin an improvise spell whose colored mana would take a Signet's price twice")
    void skipsImproviseThatSpendsASignetsPriceTwice() {
        giveAiPriority();
        giveAiSwamps(1);
        harness.addToBattlefield(aiPlayer, new GruulSignet());
        harness.addToBattlefield(aiPlayer, new MageTowerReferee());
        harness.addToBattlefield(aiPlayer, new RakdosSignet());
        harness.addToBattlefield(aiPlayer, new InspiringStatuary());
        HypnoticSpecter specter = new HypnoticSpecter();
        harness.setHand(aiPlayer, List.of(specter));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(specter);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({HypnoticSpecter.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
            Swamp.class})
    @DisplayName("Medium AI casts an improvise spell with more artifacts than it has generic mana, tapping only one of them")
    void castsImproviseWithMoreArtifactsThanGenericMana() {
        giveAiPriority();
        giveAiSwamps(2);
        harness.addToBattlefield(aiPlayer, new GruulSignet());
        harness.addToBattlefield(aiPlayer, new MageTowerReferee());
        harness.addToBattlefield(aiPlayer, new InspiringStatuary());
        HypnoticSpecter specter = new HypnoticSpecter();
        harness.setHand(aiPlayer, List.of(specter));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(specter));
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).filteredOn(Permanent::isTapped).hasSize(3);
    }

    @Test
    @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
    @DisplayName("Medium AI casts an improvise spell its lands and one mana artifact can pay for")
    void castsImproviseWithAnArtifactThatMakesMana() {
        giveAiPriority();
        giveAiSwamps(6);
        harness.addToBattlefield(aiPlayer, new ObeliskOfEsper());
        FenHauler hauler = new FenHauler();
        harness.setHand(aiPlayer, List.of(hauler));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(hauler));
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({UmaraWizard.class, Island.class})
    @DisplayName("Medium AI does not begin a creature // land card it can only play as a land")
    void skipsCreatureOnlyItsLandFaceCouldBePlayedOf() {
        giveAiPriority();
        giveAiIslands(1);
        UmaraWizard wizard = new UmaraWizard();
        harness.setHand(aiPlayer, List.of(wizard));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(wizard);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .hasSize(1).allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({Island.class})
    @DisplayName("Medium AI plays a land from its hand")
    void playsALandFromHand() {
        giveAiPriority();
        harness.setHand(aiPlayer, List.of(new Island()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        harness.assertOnBattlefield(aiPlayer, "Island");
        assertThat(gd.landsPlayedThisTurn(aiPlayer.getId())).isEqualTo(1);
        assertThat(gd.playerHands.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    @CardUsed({GladeOfThePumpSpells.class, Forest.class})
    @DisplayName("Medium AI taps its lands to play a land that has a mana cost")
    void paysForALandWithAManaCost() {
        giveAiPriority();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        harness.setHand(aiPlayer, List.of(new GladeOfThePumpSpells()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        harness.assertOnBattlefield(aiPlayer, "Glade of the Pump Spells");
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).filteredOn(Permanent::isTapped).hasSize(3);
    }

    @Test
    @CardUsed({UmaraWizard.class, CrucibleOfWorlds.class})
    @DisplayName("Medium AI plays the land side of a creature // land card from its graveyard")
    void playsTheLandSideFromTheGraveyard() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new CrucibleOfWorlds());
        harness.setHand(aiPlayer, List.of());
        harness.setGraveyard(aiPlayer, List.of(new UmaraWizard()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        harness.assertOnBattlefield(aiPlayer, "Umara Skyfalls");
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    @CardUsed({UmaraWizard.class, Island.class})
    @DisplayName("Medium AI casts the creature of a creature // land card when its lands can pay for it")
    void castsCreatureFaceItCanPayFor() {
        giveAiPriority();
        giveAiIslands(5);
        UmaraWizard wizard = new UmaraWizard();
        harness.setHand(aiPlayer, List.of(wizard));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(wizard);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({Mulldrifter.class, Island.class})
    @DisplayName("Medium AI does not begin a Mulldrifter its lands can pay only the evoke cost of")
    void skipsEvokeOnlyCast() {
        giveAiPriority();
        giveAiIslands(3);
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(aiPlayer, List.of(mulldrifter));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(mulldrifter);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .hasSize(3).allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({Mulldrifter.class, Island.class})
    @DisplayName("Medium AI casts Mulldrifter for its mana cost when its lands can pay it")
    void castsEvokeCreatureForItsManaCost() {
        giveAiPriority();
        giveAiIslands(5);
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(aiPlayer, List.of(mulldrifter));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(mulldrifter);
        assertThat(gd.stack.getFirst().isAlternateCost()).isFalse();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Medium AI uses Pyrokinesis's hand-exile alternate cost")
    void usesHandExileAlternateCost() {
        giveAiPriority();
        Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        target.setSummoningSick(false);
        Pyrokinesis pyrokinesis = new Pyrokinesis();
        LightningBolt redCard = new LightningBolt();
        harness.setHand(aiPlayer, List.of(pyrokinesis, redCard));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(pyrokinesis);
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).containsExactly(redCard);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Medium AI casts Pacifism on opponent's biggest threat")
    void castsRemovalOnBiggestThreat() {
        giveAiPriority();
        giveAiPlains(2);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        harness.setHand(aiPlayer, List.of(new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Pacifism");
        // Should target the Air Elemental (biggest threat)
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(airElemental.getId());
    }

    @Test
    @DisplayName("Medium AI collects evidence for Urgent Necropsy's targets")
    void castsUrgentNecropsyWithTargetEvidence() {
        harness.forceActivePlayer(human);
        // Destroying each target is removal, which the Medium AI casts in the opponent's combat.
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(human.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        harness.addMana(aiPlayer, ManaColor.BLACK, 1);
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 2);
        Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        GrizzlyBears evidence = new GrizzlyBears();
        harness.setGraveyard(aiPlayer, List.of(evidence));
        UrgentNecropsy necropsy = new UrgentNecropsy();
        // Ensure this integration test reaches the shared cast path without changing production scoring.
        necropsy.addSpellEffect(new DrawCardEffect(2));
        harness.setHand(aiPlayer, List.of(necropsy));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(necropsy);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(target.getId());
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).containsExactly(evidence);
    }

    @Test
    @DisplayName("Medium AI supplies a matching permanent for a behold additional cost")
    void castsBeholdSpellWithMatchingPermanent() {
        giveAiPriority();
        giveAiMountains(4);
        Permanent elemental = harness.addToBattlefieldAndReturn(aiPlayer, new AirElemental());
        elemental.setSummoningSick(false);
        ChampionOfThePath champion = new ChampionOfThePath();
        harness.setHand(aiPlayer, List.of(champion));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(champion);
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId()))
                .extracting(Card::getId)
                .contains(elemental.getCard().getId());
    }

    @Test
    @DisplayName("Medium AI does not cast Ajani's Response at an unaffordable untapped target")
    void doesNotCastTargetReducedSpellAtUnaffordableTarget() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());
        giveAiPlains(1);
        giveAiIslands(2);

        Permanent ownTappedCreature = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        ownTappedCreature.setSummoningSick(false);
        ownTappedCreature.tap();
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        opponentCreature.setSummoningSick(false);
        harness.setHand(aiPlayer, List.of(new AjanisResponse()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                .allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @DisplayName("Medium AI supplies untapped creatures for convoke")
    void castsConvokeSpellWithUntappedCreatures() {
        giveAiPriority();
        giveAiIslands(2);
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

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(convokeSpell);
        assertThat(firstCreature.isTapped()).isTrue();
        assertThat(secondCreature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Medium AI convokes only the creatures the cost still needs after floating mana")
    void convokesOnlyCreaturesTheCostStillNeeds() {
        giveAiPriority();
        giveAiRealPlains(2);
        List<Permanent> whiteCreatures = List.of(
                harness.addToBattlefieldAndReturn(aiPlayer, new EliteVanguard()),
                harness.addToBattlefieldAndReturn(aiPlayer, new EliteVanguard()),
                harness.addToBattlefieldAndReturn(aiPlayer, new EliteVanguard()));
        List<Permanent> blueCreatures = List.of(
                harness.addToBattlefieldAndReturn(aiPlayer, new MerfolkOfThePearlTrident()),
                harness.addToBattlefieldAndReturn(aiPlayer, new MerfolkOfThePearlTrident()));
        whiteCreatures.forEach(creature -> creature.setSummoningSick(false));
        blueCreatures.forEach(creature -> creature.setSummoningSick(false));

        Card convokeSpell = new Card();
        convokeSpell.setName("Convoke Test Creature");
        convokeSpell.setType(CardType.CREATURE);
        convokeSpell.setManaCost("{2}{U}{U}");
        convokeSpell.setPower(3);
        convokeSpell.setToughness(4);
        convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
        harness.setHand(aiPlayer, List.of(convokeSpell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(convokeSpell);
        assertThat(blueCreatures).allMatch(Permanent::isTapped);
        assertThat(whiteCreatures).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Medium AI does not attack into clearly losing trade")
    void doesNotAttackIntoLosingTrade() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();

        // AI has a 2/2
        Permanent aiBears = new Permanent(new GrizzlyBears());
        aiBears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(aiBears);

        // Opponent has a 4/4
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // AI should not have attacked — bears would die without killing AE
        // The attack step resolves, check that bears is still alive and untapped
        assertThat(aiBears.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("Medium AI does not submit a creature barred by Island Sanctuary")
    void doesNotSubmitCreatureBarredByIslandSanctuary() {
        harness.addToBattlefield(human, new IslandSanctuary());
        gd.turnNumber = 2;
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(human, true);

        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        attacker.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gd));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(attacker.isAttacking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI sends a required attacker to an available planeswalker")
    void sendsRequiredAttackerToAvailablePlaneswalker() {
        harness.addToBattlefield(human, new IslandSanctuary());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(human, new JaceBeleren());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);
        Permanent blocker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.turnNumber = 2;
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(human, true);

        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new Ramroller());
        attacker.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gd));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(attacker.isAttacking()).isTrue();
        assertThat(attacker.getAttackTarget()).isEqualTo(planeswalker.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({GideonJura.class, GrizzlyBears.class})
    @DisplayName("Medium AI attacks Gideon Jura with a creature his +2 requires to attack him")
    void attacksGideonJuraWhenTauntedByHisPlusTwo() {
        Permanent gideon = harness.addToBattlefieldAndReturn(human, new GideonJura());
        gideon.setCounterCount(CounterType.LOYALTY, 6);
        Permanent bear = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bear.setSummoningSick(false);
        FloatingCombatRules.taunt(gd, human.getId(), aiPlayer.getId(), gideon.getId());

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gd));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bear.getId())).isTrue();
        assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(gd.getLife(human.getId())).isEqualTo(20);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI respects a controller-scoped attacker limit")
    void respectsControllerScopedAttackerLimit() {
        gd.playerLifeTotals.put(human.getId(), 20);
        Permanent limit = harness.addToBattlefieldAndReturn(human, new Crawlspace());
        limit.setSummoningSick(false);
        Permanent first = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        first.setSummoningSick(false);
        Permanent second = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        second.setSummoningSick(false);
        Permanent third = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        third.setSummoningSick(false);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(0, 1, 2), null));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.getLife(human.getId())).isEqualTo(16);
        assertThat(gd.gameLog.stream().map(entry -> entry.plainText()))
                .anyMatch(log -> log.contains("declares 2 attackers."));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI keeps an attacker group payable when one attacker has a creature-tap cost")
    void keepsCreatureTapAttackCostPayable() {
        Permanent warrior = harness.addToBattlefieldAndReturn(aiPlayer, new HollowWarrior());
        warrior.setSummoningSick(false);
        Permanent support = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        support.setSummoningSick(false);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(0, 1), null));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), warrior.getId())).isTrue();
        assertThat(support.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({LotusPetal.class, GhostlyPrison.class, GrizzlyBears.class})
    @DisplayName("Medium AI attacks with the creature it chose after sacrificing artifacts for the attack tax")
    void attacksWithChosenCreatureAfterSacrificingForAttackTax() {
        harness.addToBattlefield(human, new GhostlyPrison());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        Permanent chosen = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        chosen.setSummoningSick(false);
        harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()).setSummoningSick(false);
        Permanent atChosenIndexAfterPaying = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        atChosenIndexAfterPaying.setSummoningSick(false);
        int chosenIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(chosen);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(chosenIndex), null));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), chosen.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), atChosenIndexAfterPaying.getId())).isFalse();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof LotusPetal);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({BerserkersOfBloodRidge.class, Errantry.class, GrizzlyBears.class})
    @DisplayName("Medium AI attacks alone with a must-attack creature that can only attack alone")
    void attacksAloneWithRequiredCreatureThatCanOnlyAttackAlone() {
        Permanent berserkers = harness.addToBattlefieldAndReturn(aiPlayer, new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        Permanent aura = harness.addToBattlefieldAndReturn(aiPlayer, new Errantry());
        aura.setAttachedTo(berserkers.getId());
        Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bears.setSummoningSick(false);
        int bearsIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(bears);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gd));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendAttackerDeclaration(new DeclareAttackersRequest(List.of(bearsIndex), null));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), berserkers.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bears.getId())).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI recognizes lethal and attacks all-in")
    void recognizesLethalAllIn() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();

        gd.playerLifeTotals.put(human.getId(), 4);

        // AI has two 2/2s (total 4 damage = exact lethal)
        Permanent bears1 = new Permanent(new GrizzlyBears());
        bears1.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears1);

        Permanent bears2 = new Permanent(new GrizzlyBears());
        bears2.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears2);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // Both should be attacking for lethal
        long attackingCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isAttacking)
                .count();
        assertThat(attackingCount).isEqualTo(2);
    }

    @Test
    @DisplayName("Medium AI includes an attack-if-another-attacks creature")
    void includesConditionalAttackRequirement() {
        gd.playerLifeTotals.put(human.getId(), 5);
        Permanent cyclops = harness.addToBattlefieldAndReturn(aiPlayer, new EkunduCyclops());
        cyclops.setSummoningSick(false);
        Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bears.setSummoningSick(false);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(cyclops.isAttacking()).isTrue();
        assertThat(bears.isAttacking()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI keeps an attack-if-another-attacks declaration within Silent Arbiter's attacker cap")
    void conditionalAttackRequirementRespectsSilentArbiter() {
        gd.playerLifeTotals.put(human.getId(), 5);
        harness.addToBattlefield(human, new SilentArbiter());
        Permanent cyclops = harness.addToBattlefieldAndReturn(aiPlayer, new EkunduCyclops());
        cyclops.setSummoningSick(false);
        Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bears.setSummoningSick(false);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(List.of(cyclops, bears)).filteredOn(Permanent::isAttacking).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({EkunduCyclops.class, GrizzlyBears.class, Errantry.class})
    @DisplayName("Medium AI adds Ekundu Cyclops once a creature that can only attack alone leaves its declaration")
    void conditionalAttackRequirementJoinsAfterLoneAttackerIsDropped() {
        Permanent cyclops = harness.addToBattlefieldAndReturn(aiPlayer, new EkunduCyclops());
        cyclops.setSummoningSick(false);
        Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bears.setSummoningSick(false);
        Permanent loner = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        loner.setSummoningSick(false);
        Permanent aura = harness.addToBattlefieldAndReturn(aiPlayer, new Errantry());
        aura.setAttachedTo(loner.getId());
        List<Permanent> battlefield = gd.playerBattlefields.get(aiPlayer.getId());

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendAttackerDeclaration(new DeclareAttackersRequest(
                    List.of(battlefield.indexOf(bears), battlefield.indexOf(loner)), null));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), cyclops.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bears.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), loner.getId())).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({BlazingArchon.class, GideonJura.class, BerserkersOfBloodRidge.class, EkunduCyclops.class,
            GrizzlyBears.class, Errantry.class})
    @DisplayName("Medium AI sends Ekundu Cyclops at Gideon Jura when it joins attackers already sent there")
    void conditionalAttackerJoiningRedirectedAttackersFindsItsOwnTarget() {
        harness.addToBattlefield(human, new BlazingArchon());
        Permanent gideon = harness.addToBattlefieldAndReturn(human, new GideonJura());
        gideon.setCounterCount(CounterType.LOYALTY, 20);
        Permanent berserkers = harness.addToBattlefieldAndReturn(aiPlayer, new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        Permanent cyclops = harness.addToBattlefieldAndReturn(aiPlayer, new EkunduCyclops());
        cyclops.setSummoningSick(false);
        Permanent loner = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        loner.setSummoningSick(false);
        Permanent aura = harness.addToBattlefieldAndReturn(aiPlayer, new Errantry());
        aura.setAttachedTo(loner.getId());
        List<Permanent> battlefield = gd.playerBattlefields.get(aiPlayer.getId());

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gd));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendAttackerDeclaration(new DeclareAttackersRequest(
                    List.of(battlefield.indexOf(berserkers), battlefield.indexOf(loner)), null));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), berserkers.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), cyclops.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), loner.getId())).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({CavernsOfDespair.class, EkunduCyclops.class, GrizzlyBears.class, FloodtideSerpent.class})
    @DisplayName("Medium AI adds Ekundu Cyclops into the attacker slot an unpayable attack cost frees")
    void conditionalAttackRequirementJoinsAfterUnpayableAttackerIsDropped() {
        harness.addToBattlefield(human, new CavernsOfDespair());
        Permanent cyclops = harness.addToBattlefieldAndReturn(aiPlayer, new EkunduCyclops());
        cyclops.setSummoningSick(false);
        Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bears.setSummoningSick(false);
        Permanent serpent = harness.addToBattlefieldAndReturn(aiPlayer, new FloodtideSerpent());
        serpent.setSummoningSick(false);
        List<Permanent> battlefield = gd.playerBattlefields.get(aiPlayer.getId());

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendAttackerDeclaration(new DeclareAttackersRequest(
                    List.of(battlefield.indexOf(bears), battlefield.indexOf(serpent)), null));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), cyclops.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bears.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), serpent.getId())).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI does not declare Orcish Conscripts without enough other attackers")
    void doesNotDeclareOrcishConscriptsWithoutEnoughOtherAttackers() {
        gd.playerLifeTotals.put(human.getId(), 4);
        Permanent conscripts = harness.addToBattlefieldAndReturn(aiPlayer, new OrcishConscripts());
        conscripts.setSummoningSick(false);
        Permanent ally = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        ally.setSummoningSick(false);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), conscripts.getId())).isFalse();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), ally.getId())).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI removes a creature that can only attack alone from a larger group")
    void removesCanOnlyAttackAloneCreature() {
        Permanent restricted = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        restricted.setSummoningSick(false);
        Permanent aura = harness.addToBattlefieldAndReturn(aiPlayer, new Errantry());
        aura.setAttachedTo(restricted.getId());
        Permanent unrestricted = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        unrestricted.setSummoningSick(false);

        harness.forceActivePlayer(aiPlayer);
        List<Integer> result = List.copyOf(
                    ai.combatTax.affordableAttackers(gd, List.of(0, 2), true).keySet());

        assertThat(result).containsExactly(2);
    }

    @Test
    @DisplayName("Medium AI keeps one creature when every selected creature can only attack alone")
    void keepsOneWhenAllCanOnlyAttackAlone() {
        Permanent firstRestricted = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        firstRestricted.setSummoningSick(false);
        Permanent firstAura = harness.addToBattlefieldAndReturn(aiPlayer, new Errantry());
        firstAura.setAttachedTo(firstRestricted.getId());
        Permanent secondRestricted = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        secondRestricted.setSummoningSick(false);
        Permanent secondAura = harness.addToBattlefieldAndReturn(aiPlayer, new Errantry());
        secondAura.setAttachedTo(secondRestricted.getId());

        harness.forceActivePlayer(aiPlayer);
        List<Integer> result = List.copyOf(
                    ai.combatTax.affordableAttackers(gd, List.of(0, 2), true).keySet());

        assertThat(result).containsExactly(0);
    }

    @Test
    @DisplayName("Medium AI ignores a stale attacker-declaration event")
    void ignoresStaleAttackerDeclarationEvent() {
        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        attacker.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
        TurnStep stepAfterDeclaration = gd.currentStep;
        int lifeAfterDeclaration = gd.getLife(human.getId());

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(lifeAfterDeclaration).isEqualTo(18);
        assertThat(gd.currentStep).isEqualTo(stepAfterDeclaration);
        assertThat(gd.getLife(human.getId())).isEqualTo(lifeAfterDeclaration);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI ignores a blocker-declaration event for another player")
    void ignoresBlockerDeclarationForAnotherPlayer() {
        gd.interaction.beginInteraction(new PendingInteraction.BlockerDeclaration(human.getId()));
        AiGameActions actions = Mockito.mock(AiGameActions.class);
        MediumAiDecisionEngine engine = new MediumAiDecisionEngine(
                gd.id, aiPlayer, harness.getGameRegistry(), actions,
                harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService());

        engine.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        verify(actions, never()).handleDeclareBlockers(any());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class).decidingPlayerId())
                .isEqualTo(human.getId());
    }

    @Test
    @DisplayName("Medium AI declares a blocker required to block if able")
    void honorsMustBlockIfAbleRequirement() {
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustBlockEachCombatEffect(), blocker.getId(), Duration.UNTIL_END_OF_TURN));

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI declares a blocker that was given \"blocks each combat if able\"")
    void honorsGrantedMustBlockAbility() {
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new GrantEffectEffect(new MustBlockEachCombatEffect(), Subjects.target()), blocker.getId(),
                Duration.UNTIL_END_OF_TURN));

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Medium AI reserves a creature to pay Hollow Warrior's block cost")
    void reservesCreatureForBlockTapCost() {
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent warrior = harness.addToBattlefieldAndReturn(aiPlayer, new HollowWarrior());
        warrior.setSummoningSick(false);
        Permanent support = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        support.setSummoningSick(false);

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        int attackerIndex = gd.playerBattlefields.get(human.getId()).indexOf(attacker);
        int warriorIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(warrior);
        int supportIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(support);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                    new BlockerAssignment(warriorIndex, attackerIndex),
                    new BlockerAssignment(supportIndex, attackerIndex))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(warrior.isBlocking()).isTrue();
        assertThat(support.isBlocking()).isFalse();
        assertThat(support.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI reassigns an existing blocker to a Lure attacker")
    void reassignsExistingBlockerToLureAttacker() {
        Permanent lureAttacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        lureAttacker.setSummoningSick(false);
        lureAttacker.setAttacking(true);
        Permanent lure = harness.addToBattlefieldAndReturn(human, new Lure());
        lure.setAttachedTo(lureAttacker.getId());
        Permanent otherAttacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        otherAttacker.setSummoningSick(false);
        otherAttacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        blocker.setSummoningSick(false);

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        int otherAttackerIndex = gd.playerBattlefields.get(human.getId()).indexOf(otherAttacker);
        int blockerIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(blocker);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(
                    List.of(new BlockerAssignment(blockerIndex, otherAttackerIndex))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(blocker.getBlockingTargetIds()).containsExactly(lureAttacker.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("An empty declaration the engine refuses falls back to one obeying a must-be-blocked requirement")
    void refusedEmptyDeclarationFallsBackToRequirementObeyingOne() {
        Permanent stalker = harness.addToBattlefieldAndReturn(human, new CanopyStalker());
        stalker.setSummoningSick(false);
        stalker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        blocker.setSummoningSick(false);

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of()));

        assertThat(blocker.getBlockingTargetIds()).containsExactly(stalker.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({GrizzlyBears.class, HillGiant.class})
    @DisplayName("Medium AI blocks every attacker with a creature that must block each attacking creature, keeping its other block")
    void blocksEachAttackerWhenRequired() {
        Permanent firstAttacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        firstAttacker.setSummoningSick(false);
        firstAttacker.setAttacking(true);
        Permanent secondAttacker = harness.addToBattlefieldAndReturn(human, new HillGiant());
        secondAttacker.setSummoningSick(false);
        secondAttacker.setAttacking(true);
        Permanent requiredBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        requiredBlocker.setSummoningSick(false);
        Permanent otherBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        otherBlocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, human.getId(),
                new CanBlockAnyNumberOfCreaturesEffect(), requiredBlocker.getId(), Duration.UNTIL_END_OF_TURN));
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, human.getId(),
                new MustBlockEachAttackingCreatureEffect(), requiredBlocker.getId(), Duration.UNTIL_END_OF_TURN));

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        List<Permanent> attackers = gd.playerBattlefields.get(human.getId());
        List<Permanent> blockers = gd.playerBattlefields.get(aiPlayer.getId());
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(new BlockerAssignment(
                    blockers.indexOf(otherBlocker), attackers.indexOf(secondAttacker)))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(requiredBlocker.getBlockingTargetIds())
                .containsExactlyInAnyOrder(firstAttacker.getId(), secondAttacker.getId());
        assertThat(otherBlocker.getBlockingTargetIds()).containsExactly(secondAttacker.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed(GrizzlyBears.class)
    @DisplayName("Medium AI declares the only attacker blocked when its strategy declines a block it must make")
    void repairsEmptyDeclarationWhenEachAttackerMustBeBlocked() {
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, human.getId(),
                new MustBlockEachAttackingCreatureEffect(), blocker.getId(), Duration.UNTIL_END_OF_TURN));

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of()));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({GrizzlyBears.class, HillGiant.class})
    @DisplayName("Medium AI keeps only the block on the strongest attacker when it can block with one creature this combat")
    void capsBlockersAcrossAttackers() {
        Permanent weakAttacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        weakAttacker.setSummoningSick(false);
        weakAttacker.setAttacking(true);
        Permanent strongAttacker = harness.addToBattlefieldAndReturn(human, new HillGiant());
        strongAttacker.setSummoningSick(false);
        strongAttacker.setAttacking(true);
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        secondBlocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Mirri, Weatherlight Duelist", null, human.getId(),
                new MaximumCombatCreaturesEffect(Integer.MAX_VALUE, 1), aiPlayer.getId(), Duration.UNTIL_END_OF_COMBAT));

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        List<Permanent> attackers = gd.playerBattlefields.get(human.getId());
        List<Permanent> blockers = gd.playerBattlefields.get(aiPlayer.getId());
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                    new BlockerAssignment(blockers.indexOf(firstBlocker), attackers.indexOf(weakAttacker)),
                    new BlockerAssignment(blockers.indexOf(secondBlocker), attackers.indexOf(strongAttacker)))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(firstBlocker.isBlocking()).isFalse();
        assertThat(secondBlocker.getBlockingTargetIds()).containsExactly(strongAttacker.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({GrizzlyBears.class, HillGiant.class, Lure.class})
    @DisplayName("Medium AI gives its only permitted block to a Lure attacker over a stronger one")
    void blockerCapKeepsRequiredBlock() {
        Permanent lureAttacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        lureAttacker.setSummoningSick(false);
        lureAttacker.setAttacking(true);
        Permanent lure = harness.addToBattlefieldAndReturn(human, new Lure());
        lure.setAttachedTo(lureAttacker.getId());
        Permanent strongAttacker = harness.addToBattlefieldAndReturn(human, new HillGiant());
        strongAttacker.setSummoningSick(false);
        strongAttacker.setAttacking(true);
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        secondBlocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Mirri, Weatherlight Duelist", null, human.getId(),
                new MaximumCombatCreaturesEffect(Integer.MAX_VALUE, 1), aiPlayer.getId(), Duration.UNTIL_END_OF_COMBAT));

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        List<Permanent> attackers = gd.playerBattlefields.get(human.getId());
        List<Permanent> blockers = gd.playerBattlefields.get(aiPlayer.getId());
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                    new BlockerAssignment(blockers.indexOf(firstBlocker), attackers.indexOf(lureAttacker)),
                    new BlockerAssignment(blockers.indexOf(secondBlocker), attackers.indexOf(strongAttacker)))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(List.of(firstBlocker, secondBlocker)).filteredOn(Permanent::isBlocking).singleElement()
                .satisfies(blocker -> assertThat(blocker.getBlockingTargetIds())
                        .containsExactly(lureAttacker.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI caps Lure blocks to an aura-granted maximum")
    void capsLureBlocksToAuraGrantedMaximum() {
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new KjeldoranRoyalGuard());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent authority = harness.addToBattlefieldAndReturn(human, new AlphaAuthority());
        authority.setAttachedTo(attacker.getId());
        Permanent lure = harness.addToBattlefieldAndReturn(human, new Lure());
        lure.setAttachedTo(attacker.getId());
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        secondBlocker.setSummoningSick(false);

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        int attackerIndex = gd.playerBattlefields.get(human.getId()).indexOf(attacker);
        int firstBlockerIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(firstBlocker);
        int secondBlockerIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(secondBlocker);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                    new BlockerAssignment(firstBlockerIndex, attackerIndex),
                    new BlockerAssignment(secondBlockerIndex, attackerIndex))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(List.of(firstBlocker, secondBlocker)).filteredOn(Permanent::isBlocking).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI drops a partial Tromokratis block without rejection")
    void dropsPartialTromokratisBlockWithoutRejection() {
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new Tromokratis());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        secondBlocker.setSummoningSick(false);

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        int firstBlockerIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(firstBlocker);
        int attackerIndex = gd.playerBattlefields.get(human.getId()).indexOf(attacker);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                    new BlockerAssignment(firstBlockerIndex, attackerIndex))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(firstBlocker.isBlocking()).isFalse();
        assertThat(secondBlocker.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({HillGiant.class, Okk.class, Hipparion.class})
    @DisplayName("Medium AI drops Okk when its greater-power partner is unaffordable")
    void dropsOkkWhenGreaterPowerPartnerIsUnaffordable() {
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new HillGiant());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent okk = harness.addToBattlefieldAndReturn(aiPlayer, new Okk());
        okk.setSummoningSick(false);
        TestCards.mutableCard(okk).setPower(2);
        Permanent partner = harness.addToBattlefieldAndReturn(aiPlayer, new Hipparion());
        partner.setSummoningSick(false);
        TestCards.mutableCard(partner).setPower(4);

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        int attackerIndex = gd.playerBattlefields.get(human.getId()).indexOf(attacker);
        int okkIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(okk);
        int partnerIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(partner);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(
                    new BlockerAssignment(okkIndex, attackerIndex),
                    new BlockerAssignment(partnerIndex, attackerIndex))));
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(okk.isBlocking()).isFalse();
        assertThat(partner.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI does not submit an unaffordable block tax from an attacking Archangel")
    void dropsUnaffordableGlobalBlockTax() {
        Permanent archangel = harness.addToBattlefieldAndReturn(human, new ArchangelOfTithes());
        archangel.setSummoningSick(false);
        archangel.setAttacking(true);
        Permanent attacker = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        blocker.setSummoningSick(false);

        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(new BlockerAssignment(
                    gd.playerBattlefields.get(aiPlayer.getId()).indexOf(blocker),
                    gd.playerBattlefields.get(human.getId()).indexOf(attacker)))));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(blocker.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Medium AI casts higher-value spell when multiple available")
    void castsHigherValueSpell() {
        giveAiPriority();
        giveAiPlains(2);

        // Opponent has a big creature (Pacifism will be high value)
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        // Hand has Bears (creature value) and Pacifism (high value due to target)
        harness.setHand(aiPlayer, List.of(new GrizzlyBears(), new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should cast the spell with higher evaluated value
        assertThat(gd.stack).hasSize(1);
    }

    // ===== Creature mana restriction =====

    @Test
    @DisplayName("Medium AI does not cast Myr Superion with only land mana")
    void doesNotCastMyrSuperionWithLandMana() {
        giveAiPriority();
        giveAiPlains(2);

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Myr Superion should NOT be on the stack — only land mana is available
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Medium AI casts Myr Superion when creature mana dorks are available")
    void castsMyrSuperionWithCreatureMana() {
        giveAiPriority();

        // Add two Llanowar Elves (creature mana dorks) to battlefield
        Permanent elf1 = new Permanent(new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf1.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elf1);

        Permanent elf2 = new Permanent(new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf2.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elf2);

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Myr Superion should be on the stack — creature mana is available from elves
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Myr Superion");
    }

    // ===== Sacrifice cost checks =====

    @Test
    @DisplayName("Medium AI skips spell with a sacrifice-an-artifact cost when no artifact on battlefield")
    void skipsSpellWithSacrificeArtifactCostWhenNoArtifact() {
        giveAiPriority();

        Permanent mountain = new Permanent(new Mountain());
        mountain.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(mountain);

        harness.setHand(aiPlayer, List.of(new KuldothaRebirth()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast — no artifact to sacrifice
        assertThat(gd.stack).isEmpty();
    }

    // ===== Sacrifice cost spell casting =====

    @Test
    @DisplayName("Medium AI casts Vivisection by sacrificing weakest creature")
    void castsVivisectionSacrificingWeakestCreature() {
        giveAiPriority();

        for (int i = 0; i < 4; i++) {
            Permanent island = new Permanent(new Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(island);
        }

        Permanent elves = new Permanent(new LlanowarElves()); // 1/1 — should be sacrificed
        elves.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elves);

        Permanent angel = new Permanent(new SerraAngel()); // 4/4 — should survive
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(angel);

        harness.setHand(aiPlayer, List.of(new Vivisection()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Vivisection");
        harness.assertNotOnBattlefield(aiPlayer, "Llanowar Elves");
        harness.assertOnBattlefield(aiPlayer, "Serra Angel");
    }

    // ===== Mindslaver-controlled turn =====

    /**
     * Hands the AI seat control of the opponent's turn through a real Mindslaver activation and
     * stops in that turn's declare-attackers step, returning the controlled player's must-attack
     * creature.
     *
     * <p>The engine addresses the attacker decision to the controller while the interaction stays
     * owned by the controlled player, so the AI has to declare from a battlefield that is not its
     * own. The controlled player is deliberately given more permanents than the AI seat and the
     * must-attack creature is put last, so an engine reading its own battlefield can only produce
     * indices that name something else — or nothing at all.
     */
    private Permanent mindslavedAttackerDeclaration() {
        Set<TurnStep> mainPhaseStops = Set.of(TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN);
        gd.playerAutoStopSteps.put(human.getId(), ConcurrentHashMap.newKeySet());
        gd.playerAutoStopSteps.get(human.getId()).addAll(mainPhaseStops);
        gd.playerAutoStopSteps.put(aiPlayer.getId(), ConcurrentHashMap.newKeySet());
        gd.playerAutoStopSteps.get(aiPlayer.getId()).addAll(mainPhaseStops);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(aiPlayer, new Mindslaver());
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 4);
        harness.activateAbility(aiPlayer, 0, null, human.getId());
        harness.passBothPriorities();

        // Roll into the controlled player's turn, where the control actually takes effect.
        harness.forceStep(TurnStep.CLEANUP);
        harness.passBothPriorities();
        assertThat(gd.activePlayerId).isEqualTo(human.getId());
        assertThat(gd.mindControlledPlayerId()).isEqualTo(human.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(aiPlayer.getId());

        Permanent ownBears = new Permanent(new GrizzlyBears());
        ownBears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(ownBears);

        for (int i = 0; i < 3; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(human.getId()).add(forest);
        }
        Permanent berserkers = new Permanent(new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(berserkers);

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.stack.clear();
        harness.beginAttackerDeclarationInput();
        return berserkers;
    }

    @Test
    @DisplayName("Medium AI attacks from the Mindslavered player's battlefield, not its own")
    void declaresAttackersForMindslaveredPlayer() {
        Permanent berserkers = mindslavedAttackerDeclaration();

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        assertThat(berserkers.isAttacking()).isTrue();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isAttacking);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    /**
     * Has {@code controller} take control of {@code controlled}'s next turn through a real
     * Mindslaver activation and stops in that turn's precombat main phase, where the controlled
     * player holds priority with an empty stack. The controlled player is then given a land and a
     * castable Grizzly Bears in hand plus two untapped Forests.
     */
    private void mindslaveredMainPhase(Player controller, Player controlled) {
        Set<TurnStep> mainPhaseStops = Set.of(TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN);
        for (Player player : List.of(controller, controlled)) {
            gd.playerAutoStopSteps.put(player.getId(), ConcurrentHashMap.newKeySet());
            gd.playerAutoStopSteps.get(player.getId()).addAll(mainPhaseStops);
        }

        harness.forceActivePlayer(controller);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(controller, new Mindslaver());
        harness.addMana(controller, ManaColor.COLORLESS, 4);
        harness.activateAbility(controller, 0, null, controlled.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.CLEANUP);
        harness.passBothPriorities();
        assertThat(gd.activePlayerId).isEqualTo(controlled.getId());
        assertThat(gd.mindControlledPlayerId()).isEqualTo(controlled.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(controller.getId());

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        harness.setHand(controlled, List.of(new Forest(), new GrizzlyBears()));
        for (int i = 0; i < 2; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(controlled.getId()).add(forest);
        }
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(controlled.getId());
    }

    private void assertControlledPlayerMadeNoPlay(Player controlled) {
        assertThat(gd.playerHands.get(controlled.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(controlled.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Medium AI whose turn another player controls neither plays, taps mana nor passes for itself")
    void controlledSeatMakesNoDecisionOnItsControlledTurn() {
        mindslaveredMainPhase(human, aiPlayer);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertControlledPlayerMadeNoPlay(aiPlayer);
        assertThat(gd.priorityPassedBy).isEmpty();
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(aiPlayer.getId());
    }

    @Test
    @DisplayName("Medium AI controlling another player's turn passes that player's priority for them")
    void controllerPassesPriorityForControlledPlayer() {
        mindslaveredMainPhase(aiPlayer, human);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertControlledPlayerMadeNoPlay(human);
        assertThat(gd.priorityPassedBy).containsExactly(human.getId());
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(aiPlayer.getId());
    }

    // ===== Must-attack =====

    @Test
    @DisplayName("Medium AI includes must-attack creature even into unfavorable board")
    void includesMustAttackCreature() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();

        // AI has Berserkers of Blood Ridge (4/4 must-attack)
        Permanent berserkers = new Permanent(new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(berserkers);

        // Opponent has Air Elemental (4/4 flying) — can block
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // Berserkers must be attacking despite the unfavorable board
        assertThat(berserkers.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Medium AI includes must-attack creature alongside optional creatures")
    void includesMustAttackWithOptional() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();
        gd.playerLifeTotals.put(human.getId(), 20);

        // AI has Berserkers (4/4 must-attack) and Bears (2/2 optional)
        Permanent berserkers = new Permanent(new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(berserkers);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        // No blockers — both should attack, dealing at least 4 damage (must-attack Berserkers)
        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // Berserkers (4 power) must have attacked; combat fully resolves with no blockers
        assertThat(gd.playerLifeTotals.get(human.getId())).isLessThanOrEqualTo(16);
    }

    // ===== Mana tapping before spell casting =====

    @Test
    @DisplayName("Medium AI taps lands before casting sorcery-speed spell")
    void tapsLandsBeforeCastingSorcery() {
        giveAiPriority();

        // Use Forests so GrizzlyBears ({1}{G}) is castable
        Permanent forest1 = new Permanent(new com.github.laxika.magicalvibes.cards.f.Forest());
        forest1.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(forest1);

        Permanent forest2 = new Permanent(new com.github.laxika.magicalvibes.cards.f.Forest());
        forest2.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(forest2);

        // Mana pool is empty — AI must tap Forests
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");

        // Forests should be tapped
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped)
                .count();
        assertThat(tappedCount).isEqualTo(2);
    }

    @Test
    @DisplayName("Medium AI taps enough mana to pay a colored spell-cost increase")
    void paysColoredSpellCostIncrease() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new Derelor());
        List<Permanent> manaSources = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            manaSources.add(harness.addToBattlefieldAndReturn(aiPlayer, new Swamp()));
        }
        DauthiMercenary mercenary = new DauthiMercenary();
        harness.setHand(aiPlayer, List.of(mercenary));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(mercenary);
        assertThat(manaSources).allMatch(Permanent::isTapped);
    }

    // ===== tryCastSpell silent failure recovery =====

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("tryCastSpell silent failure recovery")
    class TryCastSpellSilentFailureRecovery {

        @Mock private AiGameActions mockMessageHandler;
        @Mock private GameQueryService mockGameQueryService;
        @Mock private BlockLegalityService mockBlockLegalityService;
        @Mock private CombatAttackService mockCombatAttackService;
        @Mock private GameActionAvailabilityService mockGameActionAvailabilityService;
        @Mock private com.github.laxika.magicalvibes.service.cast.CastingCostService mockCastingCostService;
        @Mock private com.github.laxika.magicalvibes.service.cast.CastingPermissionService mockCastingPermissionService;
        @Mock private com.github.laxika.magicalvibes.service.effect.TargetValidationService mockTargetValidationService;

        private GameData mockGd;
        private Player mockAiPlayer;
        private GameRegistry mockGameRegistry;

        @BeforeEach
        void setUpMocks() {
            Mockito.lenient().when(mockGameQueryService.castGrants()).thenReturn(Mockito.mock(CastGrants.class));
            Mockito.lenient().when(mockGameQueryService.triggerCounts()).thenReturn(Mockito.mock(TriggerCounts.class));
            Mockito.lenient().when(mockGameQueryService.protectionRules()).thenReturn(Mockito.mock(ProtectionRules.class));
            Mockito.lenient().when(mockGameQueryService.counterReplacements()).thenReturn(Mockito.mock(CounterReplacements.class));
            Mockito.lenient().when(mockGameQueryService.damageModifiers()).thenReturn(Mockito.mock(DamageModifiers.class));
            Mockito.lenient().when(mockGameQueryService.combatTaxes()).thenReturn(Mockito.mock(CombatTaxes.class));
            Mockito.lenient().when(mockGameQueryService.computeStaticBonus(any(), any()))
                    .thenReturn(GameQueryService.StaticBonus.NONE);
            UUID gameId = UUID.randomUUID();
            mockAiPlayer = new Player(UUID.randomUUID(), "AI");
            Player mockOpponent = new Player(UUID.randomUUID(), "Opponent");

            mockGd = new GameData(gameId, "test", mockAiPlayer.getId(), "AI");
            mockGd.status = GameStatus.RUNNING;
            mockGd.currentStep = TurnStep.PRECOMBAT_MAIN;
            mockGd.activePlayerId = mockAiPlayer.getId();
            mockGd.orderedPlayerIds.add(mockAiPlayer.getId());
            mockGd.orderedPlayerIds.add(mockOpponent.getId());
            mockGd.playerIdToName.put(mockAiPlayer.getId(), "AI");
            mockGd.playerIdToName.put(mockOpponent.getId(), "Opponent");
            mockGd.playerHands.put(mockAiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
            mockGd.playerHands.put(mockOpponent.getId(), Collections.synchronizedList(new ArrayList<>()));
            mockGd.playerBattlefields.put(mockAiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
            mockGd.playerBattlefields.put(mockOpponent.getId(), Collections.synchronizedList(new ArrayList<>()));
            mockGd.playerManaPools.put(mockAiPlayer.getId(), new ManaPool());
            mockGd.playerManaPools.put(mockOpponent.getId(), new ManaPool());
            mockGd.playerLifeTotals.put(mockAiPlayer.getId(), 20);
            mockGd.playerLifeTotals.put(mockOpponent.getId(), 20);
            mockGd.playerDecks.put(mockAiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
            mockGd.playerDecks.put(mockOpponent.getId(), Collections.synchronizedList(new ArrayList<>()));
            mockGd.playerGraveyards.put(mockAiPlayer.getId(), Collections.synchronizedList(new ArrayList<>()));
            mockGd.playerGraveyards.put(mockOpponent.getId(), Collections.synchronizedList(new ArrayList<>()));

            mockGameRegistry = new GameRegistry();
            mockGameRegistry.register(mockGd);
        }

        private MediumAiDecisionEngine createEngine() {
            AiTestPlayabilityStub.install(mockGameActionAvailabilityService, mockCastingCostService, mockGameQueryService);
            MediumAiDecisionEngine engine = new MediumAiDecisionEngine(
                    mockGd.id, mockAiPlayer, mockGameRegistry, mockMessageHandler,
                    mockGameQueryService, mockBlockLegalityService, mockCombatAttackService, mockGameActionAvailabilityService,
                    mockCastingCostService, mockCastingPermissionService,
                    mockTargetValidationService,
                    new com.github.laxika.magicalvibes.service.target.TargetLegalityService(mockGameQueryService,
                            new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(mockGameQueryService),
                            mockTargetValidationService,
                            org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class),
                            new com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService(mockGameQueryService,
                                    new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(mockGameQueryService)),
                            new com.github.laxika.magicalvibes.service.target.TargetabilityService(mockGameQueryService),
                            new com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups(mockGameQueryService,
                                    new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(mockGameQueryService),
                                    org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class))));
            return engine;
        }

        @Test
        @DisplayName("Medium AI passes priority when spell cast is silently rejected")
        void passesPriorityWhenSpellCastSilentlyRejected() throws Exception {
            Card creature = new Card();
            creature.setName("Test Bear");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");
            creature.setPower(2);
            creature.setToughness(2);
            mockGd.playerHands.get(mockAiPlayer.getId()).add(creature);

            ManaPool pool = mockGd.playerManaPools.get(mockAiPlayer.getId());
            pool.add(ManaColor.GREEN, 1);
            pool.add(ManaColor.COLORLESS, 1);

            createEngine().handleEvent(AiDecisionKind.GAME_STATE);

            verify(mockMessageHandler).beginCast(any(), any());
            verify(mockMessageHandler).handlePassPriority(any());
        }

        @Test
        @DisplayName("Medium AI does NOT pass priority when spell cast succeeds")
        void doesNotPassPriorityWhenSpellCastSucceeds() throws Exception {
            Card creature = new Card();
            creature.setName("Test Bear");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");
            creature.setPower(2);
            creature.setToughness(2);
            mockGd.playerHands.get(mockAiPlayer.getId()).add(creature);

            ManaPool pool = mockGd.playerManaPools.get(mockAiPlayer.getId());
            pool.add(ManaColor.GREEN, 1);
            pool.add(ManaColor.COLORLESS, 1);

            Mockito.doAnswer(inv -> {
                mockGd.playerHands.get(mockAiPlayer.getId()).removeFirst();
                return null;
            }).when(mockMessageHandler).beginCast(any(), any());

            createEngine().handleEvent(AiDecisionKind.GAME_STATE);

            verify(mockMessageHandler).beginCast(any(), any());
            verify(mockMessageHandler, never()).handlePassPriority(any());
        }

        // ===== Identity-based cast detection (explore-refill regression) =====

        @Test
        @DisplayName("Medium AI detects cast success when ETB refills hand with a land (e.g. Explore)")
        void detectsCastSuccessWhenEtbRefillsHandWithLand() throws Exception {
            // Regression: Queen's Agent ETB triggers Explore which can refill hand with a land,
            // leaving hand.size() unchanged. The fix uses identity (hand.contains) not size.
            Card creature = new Card();
            creature.setName("Queen's Agent");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{5}{B}");
            creature.setPower(3);
            creature.setToughness(3);
            mockGd.playerHands.get(mockAiPlayer.getId()).add(creature);

            ManaPool pool = mockGd.playerManaPools.get(mockAiPlayer.getId());
            pool.add(ManaColor.BLACK, 1);
            pool.add(ManaColor.COLORLESS, 5);

            Mockito.doAnswer(inv -> {
                List<Card> hand = mockGd.playerHands.get(mockAiPlayer.getId());
                hand.remove(creature);
                Card revealedLand = new Card();
                revealedLand.setName("Forest");
                revealedLand.setType(CardType.LAND);
                hand.add(revealedLand);
                return null;
            }).when(mockMessageHandler).beginCast(any(), any());

            createEngine().handleEvent(AiDecisionKind.GAME_STATE);

            verify(mockMessageHandler).beginCast(any(), any());
            verify(mockMessageHandler, never()).handlePassPriority(any());
        }

        @Test
        @DisplayName("Medium AI still detects genuine silent failure when hand has other cards")
        void detectsGenuineFailureWhenHandHasOtherCards() throws Exception {
            Card creature = new Card();
            creature.setName("Test Bear");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");
            creature.setPower(2);
            creature.setToughness(2);
            Card sibling = new Card();
            sibling.setName("Other Card");
            sibling.setType(CardType.SORCERY);
            sibling.setManaCost("{10}{U}{U}");
            mockGd.playerHands.get(mockAiPlayer.getId()).add(creature);
            mockGd.playerHands.get(mockAiPlayer.getId()).add(sibling);

            ManaPool pool = mockGd.playerManaPools.get(mockAiPlayer.getId());
            pool.add(ManaColor.GREEN, 1);
            pool.add(ManaColor.COLORLESS, 1);

            createEngine().handleEvent(AiDecisionKind.GAME_STATE);

            verify(mockMessageHandler).beginCast(any(), any());
            verify(mockMessageHandler).handlePassPriority(any());
        }

        @Test
        @DisplayName("Medium AI does not throw when ETB refills hand with a null-cost land")
        void noExceptionWhenEtbRefillsHandWithNullCostLand() throws Exception {
            Card creature = new Card();
            creature.setName("Queen's Agent");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{5}{B}");
            creature.setPower(3);
            creature.setToughness(3);
            mockGd.playerHands.get(mockAiPlayer.getId()).add(creature);

            ManaPool pool = mockGd.playerManaPools.get(mockAiPlayer.getId());
            pool.add(ManaColor.BLACK, 1);
            pool.add(ManaColor.COLORLESS, 5);

            Mockito.doAnswer(inv -> {
                List<Card> hand = mockGd.playerHands.get(mockAiPlayer.getId());
                hand.remove(creature);
                Card revealedLand = new Card();
                revealedLand.setName("Forest");
                revealedLand.setType(CardType.LAND);
                hand.add(revealedLand);
                return null;
            }).when(mockMessageHandler).beginCast(any(), any());

            assertThatCode(() -> createEngine().handleEvent(AiDecisionKind.GAME_STATE))
                    .doesNotThrowAnyException();
        }
    }

    // ===== Modal spell handling (ChooseOneEffect) =====

    @Test
    @DisplayName("Medium AI chooses Wear // Tear's affordable mode")
    void choosesAffordableWearTearMode() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());
        giveAiPlains(1);

        Permanent artifact = harness.addToBattlefieldAndReturn(human, new Ornithopter());
        Permanent enchantment = harness.addToBattlefieldAndReturn(human, new AngelicChorus());
        harness.setHand(aiPlayer, List.of(new WearTear()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Tear");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(enchantment.getId());
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(Permanent::isTapped)
                .hasSize(1);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerBattlefields.get(human.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly(artifact.getCard().getName(), enchantment.getCard().getName());
    }

    @Test
    @DisplayName("Medium AI announces Fire's divided damage for its selected mode")
    void castsFireWithModalDamageAssignments() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(human.getId());
        giveAiMountains(2);
        FireIce fireIce = new FireIce();
        harness.setHand(aiPlayer, List.of(fireIce));
        int lifeBefore = gd.getLife(human.getId());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(fireIce.getId());
        assertThat(gd.stack.getFirst().getDamageAssignments())
                .containsExactlyEntriesOf(java.util.Map.of(human.getId(), 2));
        harness.passBothPriorities();
        assertThat(gd.getLife(human.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Medium AI supplies Fiery Justice's separate opponent target")
    void castsFieryJusticeWithOpponentAsBothTargets() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.addToBattlefield(aiPlayer, new Plains());
        FieryJustice fieryJustice = new FieryJustice();
        // Exercise target routing independently of the evaluator's divided-damage scoring.
        fieryJustice.addSpellEffect(new DrawCardEffect(1));
        harness.setHand(aiPlayer, List.of(fieryJustice));
        int lifeBefore = gd.getLife(human.getId());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getCard()).isSameAs(fieryJustice);
        assertThat(entry.getTargetId()).isEqualTo(human.getId());
        assertThat(entry.getDamageAssignments())
                .containsExactlyEntriesOf(java.util.Map.of(human.getId(), 5));
        harness.passBothPriorities();
        assertThat(gd.getLife(human.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Medium AI pays the selected spree mode's additional mana cost")
    void castsSpreeModeWithItsAdditionalManaCost() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(human.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        giveAiPlains(2);
        harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        FinalShowdown finalShowdown = new FinalShowdown();
        finalShowdown.addSpellEffect(new DrawCardEffect(2));
        harness.setHand(aiPlayer, List.of(finalShowdown));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(finalShowdown.getId());
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(Permanent::isTapped)
                .hasSize(2);
    }

    @Test
    @DisplayName("Medium AI pays the selected tiered mode's additional mana cost")
    void castsTieredModeWithItsAdditionalManaCost() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(human.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        giveAiPlains(3);
        CloudsLimitBreak limitBreak = new CloudsLimitBreak();
        limitBreak.addSpellEffect(new DrawCardEffect(2));
        harness.setHand(aiPlayer, List.of(limitBreak));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(limitBreak.getId());
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(Permanent::isTapped)
                .hasSize(3);
    }

    @Test
    @DisplayName("Medium AI does not cast a tiered spell whose only legal mode's tier it cannot afford")
    void skipsTieredModeWhoseAdditionalManaCostIsUnaffordable() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(human.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        giveAiPlains(2);
        CloudsLimitBreak limitBreak = new CloudsLimitBreak();
        limitBreak.addSpellEffect(new DrawCardEffect(2));
        harness.setHand(aiPlayer, List.of(limitBreak));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({ToralfGodOfFury.class, Mountain.class, Swamp.class})
    @DisplayName("Medium AI pays for the back face of a modal double-faced card its lands can't cast the front face of")
    void paysForBackFaceOfModalDoubleFacedCard() {
        giveAiPriority();
        giveAiMountains(1);
        harness.addToBattlefield(aiPlayer, new Swamp());
        ToralfGodOfFury toralf = new ToralfGodOfFury();
        harness.setHand(aiPlayer, List.of(toralf));
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(toralf.getId());
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Toralf's Hammer");
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({KazanduMammoth.class, KazanduValley.class, Mountain.class})
    @DisplayName("Medium AI plays a spell // land card's land face when its lands can't pay for the spell face")
    void playsLandFaceWhenSpellFaceIsUnaffordable() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new Mountain());
        KazanduMammoth mammoth = new KazanduMammoth();
        harness.setHand(aiPlayer, List.of(mammoth));
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Kazandu Valley"));
    }

    @Test
    @CardUsed({SpikefieldHazard.class, Mountain.class})
    @DisplayName("Medium AI casts a spell // land card's spell face when its lands can pay for it")
    void castsSpellFaceWhenAffordable() {
        giveAiPriority();
        giveAiMountains(1);
        SpikefieldHazard hazard = new SpikefieldHazard();
        harness.setHand(aiPlayer, List.of(hazard));

        assertThat(ai.prepareModalSpellCast(gd, hazard).modeIndex()).isZero();
    }

    @Test
    @CardUsed({CodieVociferousCodex.class, FlamescrollCelebrant.class, Mountain.class, Plains.class})
    @DisplayName("Medium AI casts only a double-faced card's instant face while it can't cast permanent spells")
    void castsOnlyInstantFaceWhilePermanentSpellsAreProhibited() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new CodieVociferousCodex());
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Mountain()).setSummoningSick(false);
        }
        FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
        harness.setHand(aiPlayer, List.of(celebrant));
        assertThat(ai.prepareModalSpellCast(gd, celebrant)).isNull();

        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Plains()).setSummoningSick(false);
        }
        assertThat(ai.prepareModalSpellCast(gd, celebrant).modeIndex()).isEqualTo(1);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Flamescroll Celebrant"));
    }

    @Test
    @CardUsed({FlamescrollCelebrant.class, Mountain.class, Plains.class})
    @DisplayName("Medium AI picks a creature // instant card's creature face only when it could cast a creature")
    void picksCreatureFaceOnlyAtSorceryTiming() {
        giveAiPriority();
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Mountain()).setSummoningSick(false);
        }
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Plains()).setSummoningSick(false);
        }
        FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
        harness.setHand(aiPlayer, List.of(celebrant));
        harness.forceStep(TurnStep.UPKEEP);
        assertThat(ai.prepareModalSpellCast(gd, celebrant).modeIndex()).isEqualTo(1);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThat(ai.prepareModalSpellCast(gd, celebrant).modeIndex()).isZero();
    }

    @Test
    @DisplayName("Medium AI casts a targetless modal double-faced card face")
    void castsTargetlessModalDoubleFacedCardFace() {
        giveAiPriority();
        giveAiMountains(4);
        ToralfGodOfFury toralf = new ToralfGodOfFury();
        harness.setHand(aiPlayer, List.of(toralf));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(toralf.getId());
        assertThat(gd.stack.getFirst().getXValue()).isZero();
    }

    @Test
    @DisplayName("Medium AI does not play an instant // land card's land face during its draw step")
    void doesNotPlayModalDoubleFacedLandFaceOutsideMainPhase() {
        giveAiPriority();
        harness.forceStep(TurnStep.DRAW);
        giveAiIslands(1);
        giveAiMountains(1);
        JwariDisruption disruption = new JwariDisruption();
        harness.setHand(aiPlayer, List.of(disruption));

        assertThat(ai.prepareModalSpellCast(gd, disruption)).isNull();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(disruption);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .noneMatch(Permanent::isTapped)
                .noneMatch(p -> p.getCard().getName().equals("Jwari Ruins"));
    }

    @Test
    @DisplayName("Medium AI picks an instant // land card's land face only while it has a land play left")
    void picksModalDoubleFacedLandFaceOnlyWithLandPlayLeft() {
        giveAiPriority();
        JwariDisruption disruption = new JwariDisruption();
        harness.setHand(aiPlayer, List.of(disruption));

        assertThat(ai.prepareModalSpellCast(gd, disruption).modeIndex()).isEqualTo(1);

        gd.payLandDrop(aiPlayer.getId());

        assertThat(ai.prepareModalSpellCast(gd, disruption)).isNull();
    }

    @Test
    @DisplayName("Medium AI casts only the instant half of a sorcery // instant split card during its upkeep")
    void castsOnlyInstantHalfOfSplitCardOutsideMainPhase() {
        giveAiPriority();
        harness.forceStep(TurnStep.UPKEEP);
        giveAiIslands(3);
        SaidDone saidDone = new SaidDone();
        harness.setHand(aiPlayer, List.of(saidDone));
        harness.setGraveyard(aiPlayer, List.of(new Shock()));

        assertThat(ai.prepareModalSpellCast(gd, saidDone)).isNull();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(saidDone);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);

        giveAiPriority();
        harness.forceStep(TurnStep.UPKEEP);
        giveAiIslands(1);
        assertThat(ai.prepareModalSpellCast(gd, saidDone).modeIndex()).isEqualTo(1);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThat(ai.prepareModalSpellCast(gd, saidDone).modeIndex()).isZero();
    }

    @Test
    @CardUsed({KayasGuile.class, GrizzlyBears.class, Plains.class, Swamp.class})
    @DisplayName("Medium AI casts a choose-two spell with entwine for exactly two modes")
    void castsEntwineSpellWithRequiredModes() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());
        harness.addToBattlefield(aiPlayer, new Plains());
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(human, new GrizzlyBears());
        KayasGuile guile = new KayasGuile();
        harness.setHand(aiPlayer, List.of(guile));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(guile.getId());

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(human, "Grizzly Bears");
        harness.assertNotOnBattlefield(aiPlayer, "Spirit");
        harness.assertLife(aiPlayer, 20);
    }

    @Test
    @CardUsed({CrypticCommand.class, AirElemental.class, Island.class})
    @DisplayName("Medium AI casts Cryptic Command with its choose-two target")
    void castsCrypticCommandWithChooseTwoTarget() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());
        giveAiIslands(4);

        Permanent target = new Permanent(new AirElemental());
        target.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(target);
        harness.setHand(aiPlayer, List.of(new CrypticCommand()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Cryptic Command");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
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
    @DisplayName("Medium AI casts a choose-X-modes spell with the largest X it can pay and that many modes")
    void castsChooseXModesSpell() {
        giveAiPriority();
        giveAiSwamps(4);
        Card spell = chooseXModesSpell();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(spell.getId()));
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Medium AI casts an ordinary {X} modal spell announcing the largest X it can pay, and pays it")
    void castsXModalSpellAnnouncingX() {
        giveAiPriority();
        giveAiMountains(4);
        Card spell = xDamageModalSpell();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
            assertThat(entry.getXValue()).isEqualTo(3);
        });
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        assertThat(gd.getLife(human.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Medium AI announces the X of an {X} choose-one-or-more spell beside its modes and pays the whole cost")
    void announcesXOfXCostChooseOneOrMoreSpell() {
        giveAiPriority();
        giveAiIslands(4);
        Card spell = xCostChooseOneOrMoreSpell();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
                    assertThat(entry.getXValue()).isEqualTo(1);
                });
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).filteredOn(Permanent::isTapped).hasSize(4);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Medium AI casts a fixed-count modal spell whose modes may repeat")
    void castsFixedCountRepeatableModalSpell() {
        giveAiPriority();
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        Card spell = fixedCountRepeatableModalSpell();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(spell.getId());
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Medium AI supplies targets for choose-two modes with explicit option filters")
    void castsChooseTwoWithTargetsForEachExplicitOptionFilter() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());
        giveAiIslands(4);
        giveAiMountains(1);
        Permanent elemental = harness.addToBattlefieldAndReturn(aiPlayer, new AirElemental());
        harness.setHand(aiPlayer, List.of(chooseTwoWithExplicitOptionFilters()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactly(elemental.getId(), human.getId());
    }

    @Test
    @CardUsed({MishrasCommand.class, CharixTheRagingIsle.class, Mountain.class})
    @DisplayName("Medium AI leaves mana for a target's tax when it announces a modal spell's X, and pays both")
    void announcesModalXItCanPayBesideTargetingTax() {
        giveAiPriority();
        giveAiMountains(8);
        Permanent charix = harness.addToBattlefieldAndReturn(human, new CharixTheRagingIsle());
        MishrasCommand command = new MishrasCommand();
        harness.setHand(aiPlayer, List.of(command));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(command.getId());
            assertThat(entry.getTargetIds()).contains(charix.getId());
            assertThat(entry.getXValue()).isEqualTo(5);
        });
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(Permanent::isTapped).hasSize(8);
    }

    @Test
    @CardUsed({KolaghansCommand.class, Forest.class, Swamp.class, Mountain.class})
    @DisplayName("Medium AI gives Kolaghan's Command a target for each chosen targeted mode")
    void castsKolaghansCommandWithTargetForEachChosenMode() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());
        giveAiSwamps(2);
        giveAiMountains(1);
        harness.setGraveyard(aiPlayer, List.of());
        harness.setHand(human, new ArrayList<>(List.of(new Forest())));
        harness.setHand(aiPlayer, List.of(new KolaghansCommand()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(human.getId(), human.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(human, 0);
        assertThat(gd.getLife(human.getId())).isEqualTo(18);
        harness.assertInGraveyard(human, "Forest");
    }

    @Test
    @DisplayName("Medium AI validates modal player-or-planeswalker target candidates")
    void castsModalPlayerOrPlaneswalkerSpellAtPlayer() {
        giveAiPriority();
        giveAiMountains(1);
        giveAiPlains(1);
        Permanent ordinaryPermanent = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        Card modalSpell = new Card();
        modalSpell.setName("Draw and Bolt");
        modalSpell.setType(CardType.SORCERY);
        modalSpell.setManaCost("{R}{W}");
        modalSpell.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw and damage", List.of(
                        new DrawCardEffect(1), DealDamageEffect.toTargetPlayerOrPlaneswalker(1))),
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)))));
        harness.setHand(aiPlayer, List.of(modalSpell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(human.getId());
        assertThat(gd.stack.getFirst().getTargetId()).isNotEqualTo(ordinaryPermanent.getId());
    }

    @Test
    @DisplayName("Medium AI supplies both targets for Blinding Beam's tap mode")
    void castsBlindingBeamWithTwoTargetCreatures() {
        giveAiPriority();
        giveAiPlains(3);

        Permanent firstTarget = new Permanent(new AirElemental());
        Permanent secondTarget = new Permanent(new AirElemental());
        gd.playerBattlefields.get(human.getId()).add(firstTarget);
        gd.playerBattlefields.get(human.getId()).add(secondTarget);
        harness.setHand(aiPlayer, List.of(new BlindingBeam()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Blinding Beam");
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactlyInAnyOrder(firstTarget.getId(), secondTarget.getId());
    }

    @Test
    @DisplayName("Medium AI allows one permanent for both Reign of Chaos targets")
    void castsReignOfChaosWithSharedTarget() {
        giveAiPriority();
        giveAiMountains(4);

        Permanent target = new Permanent(whitePlainsCreature());
        gd.playerBattlefields.get(human.getId()).add(target);
        harness.setHand(aiPlayer, List.of(new ReignOfChaos()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Reign of Chaos");
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactly(target.getId(), target.getId());
    }

    @Test
    @DisplayName("Medium AI casts Pyrrhic Strike's single mode without paying blight")
    void castsSingleModeWithoutPayingOptionalBlight() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());
        giveAiPlains(3);
        Permanent blightCreature = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        Permanent artifact = harness.addToBattlefieldAndReturn(human, new Ornithopter());
        harness.setHand(aiPlayer, List.of(new PyrrhicStrike()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(artifact.getId());
        assertThat(blightCreature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Medium AI does not cast Steel Sabotage when no mode has valid targets")
    void doesNotCastSteelSabotageWhenNoValidMode() {
        giveAiPriority();
        giveAiIslands(1);

        harness.setHand(aiPlayer, List.of(new SteelSabotage()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Medium AI does not cast Unbury when neither mode has a legal graveyard target")
    void doesNotCastUnburyWithoutCreatureInGraveyard() {
        giveAiPriority();
        giveAiSwamps(2);
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        harness.setHand(aiPlayer, List.of(new Unbury()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(aiPlayer.getId())).singleElement()
                .isInstanceOf(Unbury.class);
    }

    @Test
    @DisplayName("Medium AI does not cast a spell whose required graveyard target group has no matching card")
    void doesNotCastIndependentGraveyardTargetSpellWithoutRequiredTarget() {
        giveAiPriority();
        giveAiSwamps(6);
        harness.setGraveyard(aiPlayer, List.of(new HolyDay()));
        Card spell = returnCreatureAndDraw();
        harness.setHand(aiPlayer, List.of(spell));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(spell);
    }

    @Test
    @DisplayName("Medium AI chooses the matching card for a spell with a required graveyard target group")
    void castsIndependentGraveyardTargetSpellAtMatchingCard() {
        giveAiPriority();
        giveAiSwamps(6);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(aiPlayer, List.of(new HolyDay(), bears));
        Card spell = returnCreatureAndDraw();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
            assertThat(entry.getTargetCardIds()).containsExactly(bears.getId());
        });
    }

    private static Card returnCreatureAndDraw() {
        CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
        Card spell = new Card();
        spell.setName("Inspired Return");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{4}{B}{B}");
        spell.addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.allOf(
                Subjects.targetGraveyardCards(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly(),
                Subjects.targetGraveyardCards(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)
                        .otherThanEarlierTargets())));
        spell.addSpellEffect(new DrawCardEffect(2));
        return spell;
    }

    @Test
    @CardUsed({KazuulsFury.class, Mountain.class})
    @DisplayName("Medium AI does not cast Kazuul's Fury without a creature to sacrifice")
    void doesNotCastKazuulsFuryWithoutCreature() {
        giveAiPriority();
        harness.forceStep(TurnStep.DRAW);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        KazuulsFury fury = new KazuulsFury();
        harness.setHand(aiPlayer, List.of(fury));
        harness.setLife(human, 2);

        assertThat(ai.prepareModalSpellCast(gd, fury)).isNull();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(fury);
    }

    @Test
    @CardUsed({KazuulsFury.class, KazuulsCliffs.class, GrizzlyBears.class, Mountain.class})
    @DisplayName("Medium AI picks Kazuul's Fury's spell face only with a creature to sacrifice, else its land face")
    void picksKazuulsFuryFaceByItsSacrifice() {
        giveAiPriority();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Mountain());
        }
        KazuulsFury fury = new KazuulsFury();
        harness.setHand(aiPlayer, List.of(fury));

        assertThat(ai.prepareModalSpellCast(gd, fury).modeIndex()).isEqualTo(1);

        harness.addToBattlefield(aiPlayer, new GrizzlyBears());

        assertThat(ai.prepareModalSpellCast(gd, fury).modeIndex()).isZero();
    }

    @Test
    @DisplayName("Medium AI does not cast Shrapnel Blast when its mana needs every artifact it could sacrifice")
    void doesNotSacrificeAPetalShrapnelBlastNeedsForMana() {
        giveAiPriority();
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(human.getId());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        ShrapnelBlast blast = new ShrapnelBlast();
        harness.setHand(aiPlayer, List.of(blast));
        harness.setLife(human, 5);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).hasSize(2);
        assertThat(gd.playerHands.get(aiPlayer.getId())).contains(blast);
    }

    @Test
    @DisplayName("Medium AI casts Shrapnel Blast with two Lotus Petals for mana by sacrificing its other artifact")
    void sacrificesTheArtifactShrapnelBlastNeedsNoManaFrom() {
        giveAiPriority();
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(human.getId());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        harness.addToBattlefield(aiPlayer, new LotusPetal());
        harness.addToBattlefield(aiPlayer, new Ornithopter());
        ShrapnelBlast blast = new ShrapnelBlast();
        harness.setHand(aiPlayer, List.of(blast));
        harness.setLife(human, 5);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(blast.getId()));
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    @DisplayName("Medium AI does not cast a spell returning three target creature cards with only two creature cards in its graveyard")
    void doesNotCastThreeTargetGraveyardReturnWithTwoCreatureCards() {
        giveAiPriority();
        giveAiSwamps(5);
        harness.setGraveyard(aiPlayer, List.of(new GrizzlyBears(), new HolyDay(), new GrizzlyBears()));
        Card spell = returnThreeCreaturesAndDraw();
        harness.setHand(aiPlayer, List.of(spell));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(spell);
    }

    @Test
    @DisplayName("Medium AI casts a spell returning three target creature cards at the three in its graveyard")
    void castsThreeTargetGraveyardReturnAtThreeCreatureCards() {
        giveAiPriority();
        giveAiSwamps(5);
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        GrizzlyBears third = new GrizzlyBears();
        harness.setGraveyard(aiPlayer, List.of(first, new HolyDay(), second, third));
        Card spell = returnThreeCreaturesAndDraw();
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
            assertThat(entry.getTargetCardIds())
                    .containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId());
        });
    }

    private static Card returnThreeCreaturesAndDraw() {
        Card spell = new Card();
        spell.setName("Inspired Waltz");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{4}{B}");
        spell.addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.targetGraveyardCards(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3).exactly()));
        spell.addSpellEffect(new DrawCardEffect(2));
        return spell;
    }

    @Test
    @DisplayName("Medium AI does not cast Victimize without two creature cards in its graveyard")
    void doesNotCastVictimizeWithoutTwoCreatureCardsInGraveyard() {
        giveAiPriority();
        giveAiSwamps(3);
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        Victimize victimize = new Victimize();
        harness.setHand(aiPlayer, List.of(victimize));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(victimize);
    }

    @Test
    @DisplayName("Medium AI does not cast a target-player graveyard X spell without cards")
    void doesNotCastTargetPlayerGraveyardSpellWithoutCardsInTargetGraveyard() {
        giveAiPriority();
        giveAiSwamps(2);
        Card spell = new Card();
        spell.setName("Target-player graveyard X spell");
        spell.setType(CardType.INSTANT);
        spell.setManaCost("{X}{B}");
        spell.addSpellEffect(ExileCardsEffect.cards(Subjects.xTargetCardsFromTargetPlayersGraveyard(null)));
        spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 1));
        harness.setHand(aiPlayer, List.of(spell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(spell);
    }

    @Test
    @DisplayName("Medium AI does not cast Rats' Feast with positive X when graveyards are empty")
    void doesNotCastRatsFeastWithoutGraveyardTargets() {
        giveAiPriority();
        giveAiSwamps(2);
        RatsFeast ratsFeast = new RatsFeast();
        harness.setHand(aiPlayer, List.of(ratsFeast));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(ratsFeast);
    }

    @Test
    @DisplayName("Medium AI gives Torrent of Souls its player alone when no graveyard card can be targeted")
    void choosesTorrentOfSoulsPlayerWithoutGraveyardCard() {
        giveAiPriority();
        TorrentOfSouls torrentOfSouls = new TorrentOfSouls();

        assertThat(ai.targetSelector.chooseMultiTargets(gd, torrentOfSouls, aiPlayer.getId()))
                .containsExactly(human.getId());
    }

    @Test
    @DisplayName("Medium AI limits Finale of Promise graveyard targets to the announced X")
    void castsFinaleOfPromiseWithAffordableGraveyardTargets() {
        giveAiPriority();
        giveAiMountains(4);
        Opportunity tooExpensive = new Opportunity();
        Shock affordable = new Shock();
        harness.setGraveyard(aiPlayer, List.of(tooExpensive, affordable));
        FinaleOfPromise finale = new FinaleOfPromise();
        finale.addSpellEffect(new DrawCardEffect(1));
        harness.setHand(aiPlayer, List.of(finale));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(finale);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetCardIds()).containsExactly(affordable.getId());
    }

    @Test
    @DisplayName("Medium AI skips Steel Sabotage (no valid mode) and casts another available spell")
    void skipsModalSpellAndCastsAlternative() {
        giveAiPriority();
        giveAiPlains(2);

        // Opponent has a creature (Pacifism will be high value)
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        // Steel Sabotage has no valid mode (no artifacts), but Pacifism is castable
        harness.setHand(aiPlayer, List.of(new SteelSabotage(), new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should skip Steel Sabotage and cast Pacifism
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Pacifism");
    }

    @Test
    @DisplayName("Medium AI casts Steel Sabotage to bounce artifact creature on opponent's battlefield")
    void castsSteelSabotageToBounceArtifact() {
        // Set up as opponent's turn, beginning of combat — good timing for REMOVAL instants
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());

        giveAiIslands(1);

        // Artifact creature so bounce evaluator gives positive value (creature score)
        Card artifactCreature = new Card();
        artifactCreature.setName("Test Artifact Creature");
        artifactCreature.setType(CardType.ARTIFACT);
        artifactCreature.setAdditionalTypes(Set.of(CardType.CREATURE));
        artifactCreature.setPower(3);
        artifactCreature.setToughness(3);
        Permanent artifactPerm = new Permanent(artifactCreature);
        gd.playerBattlefields.get(human.getId()).add(artifactPerm);

        harness.setHand(aiPlayer, List.of(new SteelSabotage()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Steel Sabotage");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(artifactPerm.getId());
    }

    @Test
    @DisplayName("Medium AI casts Slagstorm to wipe opponent's creatures")
    void castsSlagstorm() {
        giveAiPriority();
        giveAiMountains(3);

        // Opponent has creatures so board wipe evaluator gives positive value
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new Slagstorm()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Slagstorm");
    }

    // ===== Attack tax handling =====

    @Test
    @DisplayName("Medium AI limits attackers when attack tax is present")
    void limitsAttackersWhenAttackTaxPresent() {
        // Human controls Baird (tax {1} per attacker)
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI has 3 creatures and only 1 Plains
        giveAiPlains(1);
        for (int i = 0; i < 3; i++) {
            Permanent bears = new Permanent(new GrizzlyBears());
            bears.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(bears);
        }

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // At most 1 creature should be attacking (can only afford {1} tax)
        long attackingCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isAttacking)
                .count();
        assertThat(attackingCount).isLessThanOrEqualTo(1);
    }

    // ===== ExileCardsFromGraveyardCost (e.g. Skaab Ruinator) =====

    @Test
    @DisplayName("Medium AI casts Skaab Ruinator when graveyard has 3 creature cards")
    void castsSkaabRuinatorWithThreeCreatures() {
        giveAiPriority();
        giveAiIslands(3); // Skaab Ruinator costs {1}{U}{U}

        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.s.SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Skaab Ruinator");
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).isEmpty();
    }

    @Test
    @DisplayName("Medium AI casts Skaab Ruinator selecting only creatures from mixed graveyard")
    void castsSkaabRuinatorFromMixedGraveyard() {
        giveAiPriority();
        giveAiIslands(3);

        gd.playerGraveyards.get(aiPlayer.getId()).add(new com.github.laxika.magicalvibes.cards.h.HolyDay());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new com.github.laxika.magicalvibes.cards.h.HolyDay());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.s.SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Skaab Ruinator");
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).hasSize(3);
        // Only creatures exiled — 2 non-creatures remain
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId()))
                .allMatch(c -> c.getName().equals("Holy Day"));
    }

    @Test
    @DisplayName("Medium AI exiles only cards matching an ExileX graveyard cost")
    void castsExileXCostFromMixedGraveyard() {
        giveAiPriority();

        Card spell = new Card();
        spell.setName("Mixed Graveyard Spell");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{B}");
        spell.addCastingCost(com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost.x(CardType.CREATURE));
        spell.addSpellEffect(new com.github.laxika.magicalvibes.model.effect.DrawCardEffect(1));

        harness.setGraveyard(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.h.HolyDay(),
                new GrizzlyBears(), new com.github.laxika.magicalvibes.cards.h.HolyDay()));
        harness.setHand(aiPlayer, List.of(spell));
        harness.addMana(aiPlayer, ManaColor.BLACK, 1);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerGraveyards.get(aiPlayer.getId()))
                .extracting(Card::getName)
                .containsExactly("Holy Day", "Holy Day");
    }

    // ===== Entrancing Melody (PermanentManaValueEqualsXPredicate) =====

    @Test
    @DisplayName("Medium AI casts Entrancing Melody with X matching target creature's mana value")
    void castsEntrancingMelodyWithCorrectX() {
        giveAiPriority();
        giveAiIslands(4); // maxX = 4 - 2 (for {U}{U}) = 2

        Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Entrancing Melody");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Medium AI casts Dominate with a target within the announced X")
    void castsDominateWithTargetWithinAnnouncedX() {
        giveAiPriority();
        giveAiIslands(6); // maxX = 3; the target determines X=2

        Permanent tooExpensive = new Permanent(new HillGiant()); // MV=4
        tooExpensive.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(tooExpensive);

        Permanent target = new Permanent(new GrizzlyBears()); // MV=2
        target.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(target);

        Dominate dominate = new Dominate();
        harness.setHand(aiPlayer, List.of(dominate));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(dominate);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getTargetId()).isNotEqualTo(tooExpensive.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Medium AI announces an X greater than the mana value of a target that must have less than X")
    void castsLessThanXSpellWithXAboveTargetManaValue() {
        giveAiPriority();
        harness.addMana(aiPlayer, ManaColor.GREEN, 5); // X of at most 4
        harness.addToBattlefield(human, new HillGiant()); // MV=4, out of reach
        Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears()); // MV=2
        MarchOfBurgeoningLife march = new MarchOfBurgeoningLife();
        // The AI gives the search no value of its own, so the tokens make the spell worth casting.
        march.addSpellEffect(
                CreateTokenEffect.creature("Elf Warrior", 1, 1, CardColor.GREEN, CardSubtype.ELF, CardSubtype.WARRIOR)
                        .withAmount(2));
        harness.setHand(aiPlayer, List.of(march));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(march);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("Medium AI targets only a permanent within reach when its mana value may be at most X")
    void castsMaxXSpellWithTargetWithinAnnouncedX() {
        giveAiPriority();
        // Exiling the target is removal, which the Medium AI casts in the opponent's combat.
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(human.getId());
        harness.addMana(aiPlayer, ManaColor.WHITE, 4); // X of at most 3
        harness.addToBattlefield(human, new HillGiant()); // MV=4, out of reach
        Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears()); // MV=2
        MarchOfOtherworldlyLight march = new MarchOfOtherworldlyLight();
        harness.setHand(aiPlayer, List.of(march));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(march);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Medium AI picks highest affordable mana value target for Entrancing Melody")
    void picksHighestAffordableTargetForEntrancingMelody() {
        giveAiPriority();
        giveAiIslands(4); // maxX = 2

        Permanent vanguard = new Permanent(new EliteVanguard()); // MV=1
        vanguard.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(vanguard);

        Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Medium AI skips Entrancing Melody when target too expensive")
    void skipsEntrancingMelodyWhenTooExpensive() {
        giveAiPriority();
        giveAiIslands(3); // maxX = 1

        Permanent bears = new Permanent(new GrizzlyBears()); // MV=2, unaffordable
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Medium AI lowers X to the largest value whose mana value Void Winnower allows")
    void lowersXBelowEvenManaValueUnderVoidWinnower() {
        giveAiPriority();
        harness.addToBattlefield(human, new VoidWinnower());
        MindSpring mindSpring = new MindSpring();
        // The evaluator scores an X draw before X is chosen; a fixed draw makes the spell worth casting.
        mindSpring.addSpellEffect(new DrawCardEffect(1));
        harness.setHand(aiPlayer, List.of(mindSpring));
        harness.addMana(aiPlayer, ManaColor.BLUE, 6); // X=4 affordable, but mana value 6 is even

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard()).isSameAs(mindSpring);
            assertThat(gd.stack.getFirst().getXValue()).isEqualTo(3);
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Medium AI pays an X-discard additional cost")
    void castsXDiscardSpellWithRequiredDiscardCard() {
        giveAiPriority();
        giveAiIslands(3);
        AetherTide aetherTide = new AetherTide();
        GrizzlyBears discard = new GrizzlyBears();
        harness.addToBattlefield(human, new GrizzlyBears());
        harness.setHand(aiPlayer, List.of(aetherTide, discard));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(aetherTide);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(gd.playerHands.get(aiPlayer.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(aiPlayer.getId()))
                .containsExactly(discard);
    }

    @Test
    @DisplayName("Medium AI supplies all cards for a fixed multi-card discard cost")
    void castsCatharticReunionWithTwoDiscardCards() {
        giveAiPriority();
        giveAiMountains(2);
        CatharticReunion reunion = new CatharticReunion();
        GrizzlyBears firstDiscard = new GrizzlyBears();
        GrizzlyBears secondDiscard = new GrizzlyBears();
        GrizzlyBears remainingCard = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(reunion, firstDiscard, secondDiscard, remainingCard));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(reunion);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId()))
                .containsExactlyInAnyOrder(firstDiscard, secondDiscard);
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(remainingCard);
    }

    @Test
    @DisplayName("Medium AI chooses only discard for an either-or additional cost")
    void castsEitherOrCostSpellByDiscardingWithoutSacrificing() {
        giveAiPriority();
        harness.addMana(aiPlayer, ManaColor.RED, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        Permanent artifact = harness.addToBattlefieldAndReturn(aiPlayer, new HowlingMine());
        Card spell = eitherOrCostCreature();
        GrizzlyBears discardedCard = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(spell, discardedCard));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).containsExactly(discardedCard);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(artifact);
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
    @DisplayName("Medium AI caps X at the number of players")
    void capsXAtTheNumberOfPlayers() {
        giveAiPriority();
        giveAiIslands(5);
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);
        EntrancingMelody capped = new EntrancingMelody();
        capped.setXValueCap(new PlayersInGame());
        harness.setHand(aiPlayer, List.of(capped));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(capped);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    // ===== X value cap handling =====

    @Test
    @DisplayName("Medium AI respects a binding X value cap instead of attempting an illegal cast")
    void respectsBindingXValueCap() {
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            giveAiPriority();
            giveAiIslands(4); // 4U total; {X}{U}{U} -> maxX = 2 on mana alone

            Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
            bears.setSummoningSick(false);
            gd.playerBattlefields.get(human.getId()).add(bears);

            // Hypothetical "X can't be greater than the number of snow lands you control" (the
            // shape Winter's Chill uses). The AI controls plain Islands, so the cap is 0.
            EntrancingMelody capped = new EntrancingMelody();
            capped.setXValueCap(new PermanentCount(
                    new PermanentHasSupertypePredicate(CardSupertype.SNOW), CountScope.CONTROLLER));
            harness.setHand(aiPlayer, List.of(capped));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            // The spell is uncastable either way, so an empty stack proves nothing on its own.
            // What the clamp changes is whether the AI ANNOUNCES an illegal X=2 and has
            // SpellCastingService reject it ("X can't be greater than 0"), burning its priority.
            // That rejection surfaces as a "PlayCard failed silently" legality disagreement.
            assertThat(watcher.drainFailures()).isEmpty();
            assertThat(gd.stack).isEmpty();
        } finally {
            watcher.uninstall();
        }
    }

    @Test
    @DisplayName("Medium AI still casts when the X value cap is not binding")
    void castsWhenXValueCapNotBinding() {
        giveAiPriority();
        giveAiIslands(4); // maxX = 2

        Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        // Cap counts lands you control (4) — above the affordable X, so it must not restrict.
        EntrancingMelody capped = new EntrancingMelody();
        capped.setXValueCap(new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER));
        harness.setHand(aiPlayer, List.of(capped));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    // ===== X-spell cost modifier handling =====

    @Test
    @DisplayName("Medium AI skips Entrancing Melody when cost modifier makes only target unaffordable")
    void skipsEntrancingMelodyWhenCostModifierMakesTargetUnaffordable() {
        giveAiPriority();
        giveAiIslands(4); // 4U total; Entrancing Melody {X}{U}{U} → without modifier maxX=2

        // Thalia on opponent's battlefield: +1 cost → maxX=1
        Permanent thalia = new Permanent(new com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben());
        thalia.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(thalia);

        // MV=2 creature — needs X=2 but maxX=1 with Thalia → unaffordable
        Permanent bears = new Permanent(new GrizzlyBears()); // MV=2
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Without the fix, AI would compute maxX=2 (ignoring modifier) and try to steal Bears,
        // which would fail server-side validation. With the fix, AI sees maxX=1 and skips.
        assertThat(gd.stack).isEmpty();
    }

    // ===== Forced attack (Trove of Temptation) =====

    @Test
    @DisplayName("Medium AI chooses a legal attacker when forced and the first candidate is restricted")
    void attacksWithAtLeastOneWhenForcedByTroveOfTemptation() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();

        // Opponent controls Trove of Temptation
        Permanent trove = new Permanent(new TroveOfTemptation());
        trove.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(trove);

        Permanent conscripts = new Permanent(new OrcishConscripts());
        conscripts.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(conscripts);

        // AI has a 2/2 creature and opponent has a 4/4 — simulator would normally skip attacking
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // AI must attack with at least one creature despite the unfavorable board
        long attackingCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isAttacking)
                .count();
        assertThat(attackingCount).isGreaterThanOrEqualTo(1);
        assertThat(conscripts.isAttacking()).isFalse();
        assertThat(bears.isAttacking()).isTrue();
    }

    @Test
    @CardUsed({OrcishConscripts.class, TroveOfTemptation.class})
    @DisplayName("Medium AI attacks with nothing at once when an attack is required but the restrictions let none be made")
    void attacksWithNothingWhenNoRequiredAttackIsPossible() {
        harness.addToBattlefield(human, new TroveOfTemptation());
        harness.addToBattlefieldAndReturn(aiPlayer, new OrcishConscripts()).setSummoningSick(false);
        harness.addToBattlefieldAndReturn(aiPlayer, new OrcishConscripts()).setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gd));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isAttacking);
    }

    // ===== Targeting tax handling =====

    @Test
    @DisplayName("Medium AI does not cast Pacifism when targeting tax makes it unaffordable")
    void doesNotCastPacifismWhenTargetingTaxMakesUnaffordable() {
        giveAiPriority();
        giveAiPlains(2); // Only 2 mana — Pacifism costs {1}{W} but Kopala adds {2}

        Permanent kopala = new Permanent(new com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves());
        kopala.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(kopala);

        harness.setHand(aiPlayer, List.of(new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT cast — can't afford {1}{W} + {2} tax = 4 mana with only 2 Plains
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                .allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({Pacifism.class, TerrorOfThePeaks.class})
    @DisplayName("Medium AI does not cast at a creature whose targeting life cost it can't pay, and does once it can")
    void castsAtTerrorOfThePeaksOnlyWithTheLifeForIt() {
        giveAiPriority();
        giveAiPlains(2);
        harness.addToBattlefield(human, new TerrorOfThePeaks());
        Pacifism pacifism = new Pacifism();
        harness.setHand(aiPlayer, List.of(pacifism));
        harness.setLife(aiPlayer, 2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(pacifism);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isTapped);

        harness.setLife(aiPlayer, 20);
        harness.clearPriorityPassed();
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == pacifism);
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Medium AI casts Pacifism when it can afford targeting tax")
    void castsPacifismWhenCanAffordTargetingTax() {
        giveAiPriority();
        giveAiPlains(4); // 4 mana — enough for {1}{W} + {2} tax

        Permanent kopala = new Permanent(new com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves());
        kopala.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(kopala);

        harness.setHand(aiPlayer, List.of(new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Pacifism");
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                .allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Medium AI leaves mana untapped when its chosen target adds an unaffordable surcharge")
    void leavesManaUntappedWhenChosenTargetAddsOwnSurcharge() {
        giveAiPriority();
        giveAiPlains(3);

        Card relicCard = new Card();
        relicCard.setName("Relic");
        relicCard.setType(CardType.ARTIFACT);
        harness.addToBattlefield(human, relicCard);
        harness.addToBattlefield(human, new SerraAngel());
        VanishIntoEternity vanish = new VanishIntoEternity();
        harness.setHand(aiPlayer, List.of(vanish));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(vanish);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                .allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @DisplayName("Medium AI does not cast instant when targeting tax makes it unaffordable")
    void doesNotCastInstantWhenTargetingTaxMakesUnaffordable() {
        // Set up as opponent's turn, beginning of combat — good timing for REMOVAL instants
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(human.getId());

        giveAiMountains(1); // Only 1 mana — Lightning Bolt costs {R} but Kopala adds {2}

        Permanent kopala = new Permanent(new com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves());
        kopala.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(kopala);

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.l.LightningBolt()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should NOT cast — can't afford {R} + {2} tax = 3 mana with only 1 Mountain
        assertThat(gd.stack).isEmpty();
    }


    @Test
    @DisplayName("Medium AI pays Defiler of Vigor's 2 life when only the reduced cost is affordable")
    void paysDefilerLifeWhenOnlyTheReducedCostIsAffordable() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new DefilerOfVigor());
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
        forest.setSummoningSick(false);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(bears));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == bears);
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(18);
        assertThat(forest.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Medium AI at 2 life pays Defiler of Vigor's mana instead of its life")
    void paysDefilerManaWhenLifeWouldDropToZero() {
        giveAiPriority();
        harness.setLife(aiPlayer, 2);
        harness.addToBattlefield(aiPlayer, new DefilerOfVigor());
        List<Permanent> forests = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
            forest.setSummoningSick(false);
            forests.add(forest);
        }
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(bears));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == bears);
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(2);
        assertThat(forests).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Medium AI chooses its greatest-power creature for Close Encounter's additional cost")
    void castsCloseEncounterChoosingGreatestPowerCreature() {
        harness.forceActivePlayer(human);
        // Damage to a target creature is removal, which the Medium AI casts in the opponent's combat.
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(human.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        for (int i = 0; i < 2; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(forest);
        }
        harness.addToBattlefield(aiPlayer, new GrizzlyBears());
        harness.addToBattlefield(aiPlayer, new AirElemental());
        Permanent target = harness.addToBattlefieldAndReturn(human, new HillGiant());
        CloseEncounter closeEncounter = new CloseEncounter();
        harness.setHand(aiPlayer, List.of(closeEncounter));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(closeEncounter);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(target);
        assertThat(gd.playerGraveyards.get(human.getId())).anyMatch(card -> card == target.getCard());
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
    @DisplayName("Medium AI casts Sheer Drop for its mana cost without choosing awaken's land target")
    void castsSheerDropWithoutAwakenLandTarget() {
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Plains()).setSummoningSick(false);
        }
        Permanent angel = harness.addToBattlefieldAndReturn(human, new SerraAngel());
        angel.tap();
        SheerDrop sheerDrop = new SheerDrop();
        harness.setHand(aiPlayer, List.of(sheerDrop));
        giveAiPriority();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(sheerDrop);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(angel.getId());
        assertThat(gd.stack.getFirst().isAlternateCost()).isFalse();
    }

    @Test
    @DisplayName("Medium AI casts Planar Outburst for its mana cost with no target, not awaken's land target")
    void castsPlanarOutburstWithoutAwakenLandTarget() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Plains()).setSummoningSick(false);
        }
        Permanent angel = harness.addToBattlefieldAndReturn(human, new SerraAngel());
        Permanent bears = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        PlanarOutburst outburst = new PlanarOutburst();
        harness.setHand(aiPlayer, List.of(outburst));
        giveAiPriority();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(outburst);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds()).isEmpty();
        assertThat(gd.stack.getFirst().isAlternateCost()).isFalse();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(angel, bears);
    }

    @Test
    @DisplayName("Medium AI casts a Longstalk Brawl it values without the gift, choosing both creatures that fight")
    void castsLongstalkBrawlWithBothTargetsWithoutGift() {
        harness.addToBattlefield(aiPlayer, new Forest());
        Permanent giant = harness.addToBattlefieldAndReturn(aiPlayer, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        LongstalkBrawl brawl = new LongstalkBrawl();
        harness.setHand(aiPlayer, List.of(brawl));
        giveAiPriority();
        // The spell evaluator values a fight at nothing, so the score is pinned to reach the cast itself.
        MediumAiDecisionEngine fightingAi = new MediumAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService()) {
            @Override
            protected double scoreCast(GameData gameData, Card card) {
                return 1;
            }
        };

        fightingAi.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(brawl);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(giant.getId(), bears.getId());

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(bears);
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Medium AI casts Wildfire Howl with no target, not the any-target only a promised gift allows")
    void castsWildfireHowlWithoutGiftOnlyTarget() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Mountain()).setSummoningSick(false);
        }
        Permanent firstBears = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        Permanent secondBears = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        WildfireHowl howl = new WildfireHowl();
        harness.setHand(aiPlayer, List.of(howl));
        giveAiPriority();
        int opponentLife = gd.getLife(human.getId());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(howl);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds()).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(firstBears, secondBears);
        assertThat(gd.getLife(human.getId())).isEqualTo(opponentLife);
    }

    @Test
    @DisplayName("Medium AI casts Grafted Growth on its own land without its ETB trigger's creature target")
    void castsGraftedGrowthWithOnlyItsEnchantTarget() {
        harness.addToBattlefield(human, new Forest());
        // The spell evaluator values this Aura only against an opposing creature, as in the fuzz game that found this.
        harness.addToBattlefield(human, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears()).setSummoningSick(false);
        List<UUID> ownForestIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
            forest.setSummoningSick(false);
            ownForestIds.add(forest.getId());
        }
        GraftedGrowth graftedGrowth = new GraftedGrowth();
        harness.setHand(aiPlayer, List.of(graftedGrowth));
        giveAiPriority();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(graftedGrowth);
            assertThat(entry.getTargetId()).isIn(ownForestIds);
            assertThat(entry.getTargetIds()).isNullOrEmpty();
        });
    }

    @Test
    @CardUsed({SoaringStoneglider.class, Plains.class, Island.class, GrizzlyBears.class})
    @DisplayName("Medium AI exiles two graveyard cards for Soaring Stoneglider when its lands cover only {2}{W}")
    void castsSoaringStonegliderByExilingGraveyardCards() {
        giveAiPriority();
        giveAiRealPlains(3);
        Card first = new Island();
        Card second = new GrizzlyBears();
        harness.setGraveyard(aiPlayer, List.of(first, second));
        SoaringStoneglider stoneglider = new SoaringStoneglider();
        harness.setHand(aiPlayer, List.of(stoneglider));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == stoneglider);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @CardUsed({SoaringStoneglider.class, Island.class})
    @DisplayName("Medium AI pays {1}{W} from its pool for Soaring Stoneglider when its graveyard holds fewer than two cards")
    void castsSoaringStonegliderByPayingManaAlternative() {
        giveAiPriority();
        harness.addMana(aiPlayer, ManaColor.WHITE, 2);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 3);
        Card lone = new Island();
        harness.setGraveyard(aiPlayer, List.of(lone));
        SoaringStoneglider stoneglider = new SoaringStoneglider();
        harness.setHand(aiPlayer, List.of(stoneglider));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == stoneglider);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).containsExactly(lone);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({StormtideLeviathan.class, Mountain.class, AlphaMyr.class})
    @DisplayName("Medium AI casts a {2} creature off two Mountains that are also Islands, but can't afford it off one")
    void countsALandWithTwoBasicLandTypesAsOneMana() {
        giveAiPriority();
        harness.addToBattlefield(human, new StormtideLeviathan());
        harness.addToBattlefield(aiPlayer, new Mountain());
        AlphaMyr myr = new AlphaMyr();
        harness.setHand(aiPlayer, List.of(myr));

        assertThat(ai.isSpellCastable(gd, myr, ai.manaManager.buildVirtualManaPool(gd, aiPlayer.getId())))
                .isFalse();

        harness.addToBattlefield(aiPlayer, new Mountain());
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == myr);
    }

    private void giveAiRealPlains(int count) {
        for (int i = 0; i < count; i++) {
            Permanent plains = new Permanent(new Plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(plains);
        }
    }

    @Test
    @CardUsed({PorcelainLegionnaire.class, Forest.class})
    @DisplayName("Medium AI begins a Phyrexian mana spell only when it can pay it without its last life")
    void castsPhyrexianManaSpellOnlyWithLifeToSpare() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.addToBattlefield(aiPlayer, new Forest());
        PorcelainLegionnaire legionnaire = new PorcelainLegionnaire();
        harness.setHand(aiPlayer, List.of(legionnaire));

        for (int life : new int[]{1, 2}) {
            harness.setLife(aiPlayer, life);
            assertThat(ai.isSpellCastable(gd, legionnaire,
                    ai.manaManager.buildVirtualManaPool(gd, aiPlayer.getId()))).as("at %d life", life).isFalse();
        }

        harness.setLife(aiPlayer, 3);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == legionnaire);
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed({BondOfAgony.class, Swamp.class, TreasonousOgre.class})
    @DisplayName("Medium AI's greatest X leaves the life Bond of Agony's X takes beside Treasonous Ogre's mana")
    void greatestXLeavesLifeForBondOfAgony() {
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new TreasonousOgre());
        BondOfAgony bond = new BondOfAgony();
        harness.setHand(aiPlayer, List.of(bond));

        harness.setLife(aiPlayer, 9);
        assertThat(ai.greatestX(gd, bond, Zone.HAND, null, List.of())).isEqualTo(2);

        harness.setLife(aiPlayer, 8);
        assertThat(ai.greatestX(gd, bond, Zone.HAND, null, List.of())).isEqualTo(1);
    }

    @Test
    @CardUsed({CorrosiveGale.class, Forest.class})
    @DisplayName("Medium AI's greatest X leaves mana for the Phyrexian symbol it has no life to spare for")
    void greatestXLeavesManaForPhyrexianSymbol() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        CorrosiveGale gale = new CorrosiveGale();
        harness.setHand(aiPlayer, List.of(gale));

        harness.setLife(aiPlayer, 2);
        assertThat(ai.greatestX(gd, gale, Zone.HAND, null, List.of())).isEqualTo(2);

        harness.setLife(aiPlayer, 3);
        assertThat(ai.greatestX(gd, gale, Zone.HAND, null, List.of())).isEqualTo(3);
    }

    @Test
    @CardUsed({UlalekFusedAtrocity.class, CovetedJewel.class, Forest.class, Swamp.class, Island.class, Mountain.class})
    @DisplayName("Medium AI begins a five-color spell only when three mana of any one color leaves no color short")
    void countsManaOfAnyOneColorAsOneColor() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new CovetedJewel());
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Swamp());
        UlalekFusedAtrocity ulalek = new UlalekFusedAtrocity();
        harness.setHand(aiPlayer, List.of(ulalek));

        assertThat(ai.isSpellCastable(gd, ulalek,
                ai.manaManager.buildVirtualManaPool(gd, aiPlayer.getId()))).isFalse();

        harness.addToBattlefield(aiPlayer, new Island());
        harness.addToBattlefield(aiPlayer, new Mountain());
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == ulalek);
    }

    @Test
    @CardUsed({ConsumeSpirit.class, TalismanOfIndulgence.class, Swamp.class, Forest.class})
    @DisplayName("Medium AI taps a source of several colors for the color a restricted X needs")
    void tapsSourceOfSeveralColorsForRestrictedX() {
        giveAiPriority();
        harness.addToBattlefield(aiPlayer, new TalismanOfIndulgence());
        harness.addToBattlefield(aiPlayer, new Forest());
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Swamp());
        ConsumeSpirit consumeSpirit = new ConsumeSpirit();
        harness.setHand(aiPlayer, List.of(consumeSpirit));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == consumeSpirit && entry.getXValue() == 2);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({SublimeEpiphany.class, StandardBearer.class, HillGiant.class, Island.class})
    @DisplayName("Medium AI targets an opponent's Flagbearer with the mode it picks for a modal spell")
    void targetsFlagbearerWithModalSpell() {
        giveAiPriority();
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(human.getId());
        harness.addToBattlefield(human, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(human, new StandardBearer());
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        SublimeEpiphany epiphany = new SublimeEpiphany();
        harness.setHand(aiPlayer, List.of(epiphany));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(epiphany.getId());
            assertThat(entry.getTargetId()).isEqualTo(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({Terminate.class, StandardBearer.class, HillGiant.class, Swamp.class, Mountain.class})
    @DisplayName("Medium AI aims removal at an opponent's Flagbearer rather than at a greater threat")
    void targetsFlagbearerWithSingleTargetRemoval() {
        giveAiPriority();
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(human.getId());
        harness.addToBattlefield(human, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(human, new StandardBearer());
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Mountain());
        Terminate terminate = new Terminate();
        harness.setHand(aiPlayer, List.of(terminate));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(terminate);
            assertThat(entry.getTargetId()).isEqualTo(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({RecklessSpite.class, StandardBearer.class, HillGiant.class, AvatarOfMight.class, Swamp.class})
    @DisplayName("Medium AI makes an opponent's Flagbearer one of a multi-target spell's targets")
    void targetsFlagbearerWithMultiTargetSpell() {
        giveAiPriority();
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(human.getId());
        harness.addToBattlefield(human, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(human, new StandardBearer());
        Permanent threat = harness.addToBattlefieldAndReturn(human, new AvatarOfMight());
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Swamp());
        RecklessSpite recklessSpite = new RecklessSpite();
        harness.setHand(aiPlayer, List.of(recklessSpite));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(recklessSpite);
            assertThat(entry.getTargetIds()).containsExactly(flagbearer.getId(), threat.getId());
        });
    }

    @Test
    @CardUsed({LeylineTyrant.class, Forest.class, Mountain.class})
    @DisplayName("Medium AI pays \"any amount of {R}\" with its red mana only, leaving other mana alone")
    void paysAnyAmountOfRedWithRedManaOnly() {
        giveAiPriority();
        gd.status = GameStatus.RUNNING;
        harness.setHand(aiPlayer, List.of());
        harness.setHand(human, List.of());
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
        Permanent firstMountain = harness.addToBattlefieldAndReturn(aiPlayer, new Mountain());
        Permanent secondMountain = harness.addToBattlefieldAndReturn(aiPlayer, new Mountain());
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        Permanent tyrant = harness.addToBattlefieldAndReturn(aiPlayer, new LeylineTyrant());
        tyrant.setMarkedDamage(5);
        harness.runStateBasedActions();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
        assertThat(forest.isTapped()).isFalse();
        assertThat(firstMountain.isTapped()).isTrue();
        assertThat(secondMountain.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @CardUsed({WaxmaneBaku.class, GrizzlyBears.class})
    @DisplayName("Medium AI removes one ki counter for the one creature it targeted with Waxmane Baku")
    void announcesAsManyTargetsAsXForWaxmaneBaku() {
        giveAiPriority();
        harness.setHand(aiPlayer, List.of());
        harness.setHand(human, List.of());
        Permanent baku = harness.addToBattlefieldAndReturn(aiPlayer, new WaxmaneBaku());
        baku.setCounterCount(CounterType.KI, 2);
        Permanent bears = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);
        int bakuIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(baku);
        harness.activateAbility(aiPlayer, bakuIndex, null, bears.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).hasSize(1);
        assertThat(baku.getCounterCount(CounterType.KI)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @CardUsed({TheColossalDreadmaw.class, ColossalDreadmaw.class, Splinterfright.class, Forest.class})
    @DisplayName("Medium AI casts a creature as itself when it can't pay to cast it as Colossal Dreadmaw")
    void castsCreatureAsItselfWithTheColossalDreadmaw() {
        giveAiPriority();
        harness.setHand(human, List.of());
        harness.setHand(aiPlayer, List.of(new Splinterfright()));
        Permanent source = harness.addToBattlefieldAndReturn(aiPlayer, new TheColossalDreadmaw());
        source.tap();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement()
                .satisfies(spell -> assertThat(spell.getCard().getName()).isEqualTo("Splinterfright"));
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof Forest && permanent.isTapped())).hasSize(3);
    }

    @Test
    @CardUsed({DiamondLion.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Medium AI doesn't count on Diamond Lion's mana, which can't be made while casting, for a creature in hand")
    void doesNotCountInstantSpeedManaForSpell() {
        giveAiPriority();
        harness.setHand(human, List.of());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(bears));
        Permanent lion = harness.addToBattlefieldAndReturn(aiPlayer, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent forest = harness.addToBattlefieldAndReturn(aiPlayer, new Forest());

        assertThat(ai.buildSpellCastingPlan(gd, 0, null, false)).isNull();
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(bears);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(lion, forest);
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @CardUsed({NilsDisciplineEnforcer.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Medium AI holds back a creature with a counter when it can't pay Nils, Discipline Enforcer's tax")
    void holdsBackCounteredCreatureWhenNilsTaxIsUnaffordable() {
        Permanent nils = harness.addToBattlefieldAndReturn(human, new NilsDisciplineEnforcer());
        nils.tap();
        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), attacker.getId())).isFalse();
    }

    @Test
    @CardUsed({NilsDisciplineEnforcer.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Medium AI pays Nils, Discipline Enforcer's tax of one mana for each counter on the attacker")
    void paysNilsTaxForEachCounterOnAttacker() {
        Permanent nils = harness.addToBattlefieldAndReturn(human, new NilsDisciplineEnforcer());
        nils.tap();
        Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(aiPlayer, new Forest());
        }
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), attacker.getId())).isTrue();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof Forest && permanent.isTapped())).hasSize(2);
    }

    @Test
    @CardUsed({SpoilsOfWar.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("Medium AI holds Spoils of War when it can't pay for the X its text defines")
    void holdsSpoilsOfWarWhenDefinedXIsUnaffordable() {
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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

        assertThat(engine.buildSpellCastingPlan(game, 0, null, false)).isNull();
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
    @DisplayName("Medium AI plans and casts Spoils of War for exactly the X its text defines, whatever more it could pay")
    void castsSpoilsOfWarForDefinedX() {
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
            // Medium gives the counters no score of their own, so the plan is made and cast directly.
            var plan = engine.buildSpellCastingPlan(game, 0, null, false);
            assertThat(plan).isNotNull();
            assertThat(plan.xValue()).isEqualTo(3);
            assertThat(engine.executeSpellCast(game, plan, "AI (Medium)")).isTrue();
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
    @DisplayName("Medium AI taps its creatures and artifacts once each for a waterbend cost and improvise")
    void waterbendsBesideImprovise() {
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
            assertThat(engine.executeSpellCast(game, plan, "AI (Medium)")).isTrue();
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
    @DisplayName("Medium AI doesn't begin a waterbend cast payable only by tapping an artifact for improvise too")
    void holdsWaterbendSpellPayableOnlyByTappingArtifactTwice() {
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
    @DisplayName("Medium AI waterbends for the greatest X it can pay, counting an animated Forest only once")
    void waterbendsWithoutCountingAnimatedForestTwice() {
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
            assertThat(engine.executeSpellCast(game, plan, "AI (Medium)")).isTrue();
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
    @DisplayName("Medium AI announces no more X than its sources of the colors that may pay X can make")
    void announcesRestrictedXWithinItsColoredSources() {
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
            assertThat(engine.executeSpellCast(game, plan, "AI (Medium)")).isTrue();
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
    @DisplayName("Medium AI casting a one-target-per-player spell for free targets one permanent of each player")
    void freeCastTargetsOnePermanentOfEachPlayer() {
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
    @DisplayName("Medium AI chooses no mode for Hullbreaker Horror when it could only return its own permanents")
    void declinesHullbreakerHorrorModeThatOnlyHitsItself() {
        Player opponent = human;
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
    @DisplayName("Medium AI returns an opponent's permanent with Hullbreaker Horror, not its own")
    void returnsOpponentsPermanentWithHullbreakerHorror() {
        Player opponent = human;
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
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
    @DisplayName("Medium AI lowers X when the spell's mana value at a greater X would leave too few legal targets")
    void lowersXOfXTargetSpellForProtectionFromManaValue() {
        Player opponent = human;
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
        Permanent hawk = harness.addToBattlefieldAndReturn(opponent, new SuntailHawk());
        Permanent skulk = harness.addToBattlefieldAndReturn(opponent, new MistmeadowSkulk());
        WinterBlast blast = new WinterBlast();
        harness.setHand(caster, List.of(blast));
        harness.addMana(caster, ManaColor.GREEN, 3); // X=2 affordable, but mana value 3 can't target the Skulk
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
        assertThat(game.stack).hasSize(1);
        assertThat(game.stack.getFirst().getCard()).isSameAs(blast);
        assertThat(game.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(game.stack.getFirst().getTargetId()).isIn(hawk.getId(), skulk.getId());
    }

    @Test
    @CardUsed({Blaze.class, MistmeadowSkulk.class})
    @DisplayName("Medium AI plans an X whose mana value the chosen target has no protection from")
    void lowersXOfSingleTargetSpellForProtectionFromManaValue() {
        Player opponent = human;
        Player caster = aiPlayer;
        GameData game = gd;
        MediumAiDecisionEngine engine = ai;
        Permanent skulk = harness.addToBattlefieldAndReturn(opponent, new MistmeadowSkulk());
        skulk.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(caster, List.of(new Blaze()));
        harness.addMana(caster, ManaColor.RED, 4); // X=3 affordable, but only X=1 can target the Skulk
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        AiDecisionEngine.SpellCastingPlan plan = engine.buildSpellCastingPlan(game, 0, skulk.getId(), true);

        assertThat(plan).isNotNull();
        assertThat(plan.targetId()).isEqualTo(skulk.getId());
        assertThat(plan.xValue()).isEqualTo(1);
    }

    @Test
    @CardUsed({EnclaveElite.class, Forest.class, GlacialWall.class, Island.class, PhyrexianAltar.class,
            Terminate.class, TreasureKeeper.class})
    @DisplayName("Medium AI casts a free spell unkicked when only a creature it keeps could pay the multikicker")
    void castsAFreeSpellUnkickedWhenItWontPay() {
        FreeMultikickerCast.assertKicked(harness, ai, aiPlayer, human, 1, 0);
    }

    @Test
    @CardUsed({EnclaveElite.class, Forest.class, GlacialWall.class, Island.class, PhyrexianAltar.class,
            Terminate.class, TreasureKeeper.class})
    @DisplayName("Medium AI kicks a free spell as often as its lands pay for")
    void kicksAFreeSpellAsOftenAsItPays() {
        FreeMultikickerCast.assertKicked(harness, ai, aiPlayer, human, 4, 2);
    }
}
