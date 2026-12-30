package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.s.SilvergillAdept;
import com.github.laxika.magicalvibes.cards.s.SilvergillMentor;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.d.DeepAnalysis;
import com.github.laxika.magicalvibes.cards.d.DemonOfFatesDesign;
import com.github.laxika.magicalvibes.cards.d.DoomsdayConfluence;
import com.github.laxika.magicalvibes.cards.e.EfficientConstruction;
import com.github.laxika.magicalvibes.cards.g.GrizzledOutrider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JungleDelver;
import com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.n.NyxbornRollicker;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.SawItComing;
import com.github.laxika.magicalvibes.cards.s.Shriekmaw;
import com.github.laxika.magicalvibes.cards.g.GitaxianProbe;
import com.github.laxika.magicalvibes.cards.u.UrzaLordHighArtificer;
import com.github.laxika.magicalvibes.cards.w.WhispersOfTheMuse;
import com.github.laxika.magicalvibes.cards.f.FelhideBrawler;
import com.github.laxika.magicalvibes.cards.r.Ragemonger;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ModeEncodings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Trinisphere.class, CrazedGoblin.class, DarksteelIngot.class, Ragemonger.class,
        FelhideBrawler.class, DeepAnalysis.class, WhispersOfTheMuse.class, GitaxianProbe.class, FountainOfYouth.class, ThievingSkydiver.class, TearAsunder.class, UrzaLordHighArtificer.class})
class TrinisphereTest extends BaseCardTest {

    @Test
    @DisplayName("Untapped Trinisphere makes a one-mana spell cost three")
    void untappedTrinisphereMakesCheapSpellCostThree() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.castFromHand(player1, new CrazedGoblin(), "{2}{R}");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Trinisphere does not increase a spell that already costs three mana")
    void doesNotIncreaseThreeManaSpell() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.castFromHand(player1, new DarksteelIngot(), "{3}");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Tapped Trinisphere does not increase spell costs")
    void tappedTrinisphereDoesNotIncreaseSpellCosts() {
        var trinisphere = harness.addToBattlefieldAndReturn(player1, new Trinisphere());
        trinisphere.tap();
        harness.castFromHand(player1, new CrazedGoblin(), "{R}");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Trinisphere affects spells cast by either player")
    void affectsSpellsCastByOpponent() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new CrazedGoblin(), "{2}{R}");

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({Ragemonger.class, FelhideBrawler.class})
    @DisplayName("Trinisphere still raises a spell after a colored mana reduction")
    void coloredManaReductionStillMeetsMinimum() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.addToBattlefield(player1, new Ragemonger());

