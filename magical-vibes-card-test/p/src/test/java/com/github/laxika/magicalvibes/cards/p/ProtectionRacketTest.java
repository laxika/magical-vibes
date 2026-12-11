package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.e.EverybodyLives;
import com.github.laxika.magicalvibes.cards.s.SakuraTribeElder;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ProtectionRacket.class, SakuraTribeElder.class, Swamp.class, EverybodyLives.class})
class ProtectionRacketTest extends BaseCardTest {

    @Test
    @DisplayName("The opponent may pay life equal to the revealed card's mana value to exile it")
    void opponentPaysManaValueToExileRevealedCard() {
        SakuraTribeElder elder = new SakuraTribeElder();
        prepareUpkeep(elder);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player2, 18);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(elder);
        harness.assertNotInHand(player1, "Sakura-Tribe Elder");
    }

    @Test
    @DisplayName("If the opponent doesn't pay, the revealed card goes into your hand")
    void decliningPaymentPutsRevealedCardIntoHand() {
        SakuraTribeElder elder = new SakuraTribeElder();
        prepareUpkeep(elder);

        harness.handleMayAbilityChosen(player2, false);

        harness.assertLife(player2, 20);
        harness.assertInHand(player1, "Sakura-Tribe Elder");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(elder);
    }

    @Test
    @DisplayName("An opponent with too little life isn't asked and the card goes into your hand")
    void cannotPayAutomaticallyPutsRevealedCardIntoHand() {
        SakuraTribeElder elder = new SakuraTribeElder();
        harness.setLife(player2, 1);
        prepareUpkeep(elder);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertInHand(player1, "Sakura-Tribe Elder");
        harness.assertLife(player2, 1);
    }

    @Test
    @DisplayName("With an empty library nothing is revealed and nobody is asked")
    void emptyLibraryDoesNothing() {
        harness.addToBattlefield(player1, new ProtectionRacket());
        harness.setLibrary(player1, List.of());

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Paying zero life for a land exiles it")
    void payingZeroLifeExilesRevealedLand() {
        Swamp swamp = new Swamp();
        prepareUpkeep(swamp);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player2, 20);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(swamp);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertNotInHand(player1, "Swamp");
    }

    @Test
    @DisplayName("Declining to pay zero life puts the land into your hand")
    void decliningZeroLifePaymentPutsLandIntoHand() {
        Swamp swamp = new Swamp();
        prepareUpkeep(swamp);

        harness.handleMayAbilityChosen(player2, false);

        harness.assertLife(player2, 20);
        harness.assertInHand(player1, "Swamp");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(swamp);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Doesn't trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        SakuraTribeElder elder = new SakuraTribeElder();
        harness.addToBattlefield(player1, new ProtectionRacket());
        harness.setLibrary(player1, List.of(elder));

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(elder);
        harness.assertNotInHand(player1, "Sakura-Tribe Elder");
    }

    @Test
    @DisplayName("An opponent whose life can't change can't pay a positive mana value")
    void opponentWhoCannotLoseLifeCannotPayPositiveManaValue() {
        SakuraTribeElder elder = new SakuraTribeElder();
        harness.addToBattlefield(player1, new ProtectionRacket());
        harness.setLibrary(player1, List.of(elder));
        advanceToUpkeep(player1);

        harness.castFromHand(player2, new EverybodyLives(), "{1}{W}");
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertInHand(player1, "Sakura-Tribe Elder");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(elder);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An opponent whose life can't change can still pay zero life")
    void opponentWhoCannotLoseLifeCanStillPayZero() {
        Swamp swamp = new Swamp();
        harness.addToBattlefield(player1, new ProtectionRacket());
        harness.setLibrary(player1, List.of(swamp));
        advanceToUpkeep(player1);

        harness.castFromHand(player2, new EverybodyLives(), "{1}{W}");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player2, 20);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(swamp);
        harness.assertNotInHand(player1, "Swamp");
    }

    private void prepareUpkeep(Card topCard) {
        harness.addToBattlefield(player1, new ProtectionRacket());
        harness.setLibrary(player1, List.of(topCard));

        advanceToUpkeep(player1);
        resolveAllTriggers();
    }
}
