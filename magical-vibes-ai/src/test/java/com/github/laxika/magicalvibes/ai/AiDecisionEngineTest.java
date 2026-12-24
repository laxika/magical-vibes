package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.g.GoldmeadowStalwart;
import com.github.laxika.magicalvibes.cards.k.KinsbaileAspirant;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.cards.b.BeastMode;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.cards.t.TormentingVoice;
import java.util.HashSet;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.cards.b.BurnAtTheStake;
import com.github.laxika.magicalvibes.cards.p.PhyrexianTribute;
import com.github.laxika.magicalvibes.model.effect.CantBeChosenEffect;
import com.github.laxika.magicalvibes.cards.t.TyphoidRats;
import com.github.laxika.magicalvibes.cards.d.Drought;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.testutil.DelayedObligations;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.a.AlabasterPotion;
import com.github.laxika.magicalvibes.cards.h.HeliodsIntervention;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AshlingsCommand;
import com.github.laxika.magicalvibes.cards.a.AuraOfSilence;
import com.github.laxika.magicalvibes.cards.a.AngelicBlessing;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.a.AwakenerDruid;
import com.github.laxika.magicalvibes.cards.a.AvenCloudchaser;
import com.github.laxika.magicalvibes.cards.b.BairdStewardOfArgive;
import com.github.laxika.magicalvibes.cards.b.BirdsOfParadise;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BorrowedHostility;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.c.CrypticCommand;
import com.github.laxika.magicalvibes.cards.c.CorneredMarket;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.e.EvolvingWilds;
import com.github.laxika.magicalvibes.cards.d.DuelingGrounds;
import com.github.laxika.magicalvibes.cards.g.GoblinPiker;
import com.github.laxika.magicalvibes.cards.g.Guile;
import com.github.laxika.magicalvibes.cards.r.ReturnToTheRanks;
import com.github.laxika.magicalvibes.cards.r.RootboundCrag;
import com.github.laxika.magicalvibes.cards.s.SunpetalGrove;
import com.github.laxika.magicalvibes.cards.y.YavimayaCoast;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.e.EnergyBolt;
import com.github.laxika.magicalvibes.cards.e.EntrancingMelody;
import com.github.laxika.magicalvibes.cards.e.EagerCadet;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.i.InfernalPlunge;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KuldothaRebirth;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MakeshiftMauler;
import com.github.laxika.magicalvibes.cards.m.Mindslaver;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.n.NafsAsp;
import com.github.laxika.magicalvibes.cards.n.NornsAnnex;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.PhantomWarrior;
import com.github.laxika.magicalvibes.cards.p.PhyrexianMarauder;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.SkaabRuinator;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Slagstorm;
import com.github.laxika.magicalvibes.cards.s.SteelSabotage;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TorgaarFamineIncarnate;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.cards.u.UnburialRites;
import com.github.laxika.magicalvibes.cards.u.Unbury;
import com.github.laxika.magicalvibes.cards.v.Vivisection;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.cards.s.SphinxOfMagosi;
import com.github.laxika.magicalvibes.cards.c.CloseEncounter;
import com.github.laxika.magicalvibes.cards.m.MonstrousEmergence;
import com.github.laxika.magicalvibes.cards.c.CallerOfTheHunt;
import com.github.laxika.magicalvibes.cards.c.ChampionOfThePath;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CardUsedExtension;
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
import java.util.List;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("scryfall")
@ExtendWith(CardUsedExtension.class)
class AiDecisionEngineTest {

    private GameTestHarness harness;
    private Player human;
    private Player aiPlayer;
    private GameData gd;
    private EasyAiDecisionEngine ai;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        human = harness.getPlayer1();
        aiPlayer = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();

