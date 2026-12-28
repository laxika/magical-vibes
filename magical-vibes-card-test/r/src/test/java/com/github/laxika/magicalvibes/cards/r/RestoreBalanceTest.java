package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.a.AshcoatBear;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RestoreBalance.class, Forest.class, AshcoatBear.class})
class RestoreBalanceTest extends BaseCardTest {

    @Test
    @DisplayName("Suspend exiles Restore Balance with six time counters")
    void suspendExilesWithSixTimeCounters() {
        RestoreBalance card = new RestoreBalance();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateHandAbility(player1, 0, null);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 6);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Players choose creatures before discarding cards")
    void creaturesAreChosenBeforeCardsAreDiscarded() {
        RestoreBalance card = new RestoreBalance();
        harness.setHand(player1, List.of(card, new AshcoatBear(), new AshcoatBear()));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addToBattlefield(player1, new AshcoatBear());
        Permanent keptCreature = harness.addToBattlefieldAndReturn(player1, new AshcoatBear());
        harness.addToBattlefield(player2, new AshcoatBear());

        harness.activateHandAbility(player1, 0, null);
        for (int i = 0; i < 5; i++) {
            advanceToUpkeep(player1);
            resolveAllTriggers();
        }
        advanceToUpkeep(player1);
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice creatureChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(creatureChoice).isNotNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);

        harness.handlePermanentChosen(player1, keptCreature.getId());

        assertThat(countCreatures(player1)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(keptCreature);
        assertThat(countCreatures(player2)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The suspended card free-casts and balances lands, hands, and creatures")
    void freeCastBalancesAllCategories() {
        RestoreBalance card = new RestoreBalance();
        harness.setHand(player1, List.of(card, new AshcoatBear(), new Forest()));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        List<Permanent> player1Lands = addForests(player1, 3);
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player1, new AshcoatBear());
        harness.addToBattlefield(player1, new AshcoatBear());

        harness.activateHandAbility(player1, 0, null);
        for (int i = 0; i < 5; i++) {
            advanceToUpkeep(player1);
            resolveAllTriggers();
        }
        advanceToUpkeep(player1);
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice landChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(landChoice).isNotNull();
        harness.handlePermanentChosen(player1, player1Lands.get(2).getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(player1Lands.get(2));

        assertThat(countCreatures(player1)).isZero();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(countCreatures(player1)).isZero();
    }

    @Test
    @DisplayName("Suspend removes counters only on its owner's upkeep and casting may be declined")
    void suspendCountsOwnerUpkeepsAndCastingMayBeDeclined() {
        RestoreBalance card = new RestoreBalance();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateHandAbility(player1, 0, null);

        advanceToUpkeep(player2);
        resolveAllTriggers();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 6);

        for (int remaining = 5; remaining >= 1; remaining--) {
            advanceToUpkeep(player1);
            resolveAllTriggers();
            assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), remaining);
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        }
        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        assertThat(gd.stack).isEmpty();

        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
    }

    @Test
    @DisplayName("An opponent with the excess lands, creatures, and cards loses them all when the minimum is zero")
    void opponentBalancesDownToZero() {
        RestoreBalance card = new RestoreBalance();
        harness.setHand(player1, List.of(card));
        harness.setHand(player2, List.of(new Forest()));
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new AshcoatBear());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateHandAbility(player1, 0, null);

        for (int i = 0; i < 6; i++) {
            advanceToUpkeep(player1);
            resolveAllTriggers();
        }
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(landCount(player2)).isZero();
        assertThat(countCreatures(player2)).isZero();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
    }

    private List<Permanent> addForests(com.github.laxika.magicalvibes.model.Player player, int count) {
        List<Permanent> lands = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            lands.add(harness.addToBattlefieldAndReturn(player, new Forest()));
        }
        return lands;
    }

    private long landCount(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.LAND))
                .count();
    }

    private long countCreatures(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.CREATURE))
                .count();
    }

}
