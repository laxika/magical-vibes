package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.cards.c.ConspiracyUnraveler;
import com.github.laxika.magicalvibes.cards.d.DailyBugleReporters;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.d.DreamHalls;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HenzieToolboxTorre;
import com.github.laxika.magicalvibes.cards.p.PeterParker;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SteelGolem;
import com.github.laxika.magicalvibes.cards.t.TeachByExample;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.model.AlternativeCostView;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.service.GameViewProjectionFactory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ExtusOriqOverlord.class, GrizzlyBears.class, Shock.class})
class ExtusOriqOverlordTest extends BaseCardTest {

    @Test
    @CardUsed({EagerFirstYear.class})
    @DisplayName("The front face has no cost a sacrifice could reduce, so a cast naming one is refused")
    void frontFaceCannotSacrificeCreaturesToReduceItsCost() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new EagerFirstYear());
        harness.setHand(player1, List.of(new ExtusOriqOverlord()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 1, new int[]{0}, List.of(creature.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost ADDITIONAL 0 to pay");
        harness.assertOnBattlefield(player1, "Eager First-Year");
        harness.assertInHand(player1, "Extus, Oriq Overlord");
    }

    @Test
    @CardUsed({EagerFirstYear.class})
    void discountedBackFaceIsOfferedAsPlayable() {
        harness.addToBattlefield(player1, new EagerFirstYear());
        harness.addToBattlefield(player1, new EagerFirstYear());
        harness.addToBattlefield(player1, new EagerFirstYear());
        harness.setHand(player1, List.of(new ExtusOriqOverlord()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);
    }

    @Test
    void magecraftCannotReturnLegendaryCreaturesOrInstants() {
        harness.addToBattlefield(player1, new ExtusOriqOverlord());
        harness.setGraveyard(player1, List.of(new ExtusOriqOverlord(), new Shock()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertInGraveyard(player1, "Extus, Oriq Overlord");
        harness.assertNotInHand(player1, "Extus, Oriq Overlord");
        harness.assertNotInHand(player1, "Shock");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({EagerFirstYear.class})
    void opponentsInstantDoesNotTriggerMagecraft() {
        harness.addToBattlefield(player1, new ExtusOriqOverlord());
        harness.setGraveyard(player1, List.of(new EagerFirstYear()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertInGraveyard(player1, "Eager First-Year");
        harness.assertNotInHand(player1, "Eager First-Year");
    }

    @Test
    @CardUsed({EagerFirstYear.class, TeachByExample.class})
    void copyingSorceryTriggersMagecraftSeparatelyFromCastingIt() {
        harness.addToBattlefield(player1, new ExtusOriqOverlord());
        harness.setHand(player1, List.of(new TeachByExample(), new ExtusOriqOverlord()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0);
        EagerFirstYear first = new EagerFirstYear();
        EagerFirstYear second = new EagerFirstYear();
        harness.setGraveyard(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).contains(first, second);
        harness.assertNotInGraveyard(player1, "Eager First-Year");
        assertThat(countPermanents(player1, "Avatar")).isEqualTo(2);
    }

    @Test
    void backFaceCreatesTokenWhenOpponentHasNoCreaturesAndNoCostsAreSacrificed() {
        harness.setHand(player1, List.of(new ExtusOriqOverlord()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Avatar");
        harness.assertNotOnBattlefield(player1, "Extus, Oriq Overlord");
        harness.assertInGraveyard(player1, "Extus, Oriq Overlord");
    }

    @Test
    @CardUsed({EagerFirstYear.class})
    void threeSacrificesReduceBackFaceToItsColoredManaCost() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new EagerFirstYear());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new EagerFirstYear());
        Permanent third = harness.addToBattlefieldAndReturn(player1, new EagerFirstYear());
        harness.setHand(player1, List.of(new ExtusOriqOverlord()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castModalSorceryWithModesAndSacrifices(player1, 0, 1, 1, new int[]{1},
                List.of(first.getId(), second.getId(), third.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Eager First-Year");
        harness.assertOnBattlefield(player1, "Avatar");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(first.getCard(), second.getCard(), third.getCard());
    }

    @Test
    @CardUsed({EagerFirstYear.class})
    void castingSorceryTriggersMagecraft() {
        harness.addToBattlefield(player1, new ExtusOriqOverlord());
        EagerFirstYear target = new EagerFirstYear();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new ExtusOriqOverlord()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        resolveAllTriggers();

        harness.assertInHand(player1, "Eager First-Year");
        harness.assertNotInGraveyard(player1, "Eager First-Year");
        harness.assertOnBattlefield(player1, "Avatar");
    }

    @Test
    @CardUsed({EagerFirstYear.class})
    void magecraftCannotReturnOpponentsCreature() {
        harness.addToBattlefield(player1, new ExtusOriqOverlord());
        harness.setGraveyard(player2, List.of(new EagerFirstYear()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertInGraveyard(player2, "Eager First-Year");
        harness.assertNotInHand(player1, "Eager First-Year");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void extusDealsBothFirstStrikeAndRegularCombatDamage() {
        addCreatureReady(player1, new ExtusOriqOverlord());

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Magecraft returns a nonlegendary creature card from the graveyard to hand")
    void magecraftReturnsNonlegendaryCreatureToHand() {
        harness.addToBattlefield(player1, new ExtusOriqOverlord());
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Awaken the Blood Avatar sacrifices an opponent creature and creates the attacking Avatar token")
    void awakenTheBloodAvatarCreatesAvatarToken() {
        Permanent sacrificedForCost = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ExtusOriqOverlord()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castModalSorceryWithModesAndSacrifices(
                player1, 0, 1, 1, new int[]{1}, List.of(sacrificedForCost.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Avatar");
        int lifeBefore = gd.getLife(player2.getId());

        declareAttackers(List.of(0));
        resolveCombat();
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore - 6);
    }

    @Nested
    @DisplayName("Alternative costs a permanent grants are judged by the face being cast")
    class GrantedAlternativeCostsByFace {

        @Test
        @CardUsed({PeterParker.class, DailyBugleReporters.class})
        @DisplayName("Amazing Spider-Man's web-slinging casts the legendary front face")
        void webSlingingCastsTheLegendaryFrontFace() {
            Permanent tapped = setUpWebSlinging();

            harness.castForAlternativeCost(player1, 0, HandAlternativeCost.Source.GRANTED_WEB_SLINGING.id(),
                    List.of(tapped.getId()));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Extus, Oriq Overlord");
            harness.assertInHand(player1, "Daily Bugle Reporters");
        }

        @Test
        @CardUsed({PeterParker.class, DailyBugleReporters.class})
        @DisplayName("Amazing Spider-Man's web-slinging can't cast the nonlegendary back face")
        void webSlingingCannotCastTheNonlegendaryBackFace() {
            Permanent tapped = setUpWebSlinging();

            assertThatThrownBy(() -> castBackFaceFor(HandAlternativeCost.Source.GRANTED_WEB_SLINGING.id(),
                    List.of(tapped.getId())))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
            harness.assertInHand(player1, "Extus, Oriq Overlord");
            harness.assertOnBattlefield(player1, "Daily Bugle Reporters");
        }

        @Test
        @CardUsed({HenzieToolboxTorre.class})
        @DisplayName("Henzie's blitz for creature spells can't cast the sorcery back face")
        void grantedBlitzCannotCastTheSorceryBackFace() {
            harness.addToBattlefield(player1, new HenzieToolboxTorre());
            harness.setHand(player1, List.of(new ExtusOriqOverlord()));
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.BLACK, 2);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThatThrownBy(() -> castBackFaceFor(HandAlternativeCost.Source.GRANTED_BLITZ.id(), List.of()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
            harness.assertInHand(player1, "Extus, Oriq Overlord");
        }

        @Test
        @CardUsed({DreamHalls.class})
        @DisplayName("Dream Halls casts the black and red back face by discarding a red card")
        void dreamHallsCastsTheBackFaceByDiscardingARedCard() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock()));
            harness.ensurePriority(player1);

            harness.castNaming(HandAlternativeCost.Source.GRANTED_DISCARD.id(),
                    () -> harness.playCardWithAlternativeCostDiscard(player1, 0, 1, null, false, null, null, 1));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Awaken the Blood Avatar");
            harness.assertInGraveyard(player1, "Shock");
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @CardUsed({DreamHalls.class})
        @DisplayName("Dream Halls can't cast the white and black front face by discarding a red card")
        void dreamHallsCannotCastTheFrontFaceByDiscardingARedCard() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock()));
            harness.ensurePriority(player1);

            assertThatThrownBy(() -> harness.castNaming(HandAlternativeCost.Source.GRANTED_DISCARD.id(),
                    () -> harness.playCardWithAlternativeCostDiscard(player1, 0, 0, null, false, null, null, 1)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
            harness.assertInHand(player1, "Shock");
        }

        @Test
        @CardUsed({DreamHalls.class})
        @DisplayName("A card only the back face's Dream Halls discard can pay for is offered as playable")
        void backFaceOnlyDiscardIsOfferedAsPlayable() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock()));

            assertThat(harness.getGameActionAvailabilityService()
                    .getPlayableCardIndices(gd, player1.getId())).contains(0);
        }

        @Test
        @CardUsed({DreamHalls.class})
        @DisplayName("The hand view offers the discard only the back face can pay for")
        void handViewOffersTheBackFaceOnlyDiscard() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock()));

            assertThat(handView(0).alternativeCosts()).extracting(AlternativeCostView::id)
                    .containsExactly(HandAlternativeCost.Source.GRANTED_DISCARD.id());
        }

        @Test
        @CardUsed({PeterParker.class, DailyBugleReporters.class})
        @DisplayName("The hand view offers the web-slinging only the front face has")
        void handViewOffersTheFrontFaceOnlyWebSlinging() {
            setUpWebSlinging();

            assertThat(handView(0).alternativeCosts()).extracting(AlternativeCostView::id)
                    .containsExactly(HandAlternativeCost.Source.GRANTED_WEB_SLINGING.id());
        }

        @Test
        @CardUsed({DreamHalls.class})
        @DisplayName("The hand view tags the discard only the back face can pay for with the back face alone")
        void handViewTagsTheBackFaceOnlyDiscardWithTheBackFace() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock()));

            assertThat(handView(0).alternativeCosts()).extracting(AlternativeCostView::faces)
                    .containsExactly(List.of(1));
        }

        @Test
        @CardUsed({PeterParker.class, DailyBugleReporters.class})
        @DisplayName("The hand view tags the web-slinging only the front face has with the front face alone")
        void handViewTagsTheFrontFaceOnlyWebSlingingWithTheFrontFace() {
            setUpWebSlinging();

            assertThat(handView(0).alternativeCosts()).extracting(AlternativeCostView::faces)
                    .containsExactly(List.of(0));
        }

        @Test
        @CardUsed({DreamHalls.class, DarkRitual.class})
        @DisplayName("The hand view tags a discard both faces can pay for with both faces")
        void handViewTagsADiscardBothFacesCanPayForWithBothFaces() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new DarkRitual()));

            assertThat(handView(0).alternativeCosts()).extracting(AlternativeCostView::faces)
                    .containsExactly(List.of(0, 1));
        }

        @Test
        @CardUsed({DreamHalls.class})
        @DisplayName("The hand view marks a modal double-faced card as one and tags a single-faced card's costs with its only face")
        void handViewMarksTheModalDoubleFacedCard() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock(), new Shock()));

            assertThat(handView(0).modalDoubleFaced()).isTrue();
            assertThat(handView(1).modalDoubleFaced()).isFalse();
            assertThat(handView(1).alternativeCosts()).extracting(AlternativeCostView::faces)
                    .containsExactly(List.of(0));
        }

        @Test
        @CardUsed({SteelGolem.class})
        @DisplayName("A perpetual alternative cost on the card is offered for its back face when only that face can be cast")
        void perpetualAlternativeCostIsOfferedForTheBackFace() {
            harness.addToBattlefield(player1, new SteelGolem());
            setUpPerpetualRedCost();

            assertThat(harness.getGameActionAvailabilityService()
                    .getPlayableCardIndices(gd, player1.getId())).contains(0);
        }

        @Test
        @CardUsed({SteelGolem.class})
        @DisplayName("A perpetual alternative cost on the card casts its back face")
        void perpetualAlternativeCostCastsTheBackFace() {
            harness.addToBattlefield(player1, new SteelGolem());
            GrantedAlternateCast redCost = setUpPerpetualRedCost();

            castBackFaceFor(HandAlternativeCost.perpetual(0, redCost).id(), List.of());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Awaken the Blood Avatar");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @CardUsed({DreamHalls.class, ThaliaGuardianOfThraben.class})
        @DisplayName("Dream Halls' discard for the sorcery back face still pays Thalia's noncreature tax")
        void dreamHallsBackFacePaysTheNoncreatureTax() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock()));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.ensurePriority(player1);

            harness.castNaming(HandAlternativeCost.Source.GRANTED_DISCARD.id(),
                    () -> harness.playCardWithAlternativeCostDiscard(player1, 0, 1, null, false, null, null, 1));

            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Awaken the Blood Avatar");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @CardUsed({DreamHalls.class, ThaliaGuardianOfThraben.class})
        @DisplayName("Dream Halls' discard can't cast the sorcery back face without the mana for Thalia's tax")
        void dreamHallsBackFaceCannotSkipTheNoncreatureTax() {
            harness.addToBattlefield(player1, new DreamHalls());
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.setHand(player1, List.of(new ExtusOriqOverlord(), new Shock()));
            harness.ensurePriority(player1);

            assertThatThrownBy(() -> harness.castNaming(HandAlternativeCost.Source.GRANTED_DISCARD.id(),
                    () -> harness.playCardWithAlternativeCostDiscard(player1, 0, 1, null, false, null, null, 1)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
            harness.assertInHand(player1, "Shock");
        }

        @Test
        @CardUsed({ConspiracyUnraveler.class, ThaliaGuardianOfThraben.class})
        @DisplayName("Collecting evidence for the sorcery back face still pays Thalia's noncreature tax")
        void collectEvidenceBackFacePaysTheNoncreatureTax() {
            harness.addToBattlefield(player1, new ConspiracyUnraveler());
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.setGraveyard(player1, List.of(new ConspiracyUnraveler(), new ConspiracyUnraveler()));
            harness.setHand(player1, List.of(new ExtusOriqOverlord()));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.ensurePriority(player1);

            harness.castNaming(HandAlternativeCost.Source.GRANTED_COLLECT_EVIDENCE.id(),
                    () -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1)
                            .pay(CostPayment.graveyardCards(CostKey.alternativeCost(0), List.of(0, 1))).build()));

            assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Awaken the Blood Avatar");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        }

        private GrantedAlternateCast setUpPerpetualRedCost() {
            ExtusOriqOverlord extus = new ExtusOriqOverlord();
            harness.setHand(player1, List.of(extus));
            GrantedAlternateCast redCost = new GrantedAlternateCast(
                    new AlternateHandCast(List.of(new ManaCastingCost("{R}"))), false);
            gd.perpetualAlternateCasts.put(extus.getId(), List.of(redCost));
            harness.addMana(player1, ManaColor.RED, 1);
            return redCost;
        }

        private Permanent setUpWebSlinging() {
            harness.addToBattlefield(player1, new PeterParker().getBackFaceCard());
            Permanent tapped = harness.addToBattlefieldAndReturn(player1, new DailyBugleReporters());
            tapped.tap();
            harness.setHand(player1, List.of(new ExtusOriqOverlord()));
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.BLUE, 1);
            return tapped;
        }

        private void castBackFaceFor(String alternativeCostId, List<UUID> alternativeCostPermanentIds) {
            harness.ensurePriority(player1);
            gs.castForAlternativeCost(gd, alternativeCostId, () -> gs.playCard(gd, player1, CastRequest.forCard(0)
                    .xValue(1)
                    .pay(alternativeCostPermanentIds.isEmpty() ? null
                            : CostPayment.permanents(CostKey.alternativeCost(0), alternativeCostPermanentIds))
                    .build()));
        }

        private CardView handView(int index) {
            return GameTestEngineContext.get().getBean(GameViewProjectionFactory.class)
                    .getJoinGame(gd, player1.getId()).hand().get(index);
        }
    }
}
