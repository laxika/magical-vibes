package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GoblinElectromancer;
import com.github.laxika.magicalvibes.cards.i.IronApprentice;
import com.github.laxika.magicalvibes.cards.s.ScrabblingClaws;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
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

@CardUsed({DisruptionProtocol.class, GrizzlyBears.class, ScrabblingClaws.class,
        GoblinElectromancer.class, IronApprentice.class})
class DisruptionProtocolTest extends BaseCardTest {

    /** The key of the tap side of its "[A] or [B]" additional cost. */
    private static final CostKey TAP_SIDE = CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0);

    @Test
    @DisplayName("Taps an untapped artifact instead of paying {1}")
    void tapsArtifactAsAdditionalCost() {
        GrizzlyBears bears = castTargetSpell();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ScrabblingClaws());
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstantWithSacrifices(player2, 0, bears.getId(), List.of(artifact.getId()));

        assertThat(artifact.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();

        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Pays {1} instead of tapping an artifact")
    void paysManaAsAdditionalCost() {
        GrizzlyBears bears = castTargetSpell();
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, bears.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();

        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Rejects a nonartifact tap choice")
    void rejectsNonartifactTapChoice() {
        GrizzlyBears bears = castTargetSpell();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstantWithSacrifices(
                player2, 0, bears.getId(), List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tap cost");
    }

    @Test
    @DisplayName("Cannot cast without an untapped artifact or the additional mana")
    void requiresOnePaymentOption() {
        GrizzlyBears bears = castTargetSpell();
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("pay {1}");
    }

    private GrizzlyBears castTargetSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        return bears;
    }

    @Test
    void rejectsAlreadyTappedArtifact() {
        GrizzlyBears bears = castTargetSpell();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ScrabblingClaws());
        artifact.tap();
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstantWithSacrifices(
                player2, 0, bears.getId(), List.of(artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player2, "Disruption Protocol");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    void rejectsOpponentsArtifact() {
        GrizzlyBears bears = castTargetSpell();
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstantWithSacrifices(
                player2, 0, bears.getId(), List.of(artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(artifact.isTapped()).isFalse();
        harness.assertInHand(player2, "Disruption Protocol");
    }

    @Test
    void rejectsTappingMoreThanOneArtifact() {
        GrizzlyBears bears = castTargetSpell();
        Permanent first = harness.addToBattlefieldAndReturn(player2, new ScrabblingClaws());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new ScrabblingClaws());
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstantWithSacrifices(
                player2, 0, bears.getId(), List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(first.isTapped()).isFalse();
        assertThat(second.isTapped()).isFalse();
        harness.assertInHand(player2, "Disruption Protocol");
    }

    @Test
    void canChooseManaEvenWithUntappedArtifactAvailable() {
        GrizzlyBears bears = castTargetSpell();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ScrabblingClaws());
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, bears.getId());

        assertThat(artifact.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Scrabbling Claws");
    }

    @Test
    void costReductionAppliesToAdditionalManaOption() {
        GrizzlyBears bears = castTargetSpell();
        harness.addToBattlefield(player2, new GoblinElectromancer());
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player2, 0, bears.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @CardUsed({DisruptionProtocol.class, IronApprentice.class})
    void canTapSummoningSickArtifactCreature() {
        IronApprentice target = new IronApprentice();
        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        Permanent artifact = harness.enterBattlefieldAndReturn(player2, new IronApprentice());
        artifact.setSummoningSick(true);
        harness.setHand(player2, List.of(new DisruptionProtocol()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstantWithSacrifices(player2, 0, target.getId(), List.of(artifact.getId()));

        assertThat(artifact.isTapped()).isTrue();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Iron Apprentice");
        harness.assertOnBattlefield(player2, "Iron Apprentice");
    }

    @Nested
    @DisplayName("Choosing how to pay the additional cost")
    class AdditionalCostChoice {

        @Test
        @DisplayName("Offers tapping one of its caster's untapped artifacts or paying {1}")
        void offersTapOrMana() {
            Permanent untapped = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
            Permanent tapped = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
            tapped.tap();
            harness.addToBattlefield(player2, new ScrabblingClaws());
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new DisruptionProtocol()));
            harness.addMana(player1, ManaColor.BLUE, 3);

            List<AdditionalCostAlternativeView> alternatives =
                    harness.publishedHand(player1).getFirst().additionalCostAlternatives();

            assertThat(alternatives).extracting(AdditionalCostAlternativeView::kind,
                            AdditionalCostAlternativeView::payable, AdditionalCostAlternativeView::count)
                    .containsExactly(tuple(Kind.TAP, true, 1), tuple(Kind.PAY_MANA, true, 0));
            assertThat(alternatives.getFirst().permanentIds()).containsExactly(untapped.getId());
        }
    }

    @Nested
    @DisplayName("Cast from exile or the top of a library")
    @CardUsed({DisruptionProtocol.class, GrizzlyBears.class, ScrabblingClaws.class, BloodbraidElf.class,
            FutureSight.class})
    class CastOutsideTheHand {

        @Test
        @DisplayName("A cascade cast asks how to pay the additional cost before it chooses its target")
        void cascadeCastAsksTheAdditionalCostBeforeTheTarget() {
            Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
            cascadeInto(new DisruptionProtocol());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
            assertThat(harness.optionLabels(player1)).containsExactly("Tap an untapped permanent", "Pay {1}");
            harness.handleListChoice(player1, "Tap an untapped permanent");
            harness.handlePermanentChosen(player1, spellOnStack("Bloodbraid Elf"));
            harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));

            assertThat(artifact.isTapped()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
            harness.passBothPriorities();
            harness.assertInGraveyard(player1, "Bloodbraid Elf");
        }

        @Test
        @DisplayName("Cast from exile with a play permission, taps an artifact instead of paying {1}")
        void castFromExileTapsAnArtifact() {
            GrizzlyBears bears = castTargetSpell();
            Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ScrabblingClaws());
            DisruptionProtocol protocol = new DisruptionProtocol();
            harness.setExile(player2, List.of(protocol));
            gd.grantExilePlayPermission(protocol.getId(), player2.getId(), Duration.PERMANENT);
            harness.addMana(player2, ManaColor.BLUE, 2);

            new PlayCardRequestDispatchService(gs).dispatch(gd, player2, PlayCardRequest.forCard(0)
                    .targetId(bears.getId()).fromExileCardId(protocol.getId())
                    .pay(CostPayment.permanents(TAP_SIDE, List.of(artifact.getId()))).build());

            assertThat(artifact.isTapped()).isTrue();
            assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.assertInGraveyard(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Cast from the top of the library, taps an artifact instead of paying {1}")
        void castFromLibraryTopTapsAnArtifact() {
            GrizzlyBears bears = castTargetSpell();
            harness.addToBattlefield(player2, new FutureSight());
            Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ScrabblingClaws());
            harness.setLibrary(player2, List.of(new DisruptionProtocol()));
            harness.addMana(player2, ManaColor.BLUE, 2);

            new PlayCardRequestDispatchService(gs).dispatch(gd, player2, PlayCardRequest.forCard(0)
                    .targetId(bears.getId()).fromLibraryTop(true)
                    .pay(CostPayment.permanents(TAP_SIDE, List.of(artifact.getId()))).build());

            assertThat(artifact.isTapped()).isTrue();
            assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.assertInGraveyard(player1, "Grizzly Bears");
        }

        private void cascadeInto(DisruptionProtocol hit) {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setLibrary(player1, List.of(hit));
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        }

        private UUID spellOnStack(String name) {
            return gd.stack.stream().filter(entry -> entry.getCard().getName().equals(name))
                    .map(StackEntry::getTargetableId).findFirst().orElseThrow();
        }
    }
}
