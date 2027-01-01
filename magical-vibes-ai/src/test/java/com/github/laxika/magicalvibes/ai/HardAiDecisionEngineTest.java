package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.t.TreasureKeeper;
import com.github.laxika.magicalvibes.cards.p.PhyrexianAltar;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.cards.e.EnclaveElite;
import com.github.laxika.magicalvibes.cards.t.TerrorOfThePeaks;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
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
import com.github.laxika.magicalvibes.cards.s.SinisterWaltz;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.cards.t.ThwartTheGrave;
import com.github.laxika.magicalvibes.cards.m.MarchOfOtherworldlyLight;
import com.github.laxika.magicalvibes.cards.m.MarchOfBurgeoningLife;
import com.github.laxika.magicalvibes.cards.v.VectisGloves;
import com.github.laxika.magicalvibes.cards.d.DiamondLion;
import com.github.laxika.magicalvibes.model.effect.CanBlockAnyNumberOfCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MaximumCombatCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachAttackingCreatureEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.cards.c.CandelabraOfTawnos;
import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.l.LeylineTyrant;
import com.github.laxika.magicalvibes.cards.l.LongstalkBrawl;
import com.github.laxika.magicalvibes.cards.s.Splinterfright;
import com.github.laxika.magicalvibes.cards.t.Terminate;
import com.github.laxika.magicalvibes.cards.s.StandardBearer;
import com.github.laxika.magicalvibes.cards.s.SublimeEpiphany;
import com.github.laxika.magicalvibes.ai.cost.CostValuation;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.k.KazanduValley;
import com.github.laxika.magicalvibes.cards.s.SpikefieldHazard;
import com.github.laxika.magicalvibes.cards.t.TalismanOfIndulgence;
import com.github.laxika.magicalvibes.cards.c.ConsumeSpirit;
import com.github.laxika.magicalvibes.cards.t.TheColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.u.UlalekFusedAtrocity;
import com.github.laxika.magicalvibes.cards.c.CovetedJewel;
import com.github.laxika.magicalvibes.cards.p.PorcelainLegionnaire;
import com.github.laxika.magicalvibes.cards.p.PelakkaPredation;
import com.github.laxika.magicalvibes.cards.o.ObeliskOfEsper;
import com.github.laxika.magicalvibes.cards.f.FenHauler;
import com.github.laxika.magicalvibes.cards.c.CloseEncounter;
import com.github.laxika.magicalvibes.cards.w.WaxmaneBaku;
import com.github.laxika.magicalvibes.model.condition.ControlledCommanderAsCast;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;

import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.c.CloudsLimitBreak;
import com.github.laxika.magicalvibes.cards.g.GraftedGrowth;
import com.github.laxika.magicalvibes.cards.t.TroveOfTemptation;
import com.github.laxika.magicalvibes.cards.t.Tromokratis;
import com.github.laxika.magicalvibes.cards.t.TolarianScholar;
import com.github.laxika.magicalvibes.cards.t.ToralfGodOfFury;
import com.github.laxika.magicalvibes.cards.t.TorgaarFamineIncarnate;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.ArmoredPegasus;
import com.github.laxika.magicalvibes.cards.a.AlphaAuthority;
import com.github.laxika.magicalvibes.cards.a.ArchangelOfTithes;
import com.github.laxika.magicalvibes.cards.a.AjanisResponse;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.b.BairdStewardOfArgive;
import com.github.laxika.magicalvibes.cards.b.BasalThrull;
import com.github.laxika.magicalvibes.cards.b.Blight;
import com.github.laxika.magicalvibes.cards.b.BlindingBeam;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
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
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.e.EkunduCyclops;
import com.github.laxika.magicalvibes.cards.e.Errantry;
import com.github.laxika.magicalvibes.cards.e.Evangelize;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.f.FaithOfTheDevoted;
import com.github.laxika.magicalvibes.cards.f.FinaleOfPromise;
import com.github.laxika.magicalvibes.cards.f.FitOfRage;
import com.github.laxika.magicalvibes.cards.d.DefilerOfVigor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HootingMandrills;
import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.cards.g.GhostlyPrison;
import com.github.laxika.magicalvibes.cards.g.Galvanoth;
import com.github.laxika.magicalvibes.cards.g.GuffRewritesHistory;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.Hipparion;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.h.HollowWarrior;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.m.MerfolkOfThePearlTrident;
import com.github.laxika.magicalvibes.cards.m.Mindslaver;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.l.LivingInferno;
import com.github.laxika.magicalvibes.cards.r.RatsFeast;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.m.MindSpring;
import com.github.laxika.magicalvibes.cards.v.VoidWinnower;
import com.github.laxika.magicalvibes.cards.s.SaidDone;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.IslandSanctuary;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.j.JwariDisruption;
import com.github.laxika.magicalvibes.cards.k.KuldothaRebirth;
import com.github.laxika.magicalvibes.cards.k.KjeldoranRoyalGuard;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.Lure;
import com.github.laxika.magicalvibes.cards.k.KolaghansCommand;
import com.github.laxika.magicalvibes.cards.m.MishrasCommand;
import com.github.laxika.magicalvibes.cards.c.CharixTheRagingIsle;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.n.Nekrataal;
import com.github.laxika.magicalvibes.cards.n.NovaPentacle;
import com.github.laxika.magicalvibes.cards.o.OrcishConscripts;
import com.github.laxika.magicalvibes.cards.o.OverlaidTerrain;
import com.github.laxika.magicalvibes.cards.o.Okk;
import com.github.laxika.magicalvibes.cards.o.OpenTheWay;
import com.github.laxika.magicalvibes.cards.o.Opportunity;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PlanarOutburst;
import com.github.laxika.magicalvibes.cards.w.WildfireHowl;
import com.github.laxika.magicalvibes.cards.s.SoaringStoneglider;
import com.github.laxika.magicalvibes.cards.p.Pyrokinesis;
import com.github.laxika.magicalvibes.cards.p.PrimitiveJustice;
import com.github.laxika.magicalvibes.cards.p.PhyrexianPurge;
import com.github.laxika.magicalvibes.cards.p.PyrrhicStrike;
import com.github.laxika.magicalvibes.cards.r.ReignOfChaos;
import com.github.laxika.magicalvibes.cards.r.Ramroller;
import com.github.laxika.magicalvibes.cards.r.RiskFactor;
import com.github.laxika.magicalvibes.cards.s.Slagstorm;
import com.github.laxika.magicalvibes.cards.s.SmiteTheMonstrous;
import com.github.laxika.magicalvibes.cards.s.SteelSabotage;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.SheerDrop;
import com.github.laxika.magicalvibes.cards.s.SelectiveSnare;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.s.SufferThePast;
import com.github.laxika.magicalvibes.cards.t.TorrentOfSouls;
import com.github.laxika.magicalvibes.cards.u.Unbury;
import com.github.laxika.magicalvibes.cards.u.UrgentNecropsy;
import com.github.laxika.magicalvibes.cards.v.VanishIntoEternity;
import com.github.laxika.magicalvibes.cards.v.Victimize;
import com.github.laxika.magicalvibes.cards.v.Vivisection;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.service.cast.CastOption;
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
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;

