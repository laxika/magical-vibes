package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DwarvenGrunt;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.Peek;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalancingAct.class, DwarvenGrunt.class, Forest.class, Peek.class})
class BalancingActTest extends BaseCardTest {

    @Test
    @DisplayName("Balances all permanents together, regardless of type")
    void balancesAllPermanentsTogether() {
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new Forest());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new DwarvenGrunt());
        }
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player2, new Forest());
        }

        List<UUID> player1PermanentIds = gd.playerBattlefields.get(player1.getId()).stream()
                .map(Permanent::getId)
                .toList();

        harness.castFromHand(player1, new BalancingAct(), "{2}{W}{W}");
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.maxCount()).isEqualTo(3);

        harness.handleMultiplePermanentsChosen(player1, player1PermanentIds.subList(1, 4));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getId)
                .containsExactlyElementsOf(player1PermanentIds.subList(1, 4));
        harness.assertInGraveyard(player1, "Forest");
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Discards each hand down to the smallest hand size after balancing permanents")
    void balancesHandsDownToFewest() {
        harness.setHand(player1, new ArrayList<>(List.of(
                new BalancingAct(), new DwarvenGrunt(), new Peek())));
        harness.setHand(player2, new ArrayList<>(List.of(new Peek())));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Lets the nonactive player choose the permanents to keep and the cards to discard")
    void letsNonactivePlayerChooseExcessPermanentsAndCards() {
        harness.setHand(player1, new ArrayList<>(List.of(new BalancingAct(), new Peek())));
        harness.setHand(player2, new ArrayList<>(List.of(new Peek(), new DwarvenGrunt())));
        harness.addMana(player1, ManaColor.WHITE, 4);
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player1, new DwarvenGrunt());
        }
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player2, new DwarvenGrunt());
        }

        List<UUID> player2PermanentIds = gd.playerBattlefields.get(player2.getId()).stream()
                .map(Permanent::getId)
                .toList();

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice permanentChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(permanentChoice).isNotNull();
        assertThat(permanentChoice.playerId()).isEqualTo(player2.getId());
        assertThat(permanentChoice.maxCount()).isEqualTo(2);
        harness.handleMultiplePermanentsChosen(player2, player2PermanentIds.subList(1, 3));

        PendingInteraction.DiscardChoice discardChoice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(discardChoice).isNotNull();
        assertThat(discardChoice.playerId()).isEqualTo(player2.getId());
        assertThat(discardChoice.remainingCount()).isEqualTo(1);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A zero minimum empties the opponent's battlefield and hand")
    void zeroMinimumEmptiesBattlefieldAndHand() {
        harness.setHand(player1, List.of(new BalancingAct(), new Peek(), new DwarvenGrunt()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new DwarvenGrunt());

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player1, "Dwarven Grunt");
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Peek");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A player can't choose to keep fewer permanents than the fewest any player controls")
    void cannotKeepFewerPermanentsThanTheMinimum() {
        harness.setHand(player2, List.of());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent firstGrunt = harness.addToBattlefieldAndReturn(player1, new DwarvenGrunt());
        Permanent secondGrunt = harness.addToBattlefieldAndReturn(player1, new DwarvenGrunt());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Forest());

        harness.castFromHand(player1, new BalancingAct(), "{2}{W}{W}");
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .containsExactly(forest, firstGrunt, secondGrunt);

        harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId(), secondGrunt.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(forest, secondGrunt);
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Permanents and hands are balanced separately, so one player sacrifices while the other discards")
    void differentPlayersSacrificeAndDiscard() {
        harness.setHand(player1, List.of(new BalancingAct(), new Peek()));
        harness.setHand(player2, List.of(new Peek(), new DwarvenGrunt()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new DwarvenGrunt());
        Permanent opposingForest = harness.addToBattlefieldAndReturn(player2, new Forest());

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handlePermanentChosen(player1, forest.getId());
        harness.handleCardChosen(player2, 1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(opposingForest);
        harness.assertInGraveyard(player1, "Dwarven Grunt");
        harness.assertInHand(player1, "Peek");
        harness.assertInHand(player2, "Peek");
        harness.assertInGraveyard(player2, "Dwarven Grunt");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Equal permanent and hand counts require no sacrifices or discards")
    void equalCountsLeaveBothPlayersUnchanged() {
        harness.setHand(player1, List.of(new BalancingAct(), new Peek()));
        harness.setHand(player2, List.of(new DwarvenGrunt()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent grunt = harness.addToBattlefieldAndReturn(player2, new DwarvenGrunt());

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(grunt);
        harness.assertInHand(player1, "Peek");
        harness.assertInHand(player2, "Dwarven Grunt");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
