package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.c.CliffhavenSellSword;
import com.github.laxika.magicalvibes.cards.b.BloodPrice;
import com.github.laxika.magicalvibes.cards.n.NimanaSkydancer;
import com.github.laxika.magicalvibes.cards.s.ScionOfTheSwarm;
import com.github.laxika.magicalvibes.cards.s.SpareSupplies;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({InscriptionOfRuin.class, CliffhavenSellSword.class, BloodPrice.class,
        NimanaSkydancer.class, ScionOfTheSwarm.class, SpareSupplies.class})
class InscriptionOfRuinTest extends BaseCardTest {

    @Test
    void opponentDiscardsTwoCards() {
        harness.setHand(player2, new ArrayList<>(List.of(new CliffhavenSellSword(), new CliffhavenSellSword())));
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{0}, List.of(player2.getId()), List.of());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    void returnsTargetCreatureWithManaValueTwoOrLess() {
        Card creature = new CliffhavenSellSword();
        harness.setGraveyard(player1, List.of(creature));
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{1}, List.of(creature.getId()), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(creature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Inscription of Ruin");
    }

    @Test
    void destroysTargetCreatureWithManaValueThreeOrLess() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{2}, List.of(creature.getId()), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player2, "Cliffhaven Sell-Sword");
    }

    @Test
    void kickerAllowsChoosingAllThreeModesInOrder() {
        Card reanimated = new CliffhavenSellSword();
        harness.setGraveyard(player1, List.of(reanimated));
        harness.setHand(player2, new ArrayList<>(List.of(new CliffhavenSellSword(), new CliffhavenSellSword())));
        Permanent destroyed = harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
        harness.setHand(player1, List.of(new InscriptionOfRuin()));
        addMana(7);

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .xValue(ChooseOneEffect.encodeModeSelection(1, 3, new int[]{0, 1, 2}))
                .targetIds(List.of(player2.getId(), reanimated.getId(), destroyed.getId())).kicked(true).build());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(reanimated.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(destroyed);
    }

    @Test
    void cannotChooseMultipleModesWithoutKicker() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
        prepareCard();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 3, new int[]{0, 2}, List.of(player2.getId(), target.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void kickedSpellCanChooseNoModes() {
        harness.setHand(player1, List.of(new InscriptionOfRuin()));
        addMana(7);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(ChooseOneEffect.encodeModeSelection(0, 3, new int[]{}))
                .kicked(true).build());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Inscription of Ruin");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void discardModeCannotTargetController() {
        prepareCard();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 3, new int[]{0}, List.of(player1.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void opponentWithOneCardDiscardsOnlyThatCard() {
        harness.setHand(player2, List.of(new CliffhavenSellSword()));
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{0}, List.of(player2.getId()), List.of());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Cliffhaven Sell-Sword");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void discardModeResolvesAgainstEmptyHand() {
        harness.setHand(player2, List.of());
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{0}, List.of(player2.getId()), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Inscription of Ruin");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotReturnCreatureWithManaValueThree() {
        Card creature = new NimanaSkydancer();
        harness.setGraveyard(player1, List.of(creature));
        prepareCard();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 3, new int[]{1}, List.of(creature.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotReturnNoncreatureCard() {
        Card spell = new SpareSupplies();
        harness.setGraveyard(player1, List.of(spell));
        prepareCard();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 3, new int[]{1}, List.of(spell.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotReturnCreatureFromOpponentsGraveyard() {
        Card creature = new CliffhavenSellSword();
        harness.setGraveyard(player2, List.of(creature));
        prepareCard();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 3, new int[]{1}, List.of(creature.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void destroysCreatureWithManaValueExactlyThree() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new NimanaSkydancer());
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{2}, List.of(creature.getId()), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player2, "Nimana Skydancer");
    }

    @Test
    void cannotDestroyCreatureWithManaValueGreaterThanThree() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ScionOfTheSwarm());
        prepareCard();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 3, new int[]{2}, List.of(creature.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void destroyModeCanTargetControllersCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new CliffhavenSellSword());
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{2}, List.of(creature.getId()), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player1, "Cliffhaven Sell-Sword");
    }

    @Test
    void kickedSpellStillDestroysCreatureWhenGraveyardTargetDisappears() {
        Card returned = new CliffhavenSellSword();
        harness.setGraveyard(player1, List.of(returned));
        Permanent destroyed = harness.addToBattlefieldAndReturn(player2, new NimanaSkydancer());
        harness.setHand(player1, List.of(new InscriptionOfRuin()));
        addMana(7);

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .xValue(ChooseOneEffect.encodeModeSelection(1, 3, new int[]{1, 2}))
                .targetIds(List.of(returned.getId(), destroyed.getId())).kicked(true).build());
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(destroyed);
        harness.assertInGraveyard(player2, "Nimana Skydancer");
    }

    @Test
    void opponentChoosesWhichTwoCardsToDiscard() {
        Card kept = new CliffhavenSellSword();
        Card firstDiscard = new BloodPrice();
        Card secondDiscard = new NimanaSkydancer();
        harness.setHand(player2, List.of(kept, firstDiscard, secondDiscard));
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{0}, List.of(player2.getId()), List.of());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 1);
        harness.handleCardChosen(player2, 1);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(firstDiscard, secondDiscard);
    }

    @Test
    void cannotDestroyNoncreaturePermanentWithLowManaValue() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new SpareSupplies());
        prepareCard();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 3, new int[]{2}, List.of(artifact.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void graveyardTargetMustStillBePresentWhenSpellResolves() {
        Card creature = new CliffhavenSellSword();
        harness.setGraveyard(player1, List.of(creature));
        prepareCard();

        harness.castModalSorceryWithModes(player1, 0, 1, 3, new int[]{1}, List.of(creature.getId()), List.of());
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Inscription of Ruin");
    }

    @Test
    void kickedSpellCanChooseOnlyOneMode() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
        harness.setHand(player1, List.of(new InscriptionOfRuin()));
        addMana(7);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(ChooseOneEffect.encodeModeSelection(1, 3, new int[]{2}))
                .targetIds(List.of(creature.getId())).kicked(true).build());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player2, "Cliffhaven Sell-Sword");
    }

    @Test
    void kickerRequiresPayingItsAdditionalManaCost() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
        prepareCard();

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .xValue(ChooseOneEffect.encodeModeSelection(1, 3, new int[]{0, 2}))
                .targetIds(List.of(player2.getId(), creature.getId())).kicked(true).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void prepareCard() {
        harness.setHand(player1, List.of(new InscriptionOfRuin()));
        addMana(3);
    }

    private void addMana(int amount) {
        harness.addMana(player1, ManaColor.BLACK, amount);
    }

    @Nested
    @DisplayName("Cast by cascade")
    @CardUsed({BloodbraidElf.class})
    class CastByCascade {

        @Test
        @DisplayName("It may be kicked as its modes are chosen, and kicked it chooses several modes")
        void kickedChoosesSeveralModes() {
            harness.setHand(player2, new ArrayList<>(List.of(new CliffhavenSellSword(), new CliffhavenSellSword())));
            Permanent destroyed = harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
            cascadeIntoInscription(4);

            harness.handleListChoice(player1, "Pay the kicker cost ({2}{B}{B})");
            harness.handleListChoice(player1, "Target opponent discards two cards");
            harness.handleListChoice(player1, "Destroy target creature with mana value 3 or less");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handlePermanentChosen(player1, destroyed.getId());

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Inscription of Ruin")
                    && entry.isKicked());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.handleCardChosen(player2, 0);
            harness.handleCardChosen(player2, 0);

            assertThat(gd.playerHands.get(player2.getId())).isEmpty();
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(destroyed);
        }

        @Test
        @DisplayName("Kicked, it may choose no modes")
        void kickedMayChooseNoModes() {
            Permanent creature = harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
            cascadeIntoInscription(4);

            harness.handleListChoice(player1, "Pay the kicker cost ({2}{B}{B})");
            harness.handleListChoice(player1, ChooseOneEffect.FINISH_MODE_SELECTION);

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Inscription of Ruin")
                    && entry.isKicked());
            harness.passBothPriorities();

            harness.assertInGraveyard(player1, "Inscription of Ruin");
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        }

        @Test
        @DisplayName("Not kicked, it chooses only one mode")
        void unkickedChoosesOneMode() {
            harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
            cascadeIntoInscription(4);

            harness.handleListChoice(player1, "Don't pay the kicker cost");

            assertThat(harness.promptText(player1)).isEqualTo("Inscription of Ruin - Choose one.");
            assertThat(harness.optionLabels(player1)).doesNotContain(ChooseOneEffect.FINISH_MODE_SELECTION);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
        }

        @Test
        @DisplayName("Without the mana for its kicker, it isn't offered the kicker")
        void unpayableKickerIsNotOffered() {
            harness.addToBattlefieldAndReturn(player2, new CliffhavenSellSword());
            cascadeIntoInscription(3);

            assertThat(harness.promptText(player1)).isEqualTo("Inscription of Ruin - Choose one.");
        }

        private void cascadeIntoInscription(int blackMana) {
            harness.setLibrary(player1, List.of(new InscriptionOfRuin()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            harness.addMana(player1, ManaColor.BLACK, blackMana);
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);
        }
    }
}
