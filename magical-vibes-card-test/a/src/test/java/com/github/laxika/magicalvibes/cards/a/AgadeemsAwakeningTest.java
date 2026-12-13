package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ElvishMystic;
import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgadeemsAwakening.class, AgadeemTheUndercrypt.class, Memnite.class,
        ElvishMystic.class, GrizzlyBears.class, SerraAngel.class, Boomerang.class})
class AgadeemsAwakeningTest extends BaseCardTest {

    @Test
    void returnsUpToOneCreatureOfEachManaValueAtMostX() {
        Card zeroManaCreature = new Memnite();
        Card oneManaCreature = new ElvishMystic();
        Card twoManaCreature = new GrizzlyBears();
        Card anotherTwoManaCreature = new GrizzlyBears();
        Card tooExpensiveCreature = new SerraAngel();
        harness.setGraveyard(player1, List.of(
                zeroManaCreature, oneManaCreature, twoManaCreature,
                anotherTwoManaCreature, tooExpensiveCreature));
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalSorceryWithModesForX(player1, 0, 1, new int[]{0}, 2, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(3);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(
                zeroManaCreature.getId(), oneManaCreature.getId(),
                twoManaCreature.getId(), anotherTwoManaCreature.getId());

        harness.handleMultipleCardsChosen(player1,
                List.of(zeroManaCreature.getId(), oneManaCreature.getId(), twoManaCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrder(
                        zeroManaCreature.getId(), oneManaCreature.getId(), twoManaCreature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(anotherTwoManaCreature, tooExpensiveCreature).hasSize(3);
        harness.assertInGraveyard(player1, "Agadeem's Awakening");
    }

    @Test
    void rejectsTwoChosenCreaturesWithTheSameManaValue() {
        Card firstTwoManaCreature = new GrizzlyBears();
        Card secondTwoManaCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(firstTwoManaCreature, secondTwoManaCreature));
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalSorceryWithModesForX(player1, 0, 1, new int[]{0}, 2, List.of());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(firstTwoManaCreature.getId(), secondTwoManaCreature.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different mana values");
    }

    @Test
    void landFaceMayEnterUntappedForThreeLifeAndProducesBlackMana() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new AgadeemsAwakening()));

        gs.playCard(gd, player1, 0, 1, null, null);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);

        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(land.getCard()).isInstanceOf(AgadeemTheUndercrypt.class);
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
        assertThat(land.isTapped()).isFalse();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    void landFaceEntersTappedWhenLifePaymentIsDeclined() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new AgadeemsAwakening()));

        gs.playCard(gd, player1, 0, 1, null, null);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isTapped()).isTrue();
    }

    @Test
    void returningTheLandFaceToHandRestoresTheFrontFace() {
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        gs.playCard(gd, player1, 0, 1, null, null);
        harness.handleMayAbilityChosen(player1, false);
        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.setHand(player2, List.of(new Boomerang()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player2, 0, land.getId());

        assertThat(gd.playerHands.get(player1.getId())).singleElement()
                .satisfies(card -> assertThat(card.getName()).isEqualTo("Agadeem's Awakening"));
    }

    @Test
    void zeroXReturnsOneZeroManaCreature() {
        Card creature = new Memnite();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castModalSorceryWithModesForX(player1, 0, 1, new int[]{0}, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Memnite");
        harness.assertNotInGraveyard(player1, "Memnite");
        harness.assertInGraveyard(player1, "Agadeem's Awakening");
    }

    @Test
    void mayChooseNoTargetsEvenWhenLegalCreaturesExist() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalSorceryWithModesForX(player1, 0, 1, new int[]{0}, 2, List.of());
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature).hasSize(2);
        harness.assertInGraveyard(player1, "Agadeem's Awakening");
    }

    @Test
    void canCastWithAnEmptyGraveyard() {
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castModalSorceryWithModesForX(player1, 0, 1, new int[]{0}, 0, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Agadeem's Awakening");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void onlyOwnCreatureCardsWithManaValueAtMostXAreEligible() {
        Card eligible = new Memnite();
        Card tooExpensive = new ElvishMystic();
        Card noncreature = new AgadeemsAwakening();
        Card opponentsCreature = new Memnite();
        harness.setGraveyard(player1, List.of(eligible, tooExpensive, noncreature));
        harness.setGraveyard(player2, List.of(opponentsCreature));
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castModalSorceryWithModesForX(player1, 0, 1, new int[]{0}, 0, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(eligible.getId());
        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(tooExpensive, noncreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentsCreature);
    }

    @Test
    void remainingLegalTargetReturnsWhenAnotherTargetLeavesTheGraveyard() {
        Card removed = new Memnite();
        Card remaining = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(removed, remaining));
        harness.setHand(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalSorceryWithModesForX(player1, 0, 1, new int[]{0}, 2, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(removed.getId(), remaining.getId()));
        harness.setGraveyard(player1, List.of(remaining));
        harness.setExile(player1, List.of(removed));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Memnite");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Agadeem's Awakening");
    }

    @Test
    void landEntersTappedWithoutOfferingPaymentWhenLifeIsInsufficient() {
        harness.setLife(player1, 2);
        harness.setHand(player1, List.of(new AgadeemsAwakening()));

        gs.playCard(gd, player1, 0, 1, null, null);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(land -> assertThat(land.isTapped()).isTrue());
        harness.assertLife(player1, 2);
    }

    @Test
    @CardUsed({YawgmothsWill.class})
    @DisplayName("Cast from the graveyard as its front face, it gets the X its caster announces")
    void castFromGraveyardGetsAnnouncedX() {
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(new AgadeemsAwakening()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castModalFromGraveyardForX(player1, 0, 0, 3, null, List.of());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Agadeem's Awakening");
            assertThat(entry.getXValue()).isEqualTo(3);
        });
    }
}
