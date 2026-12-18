package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.FistOfSuns;
import com.github.laxika.magicalvibes.cards.g.GristTheHungerTide;
import com.github.laxika.magicalvibes.cards.o.OrnithopterOfParadise;
import com.github.laxika.magicalvibes.cards.m.MistyRainforest;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView.Kind;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@CardUsed({BoneShards.class, GristTheHungerTide.class, OrnithopterOfParadise.class, MistyRainforest.class,
        FistOfSuns.class, Omniscience.class, BloodbraidElf.class})
class BoneShardsTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrifices a creature and destroys target creature")
    void sacrificesCreatureAndDestroysTarget() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new OrnithopterOfParadise());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());

        harness.setHand(player1, List.of(new BoneShards()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorceryWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getId().equals(sacrifice.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(sacrifice.getCard().getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(target.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(target.getCard().getId()));
    }

    @Test
    @DisplayName("Discards a card and destroys target planeswalker")
    void discardsCardAndDestroysPlaneswalker() {
        Permanent planeswalker = addReadyPlaneswalker(player2, 3);
        harness.setHand(player1, List.of(new BoneShards(), new MistyRainforest()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstantWithDiscard(player1, 0, planeswalker.getId(), 1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(planeswalker.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(planeswalker.getCard().getId()));
        harness.assertInGraveyard(player1, "Misty Rainforest");
    }

    @Test
    @DisplayName("Rejects a non-creature, non-planeswalker target")
    void rejectsLandTarget() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new OrnithopterOfParadise());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new MistyRainforest());

        harness.setHand(player1, List.of(new BoneShards()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        UUID landId = land.getId();
        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, landId, sacrifice.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot cast without a creature to sacrifice or another card to discard")
    void cannotCastWithoutAdditionalCost() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());

        harness.setHand(player1, List.of(new BoneShards()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, target.getId(), null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("discard a card or sacrifice a creature");
    }

    @Test
    @DisplayName("Can sacrifice the targeted creature as the additional cost")
    void canSacrificeTargetedCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new OrnithopterOfParadise());
        harness.setHand(player1, List.of(new BoneShards()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorceryWithSacrifice(player1, 0, target.getId(), target.getId());

        harness.assertInGraveyard(player1, "Ornithopter of Paradise");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Bone Shards");
    }

    @Test
    @DisplayName("Cannot sacrifice an opponent's creature to pay the cost")
    void cannotSacrificeOpponentsCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
        harness.setHand(player1, List.of(new BoneShards()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, target.getId(), target.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Ornithopter of Paradise");
    }

    @Test
    @DisplayName("Cannot sacrifice a noncreature permanent to pay the cost")
    void cannotSacrificeLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new MistyRainforest());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
        harness.setHand(player1, List.of(new BoneShards()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, target.getId(), land.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player1, "Misty Rainforest");
    }

    @Test
    @DisplayName("Discards a card before Bone Shards in hand and destroys an own creature")
    void discardsEarlierHandCardAndDestroysOwnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new OrnithopterOfParadise());
        harness.setHand(player1, List.of(new MistyRainforest(), new BoneShards()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstantWithDiscard(player1, 1, target.getId(), 0);

        harness.assertInGraveyard(player1, "Misty Rainforest");
        harness.assertOnBattlefield(player1, "Ornithopter of Paradise");
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Ornithopter of Paradise");
        harness.assertInGraveyard(player1, "Ornithopter of Paradise");
    }
    private Permanent addReadyPlaneswalker(Player player, int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new GristTheHungerTide());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        return perm;
    }


    @Nested
    @DisplayName("Cast for an alternative cost")
    class AlternativeCostCast {

        @Test
        @DisplayName("Discards the card its caster names for the additional cost when cast for an alternative cost")
        void discardsNamedCard() {
            addFistOfSunsWithItsCost();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
            harness.setHand(player1, List.of(new BoneShards(), new MistyRainforest()));

            castForAlternativeCost(target.getId(), null, 1);
            harness.passBothPriorities();

            harness.assertInGraveyard(player1, "Misty Rainforest");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.playerBattlefields.get(player2.getId()))
                    .noneMatch(p -> p.getId().equals(target.getId()));
        }

        @Test
        @DisplayName("Sacrifices the creature its caster names for the additional cost when cast for an alternative cost")
        void sacrificesNamedCreature() {
            addFistOfSunsWithItsCost();
            Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new OrnithopterOfParadise());
            Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
            harness.setHand(player1, List.of(new BoneShards(), new MistyRainforest()));

            castForAlternativeCost(target.getId(), sacrifice.getId(), null);
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .noneMatch(p -> p.getId().equals(sacrifice.getId()));
            harness.assertInHand(player1, "Misty Rainforest");
            assertThat(gd.playerBattlefields.get(player2.getId()))
                    .noneMatch(p -> p.getId().equals(target.getId()));
        }

        @Test
        @DisplayName("Under Omniscience, is cast free through the plain cast, still offering and paying its additional cost")
        void omniscienceCastStillAsksAndPaysAdditionalCost() {
            harness.addToBattlefield(player1, new Omniscience());
            Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
            harness.setHand(player1, List.of(new BoneShards(), new MistyRainforest()));

            var view = harness.publishedHand(player1).getFirst();
            assertThat(view.hasAlternateCastingCost()).isFalse();
            assertThat(view.additionalCostAlternatives()).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::payable)
                    .containsExactly(tuple(Kind.DISCARD, true), tuple(Kind.SACRIFICE, false));

            harness.castInstantWithDiscard(player1, 0, target.getId(), 1);
            harness.passBothPriorities();

            harness.assertInGraveyard(player1, "Misty Rainforest");
            assertThat(gd.playerBattlefields.get(player2.getId()))
                    .noneMatch(p -> p.getId().equals(target.getId()));
        }

        private void addFistOfSunsWithItsCost() {
            harness.addToBattlefield(player1, new FistOfSuns());
            for (ManaColor color : List.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.RED,
                    ManaColor.GREEN)) {
                harness.addMana(player1, color, 1);
            }
        }

        private void castForAlternativeCost(UUID targetId, UUID sacrificePermanentId, Integer discardHandCardIndex) {
            harness.ensurePriority(player1);
            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .targetId(targetId).alternateCost(true)
                    .pay(CostPayment.permanent(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1),
                            sacrificePermanentId))
                    .pay(CostPayment.handCard(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0),
                            discardHandCardIndex)).build());
        }
    }

    @Nested
    @DisplayName("Choosing how to pay the additional cost")
    class AdditionalCostChoice {

        @Test
        @DisplayName("Offers discarding another card or sacrificing a creature, with the cards and creatures that pay each")
        void offersDiscardOrSacrifice() {
            Permanent creature = harness.addToBattlefieldAndReturn(player1, new OrnithopterOfParadise());
            harness.addToBattlefield(player1, new MistyRainforest());
            harness.addToBattlefield(player2, new OrnithopterOfParadise());
            harness.setHand(player1, List.of(new BoneShards(), new MistyRainforest()));

            List<AdditionalCostAlternativeView> alternatives = boneShardsAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::label, AdditionalCostAlternativeView::payable)
                    .containsExactly(tuple(Kind.DISCARD, "Discard a card", true),
                            tuple(Kind.SACRIFICE, "Sacrifice a creature", true));
            assertThat(alternatives.get(0).handCardIndices()).containsExactly(1);
            assertThat(alternatives.get(1).permanentIds()).containsExactly(creature.getId());
        }

        @Test
        @DisplayName("Greys out sacrificing when its caster controls no creature")
        void sacrificeUnpayableWithoutCreature() {
            harness.addToBattlefield(player1, new MistyRainforest());
            harness.setHand(player1, List.of(new BoneShards(), new MistyRainforest()));

            List<AdditionalCostAlternativeView> alternatives = boneShardsAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::payable)
                    .containsExactly(tuple(Kind.DISCARD, true), tuple(Kind.SACRIFICE, false));
            assertThat(alternatives.get(1).permanentIds()).isEmpty();
        }

        @Test
        @DisplayName("Greys out discarding when Bone Shards is the only card in hand")
        void discardUnpayableWithOnlyItselfInHand() {
            harness.addToBattlefield(player1, new OrnithopterOfParadise());
            harness.setHand(player1, List.of(new BoneShards()));

            List<AdditionalCostAlternativeView> alternatives = boneShardsAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::payable)
                    .containsExactly(tuple(Kind.DISCARD, false), tuple(Kind.SACRIFICE, true));
            assertThat(alternatives.get(0).handCardIndices()).isEmpty();
        }

        private List<AdditionalCostAlternativeView> boneShardsAlternatives() {
            return harness.publishedHand(player1).getFirst().additionalCostAlternatives();
        }
    }

    @Test
    @DisplayName("A cascade cast with no creature to sacrifice discards, asking which card after its target")
    void cascadeCastAsksTheDiscard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OrnithopterOfParadise());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new BoneShards()));
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        Card discarded = new MistyRainforest();
        Card kept = new FistOfSuns();
        harness.setHand(player1, List.of(discarded, kept));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.handlePermanentChosen(player1, target.getId());
        harness.handleMultipleCardsChosen(player1, List.of(discarded.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        harness.assertNotOnBattlefield(player2, "Ornithopter of Paradise");
    }
}
