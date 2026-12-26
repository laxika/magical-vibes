package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.u.UnquenchableThirst;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LibraryOfLeng.class, TormentOfHailfire.class, Forest.class, GrizzlyBears.class, UnquenchableThirst.class, TajuruPreserver.class})
class TormentOfHailfireTest extends BaseCardTest {

    private static final String LOSE_LIFE = "Lose 3 life";

    @Test
    @DisplayName("Casting stores the paid X on the stack entry")
    void castingStoresX() {
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorcery(player1, 0, 3);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getXValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("X=0 does nothing")
    void xZeroDoesNothing() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Forest()));
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An opponent with no hand and no nonland permanent just loses life, once per iteration")
    void losesLifeEachIterationWhenNoOtherOption() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player2, new Forest()); // a land is not a nonland permanent
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castSorcery(player1, 0, 2);
        harness.passBothPriorities();

        // 2 iterations x 3 life, no prompt needed, land untouched.
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Opponent may choose to lose life even with a permanent and a card")
    void opponentMayChooseToLoseLife() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Forest()));
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleListChoice(player2, LOSE_LIFE);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Opponent may sacrifice a nonland permanent instead of losing life")
    void opponentMaySacrificeNonlandPermanent() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        payUnlessAlternative(player2, "Sacrifice");

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Opponent may discard a card instead of losing life")
    void opponentMayDiscardACard() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        payUnlessAlternative(player2, "Discard");

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("The whole process repeats X times, prompting the opponent each iteration")
    void processRepeatsXTimes() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Forest(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorcery(player1, 0, 2);
        harness.passBothPriorities();

        // Iteration 1: discard.
        payUnlessAlternative(player2, "Discard");
        harness.handleCardChosen(player2, 0);
        // Iteration 2: discard again.
        payUnlessAlternative(player2, "Discard");

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An opponent with one way to avoid the life loss is asked yes or no about it")
    void oneWayIsAYesOrNoQuestion() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of()); // no cards: discard is not an option
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(harness.promptText(player2)).isEqualTo("Sacrifice a nonland permanent?");
    }

    @Test
    @DisplayName("Torment of Hailfire goes to its owner's graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Torment of Hailfire");
    }

    @Test
    @DisplayName("Each iteration can use a different penalty and exhausted alternatives cause life loss")
    void mixedPenaltiesThenLifeLoss() {
        harness.setHand(player2, List.of(new Forest()));
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorcery(player1, 0, 3);
        harness.passBothPriorities();
        harness.handleListChoice(player2, "Sacrifice a nonland permanent");
        payUnlessAlternative(player2, "Discard");

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Torment of Hailfire");
    }

    @Test
    @DisplayName("An Aura whose creature was sacrificed remains available in the next iteration")
    void canSacrificeUnattachedAuraOnNextIteration() {
        var creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        var aura = harness.addToBattlefieldAndReturn(player2, new UnquenchableThirst());
        aura.setAttachedTo(creature.getId());
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorcery(player1, 0, 2);
        harness.passBothPriorities();
        payUnlessAlternative(player2, "Sacrifice");
        harness.handlePermanentChosen(player2, creature.getId());
        harness.assertOnBattlefield(player2, "Unquenchable Thirst");
        payUnlessAlternative(player2, "Sacrifice");

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Unquenchable Thirst");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("All opponents choose before any penalty is applied in a multiplayer iteration")
    void multiplayerPenaltiesWaitUntilAllOpponentsChoose() {
        Player player3 = new Player(UUID.randomUUID(), "Charlie");
        UUID id = player3.getId();
        gd.playerIds.add(id);
        gd.orderedPlayerIds.add(id);
        gd.playerNames.add("Charlie");
        gd.playerIdToName.put(id, "Charlie");
        gd.playerDecks.put(id, new ArrayList<>());
        gd.playerHands.put(id, new ArrayList<>());
        gd.playerBattlefields.put(id, new ArrayList<>());
        gd.playerGraveyards.put(id, new ArrayList<>());
        gd.playerCommandZones.put(id, new ArrayList<>());
        gd.playerManaPools.put(id, new ManaPool());
        harness.setLife(player3, 20);
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Forest()));
        harness.setHand(player3, List.of(new Forest()));
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
        payUnlessAlternative(player2, null);

        harness.assertLife(player2, 20);
        harness.assertLife(player3, 20);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        payUnlessAlternative(player3, null);
        harness.assertLife(player2, 17);
        harness.assertLife(player3, 17);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("An opponent protected from sacrifice must discard or lose life")
    void sacrificeProhibitionLeavesOnlyLifeLossWhenHandIsEmpty() {
        harness.addToBattlefield(player2, new TajuruPreserver());
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        harness.assertOnBattlefield(player2, "Tajuru Preserver");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Torment of Hailfire");
    }

    @Test
    @DisplayName("Library of Leng doesn't replace the discard, which is a cost (CR 118.12a)")
    void discardIsACost() {
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setHand(player2, List.of(new Forest(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();
        harness.handleListChoice(player2, "Discard a card");
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player2, "Forest");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("X = 10 asks an opponent who can pay both ways ten questions, one list for each time")
    void tenTimesAreTenQuestions() {
        harness.setLife(player2, 40);
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 12);

        harness.castSorcery(player1, 0, 10);
        harness.passBothPriorities();
        int questions = 0;
        while (gd.interaction.activeInteraction() != null) {
            assertThat(harness.optionLabels(player2))
                    .containsExactly("Sacrifice a nonland permanent", "Discard a card", LOSE_LIFE);
            harness.handleListChoice(player2, LOSE_LIFE);
            questions++;
        }

        assertThat(questions).isEqualTo(10);
        harness.assertLife(player2, 10);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }
}
