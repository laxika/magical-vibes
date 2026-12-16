package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.o.OkaunEyeOfChaos;
import com.github.laxika.magicalvibes.cards.s.SorcerersStrongbox;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ZndrspltEyeOfWisdom.class, OkaunEyeOfChaos.class, GrizzlyBears.class,
        SorcerersStrongbox.class, ObNixilisUnshackled.class, LeoninArbiter.class, PsychogenicProbe.class})
class ZndrspltEyeOfWisdomTest extends BaseCardTest {

    @Test
    @DisplayName("Partner with lets the target player search for Okaun")
    void partnerWithSearchesTargetPlayersLibrary() {
        Card okaun = new OkaunEyeOfChaos();
        harness.setLibrary(player2, List.of(okaun));
        harness.setHand(player2, List.of());

        harness.enterBattlefieldAndReturn(player1, new ZndrspltEyeOfWisdom());
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice targetChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(targetChoice).isNotNull();
        assertThat(targetChoice.playerId()).isEqualTo(player1.getId());
        assertThat(targetChoice.validPlayerIds()).contains(player2.getId());

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(okaun);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("At the beginning of combat, Zndrsplt flips until a loss and draws for each win")
    void flipsUntilLossAtBeginningOfCombat() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, cards(50));
        harness.addToBattlefield(player1, new ZndrspltEyeOfWisdom());

        advanceToBeginningOfCombat(player1);
        resolveAllTriggers();

        long wins = gd.gameLog.stream()
                .filter(entry -> entry.plainText().contains("wins the coin flip for Zndrsplt, Eye of Wisdom"))
                .count();
        long losses = gd.gameLog.stream()
                .filter(entry -> entry.plainText().contains("loses the coin flip for Zndrsplt, Eye of Wisdom"))
                .count();
        assertThat(losses).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize((int) wins);
    }

    @Test
    @DisplayName("Zndrsplt draws when another player wins a coin flip")
    void drawsWhenAnotherPlayerWinsCoinFlip() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addToBattlefield(player1, new ZndrspltEyeOfWisdom());
        harness.addToBattlefield(player2, new SorcerersStrongbox());
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        boolean won = gameLogContains("wins the coin flip for Sorcerer's Strongbox");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(won ? 1 : 0);
    }

    @Test
    @DisplayName("The targeted player may decline the partner search without shuffling")
    void targetPlayerMayDeclinePartnerSearch() {
        Card okaun = new OkaunEyeOfChaos();
        harness.setLibrary(player2, List.of(okaun));
        harness.setHand(player2, List.of());
        harness.enterBattlefieldAndReturn(player1, new ZndrspltEyeOfWisdom());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(okaun);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gameLogContains("library is shuffled")).isFalse();
    }

    @Test
    @DisplayName("An accepted partner search shuffles even when Okaun is absent")
    void partnerSearchWithoutMatchingCardStillShuffles() {
        Card otherCard = new ZndrspltEyeOfWisdom();
        harness.setLibrary(player1, List.of(otherCard));
        harness.setHand(player1, List.of());
        harness.enterBattlefieldAndReturn(player1, new ZndrspltEyeOfWisdom());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(otherCard);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gameLogContains("Alice's library is shuffled")).isTrue();
    }

    @Test
    @DisplayName("An accepted partner search finding no Okaun is still a search: an opponent's Ob Nixilis triggers once")
    void partnerSearchWithoutMatchingCardIsRecorded() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLife(player1, 30);
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of());
        harness.enterBattlefieldAndReturn(player1, new ZndrspltEyeOfWisdom());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("An accepted partner search of an empty library is still a search: Ob Nixilis triggers once")
    void partnerSearchOfEmptyLibraryIsRecorded() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLife(player1, 30);
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of());
        harness.enterBattlefieldAndReturn(player1, new ZndrspltEyeOfWisdom());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The target player may fail to find Okaun even when it is in their library")
    void partnerSearchMayFailToFindMatchingCard() {
        Card okaun = new OkaunEyeOfChaos();
        harness.setLibrary(player1, List.of(okaun));
        harness.setHand(player1, List.of());
        harness.enterBattlefieldAndReturn(player1, new ZndrspltEyeOfWisdom());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(okaun);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gameLogContains("Library is shuffled")).isTrue();
    }

    @Test
    @DisplayName("Zndrsplt does not flip coins at the beginning of an opponent's combat")
    void doesNotFlipDuringOpponentsCombat() {
        harness.setHand(player1, List.of());
        harness.addToBattlefield(player1, new ZndrspltEyeOfWisdom());

        advanceToBeginningOfCombat(player2);
        resolveAllTriggers();

        assertThat(gameLogContains("coin flip for Zndrsplt, Eye of Wisdom")).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Both controllers draw once for each win in a single flip-until-loss ability")
    void eachZndrspltDrawsForEveryWin() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        List<Card> library1 = IntStream.range(0, 50)
                .mapToObj(index -> (Card) new ZndrspltEyeOfWisdom()).toList();
        List<Card> library2 = IntStream.range(0, 50)
                .mapToObj(index -> (Card) new ZndrspltEyeOfWisdom()).toList();
        harness.setLibrary(player1, library1);
        harness.setLibrary(player2, library2);
        harness.addToBattlefield(player1, new ZndrspltEyeOfWisdom());
        harness.addToBattlefield(player2, new ZndrspltEyeOfWisdom());

        advanceToBeginningOfCombat(player1);
        resolveAllTriggers();

        long wins = gd.gameLog.stream()
                .filter(entry -> entry.plainText().contains("wins the coin flip for Zndrsplt, Eye of Wisdom"))
                .count();
        assertThat(gd.playerHands.get(player1.getId())).hasSize((int) wins);
        assertThat(gd.playerHands.get(player2.getId())).hasSize((int) wins);
        assertThat(gameLogContains("Bob wins the coin flip for Zndrsplt, Eye of Wisdom")).isFalse();
        assertThat(gameLogContains("Bob loses the coin flip for Zndrsplt, Eye of Wisdom")).isFalse();
    }

    private void advanceToBeginningOfCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }

    private List<Card> cards(int count) {
        return IntStream.range(0, count)
                .mapToObj(index -> (Card) new GrizzlyBears())
                .toList();
    }

    @Test
    @DisplayName("A target player who can't search isn't asked: nothing is searched, shuffled or recorded")
    void preventedPartnerSearchIsNotOffered() {
        Card okaun = new OkaunEyeOfChaos();
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(okaun));
        harness.setHand(player1, List.of());
        harness.enterBattlefieldAndReturn(player1, new ZndrspltEyeOfWisdom());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(okaun);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
        harness.assertLife(player1, 20);
    }
}
