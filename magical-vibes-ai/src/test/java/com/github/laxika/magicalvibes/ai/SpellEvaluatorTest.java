package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.a.ActOfTreason;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AlexiosDeimosOfKosmos;
import com.github.laxika.magicalvibes.cards.a.AltarsReap;
import com.github.laxika.magicalvibes.cards.b.BenalishMarshal;
import com.github.laxika.magicalvibes.cards.b.Blastoderm;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BlindingBeam;
import com.github.laxika.magicalvibes.cards.b.BloodthroneVampire;
import com.github.laxika.magicalvibes.cards.c.CloseEncounter;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.c.CripplingFear;
import com.github.laxika.magicalvibes.cards.c.CrystallineArmor;
import com.github.laxika.magicalvibes.cards.d.DarksteelAxe;
import com.github.laxika.magicalvibes.cards.d.DefensiveManeuvers;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.e.EntrancingMelody;
import com.github.laxika.magicalvibes.cards.f.FalkenrathNoble;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GlaringSpotlight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HealingGrace;
import com.github.laxika.magicalvibes.cards.h.HexMagic;
import com.github.laxika.magicalvibes.cards.h.Hibernation;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HuntersFeast;
import com.github.laxika.magicalvibes.cards.i.InciteRebellion;
import com.github.laxika.magicalvibes.cards.i.InspiringCleric;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.IvoryMask;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MidnightHaunting;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.m.MoggFanatic;
import com.github.laxika.magicalvibes.cards.n.Nekrataal;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.PanicAttack;
import com.github.laxika.magicalvibes.cards.p.PrismaticEnding;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.r.RelentlessAssault;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.r.RoyalAssassin;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Solitude;
import com.github.laxika.magicalvibes.cards.s.Stun;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TrollAscetic;
import com.github.laxika.magicalvibes.cards.w.WallOfFire;
import com.github.laxika.magicalvibes.cards.w.WhiteKnight;
import com.github.laxika.magicalvibes.cards.w.WildGrowth;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.amount.ChosenCreatureOrWarpedCardPower;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.CantBeChosenEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.AllowPlayMatchingCardsFromGraveyardThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class SpellEvaluatorTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;
    private SpellEvaluator spellEvaluator;
    private BoardEvaluator boardEvaluator;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        boardEvaluator = new BoardEvaluator(harness.getGameQueryService());
        spellEvaluator = new SpellEvaluator(harness.getGameQueryService(), boardEvaluator,
                harness.getValidTargetService());

        gd.playerBattlefields.get(player1.getId()).clear();
        gd.playerBattlefields.get(player2.getId()).clear();
    }

    @Test
    @DisplayName("Exiling your hand to draw that many is scored by the cards in hand")
    void exileHandThenDrawThatManyScoresTheHand() {
        gd.playerHands.get(player1.getId()).clear();
        gd.playerHands.get(player1.getId()).addAll(List.of(new GrizzlyBears(), new GrizzlyBears()));
        double twoCards = spellEvaluator.estimateSpellValue(gd, new HexMagic(), player1.getId());
        gd.playerHands.get(player1.getId()).clear();
        double noCards = spellEvaluator.estimateSpellValue(gd, new HexMagic(), player1.getId());

        assertThat(twoCards).isGreaterThan(noCards);
    }

    @Test
    @DisplayName("An enters trigger whose first step exiles a target creature is scored as removal")
    void sequencedEntersRemovalIsScored() {
        double withoutTarget = spellEvaluator.estimateSpellValue(gd, new Solitude(), player1.getId());
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new SerraAngel()));
        double withTarget = spellEvaluator.estimateSpellValue(gd, new Solitude(), player1.getId());

        assertThat(withTarget).isGreaterThan(withoutTarget);
    }

    @Test
    @DisplayName("An exile made only under a condition (Prismatic Ending) is scored as removal")
    void conditionalExileIsScoredAsRemoval() {
        double withoutTarget = spellEvaluator.estimateSpellValue(gd, new PrismaticEnding(), player1.getId());
        harness.addToBattlefield(player2, new SerraAngel());
        double withTarget = spellEvaluator.estimateSpellValue(gd, new PrismaticEnding(), player1.getId());

        assertThat(withTarget).isGreaterThan(withoutTarget);
    }

    @Test
    @DisplayName("Creature card value correlates with P/T + keywords")
    void creatureValueCorrelatesWithStats() {
        double bearsValue = spellEvaluator.estimateSpellValue(gd, new GrizzlyBears(), player1.getId());
        double serraValue = spellEvaluator.estimateSpellValue(gd, new SerraAngel(), player1.getId());

        // Serra Angel (4/4 flying vigilance) should be worth more than Grizzly Bears (2/2)
        assertThat(serraValue).isGreaterThan(bearsValue);
        assertThat(bearsValue).isGreaterThan(0);
    }

    @Test
    @DisplayName("Close Encounter is scored by the power of the creature the AI would choose for it")
    void closeEncounterScoredByGreatestChosenPower() {
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new HillGiant()));
        gd.playerBattlefields.get(player1.getId()).add(new Permanent(new GrizzlyBears()));
        double withBearsOnly = spellEvaluator.estimateSpellValue(gd, new CloseEncounter(), player1.getId());
        gd.playerBattlefields.get(player1.getId()).add(new Permanent(new SerraAngel()));
        double withAngel = spellEvaluator.estimateSpellValue(gd, new CloseEncounter(), player1.getId());

        assertThat(spellEvaluator.estimateDamageAmount(gd, new CloseEncounter(),
                new ChosenCreatureOrWarpedCardPower(), player1.getId())).isEqualTo(4);
        assertThat(withAngel).isGreaterThan(withBearsOnly);
    }

    @Test
    @DisplayName("Close Encounter is not scored by a creature that can't be chosen")
    void closeEncounterIgnoresUnchoosableCreature() {
        gd.playerBattlefields.get(player1.getId()).add(new Permanent(new GrizzlyBears()));
        Card angel = new SerraAngel();
        angel.addStaticEffect(new CantBeChosenEffect());
        gd.playerBattlefields.get(player1.getId()).add(new Permanent(angel));

        assertThat(spellEvaluator.estimateDamageAmount(gd, new CloseEncounter(),
                new ChosenCreatureOrWarpedCardPower(), player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Damage spell has positive value when opponent has a creature it can kill")
    void damageSpellKillsCreature() {
        // Opponent has a 2/2
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        double shockValue = spellEvaluator.estimateSpellValue(gd, new Shock(), player1.getId());

        // Shock (2 damage) can kill the 2/2, so it should have positive value
        assertThat(shockValue).isGreaterThan(0);
    }

    @Test
    @DisplayName("Damage spell to face when no creatures to kill")
    void damageSpellFaceDamage() {
        // No opponent creatures
        double shockValue = spellEvaluator.estimateSpellValue(gd, new Shock(), player1.getId());

        // Still positive (face damage = 2 * 1.5 = 3.0)
        assertThat(shockValue).isGreaterThan(0);
    }

    @Test
    @DisplayName("Damage spell value higher against big creature than face damage")
    void damageSpellPrefersBigCreatureKill() {
        // Opponent has a 2/2 that Shock can kill
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        double withCreature = spellEvaluator.estimateSpellValue(gd, new Shock(), player1.getId());

        gd.playerBattlefields.get(player2.getId()).clear();
        double withoutCreature = spellEvaluator.estimateSpellValue(gd, new Shock(), player1.getId());

        // Value should be higher when there's a creature to kill
        assertThat(withCreature).isGreaterThanOrEqualTo(withoutCreature);
    }

    @Test
    @DisplayName("Detrimental aura has higher value when opponent has bigger creature")
    void detrimentalAuraValueScalesWithTarget() {
        // Opponent has a small creature
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        double valueSmall = spellEvaluator.estimateSpellValue(gd, new Pacifism(), player1.getId());

        // Now opponent has a big creature instead
        gd.playerBattlefields.get(player2.getId()).clear();
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(airElemental);

        double valueBig = spellEvaluator.estimateSpellValue(gd, new Pacifism(), player1.getId());

        assertThat(valueBig).isGreaterThan(valueSmall);
    }

    @Test
    @DisplayName("Aura has zero value when no valid targets")
    void auraNoTargetsZeroValue() {
        // No opponent creatures
        double value = spellEvaluator.estimateSpellValue(gd, new Pacifism(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    // ===== Gain control effects =====

    @Test
    @DisplayName("Gain control spell has positive value when opponent has creatures")
    void gainControlPositiveValueWithTargets() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Island());
        }
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        double value = spellEvaluator.estimateSpellValue(gd, new EntrancingMelody(), player1.getId());

        assertThat(value).isGreaterThan(0);
    }

    @Test
    @DisplayName("Gain control spell has zero value when opponent has no creatures")
    void gainControlZeroValueWithoutTargets() {
        double value = spellEvaluator.estimateSpellValue(gd, new EntrancingMelody(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    @Test
    @DisplayName("Gain control spell is valued higher than destroy for same target")
    void gainControlValueHigherThanDestroy() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Island());
        }
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        double stealValue = spellEvaluator.estimateSpellValue(gd, new EntrancingMelody(), player1.getId());
        double shockValue = spellEvaluator.estimateSpellValue(gd, new Shock(), player1.getId());

        // Stealing a creature should be more valuable than just killing it
        assertThat(stealValue).isGreaterThan(shockValue);
    }

    // ===== Temporary steal (GainControlOfTargetEffect END_OF_TURN) =====

    @Test
    @DisplayName("Temporary steal spell has positive value when opponent has creatures")
    void temporaryStealSpellPositiveValueWithTargets() {
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        double value = spellEvaluator.estimateSpellValue(gd, new ActOfTreason(), player1.getId());

        assertThat(value).isGreaterThan(0);
    }

    @Test
    @DisplayName("Temporary steal spell has zero value when opponent has no creatures")
    void temporaryStealSpellZeroValueWithoutTargets() {
        // No opponent creatures on the battlefield
        double value = spellEvaluator.estimateSpellValue(gd, new ActOfTreason(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    // ===== Extra combat (Relentless Assault) =====

    @Test
    @DisplayName("Relentless Assault has zero value with no creatures on the board")
    void extraCombatZeroValueWithEmptyBoard() {
        gd.currentStep = TurnStep.POSTCOMBAT_MAIN;

        double value = spellEvaluator.estimateSpellValue(gd, new RelentlessAssault(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    @Test
    @DisplayName("Relentless Assault has positive value postcombat with tapped attackers to untap")
    void extraCombatValuesTappedAttackers() {
        gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        bears.tap();
        gd.playerBattlefields.get(player1.getId()).add(bears);
        CombatHistoryFixtures.creatureAttacked(gd, bears);

        double value = spellEvaluator.estimateSpellValue(gd, new RelentlessAssault(), player1.getId());

        assertThat(value).isGreaterThan(0);
    }

    @Test
    @DisplayName("Relentless Assault has zero value in the precombat main — the extra combat adds no attack")
    void extraCombatZeroValuePrecombat() {
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(bears);

        double value = spellEvaluator.estimateSpellValue(gd, new RelentlessAssault(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    @Test
    @DisplayName("Relentless Assault postcombat also counts untapped creatures that were held back")
    void extraCombatValuesHeldBackCreatures() {
        gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(bears);

        double value = spellEvaluator.estimateSpellValue(gd, new RelentlessAssault(), player1.getId());

        assertThat(value).isGreaterThan(0);
    }

    // ===== Can't block this turn (Panic Attack / Stun) =====

    @Test
    @DisplayName("Panic Attack has zero value with no creatures on the board")
    void panicAttackZeroValueWithEmptyBoard() {
        double value = spellEvaluator.estimateSpellValue(gd, new PanicAttack(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    @Test
    @DisplayName("Panic Attack has zero value when the AI has no attackers")
    void panicAttackZeroValueWithoutAttackers() {
        Permanent oppBears = new Permanent(new GrizzlyBears());
        oppBears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppBears);

        double value = spellEvaluator.estimateSpellValue(gd, new PanicAttack(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    @Test
    @DisplayName("Panic Attack has zero value when the AI's only creature is summoning sick")
    void panicAttackZeroValueWithSummoningSickOnly() {
        Permanent sickBears = new Permanent(new GrizzlyBears());
        sickBears.setSummoningSick(true);
        gd.playerBattlefields.get(player1.getId()).add(sickBears);

        Permanent oppBears = new Permanent(new GrizzlyBears());
        oppBears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppBears);

        double value = spellEvaluator.estimateSpellValue(gd, new PanicAttack(), player1.getId());

        assertThat(value).isEqualTo(0);
    }

    @Test
    @DisplayName("Panic Attack has positive value with attackers and opponent blockers")
    void panicAttackPositiveWithAttackersAndBlockers() {
        Permanent ownBears = new Permanent(new GrizzlyBears());
        ownBears.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(ownBears);

        Permanent oppAngel = new Permanent(new SerraAngel());
        oppAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppAngel);

        double value = spellEvaluator.estimateSpellValue(gd, new PanicAttack(), player1.getId());

        assertThat(value).isGreaterThan(0);
    }

    @Test
    @DisplayName("Stun keeps cantrip value when the AI has no attackers")
    void stunKeepsDrawValueWithoutAttackers() {
        Permanent oppBears = new Permanent(new GrizzlyBears());
        oppBears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppBears);

        // Can't-block is dead without attackers, but Draw a card still scores.
        double value = spellEvaluator.estimateSpellValue(gd, new Stun(), player1.getId());

        assertThat(value).isGreaterThan(0);
    }

    @Test
    @DisplayName("Temporary steal is valued less than permanent steal for the same target")
    void temporaryStealLowerValueThanPermanentSteal() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Island());
        }
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        double tempStealValue = spellEvaluator.estimateSpellValue(gd, new ActOfTreason(), player1.getId());
        double permStealValue = spellEvaluator.estimateSpellValue(gd, new EntrancingMelody(), player1.getId());

        // Permanent control is worth more than temporary control for the same target
        assertThat(tempStealValue).isLessThan(permStealValue);
    }

    @Test
    @DisplayName("Temporary steal value scales with the value of the target creature")
    void temporaryStealValueScalesWithTarget() {
        // Small target
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);
        double smallTargetValue = spellEvaluator.estimateSpellValue(gd, new ActOfTreason(), player1.getId());

        // Large target
        gd.playerBattlefields.get(player2.getId()).clear();
        Permanent airElemental = new Permanent(new AirElemental());
        airElemental.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(airElemental);
        double largeTargetValue = spellEvaluator.estimateSpellValue(gd, new ActOfTreason(), player1.getId());

        assertThat(largeTargetValue).isGreaterThan(smallTargetValue);
    }

    // ===== evaluateAbilityEffects =====

    @Test
    @DisplayName("A self boost scores power*2 + toughness")
    void boostSelfEffectScoring() {
        // {R}: +1/+0 (Shivan Dragon style)
        double value = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(BoostEffect.self(1, 0)), player1.getId());
        assertThat(value).isEqualTo(2.0); // 1*2.0 + 0

        // +2/+2 pump
        double bigPump = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(BoostEffect.self(2, 2)), player1.getId());
        assertThat(bigPump).isEqualTo(6.0); // 2*2.0 + 2
    }

    @Test
    @DisplayName("RegenerateEffect scores 4.0")
    void regenerateEffectScoring() {
        double value = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new RegenerateEffect()), player1.getId());
        assertThat(value).isEqualTo(4.0);
    }

    @Test
    @DisplayName("ScryEffect scores count * 2.0")
    void scryEffectScoring() {
        double scry1 = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new ScryEffect(1)), player1.getId());
        assertThat(scry1).isEqualTo(2.0);

        double scry3 = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new ScryEffect(3)), player1.getId());
        assertThat(scry3).isEqualTo(6.0);
    }

    @Test
    @DisplayName("Countering a face-down spell is worth what its face-down mana value of 0 says")
    void counteringFaceDownSpellIsValuedByFaceDownManaValue() {
        StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, new SerraAngel(), player2.getId(),
                "a face-down spell", new java.util.ArrayList<>(), 0);
        spell.setCastFaceDown(true);
        gd.stack.add(spell);

        double value = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new com.github.laxika.magicalvibes.model.effect.CounterSpellEffect()), player1.getId());

        assertThat(value).isZero();
    }

    @Test
    @DisplayName("+1/+1 counters on each creature you control scale with creature count")
    void counterOnEachCreatureScalesWithCount() {
        // No creatures: value should be 0
        double noCreatures = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentIsCreaturePredicate())), player1.getId());
        assertThat(noCreatures).isEqualTo(0.0);

        // Add 3 creatures
        for (int i = 0; i < 3; i++) {
            Permanent creature = new Permanent(new GrizzlyBears());
            creature.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(creature);
        }

        double withCreatures = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentIsCreaturePredicate())), player1.getId());
        assertThat(withCreatures).isEqualTo(10.5); // 3 * 1 * 3.5
    }

    @Test
    @DisplayName("+1/+1 counter on target creature scores count * 3.5")
    void counterOnTargetCreatureScoring() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        double value = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2)), player1.getId());
        assertThat(value).isEqualTo(7.0); // 2 * 3.5
    }

    @Test
    @DisplayName("+1/+1 counter on target creature is worth nothing without an own creature it can target")
    void counterOnTargetCreatureNeedsATarget() {
        List<CardEffect> counter = List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2));
        assertThat(spellEvaluator.evaluateAbilityEffects(gd, counter, player1.getId())).isZero();

        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new Blastoderm()); // shroud
        assertThat(spellEvaluator.evaluateAbilityEffects(gd, counter, player1.getId())).isZero();
    }

    @Test
    @DisplayName("A pump spell is worth nothing while the AI's only creature has shroud")
    void pumpNeedsACreatureItCanTarget() {
        harness.addToBattlefield(player1, new Blastoderm());
        assertThat(spellEvaluator.estimateSpellValue(gd, new GiantGrowth(), player1.getId())).isZero();

        harness.addToBattlefield(player1, new GrizzlyBears());
        assertThat(spellEvaluator.estimateSpellValue(gd, new GiantGrowth(), player1.getId())).isPositive();
    }

    @Test
    @DisplayName("An activated ability is worth only what it can do to creatures its permanent's ability can target")
    void activatedAbilityJudgesTargetsAsItsPermanents() {
        Permanent assassin = harness.addToBattlefieldAndReturn(player1, new RoyalAssassin());
        ActivatedAbility ability = assassin.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst();
        Permanent untapped = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        assertThat(spellEvaluator.evaluateActivatedAbility(gd, ability, assassin, player1.getId())).isZero();

        Permanent knight = harness.addToBattlefieldAndReturn(player2, new WhiteKnight()); // protection from black
        knight.tap();
        assertThat(spellEvaluator.evaluateActivatedAbility(gd, ability, assassin, player1.getId())).isZero();

        untapped.tap();
        assertThat(spellEvaluator.evaluateActivatedAbility(gd, ability, assassin, player1.getId())).isPositive();
    }

    @Test
    @DisplayName("TapPermanentsEffect(TARGET) scores based on opponent creature value")
    void tapTargetPermanentScoring() {
        // No opponent creatures: value should be 0
        double noCreatures = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new TapPermanentsEffect(Subjects.target())), player1.getId());
        assertThat(noCreatures).isEqualTo(0.0);

        // Add opponent creature
        Permanent angel = new Permanent(new SerraAngel());
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(angel);

        double withCreature = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new TapPermanentsEffect(Subjects.target())), player1.getId());
        assertThat(withCreature).isGreaterThan(0.0);
    }

    @Test
    @DisplayName("Blinding Beam has positive value against an untapped opponent creature")
    void blindingBeamScoresItsTapMode() {
        Permanent creature = new Permanent(new AirElemental());
        creature.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(creature);

        double value = spellEvaluator.estimateSpellValue(gd, new BlindingBeam(), player1.getId());

        assertThat(value).isGreaterThan(0.0);
    }

    @Test
    @DisplayName("CostEffect instances are skipped in ability evaluation")
    void costEffectsAreSkipped() {
        // SacrificeSelfCost + DealDamage — only damage should be scored
        List<CardEffect> effects = List.of(
                new SacrificeSelfCost(),
                DealDamageEffect.toAnyTarget(1));

        double value = spellEvaluator.evaluateAbilityEffects(gd, effects, player1.getId());

        // Should only include the damage value, not the cost
        // DealDamageEffect(1) → falls through to evaluateSingleEffect → face damage = 1*1.5
        assertThat(value).isGreaterThan(0.0);
    }

    @Test
    @DisplayName("Pay life cost is not scored as a positive effect")
    void payLifeCostNotScoredPositively() {
        // PayLifeCost + DrawCard — only draw should be scored
        List<CardEffect> effects = List.of(
                new PayLifeCost(2),
                new DrawCardEffect());

        double withCost = spellEvaluator.evaluateAbilityEffects(gd, effects, player1.getId());

        // DrawCardEffect falls through to evaluateSingleEffect
        double drawOnly = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new DrawCardEffect()), player1.getId());

        // Value should be the same whether or not the cost is present (costs are skipped)
        assertThat(withCost).isEqualTo(drawOnly);
    }

    @Test
    @DisplayName("Making each opponent draw is scored as a cost, not as the AI's own card advantage")
    void opponentDrawScoredAsACost() {
        double value = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new DrawCardEffect(1, Subjects.eachOpponent())), player1.getId());

        assertThat(value).isLessThan(0.0);
    }

    @Test
    @DisplayName("A draw at the beginning of the next turn's upkeep is scored as the AI's own draw")
    void delayedDrawScoredAsADraw() {
        double delayed = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(2))),
                player1.getId());
        double now = spellEvaluator.evaluateAbilityEffects(gd, List.of(new DrawCardEffect(2)), player1.getId());

        assertThat(delayed).isPositive().isEqualTo(now);
    }

    @Test
    @DisplayName("Each player drawing the same number gives the AI no card advantage")
    void eachPlayerDrawScoredAsNoAdvantage() {
        double value = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new DrawCardEffect(2, Subjects.eachPlayer())), player1.getId());

        assertThat(value).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Multiple non-cost effects are summed")
    void multipleEffectsAreSummed() {
        double boostOnly = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(BoostEffect.self(1, 0)), player1.getId());
        double regenOnly = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new RegenerateEffect()), player1.getId());

        double combined = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(BoostEffect.self(1, 0), new RegenerateEffect()), player1.getId());

        assertThat(combined).isEqualTo(boostOnly + regenOnly);
    }

    @Test
    @DisplayName("TapTargetPermanent ignores already tapped creatures")
    void tapTargetIgnoresTappedCreatures() {
        // One untapped, one tapped
        Permanent untapped = new Permanent(new GrizzlyBears());
        untapped.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(untapped);

        Permanent tapped = new Permanent(new SerraAngel());
        tapped.setSummoningSick(false);
        tapped.tap();
        gd.playerBattlefields.get(player2.getId()).add(tapped);

        double value = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new TapPermanentsEffect(Subjects.target())), player1.getId());

        // Value should be based on the untapped 2/2, not the tapped 4/4
        // Remove the tapped creature and check only the untapped one gives the same result
        gd.playerBattlefields.get(player2.getId()).remove(tapped);
        double untappedOnly = spellEvaluator.evaluateAbilityEffects(
                gd, List.of(new TapPermanentsEffect(Subjects.target())), player1.getId());

        // The bigger creature is tapped, so the value should be based on the small untapped one
        assertThat(value).isEqualTo(untappedOnly);
    }

    // ===== evaluateCardForDiscard =====

    @Test
    @DisplayName("Discard: lands are highly valued when AI has few mana sources")
    void discardLandValuedHighWhenRamping() {
        // AI has only 2 lands on the battlefield — still ramping
        for (int i = 0; i < 2; i++) {
            Permanent land = new Permanent(new Forest());
            gd.playerBattlefields.get(player1.getId()).add(land);
        }

        List<Card> hand = List.of(new Forest(), new GrizzlyBears());
        double landValue = spellEvaluator.evaluateCardForDiscard(gd, hand.get(0), hand, player1.getId());
        double creatureValue = spellEvaluator.evaluateCardForDiscard(gd, hand.get(1), hand, player1.getId());

        // With only 2 mana sources, land should be very valuable to keep
        assertThat(landValue).isGreaterThan(creatureValue);
    }

    @Test
    @DisplayName("Discard: extra lands are low value when AI has many mana sources")
    void discardExtraLandLowValueWhenManaFlooded() {
        // AI has 8 lands — way past ramping
        for (int i = 0; i < 8; i++) {
            Permanent land = new Permanent(new Forest());
            gd.playerBattlefields.get(player1.getId()).add(land);
        }

        List<Card> hand = List.of(new Forest(), new GrizzlyBears());
        double landValue = spellEvaluator.evaluateCardForDiscard(gd, hand.get(0), hand, player1.getId());
        double creatureValue = spellEvaluator.evaluateCardForDiscard(gd, hand.get(1), hand, player1.getId());

        // With 8 mana sources, the 2/2 creature should be more valuable than another land
        assertThat(creatureValue).isGreaterThan(landValue);
    }

    @Test
    @DisplayName("Discard: removal valued higher when opponent has big threats")
    void discardRemovalValuedHigherWithThreats() {
        // AI has enough mana to cast either
        for (int i = 0; i < 5; i++) {
            Permanent land = new Permanent(new Forest());
            gd.playerBattlefields.get(player1.getId()).add(land);
        }

        // Opponent has a Serra Angel (big threat)
        Permanent angel = new Permanent(new SerraAngel());
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(angel);

        Card doomBlade = new DoomBlade();
        Card bears = new GrizzlyBears();
        List<Card> hand = List.of(doomBlade, bears);

        double removalValue = spellEvaluator.evaluateCardForDiscard(gd, doomBlade, hand, player1.getId());
        double creatureValue = spellEvaluator.evaluateCardForDiscard(gd, bears, hand, player1.getId());

        // With a big threat on opponent's board, removal should be valued higher than a 2/2
        assertThat(removalValue).isGreaterThan(creatureValue);
    }

    @Test
    @DisplayName("Discard: redundant copies are valued lower than the first copy")
    void discardRedundantCopiesLowerValue() {
        for (int i = 0; i < 5; i++) {
            Permanent land = new Permanent(new Forest());
            gd.playerBattlefields.get(player1.getId()).add(land);
        }

        Card bears1 = new GrizzlyBears();
        Card bears2 = new GrizzlyBears();
        Card shock = new Shock();

        // Hand with two copies of Grizzly Bears + a Shock
        List<Card> handWithDuplicates = List.of(bears1, bears2, shock);
        double duplicateBearValue = spellEvaluator.evaluateCardForDiscard(gd, bears1, handWithDuplicates, player1.getId());

        // Hand with a single copy of Grizzly Bears + a Shock
        List<Card> handWithSingle = List.of(bears1, shock);
        double singleBearValue = spellEvaluator.evaluateCardForDiscard(gd, bears1, handWithSingle, player1.getId());

        // The bear in a hand with duplicates should be worth less than as a single copy
        assertThat(duplicateBearValue).isLessThan(singleBearValue);
    }

    @Test
    @DisplayName("Discard: expensive uncastable spell discounted vs cheap castable spell")
    void discardExpensiveSpellDiscounted() {
        // AI has only 2 lands — can cast a 2-drop but not a 5-drop
        for (int i = 0; i < 2; i++) {
            Permanent land = new Permanent(new Forest());
            gd.playerBattlefields.get(player1.getId()).add(land);
        }

        Card bears = new GrizzlyBears();  // 2 mana
        Card airElemental = new AirElemental();  // 5 mana

        List<Card> hand = List.of(bears, airElemental);

        double bearsValue = spellEvaluator.evaluateCardForDiscard(gd, bears, hand, player1.getId());
        double airElementalValue = spellEvaluator.evaluateCardForDiscard(gd, airElemental, hand, player1.getId());

        // Air Elemental is better in a vacuum but the castability penalty
        // should shrink the gap when we only have 2 lands
        // (Air Elemental at 5 mana with 2 lands = 3 turns away = 0.8 multiplier)
        // The Air Elemental may still be valued higher due to its raw stats,
        // but the gap should be smaller than estimateSpellValue alone
        double rawBearsValue = spellEvaluator.estimateSpellValue(gd, bears, player1.getId());
        double rawAirElementalValue = spellEvaluator.estimateSpellValue(gd, airElemental, player1.getId());
        double rawRatio = rawAirElementalValue / rawBearsValue;
        double discardRatio = airElementalValue / bearsValue;

        assertThat(discardRatio).isLessThan(rawRatio);
    }

    @Test
    @DisplayName("Discard: far-off expensive card valued much lower with few lands than many lands")
    void discardExpensiveCardManaTrajectory() {
        // Scenario 1: only 2 lands — Shivan Dragon (6 mana) is 4 turns away
        for (int i = 0; i < 2; i++) {
            gd.playerBattlefields.get(player1.getId()).add(new Permanent(new Forest()));
        }
        Card dragon = new ShivanDragon();
        List<Card> hand = List.of(dragon, new GrizzlyBears());
        double valueFewLands = spellEvaluator.evaluateCardForDiscard(gd, dragon, hand, player1.getId());

        // Scenario 2: 5 lands — Shivan Dragon castable next turn
        gd.playerBattlefields.get(player1.getId()).clear();
        for (int i = 0; i < 5; i++) {
            gd.playerBattlefields.get(player1.getId()).add(new Permanent(new Forest()));
        }
        double valueManyLands = spellEvaluator.evaluateCardForDiscard(gd, dragon, hand, player1.getId());

        // With 5 lands the dragon is almost castable and should be worth much more
        assertThat(valueManyLands).isGreaterThan(valueFewLands * 2);
    }

    @Test
    @DisplayName("Discard: lands in hand improve castability of expensive spells")
    void discardLandsInHandImproveCastability() {
        // 3 lands on board, Air Elemental (5 mana) = 2 turns away
        for (int i = 0; i < 3; i++) {
            gd.playerBattlefields.get(player1.getId()).add(new Permanent(new Forest()));
        }
        Card airElemental = new AirElemental();

        // Hand without lands: must topdeck to reach 5 mana
        List<Card> handNoLands = List.of(airElemental, new GrizzlyBears());
        double valueNoLands = spellEvaluator.evaluateCardForDiscard(gd, airElemental, handNoLands, player1.getId());

        // Hand with a land: guaranteed land drop next turn brings us closer
        List<Card> handWithLand = List.of(airElemental, new GrizzlyBears(), new Forest());
        double valueWithLand = spellEvaluator.evaluateCardForDiscard(gd, airElemental, handWithLand, player1.getId());

        // Having lands in hand to bridge the gap should make the expensive spell more valuable
        assertThat(valueWithLand).isGreaterThan(valueNoLands);
    }

    @Test
    @DisplayName("Discard: castability multiplier smooth decay — 2 turns away better than 5 turns")
    void discardCastabilitySmootheDecay() {
        List<Permanent> twoLands = new ArrayList<>();
        List<Permanent> fourLands = new ArrayList<>();
        for (int i = 0; i < 2; i++) twoLands.add(new Permanent(new Forest()));
        for (int i = 0; i < 4; i++) fourLands.add(new Permanent(new Forest()));

        Card dragon = new ShivanDragon(); // 6 mana
        List<Card> hand = List.of(dragon);

        // 2 lands: 4 turns away; 4 lands: 2 turns away
        double mult2Lands = spellEvaluator.castabilityMultiplier(gd, dragon, twoLands, hand);
        double mult4Lands = spellEvaluator.castabilityMultiplier(gd, dragon, fourLands, hand);

        assertThat(mult4Lands).isGreaterThan(mult2Lands);
        // 4 turns away should be a meaningful penalty
        assertThat(mult2Lands).isLessThanOrEqualTo(0.5);
        // 2 turns away should be a moderate penalty
        assertThat(mult4Lands).isGreaterThanOrEqualTo(0.6);
    }

    // ===== Defensive pressure multiplier =====

    @Test
    @DisplayName("Life gain spell value boosted when opponent board damage >= AI life")
    void lifeGainBoostedUnderLethalPressure() {
        // Opponent has three 3/3 creatures (9 total damage) — lethal vs 5 life
        for (int i = 0; i < 3; i++) {
            Permanent wurm = new Permanent(new CrawWurm()); // 6/4
            wurm.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(wurm);
        }

        // AI at 5 life — opponent board damage (18) far exceeds AI life
        gd.playerLifeTotals.put(player1.getId(), 5);
        double underPressure = spellEvaluator.estimateSpellValue(gd, new HealingGrace(), player1.getId());

        // AI at 20 life — opponent board damage (18) is 90% of life, still significant
        gd.playerLifeTotals.put(player1.getId(), 20);
        double moderatePressure = spellEvaluator.estimateSpellValue(gd, new HealingGrace(), player1.getId());

        // Remove opponent creatures — no pressure
        gd.playerBattlefields.get(player2.getId()).clear();
        gd.playerLifeTotals.put(player1.getId(), 20);
        double noPressure = spellEvaluator.estimateSpellValue(gd, new HealingGrace(), player1.getId());

        // Under lethal pressure, life gain should be worth significantly more
        assertThat(underPressure).isGreaterThan(noPressure);
        assertThat(underPressure).isGreaterThan(moderatePressure);
    }

    @Test
    @DisplayName("Board wipe value boosted under defensive pressure")
    void boardWipeBoostedUnderPressure() {
        // Opponent has three 6/4 creatures (18 total damage)
        for (int i = 0; i < 3; i++) {
            Permanent wurm = new Permanent(new CrawWurm());
            wurm.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(wurm);
        }

        // AI at 5 life — opponent board damage far exceeds AI life
        gd.playerLifeTotals.put(player1.getId(), 5);
        double underPressure = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // AI at 100 life — opponent board damage is small fraction of life
        gd.playerLifeTotals.put(player1.getId(), 100);
        double noPressure = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // Board wipe should be worth more when under pressure (1.5x multiplier)
        assertThat(underPressure).isGreaterThan(noPressure);
    }

    @Test
    @DisplayName("A -X/-X to every creature is a board wipe for the game phase; a pump to every creature is not")
    void shrinkingEveryCreatureIsABoardWipeForTheGamePhase() {
        // No lands: the early game, where a board wipe is worth less.
        assertThat(spellEvaluator.gamePhaseMultiplier(gd, new CripplingFear(), player1.getId())).isEqualTo(0.7);
        assertThat(spellEvaluator.gamePhaseMultiplier(gd, new DefensiveManeuvers(), player1.getId())).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Damage to each player and each creature, one step of a sequence, is a board wipe for the game phase")
    void sweepInsideASequenceIsABoardWipeForTheGamePhase() {
        assertThat(spellEvaluator.gamePhaseMultiplier(gd, new InciteRebellion(), player1.getId())).isEqualTo(0.7);
    }

    @Test
    @DisplayName("Removal value boosted under defensive pressure")
    void removalBoostedUnderPressure() {
        // Opponent has a 6/4 Craw Wurm
        Permanent wurm = new Permanent(new CrawWurm());
        wurm.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wurm);

        // AI at 5 life — opponent board damage (6) exceeds AI life
        gd.playerLifeTotals.put(player1.getId(), 5);
        double underPressure = spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());

        // AI at 100 life — no pressure
        gd.playerLifeTotals.put(player1.getId(), 100);
        double noPressure = spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());

        assertThat(underPressure).isGreaterThan(noPressure);
    }

    @Test
    @DisplayName("Creature value boosted under defensive pressure (potential blocker)")
    void creatureValueBoostedUnderPressure() {
        // Opponent has a 6/4 Craw Wurm
        Permanent wurm = new Permanent(new CrawWurm());
        wurm.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wurm);

        // AI at 5 life — facing lethal
        gd.playerLifeTotals.put(player1.getId(), 5);
        double underPressure = spellEvaluator.estimateSpellValue(gd, new GrizzlyBears(), player1.getId());

        // AI at 100 life — safe
        gd.playerLifeTotals.put(player1.getId(), 100);
        double noPressure = spellEvaluator.estimateSpellValue(gd, new GrizzlyBears(), player1.getId());

        assertThat(underPressure).isGreaterThan(noPressure);
    }

    @Test
    @DisplayName("No defensive pressure multiplier when opponent has no creatures")
    void noPressureWithEmptyBoard() {
        // No opponent creatures
        gd.playerLifeTotals.put(player1.getId(), 5);
        double lowLife = spellEvaluator.estimateSpellValue(gd, new GrizzlyBears(), player1.getId());

        gd.playerLifeTotals.put(player1.getId(), 20);
        double normalLife = spellEvaluator.estimateSpellValue(gd, new GrizzlyBears(), player1.getId());

        // Without opponent creatures, life total should not affect spell evaluation
        // (no board damage means no defensive pressure)
        assertThat(lowLife).isEqualTo(normalLife);
    }

    @Test
    @DisplayName("No defensive pressure multiplier when board damage is low relative to life")
    void noPressureWhenSafe() {
        // Opponent has one 2/2 (2 damage)
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        // AI at 20 life — pressure ratio is 2/20 = 0.1, well below 0.5 threshold
        gd.playerLifeTotals.put(player1.getId(), 20);
        double multiplier = spellEvaluator.defensivePressureMultiplier(gd, new HealingGrace(), player1.getId());

        assertThat(multiplier).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Non-defensive spell (card draw) gets no pressure boost")
    void nonDefensiveSpellNoPressureBoost() {
        // Opponent has three 6/4 creatures — massive pressure
        for (int i = 0; i < 3; i++) {
            Permanent wurm = new Permanent(new CrawWurm());
            wurm.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(wurm);
        }

        // AI at 5 life — facing lethal
        gd.playerLifeTotals.put(player1.getId(), 5);
        double multiplier = spellEvaluator.defensivePressureMultiplier(gd, new Divination(), player1.getId());

        // Divination is pure card draw — not a defensive spell, no boost
        assertThat(multiplier).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Defender creatures excluded from opponent board damage calculation")
    void defenderExcludedFromBoardDamage() {
        // Opponent has only a Wall of Fire (0/5 defender) — cannot attack
        Permanent wall = new Permanent(new WallOfFire());
        wall.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wall);

        // AI at 1 life — but opponent has no attackers (wall has defender)
        gd.playerLifeTotals.put(player1.getId(), 1);
        double multiplier = spellEvaluator.defensivePressureMultiplier(gd, new HealingGrace(), player1.getId());

        // No board damage from defenders, so no pressure
        assertThat(multiplier).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Creature with ETB life gain gets life gain pressure multiplier")
    void creatureWithEtbLifeGainGetsPressureBoost() {
        // Opponent has a 6/4 Craw Wurm
        Permanent wurm = new Permanent(new CrawWurm());
        wurm.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wurm);

        // AI at 5 life — facing lethal
        gd.playerLifeTotals.put(player1.getId(), 5);

        // InspiringCleric is a creature with ETB "gain 4 life"
        // It should get the life gain multiplier (3.0x), not just the creature multiplier (1.3x)
        double clericMultiplier = spellEvaluator.defensivePressureMultiplier(gd, new InspiringCleric(), player1.getId());
        double bearsMultiplier = spellEvaluator.defensivePressureMultiplier(gd, new GrizzlyBears(), player1.getId());

        assertThat(clericMultiplier).isGreaterThan(bearsMultiplier);
    }

    @Test
    @DisplayName("Pressure multiplier scales linearly at intermediate pressure")
    void pressureMultiplierScalesLinearly() {
        // Opponent has a 6/4 Craw Wurm (6 damage)
        Permanent wurm = new Permanent(new CrawWurm());
        wurm.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wurm);

        // At 8 life: pressure = 6/8 = 0.75 (between 0.5 and 1.0)
        gd.playerLifeTotals.put(player1.getId(), 8);
        double intermediatePressure = spellEvaluator.defensivePressureMultiplier(gd, new HealingGrace(), player1.getId());

        // At 5 life: pressure = 6/5 = 1.2 (above 1.0, capped at max)
        gd.playerLifeTotals.put(player1.getId(), 5);
        double maxPressure = spellEvaluator.defensivePressureMultiplier(gd, new HealingGrace(), player1.getId());

        // Intermediate should be between 1.0 and max
        assertThat(intermediatePressure).isGreaterThan(1.0);
        assertThat(intermediatePressure).isLessThan(maxPressure);
    }

    @Test
    @DisplayName("Pressure multiplier returns 1.0 when AI life is zero or negative")
    void pressureMultiplierSafeWithZeroLife() {
        // Opponent has a creature
        Permanent wurm = new Permanent(new CrawWurm());
        wurm.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wurm);

        // AI at 0 life — edge case, should not blow up
        gd.playerLifeTotals.put(player1.getId(), 0);
        double multiplier = spellEvaluator.defensivePressureMultiplier(gd, new HealingGrace(), player1.getId());

        assertThat(multiplier).isEqualTo(1.0);
    }

    // ===== Synergy bonus: Sacrifice + Tokens =====

    @Test
    @DisplayName("Sacrifice spell valued higher when AI controls token creatures")
    void sacrificeSpellBoostedByTokens() {
        Card altarsReap = new AltarsReap();

        // AI has only a real creature — sacrifice is costly
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(bears);
        double withoutTokens = spellEvaluator.estimateSpellValue(gd, altarsReap, player1.getId());

        // Now add a token creature — sacrifice cost is cheaper
        Card tokenCard = new GrizzlyBears();
        tokenCard.setToken(true);
        Permanent token = new Permanent(tokenCard);
        token.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(token);
        double withTokens = spellEvaluator.estimateSpellValue(gd, altarsReap, player1.getId());

        assertThat(withTokens).isGreaterThan(withoutTokens);
    }

    @Test
    @DisplayName("Sacrifice synergy bonus is zero when no tokens are present")
    void sacrificeSynergyZeroWithoutTokens() {
        List<Permanent> aiBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> oppBattlefield = gd.playerBattlefields.get(player2.getId());

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        aiBattlefield.add(bears);

        double bonus = spellEvaluator.synergyBonus(gd, new AltarsReap(), player1.getId(),
                aiBattlefield, oppBattlefield);

        assertThat(bonus).isEqualTo(0.0);
    }

    // ===== Synergy bonus: Equipment + Evasion =====

    @Test
    @DisplayName("Equipment valued higher when AI controls evasive creature")
    void equipmentBoostedByEvasiveCreature() {
        Card darksteelAxe = new DarksteelAxe();

        // AI has a vanilla creature
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(bears);
        double withVanilla = spellEvaluator.estimateSpellValue(gd, darksteelAxe, player1.getId());

        // Replace with a flying creature
        gd.playerBattlefields.get(player1.getId()).clear();
        Permanent angel = new Permanent(new SerraAngel());
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(angel);
        double withFlyer = spellEvaluator.estimateSpellValue(gd, darksteelAxe, player1.getId());

        assertThat(withFlyer).isGreaterThan(withVanilla);
    }

    @Test
    @DisplayName("Equipment evasion bonus is zero when no creatures are evasive")
    void equipmentEvasionBonusZeroForVanillaCreatures() {
        List<Permanent> aiBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> oppBattlefield = gd.playerBattlefields.get(player2.getId());

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        aiBattlefield.add(bears);

        double bonus = spellEvaluator.synergyBonus(gd, new DarksteelAxe(), player1.getId(),
                aiBattlefield, oppBattlefield);

        assertThat(bonus).isEqualTo(0.0);
    }

    // ===== Synergy bonus: Death trigger + Sacrifice outlet =====

    @Test
    @DisplayName("Death trigger creature valued higher when AI controls sacrifice outlet")
    void deathTriggerBoostedBySacOutlet() {
        Card falkenrath = new FalkenrathNoble();

        double withoutOutlet = spellEvaluator.estimateSpellValue(gd, falkenrath, player1.getId());

        Permanent sacOutlet = new Permanent(new BloodthroneVampire());
        sacOutlet.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(sacOutlet);
        double withOutlet = spellEvaluator.estimateSpellValue(gd, falkenrath, player1.getId());

        assertThat(withOutlet).isGreaterThan(withoutOutlet);
    }

    @Test
    @DisplayName("Death trigger synergy bonus is zero when no sacrifice outlets exist")
    void deathTriggerBonusZeroWithoutSacOutlet() {
        List<Permanent> aiBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> oppBattlefield = gd.playerBattlefields.get(player2.getId());

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        aiBattlefield.add(bears);

        double bonus = spellEvaluator.synergyBonus(gd, new FalkenrathNoble(), player1.getId(),
                aiBattlefield, oppBattlefield);

        assertThat(bonus).isEqualTo(0.0);
    }

    // ===== Synergy bonus: Anthem + Wide board =====

    @Test
    @DisplayName("Anthem creature valued higher with wide board (3+ creatures)")
    void anthemBoostedByWideBoard() {
        Card marshal = new BenalishMarshal();

        Permanent bear1 = new Permanent(new GrizzlyBears());
        bear1.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(bear1);
        double narrowBoard = spellEvaluator.estimateSpellValue(gd, marshal, player1.getId());

        for (int i = 0; i < 3; i++) {
            Permanent bear = new Permanent(new GrizzlyBears());
            bear.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(bear);
        }
        double wideBoard = spellEvaluator.estimateSpellValue(gd, marshal, player1.getId());

        assertThat(wideBoard).isGreaterThan(narrowBoard);
    }

    @Test
    @DisplayName("Anthem synergy bonus is zero with fewer than 3 creatures")
    void anthemBonusZeroWithNarrowBoard() {
        List<Permanent> aiBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> oppBattlefield = gd.playerBattlefields.get(player2.getId());

        for (int i = 0; i < 2; i++) {
            Permanent bear = new Permanent(new GrizzlyBears());
            bear.setSummoningSick(false);
            aiBattlefield.add(bear);
        }

        double bonus = spellEvaluator.synergyBonus(gd, new BenalishMarshal(), player1.getId(),
                aiBattlefield, oppBattlefield);

        assertThat(bonus).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Anthem synergy bonus scales with board width — 5+ gets more than 3")
    void anthemBonusScalesWithBoardWidth() {
        List<Permanent> aiBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> oppBattlefield = gd.playerBattlefields.get(player2.getId());

        for (int i = 0; i < 3; i++) {
            Permanent bear = new Permanent(new GrizzlyBears());
            bear.setSummoningSick(false);
            aiBattlefield.add(bear);
        }
        double threeCreatures = spellEvaluator.synergyBonus(gd, new BenalishMarshal(), player1.getId(),
                aiBattlefield, oppBattlefield);

        for (int i = 0; i < 2; i++) {
            Permanent bear = new Permanent(new GrizzlyBears());
            bear.setSummoningSick(false);
            aiBattlefield.add(bear);
        }
        double fiveCreatures = spellEvaluator.synergyBonus(gd, new BenalishMarshal(), player1.getId(),
                aiBattlefield, oppBattlefield);

        assertThat(fiveCreatures).isGreaterThan(threeCreatures);
    }

    // ===== Synergy bonus: Token maker + Death triggers =====

    @Test
    @DisplayName("Token-making spell valued higher when AI controls death trigger creature")
    void tokenMakerBoostedByDeathTriggers() {
        Card midnightHaunting = new MidnightHaunting();

        double withoutTriggers = spellEvaluator.estimateSpellValue(gd, midnightHaunting, player1.getId());

        Permanent noble = new Permanent(new FalkenrathNoble());
        noble.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(noble);
        double withTriggers = spellEvaluator.estimateSpellValue(gd, midnightHaunting, player1.getId());

        assertThat(withTriggers).isGreaterThan(withoutTriggers);
    }

    @Test
    @DisplayName("Token-making spell valued higher when AI controls sacrifice outlet")
    void tokenMakerBoostedBySacOutlet() {
        Card midnightHaunting = new MidnightHaunting();

        double withoutOutlet = spellEvaluator.estimateSpellValue(gd, midnightHaunting, player1.getId());

        Permanent sacOutlet = new Permanent(new BloodthroneVampire());
        sacOutlet.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(sacOutlet);
        double withOutlet = spellEvaluator.estimateSpellValue(gd, midnightHaunting, player1.getId());

        assertThat(withOutlet).isGreaterThan(withoutOutlet);
    }

    @Test
    @DisplayName("Token maker synergy bonus is zero when no death triggers or sac outlets")
    void tokenMakerBonusZeroWithoutSynergy() {
        List<Permanent> aiBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> oppBattlefield = gd.playerBattlefields.get(player2.getId());

        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        aiBattlefield.add(bears);

        double bonus = spellEvaluator.synergyBonus(gd, new MidnightHaunting(), player1.getId(),
                aiBattlefield, oppBattlefield);

        assertThat(bonus).isEqualTo(0.0);
    }

    // ===== Synergy bonus: Non-synergy cards =====

    @Test
    @DisplayName("Vanilla creature gets zero synergy bonus")
    void vanillaCreatureNoSynergyBonus() {
        List<Permanent> aiBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> oppBattlefield = gd.playerBattlefields.get(player2.getId());

        double bonus = spellEvaluator.synergyBonus(gd, new GrizzlyBears(), player1.getId(),
                aiBattlefield, oppBattlefield);

        assertThat(bonus).isEqualTo(0.0);
    }

    // ===== Life gain danger-level scaling =====

    @Test
    @DisplayName("Life gain spell base value scales with AI danger level")
    void lifeGainBaseValueScalesWithDanger() {
        // Opponent has a 6/4 Craw Wurm (6 damage)
        Permanent wurm = new Permanent(new CrawWurm());
        wurm.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wurm);

        // At 5 life: danger = 6/5 = 1.2 → multiplier clamped to 1.2
        gd.playerLifeTotals.put(player1.getId(), 5);
        double dangerousValue = spellEvaluator.estimateSpellValue(gd, new HealingGrace(), player1.getId());

        // At 20 life: danger = 6/20 = 0.3 → multiplier clamped to 0.3
        gd.playerLifeTotals.put(player1.getId(), 20);
        double safeValue = spellEvaluator.estimateSpellValue(gd, new HealingGrace(), player1.getId());

        // Life gain should be worth much more when in danger
        assertThat(dangerousValue).isGreaterThan(safeValue * 2);
    }

    @Test
    @DisplayName("Life gain spell has minimal value when AI is safe with no opponent threats")
    void lifeGainMinimalWhenSafe() {
        // No opponent creatures — danger is 0, multiplier floors at 0.3
        gd.playerLifeTotals.put(player1.getId(), 20);
        double safeValue = spellEvaluator.estimateSpellValue(gd, new HealingGrace(), player1.getId());

        // Add a threatening opponent creature
        Permanent wurm = new Permanent(new CrawWurm());
        wurm.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(wurm);
        gd.playerLifeTotals.put(player1.getId(), 5);
        double dangerValue = spellEvaluator.estimateSpellValue(gd, new HealingGrace(), player1.getId());

        // Safe value should be much lower
        assertThat(safeValue).isLessThan(dangerValue);
    }

    // ===== Filtered mass bounce (Hibernation) =====

    @Test
    @DisplayName("Filtered mass bounce scores zero when no permanent matches the filter")
    void filteredMassBounceZeroWhenNothingMatches() {
        // Hibernation returns only GREEN permanents. Opponent has a white Serra Angel and
        // the AI a white Serra Angel — nothing green on either board.
        Permanent oppAngel = new Permanent(new SerraAngel());
        oppAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppAngel);

        double value = spellEvaluator.estimateSpellValue(gd, new Hibernation(), player1.getId());

        // Nothing matches the green filter, so the sweep is worth nothing.
        assertThat(value).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Filtered mass bounce has positive value when opponent has matching creatures")
    void filteredMassBouncePositiveWhenOpponentMatches() {
        // Opponent has a green Grizzly Bears (matches Hibernation), AI has none.
        Permanent oppBears = new Permanent(new GrizzlyBears());
        oppBears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppBears);

        double value = spellEvaluator.estimateSpellValue(gd, new Hibernation(), player1.getId());

        assertThat(value).isGreaterThan(0.0);
    }

    @Test
    @DisplayName("Filtered mass bounce ignores non-matching creatures on both boards")
    void filteredMassBounceIgnoresNonMatchingCreatures() {
        // Opponent has one green Grizzly Bears (matches) plus a white Serra Angel (does not).
        Permanent oppBears = new Permanent(new GrizzlyBears());
        oppBears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppBears);

        double withMatchingOnly = spellEvaluator.estimateSpellValue(gd, new Hibernation(), player1.getId());

        Permanent oppAngel = new Permanent(new SerraAngel());
        oppAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppAngel);

        double withNonMatchingToo = spellEvaluator.estimateSpellValue(gd, new Hibernation(), player1.getId());

        // The white Serra Angel doesn't get bounced, so it must not change the score.
        assertThat(withNonMatchingToo).isEqualTo(withMatchingOnly);
    }

    // ===== Board wipe survival urgency =====

    @Test
    @DisplayName("Board wipe gains survival urgency bonus when facing lethal on board")
    void boardWipeSurvivalUrgencyWhenFacingLethal() {
        // Opponent has two 6/4 Craw Wurms (12 total damage), AI has one 6/4 Craw Wurm
        for (int i = 0; i < 2; i++) {
            Permanent wurm = new Permanent(new CrawWurm());
            wurm.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(wurm);
        }
        Permanent aiWurm = new Permanent(new CrawWurm());
        aiWurm.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(aiWurm);

        // AI at 10 life with 12 damage on board — facing lethal
        gd.playerLifeTotals.put(player1.getId(), 10);
        double facingLethal = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // AI at 100 life — not facing lethal, same board state
        gd.playerLifeTotals.put(player1.getId(), 100);
        double safe = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // Facing lethal should add the survival urgency bonus (+30)
        assertThat(facingLethal).isGreaterThan(safe + 20.0);
    }

    @Test
    @DisplayName("A damage board wipe gets survival urgency when facing lethal")
    void massDamageSurvivalUrgencyWhenFacingLethal() {
        // Opponent has three 2/2 bears (6 total damage)
        for (int i = 0; i < 3; i++) {
            Permanent bears = new Permanent(new GrizzlyBears());
            bears.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(bears);
        }
        // AI has one 2/2 bear
        Permanent aiBears = new Permanent(new GrizzlyBears());
        aiBears.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(aiBears);

        // AI at 5 life with 6 damage on board — facing lethal
        gd.playerLifeTotals.put(player1.getId(), 5);
        double facingLethal = spellEvaluator.estimateSpellValue(gd, new Pyroclasm(), player1.getId());

        // AI at 100 life — not facing lethal
        gd.playerLifeTotals.put(player1.getId(), 100);
        double safe = spellEvaluator.estimateSpellValue(gd, new Pyroclasm(), player1.getId());

        // Facing lethal should get the survival urgency bonus
        assertThat(facingLethal).isGreaterThan(safe + 20.0);
    }

    @Test
    @DisplayName("No survival urgency when opponent board damage is below AI life")
    void noSurvivalUrgencyWhenNotFacingLethal() {
        // Opponent has one 2/2 bear (2 damage)
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        // AI at 20 life — not facing lethal (2 damage < 20 life)
        gd.playerLifeTotals.put(player1.getId(), 20);
        double value = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // Value should just be the creature delta, no +30 bonus
        // One opponent 2/2: creatureScore ≈ 2*3 + 2*1.5 = 9
        assertThat(value).isLessThan(20.0);
    }

    // ===== Board wipe rebuild potential =====

    @Test
    @DisplayName("Board wipe value increases when AI has creatures in hand to replay")
    void boardWipeRebuildPotentialFromHand() {
        // Opponent has two 2/2 bears, AI has two 2/2 bears — even board
        for (int i = 0; i < 2; i++) {
            Permanent oppBears = new Permanent(new GrizzlyBears());
            oppBears.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(oppBears);
        }
        for (int i = 0; i < 2; i++) {
            Permanent aiBears = new Permanent(new GrizzlyBears());
            aiBears.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(aiBears);
        }

        gd.playerLifeTotals.put(player1.getId(), 100); // high life to avoid survival urgency

        // Empty hand — no rebuild potential
        gd.playerHands.put(player1.getId(), new ArrayList<>());
        double emptyHand = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // Hand full of creatures — rebuild potential
        List<Card> creatureHand = new ArrayList<>();
        creatureHand.add(new SerraAngel()); // 4/4
        creatureHand.add(new CrawWurm());   // 6/4
        gd.playerHands.put(player1.getId(), creatureHand);
        double fullHand = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // Having creatures in hand should make the board wipe more attractive
        assertThat(fullHand).isGreaterThan(emptyHand);
    }

    @Test
    @DisplayName("MassDamage rebuild potential increases value when AI has creatures in hand")
    void massDamageRebuildPotentialFromHand() {
        // Opponent has two 2/2, AI has two 2/2 — Pyroclasm kills all
        for (int i = 0; i < 2; i++) {
            Permanent oppBears = new Permanent(new GrizzlyBears());
            oppBears.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(oppBears);
        }
        for (int i = 0; i < 2; i++) {
            Permanent aiBears = new Permanent(new GrizzlyBears());
            aiBears.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(aiBears);
        }

        gd.playerLifeTotals.put(player1.getId(), 100);

        gd.playerHands.put(player1.getId(), new ArrayList<>());
        double emptyHand = spellEvaluator.estimateSpellValue(gd, new Pyroclasm(), player1.getId());

        List<Card> creatureHand = new ArrayList<>();
        creatureHand.add(new CrawWurm());
        creatureHand.add(new CrawWurm());
        gd.playerHands.put(player1.getId(), creatureHand);
        double fullHand = spellEvaluator.estimateSpellValue(gd, new Pyroclasm(), player1.getId());

        assertThat(fullHand).isGreaterThan(emptyHand);
    }

    @Test
    @DisplayName("No rebuild potential bonus when AI loses no creatures to wipe")
    void noRebuildBonusWhenAiLosesNothing() {
        // Only opponent has creatures — AI loses nothing
        for (int i = 0; i < 2; i++) {
            Permanent oppBears = new Permanent(new GrizzlyBears());
            oppBears.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(oppBears);
        }

        gd.playerLifeTotals.put(player1.getId(), 100);

        gd.playerHands.put(player1.getId(), new ArrayList<>());
        double emptyHand = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        List<Card> creatureHand = new ArrayList<>();
        creatureHand.add(new CrawWurm());
        gd.playerHands.put(player1.getId(), creatureHand);
        double fullHand = spellEvaluator.estimateSpellValue(gd, new WrathOfGod(), player1.getId());

        // No AI losses means no rebuild discount — value should be the same
        assertThat(fullHand).isEqualTo(emptyHand);
    }

    // ===== Targeted removal: legality and forced self-kill =====

    @Test
    @DisplayName("ETB removal creature valued higher when opponent has a legal target")
    void etbRemovalValuedHigherWithLegalOpponentTarget() {
        double emptyBoard = spellEvaluator.estimateSpellValue(gd, new Nekrataal(), player1.getId());

        Permanent oppAngel = new Permanent(new SerraAngel());
        oppAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppAngel);
        double withTarget = spellEvaluator.estimateSpellValue(gd, new Nekrataal(), player1.getId());

        assertThat(withTarget).isGreaterThan(emptyBoard);
        assertThat(emptyBoard).isGreaterThan(0); // still a 2/1 first strike body
    }

    @Test
    @DisplayName("ETB removal creature not cast when it would be forced to kill the AI's own creature")
    void etbRemovalNegativeWhenForcedOntoOwnBoard() {
        // Opponent's only creature is black — not a legal Nekrataal target, so the
        // mandatory ETB kill would be forced onto the AI's own Serra Angel.
        Permanent oppNoble = new Permanent(new FalkenrathNoble());
        oppNoble.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppNoble);

        Permanent ownAngel = new Permanent(new SerraAngel());
        ownAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(ownAngel);

        double value = spellEvaluator.estimateSpellValue(gd, new Nekrataal(), player1.getId());

        assertThat(value).isLessThanOrEqualTo(0.0);
    }

    @Test
    @DisplayName("ETB removal creature not cast when the opponent's board is empty and the AI's only creature is better")
    void etbRemovalNegativeWithEmptyOpponentBoard() {
        // Opponent has nothing at all — Nekrataal's mandatory ETB kill could only hit
        // the AI's own Serra Angel, which is worth far more than the 2/1 body gained.
        Permanent ownAngel = new Permanent(new SerraAngel());
        ownAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(ownAngel);

        double value = spellEvaluator.estimateSpellValue(gd, new Nekrataal(), player1.getId());

        assertThat(value).isLessThanOrEqualTo(0.0);
    }

    @Test
    @DisplayName("Removal ignores opponent creatures the spell cannot legally target")
    void removalIgnoresIllegalOpponentTargets() {
        // Doom Blade can't target the black Falkenrath Noble; with the AI's own white
        // creature as the only legal target, casting it would be a pure self-kill.
        Permanent oppNoble = new Permanent(new FalkenrathNoble());
        oppNoble.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(oppNoble);

        Permanent ownAngel = new Permanent(new SerraAngel());
        ownAngel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(ownAngel);

        double value = spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());

        assertThat(value).isLessThanOrEqualTo(0.0);
    }

    // ===== Activated ability valuation (effects less costs) =====

    @Test
    @DisplayName("Activation that costs nothing but mana is worth making when it can kill")
    void activationWorthMakingWhenItKills() {
        Permanent rod = new Permanent(new RodOfRuin());
        rod.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(rod);

        Permanent elves = new Permanent(new LlanowarElves()); // 1/1 — 1 damage kills it
        elves.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(elves);

        double value = spellEvaluator.evaluateActivatedAbility(
                gd, rod.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst(), rod, player1.getId());

        assertThat(value).isGreaterThan(0.0);
    }

    @Test
    @DisplayName("Sacrificing a creature for 1 damage is not worth it against a creature it cannot kill")
    void sacrificeNotWorthItAgainstBiggerCreature() {
        Permanent fanatic = new Permanent(new MoggFanatic());
        fanatic.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(fanatic);

        Permanent elemental = new Permanent(new AirElemental()); // 4/4 — survives 1 damage
        elemental.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(elemental);

        double withSacrifice = spellEvaluator.evaluateActivatedAbility(
                gd, fanatic.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst(), fanatic, player1.getId());
        double effectsAlone = spellEvaluator.evaluateAbilityEffects(
                gd, fanatic.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst().getEffects(), player1.getId());

        // The sacrifice cost is what turns a mildly positive ping into a bad deal.
        assertThat(withSacrifice).isLessThan(effectsAlone);
        assertThat(withSacrifice).isLessThanOrEqualTo(0.0);
    }

    @Test
    @DisplayName("Bloodthrone Vampire is not worth activating when it is the only creature to sacrifice")
    void selfPumpNotWorthItWhenOnlyFodderIsTheSource() {
        Permanent vampire = new Permanent(new BloodthroneVampire());
        vampire.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(vampire);
        ActivatedAbility ability = vampire.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst();

        assertThat(spellEvaluator.sacrificeCostConsumesOnlyBeneficiary(gd, ability, vampire, player1.getId()))
                .isTrue();
        assertThat(spellEvaluator.evaluateActivatedAbility(gd, ability, vampire, player1.getId()))
                .isLessThanOrEqualTo(0.0);
    }

    @Test
    @DisplayName("Bloodthrone Vampire's sacrifice cost is valued by other fodder, not by the Vampire itself")
    void selfPumpSacrificeCostIgnoresTheSourceWhenOtherFodderExists() {
        Permanent vampire = new Permanent(new BloodthroneVampire());
        vampire.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(vampire);
        ActivatedAbility ability = vampire.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst();

        // Worth more than the Vampire, but the AI sacrifices it rather than the outlet itself
        Permanent angel = new Permanent(new SerraAngel());
        gd.playerBattlefields.get(player1.getId()).add(angel);

        assertThat(spellEvaluator.sacrificeCostConsumesOnlyBeneficiary(gd, ability, vampire, player1.getId()))
                .isFalse();
        assertThat(spellEvaluator.evaluateAbilityCosts(gd, ability, vampire, player1.getId()))
                .isEqualTo(boardEvaluator.sacrificeCost(gd, angel, player1.getId(), player2.getId()));
    }

    @Test
    @DisplayName("Kethis values both the exiled cards and the remaining graveyard play permissions")
    void kethisGraveyardAbilityValuationAccountsForCostAndPermission() {
        CardSupertypePredicate legendary = new CardSupertypePredicate(CardSupertype.LEGENDARY);
        ActivatedAbility ability = new ActivatedAbility(
                false,
                null,
                List.of(
                        new ExileCardsFromGraveyardCost(2, null, legendary),
                        new AllowPlayMatchingCardsFromGraveyardThisTurnEffect(legendary)),
                "Kethis ability");
        Permanent source = new Permanent(new Card());
        gd.playerGraveyards.get(player1.getId()).addAll(List.of(
                legendaryCard("{0}"), legendaryCard("{0}")));

        double effectValue = spellEvaluator.evaluateAbilityEffects(
                gd, ability.getEffects(), player1.getId());
        double costValue = spellEvaluator.evaluateAbilityCosts(
                gd, ability, source, player1.getId());
        double withoutRemainingLegend = spellEvaluator.evaluateActivatedAbility(
                gd, ability, source, player1.getId());

        gd.playerGraveyards.get(player1.getId()).add(legendaryCard("{1}"));
        double withRemainingLegend = spellEvaluator.evaluateActivatedAbility(
                gd, ability, source, player1.getId());

        assertThat(effectValue).isGreaterThan(0.0);
        assertThat(costValue).isGreaterThan(0.0);
        assertThat(withoutRemainingLegend).isLessThanOrEqualTo(0.0);
        assertThat(withRemainingLegend).isGreaterThan(0.0);
    }

    private Card legendaryCard(String manaCost) {
        Card card = new Card();
        card.setManaCost(manaCost);
        card.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        return card;
    }

    @Test
    @DisplayName("A return, put-on-top or land-drop ransom is never priced as free, and an unreachable total power is never paid")
    void otherRansomsAreNotFree() {
        harness.addToBattlefield(player2, new DarksteelAxe());
        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThat(spellEvaluator.ransomCost(gd, com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost
                .youControl(new com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate(),
                        "artifact you control"), player2.getId())).isPositive();
        assertThat(spellEvaluator.ransomCost(gd,
                new com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost(), player2.getId()))
                .isPositive();
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.LandDropCost(),
                player2.getId())).isPositive();
        assertThat(spellEvaluator.ransomCost(gd,
                new com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost(12),
                player2.getId())).isInfinite();
        assertThat(spellEvaluator.ransomCost(gd,
                new com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost(2),
                player2.getId())).isPositive().isFinite();
    }

    @Test
    @DisplayName("Energy, milling, graveyard and counter ransoms are never priced as free")
    void forcedCostRansomsAreNotFree() {
        java.util.UUID payer = player2.getId();
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.PayEnergyCost(2),
                payer)).isPositive();
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.MillControllerCost(2),
                payer)).isPositive();
        assertThat(spellEvaluator.ransomCost(gd,
                new com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost(2),
                payer)).isPositive();
        assertThat(spellEvaluator.ransomCost(gd,
                new com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost(1,
                        com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE), payer)).isPositive();
    }

    @Test
    @DisplayName("An echo cost is priced as the cost it names: a discard as a discard, mana as nothing here")
    void echoCostIsPricedAsTheCostItNames() {
        java.util.UUID payer = player2.getId();
        com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost discard =
                new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null);
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.PayEchoCost(discard),
                payer)).isEqualTo(spellEvaluator.ransomCost(gd, discard, payer)).isPositive();
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.PayEchoCost("{2}"),
                payer)).isZero();
    }

    @Test
    @DisplayName("Cumulative upkeep ransoms that give an opponent something are not free; drawing a card costs nothing")
    void cumulativeUpkeepRansomsArePriced() {
        java.util.UUID payer = player2.getId();
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.OpponentGainsLifeCost(2),
                payer)).isPositive();
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.FlipCoinsCost(2),
                payer)).isPositive();
        assertThat(spellEvaluator.ransomCost(gd,
                new com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost(
                        com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE, 1), payer)).isPositive();
        assertThat(spellEvaluator.ransomCost(gd, new com.github.laxika.magicalvibes.model.effect.DrawCardsCost(1),
                payer)).isZero();
    }

    @Test
    @DisplayName("A mass pump spell is scored the same whatever creatures it would boost")
    void massPumpScoreIgnoresTheBoard() {
        double empty = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.i.InspiredCharge(), player1.getId());
        for (int i = 0; i < 3; i++) {
            Permanent bears = new Permanent(new GrizzlyBears());
            bears.setSummoningSick(false);
            gd.playerBattlefields.get(player1.getId()).add(bears);
        }
        double withCreatures = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.i.InspiredCharge(), player1.getId());

        assertThat(withCreatures).isEqualTo(empty);
    }

    @Test
    @DisplayName("A mass debuff spell is scored the same whatever creatures it would shrink")
    void massDebuffScoreIgnoresTheBoard() {
        double empty = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.i.Infest(), player1.getId());
        for (int i = 0; i < 3; i++) {
            Permanent bears = new Permanent(new GrizzlyBears());
            bears.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(bears);
        }
        double withCreatures = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.i.Infest(), player1.getId());

        assertThat(withCreatures).isEqualTo(empty);
    }

    @Test
    @DisplayName("Damage to each creature target opponent controls (Simoon) is scored by the opposing creatures it kills")
    void damageToEachCreatureOfTargetOpponentIsScored() {
        double empty = spellEvaluator.estimateSpellValue(gd, new com.github.laxika.magicalvibes.cards.s.Simoon(),
                player1.getId());
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new LlanowarElves()));
        double withCreature = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.s.Simoon(), player1.getId());

        assertThat(withCreature).isGreaterThan(empty);
    }

    @Test
    @DisplayName("Damage to each creature target opponent controls (Simoon) costs nothing for the AI's own creatures")
    void damageToEachCreatureOfTargetOpponentSparesOwnBoard() {
        double empty = spellEvaluator.estimateSpellValue(gd, new com.github.laxika.magicalvibes.cards.s.Simoon(),
                player1.getId());
        gd.playerBattlefields.get(player1.getId()).add(new Permanent(new LlanowarElves()));
        double withOwnCreature = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.s.Simoon(), player1.getId());

        assertThat(withOwnCreature).isEqualTo(empty);
    }

    @Test
    @DisplayName("Damage to each of up to three target creatures (Wrap in Flames) is worth more with more creatures to kill")
    void damageToEachTargetIsScoredPerTarget() {
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new LlanowarElves()));
        double oneKill = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.w.WrapInFlames(), player1.getId());
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new LlanowarElves()));
        double twoKills = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.w.WrapInFlames(), player1.getId());

        assertThat(oneKill).isGreaterThan(0);
        assertThat(twoKills).isGreaterThan(oneKill);
    }

    @Test
    @DisplayName("Avatar's Wrath is scored as a sweep of every opposing creature, not one exiled target")
    void avatarsWrathIsScoredAsASweep() {
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new GrizzlyBears()));
        double oneOpposing = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.a.AvatarsWrath(), player1.getId());
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new GrizzlyBears()));
        double twoOpposing = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.a.AvatarsWrath(), player1.getId());

        assertThat(twoOpposing).isGreaterThan(oneOpposing);
    }

    @Test
    @DisplayName("Avatar's Wrath spares the AI's own creature as its target")
    void avatarsWrathSparesTheAisCreature() {
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new GrizzlyBears()));
        double withoutOwn = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.a.AvatarsWrath(), player1.getId());
        gd.playerBattlefields.get(player1.getId()).add(new Permanent(new SerraAngel()));
        double withOwn = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.a.AvatarsWrath(), player1.getId());

        assertThat(withOwn).isEqualTo(withoutOwn);
    }

    @Test
    @DisplayName("Destroying all creatures target player controls costs nothing for the AI's own creatures")
    void destroyAllTargetPlayerControlsSparesOwnBoard() {
        com.github.laxika.magicalvibes.model.effect.CardEffect wipe =
                com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect.allTargetPlayerControls(
                        new PermanentIsCreaturePredicate());
        double empty = spellEvaluator.evaluateAbilityEffects(gd, List.of(wipe), player1.getId());
        Permanent angel = new Permanent(new SerraAngel());
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(angel);
        double withOwnCreature = spellEvaluator.evaluateAbilityEffects(gd, List.of(wipe), player1.getId());

        assertThat(withOwnCreature).isEqualTo(empty);
    }

    @Test
    @DisplayName("\"Each opponent draws a card\" costs the AI one card for each opponent in the game")
    void eachOpponentDrawsCostsOneCardPerOpponent() {
        List<com.github.laxika.magicalvibes.model.effect.CardEffect> draw =
                List.of(new DrawCardEffect(1, Subjects.eachOpponent()));
        double twoPlayers = spellEvaluator.evaluateAbilityEffects(gd, draw, player1.getId());
        java.util.UUID player3Id = java.util.UUID.randomUUID();
        gd.playerIds.add(player3Id);
        gd.orderedPlayerIds.add(player3Id);
        gd.playerBattlefields.put(player3Id, new ArrayList<>());
        double threePlayers = spellEvaluator.evaluateAbilityEffects(gd, draw, player1.getId());

        assertThat(twoPlayers).isNegative();
        assertThat(threePlayers).isEqualTo(twoPlayers * 2);
    }

    @Test
    @DisplayName("Destroying all creatures is scored by the opponent's creatures it destroys")
    void destroyAllCreaturesScoresTheOpponentsCreatures() {
        com.github.laxika.magicalvibes.model.effect.CardEffect wipe =
                new com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect(Subjects.allCreatures());
        double empty = spellEvaluator.evaluateAbilityEffects(gd, List.of(wipe), player1.getId());
        Permanent angel = new Permanent(new SerraAngel());
        angel.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(angel);
        double withCreature = spellEvaluator.evaluateAbilityEffects(gd, List.of(wipe), player1.getId());

        assertThat(withCreature).isGreaterThan(empty);
    }

    @Test
    @DisplayName("\"Each player draws a card\" in a three-player game costs the AI the extra opponent's card")
    void eachPlayerDrawsInMultiplayerFavoursTheOpponents() {
        List<com.github.laxika.magicalvibes.model.effect.CardEffect> draw =
                List.of(new DrawCardEffect(1, Subjects.eachPlayer()));
        java.util.UUID player3Id = java.util.UUID.randomUUID();
        gd.playerIds.add(player3Id);
        gd.orderedPlayerIds.add(player3Id);
        gd.playerBattlefields.put(player3Id, new ArrayList<>());
        double threePlayers = spellEvaluator.evaluateAbilityEffects(gd, draw, player1.getId());
        double eachOpponentDraws = spellEvaluator.evaluateAbilityEffects(gd,
                List.of(new DrawCardEffect(1, Subjects.eachOpponent())), player1.getId());
        double aiDraws = spellEvaluator.evaluateAbilityEffects(gd, List.of(new DrawCardEffect()), player1.getId());

        assertThat(threePlayers).isNegative();
        assertThat(threePlayers).isEqualTo(aiDraws + eachOpponentDraws);
    }

    @Test
    @DisplayName("Damage to each creature without flying (Tremor) doesn't count the opponent's flyer it can't hit")
    void filteredDamageSweepIgnoresOpposingCreaturesOutsideTheFilter() {
        double empty = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.t.Tremor(), player1.getId());
        gd.playerBattlefields.get(player2.getId()).add(
                new Permanent(new com.github.laxika.magicalvibes.cards.b.BirdsOfParadise()));
        double withOpposingFlyer = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.t.Tremor(), player1.getId());

        assertThat(withOpposingFlyer).isEqualTo(empty);
    }

    @Test
    @DisplayName("Damage to each creature without flying (Tremor) costs nothing for the AI's own flyer")
    void filteredDamageSweepSparesOwnCreaturesOutsideTheFilter() {
        double empty = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.t.Tremor(), player1.getId());
        gd.playerBattlefields.get(player1.getId()).add(
                new Permanent(new com.github.laxika.magicalvibes.cards.b.BirdsOfParadise()));
        double withOwnFlyer = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.t.Tremor(), player1.getId());

        assertThat(withOwnFlyer).isEqualTo(empty);
    }

    @Test
    @DisplayName("Damage to each creature without flying (Tremor) still scores the opponent's ground creature it kills")
    void filteredDamageSweepScoresOpposingCreaturesInsideTheFilter() {
        double empty = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.t.Tremor(), player1.getId());
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(new LlanowarElves()));
        double withGroundCreature = spellEvaluator.estimateSpellValue(gd,
                new com.github.laxika.magicalvibes.cards.t.Tremor(), player1.getId());

        assertThat(withGroundCreature).isGreaterThan(empty);
    }

    @Nested
    @DisplayName("Life gain for a target player")
    class TargetPlayerLifeGain {

        @Test
        @DisplayName("Any number of target players gaining life scores as the AI's own gain")
        void anyNumberOfTargetPlayersGainScoresOwnGain() {
            assertThat(spellEvaluator.estimateSpellValue(gd, new HuntersFeast(), player1.getId())).isGreaterThan(0);
        }

        @Test
        @DisplayName("A gain for target opponent is not scored as the AI's own gain")
        void targetOpponentGainIsNotScored() {
            double anyPlayer = spellEvaluator.estimateSpellValue(gd, targetPlayerGains(PlayerRelation.ANY),
                    player1.getId());
            double opponentOnly = spellEvaluator.estimateSpellValue(gd, targetPlayerGains(PlayerRelation.OPPONENT),
                    player1.getId());

            assertThat(anyPlayer).isGreaterThan(opponentOnly);
        }

        private Card targetPlayerGains(PlayerRelation relation) {
            Card card = new Card();
            card.setName("Test Gift of Life");
            card.setType(CardType.SORCERY);
            card.target(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(relation), "player"))
                    .addSpellEffect(new GainLifeEffect(5, Subjects.targetPlayer()));
            return card;
        }
    }

    @Test
    @DisplayName("A dynamic Aura is valued at the boost it gives now")
    void dynamicAuraValuedAtItsCurrentBoost() {
        Permanent bears = new Permanent(new GrizzlyBears());
        bears.setSummoningSick(false);
        gd.playerBattlefields.get(player1.getId()).add(bears);
        gd.playerBattlefields.get(player1.getId()).add(new Permanent(new Forest()));
        double oneLand = spellEvaluator.estimateSpellValue(gd, new CrystallineArmor(), player1.getId());

        for (int i = 0; i < 3; i++) {
            gd.playerBattlefields.get(player1.getId()).add(new Permanent(new Forest()));
        }
        double fourLands = spellEvaluator.estimateSpellValue(gd, new CrystallineArmor(), player1.getId());

        assertThat(fourLands).isGreaterThan(oneLand);
    }

    @Nested
    @DisplayName("Estimated X")
    class EstimatedX {

        private SpellEvaluator rulesAwareEvaluator() {
            return new SpellEvaluator(harness.getGameQueryService(), boardEvaluator,
                    harness.getGameActionAvailabilityService().manaSpendRules(), harness.getValidTargetService());
        }

        @Test
        @DisplayName("Floating mana spendable only on spells counts toward an X spell's X")
        void countsRestrictedManaTheXSpellMaySpend() {
            ManaPool pool = gd.playerManaPools.get(player1.getId());
            pool.add(ManaColor.RED);
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 3);

            assertThat(rulesAwareEvaluator().estimateDamageAmount(gd, new Blaze(), new XValue(), player1.getId()))
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("Floating mana spendable only on creature spells doesn't count toward a sorcery's X")
        void ignoresRestrictedManaTheXSpellMayNotSpend() {
            ManaPool pool = gd.playerManaPools.get(player1.getId());
            pool.add(ManaColor.RED);
            new ManaRestriction.CreatureSpells().applyTo(pool, ManaColor.RED, 3);

            assertThat(rulesAwareEvaluator().estimateDamageAmount(gd, new Blaze(), new XValue(), player1.getId()))
                    .isZero();
        }
    }

    @Nested
    @DisplayName("Estimated targets are the ones the engine lets the AI choose")
    class Targetability {

        private Permanent opponentCreature(Card card) {
            Permanent permanent = new Permanent(card);
            permanent.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(permanent);
            return permanent;
        }

        private Card unchoosable(Card card) {
            card.addStaticEffect(new CantBeChosenEffect());
            return card;
        }

        @Test
        @DisplayName("A removal spell is worth nothing against a creature that can't be chosen")
        void spellIgnoresCreatureThatCantBeChosen() {
            opponentCreature(unchoosable(new SerraAngel()));

            assertThat(spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId()))
                    .isLessThanOrEqualTo(0.0);
        }

        @Test
        @DisplayName("An enters trigger's removal is worth nothing against a creature that can't be chosen")
        void entersTriggerIgnoresCreatureThatCantBeChosen() {
            double emptyBoard = spellEvaluator.estimateSpellValue(gd, new Nekrataal(), player1.getId());
            opponentCreature(unchoosable(new SerraAngel()));

            assertThat(spellEvaluator.estimateSpellValue(gd, new Nekrataal(), player1.getId()))
                    .isEqualTo(emptyBoard);
        }

        private double value(Card card) {
            return spellEvaluator.estimateSpellValue(gd, card, player1.getId());
        }

        @Test
        @DisplayName("Taking control of or enchanting a creature that can't be chosen is worth nothing")
        void stealAndDetrimentalAuraIgnoreCreatureThatCantBeChosen() {
            opponentCreature(unchoosable(new SerraAngel()));

            assertThat(value(new ActOfTreason())).isZero();
            assertThat(value(new Pacifism())).isZero();
        }

        @Test
        @DisplayName("Damage to any target is worth its face damage when the creature it would kill can't be chosen")
        void damageIgnoresCreatureThatCantBeChosen() {
            double emptyBoard = value(new Shock());
            opponentCreature(unchoosable(new LlanowarElves()));

            assertThat(value(new Shock())).isEqualTo(emptyBoard);
        }

        @Test
        @DisplayName("Stopping a blocker that can't be chosen is worth nothing")
        void cantBlockIgnoresCreatureThatCantBeChosen() {
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).setSummoningSick(false);
            opponentCreature(unchoosable(new HillGiant()));

            assertThat(value(new PanicAttack())).isZero();
        }

        @Test
        @DisplayName("A beneficial Aura is worth nothing when the AI's only creature can't be chosen")
        void beneficialAuraNeedsCreatureItCanEnchant() {
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player1, unchoosable(new GrizzlyBears()));

            assertThat(value(new CrystallineArmor())).isZero();
        }

        @Test
        @DisplayName("An Aura that makes a land produce more is worth something only with a land of the AI's to enchant")
        void landAuraNeedsOwnLand() {
            opponentCreature(new SerraAngel());
            harness.addToBattlefield(player2, new Forest());

            assertThat(value(new WildGrowth())).isZero();

            harness.addToBattlefield(player1, new Forest());

            assertThat(value(new WildGrowth())).isPositive();
        }

        @Test
        @DisplayName("Damage to and discard by an opponent who can't be targeted are worth nothing")
        void untargetableOpponentIsNoTarget() {
            harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
            assertThat(value(new Shock())).isPositive();
            assertThat(value(new MindRot())).isPositive();

            harness.addToBattlefield(player2, new IvoryMask());

            assertThat(value(new Shock())).isZero();
            assertThat(value(new MindRot())).isZero();
        }

        @Test
        @DisplayName("Taking control of a creature whose mana value has to be X counts only the X the AI can pay for")
        void stealByManaValueNeedsTheMana() {
            opponentCreature(new HillGiant());
            for (int i = 0; i < 5; i++) {
                harness.addToBattlefield(player1, new Island());
            }
            double xOfThree = value(new EntrancingMelody());
            harness.addToBattlefield(player1, new Island());

            assertThat(xOfThree).isZero();
            assertThat(value(new EntrancingMelody())).isPositive();
        }

        @Test
        @DisplayName("An activated ability's removal is worth nothing against a creature that can't be chosen")
        void activatedAbilityIgnoresCreatureThatCantBeChosen() {
            Permanent angel = opponentCreature(unchoosable(new SerraAngel()));
            angel.tap();
            ActivatedAbility destroy = new RoyalAssassin().getActivatedAbilities().getFirst();

            assertThat(spellEvaluator.evaluateAbilityEffects(gd, destroy.getEffects(), player1.getId()))
                    .isLessThanOrEqualTo(0.0);
        }

        @Test
        @DisplayName("A removal spell counts an opposing hexproof creature while Glaring Spotlight lifts hexproof")
        void spellCountsHexproofCreatureUnderGlaringSpotlight() {
            opponentCreature(new TrollAscetic());
            double hexproof = spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());

            gd.playerBattlefields.get(player1.getId()).add(new Permanent(new GlaringSpotlight()));

            assertThat(hexproof).isLessThanOrEqualTo(0.0);
            assertThat(spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId()))
                    .isGreaterThan(0.0);
        }
    }

    @Nested
    @DisplayName("Removal against a warded creature")
    class WardedRemovalTargets {

        private Card serraAngel(UnlessPaysEffect ward) {
            Card card = new SerraAngel();
            if (ward != null) {
                card.addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), ward);
            }
            Permanent permanent = new Permanent(card);
            permanent.setSummoningSick(false);
            gd.playerBattlefields.get(player2.getId()).add(permanent);
            return card;
        }

        private double doomBladeWithSwamps(int swamps) {
            for (int i = 0; i < swamps; i++) {
                harness.addToBattlefield(player1, new Swamp());
            }
            return spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());
        }

        @Test
        @DisplayName("A removal spell is worth nothing when the AI can't pay the ward mana on top of it")
        void unpayableManaWardScoresNothing() {
            serraAngel(UnlessPaysEffect.counterUnlessPays(2));

            assertThat(doomBladeWithSwamps(3)).isLessThanOrEqualTo(0.0);
        }

        @Test
        @DisplayName("A payable mana ward lowers the removal's score by the ward's mana value")
        void payableManaWardIsSubtracted() {
            serraAngel(null);
            double unwarded = doomBladeWithSwamps(4);
            gd.playerBattlefields.get(player2.getId()).clear();
            serraAngel(UnlessPaysEffect.counterUnlessPays(2));
            double warded = spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());

            assertThat(warded).isGreaterThan(0.0);
            assertThat(unwarded - warded).isCloseTo(2.0, org.assertj.core.data.Offset.offset(0.001));
        }

        @Test
        @DisplayName("Taking control of or enchanting a creature whose ward the AI can't pay is worth nothing")
        void otherTargetedEffectsPayTheWard() {
            serraAngel(UnlessPaysEffect.counterUnlessPays(5));

            assertThat(spellEvaluator.estimateSpellValue(gd, new ActOfTreason(), player1.getId())).isZero();
            assertThat(spellEvaluator.estimateSpellValue(gd, new Pacifism(), player1.getId())).isZero();
        }

        @Test
        @DisplayName("A life ward lowers the removal's score, and makes it worthless when it would cost the AI's life")
        void lifeWardIsSubtractedOrUnpayable() {
            serraAngel(null);
            double unwarded = doomBladeWithSwamps(2);
            gd.playerBattlefields.get(player2.getId()).clear();
            serraAngel(UnlessPaysEffect.counterUnlessPaysLife(3));
            double warded = spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());
            gd.playerLifeTotals.put(player1.getId(), 3);
            double atThreeLife = spellEvaluator.estimateSpellValue(gd, new DoomBlade(), player1.getId());

            assertThat(warded).isGreaterThan(0.0).isLessThan(unwarded);
            assertThat(atThreeLife).isLessThanOrEqualTo(0.0);
        }
    }

    @Test
    @DisplayName("A sacrifice ransom counts only permanents that can be sacrificed and is never paid without enough")
    void sacrificeRansomLeavesOutWhatCantBeSacrificed() {
        java.util.UUID payer = player2.getId();
        var creature = com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost.creature();
        var totalPower = new com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost(2);
        harness.addToBattlefield(player2, new AlexiosDeimosOfKosmos());

        assertThat(spellEvaluator.ransomCost(gd, creature, payer)).isInfinite();
        assertThat(spellEvaluator.ransomCost(gd, totalPower, payer)).isInfinite();

        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThat(spellEvaluator.ransomCost(gd, creature, payer)).isPositive().isFinite();
        assertThat(spellEvaluator.ransomCost(gd, totalPower, payer)).isPositive().isFinite();
    }
}
