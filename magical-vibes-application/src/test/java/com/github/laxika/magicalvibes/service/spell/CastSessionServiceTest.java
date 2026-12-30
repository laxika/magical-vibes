package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.t.Trinisphere;
import com.github.laxika.magicalvibes.cards.i.InspiringStatuary;
import com.github.laxika.magicalvibes.cards.s.SilvergillAdept;
import com.github.laxika.magicalvibes.cards.s.SoulbrightSeeker;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.s.SeasonOfTheBold;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MudbuttonCursetosser;
import com.github.laxika.magicalvibes.cards.w.WrensRunVanquisher;
import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.DemonicCollusion;
import com.github.laxika.magicalvibes.cards.d.Dismember;
import com.github.laxika.magicalvibes.cards.r.ReapingTheRewards;
import com.github.laxika.magicalvibes.cards.w.WhispersOfTheMuse;
import com.github.laxika.magicalvibes.cards.b.BlessedAlliance;
import com.github.laxika.magicalvibes.cards.c.CollectiveBrutality;
import com.github.laxika.magicalvibes.cards.s.SolarTide;
import com.github.laxika.magicalvibes.cards.t.ToothAndNail;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.cards.c.CelestialReunion;
import com.github.laxika.magicalvibes.cards.c.CausticExhale;
import com.github.laxika.magicalvibes.cards.c.CrashingWave;
import com.github.laxika.magicalvibes.cards.b.BenevolentRiverSpirit;
import com.github.laxika.magicalvibes.cards.g.GoNuts;
import com.github.laxika.magicalvibes.cards.t.TimelineInquiry;
import com.github.laxika.magicalvibes.cards.o.ObNixilisTheAdversary;
import com.github.laxika.magicalvibes.cards.s.SkaabGoliath;
import com.github.laxika.magicalvibes.cards.h.HarvestPyre;
import com.github.laxika.magicalvibes.cards.g.GorexTheTombshell;
import com.github.laxika.magicalvibes.cards.c.CrimestopperSprite;
import com.github.laxika.magicalvibes.cards.s.ScorchedEarth;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.m.MarchOfWretchedSorrow;
import com.github.laxika.magicalvibes.cards.f.FeedTheCycle;
import com.github.laxika.magicalvibes.cards.r.RuthlessRadrat;
import com.github.laxika.magicalvibes.cards.b.BankruptInBlood;
import com.github.laxika.magicalvibes.cards.p.PlumbTheForbidden;
import com.github.laxika.magicalvibes.cards.t.TectonicSplit;
import com.github.laxika.magicalvibes.cards.e.ExplosiveSingularity;
import com.github.laxika.magicalvibes.cards.f.Fumarole;
import com.github.laxika.magicalvibes.cards.b.BondOfAgony;
import com.github.laxika.magicalvibes.cards.l.LiquidFire;
import com.github.laxika.magicalvibes.cards.s.SoulImmolation;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.a.ArcLightning;
import com.github.laxika.magicalvibes.cards.b.BitterTriumph;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.b.BoneShards;
import com.github.laxika.magicalvibes.cards.b.BoneSplinters;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.e.EntrancingMelody;
import com.github.laxika.magicalvibes.cards.e.EntreatTheDead;
import com.github.laxika.magicalvibes.cards.f.FightWithFire;
import com.github.laxika.magicalvibes.cards.f.ForkedBolt;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InscriptionOfAbundance;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.m.Mutiny;
import com.github.laxika.magicalvibes.cards.p.Pyrotechnics;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StokeTheFlames;
import com.github.laxika.magicalvibes.cards.t.ThrashThreat;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.cards.y.YargleGluttonOfUrborg;
import com.github.laxika.magicalvibes.cards.p.Pyromatics;
import com.github.laxika.magicalvibes.cards.i.Illuminate;
import com.github.laxika.magicalvibes.cards.p.PrimitiveJustice;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.f.FireMagic;
import com.github.laxika.magicalvibes.cards.t.ThreeStepsAhead;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.cards.s.ScaleguardSentinels;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.l.LivingDestiny;
import com.github.laxika.magicalvibes.cards.c.CometStorm;
import com.github.laxika.magicalvibes.cards.m.MagmaBurst;
import com.github.laxika.magicalvibes.cards.p.PhyrexianScuta;
import com.github.laxika.magicalvibes.cards.d.DwarvenLandslide;
import com.github.laxika.magicalvibes.cards.b.BiogenicUpgrade;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.FieryJustice;
import com.github.laxika.magicalvibes.cards.f.FlamescrollCelebrant;
import com.github.laxika.magicalvibes.cards.k.KabiraTakedown;
import com.github.laxika.magicalvibes.cards.m.MagmaOpus;
import com.github.laxika.magicalvibes.cards.m.MeteorSwarm;
import com.github.laxika.magicalvibes.cards.m.MythosOfVadrok;
import com.github.laxika.magicalvibes.cards.s.ShatterskullSmashing;
import com.github.laxika.magicalvibes.cards.s.SunderingStroke;
import com.github.laxika.magicalvibes.cards.v.ValkiGodOfLies;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.v.VerdelothTheAncient;
import com.github.laxika.magicalvibes.cards.v.ViciousOffering;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.cards.a.Abrade;
import com.github.laxika.magicalvibes.cards.a.AllStarKicker;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.t.TeferiMageOfZhalfir;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.service.event.InteractionPromptProjectionRegistry;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Casts made while something resolves through the cast session: the price a resolution cast is made for
 * (CR 118.9, 107.3b), the kicker it may pay on top of it (CR 702.33a), the payment step that lets its caster
 * activate mana abilities before paying (CR 601.2g), and what the effect does after the cast, made or not.
 */
@CardUsed({AllStarKicker.class, BitterTriumph.class, Blaze.class, BloodPet.class, BoneShards.class, BoneSplinters.class,
        com.github.laxika.magicalvibes.cards.c.ChillingGrasp.class, com.github.laxika.magicalvibes.cards.e.EverAfter.class,
        BurstLightning.class, Counterspell.class, EntrancingMelody.class, Mutiny.class, GravebaneZombie.class, HillGiant.class, KalitasTraitorOfGhet.class,
        GrizzlyBears.class, InscriptionOfAbundance.class, Mountain.class, Forest.class, Shock.class, WearTear.class,
        ThrashThreat.class, AngelicChorus.class, FountainOfYouth.class, EntreatTheDead.class, ForkedBolt.class, ArcLightning.class,
        Pyrotechnics.class, FightWithFire.class, YargleGluttonOfUrborg.class, Pyromatics.class, Illuminate.class,
        PrimitiveJustice.class, Ornithopter.class, FireMagic.class, ThreeStepsAhead.class, TreasureCruise.class,
        ScaleguardSentinels.class, ShivanDragon.class, LivingDestiny.class, BankruptInBlood.class,
        PlumbTheForbidden.class, TectonicSplit.class, ExplosiveSingularity.class, Fumarole.class, BondOfAgony.class,
        LiquidFire.class, SoulImmolation.class, SkaabGoliath.class, HarvestPyre.class, GorexTheTombshell.class,
        CrimestopperSprite.class, ScorchedEarth.class, CatharticReunion.class, MarchOfWretchedSorrow.class,
        FeedTheCycle.class, RuthlessRadrat.class, ObNixilisTheAdversary.class, TimelineInquiry.class, GoNuts.class,
        BenevolentRiverSpirit.class, CrashingWave.class, CausticExhale.class, CelestialReunion.class,
        ViciousOffering.class, DwarvenLandslide.class, VerdelothTheAncient.class, CometStorm.class,
        MagmaBurst.class, PhyrexianScuta.class, FieryJustice.class, MagmaOpus.class, BiogenicUpgrade.class,
        SunderingStroke.class, MythosOfVadrok.class, MeteorSwarm.class, ShatterskullSmashing.class,
        BloodbraidElf.class, FlamescrollCelebrant.class, KabiraTakedown.class, ValkiGodOfLies.class,
        StokeTheFlames.class, Abrade.class, BonecrusherGiant.class, FireIce.class, ThinkTwice.class,
        TeferiMageOfZhalfir.class,
        WhispersOfTheMuse.class, ReapingTheRewards.class, DemonicCollusion.class, Dismember.class, MorbidPlunder.class})
@DisplayName("Cast session")
class CastSessionServiceTest extends BaseCardTest {

