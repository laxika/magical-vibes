package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarrierOfBones.class, Unsummon.class})
class BarrierOfBonesTest extends BaseCardTest {

    @Test
    @DisplayName("Entering surveils 1 and can put the top card into the graveyard")
    void entersWithSurveilOne() {
        Card topCard = new BarrierOfBones();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new BarrierOfBones()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(topCard);
    }

    @Test
    @DisplayName("Surveil can leave the card on top of the library")
    void surveilCanLeaveTheCardOnTop() {
        Card topCard = new BarrierOfBones();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new BarrierOfBones()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(topCard);
    }

    @Test
    @DisplayName("Surveil moves only the top card of its controller's library")
    void surveilOnlyMovesTheTopCardOfItsControllersLibrary() {
        Card topCard = new BarrierOfBones();
        Card secondCard = new BarrierOfBones();
        Card opponentCard = new BarrierOfBones();
        harness.setLibrary(player1, List.of(topCard, secondCard));
        harness.setLibrary(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new BarrierOfBones()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Surveil with an empty library finishes without a choice")
    void surveilWithAnEmptyLibraryFinishesWithoutAChoice() {
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new BarrierOfBones()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Barrier of Bones");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Still surveils when it leaves the battlefield before the enters ability resolves")
    void surveilsAfterLeavingTheBattlefieldInResponse() {
        Card barrier = new BarrierOfBones();
        Card topCard = new BarrierOfBones();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(barrier, new Unsummon()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Barrier of Bones"));
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(barrier);

        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(topCard);
    }

    @Test
    @DisplayName("A Barrier already on the battlefield doesn't surveil when another creature enters")
    void doesNotTriggerForAnotherCreatureEntering() {
        addCreatureReady(player1, new BarrierOfBones());
        Card topCard = new BarrierOfBones();
        Card secondCard = new BarrierOfBones();
        harness.setLibrary(player1, List.of(topCard, secondCard));
        harness.setHand(player1, List.of(new BarrierOfBones()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("Defender prevents it from attacking")
    void defenderPreventsAttacking() {
        Permanent barrier = addCreatureReady(player1, new BarrierOfBones());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(barrier.isAttacking()).isFalse();
    }
}
