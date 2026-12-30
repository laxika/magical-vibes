package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.z.Zombify;
import com.github.laxika.magicalvibes.cards.b.BountyOfMight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IntoTheVoid;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Zombify.class, HinataDawnCrowned.class, LightningStrike.class, IntoTheVoid.class, GrizzlyBears.class,
        BountyOfMight.class})
class HinataDawnCrownedTest extends BaseCardTest {

    @Test
    @DisplayName("Your spells cost one less for each target, including a player target")
    void yourSpellCostsLessForEachTarget() {
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Your spell gets one generic mana reduction for each of two targets")
    void yourSpellGetsReductionForTwoTargets() {
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        Permanent firstBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, List.of(firstBear.getId(), secondBear.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Opponents pay one more for a one-target spell")
    void opponentsPayMoreForEachTarget() {
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        harness.forceActivePlayer(player2);
        harness.forceStep(gd.currentStep);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Opponents pay once for each of two targets")
    void opponentsPayForEachOfTwoTargets() {
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        Permanent firstBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(gd.currentStep);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new IntoTheVoid()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castSorcery(
                player2, 0, List.of(firstBear.getId(), secondBear.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void repeatedTargetGetsOnlyOneReduction() {
        Permanent hinata = harness.addToBattlefieldAndReturn(player1, new HinataDawnCrowned());
        harness.setHand(player1, List.of(new BountyOfMight()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castInstant(player1, 0, List.of(hinata.getId(), hinata.getId(), hinata.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void repeatedTargetGetsOnlyOneOpponentTax() {
        Permanent hinata = harness.addToBattlefieldAndReturn(player1, new HinataDawnCrowned());
        harness.setHand(player2, List.of(new BountyOfMight()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 5);

        harness.castInstant(player2, 0, List.of(hinata.getId(), hinata.getId(), hinata.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    void zeroTargetsGiveNoDiscount() {
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castSorcery(player1, 0, List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void zeroTargetsGiveNoOpponentTax() {
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new IntoTheVoid()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castSorcery(player2, 0, List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A face-down Hinata has no text, so opponents pay no more for targets")
    void faceDownHinataTaxesNothing() {
        harness.addToBattlefieldAndReturn(player1, new HinataDawnCrowned()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.forceActivePlayer(player2);
        harness.forceStep(gd.currentStep);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, player1.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A target card chosen as the spell asks for it makes the spell cost less too")
    void reducesForACardTargetChosenOnRequest() {
        Card target = new GrizzlyBears();
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new Zombify()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("An opponent's spell that has to target a card in a graveyard isn't castable without the tax for it")
    void opponentsCardTargetIsTaxedBeforeItIsChosen() {
        harness.addToBattlefield(player1, new HinataDawnCrowned());
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new Zombify()));
        harness.forceActivePlayer(player2);
        harness.addMana(player2, ManaColor.BLACK, 4);
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player2.getId())).isEmpty();

        harness.addMana(player2, ManaColor.BLACK, 1);
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player2.getId()))
                .containsExactly(0);
    }
}
