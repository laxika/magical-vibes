package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.w.WallOfAir;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.model.ManaColor.GREEN;
import static com.github.laxika.magicalvibes.model.ManaColor.RED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CrudeAbattoirUnsavoryKitchen.class, GrizzlyBears.class, WallOfAir.class, Clone.class})
class CrudeAbattoirUnsavoryKitchenTest extends BaseCardTest {

    @Test
    @DisplayName("Crude Abattoir deals 2 damage to the chosen creature")
    void crudeAbattoirDealsTwoDamageToTheChosenCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());

        castRoom(0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Unsavory Kitchen perpetually gives the chosen creature card in hand +2/+0 and haste, keeping it the same card")
    void unsavoryKitchenPerpetuallyBoostsAChosenCreatureCardInHand() {
        castRoom(1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new CrudeAbattoirUnsavoryKitchen(), bears));
        harness.addMana(player1, RED, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PerpetualCreatureCardChoice.class);
        harness.handleCardChosen(player1, 0);

        Card modified = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(modified).isSameAs(bears);
        assertThat(gqs.getEffectiveCardPower(gd, modified)).isEqualTo(4);
        assertThat(gd.perpetualCardKeywords.get(bears.getId())).contains(Keyword.HASTE);
        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("The boosted creature enters with the perpetual +2/+0 and haste")
    void boostedCreatureCardEntersBoostedWithHaste() {
        GrizzlyBears bears = boostBearsInHand();

        harness.addMana(player1, GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent boosted = findPermanent(player1, "Grizzly Bears");
        assertThat(boosted.getCard()).isSameAs(bears);
        assertThat(gqs.getEffectivePower(gd, boosted)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, boosted)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, boosted, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A Clone of the boosted creature copies only its printed power, toughness and keywords")
    void cloneOfBoostedCreatureHasPrintedValues() {
        boostBearsInHand();
        harness.addMana(player1, GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        Permanent boosted = findPermanent(player1, "Grizzly Bears");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, boosted.getId());

        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getName().equals("Clone"))
                .findFirst().orElseThrow();
        assertThat(clone.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, clone)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, clone)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, clone, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Crude Abattoir must target a creature when one is available")
    void crudeAbattoirRequiresATargetWhenACreatureIsAvailable() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        castRoom(0);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();
        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Unlocking Crude Abattoir on a Room with Unsavory Kitchen unlocked triggers the Kitchen")
    void unlockingAbattoirOnTheSameRoomTriggersKitchen() {
        castRoom(1);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, RED, 1);
        harness.unlockRoomDoor(player1, 0, 0);
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);

        assertThat(gqs.getEffectiveCardPower(gd, bears)).isEqualTo(4);
        assertThat(gd.perpetualCardKeywords.get(bears.getId())).contains(Keyword.HASTE);
        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("The Kitchen trigger resolves after the Room leaves the battlefield")
    void kitchenTriggerResolvesAfterTheRoomLeavesTheBattlefield() {
        castRoom(1);
        Permanent room = gd.playerBattlefields.get(player1.getId()).getFirst();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new CrudeAbattoirUnsavoryKitchen(), bears));
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, RED, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(room);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PerpetualCreatureCardChoice.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gqs.getEffectiveCardPower(gd, bears)).isEqualTo(4);
    }

    @Test
    @DisplayName("A locked Kitchen does not trigger from Abattoir damage")
    void lockedKitchenDoesNotTriggerFromAbattoirDamage() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new CrudeAbattoirUnsavoryKitchen(), bears));
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, RED, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.getEffectiveCardPower(gd, bears)).isEqualTo(2);
        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("The Kitchen trigger resolves without a choice when no creature card is in hand")
    void kitchenResolvesWithoutAChoiceWhenNoCreatureCardIsInHand() {
        castRoom(1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.setHand(player1, List.of(new CrudeAbattoirUnsavoryKitchen()));
        harness.addMana(player1, RED, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }
    private GrizzlyBears boostBearsInHand() {
        castRoom(1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new CrudeAbattoirUnsavoryKitchen(), bears));
        harness.addMana(player1, RED, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        return bears;
    }

    private void castRoom(int doorIndex) {
        harness.setHand(player1, List.of(new CrudeAbattoirUnsavoryKitchen()));
        harness.addMana(player1, RED, doorIndex == 0 ? 1 : 3);
        harness.castModalSorcery(player1, 0, doorIndex, List.of());
        harness.passBothPriorities();
    }

}
