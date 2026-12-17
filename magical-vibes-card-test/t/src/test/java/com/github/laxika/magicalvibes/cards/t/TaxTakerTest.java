package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.d.DemonBolt;
import com.github.laxika.magicalvibes.cards.r.RhysticTutor;

import com.github.laxika.magicalvibes.cards.w.WhirlwindDenial;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.d.Divert;
import com.github.laxika.magicalvibes.cards.a.AegisSculptor;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.b.BoneSplinters;
import com.github.laxika.magicalvibes.cards.b.BoonSatyr;
import com.github.laxika.magicalvibes.cards.d.DaruLancer;
import com.github.laxika.magicalvibes.cards.f.FinaleOfPromise;
import com.github.laxika.magicalvibes.cards.f.Fireblast;
import com.github.laxika.magicalvibes.cards.h.HazoretsUndyingFury;
import com.github.laxika.magicalvibes.cards.k.KariZevsExpertise;
import com.github.laxika.magicalvibes.cards.m.MindsDesire;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.v.ValgavothTerrorEater;
import com.github.laxika.magicalvibes.cards.g.GrandArbiterAugustinIV;
import com.github.laxika.magicalvibes.cards.m.MarduScout;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.a.AlphaMyr;
import com.github.laxika.magicalvibes.cards.a.ArcumsWhistle;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.c.CrystalShard;
import com.github.laxika.magicalvibes.cards.c.CutTheTethers;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.e.Erosion;
import com.github.laxika.magicalvibes.cards.g.GhostlyPrison;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IllusionaryMask;
import com.github.laxika.magicalvibes.cards.i.IsolationCell;
import com.github.laxika.magicalvibes.cards.l.LanternKami;
import com.github.laxika.magicalvibes.cards.l.LimDLsHex;
import com.github.laxika.magicalvibes.cards.m.MindWhip;
import com.github.laxika.magicalvibes.cards.o.Oasis;
import com.github.laxika.magicalvibes.cards.r.RishadanCutpurse;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SoulBarrier;
import com.github.laxika.magicalvibes.cards.e.EsperSentinel;
import com.github.laxika.magicalvibes.cards.i.IcefallRegent;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.n.NornsAnnex;
import com.github.laxika.magicalvibes.cards.s.SmotheringTithe;
import com.github.laxika.magicalvibes.cards.u.UltimatePrice;
import com.github.laxika.magicalvibes.cards.b.BrassclawOrcs;
import com.github.laxika.magicalvibes.cards.c.Crusade;
import com.github.laxika.magicalvibes.cards.f.FadeAway;
import com.github.laxika.magicalvibes.cards.f.FarrelitePriest;
import com.github.laxika.magicalvibes.cards.h.Heroism;
import com.github.laxika.magicalvibes.cards.m.MagneticMountain;
import com.github.laxika.magicalvibes.cards.m.MindsAglow;
import com.github.laxika.magicalvibes.cards.m.MerfolkOfThePearlTrident;
import com.github.laxika.magicalvibes.cards.p.PowerLeak;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredIsland;
import com.github.laxika.magicalvibes.cards.w.WintersChill;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TaxTaker.class, TitheTaker.class, DarkRitual.class, EsperSentinel.class,
        MindStone.class, NornsAnnex.class, SmotheringTithe.class, IcefallRegent.class, UltimatePrice.class,
        AegisSculptor.class, GiantGrowth.class, SoulBarrier.class, GrizzlyBears.class, IsolationCell.class,
        LimDLsHex.class, Erosion.class, Oasis.class, CutTheTethers.class, LanternKami.class, CrystalShard.class,
        AlphaMyr.class, ArcumsWhistle.class, BalduvianBears.class, TitaniaRuggedRumbler.class, Shock.class,
        MindWhip.class, Divert.class, Firebolt.class, LightningBolt.class, WhirlwindDenial.class, TheUnagiOfKyoshiIsland.class,
        RhysticTutor.class})
class TaxTakerTest extends BaseCardTest {