        assertThatThrownBy(() -> harness.castFromHand(player1, new FelhideBrawler(), "{2}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({NyxbornRollicker.class, FelhideBrawler.class})
    @DisplayName("A bestow cost of two mana costs three")
    void bestowCostMeetsTheMinimum() {
        harness.addToBattlefield(player2, new Trinisphere());
        Permanent host = harness.addToBattlefieldAndReturn(player1, new FelhideBrawler());
        harness.setHand(player1, List.of(new NyxbornRollicker()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.ensurePriority(player1);

        assertThat(harness.publishedGameState(player1).playableCardIndices()).isEmpty();
        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, host.getId()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Not enough mana");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castWithAlternateCost(player1, 0, host.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(3);
    }

    @Test
    @DisplayName("Multiple untapped Trinispheres do not raise the minimum above three")
    void multipleTrinispheresDoNotStack() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.addToBattlefield(player2, new Trinisphere());

        harness.castFromHand(player1, new CrazedGoblin(), "{2}{R}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Additional generic mana imposed by Trinisphere may be paid with any color")
    void minimumMayBePaidWithColoredMana() {
        harness.addToBattlefield(player1, new Trinisphere());

        harness.castFromHand(player1, new CrazedGoblin(), "{U}{U}{R}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Trinisphere prevents a cheap spell being cast with only its printed cost")
    void cannotCastWithOnlyPrintedManaCost() {
        harness.addToBattlefield(player1, new Trinisphere());

        assertThatThrownBy(() -> harness.castFromHand(player1, new CrazedGoblin(), "{R}"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Crazed Goblin");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Trinisphere raises Deep Analysis's flashback mana cost to three")
    void minimumUsesFlashbackCostInsteadOfPrintedCost() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.setGraveyard(player1, List.of(new DeepAnalysis()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFlashback(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player1, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Trinisphere includes buyback mana when determining the total cost")
    void buybackManaCountsTowardMinimum() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.setHand(player1, List.of(new WhispersOfTheMuse()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castInstantWithBuyback(player1, 0, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Phyrexian mana paid with life does not count toward Trinisphere's minimum")
    void phyrexianLifePaymentStillRequiresThreeMana() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.setHand(player1, List.of(new GitaxianProbe()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castSorcery(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The mana of a kicker counts toward the three")
    void kickerManaCountsTowardMinimum() {
        harness.addToBattlefield(player1, new Trinisphere());
        harness.setHand(player1, List.of(new TearAsunder()));
        // {1}{G} with kicker {1}{B}.
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedInstant(player1, 0, harness.getPermanentId(player1, "Trinisphere"));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The mana of a kicker with {X} counts toward the three")
    void kickerXCountsTowardMinimum() {
        var trinisphere = harness.addToBattlefieldAndReturn(player1, new Trinisphere());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new ThievingSkydiver()));
        // {1}{U} with kicker {X}, X = 1.
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);

        harness.castKickedCreatureForX(player1, 0, 1, target.getId());

        assertThat(trinisphere.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Tapping Trinisphere for mana while paying doesn't lower the locked-in cost")
    void tappingForManaKeepsLockedInCost() {
        Permanent trinisphere = harness.addToBattlefieldAndReturn(player1, new Trinisphere());
        addCreatureReady(player1, new UrzaLordHighArtificer());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new CrazedGoblin()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).openSteps(EnumSet.of(CastStep.PAYMENT)).build());
        harness.activateAbility(player1, 1, 0, null, null);
        assertThat(trinisphere.isTapped()).isTrue();
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({SilvergillMentor.class})
    @DisplayName("The mana paid instead of beholding counts toward the three")
    void manaPaidInsteadOfBeholdingCountsTowardMinimum() {
        harness.addToBattlefield(player2, new Trinisphere());

        // {1}{U} and the {2} for beholding nothing are four mana already.
        harness.setHand(player1, List.of(new SilvergillMentor()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.ensurePriority(player1);
        gs.beginCast(gd, player1, CastStart.fromHand(0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({SilvergillMentor.class})
    @DisplayName("Beholding a card adds no mana, so a two-mana spell still costs three")
    void beheldSpellStillCostsThree() {
        SilvergillMentor beheld = new SilvergillMentor();
        harness.addToBattlefield(player2, new Trinisphere());
        harness.setHand(player1, List.of(new SilvergillMentor(), beheld));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreatureWithBeholdHandCard(player1, 0, 1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({SilvergillAdept.class})
    @DisplayName("The mana side of a reveal or pay cost counts toward the three")
    void manaSideOfRevealCostCountsTowardMinimum() {
        harness.addToBattlefield(player2, new Trinisphere());

        harness.setHand(player1, List.of(new SilvergillAdept()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.ensurePriority(player1);
        gs.beginCast(gd, player1, CastStart.fromHand(0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Nested
    @DisplayName("Announcing X")
    class AnnouncingX {

        /** The greatest X the prompt for X offers {@code player1} once {@code request} is cast. */
        private int greatestXOffered(CastRequest.Builder request) {
            harness.ensurePriority(player1);
            gs.playCard(gd, player1, request.openSteps(EnumSet.of(CastStep.X, CastStep.TARGETS)).build());
            return gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue();
        }

        @Test
        @CardUsed({Blaze.class})
        @DisplayName("X may be as much as the mana pays for once the total cost reaches three")
        void xIsNotHeldToTheMinimumOfASmallerX() {
            harness.addToBattlefield(player2, new Trinisphere());
            harness.setHand(player1, List.of(new Blaze()));
            harness.addMana(player1, ManaColor.RED, 5);

            assertThat(greatestXOffered(CastRequest.forCard(0))).isEqualTo(4);
            harness.handleXValueChosen(player1, 4);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(4));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @CardUsed({DoomsdayConfluence.class})
        @DisplayName("A spell that chooses X modes can announce as many as its {X}{X} is payable for")
        void chooseXModes() {
            harness.addToBattlefield(player2, new Trinisphere());
            harness.setHand(player1, List.of(new DoomsdayConfluence()));
            harness.addMana(player1, ManaColor.BLACK, 5);
            int modes = ModeEncodings.repeatedUpTo(Integer.MAX_VALUE, 3, 1, 1);

            assertThat(greatestXOffered(CastRequest.forCard(0).xValue(modes))).isEqualTo(2);
            harness.handleXValueChosen(player1, 2);

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            harness.passBothPriorities();
            assertThat(countPermanents(player1, "Dalek")).isEqualTo(2);
        }

        @Test
        @DisplayName("The X of a kicker counts toward the three")
        void kickerX() {
            harness.addToBattlefield(player2, new Trinisphere());
            harness.addToBattlefield(player2, new FountainOfYouth());
            harness.setHand(player1, List.of(new ThievingSkydiver()));
            harness.addMana(player1, ManaColor.BLUE, 4);

            assertThat(greatestXOffered(CastRequest.forCard(0).kicked(true))).isEqualTo(2);
            harness.handleXValueChosen(player1, 2);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }
    }

    @Nested
    @DisplayName("A cast paying something other than the mana cost")
    class OtherCosts {

        @Test
        @CardUsed({Shriekmaw.class, GrizzlyBears.class})
        @DisplayName("A two-mana evoke cost costs three")
        void evokeCostRaisedToThree() {
            harness.addToBattlefield(player2, new Trinisphere());
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new Shriekmaw()));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            UUID bears = harness.getPermanentId(player2, "Grizzly Bears");

            assertThatThrownBy(() -> harness.castCreatureWithEvoke(player1, 0, bears))
                    .isInstanceOf(IllegalStateException.class);

            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.castCreatureWithEvoke(player1, 0, bears);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @CardUsed({Omniscience.class})
        @DisplayName("A spell cast without paying its mana cost costs three")
        void freeCastCostsThree() {
            harness.addToBattlefield(player1, new Trinisphere());
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new CrazedGoblin()));
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            assertThatThrownBy(() -> harness.castCreature(player1, 0))
                    .isInstanceOf(IllegalStateException.class);

            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.castCreature(player1, 0);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @CardUsed({BloodbraidElf.class, Pyroclasm.class})
        @DisplayName("A cascade hit cast without paying its mana cost costs three")
        void cascadeHitCostsThree() {
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.forceActivePlayer(player1);
            harness.addToBattlefield(player2, new Trinisphere());
            Pyroclasm hit = new Pyroclasm();
            harness.setLibrary(player1, List.of(hit));

            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            harness.addMana(player1, ManaColor.RED, 3);
            harness.passBothPriorities();
            gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

            assertThat(gd.stack).anyMatch(entry -> entry.getCard() == hit);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @CardUsed({DemonOfFatesDesign.class, EfficientConstruction.class})
        @DisplayName("An enchantment cast for Demon of Fate's Design's life costs three mana too")
        void permanentsLifeAlternativeCostsThree() {
            harness.setLife(player1, 20);
            harness.addToBattlefield(player2, new Trinisphere());
            harness.addToBattlefield(player1, new DemonOfFatesDesign());
            harness.setHand(player1, List.of(new EfficientConstruction()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            String demonsLife = harness.permanentAlternativeCostId(player1, "Demon of Fate's Design");

            assertThatThrownBy(() -> harness.castNaming(demonsLife, () -> harness.castEnchantment(player1, 0)))
                    .isInstanceOf(IllegalStateException.class);

            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.castNaming(demonsLife, () -> harness.castEnchantment(player1, 0));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.getLife(player1.getId())).isEqualTo(16);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @CardUsed({SawItComing.class, GrizzledOutrider.class})
        @DisplayName("A two-mana foretell cost costs three")
        void foretellCostRaisedToThree() {
            SawItComing spell = new SawItComing();
            harness.setHand(player1, List.of(spell));
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.foretell(player1, 0);
            harness.addToBattlefield(player2, new Trinisphere());
            gd.turnNumber++;
            harness.forceActivePlayer(player2);
            GrizzledOutrider creature = new GrizzledOutrider();
            harness.castFromHand(player2, creature, "{4}{G}");
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThatThrownBy(() -> harness.castFromExile(player1, spell.getId(), creature.getId()))
                    .isInstanceOf(IllegalStateException.class);

            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.castFromExile(player1, spell.getId(), creature.getId());

            assertThat(gd.stack).anyMatch(entry -> entry.getCard() == spell);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @CardUsed({KopalaWardenOfWaves.class, JungleDelver.class, LightningBolt.class})
        @DisplayName("A chosen target's tax counts toward the three rather than being added on top")
        void targetTaxCountsTowardTheMinimum() {
            harness.addToBattlefield(player2, new Trinisphere());
            harness.addToBattlefield(player1, new KopalaWardenOfWaves());
            harness.addToBattlefield(player1, new JungleDelver());
            harness.setHand(player2, List.of(new LightningBolt()));
            harness.addMana(player2, ManaColor.RED, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 2);

            harness.castInstant(player2, 0, harness.getPermanentId(player1, "Jungle Delver"));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        }
    }
}