        FakeConnection aiConn = new FakeConnection("ai-test");
        harness.getSessionManager().registerPlayer(aiConn, aiPlayer.getId(), "Bob");
        ai = new EasyAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
    }

    /**
     * Sets up the game so the AI (player2) has priority in precombat main with an empty stack.
     */
    private void giveAiPriority() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
    }

    /**
     * Adds the given number of untapped Plains to the AI's battlefield.
     */
    private void giveAiPlains(int count) {
        for (int i = 0; i < count; i++) {
            Permanent plains = new Permanent(new Plains());
            plains.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(plains);
        }
    }

    /**
     * Adds the given number of untapped Mountains to the AI's battlefield.
     */
    private void giveAiMountains(int count) {
        for (int i = 0; i < count; i++) {
            Permanent mountain = new Permanent(new Mountain());
            mountain.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(mountain);
        }
    }

    /**
     * Adds a single untapped land of the given card class to a player's battlefield.
     */
    private Permanent addUntappedLand(Player player, Class<? extends Card> cardClass) {
        try {
            Permanent perm = new Permanent(cardClass.getDeclaredConstructor().newInstance());
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player.getId()).add(perm);
            return perm;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ===== Sacrifice cost checks =====

    @Test
    @DisplayName("AI skips spell with a sacrifice-an-artifact cost when no artifact on battlefield")
    void skipsSpellWithSacrificeArtifactCostWhenNoArtifact() {
        giveAiPriority();
        giveAiMountains(1);

        harness.setHand(aiPlayer, List.of(new KuldothaRebirth()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no artifact to sacrifice
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI skips spell with a sacrifice-a-creature cost when no creature on battlefield")
    void skipsSacrificeACreatureSpellWhenNoCreature() {
        giveAiPriority();
        giveAiMountains(1);

        harness.setHand(aiPlayer, List.of(new InfernalPlunge()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no creature to sacrifice
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI skips sacrifice-cost spell but casts another available spell")
    void castsOtherSpellWhenSacrificeCostCannotBePaid() {
        giveAiPriority();

        // Mountain + Forest so both KuldothaRebirth ({R}) and GrizzlyBears ({1}{G}) are affordable
        Permanent mountain = new Permanent(new Mountain());
        mountain.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(mountain);

        Permanent forest = new Permanent(new Forest());
        forest.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(forest);

        harness.setHand(aiPlayer, List.of(new KuldothaRebirth(), new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should skip KuldothaRebirth (no artifact) and cast GrizzlyBears
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    // ===== AI casts sacrifice-cost spell end-to-end =====

    @Test
    @DisplayName("AI casts Vivisection by sacrificing weakest creature")
    void castsVivisectionSacrificingWeakestCreature() {
        giveAiPriority();

        // Give AI Islands for Vivisection's {3}{U} cost
        for (int i = 0; i < 4; i++) {
            Permanent island = new Permanent(new com.github.laxika.magicalvibes.cards.i.Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(island);
        }

        Permanent elves = new Permanent(new LlanowarElves()); // 1/1 A?€�t should be sacrificed
        elves.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elves);

        Permanent angel = new Permanent(new SerraAngel()); // 4/4 A?€�t should survive
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(angel);

        harness.setHand(aiPlayer, List.of(new Vivisection()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Vivisection should be on the stack
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Vivisection");
        // Llanowar Elves should have been sacrificed (weakest creature)
        harness.assertNotOnBattlefield(aiPlayer, "Llanowar Elves");
        // Serra Angel should still be on the battlefield
        harness.assertOnBattlefield(aiPlayer, "Serra Angel");
    }

    // ===== Detrimental aura targeting =====

    @Test
    @DisplayName("AI casts Pacifism on opponent's highest-power creature")
    void castsPacifismOnHighestPowerCreature() {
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
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(airElemental.getId());
    }

    @Test
    @DisplayName("AI does not cast second Pacifism on already-pacified creature")
    void doesNotDoublePacify() {
        giveAiPriority();
        giveAiPlains(2);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        // Air Elemental already has Pacifism attached
        Permanent existingPacifism = new Permanent(new Pacifism());
        existingPacifism.setAttachedTo(airElemental.getId());
        gd.playerBattlefields.get(aiPlayer.getId()).add(existingPacifism);

        harness.setHand(aiPlayer, List.of(new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast on the Grizzly Bears instead
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Pacifism");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("AI does not cast Pacifism when all opponent creatures already have one")
    void doesNotCastWhenAllCreaturesPacified() {
        giveAiPriority();
        giveAiPlains(2);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        // Bears already has Pacifism
        Permanent existingPacifism = new Permanent(new Pacifism());
        existingPacifism.setAttachedTo(bears.getId());
        gd.playerBattlefields.get(aiPlayer.getId()).add(existingPacifism);

        harness.setHand(aiPlayer, List.of(new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no valid targets, so it passes priority instead
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI casts Pacifism when opponent has mix of pacified and unpacified creatures")
    void castsOnUnpacifiedAmongMixed() {
        giveAiPriority();
        giveAiPlains(2);

        Permanent bears1 = new Permanent(new GrizzlyBears());
        bears1.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears1);

        Permanent bears2 = new Permanent(new GrizzlyBears());
        bears2.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears2);

        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        // Air Elemental already pacified
        Permanent existingPacifism = new Permanent(new Pacifism());
        existingPacifism.setAttachedTo(airElemental.getId());
        gd.playerBattlefields.get(aiPlayer.getId()).add(existingPacifism);

        harness.setHand(aiPlayer, List.of(new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should target one of the unpacified bears (both 2/2, either is valid)
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId())
                .isIn(bears1.getId(), bears2.getId());
    }

    // ===== Beneficial aura targeting =====

    @Test
    @DisplayName("AI casts beneficial aura on own creature")
    void castsBeneficialAuraOnOwnCreature() {
        giveAiPriority();

        // Holy Strength costs {W}
        Permanent plains = new Permanent(new Plains());
        plains.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(plains);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new HolyStrength()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Holy Strength");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
    }

    // ===== No target available =====

    @Test
    @DisplayName("AI does not cast Pacifism when opponent has no creatures")
    void doesNotCastWithoutOpponentCreatures() {
        giveAiPriority();
        giveAiPlains(2);

        // Opponent has no creatures
        harness.setHand(aiPlayer, List.of(new Pacifism()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    // ===== Target filter fallback =====

    @Test
    @DisplayName("AI casts Awakener Druid targeting own Forest")
    void castsAwakenerDruidTargetingForest() {
        giveAiPriority();

        // Awakener Druid costs {2}{G} A?€�t give AI 3 Forests (one will be the target)
        for (int i = 0; i < 3; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(forest);
        }

        harness.setHand(aiPlayer, List.of(new AwakenerDruid()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Awakener Druid");
        assertThat(gd.stack.getFirst().getTargetId()).isNull();

        // The ETB ability chooses its target as it is put on the stack.
        harness.passBothPriorities();
        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).hasSize(1);
        // Target must be one of the AI's Forests
        UUID targetId = gd.stack.getFirst().getTargetId();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(p -> p.getId().equals(targetId))
                .findFirst()
                .orElseThrow()
                .getCard().getName()).isEqualTo("Forest");
    }

    @Test
    @DisplayName("AI does not cast Awakener Druid when no Forests on battlefield")
    void doesNotCastAwakenerDruidWithoutForests() {
        giveAiPriority();

        // Give AI enough mana for {2}{G} via Swamps + floating green, but no Forest permanents
        for (int i = 0; i < 2; i++) {
            Permanent swamp = new Permanent(new Swamp());
            swamp.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(swamp);
        }
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);

        harness.setHand(aiPlayer, List.of(new AwakenerDruid()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // No valid Forest target A?€�t AI should pass priority instead
        assertThat(gd.stack).isEmpty();
    }

    // ===== Creature mana restriction =====

    @Test
    @DisplayName("AI does not cast Myr Superion with only land mana")
    void doesNotCastMyrSuperionWithLandMana() {
        giveAiPriority();
        giveAiPlains(2);

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Myr Superion should NOT be on the stack A?€�t only land mana is available
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI casts Myr Superion when creature mana dorks are available")
    void castsMyrSuperionWithCreatureMana() {
        giveAiPriority();

        // Add two Llanowar Elves (creature mana dorks)
        Permanent elf1 = new Permanent(new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf1.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elf1);

        Permanent elf2 = new Permanent(new com.github.laxika.magicalvibes.cards.l.LlanowarElves());
        elf2.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elf2);

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Myr Superion should be on the stack A?€�t creature mana from elves
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Myr Superion");
    }

    @Test
    @DisplayName("AI skips Myr Superion but casts normal spell when only land mana available")
    void skipsMyrSuperionButCastsNormalSpell() {
        giveAiPriority();

        // Use Forests so GrizzlyBears ({1}{G}) is castable
        for (int i = 0; i < 2; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(forest);
        }

        harness.setHand(aiPlayer, List.of(
                new com.github.laxika.magicalvibes.cards.m.MyrSuperion(),
                new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should skip Myr Superion and cast the GrizzlyBears instead
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    // ===== Cost modifier (opponent tax effects) =====

    @Test
    @DisplayName("AI taps enough lands for spell when opponent has cost-increasing effect")
    void tapsEnoughLandsWithCostIncreasingEffect() {
        giveAiPriority();

        // Holy Strength is an enchantment aura costing {W}.
        // AuraOfSilence increases opponent's artifact/enchantment costs by 2,
        // so the effective cost becomes {2}{W} = 3 mana.
        giveAiPlains(3);

        // Put AuraOfSilence on human's battlefield to tax AI's enchantment spells
        Permanent auraOfSilence = new Permanent(new AuraOfSilence());
        auraOfSilence.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(auraOfSilence);

        // AI needs a creature to target with the aura
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new HolyStrength()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should successfully cast despite the tax A?€�t it taps 3 Plains
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Holy Strength");
    }

    @Test
    @DisplayName("AI does not cast taxed spell when insufficient lands available")
    void doesNotCastTaxedSpellWithInsufficientLands() {
        giveAiPriority();

        // Only 1 Plains A?€�t enough for base cost {W} but not for taxed cost {2}{W}
        giveAiPlains(1);

        Permanent auraOfSilence = new Permanent(new AuraOfSilence());
        auraOfSilence.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(auraOfSilence);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new HolyStrength()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t can't afford {2}{W} with only 1 Plains
        assertThat(gd.stack).isEmpty();
    }

    // ===== Blocker declaration =====

    /**
     * Sets up the game so the human is the active player attacking, and the AI is defending.
     */
    private void setupBlockerPhase() {
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginBlockerDeclarationInput();
    }

    @Test
    @DisplayName("AI does not attempt to block an unblockable creature")
    void doesNotBlockUnblockableCreature() {
        setupBlockerPhase();

        // Human attacks with Phantom Warrior (unblockable)
        Permanent phantomWarrior = new Permanent(new PhantomWarrior());
        phantomWarrior.setSummoningSick(false);
        phantomWarrior.setAttacking(true);
        gd.playerBattlefields.get(human.getId()).add(phantomWarrior);

        // AI has a creature that could theoretically block
        Permanent aiBears = new Permanent(new GrizzlyBears());
        aiBears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(aiBears);

        // Should not throw A?€�t AI skips the unblockable attacker
        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        // Bears should not be tapped (not assigned as blocker)
        assertThat(aiBears.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("AI blocks normal attacker but skips unblockable attacker")
    void blocksNormalButSkipsUnblockable() {
        setupBlockerPhase();

        // Human attacks with Phantom Warrior (unblockable) and Grizzly Bears (blockable)
        Permanent phantomWarrior = new Permanent(new PhantomWarrior());
        phantomWarrior.setSummoningSick(false);
        phantomWarrior.setAttacking(true);
        gd.playerBattlefields.get(human.getId()).add(phantomWarrior);

        Permanent humanBears = new Permanent(new GrizzlyBears());
        humanBears.setSummoningSick(false);
        humanBears.setAttacking(true);
        gd.playerBattlefields.get(human.getId()).add(humanBears);

        // AI has Air Elemental A?€�t big enough to favorably block Grizzly Bears (4/4 vs 2/2)
        Permanent aiElemental = new Permanent(new AirElemental());
        aiElemental.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(aiElemental);

        // Set life low enough that lethal incoming triggers chump-block logic too
        gd.playerLifeTotals.put(aiPlayer.getId(), 3);

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);
        harness.passBothPriorities();

        // Combat fully resolves A?€�t assert on outcomes:
        // Phantom Warrior was unblocked, so only its 2 damage got through (3 - 2 = 1)
        assertThat(gd.playerLifeTotals.get(aiPlayer.getId())).isEqualTo(1);
        // Grizzly Bears was blocked by Air Elemental and died
        assertThat(gd.playerBattlefields.get(human.getId()))
                .noneMatch(p -> p.getCard().getName().equals("Grizzly Bears"));
        // Air Elemental survived (4/4 vs 2/2)
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Air Elemental"));
    }

    @Test
    @DisplayName("Easy AI honors a temporary all-creatures-must-block requirement")
    void honorsTemporaryLureRequirement() {
        setupBlockerPhase();

        Permanent attacker = new Permanent(new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustBeBlockedByAllCreaturesEffect(), attacker.getId(), Duration.UNTIL_END_OF_TURN));
        gd.playerBattlefields.get(human.getId()).add(attacker);

        Permanent firstBlocker = new Permanent(new GrizzlyBears());
        firstBlocker.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(firstBlocker);

        Permanent secondBlocker = new Permanent(new GrizzlyBears());
        secondBlocker.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(secondBlocker);

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(firstBlocker.isBlocking()).isTrue();
        assertThat(secondBlocker.isBlocking()).isTrue();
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
    @DisplayName("Easy AI attacks from the Mindslavered player's battlefield, not its own")
    void easyAiDeclaresAttackersForMindslaveredPlayer() {
        Permanent berserkers = mindslavedAttackerDeclaration();

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        assertThat(berserkers.isAttacking()).isTrue();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).noneMatch(Permanent::isAttacking);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
    }

    // ===== Must-attack =====

    private void setupAttackerPhase() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();
    }

    @Test
    @DisplayName("Easy AI includes must-attack creature in attack declaration")
    void includesMustAttackCreature() {
        setupAttackerPhase();

        // AI has Berserkers of Blood Ridge (4/4 must-attack)
        Permanent berserkers = new Permanent(new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(berserkers);

        // Opponent has Air Elemental (4/4 flying) A?€�t can block
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(airElemental);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // Berserkers must be attacking despite the unfavorable board
        assertThat(berserkers.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Easy AI includes must-attack creature alongside optional creatures")
    void includesMustAttackWithOptional() {
        setupAttackerPhase();
        gd.playerLifeTotals.put(human.getId(), 20);

        // AI has Berserkers (4/4 must-attack) and Bears (2/2 optional)
        Permanent berserkers = new Permanent(new BerserkersOfBloodRidge());
        berserkers.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(berserkers);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // Berserkers (4 power) must have attacked; combat fully resolves with no blockers
        assertThat(gd.playerLifeTotals.get(human.getId())).isLessThanOrEqualTo(16);
    }

    // ===== Blocker fallback =====

    @Test
    @DisplayName("AI does not get stuck when blocker declaration is rejected")
    void blockerFallbackOnInvalidDeclaration() {
        setupBlockerPhase();

        // Human attacks with Grizzly Bears
        Permanent humanBears = new Permanent(new GrizzlyBears());
        humanBears.setSummoningSick(false);
        humanBears.setAttacking(true);
        gd.playerBattlefields.get(human.getId()).add(humanBears);

        // AI has Air Elemental to block with
        Permanent aiElemental = new Permanent(new AirElemental());
        aiElemental.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(aiElemental);

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        // The blocker declaration should have been accepted (no stuck state)
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("AI controller can declare blockers during the controlled player's turn")
    void controllerCanDeclareBlockersDuringControlledTurn() {
        setupBlockerPhase();
        gd.controlPlayer("Test", null, aiPlayer.getId(), human.getId(),
                com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);

        Permanent humanBears = new Permanent(new GrizzlyBears());
        humanBears.setSummoningSick(false);
        humanBears.setAttacking(true);
        gd.playerBattlefields.get(human.getId()).add(humanBears);

        Permanent aiElemental = new Permanent(new AirElemental());
        aiElemental.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(aiElemental);

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(aiElemental.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Easy AI assigns the minimum three blockers to Guile")
    void assignsMinimumThreeBlockersToGuile() {
        setupBlockerPhase();
        gd.playerLifeTotals.put(aiPlayer.getId(), 6);

        Permanent guile = new Permanent(new Guile());
        guile.setSummoningSick(false);
        guile.setAttacking(true);
        gd.playerBattlefields.get(human.getId()).add(guile);

        for (int i = 0; i < 3; i++) {
            Permanent blocker = new Permanent(new GrizzlyBears());
            blocker.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(blocker);
        }

        ai.handleEvent(AiDecisionKind.BLOCKER_DECLARATION);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(Permanent::isBlocking)
                .allMatch(blocker -> blocker.getBlockingTargetIds().contains(guile.getId()));
    }

    // ===== Creature-targeting spell validation =====

    @Test
    @CardUsed({AngelicBlessing.class, GrizzlyBears.class, Plains.class})
    @DisplayName("AI casts Angelic Blessing targeting own creature, not a land")
    void castsAngelicBlessingTargetingCreatureNotLand() {
        giveAiPriority();
        giveAiPlains(3);

        // AI has a creature on the battlefield
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new AngelicBlessing()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast Angelic Blessing targeting the creature, not a Plains
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(AngelicBlessing.class);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
    }

    @Test
    @CardUsed({AngelicBlessing.class, Plains.class})
    @DisplayName("AI does not cast Angelic Blessing when no creatures on battlefield")
    void doesNotCastAngelicBlessingWithoutCreatures() {
        giveAiPriority();
        giveAiPlains(3);

        // Only lands on battlefield, no creatures
        harness.setHand(aiPlayer, List.of(new AngelicBlessing()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no valid creature targets
        assertThat(gd.stack).isEmpty();
    }

    // ===== ETB destroy targeting =====

    @Test
    @DisplayName("AI casts Aven Cloudchaser targeting opponent's enchantment, not a creature")
    void castsAvenCloudchaserTargetingEnchantment() {
        giveAiPriority();
        giveAiPlains(4);

        // Opponent has a creature and an enchantment
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        Permanent chorus = new Permanent(new AngelicChorus());
        gd.playerBattlefields.get(human.getId()).add(chorus);

        harness.setHand(aiPlayer, List.of(new AvenCloudchaser()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Aven Cloudchaser");

        // The ETB ability targets the enchantment, not the creature, as it is put on the stack.
        harness.passBothPriorities();
        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(chorus.getId());
    }

    @Test
    @DisplayName("AI does not cast Aven Cloudchaser when no enchantments on battlefield")
    void doesNotCastAvenCloudchaserWithoutEnchantments() {
        giveAiPriority();
        giveAiPlains(4);

        // Opponent has only creatures, no enchantments
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new AvenCloudchaser()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no valid enchantment targets
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI supports its own creature when Expedition Raptor's ETB is put on the stack")
    void expeditionRaptorSupportsOwnCreature() {
        giveAiPriority();
        giveAiPlains(5);
        Permanent ownBears = new Permanent(new GrizzlyBears());
        ownBears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(ownBears);
        Permanent opponentBears = new Permanent(new GrizzlyBears());
        gd.playerBattlefields.get(human.getId()).add(opponentBears);
        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.e.ExpeditionRaptor()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        for (int prompts = 0; prompts < 5 && gd.interaction.isAwaitingInput(); prompts++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
        harness.passBothPriorities();

        assertThat(ownBears.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        assertThat(opponentBears.getCounterCount(
                com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("AI aims a harmful attack trigger (Spider-Man, Web-Spinner's \"can't block\") at the opponent's creature")
    void aimsHarmfulAttackTriggerAtOpponent() {
        Permanent spiderMan = harness.addToBattlefieldAndReturn(aiPlayer,
                new com.github.laxika.magicalvibes.cards.s.SpiderManWebSpinner());
        spiderMan.setSummoningSick(false);
        Permanent ownBears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        ownBears.setSummoningSick(false);
        Permanent opponentBears = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();
        int spiderManIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(spiderMan);
        harness.getGameService().declareAttackers(gd, aiPlayer, List.of(spiderManIndex));

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(opponentBears.getId());
    }

    @Test
    @DisplayName("AI forced to aim a harmful attack trigger at its own board picks its least valuable creature")
    void harmfulAttackTriggerWithNoOpposingTargetTakesOwnWeakest() {
        Permanent spiderMan = harness.addToBattlefieldAndReturn(aiPlayer,
                new com.github.laxika.magicalvibes.cards.s.SpiderManWebSpinner());
        spiderMan.setSummoningSick(false);
        Permanent angel = harness.addToBattlefieldAndReturn(aiPlayer, new SerraAngel());
        angel.setSummoningSick(false);
        harness.setHand(aiPlayer, List.of());
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        harness.beginAttackerDeclarationInput();
        int spiderManIndex = gd.playerBattlefields.get(aiPlayer.getId()).indexOf(spiderMan);
        harness.getGameService().declareAttackers(gd, aiPlayer, List.of(spiderManIndex));

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isNotEqualTo(angel.getId());
    }

    // ===== Graveyard targeting =====

    /**
     * Adds the given number of untapped Swamps to the AI's battlefield.
     */
    private void giveAiSwamps(int count) {
        for (int i = 0; i < count; i++) {
            Permanent swamp = new Permanent(new Swamp());
            swamp.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(swamp);
        }
    }

    @Test
    @DisplayName("AI casts Unburial Rites targeting highest-MV creature in own graveyard")
    void castsUnburialRitesTargetingHighestManaValueCreature() {
        giveAiPriority();
        giveAiSwamps(3);
        giveAiPlains(2);

        // Put two creatures in AI's graveyard A?€�t Grizzly Bears (MV 2) and Air Elemental (MV 5)
        Card bears = new GrizzlyBears();
        Card airElemental = new AirElemental();
        gd.playerGraveyards.get(aiPlayer.getId()).add(bears);
        gd.playerGraveyards.get(aiPlayer.getId()).add(airElemental);

        harness.setHand(aiPlayer, List.of(new UnburialRites()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast Unburial Rites targeting Air Elemental (highest MV)
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Unburial Rites");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(airElemental.getId());
    }

    @Test
    @DisplayName("AI does not cast Unburial Rites when no creature in graveyard")
    void doesNotCastUnburialRitesWithoutCreatureInGraveyard() {
        giveAiPriority();
        giveAiSwamps(3);
        giveAiPlains(2);

        // Graveyard has only a non-creature card
        Card holyDay = new HolyDay();
        gd.playerGraveyards.get(aiPlayer.getId()).add(holyDay);

        harness.setHand(aiPlayer, List.of(new UnburialRites()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no valid creature target
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI does not cast Unburial Rites when graveyard is empty")
    void doesNotCastUnburialRitesWithEmptyGraveyard() {
        giveAiPriority();
        giveAiSwamps(3);
        giveAiPlains(2);

        harness.setHand(aiPlayer, List.of(new UnburialRites()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no target in graveyard
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI does not tap mana for Unbury when neither mode has a legal graveyard target")
    void doesNotCastUnburyWithoutCreatureInGraveyard() {
        giveAiPriority();
        giveAiSwamps(2);

        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        harness.setHand(aiPlayer, List.of(new Unbury()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .allMatch(permanent -> !permanent.isTapped());
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
    }

    @Test
    @DisplayName("AI does not cast Midnight Ritual when only an opponent's graveyard has creature cards")
    void doesNotCastMidnightRitualWithOnlyOpponentCreaturesInGraveyard() {
        giveAiPriority();
        giveAiSwamps(4);

        gd.playerGraveyards.get(human.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MidnightRitual()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
    }

    @Test
    @DisplayName("AI does not cast Midnight Ritual when graveyard has no creature cards")
    void doesNotCastMidnightRitualWithEmptyGraveyard() {
        giveAiPriority();
        giveAiSwamps(4); // Midnight Ritual costs {X}{2}{B}, X=1 needs 4 mana

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MidnightRitual()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no creature cards in graveyard for X
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI does not cast Midnight Ritual when graveyard has only non-creature cards")
    void doesNotCastMidnightRitualWithOnlyNonCreaturesInGraveyard() {
        giveAiPriority();
        giveAiSwamps(4);

        // Graveyard has a non-creature card
        gd.playerGraveyards.get(aiPlayer.getId()).add(new com.github.laxika.magicalvibes.cards.h.HolyDay());

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MidnightRitual()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no creature cards in graveyard
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI casts Midnight Ritual when graveyard has creature cards")
    void castsMidnightRitualWithCreatureInGraveyard() {
        giveAiPriority();
        giveAiSwamps(4); // Enough for X=1: {1}{2}{B}

        // Put a creature in the graveyard
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MidnightRitual()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // The AI started the cast: its graveyard targets are chosen before anything is paid (CR 601.2c, 601.2h),
        // so the card waits in hand while the graveyard choice is open
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        // AI responds to the graveyard choice, putting the spell on the stack
        ai.handleEvent(AiDecisionKind.INTERACTION);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Midnight Ritual");
    }

    @Test
    @DisplayName("AI caps Midnight Ritual X at number of creatures in graveyard")
    void capsMidnightRitualXAtGraveyardCreatureCount() {
        giveAiPriority();
        giveAiSwamps(6); // Enough mana for X=3, but only 1 creature in graveyard

        // Put 1 creature in the graveyard
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MidnightRitual()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // The AI started the cast: its graveyard targets are chosen before anything is paid (CR 601.2c, 601.2h),
        // so the card waits in hand while the graveyard choice is open
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();

        // AI responds to the graveyard choice
        ai.handleEvent(AiDecisionKind.INTERACTION);

        // AI should cast with X capped at 1 (graveyard creature count), not X=3 (max mana)
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Midnight Ritual");
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("AI does not cast Return to the Ranks when graveyard is empty")
    void doesNotCastReturnToTheRanksWithEmptyGraveyard() {
        giveAiPriority();
        giveAiPlains(3); // Return to the Ranks costs {X}{W}{W}

        harness.setHand(aiPlayer, List.of(new ReturnToTheRanks()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast - no creature cards to return, so every X above 0 is illegal
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
    }

    @Test
    @DisplayName("AI does not cast Return to the Ranks when no graveyard creature matches the filter")
    void doesNotCastReturnToTheRanksWithoutMatchingGraveyardCreature() {
        giveAiPriority();
        giveAiPlains(3);

        // Air Elemental is a creature but its mana value exceeds the effect's limit of 2
        gd.playerGraveyards.get(aiPlayer.getId()).add(new AirElemental());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());

        harness.setHand(aiPlayer, List.of(new ReturnToTheRanks()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast - no graveyard card matches the effect filter
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
    }

    @Test
    @DisplayName("AI caps Return to the Ranks X at the number of matching graveyard cards")
    void capsReturnToTheRanksXAtMatchingGraveyardCardCount() {
        giveAiPriority();
        giveAiPlains(5); // Enough mana for X=3, but only 1 matching card in graveyard

        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new AirElemental());

        harness.setHand(aiPlayer, List.of(new ReturnToTheRanks()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // The AI started the cast: its graveyard targets are chosen before anything is paid (CR 601.2c, 601.2h),
        // so the card waits in hand while the graveyard choice is open
        assertThat(gd.playerHands.get(aiPlayer.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Return to the Ranks");
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
    }

    // ===== Graveyard exile cost (ExileCardsFromGraveyardCost) =====

    /**
     * Adds the given number of untapped Islands to the AI's battlefield.
     */
    private void giveAiIslands(int count) {
        for (int i = 0; i < count; i++) {
            Permanent island = new Permanent(new Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(island);
        }
    }

    @Test
    @DisplayName("AI does not cast Skaab Ruinator when graveyard has fewer than 3 creatures")
    void doesNotCastSkaabRuinatorWithTooFewCreaturesInGraveyard() {
        giveAiPriority();
        giveAiIslands(3); // Skaab Ruinator costs {1}{U}{U}

        // Put only 2 creatures in graveyard (need 3)
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t not enough creature cards in graveyard
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI does not cast Skaab Ruinator when graveyard has only non-creature cards")
    void doesNotCastSkaabRuinatorWithOnlyNonCreaturesInGraveyard() {
        giveAiPriority();
        giveAiIslands(3);

        // Graveyard has 3 non-creature cards
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());

        harness.setHand(aiPlayer, List.of(new SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no creature cards in graveyard
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI does not cast Skaab Ruinator when graveyard is empty")
    void doesNotCastSkaabRuinatorWithEmptyGraveyard() {
        giveAiPriority();
        giveAiIslands(3);

        harness.setHand(aiPlayer, List.of(new SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t empty graveyard
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI does not cast Makeshift Mauler when no creature card in graveyard")
    void doesNotCastMakeshiftMaulerWithNoCreatureInGraveyard() {
        giveAiPriority();
        giveAiIslands(5); // Makeshift Mauler costs {3}{U}

        // Graveyard has only a non-creature card
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());

        harness.setHand(aiPlayer, List.of(new MakeshiftMauler()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t no creature card in graveyard to exile
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI does not cast Makeshift Mauler when graveyard is empty")
    void doesNotCastMakeshiftMaulerWithEmptyGraveyard() {
        giveAiPriority();
        giveAiIslands(5);

        harness.setHand(aiPlayer, List.of(new MakeshiftMauler()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t empty graveyard
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI casts Skaab Ruinator when graveyard has exactly 3 creature cards")
    void castsSkaabRuinatorWithExactlyThreeCreatures() {
        giveAiPriority();
        giveAiIslands(3); // Skaab Ruinator costs {1}{U}{U}

        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast A?€�t 3 creature cards exiled from graveyard
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Skaab Ruinator");
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).hasSize(3);
    }

    @Test
    @DisplayName("AI casts Skaab Ruinator when graveyard has more than 3 creature cards")
    void castsSkaabRuinatorWithMoreThanThreeCreatures() {
        giveAiPriority();
        giveAiIslands(3);

        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast A?€�t exiles exactly 3 of the 4 creatures
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Skaab Ruinator");
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).hasSize(1);
    }

    @Test
    @DisplayName("AI casts Skaab Ruinator selecting only creatures from mixed graveyard")
    void castsSkaabRuinatorSelectsOnlyCreaturesFromMixedGraveyard() {
        giveAiPriority();
        giveAiIslands(3);

        // Mix of creatures and non-creatures A?€�t 3 creatures + 2 non-creatures
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new HolyDay());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());
        gd.playerGraveyards.get(aiPlayer.getId()).add(new GrizzlyBears());

        harness.setHand(aiPlayer, List.of(new SkaabRuinator()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast A?€�t it found 3 creature cards despite non-creatures mixed in
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Skaab Ruinator");
        assertThat(gd.getPlayerExiledCards(aiPlayer.getId())).hasSize(3);
        // Only creatures were exiled A?€�t the 2 non-creatures remain
        assertThat(gd.playerGraveyards.get(aiPlayer.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(aiPlayer.getId()))
                .allMatch(c -> c.getName().equals("Holy Day"));
    }

    @Test
    @DisplayName("selectNGraveyardIndicesToExile names the cheapest creature cards, skipping other types")
    void selectNGraveyardIndicesToExileTakesCheapestMatchingCards() {
        SkaabRuinator skaab = new SkaabRuinator();
        harness.setHand(aiPlayer, List.of(skaab));
        gd.playerGraveyards.get(aiPlayer.getId()).addAll(List.of(new SerraAngel(), new HolyDay(),
                new GrizzlyBears(), new LlanowarElves(), new GrizzlyBears()));

        List<Integer> result = ai.selectNGraveyardIndicesToExile(gd, skaab, ai.findExileNGraveyardCost(skaab));

        assertThat(result).containsExactly(2, 3, 4);
    }

    @Test
    @DisplayName("selectNGraveyardIndicesToExile returns null when not enough matching cards")
    void selectNGraveyardIndicesToExileReturnsNullWhenNotEnough() {
        SkaabRuinator skaab = new SkaabRuinator();
        harness.setHand(aiPlayer, List.of(skaab));
        gd.playerGraveyards.get(aiPlayer.getId()).addAll(List.of(new GrizzlyBears(), new GrizzlyBears(),
                new HolyDay()));

        assertThat(ai.selectNGraveyardIndicesToExile(gd, skaab, ai.findExileNGraveyardCost(skaab))).isNull();
    }

    // ===== findExileNGraveyardCost =====

    @Test
    @DisplayName("findExileNGraveyardCost returns cost for Skaab Ruinator")
    void findExileNGraveyardCostReturnsCostForSkaabRuinator() {
        var result = ai.findExileNGraveyardCost(new SkaabRuinator());

        assertThat(result).isNotNull();
        assertThat(result.count()).isEqualTo(3);
        assertThat(result.requiredType()).isEqualTo(CardType.CREATURE);
    }

    @Test
    @DisplayName("findExileNGraveyardCost returns the graveyard alternative of an exile-or-pay-mana cost")
    void findExileNGraveyardCostReturnsAlternativeOfAnyOfCost() {
        var result = ai.findExileNGraveyardCost(new com.github.laxika.magicalvibes.cards.s.SoaringStoneglider());

        assertThat(result).isNotNull();
        assertThat(result.count()).isEqualTo(2);
        assertThat(result.requiredType()).isNull();
    }

    @Test
    @DisplayName("findExileNGraveyardCost returns null for card without that cost")
    void findExileNGraveyardCostReturnsNullForNormalCard() {
        var result = ai.findExileNGraveyardCost(new GrizzlyBears());

        assertThat(result).isNull();
    }

    // ===== Modal spell handling (ChooseOneEffect) =====

    @Test
    @DisplayName("findChooseOneEffect returns ChooseOneEffect for modal card")
    void findChooseOneEffectReturnsEffectForModalCard() {
        Card steelSabotage = new SteelSabotage();
        ChooseOneEffect coe = ai.findChooseOneEffect(steelSabotage);
        assertThat(coe).isNotNull();
        assertThat(coe.options()).hasSize(2);
    }

    @Test
    @DisplayName("findChooseOneEffect returns null for non-modal card")
    void findChooseOneEffectReturnsNullForNonModalCard() {
        Card bears = new GrizzlyBears();
        assertThat(ai.findChooseOneEffect(bears)).isNull();
    }

    @Test
    @DisplayName("hasValidModalMode returns true for non-modal card")
    void hasValidModalModeReturnsTrueForNonModalCard() {
        assertThat(ai.hasValidModalMode(gd, new GrizzlyBears())).isTrue();
    }

    @Test
    @DisplayName("hasValidModalMode returns false for Steel Sabotage when no artifacts and no spells on stack")
    void hasValidModalModeReturnsFalseWhenNoValidMode() {
        giveAiPriority();
        // No artifacts on any battlefield, no spells on stack
        assertThat(ai.hasValidModalMode(gd, new SteelSabotage())).isFalse();
    }

    @Test
    @DisplayName("hasValidModalMode returns true for Steel Sabotage when artifact on battlefield")
    void hasValidModalModeReturnsTrueWhenArtifactPresent() {
        giveAiPriority();
        Card artifactCard = new Card();
        artifactCard.setName("Test Artifact");
        artifactCard.setType(CardType.ARTIFACT);
        Permanent artifactPerm = new Permanent(artifactCard);
        gd.playerBattlefields.get(human.getId()).add(artifactPerm);

        assertThat(ai.hasValidModalMode(gd, new SteelSabotage())).isTrue();
    }

    @Test
    @DisplayName("hasValidModalMode returns true for Slagstorm (untargeted modes)")
    void hasValidModalModeReturnsTrueForUntargetedModes() {
        assertThat(ai.hasValidModalMode(gd, new Slagstorm())).isTrue();
    }

    @Test
    @DisplayName("prepareModalSpellCast returns null for non-modal card")
    void prepareModalSpellCastReturnsNullForNonModalCard() {
        assertThat(ai.prepareModalSpellCast(gd, new GrizzlyBears())).isNull();
    }

    @Test
    @DisplayName("prepareModalSpellCast returns null for Steel Sabotage when no valid mode")
    void prepareModalSpellCastReturnsNullWhenNoValidMode() {
        giveAiPriority();
        assertThat(ai.prepareModalSpellCast(gd, new SteelSabotage())).isNull();
    }

    @Test
    @DisplayName("prepareModalSpellCast returns mode 1 (bounce) and artifact target for Steel Sabotage")
    void prepareModalSpellCastReturnsBounceMode() {
        giveAiPriority();
        Card artifactCard = new Card();
        artifactCard.setName("Test Artifact");
        artifactCard.setType(CardType.ARTIFACT);
        Permanent artifactPerm = new Permanent(artifactCard);
        gd.playerBattlefields.get(human.getId()).add(artifactPerm);

        var plan = ai.prepareModalSpellCast(gd, new SteelSabotage());
        assertThat(plan).isNotNull();
        // Mode 0 is "counter artifact spell" (canTargetSpell A?†’ skipped), mode 1 is "bounce artifact"
        assertThat(plan.modeIndex()).isEqualTo(1);
        assertThat(plan.targetId()).isEqualTo(artifactPerm.getId());
    }

    @Test
    @DisplayName("prepareModalSpellCast chooses a player over an ordinary permanent for Energy Bolt")
    void prepareModalSpellCastChoosesPlayerForPlayerOrPlaneswalkerMode() {
        Permanent ordinaryPermanent = new Permanent(new GrizzlyBears());
        gd.playerBattlefields.get(human.getId()).add(ordinaryPermanent);

        var plan = ai.prepareModalSpellCast(gd, new EnergyBolt());

        assertThat(plan).isNotNull();
        assertThat(plan.modeIndex()).isZero();
        assertThat(plan.targetId()).isEqualTo(human.getId());
        assertThat(plan.targetId()).isNotEqualTo(ordinaryPermanent.getId());
    }

    @Test
    @DisplayName("prepareModalSpellCast plans the largest X an ordinary {X} modal spell can pay and announces it")
    @CardUsed({AlabasterPotion.class, Plains.class})
    void prepareModalSpellCastPlansLargestAffordableModalX() {
        giveAiPriority();
        giveAiPlains(5);
        AlabasterPotion potion = new AlabasterPotion();

        var plan = ai.prepareModalSpellCast(gd, potion);

        assertThat(plan).isNotNull();
        assertThat(ai.announcedModalXValue(potion, plan.modeIndex())).isEqualTo(3);
        assertThat(ai.paidXValue(potion, plan.modeIndex())).isEqualTo(3);
    }

    @Test
    @DisplayName("prepareModalSpellCast announces no X, which is X = 0, when the AI can't pay X of at least 1")
    @CardUsed({AlabasterPotion.class, Plains.class})
    void prepareModalSpellCastAnnouncesNoModalXWhenUnaffordable() {
        giveAiPriority();
        giveAiPlains(2);
        AlabasterPotion potion = new AlabasterPotion();

        var plan = ai.prepareModalSpellCast(gd, potion);

        assertThat(plan).isNotNull();
        assertThat(ai.announcedModalXValue(potion, plan.modeIndex())).isNull();
        assertThat(ai.paidXValue(potion, plan.modeIndex())).isZero();
    }

    @Test
    @DisplayName("prepareModalSpellCast holds an \"X target\" mode's X to the opponent's targets it found")
    @CardUsed({HeliodsIntervention.class, Ornithopter.class, Plains.class})
    void prepareModalSpellCastHoldsXToOpponentsTargets() {
        giveAiPriority();
        giveAiPlains(6);
        Permanent first = harness.addToBattlefieldAndReturn(human, new Ornithopter());
        Permanent second = harness.addToBattlefieldAndReturn(human, new Ornithopter());
        harness.addToBattlefield(aiPlayer, new Ornithopter());
        HeliodsIntervention intervention = new HeliodsIntervention();

        var plan = ai.prepareModalSpellCast(gd, intervention);

        assertThat(plan).isNotNull();
        assertThat(plan.modeIndex()).isZero();
        assertThat(plan.targetIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(ai.announcedModalXValue(intervention, plan.modeIndex())).isEqualTo(2);
    }

    @Test
    @DisplayName("prepareModalSpellCast returns mode 0 with null target for Slagstorm")
    void prepareModalSpellCastReturnsUntargetedMode() {
        var plan = ai.prepareModalSpellCast(gd, new Slagstorm());
        assertThat(plan).isNotNull();
        assertThat(plan.modeIndex()).isEqualTo(0);
        assertThat(plan.targetId()).isNull();
    }

    @Test
    @CardUsed({CrypticCommand.class, GrizzlyBears.class})
    @DisplayName("prepareModalSpellCast retains the target for a fixed choose-two spell")
    void prepareModalSpellCastRetainsChooseTwoTarget() {
        Permanent target = new Permanent(new GrizzlyBears());
        gd.playerBattlefields.get(human.getId()).add(target);

        CrypticCommand crypticCommand = new CrypticCommand();
        var plan = ai.prepareModalSpellCast(gd, crypticCommand);

        assertThat(plan).isNotNull();
        ChooseOneEffect chooseTwo = ai.findChooseOneEffect(crypticCommand);
        assertThat(chooseTwo.decodeModeIndices(plan.modeIndex())).containsExactly(1, 2);
        assertThat(plan.targetId()).isEqualTo(target.getId());
        assertThat(plan.targetIds()).isEmpty();
    }

    @Test
    @DisplayName("prepareModalSpellCast supplies one target for each targeted choose-two mode")
    void prepareModalSpellCastSuppliesTargetsForChooseTwoModes() {
        Permanent elemental = new Permanent(new AirElemental());
        gd.playerBattlefields.get(aiPlayer.getId()).add(elemental);

        AshlingsCommand ashlingCommand = new AshlingsCommand();
        var plan = ai.prepareModalSpellCast(gd, ashlingCommand);

        assertThat(plan).isNotNull();
        ChooseOneEffect chooseTwo = ai.findChooseOneEffect(ashlingCommand);
        assertThat(chooseTwo.decodeModeIndices(plan.modeIndex())).containsExactly(0, 1);
        assertThat(plan.targetId()).isNull();
        assertThat(plan.targetIds()).containsExactly(elemental.getId(), human.getId());
    }

    @Test
    @DisplayName("prepareModalSpellCast routes variable-count modal targets through target slots")
    void prepareModalSpellCastRoutesVariableCountTargetThroughTargetSlot() {
        Permanent target = new Permanent(new GrizzlyBears());
        gd.playerBattlefields.get(human.getId()).add(target);

        var plan = ai.prepareModalSpellCast(gd, new BorrowedHostility());

        assertThat(plan).isNotNull();
        assertThat(plan.targetId()).isNull();
        assertThat(plan.targetIds()).containsExactly(target.getId());
    }

    @Test
    @DisplayName("AI does not cast Steel Sabotage when no mode has valid targets")
    void doesNotCastSteelSabotageWhenNoValidMode() {
        giveAiPriority();
        giveAiIslands(1);

        harness.setHand(aiPlayer, List.of(new SteelSabotage()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI casts Steel Sabotage to bounce artifact on opponent's battlefield")
    void castsSteelSabotageToBounceArtifact() {
        giveAiPriority();
        giveAiIslands(1);

        Card artifactCard = new Card();
        artifactCard.setName("Test Artifact");
        artifactCard.setType(CardType.ARTIFACT);
        Permanent artifactPerm = new Permanent(artifactCard);
        gd.playerBattlefields.get(human.getId()).add(artifactPerm);

        harness.setHand(aiPlayer, List.of(new SteelSabotage()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Steel Sabotage");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(artifactPerm.getId());
        // xValue should be 1 (mode index for "bounce artifact")
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(0);
    }

    @Test
    @DisplayName("AI casts Slagstorm (untargeted modal spell)")
    void castsSlagstorm() {
        giveAiPriority();
        giveAiMountains(3);

        harness.setHand(aiPlayer, List.of(new Slagstorm()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Slagstorm");
    }

    @Test
    @DisplayName("AI skips Steel Sabotage (no valid mode) and casts another available spell")
    void skipsModalSpellAndCastsAlternative() {
        giveAiPriority();

        // 1 Island + 1 Forest: enough for either Steel Sabotage ({U}) or Grizzly Bears ({1}{G})
        Permanent island = new Permanent(new Island());
        island.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(island);

        Permanent forest = new Permanent(new Forest());
        forest.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(forest);

        // No artifacts on battlefield A?†’ Steel Sabotage has no valid mode
        harness.setHand(aiPlayer, List.of(new SteelSabotage(), new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Should skip Steel Sabotage and cast Grizzly Bears
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    // ===== Mana tapping before spell casting =====

    /**
     * Adds the given number of untapped Forests to the AI's battlefield.
     */
    private void giveAiForests(int count) {
        for (int i = 0; i < count; i++) {
            Permanent forest = new Permanent(new Forest());
            forest.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(forest);
        }
    }

    @Test
    @DisplayName("AI taps lands before casting spell when mana pool is empty")
    void tapsLandsBeforeCastingSpell() {
        giveAiPriority();
        giveAiForests(2); // GrizzlyBears costs {1}{G}

        // Mana pool is empty A?€�t AI must tap Forests to cast
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Grizzly Bears should be on the stack
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");

        // Both Forests should now be tapped
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped)
                .count();
        assertThat(tappedCount).isEqualTo(2);
    }

    @Test
    @DisplayName("AI taps only enough lands to pay for spell cost")
    void tapsOnlyEnoughLands() {
        giveAiPriority();
        giveAiForests(5); // 5 Forests available, spell costs {1}{G} = 2

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");

        // Only 2 of the 5 lands should be tapped (spell costs 2 mana)
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped)
                .count();
        assertThat(tappedCount).isEqualTo(2);
    }

    @Test
    @DisplayName("AI does not re-tap lands that are already tapped")
    void doesNotReTapAlreadyTappedLands() {
        giveAiPriority();

        // 1 tapped Forest + 2 untapped Forests
        Permanent tappedForest = new Permanent(new Forest());
        tappedForest.setSummoningSick(false);
        tappedForest.tap();
        gd.playerBattlefields.get(aiPlayer.getId()).add(tappedForest);

        giveAiForests(2);

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);

        // The previously-tapped Forest should remain tapped, plus 2 newly tapped = 3 total tapped
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped)
                .count();
        assertThat(tappedCount).isEqualTo(3);
    }

    @Test
    @DisplayName("AI taps lands for X spell with correct total mana")
    void tapsLandsForXSpell() {
        giveAiPriority();
        giveAiMountains(3); // 3 Mountains for Blaze {X}{R}, X will be chosen by AI

        harness.setHand(aiPlayer, List.of(new Blaze()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Blaze should be on the stack (targeting opponent)
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Blaze");

        // All Mountains should be tapped (AI uses all available mana for X)
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped)
                .count();
        assertThat(tappedCount).isEqualTo(3);
    }

    @Test
    @DisplayName("AI taps creature mana dorks for requiresCreatureMana spell")
    void tapsCreatureManaDorksForCreatureManaSpell() {
        giveAiPriority();

        // Add two Llanowar Elves (creature mana dorks)
        Permanent elf1 = new Permanent(new LlanowarElves());
        elf1.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elf1);

        Permanent elf2 = new Permanent(new LlanowarElves());
        elf2.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elf2);

        harness.setHand(aiPlayer, List.of(new com.github.laxika.magicalvibes.cards.m.MyrSuperion()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Myr Superion should be on the stack
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Myr Superion");

        // Both elves should be tapped
        assertThat(elf1.isTapped()).isTrue();
        assertThat(elf2.isTapped()).isTrue();
    }

    @Test
    @DisplayName("AI skips tapping if mana pool already has enough mana")
    void skipsTappingWhenManaPoolSufficient() {
        giveAiPriority();
        giveAiForests(2); // Untapped but shouldn't be needed

        // Pre-fill mana pool with enough mana
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);

        // Forests should remain untapped A?€�t mana pool already had enough
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped)
                .count();
        assertThat(tappedCount).isZero();
    }

    @Test
    @DisplayName("AI taps lands before casting instant")
    void tapsLandsBeforeCastingInstant() {
        giveAiPriority();
        giveAiPlains(1);

        // Mana pool is empty A?€�t AI must tap Plains
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();

        // Only an instant in hand A?€�t Easy AI falls through to its instant path
        harness.setHand(aiPlayer, List.of(new HolyDay()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Holy Day should be on the stack
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Holy Day");

        // Plains should be tapped
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped)
                .count();
        assertThat(tappedCount).isEqualTo(1);
    }

    // ===== Attack tax handling =====

    @Test
    @DisplayName("getMaxAffordableAttackers returns MAX_VALUE when no tax")
    void maxAffordableAttackersNoTax() {
        assertThat(ai.getMaxAffordableAttackers(gd)).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    @DisplayName("getMaxAffordableAttackers limits based on available mana and tax")
    void maxAffordableAttackersWithTax() {
        // Baird imposes {1} per attacker tax
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI has 3 untapped Plains = 3 virtual mana
        giveAiPlains(3);

        assertThat(ai.getMaxAffordableAttackers(gd)).isEqualTo(3);
    }

    @Test
    @DisplayName("getMaxAffordableAttackers returns 0 when no mana available")
    void maxAffordableAttackersNoMana() {
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // No lands/mana for AI
        assertThat(ai.getMaxAffordableAttackers(gd)).isEqualTo(0);
    }

    @Test
    @DisplayName("getMaxAffordableAttackers will not spend the AI's last life on Norn's Annex")
    void maxAffordableAttackersAvoidsSuicidalPhyrexianPayment() {
        gd.playerBattlefields.get(human.getId()).add(new Permanent(new NornsAnnex()));
        harness.setLife(aiPlayer, 2);

        assertThat(ai.getMaxAffordableAttackers(gd)).isZero();
        assertThat(ai.prepareAttackersForTax(gd, List.of(0, 1))).isEmpty();
    }

    @Test
    @DisplayName("getMaxAffordableAttackers may pay life for Norn's Annex while keeping one life")
    void maxAffordableAttackersUsesOnlyNonlethalPhyrexianPayments() {
        gd.playerBattlefields.get(human.getId()).add(new Permanent(new NornsAnnex()));
        harness.setLife(aiPlayer, 3);

        assertThat(ai.getMaxAffordableAttackers(gd)).isEqualTo(1);
    }

    @Test
    @DisplayName("prepareAttackersForTax taps white mana for Norn's Annex instead of paying life")
    void prepareAttackersForTaxTapsWhiteForPhyrexianPayment() {
        gd.playerBattlefields.get(human.getId()).add(new Permanent(new NornsAnnex()));
        harness.setLife(aiPlayer, 2);
        giveAiPlains(1);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        assertThat(ai.prepareAttackersForTax(gd, List.of(1))).containsExactly(1);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()).getFirst().isTapped()).isTrue();
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("prepareAttackersForTax declines a nonlethal 1/1 attack that costs 2 life")
    void prepareAttackersForTaxDeclinesBadPhyrexianLifeTrade() {
        gd.playerBattlefields.get(human.getId()).add(new Permanent(new NornsAnnex()));
        harness.setLife(aiPlayer, 20);
        harness.setLife(human, 20);

        Permanent cadet = new Permanent(new EagerCadet());
        cadet.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(cadet);

        assertThat(ai.prepareAttackersForTax(gd, List.of(0))).isEmpty();
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("prepareAttackersForTax allows a lethal 1/1 attack that costs 2 life")
    void prepareAttackersForTaxAllowsLethalPhyrexianLifeTrade() {
        gd.playerBattlefields.get(human.getId()).add(new Permanent(new NornsAnnex()));
        harness.setLife(aiPlayer, 3);
        harness.setLife(human, 1);

        Permanent cadet = new Permanent(new EagerCadet());
        cadet.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(cadet);

        assertThat(ai.prepareAttackersForTax(gd, List.of(0))).containsExactly(0);
    }

    @Test
    @DisplayName("getMaxAffordableAttackers accounts for dual land flexible overcount")
    void maxAffordableAttackersDualLands() {
        // Baird imposes {1} per attacker tax
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // 2 Rootbound Crags = 2 actual mana (each produces R or G, but only 1 per land)
        // Virtual pool total would be 4 (R+G per land) but effective is 2
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        // Should be 2, not 4 (which would be wrong without the flexibleOvercount correction)
        assertThat(ai.getMaxAffordableAttackers(gd)).isEqualTo(2);
    }

    @Test
    @DisplayName("prepareAttackersForTax caps attackers to affordable count")
    void prepareAttackersForTaxCapsAttackers() {
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI has 2 untapped Plains = can afford 2 attackers at {1} each
        giveAiPlains(2);

        List<Integer> requested = List.of(0, 1, 2, 3);
        List<Integer> result = ai.prepareAttackersForTax(gd, requested);

        assertThat(result).hasSize(2);
        assertThat(result).containsExactly(0, 1);
    }

    @Test
    @DisplayName("prepareAttackersForTax returns all attackers when affordable")
    void prepareAttackersForTaxReturnsAllWhenAffordable() {
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // 3 Plains = can afford 3 attackers at {1} each
        giveAiPlains(3);

        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0, 1));

        // Both attackers should be kept (affordable)
        assertThat(result).containsExactly(0, 1);
    }

    @Test
    @DisplayName("prepareAttackersForTax returns empty list when no mana for tax")
    void prepareAttackersForTaxReturnsEmptyWhenBroke() {
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // No lands/mana for AI
        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0, 1));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("prepareAttackersForTax passes through when no tax")
    void prepareAttackersForTaxNoOp() {
        for (int i = 0; i < 3; i++) {
            Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
            attacker.setSummoningSick(false);
        }
        List<Integer> original = List.of(0, 1, 2);
        List<Integer> result = ai.prepareAttackersForTax(gd, original);

        assertThat(result).isEqualTo(original);
    }

    @Test
    @DisplayName("prepareAttackersForTax respects the maximum attacker count")
    void prepareAttackersForTaxRespectsMaximumAttackers() {
        harness.addToBattlefield(human, new DuelingGrounds());
        for (int i = 0; i < 3; i++) {
            Permanent attacker = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
            attacker.setSummoningSick(false);
        }

        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0, 1, 2));

        assertThat(result).containsExactly(0);
    }

    @Test
    @DisplayName("AI handleAttackers limits attackers when attack tax is present")
    void handleAttackersLimitsForTax() {
        // Setup: human controls Baird (tax {1} per attacker)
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
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        // At most 1 creature should be attacking (can only afford {1} tax)
        long attackingCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isAttacking)
                .count();
        assertThat(attackingCount).isLessThanOrEqualTo(1);
    }

    @Test
    @DisplayName("AI controller evaluates and declares attackers for the Mindslaver-controlled player")
    void handleAttackersUsesMindControlledPlayersBattlefield() {
        Permanent controlledCreature = new Permanent(new GrizzlyBears());
        controlledCreature.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(controlledCreature);

        gd.controlPlayer("Test", null, aiPlayer.getId(), human.getId(),
                com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(human.getId()));

        ai.handleEvent(AiDecisionKind.ATTACKER_DECLARATION);

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), controlledCreature.getId())).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    // ===== prepareAttackersForTax skips choice-triggering mana sources =====

    @Test
    @DisplayName("prepareAttackersForTax skips Birds of Paradise to avoid color choice")
    void prepareAttackersForTaxSkipsBirdsOfParadise() {
        // Setup: opponent controls Baird (tax {1} per attacker)
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI has 1 Plains + 1 Birds of Paradise
        // With safe pool: only 1 mana from Plains A?†’ can afford 1 attacker
        // Without safe pool: 2 mana (Plains + BoP) A?†’ would try 2 attackers
        giveAiPlains(1);
        Permanent bop = new Permanent(new BirdsOfParadise());
        bop.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bop);

        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0, 1, 2));

        // Should cap at 1 attacker (only Plains counted in safe pool)
        assertThat(result).hasSize(1);
        // Birds of Paradise should NOT be tapped
        assertThat(bop.isTapped()).isFalse();
        // Interaction state should still be null (no color choice triggered)
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("prepareAttackersForTax removes attackers that were tapped as mana sources")
    void prepareAttackersForTaxRemovesTappedManaCreatures() {
        // Setup: opponent controls Baird (tax {1} per attacker)
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI battlefield: LlanowarElves (creature mana source) + GrizzlyBears (vanilla creature)
        // No lands A?€�t only LlanowarElves can produce mana for the tax.
        Permanent elves = new Permanent(new LlanowarElves());
        elves.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elves);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        // Set up ATTACKER_DECLARATION state so tapping for tax is allowed
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        // Both creatures are at indices 0 (elves) and 1 (bears) A?€�t request both as attackers
        // Tax for 2 attackers = {2}, but only 1 mana available from elves.
        // prepareAttackersForTax caps to 1, taps elves for mana, then should remove elves
        // from the attacker list since it's now tapped.
        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0, 1));

        assertThat(elves.isTapped()).isTrue();
        // Elves (index 0) should be removed because it was tapped for mana
        assertThat(result).doesNotContain(0);
    }

    @Test
    @DisplayName("prepareAttackersForTax keeps attackers that were not tapped for mana")
    void prepareAttackersForTaxKeepsUntappedAttackers() {
        // Setup: opponent controls Baird (tax {1} per attacker)
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI has: 1 Plains (mana source) + 1 GrizzlyBears (attacker)
        giveAiPlains(1);
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        // Set up ATTACKER_DECLARATION state so tapping for tax is allowed
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        // Plains at index 0, Bears at index 1 A?€�t only Bears is an attacker
        // Tax for 1 attacker = {1}, paid by tapping Plains
        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(1));

        assertThat(bears.isTapped()).isFalse();
        assertThat(result).containsExactly(1);
    }

    @Test
    @DisplayName("prepareAttackersForTax pays a creature-specific attack tax")
    void prepareAttackersForTaxPaysCreatureSpecificTax() {
        giveAiPlains(1);
        Permanent marauder = new Permanent(new PhyrexianMarauder());
        marauder.setSummoningSick(false);
        marauder.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.playerBattlefields.get(aiPlayer.getId()).add(marauder);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        List<Integer> attackers = ai.prepareAttackersForTax(gd, List.of(1));
        harness.getGameService().declareAttackers(gd, aiPlayer, attackers);

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), marauder.getId())).isTrue();
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("prepareAttackersForTax removes all attackers when all were tapped for mana")
    void prepareAttackersForTaxRemovesAllWhenAllTapped() {
        // Setup: opponent controls Baird (tax {1} per attacker)
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI has only 1 LlanowarElves A?€�t it's both the attacker and the only mana source.
        Permanent elves = new Permanent(new LlanowarElves());
        elves.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elves);

        // Set up ATTACKER_DECLARATION state so tapping for tax is allowed
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        // Request elves (index 0) as sole attacker. Tax = {1}, paid by tapping elves itself.
        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0));

        assertThat(elves.isTapped()).isTrue();
        assertThat(result).isEmpty();
    }

    // ===== prepareAttackersForTax enforces CR 508.1c (can't attack alone) =====

    @Test
    @DisplayName("prepareAttackersForTax drops lone Jackal Familiar even without an attack tax")
    void prepareAttackersForTaxDropsLoneJackalWithoutTax() {
        // No opponent tax source. AI has Jackal + Bears, only Jackal is requested as attacker.
        // Without this guard the AI would produce an illegal "Jackal attacks alone" declaration.
        Permanent jackal = new Permanent(new com.github.laxika.magicalvibes.cards.j.JackalFamiliar());
        jackal.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(jackal);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("prepareAttackersForTax drops Jackal Familiar when tax capping leaves it alone")
    void prepareAttackersForTaxDropsJackalWhenTaxCapsCompanion() {
        // Opponent has Baird (tax {1} per attacker).
        Permanent baird = new Permanent(new BairdStewardOfArgive());
        baird.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(baird);

        // AI has Jackal at index 0 + Llanowar Elves at index 1 (only mana source, {G}).
        // Max affordable = 1, so capped = [0] (Jackal). Elves gets tapped for tax and
        // isn't kept, leaving Jackal alone A?€�t which must be dropped.
        Permanent jackal = new Permanent(new com.github.laxika.magicalvibes.cards.j.JackalFamiliar());
        jackal.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(jackal);

        Permanent elves = new Permanent(new LlanowarElves());
        elves.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(elves);

        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(aiPlayer.getId()));

        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0, 1));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("prepareAttackersForTax keeps lone Jackal untouched when another attacker is present")
    void prepareAttackersForTaxKeepsJackalWhenCompanionSurvives() {
        // No tax A?€�t multi-attacker list stays as-is.
        Permanent jackal = new Permanent(new com.github.laxika.magicalvibes.cards.j.JackalFamiliar());
        jackal.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(jackal);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(aiPlayer.getId()).add(bears);

        List<Integer> result = ai.prepareAttackersForTax(gd, List.of(0, 1));

        assertThat(result).containsExactly(0, 1);
    }

    @Test
    @CardUsed({com.github.laxika.magicalvibes.cards.d.Dismember.class, Swamp.class, Mountain.class,
            GrizzlyBears.class})
    @DisplayName("At a cast's Phyrexian mana step the AI pays with life only the symbols its mana can't pay")
    void paysWithLifeOnlyThePhyrexianSymbolsItsManaCantPay() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Card dismember = new com.github.laxika.magicalvibes.cards.d.Dismember();
        harness.setHand(aiPlayer, List.of(dismember));
        harness.addToBattlefield(aiPlayer, new Swamp());
        harness.addToBattlefield(aiPlayer, new Mountain());
        harness.addToBattlefield(human, new GrizzlyBears());
        harness.inMutationScope(() -> com.github.laxika.magicalvibes.testutil.GameTestEngineContext.get()
                .getBean(com.github.laxika.magicalvibes.service.spell.CastSessionService.class)
                .castFromHand(gd, aiPlayer, aiPlayer.getId(), dismember.getId(),
                        new com.github.laxika.magicalvibes.model.CastSource.ResolutionCast(false, false,
                                GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST), false));
        gd.status = GameStatus.RUNNING;
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).castStep().step())
                .isEqualTo(com.github.laxika.magicalvibes.model.CastStep.PHYREXIAN);

        ai.handleEvent(AiDecisionKind.INTERACTION);

        // {1}{B/P}{B/P} with a Swamp and a Mountain: one {B/P} paid with the Swamp, the other with 2 life.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).context())
                .isInstanceOfSatisfying(com.github.laxika.magicalvibes.model.PermanentChoiceContext.CastStepTargets
                        .class, targets -> assertThat(targets.cast().request().phyrexianLifeCount()).isOne());
    }

    @Test
    @DisplayName("A cascade hit taxed by Thalia: the AI taps a land at the payment step, pays and casts it")
    void paysTheCastPaymentStepByTappingItsLand() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(aiPlayer, List.of());
        harness.addToBattlefield(human, new com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben());
        harness.addToBattlefield(aiPlayer, new Mountain());
        com.github.laxika.magicalvibes.cards.d.Divination hit = new com.github.laxika.magicalvibes.cards.d.Divination();
        harness.setLibrary(aiPlayer, List.of(hit));
        harness.castFromHand(aiPlayer, new com.github.laxika.magicalvibes.cards.b.BloodbraidElf(), "{2}{R}{G}");
        harness.passBothPriorities();
        harness.getGameService().handleInteractionAnswer(gd, aiPlayer,
                new com.github.laxika.magicalvibes.service.interaction.InteractionAnswer.LibraryCardChosen(0));
        gd.status = GameStatus.RUNNING;
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOfSatisfying(com.github.laxika.magicalvibes.model.ChoiceContext.CastStepChoice.class,
                        step -> assertThat(step.step()).isEqualTo(com.github.laxika.magicalvibes.model.CastStep.PAYMENT));

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == hit);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Mountain"))
                .allMatch(Permanent::isTapped);
    }

    // ===== tryPlayLand silent failure recovery =====

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("tryPlayLand silent failure recovery")
    class TryPlayLandSilentFailureRecovery {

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

        private EasyAiDecisionEngine createEngine() {
            when(mockGameQueryService.getMaxLandsThisTurn(mockGd, mockAiPlayer.getId())).thenReturn(1);
            AiTestPlayabilityStub.installPotentialManaService(
                    mockGameActionAvailabilityService, mockGameQueryService);
            EasyAiDecisionEngine engine = new EasyAiDecisionEngine(
                    mockGd.id, mockAiPlayer, mockGameRegistry, mockMessageHandler,
                    mockGameQueryService, mockBlockLegalityService, mockCombatAttackService, mockGameActionAvailabilityService,
                    mockCastingCostService, mockCastingPermissionService,
                    mockTargetValidationService, null);
            return engine;
        }

        @Test
        @DisplayName("AI passes priority when land play is silently rejected")
        void passesPriorityWhenLandPlaySilentlyRejected() throws Exception {
            Card land = new Card();
            land.setName("Test Plains");
            land.setType(CardType.LAND);
            mockGd.playerHands.get(mockAiPlayer.getId()).add(land);

            createEngine().handleEvent(AiDecisionKind.GAME_STATE);

            verify(mockMessageHandler).handlePlayCard(any());
            verify(mockMessageHandler).handlePassPriority(any());
        }

        @Test
        @DisplayName("AI does NOT pass priority when land play succeeds")
        void doesNotPassPriorityWhenLandPlaySucceeds() throws Exception {
            Card land = new Card();
            land.setName("Test Plains");
            land.setType(CardType.LAND);
            mockGd.playerHands.get(mockAiPlayer.getId()).add(land);

            Mockito.doAnswer(inv -> {
                mockGd.playerHands.get(mockAiPlayer.getId()).removeFirst();
                return null;
            }).when(mockMessageHandler).handlePlayCard(any());

            createEngine().handleEvent(AiDecisionKind.GAME_STATE);

            verify(mockMessageHandler).handlePlayCard(any());
            verify(mockMessageHandler, never()).handlePassPriority(any());
        }
    }

    // ===== hasPermanentManaValueEqualsXTarget =====

    @Test
    @DisplayName("hasPermanentManaValueEqualsXTarget returns true for Entrancing Melody")
    void hasPermanentManaValueEqualsXTargetTrueForEntrancingMelody() {
        assertThat(ai.hasPermanentManaValueEqualsXTarget(new EntrancingMelody())).isTrue();
    }

    @Test
    @DisplayName("hasPermanentManaValueEqualsXTarget returns false for non-X-targeting spell")
    void hasPermanentManaValueEqualsXTargetFalseForGrizzlyBears() {
        assertThat(ai.hasPermanentManaValueEqualsXTarget(new GrizzlyBears())).isFalse();
    }

    @Test
    @DisplayName("hasPermanentManaValueEqualsXTarget returns false for X damage spell (Blaze)")
    void hasPermanentManaValueEqualsXTargetFalseForBlaze() {
        assertThat(ai.hasPermanentManaValueEqualsXTarget(new Blaze())).isFalse();
    }

    // ===== AI casts Entrancing Melody with correct X and target =====

    @Test
    @DisplayName("AI casts Entrancing Melody setting X to match target creature's mana value")
    void castsEntrancingMelodyWithCorrectXForTarget() {
        giveAiPriority();
        // Entrancing Melody costs {X}{U}{U}. With 4 Islands, maxX = 2.
        giveAiIslands(4);

        // Opponent has Grizzly Bears (MV=2) A?€�t affordable at X=2
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast with target = bears and X = 2
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Entrancing Melody");
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("AI skips Entrancing Melody when no creature has affordable mana value")
    void skipsEntrancingMelodyWhenTargetTooExpensive() {
        giveAiPriority();
        // With 3 Islands, maxX = 1 (3 - 2 for {U}{U} = 1)
        giveAiIslands(3);

        // Opponent has only Grizzly Bears (MV=2) A?€�t too expensive at maxX=1
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should not cast A?€�t can't afford X=2 for the bears
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI picks highest mana value target it can afford for Entrancing Melody")
    void picksHighestAffordableManaValueTarget() {
        giveAiPriority();
        // With 4 Islands, maxX = 2
        giveAiIslands(4);

        // Opponent has EliteVanguard (MV=1) and GrizzlyBears (MV=2)
        Permanent vanguard = new Permanent(new EliteVanguard());
        vanguard.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(vanguard);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should pick the highest affordable target (MV=2 bears over MV=1 vanguard)
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("AI targets lower MV creature when higher one is unaffordable")
    void targetsLowerMvWhenHigherUnaffordable() {
        giveAiPriority();
        // With 3 Islands, maxX = 1
        giveAiIslands(3);

        // Opponent has EliteVanguard (MV=1) and GrizzlyBears (MV=2)
        Permanent vanguard = new Permanent(new EliteVanguard());
        vanguard.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(vanguard);

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(human.getId()).add(bears);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Can only afford X=1, so should target EliteVanguard
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(vanguard.getId());
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("AI skips Entrancing Melody when opponent has no creatures")
    void skipsEntrancingMelodyWhenNoCreatures() {
        giveAiPriority();
        giveAiIslands(6);

        harness.setHand(aiPlayer, List.of(new EntrancingMelody()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    // ===== Dual land mana A?€�t virtual pool estimation =====

    @Test
    @DisplayName("Virtual pool includes mana from Rootbound Crag")
    void virtualPoolIncludesDualLandMana() {
        addUntappedLand(aiPlayer, RootboundCrag.class);

        AiManaManager manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService());
        ManaPool pool = manaManager.buildVirtualManaPool(gd, aiPlayer.getId());

        assertThat(pool.get(ManaColor.RED)).isGreaterThanOrEqualTo(1);
        assertThat(pool.get(ManaColor.GREEN)).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("Virtual pool total is correct for two Rootbound Crags (no over-count)")
    void virtualPoolTotalCorrectForTwoDualLands() {
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        AiManaManager manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService());
        VirtualManaPool pool = manaManager.buildVirtualManaPool(gd, aiPlayer.getId());

        assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
        assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
        // Effective total = 2 (correct for 2 lands, each producing R or G but only 1 per land)
        assertThat(pool.getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Virtual pool correctly mixes basic and dual lands")
    void virtualPoolMixesBasicAndDualLands() {
        addUntappedLand(aiPlayer, Mountain.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        AiManaManager manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService());
        VirtualManaPool pool = manaManager.buildVirtualManaPool(gd, aiPlayer.getId());

        assertThat(pool.get(ManaColor.RED)).isEqualTo(2); // Mountain + Crag
        assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1); // Crag only
        assertThat(pool.getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Virtual pool handles pain lands (three activated abilities)")
    void virtualPoolHandlesPainLands() {
        addUntappedLand(aiPlayer, YavimayaCoast.class);

        AiManaManager manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService());
        VirtualManaPool pool = manaManager.buildVirtualManaPool(gd, aiPlayer.getId());

        // Yavimaya Coast: {C}, {G}+damage, {U}+damage
        assertThat(pool.get(ManaColor.COLORLESS)).isGreaterThanOrEqualTo(1);
        assertThat(pool.get(ManaColor.GREEN)).isGreaterThanOrEqualTo(1);
        assertThat(pool.get(ManaColor.BLUE)).isGreaterThanOrEqualTo(1);
        // Only 1 land, effective total must be 1
        assertThat(pool.getTotal()).isEqualTo(1);
    }

    // ===== Dual land mana A?€�t casting spells =====

    @Test
    @DisplayName("AI casts Goblin Piker ({1}{R}) with two Rootbound Crags")
    void castsGoblinPikerWithTwoRootboundCrags() {
        giveAiPriority();
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        harness.setHand(aiPlayer, List.of(new GoblinPiker()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Goblin Piker");
    }

    @Test
    @DisplayName("AI casts Grizzly Bears ({1}{G}) with two Rootbound Crags")
    void castsGrizzlyBearsWithTwoRootboundCrags() {
        giveAiPriority();
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("AI casts Goblin Piker ({1}{R}) with one Mountain and one Rootbound Crag")
    void castsWithMixedBasicAndDualLands() {
        giveAiPriority();
        addUntappedLand(aiPlayer, Mountain.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        harness.setHand(aiPlayer, List.of(new GoblinPiker()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Goblin Piker");
    }

    @Test
    @DisplayName("AI casts Grizzly Bears ({1}{G}) with Mountain and Rootbound Crag using intelligent color choice")
    void castsGreenSpellWithMountainAndCragChoosingGreenFromCrag() {
        giveAiPriority();
        addUntappedLand(aiPlayer, Mountain.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // AI should cast: Rootbound Crag produces {G}, Mountain produces {R} for generic
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("AI does not cast a 3-mana spell with only two dual lands")
    void doesNotCastThreeCostWithTwoDualLands() {
        giveAiPriority();
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        // Awakener Druid costs {2}{G} = 3 mana, but we only have 2 lands
        harness.setHand(aiPlayer, List.of(new AwakenerDruid()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI casts with single Rootbound Crag for {R} spell A?€�t not enough for {1}{R}")
    void castsOneRedManaSpellWithSingleCrag() {
        giveAiPriority();
        addUntappedLand(aiPlayer, RootboundCrag.class);

        harness.setHand(aiPlayer, List.of(new GoblinPiker())); // costs {1}{R} = 2 mana

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        // Only 1 land = 1 mana, can't cast {1}{R}
        assertThat(gd.stack).isEmpty();
    }

    // ===== Dual land mana A?€�t intelligent color selection =====

    @Test
    @DisplayName("AI taps dual land for needed color and basic land for generic")
    void tapsCorrectColorsWithMixedLands() {
        giveAiPriority();
        addUntappedLand(aiPlayer, Forest.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        harness.setHand(aiPlayer, List.of(new GoblinPiker()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Goblin Piker");
        // Both lands should be tapped
        long tappedCount = gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .filter(Permanent::isTapped).count();
        assertThat(tappedCount).isEqualTo(2);
    }

    @Test
    @DisplayName("AI prefers colorless over pain ability when color not needed")
    void prefersPainlessAbilityForGenericCosts() {
        giveAiPriority();
        addUntappedLand(aiPlayer, Forest.class);
        addUntappedLand(aiPlayer, YavimayaCoast.class);

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        int lifeBefore = gd.playerLifeTotals.get(aiPlayer.getId());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
        // AI should not have taken pain land damage (used {C} ability for generic)
        int lifeAfter = gd.playerLifeTotals.get(aiPlayer.getId());
        assertThat(lifeAfter).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("AI uses pain ability when needed for colored cost")
    void usesPainAbilityWhenColorIsNeeded() {
        giveAiPriority();
        addUntappedLand(aiPlayer, YavimayaCoast.class);
        addUntappedLand(aiPlayer, YavimayaCoast.class);

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        int lifeBefore = gd.playerLifeTotals.get(aiPlayer.getId());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
        // AI should take exactly 1 damage (one pain tap for {G}, one {C} tap)
        int lifeAfter = gd.playerLifeTotals.get(aiPlayer.getId());
        assertThat(lifeAfter).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("AI casts with multiple different dual lands")
    void castsWithMultipleDifferentDualLands() {
        giveAiPriority();
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, SunpetalGrove.class);

        harness.setHand(aiPlayer, List.of(new GrizzlyBears()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("AI taps both lands correctly for two-color needs")
    void tapsBothLandsForTwoColorNeeds() {
        giveAiPriority();
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);
        addUntappedLand(aiPlayer, Forest.class);

        harness.setHand(aiPlayer, List.of(new GoblinPiker()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Goblin Piker");
    }

    // ===== Dual land mana A?€�t edge cases =====

    @Test
    @DisplayName("Tapped dual land does not contribute to virtual pool")
    void tappedDualLandNotInVirtualPool() {
        Permanent crag = addUntappedLand(aiPlayer, RootboundCrag.class);
        crag.tap();

        AiManaManager manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService());
        ManaPool pool = manaManager.buildVirtualManaPool(gd, aiPlayer.getId());

        assertThat(pool.get(ManaColor.RED)).isEqualTo(0);
        assertThat(pool.get(ManaColor.GREEN)).isEqualTo(0);
    }

    @Test
    @DisplayName("AI can still use basic lands alongside dual lands")
    void basicLandsStillWorkAlongsideDualLands() {
        giveAiPriority();
        addUntappedLand(aiPlayer, Mountain.class);
        addUntappedLand(aiPlayer, Mountain.class);
        addUntappedLand(aiPlayer, RootboundCrag.class);

        // Berserkers of Blood Ridge costs {3}{R}{R} A?€�t needs 5 mana
        // With 3 lands we can't afford it
        harness.setHand(aiPlayer, List.of(new BerserkersOfBloodRidge()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI correctly rejects unaffordable spell with many dual lands")
    void rejectsUnaffordableSpellWithDualLands() {
        giveAiPriority();
        for (int i = 0; i < 4; i++) {
            addUntappedLand(aiPlayer, RootboundCrag.class);
        }

        harness.setHand(aiPlayer, List.of(new BerserkersOfBloodRidge()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("AI casts affordable spell with enough dual lands")
    void castsAffordableSpellWithEnoughDualLands() {
        giveAiPriority();
        for (int i = 0; i < 5; i++) {
            addUntappedLand(aiPlayer, RootboundCrag.class);
        }

        harness.setHand(aiPlayer, List.of(new BerserkersOfBloodRidge()));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Berserkers of Blood Ridge");
    }

    // ===== tapManaForSpell awaiting input =====

    @Test
    @DisplayName("tapManaForSpell returns false when mana pool already has enough")
    void tapManaForSpellReturnsFalseWhenPoolSufficient() {
        giveAiPriority();
        harness.addMana(aiPlayer, ManaColor.GREEN, 1);
        harness.addMana(aiPlayer, ManaColor.COLORLESS, 1);

        Card bears = new GrizzlyBears();
        boolean result = ai.tapManaForSpell(gd, bears, null);

        assertThat(result).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("tapManaForSpell returns false after normal land tapping")
    void tapManaForSpellReturnsFalseAfterNormalTapping() {
        giveAiPriority();
        addUntappedLand(aiPlayer, Forest.class);
        addUntappedLand(aiPlayer, Forest.class);

        Card bears = new GrizzlyBears();
        boolean result = ai.tapManaForSpell(gd, bears, null);

        assertThat(result).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("tapManaForSpell returns false for card with no mana cost")
    void tapManaForSpellReturnsFalseForNoManaCost() {
        giveAiPriority();

        Card land = new Plains();
        boolean result = ai.tapManaForSpell(gd, land, null);

        assertThat(result).isFalse();
    }

    private Permanent owesNafsAspPaymentWithOnePlains() {
        gd.temporaryGlobalTriggeredAbilities.add(DelayedObligations.loseLifeAtDrawStepUnlessPaid(
                human.getId(), aiPlayer.getId(), new NafsAsp(), 1, 1));
        harness.setHand(aiPlayer, List.of());
        return addUntappedLand(aiPlayer, Plains.class);
    }

    private boolean aiPaidDelayedTrigger() {
        return gd.gameLog.stream().anyMatch(entry -> entry.plainText().contains(aiPlayer.getUsername() + " pays {1} so"));
    }

    @Test
    @CardUsed({NafsAsp.class, Plains.class})
    @DisplayName("Pays a delayed-trigger cost with idle mana in the opponent's end step")
    void paysDelayedTriggerCostInEndStep() {
        owesNafsAspPaymentWithOnePlains();
        giveAiPriority();
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(human.getId());

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(aiPaidDelayedTrigger()).isTrue();
        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.DRAW_STEP)).isEmpty();
    }

    @Test
    @CardUsed({NafsAsp.class, Plains.class})
    @DisplayName("Keeps its mana in a main phase instead of paying a delayed-trigger cost")
    void doesNotPayDelayedTriggerCostInMainPhase() {
        Permanent plains = owesNafsAspPaymentWithOnePlains();
        giveAiPriority();

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(aiPaidDelayedTrigger()).isFalse();
        assertThat(plains.isTapped()).isFalse();
    }

    @Test
    @CardUsed({NafsAsp.class, Plains.class})
    @DisplayName("Pays Nafs Asp's cost in its own upkeep only when the life loss would be lethal")
    void paysDrawStepLifeLossInUpkeepOnlyWhenLethal() {
        Permanent plains = owesNafsAspPaymentWithOnePlains();
        giveAiPriority();
        harness.forceStep(TurnStep.UPKEEP);

        ai.handleEvent(AiDecisionKind.GAME_STATE);
        assertThat(aiPaidDelayedTrigger()).isFalse();

        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        plains.untap();
        gd.playerLifeTotals.put(aiPlayer.getId(), 1);
        gd.temporaryGlobalTriggeredAbilities.add(DelayedObligations.loseLifeAtDrawStepUnlessPaid(
                human.getId(), aiPlayer.getId(), new NafsAsp(), 1, 1));

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(aiPaidDelayedTrigger()).isTrue();
    }

    @Test
    @CardUsed({Plains.class})
    @DisplayName("Casts its commander from the command zone with mana from its lands")
    void castsCommanderFromCommandZone() {
        giveAiPriority();
        harness.setHand(aiPlayer, List.of());
        gd.format = DeckFormat.COMMANDER;
        Card commander = new Card();
        commander.setName("Test Commander");
        commander.setType(CardType.CREATURE);
        commander.setPower(2);
        commander.setToughness(2);
        commander.setManaCost("{2}");
        commander.setOwnerId(aiPlayer.getId());
        commander.freeze();
        gd.makeCommander(aiPlayer.getId(), commander);
        gd.playerCommandZones.put(aiPlayer.getId(), new ArrayList<>(List.of(commander)));
        giveAiPlains(2);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.playerCommandZones.get(aiPlayer.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(commander);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({GrizzlyBears.class, Forest.class})
    @DisplayName("Casts a spell from the hand Sen Triplets lets it cast from, with mana from its lands")
    void castsSpellFromSenTripletsControlledHand() {
        giveAiPriority();
        harness.setHand(aiPlayer, List.of());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(human, List.of(bears));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Sen Triplets", null, aiPlayer.getId(),
                new SenTripletsUpkeepEffect(), human.getId(), Duration.UNTIL_END_OF_TURN));
        addUntappedLand(aiPlayer, Forest.class);
        addUntappedLand(aiPlayer, Forest.class);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.playerHands.get(human.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(bears);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(aiPlayer.getId());
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @Nested
    @DisplayName("Planned hand casts")
    class PlannedHandCasts {

        @Test
        @CardUsed({Shock.class})
        @DisplayName("Plans a targeted spell with a chosen target and no targeting tax")
        void plansTargetedSpell() {
            giveAiPriority();
            Shock shock = new Shock();
            harness.setHand(aiPlayer, List.of(shock));

            AiDecisionEngine.SpellCastingPlan plan = ai.buildSpellCastingPlan(gd, 0, null, false);

            assertThat(plan).isNotNull();
            assertThat(plan.card()).isSameAs(shock);
            assertThat(plan.handOwnerId()).isNull();
            assertThat(plan.targetId()).isNotNull();
            assertThat(plan.targetingTax()).isZero();
        }

        @Test
        @DisplayName("Plans nothing for a hand index outside the hand")
        void noPlanOutsideHand() {
            giveAiPriority();
            harness.setHand(aiPlayer, List.of());

            assertThat(ai.buildSpellCastingPlan(gd, 0, null, false)).isNull();
        }

        @Test
        @CardUsed({GrizzlyBears.class, Forest.class})
        @DisplayName("A plan's payment is payable only when the lands cover its mana")
        void paymentNeedsMana() {
            giveAiPriority();
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(aiPlayer, List.of(bears));
            AiDecisionEngine.SpellCastingPlan plan = new AiDecisionEngine.SpellCastingPlan(
                    0, null, bears, null, null, null, null, null, null,
                    new AiDecisionEngine.BeholdSelection(null, null), 0);

            assertThat(ai.planCastPayment(gd, plan).payable()).isFalse();

            addUntappedLand(aiPlayer, Forest.class);
            addUntappedLand(aiPlayer, Forest.class);
            AiDecisionEngine.CastPayment payment = ai.planCastPayment(gd, plan);

            assertThat(payment.payable()).isTrue();
            assertThat(payment.delveReduction()).isZero();
            assertThat(payment.costReduction().permanentIds()).isEmpty();
        }

        @Test
        @CardUsed({GrizzlyBears.class})
        @DisplayName("Sends nothing when the planned cast can't be paid")
        void unpayablePlanIsNotSent() {
            giveAiPriority();
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(aiPlayer, List.of(bears));
            AiDecisionEngine.SpellCastingPlan plan = new AiDecisionEngine.SpellCastingPlan(
                    0, null, bears, null, null, null, null, null, null,
                    new AiDecisionEngine.BeholdSelection(null, null), 0);

            assertThat(ai.sendPlannedCast(gd, plan, true)).isEqualTo(AiDecisionEngine.CastOutcome.NOT_SENT);
            assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(bears);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @CardUsed({GrizzlyBears.class, Forest.class})
        @DisplayName("Casts a planned creature spell with mana from its lands")
        void executesPlannedCast() {
            giveAiPriority();
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(aiPlayer, List.of(bears));
            addUntappedLand(aiPlayer, Forest.class);
            addUntappedLand(aiPlayer, Forest.class);
            AiDecisionEngine.SpellCastingPlan plan = ai.buildSpellCastingPlan(gd, 0, null, false);

            assertThat(ai.executeSpellCast(gd, plan, "AI (test)")).isTrue();
            assertThat(gd.playerHands.get(aiPlayer.getId())).isEmpty();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard()).isSameAs(bears);
        }

        @Test
        @CardUsed({GoldmeadowStalwart.class, Plains.class})
        @DisplayName("Taps for the {3} of \"reveal a Kithkin card or pay {3}\" when it holds no other Kithkin")
        void paysTheManaOfARevealOrPayCost() {
            giveAiPriority();
            harness.setHand(aiPlayer, List.of(new GoldmeadowStalwart()));
            for (int i = 0; i < 4; i++) {
                addUntappedLand(aiPlayer, Plains.class);
            }

            assertThat(ai.executeSpellCast(gd, ai.buildSpellCastingPlan(gd, 0, null, false), "AI (test)")).isTrue();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerBattlefields.get(aiPlayer.getId())).allMatch(Permanent::isTapped);
        }

        @Test
        @CardUsed({GoldmeadowStalwart.class, Plains.class})
        @DisplayName("Reveals a Kithkin card it holds rather than paying the {3}")
        void revealsRatherThanPays() {
            giveAiPriority();
            harness.setHand(aiPlayer, List.of(new GoldmeadowStalwart(), new GoldmeadowStalwart()));
            addUntappedLand(aiPlayer, Plains.class);

            assertThat(ai.executeSpellCast(gd, ai.buildSpellCastingPlan(gd, 0, null, false), "AI (test)")).isTrue();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @CardUsed({KinsbaileAspirant.class, Plains.class})
        @DisplayName("Beholds a Kithkin it controls rather than paying the {2}, and pays it without one")
        void beholdsRatherThanPays() {
            giveAiPriority();
            harness.setHand(aiPlayer, List.of(new KinsbaileAspirant()));
            addUntappedLand(aiPlayer, Plains.class);
            assertThat(ai.buildSpellCastingPlan(gd, 0, null, false)).satisfies(plan ->
                    assertThat(plan == null || !ai.planCastPayment(gd, plan).payable()).isTrue());

            harness.addToBattlefield(aiPlayer, new KinsbaileAspirant());
            assertThat(ai.executeSpellCast(gd, ai.buildSpellCastingPlan(gd, 0, null, false), "AI (test)")).isTrue();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @CardUsed({Shock.class, Mountain.class})
        @DisplayName("Sends a burn spell aimed at the opponent without pre-filling other cost objects")
        void sendsForcedTargetWithoutCostObjects() {
            giveAiPriority();
            Shock shock = new Shock();
            harness.setHand(aiPlayer, List.of(shock));
            giveAiMountains(1);
            AiDecisionEngine.SpellCastingPlan plan = new AiDecisionEngine.SpellCastingPlan(
                    0, null, shock, human.getId(), null, null, null, null, List.of(),
                    new AiDecisionEngine.BeholdSelection(null, null), 0);

            assertThat(ai.sendPlannedCast(gd, plan, false)).isEqualTo(AiDecisionEngine.CastOutcome.SENT);
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard()).isSameAs(shock);
            assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(human.getId());
        }

        @Test
        @CardUsed({Shock.class})
        @DisplayName("A retargeted plan keeps everything but its target and targeting tax")
        void retargetedPlanKeepsTheRest() {
            Shock shock = new Shock();
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            AiDecisionEngine.SpellCastingPlan plan = new AiDecisionEngine.SpellCastingPlan(
                    2, null, shock, first, null, null, null, null, null,
                    new AiDecisionEngine.BeholdSelection(null, null), 0);

            AiDecisionEngine.SpellCastingPlan retargeted = plan.retargeted(second, 3);

            assertThat(retargeted).isEqualTo(new AiDecisionEngine.SpellCastingPlan(
                    2, null, shock, second, null, null, null, null, null,
                    new AiDecisionEngine.BeholdSelection(null, null), 3));
        }
    }

    @Nested
    @DisplayName("Cost objects a cast names, picked from the engine's candidates")
    class PlannedCostObjects {

        @Test
        @CardUsed({Vivisection.class, LlanowarElves.class, GrizzlyBears.class, Island.class})
        @DisplayName("Sacrifices the weakest creature that can be chosen, not one that can't be chosen")
        void sacrificeSkipsCreatureThatCantBeChosen() {
            giveAiPriority();
            for (int i = 0; i < 4; i++) {
                addUntappedLand(aiPlayer, Island.class);
            }
            LlanowarElves unchoosable = new LlanowarElves();
            unchoosable.addStaticEffect(new CantBeChosenEffect());
            Permanent elves = new Permanent(unchoosable);
            Permanent bears = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(elves, bears));
            harness.setHand(aiPlayer, List.of(new Vivisection()));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Vivisection");
            assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(elves).doesNotContain(bears);
        }

        @Test
        @CardUsed({Drought.class, TyphoidRats.class, Swamp.class})
        @DisplayName("Pays Drought's imposed sacrifice with a Swamp that can be chosen")
        void imposedSacrificeSkipsSwampThatCantBeChosen() {
            giveAiPriority();
            gd.playerBattlefields.get(human.getId()).add(new Permanent(new Drought()));
            Swamp unchoosable = new Swamp();
            unchoosable.addStaticEffect(new CantBeChosenEffect());
            Permanent guarded = new Permanent(unchoosable);
            guarded.setSummoningSick(false);
            gd.playerBattlefields.get(aiPlayer.getId()).add(guarded);
            Permanent swamp = addUntappedLand(aiPlayer, Swamp.class);
            harness.setHand(aiPlayer, List.of(new TyphoidRats()));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Typhoid Rats");
            assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(guarded).doesNotContain(swamp);
        }

        @Test
        @CardUsed({PhyrexianTribute.class, LlanowarElves.class, GrizzlyBears.class, SerraAngel.class})
        @DisplayName("Names the weakest creatures for a fixed sacrifice, leaving out those another cost names")
        void fixedSacrificeTakesWeakestNotYetNamed() {
            PhyrexianTribute tribute = new PhyrexianTribute();
            harness.setHand(aiPlayer, List.of(tribute));
            Permanent elves = new Permanent(new LlanowarElves());
            Permanent bears = new Permanent(new GrizzlyBears());
            Permanent angel = new Permanent(new SerraAngel());
            Permanent otherBears = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(elves, bears, angel, otherBears));
            Set<UUID> named = new HashSet<>(Set.of(elves.getId()));

            List<CostPayment> payments = ai.planPermanentCostPayments(gd, tribute, null, part -> true, named);

            assertThat(payments).singleElement().satisfies(payment -> assertThat(payment.permanentIds())
                    .containsExactlyInAnyOrder(bears.getId(), otherBears.getId()));
            assertThat(named).containsExactlyInAnyOrder(elves.getId(), bears.getId(), otherBears.getId());
        }

        @Test
        @CardUsed({PhyrexianTribute.class, GrizzlyBears.class})
        @DisplayName("Plans no payment when a cost lacks the permanents it takes")
        void unpayableCostPlansNothing() {
            PhyrexianTribute tribute = new PhyrexianTribute();
            harness.setHand(aiPlayer, List.of(tribute));
            gd.playerBattlefields.get(aiPlayer.getId()).add(new Permanent(new GrizzlyBears()));

            assertThat(ai.planPermanentCostPayments(gd, tribute, null, part -> true, new HashSet<>())).isNull();
        }

        @Test
        @CardUsed({BurnAtTheStake.class, GrizzlyBears.class})
        @DisplayName("Taps every untapped creature for a cost that taps any number of them")
        void tapAnyNumberTapsEveryUntappedCreature() {
            BurnAtTheStake burn = new BurnAtTheStake();
            harness.setHand(aiPlayer, List.of(burn));
            Permanent first = new Permanent(new GrizzlyBears());
            Permanent second = new Permanent(new GrizzlyBears());
            Permanent tapped = new Permanent(new GrizzlyBears());
            tapped.tap();
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(first, second, tapped));

            List<CostPayment> payments = ai.planPermanentCostPayments(gd, burn, null,
                    part -> !AiDecisionEngine.namedBeforeMana(part), new HashSet<>());

            assertThat(payments).singleElement().satisfies(payment -> assertThat(payment.permanentIds())
                    .containsExactlyInAnyOrder(first.getId(), second.getId()));
        }
    }

    @Nested
    @DisplayName("Cost cards a cast names, picked from the engine's candidates")
    class PlannedCostCards {

        @Test
        @CardUsed({TormentingVoice.class, SerraAngel.class, LlanowarElves.class, Mountain.class})
        @DisplayName("Discards the hand card worth least for a discard cost, not the first in hand")
        void discardCostDiscardsTheLeastValuableCard() {
            giveAiPriority();
            addUntappedLand(aiPlayer, Mountain.class);
            addUntappedLand(aiPlayer, Mountain.class);
            SerraAngel angel = new SerraAngel();
            LlanowarElves elves = new LlanowarElves();
            harness.setHand(aiPlayer, List.of(new TormentingVoice(), angel, elves));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Tormenting Voice"));
            assertThat(gd.playerGraveyards.get(aiPlayer.getId())).containsExactly(elves);
        }

        @Test
        @CardUsed({Shock.class, HolyDay.class, GrizzlyBears.class, Mountain.class})
        @DisplayName("Exiles only graveyard cards an X graveyard exile cost's predicate accepts")
        void exileXCostHonoursItsPredicate() {
            giveAiPriority();
            addUntappedLand(aiPlayer, Mountain.class);
            Shock shock = new Shock();
            shock.addCastingCost(new ExileCardsFromGraveyardCost(1, null, new CardTypePredicate(CardType.CREATURE),
                    false, false, ExileCardsFromGraveyardCost.Form.X, false, true, 0));
            HolyDay holyDay = new HolyDay();
            GrizzlyBears bears = new GrizzlyBears();
            gd.playerGraveyards.get(aiPlayer.getId()).addAll(List.of(holyDay, bears));
            harness.setHand(aiPlayer, List.of(shock));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Shock"));
            assertThat(gd.playerGraveyards.get(aiPlayer.getId())).containsExactly(holyDay);
        }

        @Test
        @CardUsed({Shock.class, ShivanDragon.class, GrizzlyBears.class, LlanowarElves.class, Mountain.class})
        @DisplayName("Collects evidence with the cheapest graveyard cards reaching its total")
        void collectEvidenceExilesTheCheapestCards() {
            giveAiPriority();
            addUntappedLand(aiPlayer, Mountain.class);
            Shock shock = new Shock();
            shock.addCastingCost(new CollectEvidenceCost(3));
            ShivanDragon dragon = new ShivanDragon();
            gd.playerGraveyards.get(aiPlayer.getId()).addAll(List.of(dragon, new GrizzlyBears(), new LlanowarElves()));
            harness.setHand(aiPlayer, List.of(shock));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Shock"));
            assertThat(gd.playerGraveyards.get(aiPlayer.getId())).containsExactly(dragon);
        }

        @Test
        @CardUsed({TreasureCruise.class, SerraAngel.class, GrizzlyBears.class, LlanowarElves.class, Island.class})
        @DisplayName("Delve exiles the cheapest graveyard cards, only as many as the mana needs")
        void delveExilesTheFewestCheapestCards() {
            giveAiPriority();
            giveAiIslands(4);
            SerraAngel firstAngel = new SerraAngel();
            SerraAngel secondAngel = new SerraAngel();
            gd.playerGraveyards.get(aiPlayer.getId()).addAll(List.of(firstAngel, secondAngel, new GrizzlyBears(),
                    new GrizzlyBears(), new LlanowarElves(), new LlanowarElves()));
            harness.setHand(aiPlayer, List.of(new TreasureCruise()));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Treasure Cruise"));
            assertThat(gd.playerGraveyards.get(aiPlayer.getId())).containsExactly(firstAngel, secondAngel);
        }

        @Test
        @CardUsed({SkaabRuinator.class, SerraAngel.class, GrizzlyBears.class, LlanowarElves.class, Island.class})
        @DisplayName("Exiles the graveyard creature cards of least mana value for a fixed graveyard exile")
        void fixedGraveyardExileTakesTheCheapestCards() {
            giveAiPriority();
            giveAiIslands(3);
            SerraAngel angel = new SerraAngel();
            gd.playerGraveyards.get(aiPlayer.getId()).addAll(List.of(angel, new GrizzlyBears(), new LlanowarElves(),
                    new GrizzlyBears()));
            harness.setHand(aiPlayer, List.of(new SkaabRuinator()));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Skaab Ruinator"));
            assertThat(gd.playerGraveyards.get(aiPlayer.getId())).containsExactly(angel);
        }
    }

    @Nested
    @DisplayName("Hand cards and chosen objects a cast names, picked from the engine's candidates")
    class PlannedHandExileAndChoices {

        /** A {4}{U} 3/3 creature that may exile any number of blue hand cards, each taking {2} off its cost. */
        private Card marchCreature() {
            Card card = new Card();
            card.setName("March Creature");
            card.setType(CardType.CREATURE);
            card.setManaCost("{4}{U}");
            card.setColor(CardColor.BLUE);
            card.setPower(3);
            card.setToughness(3);
            card.addCastingCost(ExileCardFromHandCost.anyNumber(new CardColorPredicate(CardColor.BLUE), 2));
            return card;
        }

        @Test
        @CardUsed({SphinxOfMagosi.class, AirElemental.class, Island.class})
        @DisplayName("Exiles the fewest, least valuable blue hand cards a hand exile reduction needs for the mana")
        void handExileReductionExilesTheFewestLeastValuableCards() {
            giveAiPriority();
            giveAiIslands(3);
            Card march = marchCreature();
            SphinxOfMagosi sphinx = new SphinxOfMagosi();
            AirElemental airElemental = new AirElemental();
            harness.setHand(aiPlayer, List.of(march, sphinx, airElemental));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(march));
            assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(sphinx);
            assertThat(gd.exiledCards).extracting(exiled -> exiled.card()).containsExactly(airElemental);
        }

        @Test
        @CardUsed({SphinxOfMagosi.class, Island.class})
        @DisplayName("Exiles no hand card for a hand exile reduction when its mana pays the whole cost")
        void handExileReductionExilesNothingWhenManaPays() {
            giveAiPriority();
            giveAiIslands(5);
            Card march = marchCreature();
            SphinxOfMagosi sphinx = new SphinxOfMagosi();
            harness.setHand(aiPlayer, List.of(march, sphinx));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(march));
            assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(sphinx);
            assertThat(gd.exiledCards).isEmpty();
        }

        @Test
        @CardUsed({CloseEncounter.class, AirElemental.class, GrizzlyBears.class, Forest.class})
        @DisplayName("Chooses the greatest-power creature that can be chosen for Close Encounter's additional cost")
        void creatureOrWarpedChoiceSkipsCreatureThatCantBeChosen() {
            giveAiPriority();
            addUntappedLand(aiPlayer, Forest.class);
            addUntappedLand(aiPlayer, Forest.class);
            AirElemental unchoosable = new AirElemental();
            unchoosable.addStaticEffect(new CantBeChosenEffect());
            gd.playerBattlefields.get(aiPlayer.getId()).add(new Permanent(unchoosable));
            harness.addToBattlefield(aiPlayer, new GrizzlyBears());
            Permanent target = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());
            harness.setHand(aiPlayer, List.of(new CloseEncounter()));

            ai.handleEvent(AiDecisionKind.GAME_STATE);
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(target);
        }

        @Test
        @CardUsed({MonstrousEmergence.class, AirElemental.class, GrizzlyBears.class, HillGiant.class, Forest.class})
        @DisplayName("Reveals the greatest-power creature for Monstrous Emergence rather than the first creature it controls")
        void creatureOrRevealedCardChoiceTakesTheGreatestPower() {
            giveAiPriority();
            addUntappedLand(aiPlayer, Forest.class);
            addUntappedLand(aiPlayer, Forest.class);
            harness.addToBattlefield(aiPlayer, new GrizzlyBears());
            Permanent target = harness.addToBattlefieldAndReturn(human, new HillGiant());
            harness.setHand(aiPlayer, List.of(new MonstrousEmergence(), new AirElemental()));

            ai.handleEvent(AiDecisionKind.GAME_STATE);
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(target);
        }

        @Test
        @CardUsed({CallerOfTheHunt.class, LlanowarElves.class, Forest.class})
        @DisplayName("Chooses the creature type most of its creatures have for a choose-a-creature-type cost")
        void creatureTypeCostChoosesTheMostCommonOwnType() {
            giveAiPriority();
            for (int i = 0; i < 3; i++) {
                addUntappedLand(aiPlayer, Forest.class);
            }
            harness.addToBattlefield(aiPlayer, new LlanowarElves());
            harness.addToBattlefield(aiPlayer, new LlanowarElves());
            CallerOfTheHunt caller = new CallerOfTheHunt();
            harness.setHand(aiPlayer, List.of(caller));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(caller);
                assertThat(entry.getBeholdChosenSubtype()).isEqualTo(CardSubtype.ELF);
            });
        }

        @Test
        @CardUsed({ChampionOfThePath.class, AirElemental.class, Mountain.class})
        @DisplayName("Beholds and exiles an Elemental card from its hand before an Elemental it controls")
        void beholdAndExileTakesAHandCardBeforeAPermanent() {
            giveAiPriority();
            giveAiMountains(4);
            Permanent onBattlefield = harness.addToBattlefieldAndReturn(aiPlayer, new AirElemental());
            AirElemental inHand = new AirElemental();
            harness.setHand(aiPlayer, List.of(new ChampionOfThePath(), inHand));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Champion of the Path"));
            assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(onBattlefield);
            assertThat(gd.exiledCards).extracting(exiled -> exiled.card()).containsExactly(inHand);
        }
    }

    @Nested
    @DisplayName("Convoke creatures and cost-reduction sacrifices, picked from the engine's candidates")
    class PlannedConvokeAndReduction {

        @Test
        @CardUsed({GrizzlyBears.class, Island.class})
        @DisplayName("Convokes with creatures that can be chosen, not one that can't be chosen")
        void convokeSkipsCreatureThatCantBeChosen() {
            giveAiPriority();
            giveAiIslands(2);
            GrizzlyBears unchoosable = new GrizzlyBears();
            unchoosable.addStaticEffect(new CantBeChosenEffect());
            Permanent guarded = new Permanent(unchoosable);
            Permanent first = new Permanent(new GrizzlyBears());
            Permanent second = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(guarded, first, second));
            Card convokeSpell = new Card();
            convokeSpell.setName("Convoke Test Creature");
            convokeSpell.setType(CardType.CREATURE);
            convokeSpell.setManaCost("{3}{U}");
            convokeSpell.setPower(4);
            convokeSpell.setToughness(4);
            convokeSpell.setKeywords(EnumSet.of(Keyword.CONVOKE));
            harness.setHand(aiPlayer, List.of(convokeSpell));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(convokeSpell));
            assertThat(guarded.isTapped()).isFalse();
            assertThat(first.isTapped()).isTrue();
            assertThat(second.isTapped()).isTrue();
        }

        @Test
        @CardUsed({TorgaarFamineIncarnate.class, LlanowarElves.class, GrizzlyBears.class})
        @DisplayName("Sacrifices a creature that can be chosen for Torgaar's cost reduction, not one that can't be chosen")
        void reductionSacrificeSkipsCreatureThatCantBeChosen() {
            giveAiPriority();
            LlanowarElves unchoosable = new LlanowarElves();
            unchoosable.addStaticEffect(new CantBeChosenEffect());
            Permanent guarded = new Permanent(unchoosable);
            Permanent bears = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(guarded, bears));
            harness.addMana(aiPlayer, ManaColor.BLACK, 2);
            harness.addMana(aiPlayer, ManaColor.COLORLESS, 4);
            TorgaarFamineIncarnate torgaar = new TorgaarFamineIncarnate();
            harness.setHand(aiPlayer, List.of(torgaar));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(torgaar));
            assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(guarded).doesNotContain(bears);
        }

        @Test
        @CardUsed({TorgaarFamineIncarnate.class, LlanowarElves.class, GrizzlyBears.class})
        @DisplayName("Sacrifices only as many of the cheapest creatures as Torgaar's mana still needs")
        void reductionSacrificeTakesTheFewestCheapestCreatures() {
            giveAiPriority();
            Permanent elves = new Permanent(new LlanowarElves());
            elves.setSummoningSick(true);
            Permanent bears = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(bears, elves));
            harness.addMana(aiPlayer, ManaColor.BLACK, 2);
            harness.addMana(aiPlayer, ManaColor.COLORLESS, 4);
            TorgaarFamineIncarnate torgaar = new TorgaarFamineIncarnate();
            harness.setHand(aiPlayer, List.of(torgaar));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(torgaar));
            assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(bears).doesNotContain(elves);
        }
    }

    /**
     * Cost prompts the engine asks the AI while it casts — a cast session's cost steps and the object a stopped cast's
     * unnamed cost takes — answered by the AI's cost planner.
     */
    @Nested
    @DisplayName("Cast cost prompts")
    class CastCostPrompts {

        @Test
        @CardUsed({BeastMode.class, GrizzlyBears.class})
        @DisplayName("Pays optional teamwork when asked, tapping a creature for its bonus")
        void paysOptionalTeamwork() {
            giveAiPriority();
            Permanent tapper = new Permanent(new GrizzlyBears());
            Permanent target = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(tapper, target));
            harness.addMana(aiPlayer, ManaColor.GREEN, 3);
            harness.setHand(aiPlayer, List.of(new BeastMode()));

            beginCastAnsweredByAi(target.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(tapper.isTapped() || target.isTapped()).isTrue();
        }

        @Test
        @CardUsed({BurnAtTheStake.class, GrizzlyBears.class})
        @DisplayName("Taps every creature it may for a cost tapping any number of creatures")
        void tapsEveryCreatureForAnyNumberTapCost() {
            giveAiPriority();
            Permanent first = new Permanent(new GrizzlyBears());
            Permanent second = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(first, second));
            harness.addMana(aiPlayer, ManaColor.RED, 5);
            harness.setHand(aiPlayer, List.of(new BurnAtTheStake()));

            beginCastAnsweredByAi(human.getId());

            assertThat(gd.stack).hasSize(1);
            assertThat(first.isTapped()).isTrue();
            assertThat(second.isTapped()).isTrue();
        }

        @Test
        @CardUsed({TreasureCruise.class, ShivanDragon.class, GrizzlyBears.class, EliteVanguard.class})
        @DisplayName("Delve exiles only the cards the mana needs, the lowest mana value first")
        void delveExilesTheFewestCheapestCards() {
            giveAiPriority();
            ShivanDragon dragon = new ShivanDragon();
            GrizzlyBears firstBears = new GrizzlyBears();
            GrizzlyBears secondBears = new GrizzlyBears();
            GrizzlyBears thirdBears = new GrizzlyBears();
            EliteVanguard vanguard = new EliteVanguard();
            harness.setHand(aiPlayer, List.of(new TreasureCruise()));
            harness.setGraveyard(aiPlayer, List.of(dragon, firstBears, secondBears, thirdBears, vanguard));
            harness.addMana(aiPlayer, ManaColor.BLUE, 5);

            beginCastAnsweredByAi(null);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerGraveyards.get(aiPlayer.getId())).extracting(Card::getId)
                    .containsExactlyInAnyOrder(dragon.getId(), thirdBears.getId());
        }

        @Test
        @CardUsed({TormentingVoice.class, ShivanDragon.class, GrizzlyBears.class})
        @DisplayName("The Easy AI discards its least valuable card for a discard cost, not its highest mana value")
        void easyDiscardsLeastValuableCardForCost() {
            giveAiPriority();
            ShivanDragon dragon = new ShivanDragon();
            GrizzlyBears bears = new GrizzlyBears();
            TormentingVoice voice = new TormentingVoice();
            harness.setHand(aiPlayer, List.of(voice, dragon, bears));
            harness.addMana(aiPlayer, ManaColor.RED, 2);
            GameData.SpellCastReplay cast = new GameData.SpellCastReplay(aiPlayer,
                    com.github.laxika.magicalvibes.model.CastRequest.forCard(0).build(), voice.getId(),
                    null, null, null, null, null, false, null);
            com.github.laxika.magicalvibes.model.CostKey key = harness.getCastingCostService()
                    .additionalCostParts(gd, aiPlayer.getId(), voice).getFirst().key();
            gd.interaction.beginInteraction(new PendingInteraction.DiscardChoice(aiPlayer.getId(), List.of(1, 2), 1,
                    com.github.laxika.magicalvibes.model.DiscardFollowUp.castCostChoice(cast, key),
                    "Choose a card to discard to cast Tormenting Voice.", null, null, false));

            ai.handleEvent(AiDecisionKind.INTERACTION);

            assertThat(gd.playerGraveyards.get(aiPlayer.getId())).extracting(Card::getId).contains(bears.getId())
                    .doesNotContain(dragon.getId());
        }

        /**
         * Begins the cast of the AI's first hand card through the cast session and lets the AI answer every prompt
         * it asks, save a target step, answered with {@code targetId}.
         */
        private void beginCastAnsweredByAi(UUID targetId) {
            new PlayCardRequestDispatchService(harness.getGameService())
                    .beginCast(gd, aiPlayer, BeginCastRequest.fromHand(0));
            for (int prompts = 0; prompts < 8 && gd.interaction.activeInteraction() != null; prompts++) {
                PendingInteraction active = gd.interaction.activeInteraction();
                if (targetId != null && active instanceof PendingInteraction.PermanentChoice choice
                        && choice.context() instanceof PermanentChoiceContext.CastStepTargets) {
                    harness.getGameService().handleInteractionAnswer(gd, aiPlayer,
                            new InteractionAnswer.PermanentChosen(targetId));
                } else {
                    ai.handleEvent(AiDecisionKind.INTERACTION);
                }
                if (gd.interaction.activeInteraction() == active) {
                    throw new AssertionError("Prompt left unanswered: " + active);
                }
            }
        }
    }

    /**
     * Land plays and hand casts picked from the engine's legal casts, and the one check that a sent cast started.
     */
    @Nested
    @DisplayName("Legal casts and the cast-started check")
    class LegalCastsAndCastStarted {

        @Test
        @CardUsed({CorneredMarket.class, EvolvingWilds.class, Plains.class})
        @DisplayName("Plays a legal land when the first land in hand can't be played")
        void playsLegalLandWhenFirstLandCantBePlayed() {
            giveAiPriority();
            harness.addToBattlefield(aiPlayer, new CorneredMarket());
            harness.addToBattlefield(aiPlayer, new EvolvingWilds());
            Plains plains = new Plains();
            harness.setHand(aiPlayer, List.of(new EvolvingWilds(), plains));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.playerHands.get(aiPlayer.getId())).doesNotContain(plains);
            assertThat(gd.playerBattlefields.get(aiPlayer.getId()))
                    .anySatisfy(permanent -> assertThat(permanent.getCard()).isSameAs(plains));
        }

        @Test
        @CardUsed({BonecrusherGiant.class, RagingGoblin.class, Mountain.class})
        @DisplayName("Passes over a card it could cast only as its Adventure and casts another spell")
        void skipsCardCastableOnlyAsAdventure() {
            giveAiPriority();
            giveAiMountains(2);
            RagingGoblin goblin = new RagingGoblin();
            harness.setHand(aiPlayer, List.of(new BonecrusherGiant(), goblin));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(goblin));
        }

        @Test
        @CardUsed({Shock.class})
        @DisplayName("A cast stopped at one of its steps, its card back in hand, counts as started")
        void castStoppedAtAStepCountsAsStarted() {
            giveAiPriority();
            Shock shock = new Shock();
            harness.setHand(aiPlayer, List.of(shock));
            harness.addMana(aiPlayer, ManaColor.RED, 1);

            new PlayCardRequestDispatchService(harness.getGameService())
                    .beginCast(gd, aiPlayer, BeginCastRequest.fromHand(0));

            assertThat(gd.playerHands.get(aiPlayer.getId())).contains(shock);
            assertThat(ai.castStarted(gd, com.github.laxika.magicalvibes.model.Zone.HAND, aiPlayer.getId(),
                    shock.getId())).isTrue();
        }

        @Test
        @CardUsed({Shock.class})
        @DisplayName("A card still in hand with no cast of it stopped has not started a cast")
        void cardStillInHandHasNotStartedACast() {
            giveAiPriority();
            Shock shock = new Shock();
            harness.setHand(aiPlayer, List.of(shock));

            assertThat(ai.castStarted(gd, com.github.laxika.magicalvibes.model.Zone.HAND, aiPlayer.getId(),
                    shock.getId())).isFalse();
        }

        @Test
        @CardUsed({GrizzlyBears.class, Island.class})
        @DisplayName("Casts a convoke commander, tapping creatures for the mana its lands don't make")
        void castsConvokeCommander() {
            giveAiPriority();
            harness.setHand(aiPlayer, List.of());
            gd.format = DeckFormat.COMMANDER;
            giveAiIslands(2);
            Permanent first = new Permanent(new GrizzlyBears());
            Permanent second = new Permanent(new GrizzlyBears());
            gd.playerBattlefields.get(aiPlayer.getId()).addAll(List.of(first, second));
            Card commander = new Card();
            commander.setName("Convoke Test Commander");
            commander.setType(CardType.CREATURE);
            commander.setManaCost("{3}{U}");
            commander.setPower(4);
            commander.setToughness(4);
            commander.setKeywords(EnumSet.of(Keyword.CONVOKE));
            commander.setOwnerId(aiPlayer.getId());
            commander.freeze();
            gd.makeCommander(aiPlayer.getId(), commander);
            gd.playerCommandZones.put(aiPlayer.getId(), new ArrayList<>(List.of(commander)));

            ai.handleEvent(AiDecisionKind.GAME_STATE);

            assertThat(gd.playerCommandZones.get(aiPlayer.getId())).isEmpty();
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(commander));
            assertThat(first.isTapped()).isTrue();
            assertThat(second.isTapped()).isTrue();
        }
    }
}