    @Test
    void createsTreasuresWhenAnOpponentPaysAConditionalSpellTax() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new TitheTaker());
        harness.setHand(player2, List.of(new DarkRitual()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);

        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    void createsTreasuresWhenAnOpponentPaysEsperSentinelTax() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new EsperSentinel());
        prepareOpponentTurn();

        harness.setHand(player2, List.of(new MindStone()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castArtifact(player2, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    void createsTreasuresEqualToTheCombinedSpellTax() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new TitheTaker());
        harness.addToBattlefield(player1, new TitheTaker());
        harness.setHand(player2, List.of(new DarkRitual()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    void doesNotCreateTreasuresWhenOpponentDeclinesToPay() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new EsperSentinel());
        harness.setLibrary(player1, List.of(new DarkRitual()));
        prepareOpponentTurn();
        harness.setHand(player2, List.of(new MindStone()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castArtifact(player2, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Treasure")).isZero();
        harness.assertInHand(player1, "Dark Ritual");
    }

    @Test
    void doesNotCreateTreasuresForAnOpponentsTaxSource() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player2, new EsperSentinel());
        harness.setHand(player1, List.of(new MindStone()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    void createsTwoTreasuresWhenOpponentPaysSmotheringTithe() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new SmotheringTithe());
        harness.setLibrary(player2, List.of(new DarkRitual()));
        harness.forceActivePlayer(player2);
        gd.turnNumber = 2;
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @CardUsed({GhostlyPrison.class, GrizzlyBears.class})
    @DisplayName("With two opponents, paying Ghostly Prison's {2} to attack its controller makes that player two Treasures")
    void attackTaxGoesToTheAttackedPlayersTaxTaker() {
        Player player3 = harness.addOpponent("Player3");
        harness.addToBattlefield(player3, new TaxTaker());
        harness.addToBattlefield(player3, new GhostlyPrison());
        harness.addToBattlefield(player2, new TaxTaker());
        addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> gs.declareAttackers(gd, player1, List.of(0), Map.of(0, player3.getId())));
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(countPermanents(player3, "Treasure")).isEqualTo(2);
        assertThat(countPermanents(player2, "Treasure")).isZero();
    }

    @Test
    void createsTreasureWhenOpponentPaysManaToAttackThroughNornsAnnex() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new NornsAnnex());
        addCreatureReady(player2, new TitheTaker());
        harness.addMana(player2, ManaColor.WHITE, 1);

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    void doesNotCreateTreasureWhenOpponentPaysLifeToAttackThroughNornsAnnex() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new NornsAnnex());
        addCreatureReady(player2, new TitheTaker());
        harness.setLife(player2, 20);

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    void createsTreasuresWhenOpponentPaysIcefallRegentsTargetingTax() {
        harness.addToBattlefield(player1, new TaxTaker());
        var regent = harness.addToBattlefieldAndReturn(player1, new IcefallRegent());
        prepareOpponentTurn();
        harness.setHand(player2, List.of(new UltimatePrice()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player2, 0, regent.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Icefall Regent");
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Nested
    @DisplayName("Mana an opponent pays as an effect of a permanent you control resolves")
    class ResolutionTimeTaxes {

        @Test
        @DisplayName("Paying a ward's {2} makes two Treasures")
        void wardPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            Permanent sculptor = harness.addToBattlefieldAndReturn(player1, new AegisSculptor());
            prepareOpponentTurn();
            harness.setHand(player2, List.of(new GiantGrowth()));
            harness.addMana(player2, ManaColor.GREEN, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 2);

            harness.castInstant(player2, 0, sculptor.getId());
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @CardUsed(RishadanCutpurse.class)
        @DisplayName("Paying Rishadan Cutpurse's {1} makes one Treasure")
        void rishadanCutpursePayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.addMana(player2, ManaColor.COLORLESS, 1);
            harness.castFromHand(player1, new RishadanCutpurse(), "{2}{U}");

            harness.passBothPriorities();
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            harness.assertOnBattlefield(player2, "Grizzly Bears");
            assertThat(countPermanents(player1, "Treasure")).isOne();
        }

        @Test
        @DisplayName("Paying Soul Barrier's {2} makes two Treasures")
        void soulBarrierPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player1, new SoulBarrier());
            prepareOpponentTurn();
            harness.addMana(player2, ManaColor.COLORLESS, 2);
            harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @DisplayName("Paying Isolation Cell's {2} makes two Treasures")
        void isolationCellPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player1, new IsolationCell());
            prepareOpponentTurn();
            harness.addMana(player2, ManaColor.COLORLESS, 2);
            harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @DisplayName("Paying {B} for Lim-Dûl's Hex makes one Treasure, the mana paid")
        void limDulsHexPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player1, new LimDLsHex());
            giveManaSource(player1);
            giveManaSource(player2);
            advanceToUpkeep(player1);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, false);
            harness.addMana(player2, ManaColor.BLACK, 1);
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isOne();
        }

        @Test
        @DisplayName("Paying Erosion's {1} makes one Treasure")
        void erosionPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            Permanent land = harness.addToBattlefieldAndReturn(player2, new Oasis());
            harness.addToBattlefieldAndReturn(player1, new Erosion()).setAttachedTo(land.getId());
            advanceToUpkeep(player2);
            harness.addMana(player2, ManaColor.COLORLESS, 1);

            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isOne();
        }

        @Test
        @DisplayName("Paying Cut the Tethers' {3} makes three Treasures")
        void cutTheTethersPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player2, new LanternKami());
            giveManaSource(player2);
            harness.castFromHand(player1, new CutTheTethers(), "{2}{U}{U}");
            harness.passBothPriorities();

            harness.addMana(player2, ManaColor.COLORLESS, 3);
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
        }

        @Test
        @DisplayName("Paying Crystal Shard's {1} makes one Treasure")
        void crystalShardPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player1, new CrystalShard());
            Permanent target = addCreatureReady(player2, new AlphaMyr());
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 1);

            harness.activateAbility(player1, 1, 1, null, target.getId());
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isOne();
        }

        @Test
        @DisplayName("Paying Arcum's Whistle's {X} makes X Treasures")
        void arcumsWhistlePayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            addCreatureReady(player1, new ArcumsWhistle());
            harness.addMana(player1, ManaColor.COLORLESS, 3);
            Permanent bears = addCreatureReady(player2, new BalduvianBears());
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
            harness.addMana(player2, ManaColor.COLORLESS, 2);

            harness.activateAbility(player1, 1, 0, null, bears.getId());
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @DisplayName("Paying Titania, Rugged Rumbler's ward {2} makes two Treasures")
        void titaniaWardPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            Permanent titania = harness.addToBattlefieldAndReturn(player1, new TitaniaRuggedRumbler());
            prepareOpponentTurn();
            harness.setHand(player2, List.of(new Shock(), new Oasis()));
            harness.addMana(player2, ManaColor.RED, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 2);

            harness.castInstant(player2, 0, titania.getId());
            harness.passBothPriorities();
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
            // Oracle order: the discard is offered first, then the {2}.
            harness.handleMayAbilityChosen(player2, false);
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @DisplayName("Paying Mind Whip's {3} makes three Treasures")
        void mindWhipPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            Permanent creature = addCreatureReady(player2, new BalduvianBears());
            harness.addToBattlefieldAndReturn(player1, new MindWhip()).setAttachedTo(creature.getId());
            advanceToUpkeep(player2);
            harness.addMana(player2, ManaColor.COLORLESS, 3);

            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
        }

        @Test
        @DisplayName("An opponent paying Rhystic Tutor's {2} makes two Treasures")
        void rhysticTutorPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.setLibrary(player1, List.of(new GrizzlyBears()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.castFromHand(player1, new RhysticTutor(), "{2}{B}");
            harness.passBothPriorities();

            harness.addMana(player2, ManaColor.COLORLESS, 2);
            harness.handleMayAbilityChosen(player1, false);
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Mana an opponent pays at a prompt your spell's or permanent's own effect asks")
    class EffectPromptTaxes {

        @Test
        @CardUsed(Tariff.class)
        @DisplayName("Paying Tariff's {1}{G} for an opponent's Grizzly Bears makes two Treasures")
        void tariffPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player2, ManaColor.GREEN, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 1);
            harness.castFromHand(player1, new Tariff(), "{1}{W}");
            harness.passBothPriorities();

            harness.handleMayAbilityChosen(player1, true);
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            harness.assertOnBattlefield(player2, "Grizzly Bears");
            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @CardUsed({WintersChill.class, SnowCoveredIsland.class})
        @DisplayName("Paying Winter's Chill's {2} for an attacking creature makes two Treasures")
        void wintersChillPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player1, new SnowCoveredIsland());
            Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.setHand(player1, List.of(new WintersChill()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 2);
            harness.castInstantForX(player1, 0, 1, List.of(attacker.getId()));

            harness.passBothPriorities();
            harness.handleListChoice(player2, ChoiceContext.WintersChillPaymentChoice.PAY_TWO);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @CardUsed({FadeAway.class, RagingGoblin.class})
        @DisplayName("Paying Fade Away's {1} for an opponent's creature makes one Treasure")
        void fadeAwayPayment() {
            Permanent taxTaker = harness.addToBattlefieldAndReturn(player1, new TaxTaker());
            Permanent goblin = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 1);
            harness.castFromHand(player1, new FadeAway(), "{2}{U}");
            harness.passBothPriorities();

            harness.handleMultiplePermanentsChosen(player1, List.of(taxTaker.getId()));
            harness.handleMultiplePermanentsChosen(player2, List.of(goblin.getId()));
            resolveAllTriggers();

            harness.assertOnBattlefield(player2, "Raging Goblin");
            assertThat(countPermanents(player1, "Treasure")).isOne();
        }

        @Test
        @CardUsed(TidalFlats.class)
        @DisplayName("Paying Tidal Flats's {1} for an attacking creature makes one Treasure")
        void tidalFlatsPayment() {
            harness.addToBattlefield(player1, new TidalFlats());
            harness.addToBattlefield(player1, new TaxTaker());
            Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());
            harness.addMana(player1, ManaColor.BLUE, 2);
            harness.addMana(player2, ManaColor.COLORLESS, 1);

            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isOne();
        }

        @Test
        @CardUsed({Heroism.class, FarrelitePriest.class, BrassclawOrcs.class})
        @DisplayName("Paying Heroism's {2}{R} for an attacking red creature makes three Treasures")
        void heroismPayment() {
            harness.addToBattlefield(player1, new Heroism());
            Permanent priest = harness.addToBattlefieldAndReturn(player1, new FarrelitePriest());
            harness.addToBattlefield(player1, new TaxTaker());
            Permanent attacker = addCreatureReady(player2, new BrassclawOrcs());
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());
            harness.addMana(player2, ManaColor.RED, 3);

            harness.activateAbility(player1, 0, null, null);
            if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
                harness.handlePermanentChosen(player1, priest.getId());
            }
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, true);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
        }

        @Test
        @CardUsed({PowerLeak.class, Crusade.class})
        @DisplayName("Paying {2} against Power Leak's damage makes two Treasures")
        void powerLeakPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            Permanent crusade = harness.addToBattlefieldAndReturn(player2, new Crusade());
            harness.addToBattlefieldAndReturn(player1, new PowerLeak()).setAttachedTo(crusade.getId());

            advanceToUpkeep(player2);
            harness.addMana(player2, ManaColor.BLUE, 2);
            harness.passBothPriorities();
            harness.handleXValueChosen(player2, 2);
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @CardUsed({MagneticMountain.class, MerfolkOfThePearlTrident.class})
        @DisplayName("Paying Magnetic Mountain's {4} to untap a blue creature makes four Treasures")
        void magneticMountainPayment() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.addToBattlefield(player1, new MagneticMountain());
            Permanent merfolk = addCreatureReady(player2, new MerfolkOfThePearlTrident());
            merfolk.tap();

            advanceToUpkeep(player2);
            harness.addMana(player2, ManaColor.COLORLESS, 4);
            harness.passBothPriorities();
            harness.handleMultiplePermanentsChosen(player2, List.of(merfolk.getId()));
            resolveAllTriggers();

            assertThat(merfolk.isTapped()).isFalse();
            assertThat(countPermanents(player1, "Treasure")).isEqualTo(4);
        }
    }

    @Nested
    @CardUsed(MindsAglow.class)
    @DisplayName("Mana a player pays into your join forces spell")
    class JoinForcesPayments {

        @Test
        @DisplayName("An opponent paying {2} into Minds Aglow makes two Treasures")
        void opponentPaysTwo() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.setHand(player1, List.of(new MindsAglow()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 2);

            harness.castAndResolveSorcery(player1, 0, 0);
            harness.handleXValueChosen(player2, 2);
            resolveAllTriggers();

            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
            assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
        }

        @Test
        @DisplayName("An opponent paying nothing into Minds Aglow makes no Treasure")
        void opponentPaysNothing() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.setHand(player1, List.of(new MindsAglow()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 2);

            harness.castAndResolveSorcery(player1, 0, 0);
            harness.handleXValueChosen(player2, 0);
            resolveAllTriggers();

            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(2);
            assertThat(countPermanents(player1, "Treasure")).isZero();
        }

        @Test
        @DisplayName("The controller's own payment into Minds Aglow makes no Treasure")
        void controllerPaysOwnMindsAglow() {
            harness.addToBattlefield(player1, new TaxTaker());
            harness.setHand(player1, List.of(new MindsAglow()));
            harness.addMana(player1, ManaColor.BLUE, 3);

            harness.castAndResolveSorcery(player1, 0, 0);
            harness.handleXValueChosen(player1, 2);
            resolveAllTriggers();

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(countPermanents(player1, "Treasure")).isZero();
        }
    }

    private void prepareOpponentTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Paying {2} to keep a spell's target against Divert makes two Treasures")
    void divertPayment() {
        harness.addToBattlefield(player2, new TaxTaker());
        Firebolt firebolt = new Firebolt();
        harness.setHand(player1, List.of(firebolt));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player2, List.of(new Divert()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castSorcery(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, firebolt.getId());
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(countPermanents(player2, "Treasure")).isEqualTo(2);
    }

    @Test
    @DisplayName("Paying Whirlwind Denial's {4} for a spell makes four Treasures")
    void whirlwindDenialPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        prepareOpponentTurn();
        harness.castInstant(player2, 0, player1.getId());

        harness.castFromHand(player1, new WhirlwindDenial(), "{2}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(4);
    }

    @Test
    @DisplayName("Paying ward waterbend {4} with two creatures and {2} makes two Treasures, the mana paid")
    void waterbendWardPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        Permanent unagi = harness.addToBattlefieldAndReturn(player1, new TheUnagiOfKyoshiIsland());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareOpponentTurn();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castInstant(player2, 0, unagi.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        if (gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class) != null) {
            harness.handleMultiplePermanentsChosen(player2, List.of(first.getId(), second.getId()));
        }
        resolveAllTriggers();

        assertThat(first.isTapped() && second.isTapped()).isTrue();
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @CardUsed({FinaleOfPromise.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's tax for a spell cast without paying its mana cost makes a Treasure")
    void freeCastTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        Shock shock = new Shock();
        harness.setHand(player2, List.of(new FinaleOfPromise()));
        harness.setGraveyard(player2, List.of(shock));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.RED, 5);

        harness.castSorcery(player2, 0, 1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, player1.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @CardUsed({FinaleOfPromise.class, ThaliaGuardianOfThraben.class, BoneSplinters.class, AshnodsAltar.class})
    @DisplayName("Thalia's tax paid for a free spell that then can't be cast makes no Treasure")
    void freeCastTaxPaidForAnAbandonedCast() {
        harness.addToBattlefield(player1, new TaxTaker());
        Permanent thalia = harness.addToBattlefieldAndReturn(player1, new ThaliaGuardianOfThraben());
        Permanent altar = harness.addToBattlefieldAndReturn(player2, new AshnodsAltar());
        harness.addToBattlefield(player2, new GrizzlyBears());
        BoneSplinters splinters = new BoneSplinters();
        harness.setHand(player2, List.of(new FinaleOfPromise()));
        harness.setGraveyard(player2, List.of(splinters));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.RED, 4);

        harness.castSorcery(player2, 0, 1, List.of(splinters.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, thalia.getId());
        harness.handlePermanentChosen(player2, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());
        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(altar), null, null);
        harness.handleListChoice(player2, CastAnnouncer.PAY);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(splinters);
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({HazoretsUndyingFury.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's tax for a spell cast from exile without paying its mana cost makes a Treasure")
    void freeExileCastTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        Shock shock = new Shock();
        harness.setLibrary(player2, List.of(shock));
        harness.setHand(player2, List.of(new HazoretsUndyingFury()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.RED, 8);

        harness.castSorcery(player2, 0, 0);
        harness.passBothPriorities();
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player2, List.of(shock.getId()));
        harness.handlePermanentChosen(player2, player1.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @CardUsed({KariZevsExpertise.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's tax for a spell cast from hand without paying its mana cost makes a Treasure")
    void freeHandCastTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new KariZevsExpertise(), new Shock()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.RED, 5);

        harness.castSorcery(player2, 0, bears.getId());
        harness.passBothPriorities();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, player1.getId());
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player2, true);
        }
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @CardUsed({MindsDesire.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's tax for a card cast from exile without paying its mana cost makes a Treasure")
    void freeExilePermissionCastTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        Shock shock = new Shock();
        harness.setLibrary(player2, List.of(shock));
        prepareOpponentTurn();
        harness.castFromHand(player2, new MindsDesire(), "{5}{U}{U}");
        resolveAllTriggers();
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castFromExile(player2, shock.getId(), player1.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @CardUsed({ValgavothTerrorEater.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's and Icefall Regent's taxes for an exiled card cast for life makes three Treasures")
    void exileLifeAlternativeCastTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        Permanent regent = harness.addToBattlefieldAndReturn(player1, new IcefallRegent());
        Permanent valgavoth = harness.addToBattlefieldAndReturn(player2, new ValgavothTerrorEater());
        Shock shock = new Shock();
        gd.addToExile(player1.getId(), shock, valgavoth.getId());
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castFromExile(player2, shock.getId(), regent.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
        assertThat(regent.getMarkedDamage()).isEqualTo(2);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
    }

    @Test
    @CardUsed({Fireblast.class, Mountain.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's and Icefall Regent's taxes for a spell cast by sacrificing Mountains makes three Treasures")
    void handAlternativeCostWithoutManaTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        Permanent regent = harness.addToBattlefieldAndReturn(player1, new IcefallRegent());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new Mountain());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new Mountain());
        harness.setHand(player2, List.of(new Fireblast()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castInstantWithAlternateCost(player2, 0, regent.getId(), List.of(first.getId(), second.getId()));
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.assertInGraveyard(player1, "Icefall Regent");
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
    }

    @Test
    @CardUsed({MarduScout.class, GrandArbiterAugustinIV.class})
    @DisplayName("An opponent paying Grand Arbiter Augustin IV's tax for a dashed creature makes a Treasure")
    void dashCostTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new GrandArbiterAugustinIV());
        harness.setHand(player2, List.of(new MarduScout()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castWithAlternateCost(player2, 0, (java.util.UUID) null);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Mardu Scout");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({Mulldrifter.class, GrandArbiterAugustinIV.class})
    @DisplayName("An opponent paying Grand Arbiter Augustin IV's tax for an evoked creature makes a Treasure")
    void evokeCostTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new GrandArbiterAugustinIV());
        harness.setHand(player2, List.of(new Mulldrifter()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castCreatureWithEvoke(player2, 0, null);
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({TenaciousUnderdog.class, GrandArbiterAugustinIV.class})
    @DisplayName("An opponent paying Grand Arbiter Augustin IV's tax for a blitzed creature makes a Treasure")
    void blitzCostTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new GrandArbiterAugustinIV());
        harness.setHand(player2, List.of(new TenaciousUnderdog()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castCreatureWithAlternateCost(player2, 0, List.of());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Tenacious Underdog");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({BoonSatyr.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's tax for a bestowed Aura spell makes a Treasure")
    void bestowCostTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new BoonSatyr()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.GREEN, 6);

        harness.castWithAlternateCost(player2, 0, bears.getId());
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({DaruLancer.class, GrandArbiterAugustinIV.class})
    @DisplayName("An opponent paying Grand Arbiter Augustin IV's tax for a face-down spell makes a Treasure")
    void faceDownCastTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new GrandArbiterAugustinIV());
        harness.setHand(player2, List.of(new DaruLancer()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.castCreatureWithMorph(player2, 0);
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({DaruLancer.class, ThaliaGuardianOfThraben.class})
    @DisplayName("Thalia doesn't tax a face-down creature spell, so an opponent's face-down cast makes no Treasure")
    void faceDownCastUnderThaliaMakesNoTreasure() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        harness.setHand(player2, List.of(new DaruLancer()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player2, 0);
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    @CardUsed({IllusionaryMask.class, GrandArbiterAugustinIV.class})
    @DisplayName("An opponent paying Grand Arbiter Augustin IV's tax for a creature Illusionary Mask casts face down makes a Treasure")
    void illusionaryMaskFaceDownCastTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new GrandArbiterAugustinIV());
        harness.addToBattlefield(player2, new IllusionaryMask());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.activateAbility(player2, 0, 2, null);
        harness.passBothPriorities();
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({DemonBolt.class, GrizzlyBears.class})
    @DisplayName("Creates a Treasure when an opponent pays Tithe Taker's tax on a foretold spell")
    void createsTreasureWhenAnOpponentPaysTaxOnAForetoldSpell() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new TitheTaker());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        DemonBolt bolt = new DemonBolt();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(bolt));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.foretell(player2, 0);
        gd.turnNumber++;
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.passPriority(player1);
        harness.castFromExile(player2, bolt.getId(), bears.getId());
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @CardUsed({ThinkTwice.class, ThaliaGuardianOfThraben.class})
    @DisplayName("An opponent paying Thalia's tax for a flashback spell makes a Treasure")
    void flashbackTaxPayment() {
        harness.addToBattlefield(player1, new TaxTaker());
        harness.addToBattlefield(player1, new ThaliaGuardianOfThraben());
        harness.setGraveyard(player2, List.of(new ThinkTwice()));
        prepareOpponentTurn();
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castFlashback(player2, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure")).isOne();
    }
}