@Tag("scryfall")
class HardAiDecisionEngineTest extends HardAiDecisionEngineTestSupport {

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
    @DisplayName("Hard AI does not cast a main face whose cast condition fails even though its Adventure is castable")
    void doesNotCastMainFaceWhoseCastConditionFails() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 4);
        Card gated = creatureGatedAdventureCard();
        harness.setHand(player1, List.of(gated));
        HardAiDecisionEngine ai = createHardAi(player1);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(gated);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.priorityPassedBy).containsExactly(player1.getId());
    }

    @Test
    @CardUsed({OverlaidTerrain.class, DampingSphere.class, Forest.class, Plains.class, ArmoredPegasus.class})
    @DisplayName("Hard AI plans a land's granted two-mana ability as the single {C} Damping Sphere makes it")
    void plansGrantedTwoManaLandAbilityUnderDampingSphere() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new OverlaidTerrain());
        harness.addToBattlefield(player2, new DampingSphere());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        forest.setSummoningSick(false);
        plains.setSummoningSick(false);
        Card spell = new ArmoredPegasus();
        harness.setHand(player1, List.of(spell));
        HardAiDecisionEngine ai = createHardAi(player1, 100);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(forest.isTapped()).isTrue();
        assertThat(plains.isTapped()).isTrue();
    }

    @Test
    @CardUsed({GrizzlyBears.class, Island.class})
    @DisplayName("Hard AI casts a main face once its cast condition holds")
    void castsMainFaceWhenCastConditionHolds() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 4);
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card gated = creatureGatedAdventureCard();
        harness.setHand(player1, List.of(gated));
        HardAiDecisionEngine ai = createHardAi(player1, 100);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(gated);
    }

    @Test
    @DisplayName("Hard AI skips activated abilities that require damage assignments")
    void skipsActivatedAbilityThatRequiresDamageAssignments() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        Permanent inferno = harness.addToBattlefieldAndReturn(player1, new LivingInferno());
        inferno.setSummoningSick(false);
        harness.addToBattlefield(player2, new GrizzlyBears());
        HardAiDecisionEngine ai = createHardAi(player1);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(inferno.isTapped()).isFalse();
        assertThat(gd.priorityPassedBy).containsExactly(player1.getId());
    }

    @Test
    @DisplayName("Hard AI names no target for an ability whose target an opponent chooses")
    void namesNoTargetForOpponentChosenTargetAbility() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new NovaPentacle());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        givePlayerIslands(player1, 3);
        HardAiDecisionEngine ai = createHardAi(player1, 100);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Either the activation is under way with the opponent choosing the target, or the AI
        // declined it and passed; a rejected activation would leave it holding priority.
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (choice != null) {
            assertThat(choice.playerId()).isEqualTo(player2.getId());
            assertThat(choice.validPermanentIds()).contains(ownBears.getId(), opponentBears.getId());
        } else {
            assertThat(gd.priorityPassedBy).containsExactly(player1.getId());
        }
    }

    @Test
    @DisplayName("Hard AI preserves an untapped spell target while paying mana")
    void preservesUntappedSpellTargetWhilePayingMana() {
        pinLibrariesAndHands();
        Permanent clearcutter = harness.addToBattlefieldAndReturn(player1, new CradleClearcutter());
        clearcutter.setSummoningSick(false);
        List<Permanent> plains = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            plains.add(harness.addToBattlefieldAndReturn(player1, new Plains()));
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
        harness.setHand(player1, List.of(spell));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(clearcutter.getId());
        assertThat(clearcutter.isTapped()).isFalse();
        assertThat(plains).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({Mountain.class, GrizzlyBears.class})
    @DisplayName("Hard AI rates a hand card a cost gives up by its discard value, keeping a land while short of mana")
    void costValuationRatesHandCardsByDiscardValue() {
        HardAiDecisionEngine ai = createHardAi(player1, 25);
        Mountain mountain = new Mountain();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(mountain, bears));

        CostValuation valuation = ai.costValuation();

        assertThat(valuation.handCardValue(gd, player1.getId(), mountain))
                .isGreaterThan(valuation.handCardValue(gd, player1.getId(), bears));
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("Hard AI casts MCTS's pick from the hand Sen Triplets lets it cast from")
    void castsMctsPickFromSenControlledHand() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.GREEN, 2);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player2, List.of(bears));
        gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer("Sen Triplets",
                null, player1.getId(), new com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect(),
                player2.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));
        SimulationAction.BeginCast pick = new SimulationAction.BeginCast(0, null, player2.getId(), null);
        HardAiDecisionEngine ai = Mockito.spy(createHardAi(player1));
        Mockito.doReturn(false).when(ai).tryPlayFromOpponentHand(any());
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList())).thenReturn(pick);
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        ArgumentCaptor<List<SimulationAction>> rootActions = ArgumentCaptor.forClass(List.class);
        verify(mcts).search(any(), eq(player1.getId()), Mockito.anyInt(), rootActions.capture());
        assertThat(rootActions.getValue()).contains(pick);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(bears);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.stack.getFirst().getOwnerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Hard AI starts Evangelize by choosing the opponent")
    void startsEvangelizeWithOpponentChoice() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addToBattlefield(player2, new GrizzlyBears());
        Evangelize evangelize = new Evangelize();
        harness.setHand(player1, List.of(evangelize));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validIds()).containsExactly(player2.getId());
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(evangelize);
    }

    @Test
    @DisplayName("Hard AI limits Phyrexian Purge targets to its available life")
    void limitsPerTargetLifeCostTargets() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setLife(player1, 7);
        harness.addToBattlefield(player2, new SerraAngel());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new LlanowarElves());
        PhyrexianPurge purge = new PhyrexianPurge();
        harness.setHand(player1, List.of(purge));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(purge);
        assertThat(gd.stack.getFirst().getTargetIds()).hasSize(2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Hard AI caps Open the Way at the number of players")
    void capsOpenTheWayAtTheNumberOfPlayers() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.GREEN, 4);
        OpenTheWay openTheWay = new OpenTheWay();
        harness.setHand(player1, List.of(openTheWay));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(openTheWay);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Hard AI does not cast Suffer the Past without cards in the target graveyard")
    void doesNotCastSufferThePastWithoutCardsInTargetGraveyard() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        SufferThePast sufferThePast = new SufferThePast();
        harness.setHand(player1, List.of(sufferThePast));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(player2.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(sufferThePast);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Hard AI does not cast Rats' Feast with positive X when graveyards are empty")
    void doesNotCastRatsFeastWithoutGraveyardTargets() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        RatsFeast ratsFeast = new RatsFeast();
        harness.setHand(player1, List.of(ratsFeast));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ratsFeast);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Hard AI pays a battlefield-imposed sacrifice tax when casting a black spell")
    void castsBlackSpellWithDroughtTax() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addToBattlefield(player2, new Drought());
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        DauthiMercenary mercenary = new DauthiMercenary();
        harness.setHand(player1, List.of(mercenary));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(mercenary);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(swamp);
    }

    @Test
    @DisplayName("Hard AI supplies Torgaar's sacrifice-based cost reduction")
    void castsTorgaarWithSacrificeCostReduction() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new TolarianScholar());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        TorgaarFamineIncarnate torgaar = new TorgaarFamineIncarnate();
        harness.setHand(player1, List.of(torgaar));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(torgaar);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
    }

    @Test
    @DisplayName("Hard AI does not spend a Costly Plunder sacrifice target for mana")
    void doesNotSpendCostlyPlunderSacrificeTargetForMana() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        Permanent basalThrull = harness.addToBattlefieldAndReturn(player1, new BasalThrull());
        basalThrull.setSummoningSick(false);
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        swamp.setSummoningSick(false);
        CostlyPlunder costlyPlunder = new CostlyPlunder();
        harness.setHand(player1, List.of(costlyPlunder));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(costlyPlunder);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .containsExactly(basalThrull, swamp);
        assertThat(basalThrull.isTapped()).isFalse();
        assertThat(swamp.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Hard AI preserves Risk Factor's opponent target")
    void castsRiskFactorAtOpponent() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerMountains(player1, 3);
        RiskFactor riskFactor = new RiskFactor();
        harness.setHand(player1, List.of(riskFactor));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(player2.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(riskFactor);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Hard AI announces one target when paying no repeatable additional cost")
    void castsPrimitiveJusticeWithItsBaseTargetCount() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerMountains(player1, 2);
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        PrimitiveJustice primitiveJustice = new PrimitiveJustice();
        harness.setHand(player1, List.of(primitiveJustice));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(artifact.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(primitiveJustice);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(artifact.getId());
        assertThat(gd.stack.getFirst().getRepeatedAdditionalCosts()).isEmpty();
    }

    @Test
    @DisplayName("Hard AI chooses a creature type for Selective Snare")
    void castsSelectiveSnareWithCreatureTypeChoice() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 3);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        SelectiveSnare snare = new SelectiveSnare();
        harness.setHand(player1, List.of(snare));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(target.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(snare);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getChosenSubtype()).isEqualTo(CardSubtype.BEAR);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Hard AI targets only creatures of one type with Selective Snare, lowering X to fit")
    void castsSelectiveSnareAtCreaturesOfOneType() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 4);
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        Permanent firstBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        SelectiveSnare snare = new SelectiveSnare();
        harness.setHand(player1, List.of(snare));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(firstBear.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(snare);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactlyInAnyOrder(firstBear.getId(), secondBear.getId());
        assertThat(gd.stack.getFirst().getChosenSubtype()).isEqualTo(CardSubtype.BEAR);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(angel);
    }

    @Test
    @DisplayName("Hard AI pays Defiler of Vigor's 2 life and taps only the reduced cost")
    void paysDefilerLifeAndTapsOnlyTheReducedCost() {
        pinLibrariesAndHands();
        harness.addToBattlefield(player1, new DefilerOfVigor());
        List<Permanent> forests = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            forest.setSummoningSick(false);
            forests.add(forest);
        }
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == bears);
        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(forests).filteredOn(Permanent::isTapped).hasSize(1);
    }

    @Test
    @DisplayName("Hard AI at 2 life pays Defiler of Vigor's mana instead of its life")
    void paysDefilerManaWhenLifeWouldDropToZero() {
        pinLibrariesAndHands();
        harness.setLife(player1, 2);
        harness.addToBattlefield(player1, new DefilerOfVigor());
        List<Permanent> forests = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            forest.setSummoningSick(false);
            forests.add(forest);
        }
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == bears);
        assertThat(gd.getLife(player1.getId())).isEqualTo(2);
        assertThat(forests).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Hard AI chooses its greatest-power creature for Close Encounter's additional cost")
    void castsCloseEncounterChoosingGreatestPowerCreature() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        harness.forceActivePlayer(player2);
        // Damage to a target creature is removal, which the Hard AI casts in the opponent's combat.
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());
        for (int i = 0; i < 2; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            forest.setSummoningSick(false);
        }
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new AirElemental());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        CloseEncounter closeEncounter = new CloseEncounter();
        harness.setHand(player1, List.of(closeEncounter));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(closeEncounter);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.playerGraveyards.get(player2.getId())).anyMatch(card -> card == target.getCard());
    }

    @Test
    @DisplayName("Hard AI supplies a creature type for an additional cast cost")
    void castsCallerOfTheHuntWithCreatureTypeChoice() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        for (int i = 0; i < 3; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            forest.setSummoningSick(false);
        }
        harness.addToBattlefield(player2, new EliteVanguard());
        CallerOfTheHunt caller = new CallerOfTheHunt();
        harness.setHand(player1, List.of(caller));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(caller);
        assertThat(gd.stack.getFirst().getBeholdChosenSubtype()).isEqualTo(CardSubtype.HUMAN);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == caller);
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
    @DisplayName("Hard AI casts a choose-X-modes spell with the largest X it can pay and that many modes")
    void castsChooseXModesSpell() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerSwamps(player1, 4);
        Card spell = chooseXModesSpell();
        harness.setHand(player1, List.of(spell));

        HardAiDecisionEngine ai = createHardAi(player1);

        assertThat(ai.tryCastSpell(gd)).isTrue();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(spell.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Hard AI casts an ordinary {X} modal spell announcing the largest X it can pay, and pays it")
    void castsXModalSpellAnnouncingX() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerMountains(player1, 4);
        Card spell = xDamageModalSpell();
        harness.setHand(player1, List.of(spell));

        HardAiDecisionEngine ai = createHardAi(player1);

        assertThat(ai.tryCastSpell(gd)).isTrue();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
            assertThat(entry.getXValue()).isEqualTo(3);
        });
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Hard AI announces the X of an {X} choose-one-or-more spell beside its modes and pays the whole cost")
    void announcesXOfXCostChooseOneOrMoreSpell() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 4);
        Card spell = xCostChooseOneOrMoreSpell();
        harness.setHand(player1, List.of(spell));

        HardAiDecisionEngine ai = createHardAi(player1);

        assertThat(ai.tryCastSpell(gd)).isTrue();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
                    assertThat(entry.getXValue()).isEqualTo(1);
                });
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(Permanent::isTapped).hasSize(4);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Hard AI casts a fixed-count modal spell whose modes may repeat")
    void castsFixedCountRepeatableModalSpell() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        Card spell = fixedCountRepeatableModalSpell();
        harness.setHand(player1, List.of(spell));

        HardAiDecisionEngine ai = createHardAi(player1);

        assertThat(ai.tryCastSpell(gd)).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(spell.getId());
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Hard AI uses the base X when paying no repeatable additional cost")
    void castsRepeatableTargetSpellWithItsBaseTargetCount() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.RED, 3);
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        Card spell = repeatableArtifactRemoval();
        harness.setHand(player1, List.of(spell));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(artifact.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(artifact.getId());
        assertThat(gd.stack.getFirst().getRepeatedAdditionalCosts()).isEmpty();
    }

    @Test
    @DisplayName("Hard AI supplies all cards for a fixed multi-card discard cost")
    void castsCatharticReunionWithTwoDiscardCards() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        CatharticReunion reunion = new CatharticReunion();
        GrizzlyBears firstDiscard = new GrizzlyBears();
        GrizzlyBears secondDiscard = new GrizzlyBears();
        GrizzlyBears remainingCard = new GrizzlyBears();
        harness.setHand(player1, List.of(reunion, firstDiscard, secondDiscard, remainingCard));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(reunion);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(firstDiscard, secondDiscard);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(remainingCard);
    }

    @Test
    @DisplayName("Hard AI chooses only discard for an either-or additional cost")
    void castsEitherOrCostSpellByDiscardingWithoutSacrificing() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new HowlingMine());
        Card spell = eitherOrCostCreature();
        GrizzlyBears discardedCard = new GrizzlyBears();
        harness.setHand(player1, List.of(spell, discardedCard));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discardedCard);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(artifact);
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
    @DisplayName("Hard AI collects evidence for Urgent Necropsy's targets")
    void castsUrgentNecropsyWithTargetEvidence() {
        pinLibrariesAndHands();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(player2.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        GrizzlyBears evidence = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(evidence));
        UrgentNecropsy necropsy = new UrgentNecropsy();
        // Ensure this integration test reaches the shared cast path without changing production scoring.
        necropsy.addSpellEffect(new DrawCardEffect(2));
        harness.setHand(player1, List.of(necropsy));
        HardAiDecisionEngine ai = createHardAi(player1);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(necropsy);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(target.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(evidence);
    }

    @Test
    @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
    @DisplayName("Hard AI does not begin an improvise spell only an artifact tapped both for mana and for improvise could pay for")
    void skipsImproviseThatCountsAnArtifactTwice() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerSwamps(player1, 5);
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
        Permanent obelisk = harness.addToBattlefieldAndReturn(player1, new ObeliskOfEsper());
        FenHauler hauler = new FenHauler();
        harness.setHand(player1, List.of(hauler));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(hauler);
        assertThat(obelisk.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({HypnoticSpecter.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
            RakdosSignet.class, Swamp.class})
    @DisplayName("Hard AI does not begin an improvise spell whose colored mana would take a Signet's price twice")
    void skipsImproviseThatSpendsASignetsPriceTwice() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
        givePlayerSwamps(player1, 1);
        harness.addToBattlefield(player1, new GruulSignet());
        harness.addToBattlefield(player1, new MageTowerReferee());
        harness.addToBattlefield(player1, new RakdosSignet());
        harness.addToBattlefield(player1, new InspiringStatuary());
        HypnoticSpecter specter = new HypnoticSpecter();
        harness.setHand(player1, List.of(specter));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(specter);
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({HypnoticSpecter.class, InspiringStatuary.class, MageTowerReferee.class, GruulSignet.class,
            Swamp.class})
    @DisplayName("Hard AI casts an improvise spell with more artifacts than it has generic mana, tapping only one of them")
    void castsImproviseWithMoreArtifactsThanGenericMana() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
        givePlayerSwamps(player1, 2);
        harness.addToBattlefield(player1, new GruulSignet());
        harness.addToBattlefield(player1, new MageTowerReferee());
        harness.addToBattlefield(player1, new InspiringStatuary());
        HypnoticSpecter specter = new HypnoticSpecter();
        harness.setHand(player1, List.of(specter));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(specter));
        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isTapped).hasSize(3);
    }

    @Test
    @CardUsed({FenHauler.class, ObeliskOfEsper.class, Swamp.class})
    @DisplayName("Hard AI casts an improvise spell its lands and one mana artifact can pay for")
    void castsImproviseWithAnArtifactThatMakesMana() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerSwamps(player1, 6);
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
        harness.addToBattlefield(player1, new ObeliskOfEsper());
        FenHauler hauler = new FenHauler();
        harness.setHand(player1, List.of(hauler));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(hauler));
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({PelakkaPredation.class, AirElemental.class, Swamp.class})
    @DisplayName("Hard AI does not begin a sorcery // land card it can only play as a land")
    void skipsSorceryOnlyItsLandFaceCouldBePlayedOf() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerSwamps(player1, 1);
        PelakkaPredation predation = new PelakkaPredation();
        harness.setHand(player1, List.of(predation));
        harness.setHand(player2, List.of(new AirElemental()));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(predation);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .hasSize(1).allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({PelakkaPredation.class, AirElemental.class, Swamp.class})
    @DisplayName("Hard AI casts the sorcery of a sorcery // land card when its lands can pay for it")
    void castsSorceryFaceItCanPayFor() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerSwamps(player1, 3);
        PelakkaPredation predation = new PelakkaPredation();
        harness.setHand(player1, List.of(predation));
        harness.setHand(player2, List.of(new AirElemental()));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(predation);
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({Mulldrifter.class, Island.class})
    @DisplayName("Hard AI does not begin a Mulldrifter its lands can pay only the evoke cost of")
    void skipsEvokeOnlyCast() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 3);
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(player1, List.of(mulldrifter));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(mulldrifter);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .hasSize(3).allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({Mulldrifter.class, Island.class})
    @DisplayName("Hard AI casts Mulldrifter for its mana cost when its lands can pay it")
    void castsEvokeCreatureForItsManaCost() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 5);
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(player1, List.of(mulldrifter));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(mulldrifter);
        assertThat(gd.stack.getFirst().isAlternateCost()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Hard AI uses Pyrokinesis's hand-exile alternate cost")
    void usesHandExileAlternateCost() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setSummoningSick(false);
        Pyrokinesis pyrokinesis = new Pyrokinesis();
        LightningBolt redCard = new LightningBolt();
        harness.setHand(player1, List.of(pyrokinesis, redCard));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(target.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(pyrokinesis);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(redCard);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Hard AI uses Delve cards to reduce a spell's generic mana cost")
    void castsDelveSpellWithGraveyardReduction() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        for (int i = 0; i < 4; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            forest.setSummoningSick(false);
        }

        HootingMandrills mandrills = new HootingMandrills();
        harness.setHand(player1, List.of(mandrills));
        harness.setGraveyard(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(mandrills);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Hard AI co-selects a Dominate target within the announced X")
    void castsDominateWithTargetWithinAnnouncedX() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerIslands(player1, 6); // maxX = 3; the target determines X=2

        Permanent tooExpensive = harness.addToBattlefieldAndReturn(player2, new HillGiant()); // MV=4
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // MV=2
        Dominate dominate = new Dominate();
        harness.setHand(player1, List.of(dominate));

        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        Mockito.when(mcts.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(
                CastStep.TARGETS, new InteractionAnswer.PermanentChosen(tooExpensive.getId()))));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(dominate);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getTargetId()).isNotEqualTo(tooExpensive.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Hard AI announces an X greater than the mana value of a target that must have less than X")
    void castsLessThanXSpellWithXAboveTargetManaValue() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.GREEN, 5); // X of at most 4
        harness.addToBattlefield(player2, new HillGiant()); // MV=4, out of reach
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // MV=2
        MarchOfBurgeoningLife march = new MarchOfBurgeoningLife();
        // The AI gives the search no value of its own, so the tokens make the spell worth casting.
        march.addSpellEffect(
                CreateTokenEffect.creature("Elf Warrior", 1, 1, CardColor.GREEN, CardSubtype.ELF, CardSubtype.WARRIOR)
                        .withAmount(2));
        harness.setHand(player1, List.of(march));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(march);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("Hard AI targets only a permanent within reach when its mana value may be at most X")
    void castsMaxXSpellWithTargetWithinAnnouncedX() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        harness.forceActivePlayer(player2);
        // Exiling the target is removal, which the Hard AI casts in the opponent's combat.
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(player2.getId());
        harness.addMana(player1, ManaColor.WHITE, 4); // X of at most 3
        harness.addToBattlefield(player2, new HillGiant()); // MV=4, out of reach
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // MV=2
        MarchOfOtherworldlyLight march = new MarchOfOtherworldlyLight();
        harness.setHand(player1, List.of(march));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(march);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Hard AI lowers X to the largest value whose mana value Void Winnower allows")
    void lowersXBelowEvenManaValueUnderVoidWinnower() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addToBattlefield(player2, new VoidWinnower());
        MindSpring mindSpring = new MindSpring();
        harness.setHand(player1, List.of(mindSpring));
        harness.addMana(player1, ManaColor.BLUE, 6); // X=4 affordable, but mana value 6 is even

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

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
    @DisplayName("Hard AI limits Finale of Promise graveyard targets to the announced X")
    void castsFinaleOfPromiseWithAffordableGraveyardTargets() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerMountains(player1, 4);
        Opportunity tooExpensive = new Opportunity();
        Shock affordable = new Shock();
        harness.setGraveyard(player1, List.of(tooExpensive, affordable));
        FinaleOfPromise finale = new FinaleOfPromise();
        harness.setHand(player1, List.of(finale));

        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(finale);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetCardIds()).containsExactly(affordable.getId());
    }

    private void givePlayerSwamps(Player player, int count) {
        for (int i = 0; i < count; i++) {
            Permanent swamp = new Permanent(new Swamp());
            swamp.setSummoningSick(false);
            gd.playerBattlefields.get(player.getId()).add(swamp);
        }
    }

    private void givePlayerMountains(Player player, int count) {
        for (int i = 0; i < count; i++) {
            Permanent mountain = new Permanent(new Mountain());
            mountain.setSummoningSick(false);
            gd.playerBattlefields.get(player.getId()).add(mountain);
        }
    }

    @Test
    @DisplayName("Hard AI does not submit a Dream Halls-only alternate cast as a mana cast")
    void skipsDreamHallsOnlyAlternateCast() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new DreamHalls());
        givePlayerIslands(player1, 3);
        CurseOfEchoes curseOfEchoes = new CurseOfEchoes();
        AirElemental airElemental = new AirElemental();
        harness.setHand(player1, List.of(curseOfEchoes, airElemental));

        MCTSEngine mctsEngine = Mockito.mock(MCTSEngine.class);
        Mockito.when(mctsEngine.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        HardAiDecisionEngine ai = createHardAi(player1);
        ai.setMctsEngine(mctsEngine);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(curseOfEchoes, airElemental);
        assertThat(gd.playerBattlefields.get(player1.getId()))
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
    @DisplayName("MCTS search completes within time budget for spell casting")
    void mctsSearchCompletesInTimeBudget() {
        harness.setHand(player1, List.of(new GrizzlyBears(), new SerraAngel()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        gd.stack.clear();

        GameSimulator simulator = HeadlessSimulationContext.getSimulator();
        MCTSEngine engine = new MCTSEngine(simulator);
        engine.setTimeBudgetMs(500);

        long start = System.currentTimeMillis();
        SimulationAction action = engine.search(gd, player1.getId(), 500);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(action).isNotNull();
        assertThat(elapsed).isLessThan(3000); // Must complete within reasonable time
    }

    @Test
    @DisplayName("MCTS search completes within time budget for attacker declaration")
    void mctsSearchCompletesForAttackers() {
        // Add some creatures to battlefield
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new SerraAngel());
        // Make them not summoning sick
        gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.forceActivePlayer(player1);
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1.getId()));

        GameSimulator simulator = HeadlessSimulationContext.getSimulator();
        MCTSEngine engine = new MCTSEngine(simulator);
        engine.setTimeBudgetMs(500);

        long start = System.currentTimeMillis();
        SimulationAction action = engine.search(gd, player1.getId(), 200);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(action).isNotNull();
        assertThat(action).isInstanceOf(SimulationAction.DeclareAttackers.class);
        assertThat(elapsed).isLessThan(3000);
    }

    @Test
    @DisplayName("MCTS search completes within time budget for blocker declaration")
    void mctsSearchCompletesForBlockers() {
        // Add blockers for player1
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new SerraAngel());
        gd.playerBattlefields.get(player1.getId()).forEach(p -> p.setSummoningSick(false));

        // Add attacking creatures for player2
        harness.addToBattlefield(player2, new EliteVanguard());
        harness.addToBattlefield(player2, new BerserkersOfBloodRidge());
        gd.playerBattlefields.get(player2.getId()).forEach(p -> {
            p.setSummoningSick(false);
            p.setAttacking(true);
        });

        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.forceActivePlayer(player2);
        gd.interaction.beginInteraction(new PendingInteraction.BlockerDeclaration(player1.getId()));

        GameSimulator simulator = HeadlessSimulationContext.getSimulator();
        MCTSEngine engine = new MCTSEngine(simulator);
        engine.setTimeBudgetMs(500);

        long start = System.currentTimeMillis();
        SimulationAction action = engine.search(gd, player1.getId(), 200);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(action).isNotNull();
        assertThat(action).isInstanceOf(SimulationAction.DeclareBlockers.class);
        assertThat(elapsed).isLessThan(3000);
    }

    @Test
    @DisplayName("Hard AI does not submit a creature barred by Island Sanctuary")
    void doesNotSubmitCreatureBarredByIslandSanctuary() {
        HardAiDecisionEngine ai = createHardAi(player1);
        harness.addToBattlefield(player2, new IslandSanctuary());
        gd.turnNumber = 2;
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        harness.forceActivePlayer(player1);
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
    @DisplayName("Hard AI sends a required attacker to an available planeswalker")
    void sendsRequiredAttackerToAvailablePlaneswalker() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        harness.addToBattlefield(player2, new IslandSanctuary());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.turnNumber = 2;
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new Ramroller());
        attacker.setSummoningSick(false);
        harness.forceActivePlayer(player1);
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
    @DisplayName("Hard AI attacks Gideon Jura with a creature his +2 requires to attack him")
    void attacksGideonJuraWhenTauntedByHisPlusTwo() {
        HardAiDecisionEngine ai = createHardAi(player1);
        Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonJura());
        gideon.setCounterCount(CounterType.LOYALTY, 6);
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setSummoningSick(false);
        FloatingCombatRules.taunt(gd, player2.getId(), player1.getId(), gideon.getId());

        harness.forceActivePlayer(player1);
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
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Hard AI respects a controller-scoped attacker limit")
    void respectsControllerScopedAttackerLimit() {
        HardAiDecisionEngine ai = createHardAi(player1);
        gd.playerLifeTotals.put(player2.getId(), 20);
        Permanent limit = harness.addToBattlefieldAndReturn(player2, new Crawlspace());
        limit.setSummoningSick(false);
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        first.setSummoningSick(false);
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        second.setSummoningSick(false);
        Permanent third = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        third.setSummoningSick(false);
        pinLibrariesAndHands();

        harness.forceActivePlayer(player1);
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

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        assertThat(gd.gameLog.stream().map(entry -> entry.plainText()))
                .anyMatch(log -> log.contains("declares 2 attackers."));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Hard AI keeps an attacker group payable when one attacker has a creature-tap cost")
    void keepsCreatureTapAttackCostPayable() {
        HardAiDecisionEngine ai = createHardAi(player1);
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new HollowWarrior());
        warrior.setSummoningSick(false);
        Permanent support = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        support.setSummoningSick(false);

        harness.forceActivePlayer(player1);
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
    @DisplayName("Hard AI attacks with the creature it chose after sacrificing artifacts for the attack tax")
    void attacksWithChosenCreatureAfterSacrificingForAttackTax() {
        HardAiDecisionEngine ai = createHardAi(player1);
        harness.addToBattlefield(player2, new GhostlyPrison());
        harness.addToBattlefield(player1, new LotusPetal());
        harness.addToBattlefield(player1, new LotusPetal());
        Permanent chosen = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        chosen.setSummoningSick(false);
        harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).setSummoningSick(false);
        Permanent atChosenIndexAfterPaying = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        atChosenIndexAfterPaying.setSummoningSick(false);
        int chosenIndex = gd.playerBattlefields.get(player1.getId()).indexOf(chosen);

        harness.forceActivePlayer(player1);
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
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof LotusPetal);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @CardUsed({BerserkersOfBloodRidge.class, Errantry.class, GrizzlyBears.class})
    @DisplayName("Hard AI attacks alone with a must-attack creature that can only attack alone")
    void attacksAloneWithRequiredCreatureThatCanOnlyAttackAlone() {
        HardAiDecisionEngine ai = createHardAi(player1);
        Permanent berserkers = harness.addToBattlefieldAndReturn(player1, new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new Errantry());
        aura.setAttachedTo(berserkers.getId());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setSummoningSick(false);
        int bearsIndex = gd.playerBattlefields.get(player1.getId()).indexOf(bears);

        harness.forceActivePlayer(player1);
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
    @DisplayName("HardAiDecisionEngine constructor initializes without errors")
    void hardEngineConstructorWorks() {
        HardAiDecisionEngine engine = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
        assertThat(engine).isNotNull();
    }

    @Test
    @DisplayName("Hard AI taps enough mana to pay a colored spell-cost increase")
    void paysColoredSpellCostIncrease() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new Derelor());
        List<Permanent> manaSources = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            manaSources.add(harness.addToBattlefieldAndReturn(player1, new Swamp()));
        }
        FaithOfTheDevoted faith = new FaithOfTheDevoted();
        harness.setHand(player1, List.of(faith));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(faith);
        assertThat(manaSources).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Hard AI avoids tapping a land enchanted by Blight when other lands can pay")
    void avoidsTappingLandEnchantedByBlight() {
        FakeConnection aiConn = new FakeConnection("ai-hard-blight-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        Permanent blightedPlains = new Permanent(plains());
        Permanent forest = new Permanent(new Forest());
        Permanent island = new Permanent(new Island());
        blightedPlains.setSummoningSick(false);
        forest.setSummoningSick(false);
        island.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(blightedPlains);
        gd.playerBattlefields.get(player1.getId()).add(forest);
        gd.playerBattlefields.get(player1.getId()).add(island);

        Permanent blight = new Permanent(new Blight());
        blight.setAttachedTo(blightedPlains.getId());
        gd.playerBattlefields.get(player2.getId()).add(blight);

        harness.setHand(player1, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(blightedPlains.isTapped()).isFalse();
        assertThat(forest.isTapped()).isTrue();
        assertThat(island.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Hard AI skips spell with a sacrifice-an-artifact cost when no artifact on battlefield")
    void skipsSpellWithSacrificeArtifactCostWhenNoArtifact() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        Permanent mountain = new Permanent(new Mountain());
        mountain.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(mountain);

        harness.setHand(player1, List.of(new KuldothaRebirth()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast — no artifact to sacrifice
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Hard AI casts Vivisection by sacrificing weakest creature")
    void castsVivisectionSacrificingWeakestCreature() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        // Use postcombat — Vivisection is non-combat so Hard AI defers it past combat
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        for (int i = 0; i < 4; i++) {
            Permanent island = new Permanent(new Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(island);
        }

        Permanent elves = new Permanent(new LlanowarElves()); // 1/1 — should be sacrificed
        elves.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(elves);

        Permanent angel = new Permanent(new SerraAngel()); // 4/4 — should survive
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(angel);

        harness.setHand(player1, List.of(new Vivisection()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Vivisection");
        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
        harness.assertOnBattlefield(player1, "Serra Angel");
    }

    @Test
    @DisplayName("Hard AI does not cast Myr Superion with only land mana")
    void doesNotCastMyrSuperionWithLandMana() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        // Give AI 2 Plains (land mana only)
        for (int i = 0; i < 2; i++) {
            Permanent plains = new Permanent(new com.github.laxika.magicalvibes.cards.p.Plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(plains);
        }

        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Myr Superion should NOT be on the stack — only land mana is available
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Hard AI casts Myr Superion when creature mana dorks are available")
    void castsMyrSuperionWithCreatureMana() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        // Use postcombat — non-haste creature deferred past combat by Hard AI
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        // Add two Llanowar Elves (creature mana dorks)
        Permanent elf1 = new Permanent(new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf1.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(elf1);

        Permanent elf2 = new Permanent(new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf2.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(elf2);

        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Myr Superion should be on the stack — creature mana is available from elves
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Myr Superion");
    }

    @Test
    @DisplayName("Hard AI supplies untapped creatures for convoke")
    void castsConvokeSpellWithUntappedCreatures() {
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        givePlayerIslands(player1, 2);
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        firstCreature.setSummoningSick(false);
        secondCreature.setSummoningSick(false);

        Card convokeSpell = new Card();
        convokeSpell.setName("Convoke Test Creature");
        convokeSpell.setType(CardType.CREATURE);
        convokeSpell.setManaCost("{3}{U}");
        convokeSpell.setPower(4);
        convokeSpell.setToughness(4);
        convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
        harness.setHand(player1, List.of(convokeSpell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(convokeSpell);
        assertThat(firstCreature.isTapped()).isTrue();
        assertThat(secondCreature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Hard AI convokes only the creatures the cost still needs after floating mana")
    void convokesOnlyCreaturesTheCostStillNeeds() {
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        givePlayerRealPlains(player1, 2);
        List<Permanent> whiteCreatures = List.of(
                harness.addToBattlefieldAndReturn(player1, new EliteVanguard()),
                harness.addToBattlefieldAndReturn(player1, new EliteVanguard()),
                harness.addToBattlefieldAndReturn(player1, new EliteVanguard()));
        List<Permanent> blueCreatures = List.of(
                harness.addToBattlefieldAndReturn(player1, new MerfolkOfThePearlTrident()),
                harness.addToBattlefieldAndReturn(player1, new MerfolkOfThePearlTrident()));
        whiteCreatures.forEach(creature -> creature.setSummoningSick(false));
        blueCreatures.forEach(creature -> creature.setSummoningSick(false));

        Card convokeSpell = new Card();
        convokeSpell.setName("Convoke Test Creature");
        convokeSpell.setType(CardType.CREATURE);
        convokeSpell.setManaCost("{2}{U}{U}");
        convokeSpell.setPower(3);
        convokeSpell.setToughness(4);
        convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
        harness.setHand(player1, List.of(convokeSpell));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(convokeSpell);
        assertThat(blueCreatures).allMatch(Permanent::isTapped);
        assertThat(whiteCreatures).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Hard AI supplies a matching permanent for a behold additional cost")
    void castsBeholdSpellWithMatchingPermanent() {
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        givePlayerMountains(player1, 4);
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        elemental.setSummoningSick(false);
        ChampionOfThePath champion = new ChampionOfThePath();
        harness.setHand(player1, List.of(champion));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(champion);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getId)
                .contains(elemental.getCard().getId());
    }

    @Test
    @DisplayName("Hard AI does not cast Nekrataal when the only target for its ETB kill is its own Serra Angel")
    void doesNotCastNekrataalWhenOnlyOwnCreatureIsTargetable() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        // Postcombat with a single castable spell exercises the evaluator path
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        for (int i = 0; i < 4; i++) {
            Permanent swamp = new Permanent(new Swamp());
            swamp.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(swamp);
        }

        // AI's only creature is a Serra Angel; the opponent's board is empty, so the
        // mandatory ETB kill could only hit the angel — far worse than the 2/1 body gained.
        Permanent angel = new Permanent(new SerraAngel());
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(angel);

        harness.setHand(player1, List.of(new Nekrataal()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Serra Angel");
    }

    @Test
    @DisplayName("Hard AI still casts Nekrataal when the opponent has a legal creature to kill")
    void castsNekrataalWhenOpponentHasLegalTarget() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        for (int i = 0; i < 4; i++) {
            Permanent swamp = new Permanent(new Swamp());
            swamp.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(swamp);
        }

        Permanent angel = new Permanent(new SerraAngel());
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(angel);

        // Opponent has a legal (white, nonartifact) creature — Nekrataal is a clean two-for-one
        Permanent oppAngel = new Permanent(new SerraAngel());
        oppAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppAngel);

        harness.setHand(player1, List.of(new Nekrataal()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Nekrataal");
    }

    /**
     * Hands player2's seat control of player1's turn through a real Mindslaver activation and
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
        gd.playerAutoStopSteps.put(player1.getId(), ConcurrentHashMap.newKeySet());
        gd.playerAutoStopSteps.get(player1.getId()).addAll(mainPhaseStops);
        gd.playerAutoStopSteps.put(player2.getId(), ConcurrentHashMap.newKeySet());
        gd.playerAutoStopSteps.get(player2.getId()).addAll(mainPhaseStops);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player2, new Mindslaver());
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        // Roll into the controlled player's turn, where the control actually takes effect.
        harness.forceStep(TurnStep.CLEANUP);
        harness.passBothPriorities();
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player1.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player2.getId());

        Permanent ownBears = new Permanent(new GrizzlyBears());
        ownBears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(ownBears);

        for (int i = 0; i < 3; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(forest);
        }
        Permanent berserkers = new Permanent(new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(berserkers);

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.stack.clear();
        harness.beginAttackerDeclarationInput();
        return berserkers;
    }

    @Test
    @DisplayName("Hard AI attacks from the Mindslavered player's battlefield, not its own")
    void declaresAttackersForMindslaveredPlayer() {
        Permanent berserkers = mindslavedAttackerDeclaration();

        FakeConnection aiConn = new FakeConnection("ai-hard-mindslaver-test");
        harness.getSessionManager().registerPlayer(aiConn, player2.getId(), "Bob");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player2, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        assertThat(berserkers.isAttacking()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(Permanent::isAttacking);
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
    @DisplayName("Hard AI whose turn another player controls neither plays, taps mana nor passes for itself")
    void controlledSeatMakesNoDecisionOnItsControlledTurn() {
        mindslaveredMainPhase(player1, player2);
        HardAiDecisionEngine ai = createHardAi(player2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertControlledPlayerMadeNoPlay(player2);
        assertThat(gd.priorityPassedBy).isEmpty();
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Hard AI controlling another player's turn passes that player's priority for them")
    void controllerPassesPriorityForControlledPlayer() {
        mindslaveredMainPhase(player2, player1);
        HardAiDecisionEngine ai = createHardAi(player2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertControlledPlayerMadeNoPlay(player1);
        assertThat(gd.priorityPassedBy).containsExactly(player1.getId());
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Hard AI includes must-attack creature in attack declaration")
    void includesMustAttackCreature() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();

        // AI has Berserkers of Blood Ridge (4/4 must-attack)
        Permanent berserkers = new Permanent(new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(berserkers);

        // Opponent has Air Elemental (4/4 flying)
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(airElemental);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        assertThat(berserkers.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Hard AI includes an attack-if-another-attacks creature")
    void includesConditionalAttackRequirement() {
        gd.playerLifeTotals.put(player2.getId(), 5);
        Permanent cyclops = harness.addToBattlefieldAndReturn(player1, new EkunduCyclops());
        cyclops.setSummoningSick(false);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player1);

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
    @DisplayName("Hard AI chooses a legal attacker when forced and the first candidate is restricted")
    void doesNotDeclareOrcishConscriptsWithoutEnoughOtherAttackers() {
        gd.playerLifeTotals.put(player2.getId(), 20);

        Permanent trove = harness.addToBattlefieldAndReturn(player2, new TroveOfTemptation());
        trove.setSummoningSick(false);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        blocker.setSummoningSick(false);

        Permanent conscripts = harness.addToBattlefieldAndReturn(player1, new OrcishConscripts());
        conscripts.setSummoningSick(false);
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        ally.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.DeclareAttackers(List.of()));
        ai.setMctsEngine(mcts);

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
    @DisplayName("Hard AI removes a creature that can only attack alone from a larger group")
    void removesCanOnlyAttackAloneCreature() {
        Permanent restricted = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        restricted.setSummoningSick(false);
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new Errantry());
        aura.setAttachedTo(restricted.getId());
        Permanent unrestricted = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        unrestricted.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        List<Integer> result = List.copyOf(
                    createHardAi(player1).combatTax.affordableAttackers(gd, List.of(0, 2), true).keySet());

        assertThat(result).containsExactly(2);
    }

    @Test
    @DisplayName("Hard AI keeps one creature when every selected creature can only attack alone")
    void keepsOneWhenAllCanOnlyAttackAlone() {
        Permanent firstRestricted = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        firstRestricted.setSummoningSick(false);
        Permanent firstAura = harness.addToBattlefieldAndReturn(player1, new Errantry());
        firstAura.setAttachedTo(firstRestricted.getId());
        Permanent secondRestricted = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        secondRestricted.setSummoningSick(false);
        Permanent secondAura = harness.addToBattlefieldAndReturn(player1, new Errantry());
        secondAura.setAttachedTo(secondRestricted.getId());

        harness.forceActivePlayer(player1);
        List<Integer> result = List.copyOf(
                    createHardAi(player1).combatTax.affordableAttackers(gd, List.of(0, 2), true).keySet());

        assertThat(result).containsExactly(0);
    }

    @Test
    @DisplayName("Hard AI ignores a stale attacker-declaration event")
    void ignoresStaleAttackerDeclarationEvent() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player1);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
        TurnStep stepAfterDeclaration = gd.currentStep;
        int lifeAfterDeclaration = gd.getLife(player2.getId());

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(lifeAfterDeclaration).isEqualTo(18);
        assertThat(gd.currentStep).isEqualTo(stepAfterDeclaration);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeAfterDeclaration);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Hard AI ignores a blocker-declaration event for another player")
    void ignoresBlockerDeclarationForAnotherPlayer() {
        gd.interaction.beginInteraction(new PendingInteraction.BlockerDeclaration(player1.getId()));
        AiGameActions actions = Mockito.mock(AiGameActions.class);
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player2, harness.getGameRegistry(), actions,
                harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService());

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        verify(actions, never()).handleDeclareBlockers(any());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class).decidingPlayerId())
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Hard AI blocker declaration does not leave game stuck")
    void blockerDeclarationDoesNotStick() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player2.getId(), "Bob");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player2, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginBlockerDeclarationInput();

        // Player1 attacks with Grizzly Bears
        Permanent humanBears = new Permanent(new GrizzlyBears());
        humanBears.setSummoningSick(false);
        humanBears.setAttacking(true);
        gd.playerBattlefields.get(player1.getId()).add(humanBears);

        // AI has Air Elemental to block with
        Permanent aiElemental = new Permanent(new AirElemental());
        aiElemental.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(aiElemental);

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        // The blocker declaration should have been accepted
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Hard AI does not submit an unaffordable block tax from an attacking Archangel")
    void dropsUnaffordableGlobalBlockTax() {
        Permanent archangel = harness.addToBattlefieldAndReturn(player1, new ArchangelOfTithes());
        archangel.setSummoningSick(false);
        archangel.setAttacking(true);
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        blocker.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.sendBlockerDeclaration(new DeclareBlockersRequest(List.of(new BlockerAssignment(
                    gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                    gd.playerBattlefields.get(player1.getId()).indexOf(attacker)))));

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(blocker.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Hard AI declares a blocker required to block if able")
    void honorsMustBlockIfAbleRequirement() {
        FakeConnection aiConn = new FakeConnection("ai-hard-must-block-test");
        harness.getSessionManager().registerPlayer(aiConn, player2.getId(), "Bob");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player2, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustBlockEachCombatEffect(), blocker.getId(), Duration.UNTIL_END_OF_TURN));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginBlockerDeclarationInput();

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Test
    @DisplayName("Hard AI reserves a creature to pay Hollow Warrior's block cost")
    void reservesCreatureForBlockTapCost() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent warrior = harness.addToBattlefieldAndReturn(player2, new HollowWarrior());
        warrior.setSummoningSick(false);
        Permanent support = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        support.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        int warriorIndex = gd.playerBattlefields.get(player2.getId()).indexOf(warrior);
        int supportIndex = gd.playerBattlefields.get(player2.getId()).indexOf(support);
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
    @DisplayName("Hard AI reassigns an existing blocker to a Lure attacker")
    void reassignsExistingBlockerToLureAttacker() {
        Permanent lureAttacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        lureAttacker.setSummoningSick(false);
        lureAttacker.setAttacking(true);
        Permanent lure = harness.addToBattlefieldAndReturn(player1, new Lure());
        lure.setAttachedTo(lureAttacker.getId());
        Permanent otherAttacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        otherAttacker.setSummoningSick(false);
        otherAttacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        blocker.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        int otherAttackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(otherAttacker);
        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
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
    @CardUsed({GrizzlyBears.class, HillGiant.class})
    @DisplayName("Hard AI blocks every attacker with a creature that must block each attacking creature, keeping its other block")
    void blocksEachAttackerWhenRequired() {
        Permanent firstAttacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        firstAttacker.setSummoningSick(false);
        firstAttacker.setAttacking(true);
        Permanent secondAttacker = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        secondAttacker.setSummoningSick(false);
        secondAttacker.setAttacking(true);
        Permanent requiredBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        requiredBlocker.setSummoningSick(false);
        Permanent otherBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        otherBlocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, player1.getId(),
                new CanBlockAnyNumberOfCreaturesEffect(), requiredBlocker.getId(), Duration.UNTIL_END_OF_TURN));
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, player1.getId(),
                new MustBlockEachAttackingCreatureEffect(), requiredBlocker.getId(), Duration.UNTIL_END_OF_TURN));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        List<Permanent> attackers = gd.playerBattlefields.get(player1.getId());
        List<Permanent> blockers = gd.playerBattlefields.get(player2.getId());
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
    @DisplayName("Hard AI declares the only attacker blocked when its strategy declines a block it must make")
    void repairsEmptyDeclarationWhenEachAttackerMustBeBlocked() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Blaze of Glory", null, player1.getId(),
                new MustBlockEachAttackingCreatureEffect(), blocker.getId(), Duration.UNTIL_END_OF_TURN));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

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
    @DisplayName("Hard AI keeps only the block on the strongest attacker when it can block with one creature this combat")
    void capsBlockersAcrossAttackers() {
        Permanent weakAttacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        weakAttacker.setSummoningSick(false);
        weakAttacker.setAttacking(true);
        Permanent strongAttacker = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        strongAttacker.setSummoningSick(false);
        strongAttacker.setAttacking(true);
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        secondBlocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Mirri, Weatherlight Duelist", null, player1.getId(),
                new MaximumCombatCreaturesEffect(Integer.MAX_VALUE, 1), player2.getId(), Duration.UNTIL_END_OF_COMBAT));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        List<Permanent> attackers = gd.playerBattlefields.get(player1.getId());
        List<Permanent> blockers = gd.playerBattlefields.get(player2.getId());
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
    @DisplayName("Hard AI gives its only permitted block to a Lure attacker over a stronger one")
    void blockerCapKeepsRequiredBlock() {
        Permanent lureAttacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        lureAttacker.setSummoningSick(false);
        lureAttacker.setAttacking(true);
        Permanent lure = harness.addToBattlefieldAndReturn(player1, new Lure());
        lure.setAttachedTo(lureAttacker.getId());
        Permanent strongAttacker = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        strongAttacker.setSummoningSick(false);
        strongAttacker.setAttacking(true);
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        secondBlocker.setSummoningSick(false);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Mirri, Weatherlight Duelist", null, player1.getId(),
                new MaximumCombatCreaturesEffect(Integer.MAX_VALUE, 1), player2.getId(), Duration.UNTIL_END_OF_COMBAT));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        List<Permanent> attackers = gd.playerBattlefields.get(player1.getId());
        List<Permanent> blockers = gd.playerBattlefields.get(player2.getId());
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
    @DisplayName("Hard AI caps Lure blocks to an aura-granted maximum")
    void capsLureBlocksToAuraGrantedMaximum() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new KjeldoranRoyalGuard());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent authority = harness.addToBattlefieldAndReturn(player1, new AlphaAuthority());
        authority.setAttachedTo(attacker.getId());
        Permanent lure = harness.addToBattlefieldAndReturn(player1, new Lure());
        lure.setAttachedTo(attacker.getId());
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        secondBlocker.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        int firstBlockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(firstBlocker);
        int secondBlockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(secondBlocker);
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
    @DisplayName("Hard AI drops a partial Tromokratis block without rejection")
    void dropsPartialTromokratisBlockWithoutRejection() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new Tromokratis());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent firstBlocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        Permanent secondBlocker = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        secondBlocker.setSummoningSick(false);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        int firstBlockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(firstBlocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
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
    @DisplayName("Hard AI drops Okk when its greater-power partner is unaffordable")
    void dropsOkkWhenGreaterPowerPartnerIsUnaffordable() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent okk = harness.addToBattlefieldAndReturn(player2, new Okk());
        okk.setSummoningSick(false);
        TestCards.mutableCard(okk).setPower(2);
        Permanent partner = harness.addToBattlefieldAndReturn(player2, new Hipparion());
        partner.setSummoningSick(false);
        TestCards.mutableCard(partner).setPower(4);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        HardAiDecisionEngine ai = createHardAi(player2);

        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        int okkIndex = gd.playerBattlefields.get(player2.getId()).indexOf(okk);
        int partnerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(partner);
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

        private HardAiDecisionEngine createEngine() {
            AiTestPlayabilityStub.install(mockGameActionAvailabilityService, mockCastingCostService, mockGameQueryService);
            HardAiDecisionEngine engine = new HardAiDecisionEngine(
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
        @DisplayName("Hard AI passes priority when spell cast is silently rejected")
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
        @DisplayName("Hard AI does NOT pass priority when spell cast succeeds")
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

        @Test
        @DisplayName("Hard AI detects cast success when ETB refills hand with a land (e.g. Explore)")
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
        @DisplayName("Hard AI still detects genuine silent failure when hand has other cards")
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
        @DisplayName("Hard AI does not throw when ETB refills hand with a null-cost land")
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

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("Curving out mana efficiency")
    class CurvingOutManaEfficiency {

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
            when(mockGameQueryService.castGrants()).thenReturn(Mockito.mock(CastGrants.class));
            Mockito.lenient().when(mockGameQueryService.triggerCounts()).thenReturn(Mockito.mock(TriggerCounts.class));
            Mockito.lenient().when(mockGameQueryService.protectionRules()).thenReturn(Mockito.mock(ProtectionRules.class));
            Mockito.lenient().when(mockGameQueryService.counterReplacements()).thenReturn(Mockito.mock(CounterReplacements.class));
            Mockito.lenient().when(mockGameQueryService.damageModifiers()).thenReturn(Mockito.mock(DamageModifiers.class));
            Mockito.lenient().when(mockGameQueryService.combatTaxes()).thenReturn(Mockito.mock(CombatTaxes.class));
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

        private HardAiDecisionEngine createEngine() {
            AiTestPlayabilityStub.install(mockGameActionAvailabilityService, mockCastingCostService, mockGameQueryService);
            HardAiDecisionEngine engine = new HardAiDecisionEngine(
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
        @DisplayName("Hard AI prefers casting two cheaper spells over one expensive spell for better total value")
        void prefersTwoCheaperSpellsOverOneExpensive() throws Exception {
            // Big creature: cost 4, value = 3*3.0 + 3*1.5 = 13.5
            Card bigCreature = new Card();
            bigCreature.setName("Big Creature");
            bigCreature.setType(CardType.CREATURE);
            bigCreature.setManaCost("{3}{G}");
            bigCreature.setPower(3);
            bigCreature.setToughness(3);

            // Medium creature: cost 3, value = 2*3.0 + 3*1.5 = 10.5
            Card mediumCreature = new Card();
            mediumCreature.setName("Medium Creature");
            mediumCreature.setType(CardType.CREATURE);
            mediumCreature.setManaCost("{2}{G}");
            mediumCreature.setPower(2);
            mediumCreature.setToughness(3);

            // Small creature: cost 1, value = 2*3.0 + 1*1.5 = 7.5
            Card smallCreature = new Card();
            smallCreature.setName("Small Creature");
            smallCreature.setType(CardType.CREATURE);
            smallCreature.setManaCost("{G}");
            smallCreature.setPower(2);
            smallCreature.setToughness(1);

            // With 4 mana:
            // Big alone: 13.5 (uses all 4 mana)
            // Medium + Small: 10.5 + 7.5 = 18.0 (uses 3+1 = 4 mana)
            // AI should pick Medium first (starting the better sequence)
            mockGd.playerHands.get(mockAiPlayer.getId()).addAll(List.of(bigCreature, mediumCreature, smallCreature));

            ManaPool pool = mockGd.playerManaPools.get(mockAiPlayer.getId());
            pool.add(ManaColor.GREEN, 4);

            Mockito.doAnswer(inv -> {
                CastOption cast = inv.getArgument(0);
                mockGd.playerHands.get(mockAiPlayer.getId()).remove(cast.index());
                return null;
            }).when(mockMessageHandler).beginCast(any(), any());

            // Force MCTS to fail so the evaluator fallback (tryCastSpell) is exercised
            HardAiDecisionEngine engine = createEngine();
            MCTSEngine failingMcts = Mockito.mock(MCTSEngine.class);
            Mockito.when(failingMcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                    .thenThrow(new RuntimeException("MCTS disabled for test"));
            engine.setMctsEngine(failingMcts);

            engine.handleEvent(AiDecisionKind.GAME_STATE);

            ArgumentCaptor<CastOption> captor = ArgumentCaptor.forClass(CastOption.class);
            verify(mockMessageHandler).beginCast(captor.capture(), any());

            // Should cast Medium Creature (index 1) first, not Big Creature (index 0)
            assertThat(captor.getValue().cardId()).isEqualTo(mediumCreature.getId());
        }
    }

    @Test
    @DisplayName("Hard AI chooses Wear // Tear's affordable mode")
    void choosesAffordableWearTearMode() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());
        Permanent plains = new Permanent(plains());
        plains.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(plains);

        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new AngelicChorus());
        harness.setHand(player1, List.of(new WearTear()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Tear");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(enchantment.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(Permanent::isTapped)
                .hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly(artifact.getCard().getName(), enchantment.getCard().getName());
    }

    @Test
    @DisplayName("Hard AI announces divided damage for a selected modal mode")
    void castsModalModeWithDamageAssignments() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        givePlayerMountains(player1, 2);
        Card modalSpell = new Card();
        modalSpell.setName("Modal divided damage");
        modalSpell.setType(CardType.SORCERY);
        modalSpell.setManaCost("{1}{R}");
        modalSpell.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Deal 2 damage divided among one or two targets",
                        List.of(DealDividedDamageEffect.chosenAmongAnyTargets(2)),
                        null, null, 1, 2, false, null))));
        modalSpell.addSpellEffect(new DrawCardEffect(1));
        harness.setHand(player1, List.of(modalSpell));

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(modalSpell.getId());
        assertThat(gd.stack.getFirst().getDamageAssignments())
                .containsExactlyEntriesOf(java.util.Map.of(player2.getId(), 2));
    }

    @Test
    @DisplayName("Hard AI supplies a separate opponent target beside divided damage")
    void castsDividedDamageWithSeparateOpponentTarget() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Plains());
        Card spell = new Card();
        spell.setName("Divided damage with a separate opponent target");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{R}{G}{W}");
        spell.setAllowSharedTargets(true);
        spell.addSpellEffect(DealDividedDamageEffect.chosenAmongAnyTargets(5));
        spell.target(new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent"))
                .addSpellEffect(new GainLifeEffect(5, Subjects.targetPlayer()));
        // Exercise target routing independently of the evaluator's divided-damage scoring.
        spell.addSpellEffect(new DrawCardEffect(1));
        harness.setHand(player1, List.of(spell));
        int lifeBefore = gd.getLife(player2.getId());

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getCard()).isSameAs(spell);
        assertThat(entry.getTargetId()).isEqualTo(player2.getId());
        assertThat(entry.getDamageAssignments())
                .containsExactlyEntriesOf(java.util.Map.of(player2.getId(), 5));
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Hard AI pays the selected spree mode's additional mana cost")
    void castsSpreeModeWithItsAdditionalManaCost() {
        pinLibrariesAndHands();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(player2.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        for (int i = 0; i < 2; i++) {
            Permanent plains = new Permanent(plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(plains);
        }
        harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        FinalShowdown finalShowdown = new FinalShowdown();
        finalShowdown.addSpellEffect(new DrawCardEffect(2));
        harness.setHand(player1, List.of(finalShowdown));

        HardAiDecisionEngine ai = createHardAi(player1);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(finalShowdown.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(Permanent::isTapped)
                .hasSize(2);
    }

    @Test
    @DisplayName("Hard AI pays the selected tiered mode's additional mana cost")
    void castsTieredModeWithItsAdditionalManaCost() {
        CloudsLimitBreak limitBreak = setUpTieredCast(3);

        HardAiDecisionEngine ai = createHardAi(player1);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(limitBreak.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(Permanent::isTapped)
                .hasSize(3);
    }

    @Test
    @DisplayName("Hard AI does not cast a tiered spell whose only legal mode's tier it cannot afford")
    void skipsTieredModeWhoseAdditionalManaCostIsUnaffordable() {
        setUpTieredCast(2);

        HardAiDecisionEngine ai = createHardAi(player1);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(Permanent::isTapped);
    }

    /**
     * Gives player1 priority in player2's end step with {@code plainsCount} Plains and Cloud's Limit
     * Break (plus a card draw so it is worth casting) in hand. No creature is tapped, so the only
     * legal mode is Blade Beam with zero targets, whose tier adds {1}.
     */
    private CloudsLimitBreak setUpTieredCast(int plainsCount) {
        pinLibrariesAndHands();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(player2.getId());
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        for (int i = 0; i < plainsCount; i++) {
            Permanent plains = new Permanent(plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(plains);
        }
        CloudsLimitBreak limitBreak = new CloudsLimitBreak();
        limitBreak.addSpellEffect(new DrawCardEffect(2));
        harness.setHand(player1, List.of(limitBreak));
        return limitBreak;
    }

    @Test
    @CardUsed({ToralfGodOfFury.class, Mountain.class, Swamp.class})
    @DisplayName("Hard AI pays for the back face of a modal double-faced card its lands can't cast the front face of")
    void paysForBackFaceOfModalDoubleFacedCard() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerMountains(player1, 1);
        givePlayerSwamps(player1, 1);
        ToralfGodOfFury toralf = new ToralfGodOfFury();
        harness.setHand(player1, List.of(toralf));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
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
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({KazanduMammoth.class, KazanduValley.class, Mountain.class})
    @DisplayName("Hard AI plays a spell // land card's land face when its lands can't pay for the spell face")
    void playsLandFaceWhenSpellFaceIsUnaffordable() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        HardAiDecisionEngine ai = createHardAi(player1);
        harness.addToBattlefield(player1, new Mountain());
        KazanduMammoth mammoth = new KazanduMammoth();
        harness.setHand(player1, List.of(mammoth));
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0), new SimulationAction.PassPriority());
        ai.setMctsEngine(mcts);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Kazandu Valley"));
    }

    @Test
    @CardUsed({SpikefieldHazard.class, Mountain.class})
    @DisplayName("Hard AI casts a spell // land card's spell face when its lands can pay for it")
    void castsSpellFaceWhenAffordable() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        HardAiDecisionEngine ai = createHardAi(player1);
        givePlayerMountains(player1, 1);
        SpikefieldHazard hazard = new SpikefieldHazard();
        harness.setHand(player1, List.of(hazard));

        assertThat(ai.prepareModalSpellCast(gd, hazard).modeIndex()).isZero();
    }

    @Test
    @CardUsed({CodieVociferousCodex.class, FlamescrollCelebrant.class, Mountain.class, Plains.class})
    @DisplayName("Hard AI casts only a double-faced card's instant face while it can't cast permanent spells")
    void castsOnlyInstantFaceWhilePermanentSpellsAreProhibited() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new CodieVociferousCodex());
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(player1, new Mountain()).setSummoningSick(false);
        }
        FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
        harness.setHand(player1, List.of(celebrant));
        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.prepareModalSpellCast(gd, celebrant)).isNull();

        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(player1, new Plains()).setSummoningSick(false);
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
    @DisplayName("Hard AI picks a creature // instant card's creature face only when it could cast a creature")
    void picksCreatureFaceOnlyAtSorceryTiming() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(player1, new Mountain()).setSummoningSick(false);
        }
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(player1, new Plains()).setSummoningSick(false);
        }
        FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
        harness.setHand(player1, List.of(celebrant));
        HardAiDecisionEngine ai = createHardAi(player1);
        harness.forceStep(TurnStep.UPKEEP);
        assertThat(ai.prepareModalSpellCast(gd, celebrant).modeIndex()).isEqualTo(1);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThat(ai.prepareModalSpellCast(gd, celebrant).modeIndex()).isZero();
    }

    @Test
    @DisplayName("Hard AI casts a targetless modal double-faced card face")
    void castsTargetlessModalDoubleFacedCardFace() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        givePlayerMountains(player1, 4);
        ToralfGodOfFury toralf = new ToralfGodOfFury();
        harness.setHand(player1, List.of(toralf));

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(toralf.getId());
        assertThat(gd.stack.getFirst().getXValue()).isZero();
    }

    @Test
    @DisplayName("Hard AI does not play an instant // land card's land face during its draw step")
    void doesNotPlayModalDoubleFacedLandFaceOutsideMainPhase() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.DRAW);
        givePlayerIslands(player1, 1);
        givePlayerMountains(player1, 1);
        JwariDisruption disruption = new JwariDisruption();
        harness.setHand(player1, List.of(disruption));

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.prepareModalSpellCast(gd, disruption)).isNull();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(disruption);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(Permanent::isTapped)
                .noneMatch(p -> p.getCard().getName().equals("Jwari Ruins"));
    }

    @Test
    @DisplayName("Hard AI picks an instant // land card's land face only while it has a land play left")
    void picksModalDoubleFacedLandFaceOnlyWithLandPlayLeft() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        JwariDisruption disruption = new JwariDisruption();
        harness.setHand(player1, List.of(disruption));

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.prepareModalSpellCast(gd, disruption).modeIndex()).isEqualTo(1);

        gd.payLandDrop(player1.getId());

        assertThat(ai.prepareModalSpellCast(gd, disruption)).isNull();
    }

    @Test
    @DisplayName("Hard AI casts only the instant half of a sorcery // instant split card during its upkeep")
    void castsOnlyInstantHalfOfSplitCardOutsideMainPhase() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.UPKEEP);
        givePlayerIslands(player1, 3);
        SaidDone saidDone = new SaidDone();
        harness.setHand(player1, List.of(saidDone));
        harness.setGraveyard(player1, List.of(new Shock()));

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.prepareModalSpellCast(gd, saidDone)).isNull();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(saidDone);
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(Permanent::isTapped);

        giveAiPriority(player1);
        harness.forceStep(TurnStep.UPKEEP);
        givePlayerIslands(player1, 1);
        assertThat(ai.prepareModalSpellCast(gd, saidDone).modeIndex()).isEqualTo(1);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThat(ai.prepareModalSpellCast(gd, saidDone).modeIndex()).isZero();
    }

    @Test
    @CardUsed({KayasGuile.class, GrizzlyBears.class, Plains.class, Swamp.class})
    @DisplayName("Hard AI casts a choose-two spell with entwine for exactly two modes")
    void castsEntwineSpellWithRequiredModes() {
        HardAiDecisionEngine ai = createHardAi(player1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLife(player1, 3);
        KayasGuile guile = new KayasGuile();
        harness.setHand(player1, List.of(guile));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(guile.getId());

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Spirit");
        harness.assertLife(player1, 3);
    }

    @Test
    @CardUsed({CrypticCommand.class, AirElemental.class, Island.class})
    @DisplayName("Hard AI casts Cryptic Command with its choose-two target")
    void castsCrypticCommandWithChooseTwoTarget() {
        HardAiDecisionEngine ai = createHardAi(player1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());
        givePlayerIslands(player1, 4);

        Permanent target = new Permanent(new AirElemental());
        target.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(target);
        harness.setHand(player1, List.of(new CrypticCommand()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Cryptic Command");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
    }

    @Test
    @CardUsed({MishrasCommand.class, CharixTheRagingIsle.class, Mountain.class})
    @DisplayName("Hard AI leaves mana for a target's tax when it announces a modal spell's X, and pays both")
    void announcesModalXItCanPayBesideTargetingTax() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        givePlayerMountains(player1, 8);
        Permanent charix = harness.addToBattlefieldAndReturn(player2, new CharixTheRagingIsle());
        MishrasCommand command = new MishrasCommand();
        harness.setHand(player1, List.of(command));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(command.getId());
            assertThat(entry.getTargetIds()).contains(charix.getId());
            assertThat(entry.getXValue()).isEqualTo(5);
        });
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(Permanent::isTapped).hasSize(8);
    }

    @Test
    @CardUsed({KolaghansCommand.class, Forest.class})
    @DisplayName("Hard AI gives Kolaghan's Command a target for each chosen targeted mode")
    void castsKolaghansCommandWithTargetForEachChosenMode() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.setGraveyard(player1, List.of());
        harness.setHand(player2, new ArrayList<>(List.of(new Forest())));
        KolaghansCommand command = new KolaghansCommand();
        harness.setHand(player1, List.of(command));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        var plan = ai.prepareModalSpellCast(gd, command);

        assertThat(plan.targetId()).isNull();
        assertThat(plan.targetIds()).containsExactly(player2.getId(), player2.getId());
        harness.getGameService().playCard(gd, player1, CastRequest.forCard(0).xValue(plan.modeIndex())
                .targetId(plan.targetId()).targetIds(plan.targetIds()).build());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Hard AI supplies a modal option's explicit player target")
    void castsModalSpellWithExplicitPlayerTarget() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        givePlayerMountains(player1, 1);
        Permanent plains = new Permanent(plains());
        plains.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(plains);
        Permanent ordinaryPermanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card modalSpell = new Card();
        modalSpell.setName("Draw and Bolt");
        modalSpell.setType(CardType.SORCERY);
        modalSpell.setManaCost("{R}{W}");
        modalSpell.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw for target", new DrawCardEffect(1),
                        new PlayerPredicateTargetFilter(
                                new PlayerRelationPredicate(PlayerRelation.ANY),
                                "Target must be a player")),
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)))));
        harness.setHand(player1, List.of(modalSpell));

        HardAiDecisionEngine ai = createHardAi(player1);
        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(player2.getId());
        assertThat(gd.stack.getFirst().getTargetId()).isNotEqualTo(ordinaryPermanent.getId());
    }

    @Test
    @DisplayName("Hard AI casts Pyrrhic Strike's single mode without paying blight")
    void castsSingleModeWithoutPayingOptionalBlight() {
        HardAiDecisionEngine ai = createHardAi(player1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());

        for (int i = 0; i < 3; i++) {
            Permanent plains = new Permanent(plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(plains);
        }
        Permanent blightCreature = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        harness.setHand(player1, List.of(new PyrrhicStrike()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(artifact.getId());
        assertThat(blightCreature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Hard AI does not cast Ajani's Response at an unaffordable untapped target")
    void doesNotCastTargetReducedSpellAtUnaffordableTarget() {
        HardAiDecisionEngine ai = createHardAi(player1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());

        Permanent plains = new Permanent(plains());
        plains.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(plains);
        givePlayerIslands(player1, 2);

        Permanent ownTappedCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        ownTappedCreature.setSummoningSick(false);
        ownTappedCreature.tap();
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponentCreature.setSummoningSick(false);
        harness.setHand(player1, List.of(new AjanisResponse()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                .allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @CardUsed({Pacifism.class, TerrorOfThePeaks.class})
    @DisplayName("Hard AI does not cast at a creature whose targeting life cost it can't pay, and does once it can")
    void castsAtTerrorOfThePeaksOnlyWithTheLifeForIt() {
        HardAiDecisionEngine ai = createHardAi(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player1, plains());
        }
        harness.addToBattlefield(player2, new TerrorOfThePeaks());
        Pacifism pacifism = new Pacifism();
        harness.setHand(player1, List.of(pacifism));
        harness.setLife(player1, 2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(pacifism);
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(Permanent::isTapped);

        harness.setLife(player1, 20);
        harness.clearPriorityPassed();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == pacifism);
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Hard AI leaves mana untapped when a targeting tax makes a spell unaffordable")
    void leavesManaUntappedWhenTargetingTaxMakesSpellUnaffordable() {
        HardAiDecisionEngine ai = createHardAi(player1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        for (int i = 0; i < 2; i++) {
            Permanent plains = new Permanent(plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(plains);
        }

        Permanent kopala = new Permanent(new com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves());
        kopala.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(kopala);

        com.github.laxika.magicalvibes.cards.p.Pacifism pacifism =
                new com.github.laxika.magicalvibes.cards.p.Pacifism();
        harness.setHand(player1, List.of(pacifism));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(pacifism);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().hasType(CardType.LAND))
                .allMatch(permanent -> !permanent.isTapped());
    }

    @Test
    @DisplayName("Hard AI leaves mana untapped when its chosen target adds an unaffordable surcharge")
    void leavesManaUntappedWhenChosenTargetAddsOwnSurcharge() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        Card relicCard = new Card();
        relicCard.setName("Relic");
        relicCard.setType(CardType.ARTIFACT);
        harness.addToBattlefield(player2, relicCard);
        harness.addToBattlefield(player2, new SerraAngel());
        VanishIntoEternity vanish = new VanishIntoEternity();
        harness.setHand(player1, List.of(vanish));
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(vanish);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
    }

    @Test
    @DisplayName("Hard AI supplies both targets for Blinding Beam's tap mode")
    void castsBlindingBeamWithTwoTargetCreatures() {
        HardAiDecisionEngine ai = createHardAi(player1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());

        for (int i = 0; i < 3; i++) {
            Permanent plains = new Permanent(plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(plains);
        }

        Permanent firstTarget = new Permanent(new AirElemental());
        Permanent secondTarget = new Permanent(new AirElemental());
        gd.playerBattlefields.get(player2.getId()).add(firstTarget);
        gd.playerBattlefields.get(player2.getId()).add(secondTarget);
        harness.setHand(player1, List.of(new BlindingBeam()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Blinding Beam");
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactlyInAnyOrder(firstTarget.getId(), secondTarget.getId());
    }

    @Test
    @DisplayName("Hard AI allows one permanent for both Reign of Chaos targets")
    void castsReignOfChaosWithSharedTarget() {
        HardAiDecisionEngine ai = createHardAi(player1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        givePlayerMountains(player1, 4);

        Permanent target = new Permanent(whitePlainsCreature());
        gd.playerBattlefields.get(player2.getId()).add(target);
        harness.setHand(player1, List.of(new ReignOfChaos()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Reign of Chaos");
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactly(target.getId(), target.getId());
    }

    @Test
    @DisplayName("Hard AI does not cast Steel Sabotage when no mode has valid targets")
    void doesNotCastSteelSabotageWhenNoValidMode() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        Permanent island = new Permanent(new Island());
        island.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(island);

        harness.setHand(player1, List.of(new SteelSabotage()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Hard AI does not cast Unbury when neither mode has a legal graveyard target")
    void doesNotCastUnburyWithoutCreatureInGraveyard() {
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        givePlayerSwamps(player1, 2);
        gd.playerGraveyards.get(player1.getId()).add(new HolyDay());
        harness.setHand(player1, List.of(new Unbury()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(player1.getId())).singleElement()
                .isInstanceOf(Unbury.class);
    }

    @Test
    @DisplayName("Hard AI does not cast Thwart the Grave without a creature card in its graveyard")
    void doesNotCastThwartTheGraveWithoutCreatureInGraveyard() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        givePlayerSwamps(player1, 6);
        harness.setGraveyard(player1, List.of(new HolyDay()));
        ThwartTheGrave thwart = new ThwartTheGrave();
        harness.setHand(player1, List.of(thwart));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(thwart);
    }

    @Test
    @DisplayName("Hard AI casts Thwart the Grave targeting the creature card among other cards in its graveyard")
    void castsThwartTheGraveTargetingCreatureInGraveyard() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        givePlayerSwamps(player1, 6);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(new HolyDay(), bears));
        ThwartTheGrave thwart = new ThwartTheGrave();
        harness.setHand(player1, List.of(thwart));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(thwart.getId());
            assertThat(entry.getTargetCardIds()).containsExactly(bears.getId());
        });
    }

    @Test
    @CardUsed({KazuulsFury.class, Mountain.class})
    @DisplayName("Hard AI does not cast Kazuul's Fury without a creature to sacrifice")
    void doesNotCastKazuulsFuryWithoutCreature() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        harness.forceStep(TurnStep.DRAW);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        KazuulsFury fury = new KazuulsFury();
        harness.setHand(player1, List.of(fury));
        harness.setLife(player2, 2);

        assertThat(ai.prepareModalSpellCast(gd, fury)).isNull();

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(fury);
    }

    @Test
    @CardUsed({KazuulsFury.class, KazuulsCliffs.class, GrizzlyBears.class, Mountain.class})
    @DisplayName("Hard AI picks Kazuul's Fury's spell face only with a creature to sacrifice, else its land face")
    void picksKazuulsFuryFaceByItsSacrifice() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        KazuulsFury fury = new KazuulsFury();
        harness.setHand(player1, List.of(fury));

        assertThat(ai.prepareModalSpellCast(gd, fury).modeIndex()).isEqualTo(1);

        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThat(ai.prepareModalSpellCast(gd, fury).modeIndex()).isZero();
    }

    @Test
    @DisplayName("Hard AI does not cast Shrapnel Blast when its mana needs every artifact it could sacrifice")
    void doesNotSacrificeAPetalShrapnelBlastNeedsForMana() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new LotusPetal());
        harness.addToBattlefield(player1, new LotusPetal());
        ShrapnelBlast blast = new ShrapnelBlast();
        harness.setHand(player1, List.of(blast));
        harness.setLife(player2, 5);

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(blast);
    }

    @Test
    @DisplayName("Hard AI casts Shrapnel Blast with two Lotus Petals for mana by sacrificing its other artifact")
    void sacrificesTheArtifactShrapnelBlastNeedsNoManaFrom() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new LotusPetal());
        harness.addToBattlefield(player1, new LotusPetal());
        harness.addToBattlefield(player1, new Ornithopter());
        ShrapnelBlast blast = new ShrapnelBlast();
        harness.setHand(player1, List.of(blast));
        harness.setLife(player2, 5);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(blast.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Hard AI does not cast Sinister Waltz with only two creature cards in its graveyard")
    void doesNotCastSinisterWaltzWithTwoCreatureCards() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        givePlayerSwamps(player1, 4);
        harness.addToBattlefield(player1, new Mountain());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new HolyDay(), new GrizzlyBears()));
        SinisterWaltz waltz = new SinisterWaltz();
        harness.setHand(player1, List.of(waltz));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(waltz);
    }

    @Test
    @DisplayName("Hard AI casts Sinister Waltz targeting the three creature cards in its graveyard")
    void castsSinisterWaltzTargetingThreeCreatureCards() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        givePlayerSwamps(player1, 4);
        harness.addToBattlefield(player1, new Mountain());
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        GrizzlyBears third = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, new HolyDay(), second, third));
        SinisterWaltz waltz = new SinisterWaltz();
        harness.setHand(player1, List.of(waltz));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(waltz.getId());
            assertThat(entry.getTargetCardIds())
                    .containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId());
        });
    }

    @Test
    @DisplayName("Hard AI does not cast Victimize without two creature cards in its graveyard")
    void doesNotCastVictimizeWithoutTwoCreatureCardsInGraveyard() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        givePlayerSwamps(player1, 3);
        gd.playerGraveyards.get(player1.getId()).add(new HolyDay());
        Victimize victimize = new Victimize();
        harness.setHand(player1, List.of(victimize));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(victimize);
    }

    @Test
    @DisplayName("Hard AI casts Torrent of Souls at a player without its optional graveyard target")
    void castsTorrentOfSoulsWithoutOptionalGraveyardTarget() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        givePlayerSwamps(player1, 2);
        givePlayerMountains(player1, 3);
        TorrentOfSouls torrentOfSouls = new TorrentOfSouls();
        harness.setHand(player1, List.of(torrentOfSouls));

        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(torrentOfSouls);
        StackEntry spell = gd.stack.getFirst();
        assertThat(spell.targetSlots()).extracting(spell::targetAt).containsExactly(player2.getId());
    }

    @Test
    @DisplayName("Hard AI skips Steel Sabotage (no valid mode) and casts another available spell")
    void skipsModalSpellAndCastsAlternative() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
        ai.setMctsEngine(new MCTSEngine(HeadlessSimulationContext.getSimulator(), 42L, 32));

        harness.forceActivePlayer(player1);
        // With one sorcery-speed option after combat, the evaluator chooses the spell
        // directly instead of a rollout deciding whether to wait until after combat.
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        // 2 Plains for Pacifism ({1}{W})
        for (int i = 0; i < 2; i++) {
            Permanent plains = new Permanent(new com.github.laxika.magicalvibes.cards.p.Plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(plains);
        }

        // Opponent has a creature (Pacifism target)
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        // Steel Sabotage has no valid mode (no artifacts), but Pacifism is castable
        harness.setHand(player1, List.of(new SteelSabotage(), new com.github.laxika.magicalvibes.cards.p.Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should skip Steel Sabotage and cast Pacifism
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Pacifism");
    }

    @Test
    @DisplayName("Hard AI casts Steel Sabotage to bounce artifact creature on opponent's battlefield")
    void castsSteelSabotageToBounceArtifact() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        // Set up as opponent's turn, end step — good timing for REMOVAL instants
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        gd.priorityPassedBy.add(player2.getId());

        Permanent island = new Permanent(new Island());
        island.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(island);

        // Artifact creature so bounce evaluator gives positive value (creature score)
        Card artifactCreature = new Card();
        artifactCreature.setName("Test Artifact Creature");
        artifactCreature.setType(CardType.ARTIFACT);
        artifactCreature.setAdditionalTypes(Set.of(CardType.CREATURE));
        artifactCreature.setPower(3);
        artifactCreature.setToughness(3);
        Permanent artifactPerm = new Permanent(artifactCreature);
        gd.playerBattlefields.get(player2.getId()).add(artifactPerm);

        harness.setHand(player1, List.of(new SteelSabotage()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Steel Sabotage");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(artifactPerm.getId());
    }

    @Test
    @DisplayName("Hard AI casts Slagstorm to wipe opponent's creatures")
    void castsSlagstorm() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
        // This test guards the deterministic board-wipe evaluation (SpellEvaluator), not the
        // search: wiping a single bear is a thin cast-vs-pass margin for MCTS, whose search
        // varies run-to-run with map ordering of the game's random UUIDs — so force the
        // evaluator fallback instead.
        MCTSEngine failingMcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(failingMcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenThrow(new RuntimeException("MCTS disabled for test"));
        ai.setMctsEngine(failingMcts);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        for (int i = 0; i < 3; i++) {
            Permanent mountain = new Permanent(new Mountain());
            mountain.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(mountain);
        }

        // Opponent has creatures so board wipe evaluator gives positive value
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        harness.setHand(player1, List.of(new Slagstorm()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Slagstorm");
    }

    @Test
    @DisplayName("Hard AI casts Fit of Rage on an undersized opponent creature to enable Smite the Monstrous")
    void pumpsUndersizedCreatureToEnableSizeGatedRemoval() {
        HardAiDecisionEngine ai = createHardAi(player1);
        // Deterministic evaluator path — the cast-vs-pass margin for this two-spell
        // setup is thin for MCTS under UUID map-ordering noise.
        MCTSEngine failingMcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(failingMcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenThrow(new RuntimeException("MCTS disabled for test"));
        ai.setMctsEngine(failingMcts);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        // Opponent's only creature is below Smite's power-4 gate; AI has no creatures
        Permanent oppBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()); // 2/2

        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.setHand(player1, List.of(new FitOfRage(), new SmiteTheMonstrous()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // The critical combo setup: pump the undersized threat so Smite becomes legal
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Fit of Rage");
        assertThat(gd.stack.getFirst().getTargetId())
                .withFailMessage("Hard AI should Fit of Rage the opponent's 2/2 to enable Smite (power 4+), "
                        + "not refuse the cast or pump an empty board")
                .isEqualTo(oppBears.getId());
    }

    @Test
    @DisplayName("Hard AI limits attackers when attack tax is present")
    void limitsAttackersWhenAttackTaxPresent() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());

        // Player 2 (human/opponent) controls Baird (tax {1} per attacker)
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(baird);

        // AI (player1) has 3 creatures and only 1 Plains
        Permanent plains = new Permanent(plains());
        plains.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(plains);
        for (int i = 0; i < 3; i++) {
            Permanent bears = new Permanent(new GrizzlyBears());
            bears.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(bears);
        }

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1.getId()));

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // At most 1 creature should be attacking (can only afford {1} tax)
        long attackingCount = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isAttacking)
                .count();
        assertThat(attackingCount).isLessThanOrEqualTo(1);
    }

    @Test
    @DisplayName("Hard AI casts Skaab Ruinator when graveyard has 3 creature cards")
    void castsSkaabRuinatorWithThreeCreatures() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        // Add 3 Islands for mana
        for (int i = 0; i < 3; i++) {
            Permanent island = new Permanent(new com.github.laxika.magicalvibes.cards.i.Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(island);
        }

        gd.playerGraveyards.get(player1.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(player1.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(player1.getId()).add(new GrizzlyBears());

        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.s.SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Skaab Ruinator");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Hard AI casts Skaab Ruinator selecting only creatures from mixed graveyard")
    void castsSkaabRuinatorFromMixedGraveyard() {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, player1.getId(), "Alice");
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();

        for (int i = 0; i < 3; i++) {
            Permanent island = new Permanent(new com.github.laxika.magicalvibes.cards.i.Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(island);
        }

        gd.playerGraveyards.get(player1.getId()).add(new com.github.laxika.magicalvibes.cards.h.HolyDay());
        gd.playerGraveyards.get(player1.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(player1.getId()).add(new com.github.laxika.magicalvibes.cards.h.HolyDay());
        gd.playerGraveyards.get(player1.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(player1.getId()).add(new GrizzlyBears());

        harness.setHand(player1, List.of(new com.github.laxika.magicalvibes.cards.s.SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Skaab Ruinator");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .allMatch(c -> c.getName().equals("Holy Day"));
    }

    @Test
    @DisplayName("Hard AI exiles only cards matching an ExileX graveyard cost")
    void castsExileXCostFromMixedGraveyard() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        Card spell = new Card();
        spell.setName("Mixed Graveyard Spell");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{B}");
        spell.addCastingCost(com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost.x(CardType.CREATURE));
        spell.addSpellEffect(new com.github.laxika.magicalvibes.model.effect.DrawCardEffect(1));

        harness.setGraveyard(player1, List.of(new HolyDay(), new GrizzlyBears(), new HolyDay()));
        harness.setHand(player1, List.of(spell));

        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Holy Day", "Holy Day");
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
    @DisplayName("Hard AI casts Sheer Drop for its mana cost without choosing awaken's land target")
    void castsSheerDropWithoutAwakenLandTarget() {
        pinLibrariesAndHands();
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefieldAndReturn(player2, new Plains()).setSummoningSick(false);
        }
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        angel.tap();
        SheerDrop sheerDrop = new SheerDrop();
        harness.setHand(player2, List.of(sheerDrop));
        HardAiDecisionEngine ai = createHardAi(player2, 100);
        giveAiPriority(player2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(sheerDrop);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(angel.getId());
        assertThat(gd.stack.getFirst().isAlternateCost()).isFalse();
    }

    @Test
    @DisplayName("Hard AI casts Planar Outburst for its mana cost with no target, not awaken's land target")
    void castsPlanarOutburstWithoutAwakenLandTarget() {
        pinLibrariesAndHands();
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefieldAndReturn(player2, new Plains()).setSummoningSick(false);
        }
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        PlanarOutburst outburst = new PlanarOutburst();
        harness.setHand(player2, List.of(outburst));
        HardAiDecisionEngine ai = createHardAi(player2, 100);
        giveAiPriority(player2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(outburst);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds()).isEmpty();
        assertThat(gd.stack.getFirst().isAlternateCost()).isFalse();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(angel, bears);
    }

    @Test
    @DisplayName("Hard AI casts Longstalk Brawl without the gift, choosing both creatures that fight")
    void castsLongstalkBrawlWithBothTargetsWithoutGift() {
        pinLibrariesAndHands();
        harness.addToBattlefield(player2, new Forest());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        LongstalkBrawl brawl = new LongstalkBrawl();
        harness.setHand(player2, List.of(brawl));
        HardAiDecisionEngine ai = createHardAi(player2);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
        giveAiPriority(player2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(brawl);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactly(giant.getId(), bears.getId());

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Hard AI casts Wildfire Howl with no target, not the any-target only a promised gift allows")
    void castsWildfireHowlWithoutGiftOnlyTarget() {
        pinLibrariesAndHands();
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefieldAndReturn(player2, new Mountain()).setSummoningSick(false);
        }
        Permanent firstBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        WildfireHowl howl = new WildfireHowl();
        harness.setHand(player2, List.of(howl));
        HardAiDecisionEngine ai = createHardAi(player2);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
        giveAiPriority(player2);
        int opponentLife = gd.getLife(player1.getId());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(howl);
        assertThat(gd.stack.getFirst().getTargetId()).isNull();
        assertThat(gd.stack.getFirst().getTargetIds()).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(firstBears, secondBears);
        assertThat(gd.getLife(player1.getId())).isEqualTo(opponentLife);
    }

    @Test
    @DisplayName("Hard AI casts Grafted Growth on its own land without its ETB trigger's creature target")
    void castsGraftedGrowthWithOnlyItsEnchantTarget() {
        pinLibrariesAndHands();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).setSummoningSick(false);
        List<UUID> ownForestIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            forest.setSummoningSick(false);
            ownForestIds.add(forest.getId());
        }
        GraftedGrowth graftedGrowth = new GraftedGrowth();
        harness.setHand(player2, List.of(graftedGrowth));
        HardAiDecisionEngine ai = createHardAi(player2);
        giveAiPriority(player2);

        assertThat(ai.tryCastSpell(gd)).isTrue();

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(graftedGrowth);
            assertThat(entry.getTargetId()).isIn(ownForestIds);
            assertThat(entry.getTargetIds()).isNullOrEmpty();
        });
    }

    @Test
    @CardUsed({SoaringStoneglider.class, Plains.class, Island.class, GrizzlyBears.class})
    @DisplayName("Hard AI exiles two graveyard cards for Soaring Stoneglider when its lands cover only {2}{W}")
    void castsSoaringStonegliderByExilingGraveyardCards() {
        HardAiDecisionEngine ai = createStonegliderCastingAi();
        givePlayerRealPlains(player1, 3);
        Card first = new Island();
        Card second = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second));
        SoaringStoneglider stoneglider = new SoaringStoneglider();
        harness.setHand(player1, List.of(stoneglider));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == stoneglider);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @CardUsed({SoaringStoneglider.class, Island.class})
    @DisplayName("Hard AI pays {1}{W} from its pool for Soaring Stoneglider when its graveyard holds fewer than two cards")
    void castsSoaringStonegliderByPayingManaAlternative() {
        HardAiDecisionEngine ai = createStonegliderCastingAi();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        Card lone = new Island();
        harness.setGraveyard(player1, List.of(lone));
        SoaringStoneglider stoneglider = new SoaringStoneglider();
        harness.setHand(player1, List.of(stoneglider));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == stoneglider);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(lone);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    /** A Hard AI for player1 whose search picks the hand's first card, holding priority in its main phase. */
    private HardAiDecisionEngine createStonegliderCastingAi() {
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        ai.setMctsEngine(mcts);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        return ai;
    }

    private void givePlayerRealPlains(Player player, int count) {
        for (int i = 0; i < count; i++) {
            Permanent plains = new Permanent(new Plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(player.getId()).add(plains);
        }
    }

    @Test
    @CardUsed({PorcelainLegionnaire.class, Forest.class})
    @DisplayName("Hard AI begins a Phyrexian mana spell only when it can pay it without its last life")
    void castsPhyrexianManaSpellOnlyWithLifeToSpare() {
        HardAiDecisionEngine ai = createStonegliderCastingAi();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        PorcelainLegionnaire legionnaire = new PorcelainLegionnaire();
        harness.setHand(player1, List.of(legionnaire));

        for (int life : new int[]{1, 2}) {
            harness.setLife(player1, life);
            assertThat(ai.isSpellCastable(gd, legionnaire,
                    ai.manaManager.buildVirtualManaPool(gd, player1.getId()))).as("at %d life", life).isFalse();
        }

        harness.setLife(player1, 3);
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == legionnaire);
        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed({UlalekFusedAtrocity.class, CovetedJewel.class, Forest.class, Swamp.class, Island.class, Mountain.class})
    @DisplayName("Hard AI begins a five-color spell only when three mana of any one color leaves no color short")
    void countsManaOfAnyOneColorAsOneColor() {
        HardAiDecisionEngine ai = createStonegliderCastingAi();
        harness.addToBattlefield(player1, new CovetedJewel());
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        UlalekFusedAtrocity ulalek = new UlalekFusedAtrocity();
        harness.setHand(player1, List.of(ulalek));

        assertThat(ai.isSpellCastable(gd, ulalek,
                ai.manaManager.buildVirtualManaPool(gd, player1.getId()))).isFalse();

        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Mountain());
        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == ulalek);
    }

    @Test
    @CardUsed({ConsumeSpirit.class, TalismanOfIndulgence.class, Swamp.class, Forest.class})
    @DisplayName("Hard AI taps a source of several colors for the color a restricted X needs")
    void tapsSourceOfSeveralColorsForRestrictedX() {
        HardAiDecisionEngine ai = createStonegliderCastingAi();
        harness.addToBattlefield(player1, new TalismanOfIndulgence());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        ConsumeSpirit consumeSpirit = new ConsumeSpirit();
        harness.setHand(player1, List.of(consumeSpirit));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == consumeSpirit && entry.getXValue() == 2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({SublimeEpiphany.class, StandardBearer.class, HillGiant.class, Island.class})
    @DisplayName("Hard AI targets an opponent's Flagbearer with the mode it picks for a modal spell")
    void targetsFlagbearerWithModalSpell() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(player2.getId());
        harness.addToBattlefield(player2, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(player2, new StandardBearer());
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(player1, new Island());
        }
        SublimeEpiphany epiphany = new SublimeEpiphany();
        harness.setHand(player1, List.of(epiphany));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(epiphany.getId());
            assertThat(entry.getTargetId()).isEqualTo(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({Terminate.class, StandardBearer.class, HillGiant.class, Swamp.class, Mountain.class})
    @DisplayName("Hard AI aims removal at an opponent's Flagbearer rather than at a greater threat")
    void targetsFlagbearerWithSingleTargetRemoval() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(player2.getId());
        harness.addToBattlefield(player2, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(player2, new StandardBearer());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Mountain());
        Terminate terminate = new Terminate();
        harness.setHand(player1, List.of(terminate));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(terminate);
            assertThat(entry.getTargetId()).isEqualTo(flagbearer.getId());
        });
    }

    @Test
    @CardUsed({RecklessSpite.class, StandardBearer.class, HillGiant.class, AvatarOfMight.class, Swamp.class})
    @DisplayName("Hard AI makes an opponent's Flagbearer one of a multi-target spell's targets")
    void targetsFlagbearerWithMultiTargetSpell() {
        HardAiDecisionEngine ai = createHardAi(player1);
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        gd.priorityPassedBy.add(player2.getId());
        harness.addToBattlefield(player2, new HillGiant());
        Permanent flagbearer = harness.addToBattlefieldAndReturn(player2, new StandardBearer());
        Permanent threat = harness.addToBattlefieldAndReturn(player2, new AvatarOfMight());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        RecklessSpite recklessSpite = new RecklessSpite();
        harness.setHand(player1, List.of(recklessSpite));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(recklessSpite);
            assertThat(entry.getTargetIds()).containsExactly(flagbearer.getId(), threat.getId());
        });
    }

    @Test
    @CardUsed({LeylineTyrant.class, Forest.class, Mountain.class})
    @DisplayName("Hard AI pays \"any amount of {R}\" with its red mana only, leaving other mana alone")
    void paysAnyAmountOfRedWithRedManaOnly() {
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        gd.status = GameStatus.RUNNING;
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent firstMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent secondMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.addMana(player1, ManaColor.GREEN, 1);
        Permanent tyrant = harness.addToBattlefieldAndReturn(player1, new LeylineTyrant());
        tyrant.setMarkedDamage(5);
        harness.runStateBasedActions();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
        assertThat(forest.isTapped()).isFalse();
        assertThat(firstMountain.isTapped()).isTrue();
        assertThat(secondMountain.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @CardUsed({WaxmaneBaku.class, GrizzlyBears.class})
    @DisplayName("Hard AI removes one ki counter for the one creature it targeted with Waxmane Baku")
    void announcesAsManyTargetsAsXForWaxmaneBaku() {
        HardAiDecisionEngine ai = createHardAi(player1);
        giveAiPriority(player1);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        Permanent baku = harness.addToBattlefieldAndReturn(player1, new WaxmaneBaku());
        baku.setCounterCount(CounterType.KI, 2);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int bakuIndex = gd.playerBattlefields.get(player1.getId()).indexOf(baku);
        harness.activateAbility(player1, bakuIndex, null, bears.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).hasSize(1);
        assertThat(baku.getCounterCount(CounterType.KI)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @CardUsed({WaxmaneBaku.class, GrizzlyBears.class, Plains.class})
    @DisplayName("Hard AI passes priority rather than activate Waxmane Baku without ki counters")
    void passesRatherThanActivateWaxmaneBakuWithoutCounters() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1, 100);
        giveAiPriority(player1);
        harness.addToBattlefield(player1, new WaxmaneBaku());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.addToBattlefield(player2, new GrizzlyBears());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.priorityPassedBy).contains(player1.getId());
        assertThat(plains.isTapped()).isFalse();
    }

    @Test
    @CardUsed({CandelabraOfTawnos.class, Forest.class})
    @DisplayName("Hard AI passes priority rather than activate Candelabra of Tawnos, whose X it can't announce")
    void passesRatherThanActivateCandelabraOfTawnos() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1, 100);
        giveAiPriority(player1);
        Permanent candelabra = harness.addToBattlefieldAndReturn(player1, new CandelabraOfTawnos());
        harness.addToBattlefield(player1, new Forest());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(candelabra.isTapped()).isFalse();
        assertThat(gd.priorityPassedBy).contains(player1.getId());
    }

    @Test
    @CardUsed({TheColossalDreadmaw.class, ColossalDreadmaw.class, Splinterfright.class, Forest.class})
    @DisplayName("Hard AI casts a creature as itself when it can't pay to cast it as Colossal Dreadmaw")
    void castsCreatureAsItselfWithTheColossalDreadmaw() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1, 100);
        giveAiPriority(player1);
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new Splinterfright()));
        // Without a big enough blocker, the AI dies to the opponent's attacker.
        harness.setLife(player1, 5);
        harness.addToBattlefield(player2, new ColossalDreadmaw());
        harness.setGraveyard(player1, Stream.generate(() -> (Card) new ColossalDreadmaw()).limit(10).toList());
        Permanent source = harness.addToBattlefieldAndReturn(player1, new TheColossalDreadmaw());
        source.tap();
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Forest());
        }

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).singleElement()
                .satisfies(spell -> assertThat(spell.getCard().getName()).isEqualTo("Splinterfright"));
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof Forest && permanent.isTapped())).hasSize(3);
    }

    @Test
    @CardUsed({DiamondLion.class, VectisGloves.class})
    @DisplayName("Hard AI does not sacrifice Diamond Lion for the mana to equip it")
    void doesNotSacrificeEquipTargetForItsMana() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.setHand(player1, List.of());
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent gloves = harness.addToBattlefieldAndReturn(player1, new VectisGloves());
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.ActivateAbility(gloves.getId(), 0, null, lion.getId()));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(lion, gloves);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({DiamondLion.class, VectisGloves.class, Mountain.class})
    @DisplayName("Hard AI taps its lands to equip Diamond Lion")
    void equipsManaSacrificeCreatureWithOtherMana() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.setHand(player1, List.of());
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent gloves = harness.addToBattlefieldAndReturn(player1, new VectisGloves());
        givePlayerMountains(player1, 2);
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.ActivateAbility(gloves.getId(), 0, null, lion.getId()));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(lion);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(lion.getId()));
    }

    @Test
    @CardUsed({LotusPetal.class, VectisGloves.class, GrizzlyBears.class})
    @DisplayName("Hard AI equips Grizzly Bears after sacrificing artifacts that stood before the Equipment for mana")
    void activatesAbilityAfterSacrificingEarlierPermanentForMana() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.setHand(player1, List.of());
        harness.addToBattlefield(player1, new LotusPetal());
        harness.addToBattlefield(player1, new LotusPetal());
        Permanent gloves = harness.addToBattlefieldAndReturn(player1, new VectisGloves());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.ActivateAbility(gloves.getId(), 0, null, bears.getId()));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(gloves, bears);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(bears.getId()));
    }

    @Test
    @CardUsed({DiamondLion.class, VectisGloves.class, GrizzlyBears.class})
    @DisplayName("Hard AI doesn't sacrifice a creature for the mana to equip another")
    void keepsManaCreatureRatherThanEquip() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.setHand(player1, List.of());
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent gloves = harness.addToBattlefieldAndReturn(player1, new VectisGloves());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        HardAiDecisionEngine ai = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.ActivateAbility(gloves.getId(), 0, null, bears.getId()));
        ai.setMctsEngine(mcts);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(lion, gloves, bears);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({DiamondLion.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Hard AI doesn't count on Diamond Lion's mana, which can't be made while casting, for a creature in hand")
    void doesNotCountInstantSpeedManaForSpell() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        HardAiDecisionEngine ai = createHardAi(player1);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        Permanent lion = harness.addToBattlefieldAndReturn(player1, new DiamondLion());
        lion.setSummoningSick(false);
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        assertThat(ai.buildSpellCastingPlan(gd, 0, null, false)).isNull();
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.GAME_STATE);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(lion, forest);
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @CardUsed({NilsDisciplineEnforcer.class, GrizzlyBears.class, Forest.class})
    @DisplayName("Hard AI holds back a creature with a counter when it can't pay Nils, Discipline Enforcer's tax")
    void holdsBackCounteredCreatureWhenNilsTaxIsUnaffordable() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        Permanent nils = harness.addToBattlefieldAndReturn(player2, new NilsDisciplineEnforcer());
        nils.tap();
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1.getId()));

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
    @DisplayName("Hard AI pays Nils, Discipline Enforcer's tax of one mana for each counter on the attacker")
    void paysNilsTaxForEachCounterOnAttacker() {
        pinLibrariesAndHands();
        HardAiDecisionEngine ai = createHardAi(player1);
        Permanent nils = harness.addToBattlefieldAndReturn(player2, new NilsDisciplineEnforcer());
        nils.tap();
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1.getId()));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), attacker.getId())).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof Forest && permanent.isTapped())).hasSize(2);
    }

    @Test
    @CardUsed({SpoilsOfWar.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("Hard AI holds Spoils of War when it can't pay for the X its text defines")
    void holdsSpoilsOfWarWhenDefinedXIsUnaffordable() {
        pinLibrariesAndHands();
        Player human = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
    @DisplayName("Hard AI casts Spoils of War for exactly the X its text defines, whatever more it could pay")
    void castsSpoilsOfWarForDefinedX() {
        pinLibrariesAndHands();
        Player human = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
    @DisplayName("Hard AI taps its creatures and artifacts once each for a waterbend cost and improvise")
    void waterbendsBesideImprovise() {
        pinLibrariesAndHands();
        Player human = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
            assertThat(engine.executeSpellCast(game, plan, "AI (Hard)")).isTrue();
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
    @DisplayName("Hard AI doesn't begin a waterbend cast payable only by tapping an artifact for improvise too")
    void holdsWaterbendSpellPayableOnlyByTappingArtifactTwice() {
        pinLibrariesAndHands();
        Player human = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
    @DisplayName("Hard AI waterbends for the greatest X it can pay, counting an animated Forest only once")
    void waterbendsWithoutCountingAnimatedForestTwice() {
        pinLibrariesAndHands();
        Player human = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
            assertThat(engine.executeSpellCast(game, plan, "AI (Hard)")).isTrue();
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
    @DisplayName("Hard AI announces no more X than its sources of the colors that may pay X can make")
    void announcesRestrictedXWithinItsColoredSources() {
        pinLibrariesAndHands();
        Player human = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
            assertThat(engine.executeSpellCast(game, plan, "AI (Hard)")).isTrue();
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
    @DisplayName("Hard AI casting a one-target-per-player spell for free targets one permanent of each player")
    void freeCastTargetsOnePermanentOfEachPlayer() {
        Player human = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
    @DisplayName("Hard AI chooses no mode for Hullbreaker Horror when it could only return its own permanents")
    void declinesHullbreakerHorrorModeThatOnlyHitsItself() {
        Player opponent = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
    @DisplayName("Hard AI returns an opponent's permanent with Hullbreaker Horror, not its own")
    void returnsOpponentsPermanentWithHullbreakerHorror() {
        Player opponent = player2;
        Player caster = player1;
        GameData game = gd;
        HardAiDecisionEngine engine = createHardAi(player1);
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
    @DisplayName("Hard AI lowers X when the spell's mana value at a greater X would leave too few legal targets")
    void lowersXOfXTargetSpellForProtectionFromManaValue() {
        Player opponent = player2;
        Player caster = player1;
        GameData game = gd;
        pinLibrariesAndHands();
        Permanent hawk = harness.addToBattlefieldAndReturn(opponent, new SuntailHawk());
        Permanent skulk = harness.addToBattlefieldAndReturn(opponent, new MistmeadowSkulk());
        WinterBlast blast = new WinterBlast();
        harness.setHand(caster, List.of(blast));
        harness.addMana(caster, ManaColor.GREEN, 3); // X=2 affordable, but mana value 3 can't target the Skulk
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        HardAiDecisionEngine engine = createHardAi(player1);
        MCTSEngine mcts = Mockito.mock(MCTSEngine.class);
        Mockito.when(mcts.search(any(), any(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new SimulationAction.BeginCast(0));
        engine.setMctsEngine(mcts);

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
    @DisplayName("Hard AI plans an X whose mana value the chosen target has no protection from")
    void lowersXOfSingleTargetSpellForProtectionFromManaValue() {
        Player opponent = player2;
        Player caster = player1;
        GameData game = gd;
        pinLibrariesAndHands();
        Permanent skulk = harness.addToBattlefieldAndReturn(opponent, new MistmeadowSkulk());
        skulk.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(caster, List.of(new Blaze()));
        harness.addMana(caster, ManaColor.RED, 4); // X=3 affordable, but only X=1 can target the Skulk
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        HardAiDecisionEngine engine = createHardAi(player1);

        AiDecisionEngine.SpellCastingPlan plan = engine.buildSpellCastingPlan(game, 0, skulk.getId(), true);

        assertThat(plan).isNotNull();
        assertThat(plan.targetId()).isEqualTo(skulk.getId());
        assertThat(plan.xValue()).isEqualTo(1);
    }

    @Test
    @CardUsed({EnclaveElite.class, Forest.class, GlacialWall.class, Island.class, PhyrexianAltar.class,
            Terminate.class, TreasureKeeper.class})
    @DisplayName("Hard AI casts a free spell unkicked when only a creature it keeps could pay the multikicker")
    void castsAFreeSpellUnkickedWhenItWontPay() {
        pinLibrariesAndHands();
        FreeMultikickerCast.assertKicked(harness, createHardAi(player1), player1, player2, 1, 0);
    }

    @Test
    @CardUsed({EnclaveElite.class, Forest.class, GlacialWall.class, Island.class, PhyrexianAltar.class,
            Terminate.class, TreasureKeeper.class})
    @DisplayName("Hard AI kicks a free spell as often as its lands pay for")
    void kicksAFreeSpellAsOftenAsItPays() {
        pinLibrariesAndHands();
        FreeMultikickerCast.assertKicked(harness, createHardAi(player1), player1, player2, 4, 2);
    }
}
