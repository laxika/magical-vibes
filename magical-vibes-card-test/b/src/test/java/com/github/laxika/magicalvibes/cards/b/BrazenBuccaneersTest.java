package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import com.github.laxika.magicalvibes.model.CounterType;

@CardUsed({BrazenBuccaneers.class, Forest.class})
class BrazenBuccaneersTest extends BaseCardTest {

    @Test
    @DisplayName("Explore with land on top puts land into hand")
    void exploreLandGoesToHand() {
        Card land = new Forest();
        gd.playerDecks.get(player1.getId()).addFirst(land);
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBuccaneers();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(land.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);
    }

    @Test
    @DisplayName("Explore with land on top does not add +1/+1 counter")
    void exploreLandNoCounter() {
        gd.playerDecks.get(player1.getId()).addFirst(new Forest());

        castBuccaneers();

        Permanent buccaneers = findBuccaneers();
        assertThat(buccaneers).isNotNull();
        assertThat(buccaneers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
    }

    @Test
    @DisplayName("Explore with land on top does not prompt may ability")
    void exploreLandNoPrompt() {
        gd.playerDecks.get(player1.getId()).addFirst(new Forest());

        castBuccaneers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Explore with non-land on top puts +1/+1 counter on creature")
    void exploreNonLandAddsCounter() {
        gd.playerDecks.get(player1.getId()).addFirst(new BrazenBuccaneers());

        castBuccaneers();

        Permanent buccaneers = findBuccaneers();
        assertThat(buccaneers).isNotNull();
        assertThat(buccaneers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Explore with non-land on top prompts may ability")
    void exploreNonLandPromptsMayAbility() {
        gd.playerDecks.get(player1.getId()).addFirst(new BrazenBuccaneers());

        castBuccaneers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Explore non-land — accept puts card into graveyard")
    void exploreNonLandAcceptPutsInGraveyard() {
        Card creature = new BrazenBuccaneers();
        gd.playerDecks.get(player1.getId()).addFirst(creature);

        castBuccaneers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(creature.getId()));
        assertThat(gd.playerDecks.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("Explore non-land — decline leaves card on top of library")
    void exploreNonLandDeclineLeavesOnTop() {
        Card creature = new BrazenBuccaneers();
        gd.playerDecks.get(player1.getId()).addFirst(creature);

        castBuccaneers();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId())
                .isEqualTo(creature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("Explore with empty library still adds a counter")
    void exploreEmptyLibraryStillAddsCounter() {
        gd.playerDecks.get(player1.getId()).clear();

        castBuccaneers();

        Permanent buccaneers = findBuccaneers();
        assertThat(buccaneers).isNotNull();
        assertThat(buccaneers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Explore logs the reveal")
    void exploreLogsReveal() {
        gd.playerDecks.get(player1.getId()).addFirst(new BrazenBuccaneers());

        castBuccaneers();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log ->
                log.contains("explores") && log.contains("Brazen Buccaneers"));
    }

    @Test
    @DisplayName("Explore with empty library still records that the creature explored")
    void exploreEmptyLibraryStillCountsAsExploring() {
        harness.setLibrary(player1, List.of());

        castBuccaneers();

        assertThat(KeywordActionHistory.controlledPermanentThatExplored(gd.turnHistory(), player1.getId()))
                .isTrue();
    }

    @Test
    @DisplayName("Explore uses only the controller's library")
    void exploreLeavesOpponentsLibraryUntouched() {
        Card ownLand = new Forest();
        Card opponentCard = new BrazenBuccaneers();
        harness.setLibrary(player1, List.of(ownLand));
        harness.setLibrary(player2, List.of(opponentCard));

        castBuccaneers();

        assertThat(gd.playerHands.get(player1.getId())).contains(ownLand);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(opponentCard);
    }

    private void castBuccaneers() {
        harness.setHand(player1, List.of(new BrazenBuccaneers()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities(); // resolve creature spell — ETB trigger goes on stack
        harness.passBothPriorities(); // resolve ETB explore trigger
    }

    private Permanent findBuccaneers() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Brazen Buccaneers"))
                .findFirst().orElse(null);
    }
}