    private static final CastSource.ResolutionCast FOR_MANA_COST =
            new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST);

    private CastSessionService session() {
        return GameTestEngineContext.get().getBean(CastSessionService.class);
    }

    private Card exiled(Card card) {
        harness.setExile(player1, List.of(card));
        return card;
    }

    private void cast(Card card, CastSource.ResolutionCast resolution) {
        harness.inMutationScope(() -> session().castDuringResolution(gd, player1, card.getId(), resolution));
    }

    @Nested
    @DisplayName("A cast for a price instead of the mana cost")
    class Price {

        @Test
        @DisplayName("A cast without paying its mana cost puts the spell on the stack with no mana spent")
        void freeCastSpendsNoMana() {
            Card shock = exiled(new Shock());

            cast(shock, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.findExiledCard(shock.getId())).isNull();
        }

        @Test
        @DisplayName("A free cast of an X spell isn't asked its X, which is 0")
        void freeCastOfXSpellHasXZero() {
            Card blaze = exiled(new Blaze());
            harness.addMana(player1, ManaColor.RED, 5);

            cast(blaze, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.XValueChoice.class);
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isZero());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(5);
        }

        @Test
        @DisplayName("A cast for a price that includes {X} is asked its X against that price and pays it")
        void priceWithXAsksX() {
            Card blaze = exiled(new Blaze());
            harness.addMana(player1, ManaColor.RED, 4);

            cast(blaze, FOR_MANA_COST.forManaCost("{X}{R}{R}"));

            // {X}{R}{R} out of four red mana leaves X up to 2 (CR 107.3b, 601.2b).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(2));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("An X that counts graveyard targets is capped by them, which are asked together once")
        void xGraveyardTargetsCapX() {
            Card entreat = new EntreatTheDead();
            harness.setHand(player1, List.of(entreat));
            harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
            harness.addMana(player1, ManaColor.BLACK, 6);

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), entreat.getId(),
                    FOR_MANA_COST.forManaCost("{X}{B}{B}"), false));

            // Four mana would pay X 4, but there are only two creature cards to return (CR 601.2c).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
            harness.handleXValueChosen(player1, 2);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).minCount())
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("A cast by paying {2} rather than its mana cost spends two mana of any colour")
        void castForGenericSpendsThatMana() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.GREEN, 2);

            cast(shock, FOR_MANA_COST.forGeneric(2));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast for the card's own alternative cost pays that cost, and the spell has it paid")
        void castForOwnAlternativeCostPaysIt() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.BLACK, 1);

            cast(shock, FOR_MANA_COST.forOwnAlternativeCost("{B}"));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.isAlternateCost()).isTrue();
            });
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast by paying {2} its caster can't pay, with no mana abilities to help, isn't made")
        void unpayableCastIsNotMade() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.RED, 1);

            cast(shock, FOR_MANA_COST.forGeneric(2));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
        }

        @Test
        @DisplayName("A cast for a coloured price the effect gives it pays exactly that price")
        void castForAColouredPricePaysIt() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.GREEN, 1);

            cast(shock, FOR_MANA_COST.forManaCost("{U}"));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("A cast for its madness cost pays that cost, and the spell is cast for its madness cost")
        void castForMadnessCostStampsMadness() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.BLACK, 1);

            cast(shock, FOR_MANA_COST.forMadnessCost("{B}", 0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isMadness()).isTrue();
                assertThat(entry.isAlternateCost()).isTrue();
            });
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A madness cost with life pays that life beside its mana (CR 702.35b, 601.2h)")
        void madnessCostPaysItsLife() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.setLife(player1, 10);

            cast(shock, FOR_MANA_COST.forMadnessCost("{B}", 3));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isMadness()).isTrue());
            harness.assertLife(player1, 7);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("An exiled card not cast whose effect puts it into the graveyard goes there, logged as not cast")
        void notCastGoesToTheGraveyard() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.RED, 1);

            cast(shock, new CastSource.ResolutionCast(false, false,
                    GameData.ResolutionCastFollowUp.notCastTo(IfNotCast.GRAVEYARD,
                            player1.getId())).forMadnessCost("{B}", 0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(shock.getId())).isNull();
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
            assertThat(gd.gameLog.getLast().plainText())
                    .isEqualTo("Shock isn't cast. It is put into its owner's graveyard.");
        }
    }

    @Nested
    @DisplayName("A price whose {X} is reduced once X is announced")
    class PriceXReduction {

        @Test
        @DisplayName("X may go as far beyond the mana as the reduction pays, and the reduction is taken off X's mana")
        void reductionLetsXGoBeyondTheMana() {
            Card blaze = exiled(new Blaze());
            harness.addMana(player1, ManaColor.RED, 1);

            cast(blaze, FOR_MANA_COST.forManaCost("{X}{R}").withPriceXReduction(2));

            // {X}{R} reduced by {2} once X is announced: one red mana pays X up to 2 (CR 601.2f).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(2));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Past the reduction, each further point of X costs its mana again")
        void xPastTheReductionCostsMana() {
            Card blaze = exiled(new Blaze());
            harness.addMana(player1, ManaColor.RED, 3);

            cast(blaze, FOR_MANA_COST.forManaCost("{X}{R}").withPriceXReduction(2));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(4);
            harness.handleXValueChosen(player1, 3);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(3));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Convoke")
    class Convoke {

        private List<UUID> bears(int count) {
            List<UUID> ids = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) {
                ids.add(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId());
            }
            return ids;
        }

        private void answerTargetIfAsked() {
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice) {
                harness.handlePermanentChosen(player1, player2.getId());
            }
        }

        @Test
        @DisplayName("The caster is asked which creatures to tap, at least as many as the mana can't pay")
        void asksForTheCreaturesToTap() {
            Card stoke = exiled(new StokeTheFlames());
            List<UUID> bears = bears(3);
            harness.addMana(player1, ManaColor.RED, 2);

            cast(stoke, FOR_MANA_COST);
            answerTargetIfAsked();

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactlyInAnyOrderElementsOf(bears);
            assertThat(choice.maxCount()).isEqualTo(3);
        }

        @Test
        @DisplayName("Each creature chosen pays for one mana of the cost and is tapped (CR 702.51a)")
        void chosenCreaturesPayAndTap() {
            Card stoke = exiled(new StokeTheFlames());
            List<UUID> bears = bears(3);
            harness.addMana(player1, ManaColor.RED, 2);

            cast(stoke, FOR_MANA_COST);
            answerTargetIfAsked();
            harness.handleMultiplePermanentsChosen(player1, bears.subList(0, 2));
            answerTargetIfAsked();

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(stoke));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .filteredOn(permanent -> bears.subList(0, 2).contains(permanent.getId()))
                    .allMatch(Permanent::isTapped);
            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .filteredOn(permanent -> permanent.getId().equals(bears.get(2)))
                    .noneMatch(Permanent::isTapped);
        }

        @Test
        @DisplayName("Too few creatures to pay the cost with the caster's mana are refused")
        void tooFewCreaturesAreRefused() {
            Card stoke = exiled(new StokeTheFlames());
            List<UUID> bears = bears(3);
            harness.addMana(player1, ManaColor.RED, 2);

            cast(stoke, FOR_MANA_COST);
            answerTargetIfAsked();

            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, bears.subList(0, 1)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Creatures for every mana of the cost are tapped without asking when they are all needed")
        void everyCreatureNeededIsTappedWithoutAsking() {
            Card stoke = exiled(new StokeTheFlames());
            List<UUID> bears = bears(2);
            harness.addMana(player1, ManaColor.RED, 2);

            cast(stoke, FOR_MANA_COST);
            answerTargetIfAsked();

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(stoke));
            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .filteredOn(permanent -> bears.contains(permanent.getId()))
                    .allMatch(Permanent::isTapped);
        }
    }

    @Nested
    @DisplayName("A cast of a revealed card held outside every zone")
    class FromRevealedCards {

        private final Card shock = new Shock();
        private final Card bears = new GrizzlyBears();

        private void castRevealed(IfNotCast notCast, int price, List<Card> held) {
            harness.inMutationScope(() -> session().castRevealed(gd, player1, player1.getId(), shock,
                    new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                            notCast, player1.getId()).withHeldCards(held)).forGeneric(price), false));
            harness.handlePermanentChosen(player1, player2.getId());
        }

        @Test
        @DisplayName("A cast revealed card goes on the stack from the library, and the rest go to the bottom")
        void castCardLeavesTheRestForTheBottom() {
            Card mountain = new Mountain();
            harness.setLibrary(player1, List.of(mountain));

            castRevealed(IfNotCast.LIBRARY_BOTTOM, 0, List.of(bears, shock));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.LIBRARY);
            });
            assertThat(gd.playerDecks.get(player1.getId())).containsExactly(mountain, bears);
        }

        @Test
        @DisplayName("A revealed card not cast goes to the bottom with the rest, in an order its owner chooses (CR 702.60a)")
        void notCastJoinsTheRestOnTheBottom() {
            harness.setLibrary(player1, List.of());

            castRevealed(IfNotCast.LIBRARY_BOTTOM, 2, List.of(bears, shock));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(
                    PendingInteraction.LibraryReorder.class,
                    reorder -> assertThat(reorder.cards()).containsExactlyInAnyOrder(bears, shock));
            assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals("Shock isn't cast."));
        }

        @Test
        @DisplayName("A revealed card not cast while another ripple offer is open waits with that offer's cards")
        void notCastIsHeldWithAnOpenRippleOffer() {
            Card otherShock = new Shock();
            gd.queueInteraction(new PendingInteraction.RippleFreeCastGroup(player1.getId(), player1.getId(), "Shock",
                    List.of(bears, otherShock)));
            gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(otherShock,
                    player1.getId(), List.of(
                    new com.github.laxika.magicalvibes.model.effect.MayCastRippleCardWithoutPayingManaCostEffect()),
                    com.github.laxika.magicalvibes.model.text.GameText.plain("Cast Shock?")));

            castRevealed(IfNotCast.LIBRARY_BOTTOM, 2, List.of(shock));

            assertThat(gd.peekPendingInteraction(PendingInteraction.RippleFreeCastGroup.class).heldCards())
                    .containsExactlyInAnyOrder(bears, otherShock, shock);
        }

        @Test
        @DisplayName("A revealed card bound for the graveyard that isn't cast is put into it")
        void notCastGoesToTheGraveyard() {
            castRevealed(IfNotCast.GRAVEYARD, 2, List.of(shock));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
        }
    }

    @Nested
    @DisplayName("A cast of a commander from the command zone")
    class FromCommandZone {

        private final Card yargle = new YargleGluttonOfUrborg();

        private void commanderWithTax(int tax) {
            gd.makeCommander(player1.getId(), yargle);
            gd.playerCommandZones.put(player1.getId(), new java.util.ArrayList<>(List.of(yargle)));
            gd.commanderTaxByCardId.put(yargle.getId(), tax);
        }

        private void castFromCommandZone() {
            harness.inMutationScope(() -> session().castFromCommandZone(gd, player1, yargle.getId(),
                    new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                            IfNotCast.STAYS_IN_COMMAND_ZONE, player1.getId()))
                            .forGeneric(0), false));
        }

        @Test
        @DisplayName("A free cast still pays the commander tax, which then goes up (CR 903.8)")
        void freeCastPaysAndCountsTheTax() {
            commanderWithTax(2);
            harness.addMana(player1, ManaColor.BLACK, 2);

            castFromCommandZone();

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(yargle);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.COMMAND);
            });
            assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.commanderTaxByCardId).containsEntry(yargle.getId(), 4);
        }

        @Test
        @DisplayName("A commander whose tax can't be paid isn't cast and stays in the command zone")
        void unpaidTaxStaysInTheCommandZone() {
            commanderWithTax(2);

            castFromCommandZone();

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(yargle);
            assertThat(gd.commanderTaxByCardId).containsEntry(yargle.getId(), 2);
            assertThat(gd.gameLog.getLast().plainText())
                    .isEqualTo("Yargle, Glutton of Urborg isn't cast. It stays in the command zone.");
        }
    }

    @Nested
    @DisplayName("A cast from outside the game")
    class FromOutsideTheGame {

        private final Card shock = new Shock();

        @Test
        @DisplayName("A card an effect casts from its caster's sideboard needs no other permission and leaves it")
        void castLeavesTheSideboardForTheStack() {
            gd.playerSideboards.put(player1.getId(), new java.util.ArrayList<>(List.of(shock)));

            cast(shock, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.OUTSIDE_GAME);
            });
            assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("A card not cast stays outside the game, logged as not cast")
        void notCastStaysOutsideTheGame() {
            gd.playerSideboards.put(player1.getId(), new java.util.ArrayList<>(List.of(shock)));
            harness.addMana(player1, ManaColor.RED, 1);

            cast(shock, new CastSource.ResolutionCast(false, false,
                    GameData.ResolutionCastFollowUp.notCastTo(IfNotCast.STAYS_OUTSIDE_GAME,
                            player1.getId())).forGeneric(2));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(shock);
            assertThat(gd.gameLog.getLast().plainText()).isEqualTo("Shock isn't cast. It stays outside the game.");
        }

        @Test
        @DisplayName("A card cast from an opponent's sideboard leaves it, becomes its caster's and goes to their graveyard")
        void opponentsCardBecomesTheCasters() {
            shock.setOwnerId(player2.getId());
            gd.playerSideboards.put(player2.getId(), new java.util.ArrayList<>(List.of(shock)));

            harness.inMutationScope(() -> session().castFromSideboard(gd, player1, player2.getId(), shock.getId(),
                    FOR_MANA_COST.forGeneric(0), false));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.playerSideboards.get(player2.getId())).isEmpty();
            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getControllerId()).isEqualTo(player1.getId());
                assertThat(entry.getOwnerId()).isEqualTo(player1.getId());
            });
            assertThat(gd.ownerOf(shock)).isEqualTo(player1.getId());
            harness.passBothPriorities();

            harness.assertLife(player2, 18);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
            assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(shock);
        }

        @Test
        @DisplayName("A card from an opponent's sideboard not cast stays in it, still theirs")
        void opponentsCardNotCastStaysInTheirSideboard() {
            shock.setOwnerId(player2.getId());
            gd.playerSideboards.put(player2.getId(), new java.util.ArrayList<>(List.of(shock)));

            harness.inMutationScope(() -> session().castFromSideboard(gd, player1, player2.getId(), shock.getId(),
                    new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                            IfNotCast.STAYS_OUTSIDE_GAME, player2.getId()))
                            .forGeneric(2), false));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerSideboards.get(player2.getId())).containsExactly(shock);
            assertThat(gd.ownerOf(shock)).isEqualTo(player2.getId());
            assertThat(gd.gameLog.getLast().plainText()).isEqualTo("Shock isn't cast. It stays outside the game.");
        }
    }

    @Nested
    @DisplayName("Optional targets")
    class OptionalTargets {

        @Test
        @DisplayName("A spell with up to two targets and nothing to target is cast with none, without a question")
        void upToTargetsWithNothingToTargetIsCastWithNone() {
            Card grasp = exiled(new com.github.laxika.magicalvibes.cards.c.ChillingGrasp());

            cast(grasp, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(grasp);
                assertThat(entry.getTargetIds()).isEmpty();
            });
            assertThat(gd.findExiledCard(grasp.getId())).isNull();
        }

        @Test
        @DisplayName("A spell returning up to two graveyard cards, with none to return, is cast from hand with none (CR 601.2c)")
        void upToGraveyardTargetsWithNothingToTargetIsCastWithNone() {
            Card everAfter = new com.github.laxika.magicalvibes.cards.e.EverAfter();
            harness.setHand(player1, List.of(everAfter));
            harness.setGraveyard(player1, List.of());

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), everAfter.getId(),
                    FOR_MANA_COST.forGeneric(0), false));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(everAfter);
                assertThat(entry.getTargetIds()).isEmpty();
            });
            assertThat(gd.playerHands.get(player1.getId())).doesNotContain(everAfter);
        }
    }

    @Nested
    @DisplayName("A cast from a library")
    class FromLibrary {

        private final Card shock = new Shock();

        private void libraryOf(com.github.laxika.magicalvibes.model.Player owner) {
            harness.setLibrary(owner, List.of(new Mountain(), shock, new Mountain()));
        }

        private void castFromLibrary(com.github.laxika.magicalvibes.model.Player owner,
                                     CastSource.ResolutionCast resolution) {
            session().castFromLibrary(gd, player1, owner.getId(), shock.getId(), resolution, false);
        }

        @Test
        @DisplayName("A card cast from its library leaves the library for the stack, as a spell cast from the library")
        void castLeavesLibraryForStack() {
            libraryOf(player1);

            castFromLibrary(player1, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.LIBRARY);
            });
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(2).doesNotContain(shock);
        }

        @Test
        @DisplayName("A card whose cast stops to ask its target stays in its place in the library meanwhile")
        void stoppedCastLeavesCardInPlace() {
            libraryOf(player1);

            castFromLibrary(player1, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
            assertThat(gd.playerDecks.get(player1.getId()).get(1)).isSameAs(shock);
        }

        @Test
        @DisplayName("A card whose cast isn't paid for stays where it was in its library")
        void unpaidCastLeavesCardInPlace() {
            libraryOf(player1);
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            castFromLibrary(player1, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
            assertThat(gd.playerDecks.get(player1.getId()).get(1)).isSameAs(shock);
        }

        @Test
        @DisplayName("A card cast from an opponent's library stays theirs and goes to their graveyard")
        void opponentsCardGoesToTheirGraveyard() {
            libraryOf(player2);

            castFromLibrary(player2, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player2.getId())).contains(shock);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
        }
    }

    @Nested
    @DisplayName("A cast from a graveyard")
    class FromGraveyard {

        private final Card shock = new Shock();

        private void graveyardOf(com.github.laxika.magicalvibes.model.Player owner) {
            harness.setGraveyard(owner, List.of(new Mountain(), shock, new Mountain()));
        }

        private void castFromGraveyard(com.github.laxika.magicalvibes.model.Player owner,
                                       CastSource.ResolutionCast resolution) {
            harness.inMutationScope(() -> session().castFromGraveyard(gd, player1, owner.getId(), shock.getId(),
                    resolution, false));
        }

        @Test
        @DisplayName("A card cast from its graveyard leaves the graveyard for the stack, as a spell cast from there")
        void castLeavesGraveyardForStack() {
            graveyardOf(player1);

            castFromGraveyard(player1, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.GRAVEYARD);
            });
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2).doesNotContain(shock);
        }

        @Test
        @DisplayName("A card whose cast stops to ask its target stays in its place in the graveyard meanwhile")
        void stoppedCastLeavesCardInPlace() {
            graveyardOf(player1);

            castFromGraveyard(player1, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
            assertThat(gd.playerGraveyards.get(player1.getId()).get(1)).isSameAs(shock);
        }

        @Test
        @DisplayName("A card whose cast isn't paid for stays where it was in the graveyard, logged as not cast")
        void unpaidCastLeavesCardInPlace() {
            graveyardOf(player1);
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            castFromGraveyard(player1, new CastSource.ResolutionCast(false, false,
                    GameData.ResolutionCastFollowUp.notCastTo(com.github.laxika.magicalvibes.model
                            .IfNotCast.STAYS_IN_GRAVEYARD, player1.getId())));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
            assertThat(gd.playerGraveyards.get(player1.getId()).get(1)).isSameAs(shock);
            assertThat(gd.gameLog.getLast().plainText())
                    .isEqualTo("Shock isn't cast. It stays in " + player1.getUsername() + "'s graveyard.");
        }

        @Test
        @DisplayName("A spell the effect exiles instead of putting into a graveyard is exiled as it resolves")
        void exiledInsteadOfGraveyard() {
            graveyardOf(player1);

            castFromGraveyard(player1, FOR_MANA_COST.forGeneric(0).exilingInsteadOfGraveyard(true));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
        }

        @Test
        @DisplayName("A spell the effect copies is copied as many times once it is cast (CR 707.10)")
        void copiedAsManyTimesAsTheEffectSays() {
            graveyardOf(player1);

            castFromGraveyard(player1, new CastSource.ResolutionCast(false, false,
                    GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST.withCopies(2)).forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            // Each copy of the targeted Shock waits for its caster to choose whether to give it new targets.
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.stagedCopies).hasSize(2);
            assertThat(gd.pendingMayAbilities).hasSize(2);
        }

        @Test
        @DisplayName("A spell the effect copies that isn't cast makes no copy")
        void notCastSpellMakesNoCopy() {
            graveyardOf(player1);
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            castFromGraveyard(player1, new CastSource.ResolutionCast(false, false,
                    GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST.withCopies(2)));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.deferredGraveyardCastCopies).isEmpty();
        }

        @Test
        @DisplayName("A cast that may spend mana as though it were mana of any type pays {R} with green mana (CR 609.4b)")
        void spendsManaAsThoughAnyType() {
            graveyardOf(player1);
            harness.addMana(player1, ManaColor.GREEN, 1);

            castFromGraveyard(player1, FOR_MANA_COST.spendingManaAsAnyType());
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Green mana doesn't pay {R} for a cast that doesn't let mana be spent as though any type")
        void greenManaDoesNotPayRedWithoutThePermission() {
            graveyardOf(player1);
            harness.addMana(player1, ManaColor.GREEN, 1);

            castFromGraveyard(player1, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
        }

        @Test
        @DisplayName("A card cast from an opponent's graveyard stays theirs and goes back to their graveyard")
        void opponentsCardGoesToTheirGraveyard() {
            graveyardOf(player2);

            castFromGraveyard(player2, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player2.getId())).contains(shock);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
        }
    }

    @Nested
    @DisplayName("A cast from a hand")
    class FromHand {

        private final Card shock = new Shock();

        private void handOf(com.github.laxika.magicalvibes.model.Player owner) {
            harness.setHand(owner, List.of(new Mountain(), shock, new Mountain()));
        }

        private void castFromHand(com.github.laxika.magicalvibes.model.Player owner,
                                  CastSource.ResolutionCast resolution) {
            harness.inMutationScope(() -> session().castFromHand(gd, player1, owner.getId(), shock.getId(),
                    resolution, false));
        }

        @Test
        @DisplayName("A card cast from its hand leaves the hand for the stack, as a spell cast from the hand")
        void castLeavesHandForStack() {
            handOf(player1);

            castFromHand(player1, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.HAND);
            });
            assertThat(gd.playerHands.get(player1.getId())).hasSize(2).doesNotContain(shock);
        }

        @Test
        @DisplayName("A card whose cast stops to ask its target stays in its place in the hand meanwhile")
        void stoppedCastLeavesCardInPlace() {
            handOf(player1);

            castFromHand(player1, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
            assertThat(gd.playerHands.get(player1.getId()).get(1)).isSameAs(shock);
        }

        @Test
        @DisplayName("A card whose cast isn't paid for stays where it was in the hand, logged as not cast")
        void unpaidCastLeavesCardInPlace() {
            handOf(player1);
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            castFromHand(player1, new CastSource.ResolutionCast(false, false,
                    GameData.ResolutionCastFollowUp.notCastTo(
                            com.github.laxika.magicalvibes.model.IfNotCast.HAND,
                            player1.getId())));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
            assertThat(gd.playerHands.get(player1.getId()).get(1)).isSameAs(shock);
            assertThat(gd.gameLog.getLast().plainText())
                    .isEqualTo("Shock isn't cast. It stays in " + player1.getUsername() + "'s hand.");
        }

        @Test
        @DisplayName("A card cast from an opponent's hand stays theirs and goes to their graveyard")
        void opponentsCardGoesToTheirGraveyard() {
            handOf(player2);

            castFromHand(player2, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player2.getId())).contains(shock);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
            assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        }
    }

    @Nested
    @DisplayName("A kicker that changes how many modes may be chosen")
    class KickerBeforeModes {

        private static final String COUNTERS = "Put two +1/+1 counters on target creature";
        private static final String LIFE =
                "Target player gains X life, where X is the greatest power among creatures they control";

        private Card inscription;

        @org.junit.jupiter.api.BeforeEach
        void inscriptionWithTwoLegalModes() {
            inscription = exiled(new InscriptionOfAbundance());
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        }

        @Test
        @DisplayName("Is asked before the modes, and kicked lets the caster choose several modes")
        void kickedChoosesSeveralModes() {
            harness.addMana(player1, ManaColor.GREEN, 2);
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            cast(inscription, FOR_MANA_COST);
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Pay the kicker cost ({2}{G})", "Don't pay the kicker cost");
            harness.handleListChoice(player1, "Pay the kicker cost ({2}{G})");

            assertThat(harness.optionLabels(player1)).contains(COUNTERS, LIFE,
                    com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.FINISH_MODE_SELECTION);
            harness.handleListChoice(player1, LIFE);
            harness.handleListChoice(player1,
                    com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.FINISH_MODE_SELECTION);
            harness.handlePermanentChosen(player1, player1.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Not kicked, the caster chooses one mode")
        void unkickedChoosesOneMode() {
            harness.addMana(player1, ManaColor.GREEN, 2);
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            cast(inscription, FOR_MANA_COST);
            harness.handleListChoice(player1, "Don't pay the kicker cost");

            assertThat(harness.optionLabels(player1)).containsExactly(COUNTERS, LIFE);
        }

        @Test
        @DisplayName("Isn't asked when its caster can't pay it, and the caster chooses one mode")
        void unpayableKickerIsNotAsked() {
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            cast(inscription, FOR_MANA_COST);

            assertThat(harness.optionLabels(player1)).containsExactly(COUNTERS, LIFE);
        }
    }

    @Nested
    @DisplayName("Modes worth pawprints (CR 700.2i)")
    class PawprintModes {

        private static final String TREASURE = "Create a tapped Treasure token";
        private static final String EXILE_TWO =
                "Exile the top two cards of your library. Until the end of your next turn, you may play them.";
        private static final String DAMAGE = "Until the end of your next turn, whenever you cast a spell, "
                + "deal 2 damage to up to one target creature.";

        @Test
        @DisplayName("The caster is offered every mode the pawprints left pay for, repeats included, and gets those chosen")
        void offersModesWithinTheBudget() {
            harness.addMana(player1, ManaColor.RED, 5);
            cast(exiled(new SeasonOfTheBold()), FOR_MANA_COST);

            assertThat(harness.optionLabels(player1)).containsExactly(TREASURE, EXILE_TWO, DAMAGE,
                    ChooseOneEffect.FINISH_MODE_SELECTION);
            harness.handleListChoice(player1, DAMAGE);
            assertThat(harness.optionLabels(player1)).containsExactly(TREASURE, EXILE_TWO,
                    ChooseOneEffect.FINISH_MODE_SELECTION);
            harness.handleListChoice(player1, TREASURE);
            assertThat(harness.optionLabels(player1)).containsExactly(TREASURE, ChooseOneEffect.FINISH_MODE_SELECTION);
            harness.handleListChoice(player1, TREASURE);
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2)
                    .allMatch(permanent -> permanent.getCard().getName().equals("Treasure"));
            assertThat(gd.temporaryGlobalTriggeredAbilities).hasSize(1);
        }
    }

    @Nested
    @DisplayName("An \"[A] or [B]\" additional cost")
    class CostWay {

        private Card triumph;
        private Permanent bears;

        @org.junit.jupiter.api.BeforeEach
        void triumphAndATarget() {
            triumph = exiled(new BitterTriumph());
            bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLACK, 2);
        }

        @Test
        @DisplayName("Asks which side to pay when its caster could pay either")
        void asksWhenBothSidesPayable() {
            harness.setHand(player1, List.of(new Mountain()));

            cast(triumph, FOR_MANA_COST);

            assertThat(harness.optionLabels(player1)).containsExactly("Discard a card", "Pay 3 life");
        }

        @Test
        @DisplayName("Paying life pays only the life and leaves the hand alone")
        void payLifeSide() {
            harness.setHand(player1, List.of(new Mountain()));

            cast(triumph, FOR_MANA_COST);
            harness.handleListChoice(player1, "Pay 3 life");
            harness.handlePermanentChosen(player1, bears.getId());
            harness.passBothPriorities();

            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("Discarding asks which card, then pays only the discard and leaves the life total alone")
        void discardSide() {
            Card discarded = new Mountain();
            Card kept = new Forest();
            harness.setHand(player1, List.of(discarded, kept));

            cast(triumph, FOR_MANA_COST);
            harness.handleListChoice(player1, "Discard a card");
            harness.handlePermanentChosen(player1, bears.getId());
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.validCardIds()).containsExactly(discarded.getId(), kept.getId());
            assertThat(choice.minCount()).isEqualTo(1);
            harness.handleMultipleCardsChosen(player1, List.of(discarded.getId()));
            harness.passBothPriorities();

            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("A side that sacrifices, the only one its caster could pay, asks which creature to sacrifice")
        void sacrificeSideAsksForTheCreature() {
            Card shards = exiled(new BoneShards());
            Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of());

            cast(shards, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, bears.getId());
            harness.handlePermanentChosen(player1, ownBears.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownBears);
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            assertThat(gd.findExiledCard(shards.getId())).isNull();
        }

        @Test
        @DisplayName("Isn't asked when its caster could pay only one side, which is paid")
        void onlyPayableSideIsChosen() {
            harness.setHand(player1, List.of());

            cast(triumph, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, bears.getId());
            harness.passBothPriorities();

            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }
    }

    @Nested
    @DisplayName("An additional cost whose mana side improvise helps pay")
    class CostWayWithImprovise {

        private Permanent statuary;

        @org.junit.jupiter.api.BeforeEach
        void statuaryGrantsImprovise() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            statuary = harness.addToBattlefieldAndReturn(player1, new InspiringStatuary());
        }

        private void begin(Card... hand) {
            harness.setHand(player1, List.of(hand));
            gs.beginCast(gd, player1, CastStart.fromHand(0));
        }

        @Test
        @CardUsed({SilvergillAdept.class, InspiringStatuary.class})
        @DisplayName("Pays the mana side when only an artifact tapped for improvise makes up its mana")
        void improvisePaysTheOnlyPayableSide() {
            harness.addMana(player1, ManaColor.BLUE, 4);

            begin(new SilvergillAdept());

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Silvergill Adept"));
            assertThat(statuary.isTapped()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @CardUsed({SilvergillAdept.class, InspiringStatuary.class})
        @DisplayName("Offers the mana side beside the reveal when improvise makes up its mana")
        void improviseMakesTheManaSideAChoice() {
            harness.addMana(player1, ManaColor.BLUE, 4);

            begin(new SilvergillAdept(), new SilvergillAdept());

            assertThat(harness.optionLabels(player1)).hasSize(2);
        }

        @Test
        @CardUsed({SilvergillAdept.class, InspiringStatuary.class})
        @DisplayName("Doesn't offer the mana side when even improvise leaves some of its mana unpaid")
        void revealsWhenImproviseIsNotEnough() {
            harness.addMana(player1, ManaColor.BLUE, 3);

            begin(new SilvergillAdept(), new SilvergillAdept());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        }

        @Test
        @CardUsed({SoulbrightSeeker.class, InspiringStatuary.class})
        @DisplayName("Pays the mana owed for beholding nothing with an artifact tapped for improvise")
        void improvisePaysForADeclinedBehold() {
            harness.addMana(player1, ManaColor.RED, 2);

            begin(new SoulbrightSeeker());

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).hasSize(1);
            assertThat(statuary.isTapped()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @CardUsed({SoulbrightSeeker.class, InspiringStatuary.class})
        @DisplayName("Asks for no more mana than its mana cost once it beholds a card")
        void beholdingOwesNoMana() {
            SoulbrightSeeker beheld = new SoulbrightSeeker();
            harness.addMana(player1, ManaColor.RED, 1);

            begin(new SoulbrightSeeker(), beheld);
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.MultiGraveyardChoice) {
                harness.handleMultipleCardsChosen(player1, List.of(beheld.getId()));
            }

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).hasSize(1);
            assertThat(statuary.isTapped()).isFalse();
        }
    }

    @Nested
    @DisplayName("Kicker on a free cast")
    class KickerOnFreeCast {

        @Test
        @DisplayName("A free cast offers the kicker its caster can pay and casts the spell kicked for the kicker alone")
        void freeCastPaysKickerAlone() {
            Card burst = exiled(new BurstLightning());
            harness.addMana(player1, ManaColor.COLORLESS, 4);
            int lifeBefore = gd.playerLifeTotals.get(player2.getId());

            cast(burst, FOR_MANA_COST.forGeneric(0));
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
            harness.handleListChoice(player1, "Pay the kicker cost ({4})");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 4);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A free cast whose caster can't pay the kicker isn't asked about it")
        void freeCastWithoutKickerMana() {
            Card burst = exiled(new BurstLightning());
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            cast(burst, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isFalse());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("Kickers that aren't only mana, and kickers with {X}")
    class OtherKickers {

        @Test
        @DisplayName("A sacrifice kicker is offered, and once paid its creature is asked after the target and sacrificed")
        void sacrificeKickerAsksItsCreature() {
            Card offering = exiled(new ViciousOffering());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent dragon = harness.addToBattlefieldAndReturn(player2, new ShivanDragon());

            cast(offering, FOR_MANA_COST.forGeneric(0));
            assertThat(harness.optionLabels(player1)).containsExactly(
                    "Pay the kicker cost (sacrifice a creature)", "Don't pay the kicker cost");
            harness.handleListChoice(player1, "Pay the kicker cost (sacrifice a creature)");
            harness.handlePermanentChosen(player1, dragon.getId());

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isKicked()).isTrue();
                assertThat(entry.getTargetId()).isEqualTo(dragon.getId());
            });
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(second);
        }

        @Test
        @DisplayName("A sacrifice kicker its caster has no creature for isn't offered")
        void unpayableSacrificeKickerIsNotOffered() {
            Card offering = exiled(new ViciousOffering());
            Permanent dragon = harness.addToBattlefieldAndReturn(player2, new ShivanDragon());

            cast(offering, FOR_MANA_COST.forGeneric(0));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            harness.handlePermanentChosen(player1, dragon.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isFalse());
        }

        @Test
        @DisplayName("A kicker of mana and a sacrifice pays both, its only land sacrificed unasked")
        void manaAndSacrificeKickerPaysBoth() {
            Card landslide = exiled(new DwarvenLandslide());
            Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Permanent firstForest = harness.addToBattlefieldAndReturn(player2, new Forest());
            Permanent secondForest = harness.addToBattlefieldAndReturn(player2, new Forest());
            harness.addMana(player1, ManaColor.RED, 3);

            cast(landslide, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, "Pay the kicker cost ({2}{R}, sacrifice a land)");
            harness.handlePermanentChosen(player1, firstForest.getId());
            harness.handlePermanentChosen(player1, secondForest.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isKicked()).isTrue();
                assertThat(entry.getTargetIds()).containsExactly(firstForest.getId(), secondForest.getId());
            });
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(mountain);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A kicker of mana and a sacrifice isn't offered when its mana can't be paid")
        void manaAndSacrificeKickerNeedsItsMana() {
            Card landslide = exiled(new DwarvenLandslide());
            harness.addToBattlefield(player1, new Forest());
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            harness.addMana(player1, ManaColor.RED, 1);

            cast(landslide, FOR_MANA_COST.forGeneric(0));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            harness.handlePermanentChosen(player1, forest.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isFalse());
        }

        @Test
        @DisplayName("A kicker that sacrifices two lands asks which two of three, after both targets")
        void twoLandKickerAsksWhichLands() {
            Card burst = exiled(new MagmaBurst());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Permanent kept = harness.addToBattlefieldAndReturn(player1, new Mountain());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            cast(burst, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, "Pay the kicker cost (sacrifice two lands)");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handlePermanentChosen(player1, bears.getId());
            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.maxCount()).isEqualTo(2);
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isKicked()).isTrue();
                assertThat(entry.getTargetIds()).containsExactly(player2.getId(), bears.getId());
            });
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(kept);
        }

        @Test
        @DisplayName("A kicker paid in life is offered while its caster has the life, and paid on the cast")
        void lifeKickerIsPaid() {
            Card scuta = exiled(new PhyrexianScuta());

            cast(scuta, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, "Pay the kicker cost (pay 3 life)");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
        }

        @Test
        @DisplayName("A kicker with {X} has X announced up to what its caster's mana pays, even on a free cast")
        void xKickerBoundedByMana() {
            Card verdeloth = exiled(new VerdelothTheAncient());
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            cast(verdeloth, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, "Pay the kicker cost ({X})");
            // A kicker is an additional cost, its X announced whatever pays the mana cost (CR 107.3a).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(3);
            harness.handleXValueChosen(player1, 2);

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isKicked()).isTrue();
                assertThat(entry.getXValue()).isEqualTo(2);
            });
            harness.passBothPriorities();
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .filteredOn(permanent -> permanent.getCard().getName().equals("Saproling")).hasSize(2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
        }

        @Test
        @DisplayName("Comet Storm's payments are capped by the targets there are, and it takes one more target each")
        void multikickerBuyingTargetsIsCappedByThem() {
            Card storm = exiled(new CometStorm());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.RED, 10);
            int lifeBefore = gd.playerLifeTotals.get(player2.getId());

            cast(storm, FOR_MANA_COST);

            // The bears and the two players are its only targets: two payments beyond the first (CR 601.2c).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
            harness.handleXValueChosen(player1, 1);
            // {X}{R}{R} and one {1} out of ten red mana.
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(7);
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, bears.getId());
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getTargetIds()).containsExactly(bears.getId(), player2.getId());
                assertThat(entry.getRepeatedAdditionalCosts()).containsExactly("{1}");
            });
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(5);
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        }
    }

    @Nested
    @DisplayName("The payment step")
    class PaymentStep {

        @Test
        @DisplayName("A cast its caster can pay with the mana they have isn't asked to pay")
        void payableCastIsNotAsked() {
            Card shock = exiled(new Shock());
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
        }

        @Test
        @DisplayName("A cast its caster pays after tapping a land for mana at the payment step is made")
        void tapThenPay() {
            Card shock = exiled(new Shock());
            Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast its caster must make if able isn't offered to be left uncast while their mana could pay")
        void mustCastIsNotOfferedToBeLeftUncast() {
            Card shock = new Shock();
            harness.setHand(player1, List.of(shock));
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), shock.getId(),
                    FOR_MANA_COST.castIfAble(), false));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(harness.optionLabels(player1)).containsExactly(CastAnnouncer.PAY);
        }

        @Test
        @DisplayName("A cast its caster must make if able may be left uncast once they paid with too little mana")
        void mustCastMayBeLeftUncastOnceTooLittleWasPaid() {
            Card shock = new Shock();
            harness.setHand(player1, List.of(shock));
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), shock.getId(),
                    FOR_MANA_COST.castIfAble(), false));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.PAY);
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
        }

        @Test
        @DisplayName("A cast its caster must make if able may be left uncast when their mana can't pay for it")
        void mustCastUnpayableMayBeLeftUncast() {
            Card shock = new Shock();
            harness.setHand(player1, List.of(shock));
            harness.addToBattlefieldAndReturn(player1, new Forest());

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), shock.getId(),
                    FOR_MANA_COST.castIfAble(), false));
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
        }

        @Test
        @DisplayName("A cast still unpaid when its caster answers Pay is asked again")
        void payWithoutEnoughManaAsksAgain() {
            Card shock = exiled(new Shock());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        }

        @Test
        @DisplayName("A cast still unpaid when its caster answers Pay and has no more mana to make isn't made")
        void payWithNoManaLeftFails() {
            Card shock = exiled(new Shock());
            Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST.forGeneric(3));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
            harness.handleListChoice(player1, CastAnnouncer.PAY);
            assertThat(harness.optionLabels(player1))
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain) + 1);
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        }

        @Test
        @DisplayName("A target a mana ability removes while the payment is asked stays the spell's target")
        void targetRemovedForManaStaysTheTarget() {
            Card shock = exiled(new Shock());
            Permanent bloodPet = harness.addToBattlefieldAndReturn(player1, new BloodPet());

            cast(shock, FOR_MANA_COST.forGeneric(1));
            harness.handlePermanentChosen(player1, bloodPet.getId());
            gs.activateAbility(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(bloodPet), null, 0, null, null, null, null, null, null);
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getTargetId()).isEqualTo(bloodPet.getId());
            });
            harness.assertNotOnBattlefield(player1, "Blood Pet");
        }

        @Test
        @DisplayName("A cast its caster declines to pay isn't made and its card stays exiled")
        void declineLeavesCardExiled() {
            Card shock = exiled(new Shock());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        }
    }

    @Nested
    @DisplayName("Targets")
    class Targets {

        @Test
        @DisplayName("A counterspell is asked which spell on the stack it targets")
        void counterspellIsAskedItsSpellTarget() {
            Card counterspell = exiled(new Counterspell());
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player1, List.of(bears));
            harness.addMana(player1, ManaColor.GREEN, 2);
            harness.castCreature(player1, 0);

            cast(counterspell, FOR_MANA_COST.forGeneric(0));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack.getLast().getCard()).isSameAs(counterspell);
            assertThat(gd.stack.getLast().getTargetId()).isEqualTo(bears.getId());
        }
    }

    @Nested
    @DisplayName("Dividing an amount among targets")
    class Division {

        @Test
        @DisplayName("The targets are chosen, then how much each gets (CR 601.2d)")
        void targetsThenAmounts() {
            Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Card lightning = exiled(new ArcLightning());

            cast(lightning, FOR_MANA_COST.forGeneric(0));
            PendingInteraction.MultiPermanentChoice targets =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(targets.maxCount()).isEqualTo(3);
            assertThat(targets.validIds()).contains(first.getId(), second.getId());
            assertThat(targets.validPlayerIds()).contains(player2.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));
            harness.handleListChoice(player1, "2");
            harness.handleListChoice(player1, "1");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getDamageAssignments())
                    .isEqualTo(Map.of(first.getId(), 2, second.getId(), 1)));
        }

        @Test
        @DisplayName("As many targets as the amount are dealt one each, unasked: the only division (CR 601.2d)")
        void oneEachIsUnasked() {
            Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Card bolt = exiled(new ForkedBolt());

            cast(bolt, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getDamageAssignments())
                    .isEqualTo(Map.of(first.getId(), 1, second.getId(), 1)));
        }

        @Test
        @DisplayName("A single target gets the whole amount, unasked")
        void singleTargetGetsEverything() {
            Card bolt = exiled(new ForkedBolt());

            cast(bolt, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getDamageAssignments())
                    .isEqualTo(Map.of(player2.getId(), 2)));
        }

        @Test
        @DisplayName("Each target gets at least one, so the amount caps how many are chosen")
        void amountCapsTheTargets() {
            for (int i = 0; i < 5; i++) {
                harness.addToBattlefield(player2, new GrizzlyBears());
            }
            Card pyrotechnics = exiled(new Pyrotechnics());

            cast(pyrotechnics, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).maxCount())
                    .isEqualTo(4);
        }

        @Test
        @DisplayName("A spell that divides only when kicked is asked its division once its kicker is paid")
        void kickedSpellDividesInstead() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card fight = exiled(new FightWithFire());
            harness.addMana(player1, ManaColor.RED, 6);

            cast(fight, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, "Pay the kicker cost ({5}{R})");
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).maxCount())
                    .isEqualTo(3);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), player2.getId()));
            harness.handleListChoice(player1, "2");
            harness.handleListChoice(player1, "8");

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isKicked()).isTrue();
                assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(bears.getId(), 2, player2.getId(), 8));
            });
        }

        @Test
        @DisplayName("The same spell cast without its kicker is asked its one target")
        void unkickedSpellTargetsOne() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card fight = exiled(new FightWithFire());

            cast(fight, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isKicked()).isFalse();
                assertThat(entry.getTargetId()).isEqualTo(bears.getId());
            });
        }

        @Test
        @DisplayName("A division beside another target has its division announced, then its other target asked")
        void divisionBesideAnotherTarget() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card justice = exiled(new FieryJustice());

            cast(justice, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactly(player2.getId());
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(bears.getId(), 5));
                assertThat(entry.getTargetId()).isEqualTo(player2.getId());
            });
        }

        @Test
        @DisplayName("A division among its first target group has the groups after it asked once it is announced")
        void divisionBeforeLaterTargetGroups() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            Card opus = exiled(new MagmaOpus());

            cast(opus, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
            harness.handlePermanentChosen(player1, giant.getId());
            harness.handlePermanentChosen(player1, forest.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(bears.getId(), 4));
                assertThat(entry.getTargetIds()).contains(giant.getId(), forest.getId());
            });
            harness.passBothPriorities();
            assertThat(giant.isTapped()).isTrue();
            assertThat(forest.isTapped()).isTrue();
            harness.assertInGraveyard(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("A division whose other effects act on its targets divides its counters, then they are doubled")
        void counterDivisionWithEffectOnItsTargets() {
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            Card upgrade = exiled(new BiogenicUpgrade());

            cast(upgrade, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));
            harness.handleListChoice(player1, "2");
            harness.handleListChoice(player1, "1");
            harness.passBothPriorities();

            assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
            assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("A division announced beside a condition that may replace it is announced all the same")
        void divisionInsideACondition() {
            Card stroke = exiled(new SunderingStroke());

            cast(stroke, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
            harness.passBothPriorities();

            harness.assertLife(player2, 13);
        }

        @Test
        @DisplayName("A division whose conditional effect acts on its targets is announced among them")
        void divisionWithConditionalEffectOnItsTargets() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card mythos = exiled(new MythosOfVadrok());

            cast(mythos, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getDamageAssignments())
                    .isEqualTo(Map.of(bears.getId(), 5)));
        }

        @Test
        @DisplayName("A division among exactly X targets has X capped by its legal targets and takes exactly X")
        void divisionAmongExactlyXTargets() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Card swarm = exiled(new MeteorSwarm());
            harness.addMana(player1, ManaColor.RED, 8);

            cast(swarm, FOR_MANA_COST);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
            harness.handleXValueChosen(player1, 2);
            PendingInteraction.MultiPermanentChoice targets =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(targets.maxCount()).isEqualTo(2);
            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId())))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), giant.getId()));
            harness.handleListChoice(player1, "3");
            harness.handleListChoice(player1, "5");

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getXValue()).isEqualTo(2);
                assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(bears.getId(), 3, giant.getId(), 5));
            });
        }

        @Test
        @DisplayName("A division among exactly X targets cast free has X 0 and no targets")
        void freeDivisionAmongExactlyXTargetsHasNone() {
            harness.addToBattlefield(player2, new GrizzlyBears());
            Card swarm = exiled(new MeteorSwarm());

            cast(swarm, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getDamageAssignments())
                    .isEmpty());
        }

        @Test
        @DisplayName("A modal double-faced card's X chooses what it divides: X 6 or more divides twice X")
        void modalDoubleFacedDivisionReadsItsX() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Card smashing = exiled(new ShatterskullSmashing());
            harness.addMana(player1, ManaColor.RED, 8);

            cast(smashing, FOR_MANA_COST);
            harness.handleXValueChosen(player1, 6);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), giant.getId()));
            harness.handleListChoice(player1, "4");
            harness.handleListChoice(player1, "8");

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getName()).isEqualTo("Shatterskull Smashing");
                assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(bears.getId(), 4, giant.getId(), 8));
            });
        }

        private static final String TAP_MODE = "Tap target permanent";
        private static final String DIVIDE_MODE = "This spell deals 3 damage divided as you choose among one or two "
                + "targets";

        /**
         * A "choose one or more" instant whose second mode divides 3 damage among one or two targets and whose first
         * taps a target permanent, each mode its own "target", so one object may be a target of both (CR 601.2c): no
         * printed card has a dividing mode it may choose with another.
         */
        private Card dividingCharm() {
            Card card = new Card();
            card.setName("Dividing Charm");
            card.setType(com.github.laxika.magicalvibes.model.CardType.INSTANT);
            card.setManaCost("{1}{R}");
            card.setAllowSharedTargets(true);
            card.addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                    new ChooseOneEffect.ChooseOneOption(TAP_MODE,
                            List.of(new com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect(
                                    com.github.laxika.magicalvibes.model.effect.Subjects.target())),
                            com.github.laxika.magicalvibes.model.filter.TargetFilters.permanent()),
                    new ChooseOneEffect.ChooseOneOption(DIVIDE_MODE,
                            List.<com.github.laxika.magicalvibes.model.effect.CardEffect>of(
                                    com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect
                                            .chosenAmongAnyTargets(3)),
                            null, null, 1, 2, false, null))));
            return card;
        }

        @Test
        @DisplayName("A dividing mode chosen with another asks its division and the other mode's target (CR 601.2c, 601.2d)")
        void dividingModeChosenWithAnother() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            Card charm = exiled(dividingCharm());

            cast(charm, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, TAP_MODE);
            harness.handleListChoice(player1, DIVIDE_MODE);
            PendingInteraction.MultiPermanentChoice targets =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(targets.maxCount()).isEqualTo(2);
            assertThat(targets.validIds()).contains(bears.getId()).doesNotContain(forest.getId());
            assertThat(targets.validPlayerIds()).contains(player2.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), player2.getId()));
            harness.handleListChoice(player1, "2");
            harness.handleListChoice(player1, "1");
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .contains(forest.getId(), bears.getId());
            harness.handlePermanentChosen(player1, forest.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(bears.getId(), 2, player2.getId(), 1));
                assertThat(entry.getTargetIds()).contains(forest.getId());
            });
            harness.passBothPriorities();
            assertThat(forest.isTapped()).isTrue();
            harness.assertInGraveyard(player2, "Grizzly Bears");
            harness.assertLife(player2, 19);
        }

        @Test
        @DisplayName("A dividing mode chosen alone of a spell that may choose more is asked its division")
        void dividingModeChosenAlone() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card charm = exiled(dividingCharm());

            cast(charm, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, DIVIDE_MODE);
            harness.handleListChoice(player1, ChooseOneEffect.FINISH_MODE_SELECTION);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), player2.getId()));
            harness.handleListChoice(player1, "1");
            harness.handleListChoice(player1, "2");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getDamageAssignments())
                    .isEqualTo(Map.of(bears.getId(), 1, player2.getId(), 2)));
            harness.passBothPriorities();
            assertThat(bears.getMarkedDamage()).isEqualTo(1);
            harness.assertLife(player2, 18);
        }

        @Test
        @DisplayName("Its other mode chosen alone is asked its target and no division")
        void otherModeChosenAloneAsksNoDivision() {
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            Card charm = exiled(dividingCharm());

            cast(charm, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, TAP_MODE);
            harness.handleListChoice(player1, ChooseOneEffect.FINISH_MODE_SELECTION);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
            harness.handlePermanentChosen(player1, forest.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getDamageAssignments())
                    .isNullOrEmpty());
            harness.passBothPriorities();
            assertThat(forest.isTapped()).isTrue();
            harness.assertLife(player2, 20);
        }

        @Test
        @DisplayName("Cast from a hand with its division and other target named, both modes are made")
        void handCastWithBothModesNamed() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            Card charm = dividingCharm();
            harness.setHand(player1, List.of(charm));
            harness.addMana(player1, ManaColor.RED, 2);
            ChooseOneEffect modal = (ChooseOneEffect) charm.getSpellEffects().getFirst();

            gs.playCard(gd, player1, com.github.laxika.magicalvibes.model.CastRequest.forCard(0)
                    .xValue(ChooseOneEffect.encodeModeSelection(modal, 0, 1))
                    .targetIds(List.of(forest.getId()))
                    .damageAssignments(Map.of(bears.getId(), 2, player2.getId(), 1)).build());
            harness.passBothPriorities();

            assertThat(forest.isTapped()).isTrue();
            harness.assertInGraveyard(player2, "Grizzly Bears");
            harness.assertLife(player2, 19);
        }
    }

    @Nested
    @DisplayName("Modal double-faced cards")
    class ModalDoubleFacedCards {

        private void cascadeInto(Card hit) {
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.forceActivePlayer(player1);
            harness.setLibrary(player1, List.of(hit));
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);
        }

        @Test
        @DisplayName("A cascade into one with two spell faces offers both, and casts the face chosen (CR 712.8b)")
        void cascadeOffersBothSpellFaces() {
            Card celebrant = new FlamescrollCelebrant();

            cascadeInto(celebrant);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Cast Flamescroll Celebrant", "Cast Revel in Silence");
            harness.handleListChoice(player1, "Cast Revel in Silence");

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(celebrant.getId())
                    && entry.getCard().getName().equals("Revel in Silence"));
        }

        @Test
        @DisplayName("A land back face is never offered, so the front face is cast unasked (CR 305.9)")
        void landBackFaceIsNotOffered() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card takedown = new KabiraTakedown();

            cascadeInto(takedown);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(takedown.getId())
                    && entry.getCard().getName().equals("Kabira Takedown")
                    && bears.getId().equals(entry.getTargetId()));
        }

        @Test
        @DisplayName("A face whose own mana value isn't below the cascade spell's isn't offered (CR 702.85a, 712.8c)")
        void faceAboveTheLimitIsNotOffered() {
            Card valki = new ValkiGodOfLies();

            cascadeInto(valki);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(valki.getId())
                    && entry.getCard().getName().equals("Valki, God of Lies"));
        }

        @Test
        @DisplayName("A free cast from exile offers each spell face, its front face cast as its first mode")
        void exileCastOffersEachSpellFace() {
            Card celebrant = exiled(new FlamescrollCelebrant());

            cast(celebrant, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, "Cast Flamescroll Celebrant");

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getName()).isEqualTo("Flamescroll Celebrant");
                assertThat(entry.getXValue()).isZero();
            });
        }
    }

    @Nested
    @DisplayName("A cost paid any number of times, or once")
    class Repeats {

        @Test
        @DisplayName("A replicate cost is paid as many times as its caster announces, up to what their mana can pay")
        void replicateAskedUpToTheMana() {
            Card pyromatics = exiled(new Pyromatics());
            harness.addMana(player1, ManaColor.RED, 5);

            cast(pyromatics, FOR_MANA_COST.forGeneric(0));

            // {1}{R} twice out of five red mana (CR 702.56a, 601.2h).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).filteredOn(entry -> !entry.getEntryType().isAbility()).singleElement()
                    .satisfies(entry -> assertThat(entry.getRepeatedAdditionalCosts())
                            .containsExactly("{1}{R}", "{1}{R}"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
        }

        @Test
        @CardUsed({Pyromatics.class, Trinisphere.class})
        @DisplayName("A replicate payment's mana counts toward a minimum total cost rather than being added on top")
        void replicateManaCountsTowardMinimumTotalCost() {
            harness.addToBattlefield(player2, new Trinisphere());
            Card pyromatics = exiled(new Pyromatics());
            harness.addMana(player1, ManaColor.RED, 4);

            cast(pyromatics, FOR_MANA_COST.forGeneric(0));

            // {1}{R} twice beside a price of {0} is four mana already, so the minimum of three adds nothing (CR 601.2f).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("A cost that may be paid once is asked yes or no, and one its caster can't pay isn't asked")
        void singlePaymentAskedOnlyWhenPayable() {
            Card illuminate = exiled(new Illuminate());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLUE, 4);

            cast(illuminate, FOR_MANA_COST.forGeneric(0));

            // Its {2}{R} kicker has no red mana to pay it, so only the {3}{U} is asked (CR 702.33c).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Pay {3}{U}", "Don't pay {3}{U}");
            harness.handleListChoice(player1, "Pay {3}{U}");
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getRepeatedAdditionalCosts()).containsExactly("{3}{U}");
                assertThat(entry.isKicked()).isFalse();
            });
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cost with nothing to pay it is announced unpaid without a question")
        void unpayableRepeatIsNotAsked() {
            Card pyromatics = exiled(new Pyromatics());

            cast(pyromatics, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getRepeatedAdditionalCosts()).isEmpty());
        }

        @Test
        @DisplayName("Payments that each buy a target are capped by the targets there are, and set how many it takes")
        void paymentsBuyingTargetsAreCappedByThem() {
            Card justice = exiled(new PrimitiveJustice());
            Permanent first = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
            Permanent second = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
            harness.addMana(player1, ManaColor.RED, 6);

            cast(justice, FOR_MANA_COST.forGeneric(0));

            // Two artifacts: one payment beyond the first target (CR 601.2c), though the mana pays three.
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(1);
            harness.handleXValueChosen(player1, 1);
            harness.handlePermanentChosen(player1, first.getId());
            harness.handlePermanentChosen(player1, second.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getRepeatedAdditionalCosts()).containsExactly("{1}{R}");
                assertThat(entry.getTargetIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
            });
        }
    }

    @Nested
    @DisplayName("Additional costs that take permanents or life")
    class CostObjects {

        @Test
        @DisplayName("A sacrifice of two among three creatures asks which two, and sacrifices those")
        void exactSacrificeAsksWhichPermanents() {
            Card bankrupt = exiled(new BankruptInBlood());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent kept = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            cast(bankrupt, FOR_MANA_COST.forGeneric(0));

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.maxCount()).isEqualTo(2);
            assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId(), kept.getId());
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                    harness.handleMultiplePermanentsChosen(player1, List.of(first.getId())))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(bankrupt));
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(kept);
        }

        @Test
        @DisplayName("A sacrifice whose only legal answer is every creature its caster has takes them unasked")
        void forcedSacrificeIsNotAsked() {
            Card bankrupt = exiled(new BankruptInBlood());
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new GrizzlyBears());

            cast(bankrupt, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(bankrupt));
            assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("A sacrifice its caster has too few creatures for isn't cast, and the card stays exiled (CR 118.3)")
        void unpayableSacrificeIsNotCast() {
            Card bankrupt = exiled(new BankruptInBlood());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            cast(bankrupt, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(bankrupt.getId())).isNotNull();
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bears);
        }

        @Test
        @DisplayName("A sacrifice of any number may take none")
        void anyNumberMayTakeNone() {
            Card plumb = exiled(new PlumbTheForbidden());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            cast(plumb, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of());

            assertThat(gd.stack).filteredOn(entry -> !entry.getEntryType().isAbility()).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard()).isSameAs(plumb));
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bears);
        }

        @Test
        @DisplayName("A sacrifice of half the lands, rounded up, takes two of three")
        void halfRoundedUpTakesHalf() {
            Card split = exiled(new TectonicSplit());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent kept = harness.addToBattlefieldAndReturn(player1, new Forest());

            cast(split, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).maxCount())
                    .isEqualTo(2);
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(kept);
        }

        @Test
        @DisplayName("Creatures tapped to pay for {1} each are at least as many as the mana leaves unpaid (CR 601.2h)")
        void tappedCreaturesCoverWhatTheManaCant() {
            Card singularity = exiled(new ExplosiveSingularity());
            List<Permanent> bears = new java.util.ArrayList<>();
            for (int i = 0; i < 5; i++) {
                bears.add(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()));
            }
            harness.addMana(player1, ManaColor.RED, 6);

            cast(singularity, FOR_MANA_COST);
            harness.handlePermanentChosen(player1, player2.getId());

            List<UUID> three = bears.subList(0, 3).stream().map(Permanent::getId).toList();
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                    harness.handleMultiplePermanentsChosen(player1, three))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultiplePermanentsChosen(player1, bears.subList(0, 4).stream().map(Permanent::getId)
                    .toList());

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard()).isSameAs(singularity));
            assertThat(bears.subList(0, 4)).allMatch(Permanent::isTapped);
            assertThat(bears.get(4).isTapped()).isFalse();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A life payment its caster's life total can't cover makes the card uncastable (CR 119.4)")
        void unpayableLifeIsNotCast() {
            Card fumarole = exiled(new Fumarole());
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.addToBattlefield(player2, new Forest());
            harness.setLife(player1, 2);

            cast(fumarole, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(fumarole.getId())).isNotNull();
            harness.assertLife(player1, 2);
        }

        @Test
        @DisplayName("X paid in life is asked up to the life total beside the mana X (CR 107.3a, 119.4)")
        void lifeXIsBoundedByLife() {
            Card bond = exiled(new BondOfAgony());
            harness.setLife(player1, 3);
            harness.addMana(player1, ManaColor.BLACK, 6);

            cast(bond, FOR_MANA_COST);

            PendingInteraction.XValueChoice x =
                    gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
            assertThat(x.maxValue()).isEqualTo(3);
            assertThat(x.lifePayment()).isTrue();
            harness.handleXValueChosen(player1, 3);

            harness.assertLife(player1, 0);
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(3));
        }

        @Test
        @DisplayName("A free cast of a spell with X in its mana cost pays X life as 0, unasked (CR 107.3b)")
        void freeCastOfManaXPaysNoLife() {
            Card bond = exiled(new BondOfAgony());

            cast(bond, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isZero());
            harness.assertLife(player1, 20);
        }

        @Test
        @DisplayName("A number chosen as an additional cost is asked within its range on a free cast (CR 107.3a)")
        void chosenNumberIsAskedWithinItsRange() {
            Card fire = exiled(new LiquidFire());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            cast(fire, FOR_MANA_COST.forGeneric(0));

            PendingInteraction.XValueChoice x =
                    gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
            assertThat(x.minValue()).isZero();
            assertThat(x.maxValue()).isEqualTo(5);
            harness.handleXValueChosen(player1, 3);
            harness.handlePermanentChosen(player1, giant.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(3));
        }

        @Test
        @DisplayName("Blight X is asked up to the card's bound on X, then which creature gets the counters")
        void blightXIsBoundedThenAsksTheCreature() {
            Card immolation = exiled(new SoulImmolation());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            cast(immolation, FOR_MANA_COST.forGeneric(0));

            // The greatest toughness among the caster's creatures is Hill Giant's 3.
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(3);
            harness.handleXValueChosen(player1, 2);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                    .containsExactlyInAnyOrder(giant.getId(), bears.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId()));

            assertThat(giant.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.MINUS_ONE_MINUS_ONE))
                    .isEqualTo(2);
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(2));
        }

        @Test
        @DisplayName("A \"pay N life or pay {M}\" cost asks which, and paying life spends no mana for it (CR 601.2b)")
        void lifeOrManaAsksWhich() {
            Card shock = new Shock();
            shock.addCastingCost(com.github.laxika.magicalvibes.model.effect.AnyOfCost.lifeOrMana(5, "{2}"));
            exiled(shock);
            harness.addMana(player1, ManaColor.RED, 3);

            cast(shock, FOR_MANA_COST);

            assertThat(harness.optionLabels(player1)).containsExactly("Pay 5 life", "Pay {2}");
            harness.handleListChoice(player1, "Pay 5 life");
            harness.handlePermanentChosen(player1, player2.getId());

            harness.assertLife(player1, 15);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Additional costs that take cards")
    class CostCards {

        private List<Card> graveyardOf(Card... cards) {
            List<Card> graveyard = List.of(cards);
            harness.setGraveyard(player1, graveyard);
            return graveyard;
        }

        @Test
        @DisplayName("Exiling two creature cards asks which two of those that match, and exiles those")
        void exactGraveyardExileAsksTheCards() {
            Card goliath = exiled(new SkaabGoliath());
            Card first = new GrizzlyBears();
            Card second = new HillGiant();
            Card kept = new GrizzlyBears();
            graveyardOf(first, new Shock(), second, kept);

            cast(goliath, FOR_MANA_COST.forGeneric(0));

            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.validCardIds()).containsExactly(first.getId(), second.getId(), kept.getId());
            assertThat(choice.minCount()).isEqualTo(2);
            assertThat(choice.maxCount()).isEqualTo(2);
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                    harness.handleMultipleCardsChosen(player1, List.of(first.getId())))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(goliath));
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(first, second);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(first, second).contains(kept);
        }

        @Test
        @DisplayName("Exiling cards its caster's graveyard has too few of isn't cast, and the card stays exiled (CR 118.3)")
        void unpayableGraveyardExileIsNotCast() {
            Card goliath = exiled(new SkaabGoliath());
            graveyardOf(new GrizzlyBears(), new Shock());

            cast(goliath, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(goliath.getId())).isNotNull();
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        }

        @Test
        @DisplayName("Exiling X cards asks X up to the cards there are, then which X cards (CR 107.3a)")
        void xGraveyardExileAsksXThenTheCards() {
            Card pyre = exiled(new HarvestPyre());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            List<Card> graveyard = graveyardOf(new GrizzlyBears(), new Shock(), new Mountain());

            cast(pyre, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(3);
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, giant.getId());
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.minCount()).isEqualTo(2);
            assertThat(choice.maxCount()).isEqualTo(2);
            harness.handleMultipleCardsChosen(player1, List.of(graveyard.get(0).getId(), graveyard.get(1).getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(2));
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyard.get(2));
        }

        @Test
        @DisplayName("Exiling any number of cards, each reducing the cost, asks at least as many as the mana leaves unpaid")
        void anyNumberExileCoversWhatTheManaCant() {
            Card gorex = exiled(new GorexTheTombshell());
            List<Card> graveyard = graveyardOf(new GrizzlyBears(), new GrizzlyBears(), new HillGiant(),
                    new Shock());
            harness.addMana(player1, ManaColor.BLACK, 6);

            cast(gorex, FOR_MANA_COST);

            // {6}{B}{B} with six mana: one creature card takes {2} off (CR 601.2h).
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.minCount()).isEqualTo(1);
            assertThat(choice.validCardIds()).hasSize(3);
            harness.handleMultipleCardsChosen(player1, List.of(graveyard.get(0).getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(gorex));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        }

        @Test
        @DisplayName("Optional evidence is asked with a total mana value to reach, refusing less (CR 701.59a)")
        void optionalEvidenceMustReachItsTotal() {
            Card sprite = exiled(new CrimestopperSprite());
            Card giant = new HillGiant();
            Card dragon = new ShivanDragon();
            graveyardOf(giant, dragon);

            cast(sprite, FOR_MANA_COST.forGeneric(0));

            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.minCount()).isZero();
            assertThat(choice.minimumTotalManaValue()).isEqualTo(6);
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                    harness.handleMultipleCardsChosen(player1, List.of(giant.getId())))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultipleCardsChosen(player1, List.of(dragon.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.isCollectEvidenceCostPaid()).isTrue());
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(giant);
        }

        @Test
        @DisplayName("Optional evidence its caster's graveyard can't reach isn't offered (CR 701.59b)")
        void unreachableEvidenceIsNotOffered() {
            Card sprite = exiled(new CrimestopperSprite());
            graveyardOf(new HillGiant(), new Shock());

            cast(sprite, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.isCollectEvidenceCostPaid()).isFalse());
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        }

        @Test
        @DisplayName("Discarding X land cards caps X by the land cards in hand, the card cast aside")
        void discardXIsCappedByTheHand() {
            Card scorched = new ScorchedEarth();
            Card land = new Mountain();
            Card spell = new Shock();
            harness.setHand(player1, List.of(scorched, spell, land));
            Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());
            harness.addMana(player1, ManaColor.RED, 5);

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), scorched.getId(),
                    FOR_MANA_COST, false));

            // Four mana would pay X 4, but there is one land card to discard.
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(1);
            harness.handleXValueChosen(player1, 1);
            harness.handlePermanentChosen(player1, target.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(scorched));
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(spell);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(land);
        }

        @Test
        @DisplayName("Discarding two cards from the hand the card is cast from names them without the card cast")
        void discardTwoFromTheHandItIsCastFrom() {
            Card reunion = new CatharticReunion();
            Card first = new Mountain();
            Card second = new Shock();
            Card kept = new Forest();
            harness.setHand(player1, List.of(first, reunion, second, kept));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain()));

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), reunion.getId(),
                    FOR_MANA_COST.forGeneric(0), false));

            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.validCardIds()).containsExactly(first.getId(), second.getId(), kept.getId());
            harness.handleMultipleCardsChosen(player1, List.of(second.getId(), kept.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(reunion));
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(second, kept);
        }

        @Test
        @DisplayName("Exiling any number of cards of a colour from hand may exile none on a free cast")
        void handExileMayTakeNone() {
            Card march = exiled(new MarchOfWretchedSorrow());
            Card black = new BloodPet();
            harness.setHand(player1, List.of(black, new Mountain()));
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            cast(march, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, bears.getId());

            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.validCardIds()).containsExactly(black.getId());
            assertThat(choice.minCount()).isZero();
            harness.handleMultipleCardsChosen(player1, List.of());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(march));
            assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        }

        @Test
        @DisplayName("A forage side offers its Foods and graveyard cards together, taking one Food or three cards (CR 701.61a)")
        void forageTakesAFoodOrThreeCards() {
            Card feed = exiled(new FeedTheCycle());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card foodCard = new Card();
            foodCard.setName("Food");
            foodCard.setType(com.github.laxika.magicalvibes.model.CardType.ARTIFACT);
            foodCard.setManaCost("");
            foodCard.setToken(true);
            foodCard.setSubtypes(List.of(com.github.laxika.magicalvibes.model.CardSubtype.FOOD));
            Permanent food = harness.addToBattlefieldAndReturn(player1, foodCard);
            List<Card> graveyard = graveyardOf(new GrizzlyBears(), new Shock(), new Mountain(), new Forest());

            cast(feed, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, bears.getId());

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactly(food.getId());
            assertThat(choice.validCardIds()).hasSize(4);
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1,
                    List.of(food.getId(), graveyard.get(0).getId())))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultiplePermanentsChosen(player1, graveyard.subList(0, 3).stream().map(Card::getId)
                    .toList());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(feed));
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyard.get(3));
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(food);
        }

        @Test
        @DisplayName("Squad's payments are capped by the graveyard cards they exile, then which cards are asked (CR 702.157a)")
        void squadPaymentsAreCappedByTheCards() {
            Card radrat = exiled(new RuthlessRadrat());
            List<Card> graveyard = new java.util.ArrayList<>();
            for (int i = 0; i < 9; i++) {
                graveyard.add(new GrizzlyBears());
            }
            harness.setGraveyard(player1, graveyard);

            cast(radrat, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(2);
            harness.handleXValueChosen(player1, 1);
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.minCount()).isEqualTo(4);
            assertThat(choice.maxCount()).isEqualTo(4);
            harness.handleMultipleCardsChosen(player1, graveyard.subList(0, 4).stream().map(Card::getId).toList());

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getRepeatedAdditionalCosts()).containsExactly("{0}"));
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(5);
        }
    }

    @Nested
    @DisplayName("Additional costs asked by what they choose")
    class ChoosingCosts {

        @Test
        @DisplayName("Casualty X offers only creatures with power X or greater, X announced first (CR 702.153a)")
        void casualtyXOffersCreaturesWithEnoughPower() {
            Card obNixilis = exiled(new ObNixilisTheAdversary());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            harness.addToBattlefield(player1, new GrizzlyBears());

            cast(obNixilis, FOR_MANA_COST.forGeneric(0));
            harness.handleXValueChosen(player1, 3);

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactly(giant.getId());
            assertThat(choice.maxCount()).isEqualTo(1);
            harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId()));

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(giant);
            assertThat(gd.stack).anySatisfy(entry -> assertThat(entry.getCard()).isSameAs(obNixilis));
        }

        @Test
        @DisplayName("Teamwork whose creatures' total power can't reach it is declined unasked")
        void teamworkOutOfReachIsNotAsked() {
            Card inquiry = exiled(new TimelineInquiry());
            Permanent thopter = harness.addToBattlefieldAndReturn(player1, new Ornithopter());

            cast(inquiry, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(inquiry));
            assertThat(thopter.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Teamwork's creatures must reach its total power, or be none")
        void teamworkCreaturesMustReachItsPower() {
            Card inquiry = exiled(new TimelineInquiry());
            Permanent thopter = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            cast(inquiry, FOR_MANA_COST.forGeneric(0));

            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                    harness.handleMultiplePermanentsChosen(player1, List.of(thopter.getId())))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(inquiry));
            assertThat(bears.isTapped()).isTrue();
            assertThat(thopter.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Teamwork that chooses every mode is offered with the modes when its creatures reach its power")
        void teamworkForEveryModeIsOfferedWithTheModes() {
            Card goNuts = exiled(new GoNuts());
            harness.addToBattlefield(player1, new HillGiant());
            harness.addToBattlefield(player2, new GrizzlyBears());

            cast(goNuts, FOR_MANA_COST.forGeneric(0));

            assertThat(harness.optionLabels(player1)).contains(CastAnnouncer.PAY_FOR_ALL_MODES);
        }

        @Test
        @DisplayName("Teamwork that chooses every mode isn't offered when its creatures can't reach its power")
        void teamworkForEveryModeOutOfReachIsNotOffered() {
            Card goNuts = exiled(new GoNuts());
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new GrizzlyBears());

            cast(goNuts, FOR_MANA_COST.forGeneric(0));

            assertThat(harness.optionLabels(player1)).doesNotContain(CastAnnouncer.PAY_FOR_ALL_MODES);
        }

        @Test
        @DisplayName("A waterbend taps at least as many artifacts and creatures as the mana leaves unpaid (CR 701.67a)")
        void waterbendTapsWhatTheManaCantPay() {
            Card spirit = exiled(new BenevolentRiverSpirit());
            List<Permanent> thopters = new java.util.ArrayList<>();
            for (int i = 0; i < 4; i++) {
                thopters.add(harness.addToBattlefieldAndReturn(player1, new Ornithopter()));
            }
            harness.addMana(player1, ManaColor.BLUE, 2);

            cast(spirit, FOR_MANA_COST.forGeneric(0));

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.maxCount()).isEqualTo(4);
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1,
                    thopters.subList(0, 2).stream().map(Permanent::getId).toList()))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultiplePermanentsChosen(player1,
                    thopters.subList(0, 3).stream().map(Permanent::getId).toList());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(spirit));
            assertThat(thopters.subList(0, 3)).allMatch(Permanent::isTapped);
            assertThat(thopters.get(3).isTapped()).isFalse();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A waterbend its caster's taps and mana can't pay isn't cast, and the card stays exiled")
        void unpayableWaterbendIsNotCast() {
            Card spirit = exiled(new BenevolentRiverSpirit());
            harness.addToBattlefield(player1, new Ornithopter());
            harness.addToBattlefield(player1, new Ornithopter());
            harness.addMana(player1, ManaColor.BLUE, 2);

            cast(spirit, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(spirit.getId())).isNotNull();
        }

        @Test
        @DisplayName("Waterbend X is bounded by the artifacts and creatures to tap and the mana beside them")
        void waterbendXIsBoundedByTapsAndMana() {
            Card wave = exiled(new CrashingWave());
            harness.addToBattlefield(player1, new Ornithopter());
            harness.addToBattlefield(player1, new Ornithopter());
            harness.addMana(player1, ManaColor.BLUE, 1);
            for (int i = 0; i < 5; i++) {
                harness.addToBattlefield(player2, new GrizzlyBears());
            }

            cast(wave, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("\"Behold a Dragon or pay {1}\" beholds the only Dragon unasked when the mana can't be paid")
        void beholdIsForcedWithoutTheMana() {
            Card exhale = exiled(new CausticExhale());
            Permanent dragon = harness.addToBattlefieldAndReturn(player1, new ShivanDragon());
            Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            cast(exhale, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, target.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(exhale));
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(dragon);
        }

        @Test
        @DisplayName("\"Behold a Dragon or pay {1}\" pays the mana unasked without a Dragon")
        void manaIsPaidWithoutADragon() {
            Card exhale = exiled(new CausticExhale());
            Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            harness.addMana(player1, ManaColor.BLACK, 1);

            cast(exhale, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, target.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(exhale));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("\"Reveal an Elf card or pay {3}\" reveals the only Elf unasked when the mana can't be paid")
        void revealIsForcedWithoutTheMana() {
            Card vanquisher = exiled(new WrensRunVanquisher());
            Card elf = new LlanowarElves();
            harness.setHand(player1, List.of(elf));

            cast(vanquisher, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(vanquisher));
            assertThat(gd.playerHands.get(player1.getId())).contains(elf);
            assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("reveals Llanowar Elves"));
        }

        @Test
        @DisplayName("\"Reveal an Elf card or pay {3}\" lets a caster who holds an Elf pay the mana and keep it hidden")
        void manaMayBePaidThoughAnElfIsHeld() {
            Card vanquisher = exiled(new WrensRunVanquisher());
            harness.setHand(player1, List.of(new LlanowarElves()));
            harness.addMana(player1, ManaColor.GREEN, 3);

            cast(vanquisher, FOR_MANA_COST.forGeneric(0));
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Reveal an Elf card from your hand", "Pay {3}");
            harness.handleListChoice(player1, "Pay {3}");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(vanquisher));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("reveals"));
        }

        @Test
        @DisplayName("\"Reveal an Elf card or pay {3}\" asks which of two Elves to reveal")
        void revealAsksWhichCard() {
            Card vanquisher = exiled(new WrensRunVanquisher());
            harness.setHand(player1, List.of(new LlanowarElves(), new LlanowarElves(), new Shock()));

            cast(vanquisher, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.activeInteraction()).isNotNull();
        }

        @Test
        @DisplayName("\"Behold a Goblin or pay {2}\" lets a caster who controls a Goblin pay the mana instead")
        void manaMayBePaidThoughAGoblinIsControlled() {
            Card cursetosser = exiled(new MudbuttonCursetosser());
            harness.addToBattlefield(player1, new MudbuttonCursetosser());
            harness.addMana(player1, ManaColor.BLACK, 2);

            cast(cursetosser, FOR_MANA_COST.forGeneric(0));
            harness.handleMultiplePermanentsChosen(player1, List.of());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(cursetosser));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A behold of a chosen creature type offers the types with enough creatures, then names them")
        void beholdOfAChosenTypeAsksTheType() {
            Card reunion = exiled(new CelestialReunion());
            // The random opening hand's creature cards would be beheld too.
            harness.setHand(player1, List.of());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new HillGiant());

            cast(reunion, FOR_MANA_COST.forGeneric(0));

            assertThat(harness.optionLabels(player1)).containsExactly(CardSubtype.BEAR.name(),
                    CastAnnouncer.DONT_CHOOSE_TYPE);
            harness.handleListChoice(player1, CardSubtype.BEAR.name());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(reunion);
                assertThat(entry.getBeholdChosenSubtype()).isEqualTo(CardSubtype.BEAR);
            });
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
        }

        @Test
        @DisplayName("A behold of a chosen creature type may be declined")
        void beholdOfAChosenTypeMayBeDeclined() {
            Card reunion = exiled(new CelestialReunion());
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new GrizzlyBears());

            cast(reunion, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, CastAnnouncer.DONT_CHOOSE_TYPE);

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(reunion);
                assertThat(entry.getBeholdChosenSubtype()).isNull();
            });
        }
    }

    @Nested
    @DisplayName("Spree and tiered costs")
    class ModeCosts {

        @Test
        @DisplayName("A tiered spell cast without paying its mana cost offers only the tiers its caster can pay")
        void tieredOffersPayableTiers() {
            Card fireMagic = exiled(new FireMagic());
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            cast(fireMagic, FOR_MANA_COST.forGeneric(0));

            // The tier's cost is an additional cost, paid even without the mana cost (CR 702.183a).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Fire - {0} - Fire Magic deals 1 damage to each creature",
                            "Fira - {2} - Fire Magic deals 2 damage to each creature");
            harness.handleListChoice(player1, "Fira - {2} - Fire Magic deals 2 damage to each creature");

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo("Fire Magic"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A spree spell offers only the modes whose costs its caster can pay, and pays the one chosen (CR 702.172a)")
        void spreePaysEachModeChosen() {
            Card steps = exiled(new ThreeStepsAhead());
            harness.setHand(player1, List.of());
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            cast(steps, FOR_MANA_COST.forGeneric(0));
            // Only the draw mode has its cost paid and something to do; once chosen, no other can be.
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Draw two cards, then discard a card");
            harness.handleListChoice(player1, "Draw two cards, then discard a card");

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo("Three Steps Ahead"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }
    }

    @Nested
    @DisplayName("Entwine and escalate")
    class EntwineAndEscalate {

        private static final String SEARCH =
                "Search your library for up to two creature cards, reveal them, and put them into your hand";
        private static final String GAIN_LIFE = "Target player gains 4 life";

        @Test
        @DisplayName("Entwine is offered with the modes, and paying it chooses every mode and pays its mana on a free cast (CR 702.42a)")
        void entwinePaidChoosesEveryMode() {
            Card tooth = exiled(new ToothAndNail());
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            cast(tooth, FOR_MANA_COST.forGeneric(0));
            assertThat(harness.optionLabels(player1)).containsExactly(SEARCH,
                    "Put up to two creature cards from your hand onto the battlefield", CastAnnouncer.ENTWINE);
            harness.handleListChoice(player1, CastAnnouncer.ENTWINE);

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo(tooth.getName()));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Entwine declined chooses one mode and pays nothing for it")
        void entwineDeclinedPaysNothing() {
            Card tooth = exiled(new ToothAndNail());
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            cast(tooth, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, SEARCH);

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo(tooth.getName()));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
        }

        @Test
        @DisplayName("Entwine its caster's mana can't pay beside the rest of the cast isn't offered (CR 601.2h)")
        void unaffordableEntwineIsNotOffered() {
            Card tooth = exiled(new ToothAndNail());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            cast(tooth, FOR_MANA_COST.forGeneric(0));

            assertThat(harness.optionLabels(player1)).doesNotContain(CastAnnouncer.ENTWINE);
        }

        @Test
        @DisplayName("Entwine by sacrificing two lands asks which lands, and the spell does every mode (CR 702.42b)")
        void solarTideSacrificesTwoLandsForEntwine() {
            Card tide = exiled(new SolarTide());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent kept = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.addToBattlefield(player2, new HillGiant());

            cast(tide, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, CastAnnouncer.ENTWINE);
            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactly(first.getId(), second.getId(), kept.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo(tide.getName()));
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(kept);
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        }

        @Test
        @DisplayName("Entwine by sacrificing two lands isn't offered with one land")
        void solarTideEntwineNeedsTwoLands() {
            Card tide = exiled(new SolarTide());
            harness.addToBattlefield(player1, new Forest());

            cast(tide, FOR_MANA_COST.forGeneric(0));

            assertThat(harness.optionLabels(player1)).doesNotContain(CastAnnouncer.ENTWINE);
        }

        @Test
        @DisplayName("Escalate offers no mode beyond the first that its caster's mana can't pay beside the mana cost (CR 702.120a)")
        void escalateCappedByManaBesideTheManaCost() {
            Card alliance = exiled(new BlessedAlliance());
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            cast(alliance, FOR_MANA_COST);
            harness.handleListChoice(player1, GAIN_LIFE);

            assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.ColorChoice.class);
        }

        @Test
        @DisplayName("Escalate offers another mode while its caster's mana could pay one more escalate cost")
        void escalateOffersAnAffordableMode() {
            Card alliance = exiled(new BlessedAlliance());
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            cast(alliance, FOR_MANA_COST);
            harness.handleListChoice(player1, GAIN_LIFE);

            assertThat(harness.optionLabels(player1)).contains(ChooseOneEffect.FINISH_MODE_SELECTION,
                    "Untap up to two target creatures");
        }

        @Test
        @CardUsed({BlessedAlliance.class, Trinisphere.class})
        @DisplayName("Escalate mana counts toward a minimum total cost rather than being added on top")
        void escalateManaCountsTowardMinimumTotalCost() {
            harness.addToBattlefield(player2, new Trinisphere());
            Card alliance = exiled(new BlessedAlliance());
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            cast(alliance, FOR_MANA_COST);
            harness.handleListChoice(player1, GAIN_LIFE);

            assertThat(harness.optionLabels(player1)).contains(ChooseOneEffect.FINISH_MODE_SELECTION,
                    "Untap up to two target creatures");
        }

        @Test
        @DisplayName("Escalate by discarding asks a card to discard for each mode beyond the first, the card cast aside")
        void collectiveBrutalityDiscardsPerExtraMode() {
            Card brutality = new CollectiveBrutality();
            Card discarded = new Mountain();
            Card kept = new Forest();
            harness.setHand(player1, List.of(discarded, brutality, kept));

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), brutality.getId(),
                    FOR_MANA_COST.forGeneric(0), false));
            harness.handleListChoice(player1, "Target opponent reveals their hand. You choose an instant or sorcery "
                    + "card from it. That player discards that card");
            harness.handleListChoice(player1, "Target opponent loses 2 life and you gain 2 life");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handlePermanentChosen(player1, player2.getId());

            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.validCardIds()).containsExactly(discarded.getId(), kept.getId());
            assertThat(choice.minCount()).isEqualTo(1);
            assertThat(choice.maxCount()).isEqualTo(1);
            harness.handleMultipleCardsChosen(player1, List.of(discarded.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo(brutality.getName()));
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        }
    }

    @Nested
    @DisplayName("Delve")
    class Delve {

        private List<Card> graveyardOf(int count) {
            List<Card> cards = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) {
                cards.add(new GrizzlyBears());
            }
            harness.setGraveyard(player1, cards);
            return cards;
        }

        @Test
        @DisplayName("Asks for the cards to exile, at least as many as its caster's mana can't pay and up to its generic mana")
        void delveAsksTheCards() {
            Card cruise = exiled(new TreasureCruise());
            List<Card> graveyard = graveyardOf(5);
            harness.addMana(player1, ManaColor.BLUE, 4);

            cast(cruise, FOR_MANA_COST);

            // {7}{U} with four blue mana: at least four cards, and no more than the five there are (CR 702.66a).
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.minCount()).isEqualTo(4);
            assertThat(choice.maxCount()).isEqualTo(5);
            harness.handleMultipleCardsChosen(player1, graveyard.subList(0, 4).stream().map(Card::getId).toList());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(cruise));
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyard.get(4));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast without paying its mana cost has no generic mana to delve for, so nothing is asked")
        void freeCastDelvesNothing() {
            Card cruise = exiled(new TreasureCruise());
            graveyardOf(3);

            cast(cruise, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(cruise));
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        }
    }

    @Nested
    @DisplayName("A card revealed from hand")
    class Reveal {

        @Test
        @DisplayName("An optional reveal is asked, and the card revealed counts for the spell")
        void optionalRevealIsAsked() {
            Card sentinels = exiled(new ScaleguardSentinels());
            harness.setHand(player1, List.of(new ShivanDragon(), new GrizzlyBears()));
            harness.addMana(player1, ManaColor.GREEN, 4);

            cast(sentinels, FOR_MANA_COST);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Reveal Shivan Dragon", "Don't reveal a card");
            harness.handleListChoice(player1, "Reveal Shivan Dragon");
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(p -> p.getCard() == sentinels)
                    .singleElement().satisfies(permanent ->
                            assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
        }

        @Test
        @DisplayName("An optional reveal declined leaves the spell without it")
        void optionalRevealDeclined() {
            Card sentinels = exiled(new ScaleguardSentinels());
            harness.setHand(player1, List.of(new ShivanDragon()));
            harness.addMana(player1, ManaColor.GREEN, 4);

            cast(sentinels, FOR_MANA_COST);
            harness.handleListChoice(player1, "Don't reveal a card");
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(p -> p.getCard() == sentinels)
                    .singleElement().satisfies(permanent ->
                            assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
        }

        @Test
        @DisplayName("A reveal that must be paid with the only card that can pay it names that card unasked")
        void onlyCardIsRevealedUnasked() {
            Card destiny = exiled(new LivingDestiny());
            harness.setHand(player1, List.of(new HillGiant(), new Shock()));
            harness.addMana(player1, ManaColor.GREEN, 4);
            int life = gd.getLife(player1.getId());

            cast(destiny, FOR_MANA_COST);
            harness.passBothPriorities();

            // Hill Giant, mana value 4, is the one creature card to reveal.
            assertThat(gd.getLife(player1.getId())).isEqualTo(life + 4);
        }
    }

    @Nested
    @DisplayName("A sacrifice paid for the cast")
    class CostSacrifice {

        @Test
        @DisplayName("Competing death replacements of a permanent sacrificed for the cast are asked before it leaves (CR 616.1)")
        void deathReplacementIsAskedBeforeTheSacrifice() {
            harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
            Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Card splinters = exiled(new BoneSplinters());

            cast(splinters, FOR_MANA_COST.forGeneric(0));
            harness.handlePermanentChosen(player1, giant.getId());
            harness.handlePermanentChosen(player1, zombie.getId());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
            harness.assertOnBattlefield(player1, "Gravebane Zombie");
            harness.handleListChoice(player1, "Put it into its owner's library");

            assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(splinters));
        }
    }

    @Nested
    @DisplayName("What follows a cast")
    class FollowUp {

        private CastSource.ResolutionCast followedBy(GameData.ResolutionCastFollowUp followUp) {
            return new CastSource.ResolutionCast(false, false, followUp);
        }

        private GameData.ResolutionCastFollowUp notCastTo(IfNotCast destination) {
            return GameData.ResolutionCastFollowUp.notCastTo(destination, player1.getId());
        }

        private PendingInteraction.LibrarySearch searchOf(List<Card> cards) {
            return new PendingInteraction.LibrarySearch(
                    LibrarySearchParams.builder(player1.getId(), cards).canFailToFind(true).build(), "Search", true);
        }

        @Test
        @DisplayName("A cast made while searching a library is followed by the search, without the card cast")
        void searchGoesOnWithoutTheCardCast() {
            Card shock = new Shock();
            Mountain mountain = new Mountain();
            harness.setLibrary(player1, List.of(shock, mountain));
            harness.addMana(player1, ManaColor.RED, 1);

            harness.inMutationScope(() -> session().castFromLibrary(gd, player1, player1.getId(), shock.getId(),
                    followedBy(GameData.ResolutionCastFollowUp.whileSearching(searchOf(List.of(shock, mountain)))), false));
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                    .containsExactly(mountain);
        }

        @Test
        @DisplayName("A cast not made while searching a library is followed by the search as it was")
        void searchGoesOnAsItWasWhenTheCastIsNotMade() {
            Card shock = new Shock();
            Mountain mountain = new Mountain();
            harness.setLibrary(player1, List.of(shock, mountain));
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            harness.inMutationScope(() -> session().castFromLibrary(gd, player1, player1.getId(), shock.getId(),
                    followedBy(GameData.ResolutionCastFollowUp.whileSearching(searchOf(List.of(shock, mountain)))), false));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock, mountain);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                    .containsExactly(shock, mountain);
        }

        @Test
        @DisplayName("A library card that isn't cast goes to the bottom of its library when the effect says so")
        void notCastLibraryCardGoesToTheBottom() {
            Card shock = new Shock();
            Mountain bottom = new Mountain();
            harness.setLibrary(player1, List.of(shock, new Mountain(), bottom));
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            harness.inMutationScope(() -> session().castFromLibrary(gd, player1, player1.getId(), shock.getId(),
                    followedBy(notCastTo(IfNotCast.LIBRARY_BOTTOM)), false));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(3).last().isSameAs(shock);
        }

        @Test
        @DisplayName("A library card that isn't cast is exiled when the effect says so")
        void notCastLibraryCardIsExiled() {
            Card shock = new Shock();
            harness.setLibrary(player1, List.of(shock, new Mountain()));
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            harness.inMutationScope(() -> session().castFromLibrary(gd, player1, player1.getId(), shock.getId(),
                    followedBy(notCastTo(IfNotCast.EXILED)), false));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(1).doesNotContain(shock);
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
            assertThat(gd.gameLog.getLast().plainText()).isEqualTo("Shock isn't cast. It is exiled.");
        }

        @Test
        @DisplayName("A library card that isn't cast stays where it was in the library when the effect puts it away itself")
        void notCastLibraryCardStaysInPlace() {
            Card shock = new Shock();
            Mountain above = new Mountain();
            Mountain below = new Mountain();
            harness.setLibrary(player1, List.of(above, shock, below));
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            harness.inMutationScope(() -> session().castFromLibrary(gd, player1, player1.getId(), shock.getId(),
                    followedBy(notCastTo(IfNotCast.STAYS_IN_LIBRARY)), false));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerDecks.get(player1.getId())).containsExactly(above, shock, below);
            assertThat(gd.gameLog.getLast().plainText())
                    .isEqualTo("Shock isn't cast. It stays in its owner's library.");
        }

        @Test
        @DisplayName("An exiled card that isn't cast is put into its owner's hand when the effect says so")
        void notCastExiledCardGoesToHand() {
            Card shock = exiled(new Shock());
            harness.setHand(player1, List.of());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, followedBy(notCastTo(IfNotCast.HAND)));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.findExiledCard(shock.getId())).isNull();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
        }

        @Test
        @DisplayName("Haste given until end of turn wears off as the turn ends")
        void hasteUntilEndOfTurnWearsOff() {
            Card bears = exiled(new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);

            cast(bears, followedBy(GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST
                    .withHaste(GameData.ResolutionCastFollowUp.Haste.UNTIL_END_OF_TURN)).forGeneric(0));
            harness.passBothPriorities();
            assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Grizzly Bears"), Keyword.HASTE)).isTrue();
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);
            harness.passBothPriorities();
            harness.passUntil(TurnStep.PRECOMBAT_MAIN);

            assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Grizzly Bears"), Keyword.HASTE)).isFalse();
        }

        @Test
        @DisplayName("Suspend's haste lasts past the turn while its caster controls the creature")
        void suspendHasteLastsWhileControlled() {
            Card bears = exiled(new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);

            cast(bears, followedBy(GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST
                    .withHaste(GameData.ResolutionCastFollowUp.Haste.UNTIL_CONTROL_IS_LOST)).forGeneric(0));
            harness.passBothPriorities();
            assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Grizzly Bears"), Keyword.HASTE)).isTrue();
            int turn = gd.turnNumber;
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);
            harness.passBothPriorities();
            harness.passUntil(TurnStep.PRECOMBAT_MAIN);

            assertThat(gd.turnNumber).isGreaterThan(turn);
            assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Grizzly Bears"), Keyword.HASTE)).isTrue();
        }

        @Test
        @DisplayName("A card exiled face down that isn't cast goes to its owner's hand unnamed in the log")
        void faceDownCardNotCastIsNotNamed() {
            Card shock = new Shock();
            harness.setExile(player1, List.of());
            gd.exiledCards.add(new ExiledCardEntry(shock, player1.getId(), null, true));
            harness.setHand(player1, List.of());
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            cast(shock, followedBy(notCastTo(IfNotCast.HAND)));
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
            assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("Shock"));
        }
    }

    @Nested
    @DisplayName("A split card")
    class SplitCards {

        private static final String WEAR = "Wear — Destroy target artifact";
        private static final String TEAR = "Tear — Destroy target enchantment";
        private static final String FUSE = "Fuse — Wear and then Tear";

        private final Card wearTear = new WearTear();

        private void artifactAndEnchantment() {
            harness.addToBattlefield(player2, new FountainOfYouth());
            harness.addToBattlefield(player2, new AngelicChorus());
        }

        private CastSource.ResolutionCast freeAs(SpellFace... faces) {
            return new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST,
                    EnumSet.of(faces[0], faces)).forGeneric(0);
        }

        @Test
        @DisplayName("Is cast as the half its caster chooses, and only that half is put onto the stack")
        void castAsTheChosenHalf() {
            exiled(wearTear);
            artifactAndEnchantment();
            UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");

            cast(wearTear, FOR_MANA_COST.forGeneric(0));

            // Fuse applies only to a cast from its caster's hand (CR 702.102a).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly(WEAR, TEAR);
            harness.handleListChoice(player1, TEAR);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactly(chorusId);
            harness.handlePermanentChosen(player1, chorusId);

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getCard().getName()).isEqualTo("Tear"));
        }

        @Test
        @DisplayName("Is offered only as the halves the effect lets it be cast as, each judged alone")
        void offeredOnlyAsAllowedHalves() {
            exiled(wearTear);
            artifactAndEnchantment();
            UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");

            cast(wearTear, freeAs(SpellFace.SECOND_HALF));

            // Tear, the only half allowed, is cast without a question (CR 709.3a).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactly(chorusId);
        }

        @Test
        @DisplayName("Cast for its mana cost, isn't offered as a half its caster's mana couldn't pay for")
        void unpayableHalfIsNotOffered() {
            exiled(wearTear);
            artifactAndEnchantment();
            UUID fountainId = harness.getPermanentId(player2, "Fountain of Youth");
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            cast(wearTear, FOR_MANA_COST);

            // Wear's {1}{R} can be paid, Tear's {W} can't (CR 601.2h): Wear is cast without a question.
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactly(fountainId);
        }

        @Test
        @DisplayName("Cast for a price, is offered as each half the price can be paid for, whatever the half's own cost")
        void pricedCastJudgesThePrice() {
            exiled(wearTear);
            artifactAndEnchantment();
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            cast(wearTear, FOR_MANA_COST.forGeneric(1));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly(WEAR, TEAR);
        }

        @Test
        @DisplayName("Isn't offered as a half that has no legal target")
        void halfWithoutTargetIsNotOffered() {
            exiled(wearTear);
            harness.addToBattlefield(player2, new AngelicChorus());

            cast(wearTear, FOR_MANA_COST.forGeneric(0));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactly(harness.getPermanentId(player2, "Angelic Chorus"));
        }

        @Test
        @DisplayName("Cast from its caster's own hand, may be cast with both halves fused")
        void fusedFromOwnHand() {
            harness.setHand(player1, List.of(wearTear));
            artifactAndEnchantment();

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), wearTear.getId(),
                    FOR_MANA_COST.forGeneric(0), false));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly(WEAR, TEAR, FUSE);
        }

        @Test
        @DisplayName("Cast as a half with a target in each of two groups, asks for the first group's target")
        void halfWithTwoTargetGroups() {
            Card thrashThreat = exiled(new ThrashThreat());
            Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new GrizzlyBears());

            cast(thrashThreat, freeAs(SpellFace.FIRST_HALF));

            // Thrash: "target creature you control deals damage ... to target creature or planeswalker you don't
            // control".
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactly(ownBears.getId());
        }
    }

    @Nested
    @DisplayName("Copies of cards cast during a resolution")
    class CopiesOfCards {

        private com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport copySupport() {
            return GameTestEngineContext.get().getBean(
                    com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport.class);
        }

        private void castCopy(Card copy, GameData.ResolutionCastFollowUp followUp, int genericCost) {
            harness.setExile(player1, List.of(copy));
            cast(copy, new CastSource.ResolutionCast(true, false, followUp).forGeneric(genericCost));
        }

        @Test
        @DisplayName("A copy whose cast isn't made ceases to exist, unless its effect may offer it again (CR 707.10a, 601.2)")
        void uncastCopyStaysOnlyForAnotherOffer() {
            harness.addToBattlefieldAndReturn(player1, new Mountain());
            Card copy = copySupport().createCardCopyToCast(new Shock());
            castCopy(copy, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST, 2);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);
            assertThat(gd.findExiledCard(copy.getId())).isNull();

            Card offeredAgain = copySupport().createCardCopyToCast(new Shock());
            castCopy(offeredAgain, GameData.ResolutionCastFollowUp.notCastTo(IfNotCast.STAYS_EXILED,
                    player1.getId()), 2);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);
            assertThat(gd.findExiledCard(offeredAgain.getId())).isNotNull();
        }

        @Test
        @DisplayName("A copy of a creature card is cast through the session as a copy, which resolves into a token")
        void creatureCardCopyIsCastAsACopy() {
            Card copy = copySupport().createCopyCard(new GrizzlyBears());

            castCopy(copy, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST, 0);

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getName()).isEqualTo("Grizzly Bears");
                assertThat(entry.isCopy()).isTrue();
            });
            harness.passBothPriorities();
            assertThat(findPermanent(player1, "Grizzly Bears").getCard().isToken()).isTrue();
        }

        @Test
        @DisplayName("A copy of a modal double-faced card asks which face it is cast as (CR 712.8b)")
        void modalDoubleFacedCardCopyAsksItsFace() {
            Card copy = copySupport().createCardCopyToCast(new ValkiGodOfLies());

            castCopy(copy, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST, 0);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Cast Valki, God of Lies", "Cast Tibalt, Cosmic Impostor");
        }
    }

    @Nested
    @DisplayName("Buyback")
    class Buyback {

        @org.junit.jupiter.api.BeforeEach
        void player1HasPriorityInTheirMainPhase() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
        }

        private void beginFromHand(Card card) {
            harness.setHand(player1, List.of(card));
            gs.beginCast(gd, player1, CastStart.fromHand(0));
        }

        @Test
        @DisplayName("A begun cast asks whether its buyback is paid; paid, the spell returns to its owner's hand")
        void paidBuybackReturnsTheSpellToHand() {
            Card whispers = new WhispersOfTheMuse();
            harness.setLibrary(player1, List.of(new Mountain()));
            harness.addMana(player1, ManaColor.BLUE, 6);

            beginFromHand(whispers);
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Pay the buyback cost ({5})", "Don't pay the buyback cost");
            harness.handleListChoice(player1, "Pay the buyback cost ({5})");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isBuyback()).isTrue());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();

            assertThat(gd.playerHands.get(player1.getId())).contains(whispers).hasSize(2);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(whispers);
        }

        @Test
        @DisplayName("Declined, its buyback isn't paid and the spell goes to its owner's graveyard")
        void declinedBuybackGoesToTheGraveyard() {
            Card whispers = new WhispersOfTheMuse();
            harness.setLibrary(player1, List.of(new Mountain()));
            harness.addMana(player1, ManaColor.BLUE, 6);

            beginFromHand(whispers);
            harness.handleListChoice(player1, "Don't pay the buyback cost");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isBuyback()).isFalse());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(5);
            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player1.getId())).contains(whispers);
        }

        @Test
        @DisplayName("A buyback its caster's mana can't pay beside the spell isn't offered")
        void unaffordableBuybackIsNotOffered() {
            Card whispers = new WhispersOfTheMuse();
            harness.setLibrary(player1, List.of(new Mountain()));
            harness.addMana(player1, ManaColor.BLUE, 5);

            beginFromHand(whispers);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isBuyback()).isFalse());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
        }

        @Test
        @DisplayName("A begun cast's buyback question names the cast's buyback step")
        void promptNamesTheBuybackStep() {
            harness.setLibrary(player1, List.of(new Mountain()));
            harness.addMana(player1, ManaColor.BLUE, 6);

            beginFromHand(new WhispersOfTheMuse());

            Object projected = GameTestEngineContext.get().getBean(InteractionPromptProjectionRegistry.class)
                    .project(gd, gd.interaction.activeInteraction(), player1.getId()).orElseThrow();
            assertThat(((InteractionPromptMessage) projected).cast().step()).isEqualTo("BUYBACK");
        }

        @Test
        @DisplayName("A sacrifice buyback is offered, and once paid the costs step asks which land is sacrificed")
        void sacrificeBuybackAsksItsLand() {
            Card reaping = new ReapingTheRewards();
            Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent kept = harness.addToBattlefieldAndReturn(player1, new Forest());
            harness.addMana(player1, ManaColor.WHITE, 1);

            beginFromHand(reaping);
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Pay the buyback cost (sacrifice a land)", "Don't pay the buyback cost");
            harness.handleListChoice(player1, "Pay the buyback cost (sacrifice a land)");
            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactlyInAnyOrder(sacrificed.getId(), kept.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(sacrificed.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isBuyback()).isTrue());
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(kept);
            harness.passBothPriorities();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(reaping);
        }

        @Test
        @DisplayName("A sacrifice buyback its caster has no land for isn't offered")
        void unpayableSacrificeBuybackIsNotOffered() {
            harness.addMana(player1, ManaColor.WHITE, 1);

            beginFromHand(new ReapingTheRewards());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isBuyback()).isFalse());
        }

        @Test
        @DisplayName("A discard buyback paid asks which two cards of the hand are discarded, the card cast aside")
        void discardBuybackAsksItsCards() {
            Card collusion = new DemonicCollusion();
            Card first = new Mountain();
            Card second = new Shock();
            Card kept = new Forest();
            harness.setHand(player1, List.of(first, collusion, second, kept));
            harness.addMana(player1, ManaColor.BLACK, 5);

            gs.beginCast(gd, player1, CastStart.fromHand(1));
            harness.handleListChoice(player1, "Pay the buyback cost (discard two cards)");
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.validCardIds()).containsExactly(first.getId(), second.getId(), kept.getId());
            harness.handleMultipleCardsChosen(player1, List.of(second.getId(), kept.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(collusion);
                assertThat(entry.isBuyback()).isTrue();
            });
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(second, kept);
        }

        @Test
        @DisplayName("A free cast an effect makes is offered the buyback too, and pays only the buyback")
        void freeCastPaysBuybackAlone() {
            Card whispers = exiled(new WhispersOfTheMuse());
            harness.addMana(player1, ManaColor.COLORLESS, 5);

            cast(whispers, FOR_MANA_COST.forGeneric(0));
            harness.handleListChoice(player1, "Pay the buyback cost ({5})");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isBuyback()).isTrue());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }
    }

    @Nested
    @DisplayName("Phyrexian mana")
    class PhyrexianMana {

        @org.junit.jupiter.api.BeforeEach
        void player1HasPriorityInTheirMainPhase() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
        }

        private void beginFromHand(Card card) {
            harness.setHand(player1, List.of(card));
            gs.beginCast(gd, player1, CastStart.fromHand(0));
        }

        @Test
        @DisplayName("A begun cast asks how many Phyrexian symbols to pay with life; each takes 2 life and no mana")
        void payingLifeForEverySymbol() {
            Card dismember = new Dismember();
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            beginFromHand(dismember);
            PendingInteraction.XValueChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
            assertThat(choice.minValue()).isZero();
            assertThat(choice.maxValue()).isEqualTo(2);
            Object projected = GameTestEngineContext.get().getBean(InteractionPromptProjectionRegistry.class)
                    .project(gd, choice, player1.getId()).orElseThrow();
            assertThat(((InteractionPromptMessage) projected).cast().step()).isEqualTo("PHYREXIAN");
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(dismember));
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(16);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Paying one symbol with life pays the other with its coloured mana")
        void payingLifeForOneSymbol() {
            Card dismember = new Dismember();
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLACK, 2);

            beginFromHand(dismember);
            harness.handleXValueChosen(player1, 1);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(dismember));
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Paying no symbol with life pays them all with mana, even when the mana could pay life instead")
        void payingNoLife() {
            Card dismember = new Dismember();
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLACK, 3);

            beginFromHand(dismember);
            harness.handleXValueChosen(player1, 0);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(dismember));
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Its caster's life caps the symbols offered: with 3 life, one (CR 119.4)")
        void lifeCapsTheSymbols() {
            harness.setLife(player1, 3);
            harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLACK, 3);

            beginFromHand(new Dismember());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isOne();
        }

        @Test
        @DisplayName("A caster with under 2 life isn't asked, and pays every symbol with mana")
        void underTwoLifeIsNotAsked() {
            Card dismember = new Dismember();
            harness.setLife(player1, 1);
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLACK, 3);

            beginFromHand(dismember);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(dismember));
            assertThat(gd.playerLifeTotals.get(player1.getId())).isOne();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast without paying its mana cost isn't asked about its Phyrexian symbols, and pays no life")
        void freeCastIsNotAsked() {
            Card dismember = exiled(new Dismember());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            cast(dismember, FOR_MANA_COST.forGeneric(0));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(dismember));
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("A cast an effect makes for the card's mana cost asks the Phyrexian symbols like a begun one")
        void resolutionCastForItsManaCostIsAsked() {
            Card dismember = exiled(new Dismember());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            cast(dismember, FOR_MANA_COST);
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(dismember));
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(16);
        }
    }

    @Nested
    @DisplayName("Casts a player begins")
    class PlayerBegunCasts {

        @org.junit.jupiter.api.BeforeEach
        void player1HasPriorityInTheirMainPhase() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
        }

        private void begin(CastStart start) {
            gs.beginCast(gd, player1, start);
        }

        private void beginFromHand(Card card) {
            harness.setHand(player1, List.of(card));
            begin(CastStart.fromHand(0));
        }

        private void cancel() {
            gs.cancelCast(gd, player1);
        }

        private com.github.laxika.magicalvibes.networking.model.CastInProgressView castShownTo(
                com.github.laxika.magicalvibes.model.Player player) {
            Object projected = GameTestEngineContext.get().getBean(InteractionPromptProjectionRegistry.class)
                    .project(gd, gd.interaction.activeInteraction(), player.getId()).orElseThrow();
            return ((InteractionPromptMessage) projected).cast();
        }

        private void assertNothingCastAndPriorityKept(Card card, int manaBefore) {
            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(manaBefore);
            assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player1.getId());
        }

        @Test
        @DisplayName("A targeted spell begun from hand asks its target, then is cast with it and paid for")
        void targetedSpellFromHand() {
            Card shock = new Shock();
            harness.addMana(player1, ManaColor.RED, 1);

            beginFromHand(shock);
            assertThat(gd.stack).isEmpty();
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getTargetId()).isEqualTo(player2.getId());
            });
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A modal spell begun from hand asks its mode, then the mode's target")
        void modalSpellFromHand() {
            Card abrade = new Abrade();
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addToBattlefieldAndReturn(player2, new Ornithopter());
            harness.addMana(player1, ManaColor.RED, 2);

            beginFromHand(abrade);
            assertThat(castShownTo(player1).step()).isEqualTo("MODES");
            assertThat(harness.optionLabels(player1)).contains("Abrade deals 3 damage to target creature");
            harness.handleListChoice(player1, "Abrade deals 3 damage to target creature");
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(abrade.getId());
                assertThat(entry.getTargetId()).isEqualTo(bears.getId());
            });
        }

        @Test
        @DisplayName("An X spell begun from hand asks its X up to what its caster's mana pays, and is cast with it")
        void xSpellFromHand() {
            Card blaze = new Blaze();
            harness.addMana(player1, ManaColor.RED, 4);

            beginFromHand(blaze);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(3);
            harness.handleXValueChosen(player1, 2);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(2));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isOne();
        }

        @Test
        @DisplayName("A spell whose target's mana value must equal X offers the targets the announced X allows")
        void targetJudgedByAnnouncedX() {
            Card melody = new EntrancingMelody();
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLUE, 6);

            beginFromHand(melody);
            harness.handleXValueChosen(player1, 4);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                    .containsExactly(giant.getId());
            harness.handlePermanentChosen(player1, giant.getId());
            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getXValue()).isEqualTo(4);
                assertThat(entry.getTargetId()).isEqualTo(giant.getId());
            });
        }

        @Test
        @DisplayName("Each target of a spell with two targets is asked as a step of its cast, which may be cancelled")
        void slotByslotTargetsAreCastSteps() {
            Card mutiny = new Mutiny();
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.RED, 1);

            beginFromHand(mutiny);
            assertThat(castShownTo(player1).step()).isEqualTo("TARGETS");
            harness.handlePermanentChosen(player1, giant.getId());
            assertThat(castShownTo(player1).step()).isEqualTo("TARGETS");
            assertThat(castShownTo(player1).cancellable()).isTrue();
            cancel();

            assertNothingCastAndPriorityKept(mutiny, 1);
        }

        @Test
        @DisplayName("A kicker spell begun from hand asks whether its kicker is paid, and a kicked one pays it")
        void kickerSpellFromHand() {
            Card burst = new BurstLightning();
            harness.addMana(player1, ManaColor.RED, 5);

            beginFromHand(burst);
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
            harness.handleListChoice(player1, "Pay the kicker cost ({4})");
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A discard cost of a card begun from hand discards the cards chosen, the card cast left aside")
        void discardCostFromHand() {
            Card reunion = new CatharticReunion();
            Card first = new Mountain();
            Card second = new Shock();
            Card kept = new Forest();
            harness.setHand(player1, List.of(first, reunion, second, kept));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain()));
            harness.addMana(player1, ManaColor.RED, 2);

            begin(CastStart.fromHand(1));
            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice.validCardIds()).containsExactly(first.getId(), second.getId(), kept.getId());
            harness.handleMultipleCardsChosen(player1, List.of(second.getId(), kept.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(reunion));
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(second, kept);
        }

        @Test
        @DisplayName("An adventurer card begun from hand asks which spell is cast, and casts the Adventure chosen")
        void adventureFaceFromHand() {
            Card giant = new BonecrusherGiant();
            harness.addMana(player1, ManaColor.RED, 2);

            beginFromHand(giant);
            assertThat(harness.optionLabels(player1)).containsExactly("Cast Bonecrusher Giant", "Cast Stomp");
            assertThat(castShownTo(player1).step()).isEqualTo("FACE");
            harness.handleListChoice(player1, "Cast Stomp");
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getName()).isEqualTo("Stomp");
                assertThat(entry.getTargetId()).isEqualTo(player2.getId());
            });
        }

        @Test
        @DisplayName("A face that can't be cast now isn't offered, so the other is cast unasked")
        void untimelyFaceIsNotOffered() {
            Card giant = new BonecrusherGiant();
            harness.addMana(player1, ManaColor.RED, 2);
            harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
            harness.clearPriorityPassed();

            beginFromHand(giant);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Stomp"));
        }

        @Test
        @DisplayName("A modal double-faced card begun from hand asks which face is cast, and casts the back face chosen")
        void modalDoubleFacedBackFaceFromHand() {
            Card celebrant = new FlamescrollCelebrant();
            harness.addMana(player1, ManaColor.WHITE, 2);

            beginFromHand(celebrant);
            assertThat(harness.optionLabels(player1))
                    .containsExactly("Cast Flamescroll Celebrant", "Cast Revel in Silence");
            harness.handleListChoice(player1, "Cast Revel in Silence");

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(celebrant.getId());
                assertThat(entry.getCard().getName()).isEqualTo("Revel in Silence");
            });
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A begun cast its caster can't pay and can't make mana for fails, the card staying where it was")
        void unpayableBegunCastFails() {
            Card thinkTwice = new ThinkTwice();
            harness.setGraveyard(player1, List.of(thinkTwice));

            assertThatThrownBy(() -> begin(CastStart.fromGraveyard(0))).isInstanceOf(IllegalStateException.class);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(thinkTwice);
            assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player1.getId());
        }

        @Test
        @DisplayName("A split card begun from hand asks which half is cast with its modes")
        void splitHalfFromHand() {
            Card fireIce = new FireIce();
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLUE, 2);

            beginFromHand(fireIce);
            String ice = harness.optionLabels(player1).stream().filter(label -> label.startsWith("Ice"))
                    .findFirst().orElseThrow();
            harness.handleListChoice(player1, ice);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(bears.getId()));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("An opponent's Teferi lets a split card's half be cast from hand when its player could cast a sorcery")
        void splitHalfFromHandAtSorceryTimingUnderTeferi() {
            Card fireIce = new FireIce();
            harness.addToBattlefield(player2, new TeferiMageOfZhalfir());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.addMana(player1, ManaColor.BLUE, 2);

            beginFromHand(fireIce);
            String ice = harness.optionLabels(player1).stream().filter(label -> label.startsWith("Ice"))
                    .findFirst().orElseThrow();
            harness.handleListChoice(player1, ice);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(bears.getId()));
        }

        @Test
        @DisplayName("An opponent's Teferi stops a split card's instant half being cast from hand during combat")
        void splitHalfFromHandOutsideSorceryTimingUnderTeferi() {
            Card fireIce = new FireIce();
            harness.addToBattlefield(player2, new TeferiMageOfZhalfir());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.addMana(player1, ManaColor.BLUE, 2);

            assertThatThrownBy(() -> beginFromHand(fireIce)).isInstanceOf(IllegalStateException.class);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(fireIce);
        }

        @Test
        @DisplayName("An opponent's Teferi stops a split card's half being cast while an effect resolves")
        void splitHalfDuringResolutionUnderTeferi() {
            harness.addToBattlefield(player2, new TeferiMageOfZhalfir());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            Card fireIce = exiled(new FireIce());
            harness.addMana(player1, ManaColor.BLUE, 2);

            cast(fireIce, FOR_MANA_COST);

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.stack).isEmpty();
            assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(fireIce);
        }

        @Test
        @DisplayName("A card begun from a graveyard by flashback is cast from there for its flashback cost")
        void flashbackFromGraveyard() {
            Card thinkTwice = new ThinkTwice();
            harness.setGraveyard(player1, List.of(thinkTwice));
            harness.addMana(player1, ManaColor.BLUE, 3);

            begin(CastStart.fromGraveyard(0));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(thinkTwice);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.GRAVEYARD);
            });
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A card begun from exile with a permission asks its target and is cast from exile")
        void fromExileWithPermission() {
            Card shock = exiled(new Shock());
            gd.grantExilePlayPermission(shock.getId(), player1.getId(),
                    com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT);
            harness.addMana(player1, ManaColor.RED, 1);

            begin(CastStart.fromExile(shock.getId()));
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(shock);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.EXILE);
            });
            assertThat(gd.findExiledCard(shock.getId())).isNull();
        }

        @Test
        @DisplayName("A commander begun from the command zone is cast from there, its tax paid (CR 903.8)")
        void fromCommandZone() {
            Card yargle = new YargleGluttonOfUrborg();
            gd.makeCommander(player1.getId(), yargle);
            gd.playerCommandZones.put(player1.getId(), new java.util.ArrayList<>(List.of(yargle)));
            gd.commanderTaxByCardId.put(yargle.getId(), 2);
            harness.addMana(player1, ManaColor.BLACK, 7);

            begin(CastStart.fromCommandZone(yargle.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(yargle);
                assertThat(entry.getSourceZone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.COMMAND);
            });
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.commanderTaxByCardId).containsEntry(yargle.getId(), 4);
        }

        @Test
        @DisplayName("Cancelled at its target step, the spell stays in hand, nothing paid, its caster keeping priority")
        void cancelAtTargets() {
            Card shock = new Shock();
            harness.addMana(player1, ManaColor.RED, 1);

            beginFromHand(shock);
            cancel();

            assertNothingCastAndPriorityKept(shock, 1);
        }

        @Test
        @DisplayName("Cancelled at its mode step, the spell stays in hand with nothing paid")
        void cancelAtModes() {
            Card abrade = new Abrade();
            harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addToBattlefieldAndReturn(player2, new Ornithopter());
            harness.addMana(player1, ManaColor.RED, 2);

            beginFromHand(abrade);
            assertThat(castShownTo(player1).step()).isEqualTo("MODES");
            cancel();

            assertNothingCastAndPriorityKept(abrade, 2);
        }

        @Test
        @DisplayName("Cancelled at its X step, the spell stays in hand with nothing paid")
        void cancelAtX() {
            Card blaze = new Blaze();
            harness.addMana(player1, ManaColor.RED, 4);

            beginFromHand(blaze);
            cancel();

            assertNothingCastAndPriorityKept(blaze, 4);
        }

        @Test
        @DisplayName("Cancelled at its face step, the card stays in hand with nothing paid")
        void cancelAtFace() {
            Card giant = new BonecrusherGiant();
            harness.addMana(player1, ManaColor.RED, 3);

            beginFromHand(giant);
            cancel();

            assertNothingCastAndPriorityKept(giant, 3);
        }

        @Test
        @DisplayName("Cancelled after a step was answered, nothing of the cast is kept and it may be begun again")
        void cancelAfterAnAnsweredStep() {
            Card blaze = new Blaze();
            harness.addMana(player1, ManaColor.RED, 4);

            beginFromHand(blaze);
            harness.handleXValueChosen(player1, 3);
            cancel();
            assertNothingCastAndPriorityKept(blaze, 4);

            begin(CastStart.fromHand(0));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();
        }

        @Test
        @DisplayName("Its caster's \"Don't cast it\" at the payment step leaves the card in hand with nothing paid")
        void dontPayLeavesCardInHand() {
            Card shock = new Shock();
            harness.addToBattlefieldAndReturn(player1, new Mountain());

            beginFromHand(shock);
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(harness.optionLabels(player1)).containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertNothingCastAndPriorityKept(shock, 0);
        }

        @Test
        @DisplayName("Paid at the payment step after tapping a land, the begun cast is made")
        void tapThenPay() {
            Card shock = new Shock();
            Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());

            beginFromHand(shock);
            harness.handlePermanentChosen(player1, player2.getId());
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
        }

        @Test
        @DisplayName("Cancel is refused when no cast of its sender is asking a question")
        void cancelWithoutACastIsRefused() {
            assertThatThrownBy(this::cancel).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("A begun cast's prompt names the spell, the step asked and that it may be cancelled")
        void promptNamesTheCast() {
            Card shock = new Shock();
            harness.addMana(player1, ManaColor.RED, 1);

            beginFromHand(shock);

            assertThat(castShownTo(player1)).satisfies(cast -> {
                assertThat(cast.card().id()).isEqualTo(shock.getId());
                assertThat(cast.card().name()).isEqualTo("Shock");
                assertThat(cast.step()).isEqualTo("TARGETS");
                assertThat(cast.cancellable()).isTrue();
            });
        }

        @Test
        @DisplayName("A prompt that asks nothing of a cast names no cast")
        void otherPromptNamesNoCast() {
            harness.setHand(player1, List.of(new Shock()));
            harness.inMutationScope(() -> gd.interaction.beginInteraction(
                    PendingInteraction.HandCardPick.fromOwnHand(player1.getId(), List.of(0), "Choose.", null)));

            assertThat(castShownTo(player1)).isNull();
        }

        @Test
        @DisplayName("A reconnecting caster is sent the cast step's prompt again, with the cast it asks about")
        void reconnectReplaysTheCast() {
            Card shock = new Shock();
            harness.addMana(player1, ManaColor.RED, 1);
            beginFromHand(shock);
            harness.clearMessages();

            GameTestEngineContext.get().getBean(com.github.laxika.magicalvibes.service.ReconnectionService.class)
                    .resendAwaitingInput(gd, player1.getId());

            assertThat(harness.getConn1().getMessagesContaining("\"type\":\"INTERACTION_PROMPT\""))
                    .singleElement().satisfies(message -> assertThat(message)
                            .contains("\"cast\":{").contains("\"step\":\"TARGETS\"")
                            .contains("\"cancellable\":true"));
            assertThat(harness.getConn2().getMessagesContaining("\"type\":\"INTERACTION_PROMPT\"")).isEmpty();
        }

        @Test
        @DisplayName("Cancelling a cast an effect lets its caster make declines it, and the effect's \"if you don't\" follows")
        void cancelOptionalResolutionCast() {
            Card shock = new Shock();
            harness.setLibrary(player1, List.of(shock, new Mountain()));

            harness.inMutationScope(() -> session().castFromLibrary(gd, player1, player1.getId(), shock.getId(),
                    new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                            IfNotCast.LIBRARY_BOTTOM, player1.getId())), false));
            cancel();

            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(2).last().isSameAs(shock);
        }

        @Test
        @DisplayName("Cancelling a cast that asks for its graveyard targets leaves the card in hand and nothing paid")
        void cancelAtGraveyardTargets() {
            harness.setGraveyard(player1, List.of(new GrizzlyBears()));
            harness.setHand(player1, List.of(new MorbidPlunder()));
            harness.addMana(player1, ManaColor.BLACK, 3);
            begin(CastStart.fromHand(0));
            assertThat(castShownTo(player1).step()).isEqualTo(StoppedCastQuestion.GRAVEYARD_TARGETS);
            assertThat(castShownTo(player1).cancellable()).isTrue();

            cancel();

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).singleElement().isInstanceOf(MorbidPlunder.class);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("After a cast cancelled at its graveyard targets, the cards the next cast exiles for its cost are that cost's alone")
        void costCardsAfterACancelledGraveyardTargetsQuestion() {
            Card first = new GrizzlyBears();
            Card second = new GrizzlyBears();
            Card cruise = new TreasureCruise();
            harness.setGraveyard(player1, List.of(first, second));
            harness.setHand(player1, List.of(new MorbidPlunder(), cruise));
            harness.addMana(player1, ManaColor.BLACK, 3);
            harness.addMana(player1, ManaColor.BLUE, 3);
            begin(CastStart.fromHand(0));
            cancel();

            begin(CastStart.fromHand(1));
            assertThat(castShownTo(player1).step()).isEqualTo("DELVE");
            harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(cruise));
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).singleElement().isInstanceOf(MorbidPlunder.class);
        }

        @Test
        @DisplayName("After a cast cancelled at its delve question, the next cast's graveyard targets are its targets, not exiled")
        void graveyardTargetsAfterACancelledCostCardsQuestion() {
            Card bears = new GrizzlyBears();
            Card plunder = new MorbidPlunder();
            harness.setGraveyard(player1, List.of(bears, new Mountain()));
            harness.setHand(player1, List.of(new TreasureCruise(), plunder));
            harness.addMana(player1, ManaColor.BLACK, 3);
            harness.addMana(player1, ManaColor.BLUE, 3);
            begin(CastStart.fromHand(0));
            assertThat(castShownTo(player1).step()).isEqualTo("DELVE");
            cancel();

            begin(CastStart.fromHand(1));
            assertThat(castShownTo(player1).step()).isEqualTo(StoppedCastQuestion.GRAVEYARD_TARGETS);
            harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(plunder);
                assertThat(entry.getTargetCardIds()).containsExactly(bears.getId());
            });
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears).hasSize(2);
        }

        @Test
        @DisplayName("After a cast cancelled at its graveyard targets, the same spell cast again is asked anew")
        void sameSpellAgainAfterACancelledGraveyardTargetsQuestion() {
            Card first = new GrizzlyBears();
            Card second = new HillGiant();
            Card plunder = new MorbidPlunder();
            harness.setGraveyard(player1, List.of(first));
            harness.setHand(player1, List.of(plunder));
            harness.addMana(player1, ManaColor.BLACK, 3);
            begin(CastStart.fromHand(0));
            cancel();
            harness.setGraveyard(player1, List.of(second));

            begin(CastStart.fromHand(0));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                    .containsExactly(second.getId());
            harness.handleMultipleCardsChosen(player1, List.of(second.getId()));

            assertThat(gd.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getTargetCardIds()).containsExactly(second.getId()));
        }

        @Test
        @DisplayName("Cancelling a cast an effect lets its caster make at its graveyard targets declines it, and the \"if you don't\" follows")
        void cancelResolutionCastAtGraveyardTargets() {
            Card plunder = new MorbidPlunder();
            harness.setGraveyard(player1, List.of(new GrizzlyBears()));
            harness.setLibrary(player1, List.of(plunder, new Mountain()));

            harness.inMutationScope(() -> session().castFromLibrary(gd, player1, player1.getId(), plunder.getId(),
                    new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                            IfNotCast.LIBRARY_BOTTOM, player1.getId())), false));
            assertThat(castShownTo(player1).step()).isEqualTo(StoppedCastQuestion.GRAVEYARD_TARGETS);
            cancel();

            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(2).last().isSameAs(plunder);
        }

        @Test
        @DisplayName("Answering the graveyard targets of a cast in a copy of the game leaves the question open in the game")
        void answeringInACopyLeavesTheQuestionOpen() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears));
            harness.setHand(player1, List.of(new MorbidPlunder()));
            harness.addMana(player1, ManaColor.BLACK, 3);
            begin(CastStart.fromHand(0));
            PendingInteraction asked = gd.interaction.activeInteraction();

            GameData copy = gd.simulationCopy();
            gs.handleInteractionAnswer(copy, player1, new InteractionAnswer.CardsChosen(List.of(bears.getId())));

            assertThat(copy.stack).singleElement().satisfies(entry ->
                    assertThat(entry.getTargetCardIds()).containsExactly(bears.getId()));
            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.activeInteraction()).isSameAs(asked);
            cancel();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("A cast an effect makes its caster make if able can't be cancelled, and its prompt says so")
        void mustCastCantBeCancelled() {
            Card shock = new Shock();
            harness.setHand(player1, List.of(shock));
            harness.addMana(player1, ManaColor.RED, 1);

            harness.inMutationScope(() -> session().castFromHand(gd, player1, player1.getId(), shock.getId(),
                    FOR_MANA_COST.castIfAble(), false));

            assertThat(castShownTo(player1).cancellable()).isFalse();
            assertThatThrownBy(this::cancel).isInstanceOf(IllegalStateException.class);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        }
    }

    @Nested
    @DisplayName("Assist kicker")
    class AssistKicker {

        private void begin() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.setHand(player1, List.of(new AllStarKicker()));
            gs.beginCast(gd, player1, CastStart.fromHand(0));
        }

        @Test
        @DisplayName("The kicker is offered when another player's mana could pay it, and that player is asked for it")
        void kickerAnotherPlayerCouldPayIsOffered() {
            harness.addMana(player1, ManaColor.RED, 2);
            harness.addMana(player2, ManaColor.COLORLESS, 3);

            begin();
            harness.handleListChoice(player1, "Pay the kicker cost ({3})");
            assertThat(harness.optionLabels(player1)).containsExactly("Nobody", "Bob");
            harness.handleListChoice(player1, "Bob");
            assertThatThrownBy(() -> GameTestEngineContext.get().getBean(CastSessionService.class)
                    .cancel(gd, player2)).isInstanceOf(IllegalStateException.class);
            harness.handleListChoice(player2, "Pay {3}");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
            assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A caster who asks nobody pays the whole kicker cost")
        void nobodyHelps() {
            harness.addMana(player1, ManaColor.RED, 5);

            begin();
            harness.handleListChoice(player1, "Pay the kicker cost ({3})");
            harness.handleListChoice(player1, "Nobody");

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("The kicker isn't offered when no player's mana could pay it")
        void kickerNobodyCouldPayIsNotOffered() {
            harness.addMana(player1, ManaColor.RED, 2);
            harness.addMana(player2, ManaColor.COLORLESS, 2);

            begin();

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isFalse());
        }
    }
}
