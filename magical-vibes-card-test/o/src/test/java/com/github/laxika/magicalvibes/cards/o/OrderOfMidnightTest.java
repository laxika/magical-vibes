package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.a.AlterFate;
import com.github.laxika.magicalvibes.cards.y.YouthfulKnight;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OrderOfMidnight.class, AlterFate.class, YouthfulKnight.class, Plains.class})
class OrderOfMidnightTest extends BaseCardTest {

    @Test
    void adventureReturnsTargetCreatureCardToHandAndExilesTheCard() {
        YouthfulKnight target = new YouthfulKnight();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    void adventureCannotTargetNonCreatureCard() {
        Plains target = new Plains();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void creatureFaceCanBeCastFromExileAfterAdventure() {
        YouthfulKnight target = new YouthfulKnight();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Order of Midnight");
        assertThat(gd.findExiledCard(card.getId())).isNull();
    }

    @Test
    void creatureFaceCannotBeDeclaredAsBlocker() {
        Permanent order = harness.addToBattlefieldAndReturn(player2, new OrderOfMidnight());
        order.setSummoningSick(false);

        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new YouthfulKnight());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        assertThatThrownBy(() -> gs.declareBlockers(
                gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid blocker index");
    }

    @Test
    void adventureCannotTargetOpponentsCreatureCard() {
        YouthfulKnight target = new YouthfulKnight();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(target);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void adventureRequiresATargetEvenWhenCreatureCardIsAvailable() {
        YouthfulKnight target = new YouthfulKnight();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAdventure(player1, 0, List.of());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void adventureGoesToGraveyardWithoutExilePermissionWhenTargetLeavesGraveyard() {
        YouthfulKnight target = new YouthfulKnight();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAdventure(player1, 0, target.getId());

        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(target));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    void adventureCanReturnAnotherAdventurerAsACreatureCard() {
        OrderOfMidnight target = new OrderOfMidnight();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
    }

    @Test
    void creatureCanBeCastDirectlyWithoutReturningACardFromGraveyard() {
        YouthfulKnight target = new YouthfulKnight();
        harness.setGraveyard(player1, List.of(target));

        harness.castFromHand(player1, new OrderOfMidnight(), "{1}{B}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Order of Midnight");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(target);
    }

    @Test
    void adventureCannotBeCastOutsideMainPhase() {
        YouthfulKnight target = new YouthfulKnight();
        OrderOfMidnight card = new OrderOfMidnight();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(gd.stack).isEmpty();
    }
}
