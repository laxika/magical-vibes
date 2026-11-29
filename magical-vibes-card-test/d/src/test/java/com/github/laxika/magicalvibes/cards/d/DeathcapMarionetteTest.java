package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DeathcapMarionette.class, Forest.class})
class DeathcapMarionetteTest extends BaseCardTest {

    @Test
    void acceptingEnterTheBattlefieldTriggerMillsTwoCards() {
        castDeathcapMarionette();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    void decliningEnterTheBattlefieldTriggerDoesNotMill() {
        castDeathcapMarionette();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With one card left, the enter trigger offers no mill prompt and mills nothing (CR 701.17b)")
    void oneCardLeftOffersNoMillPrompt() {
        Forest remaining = new Forest();
        castDeathcapMarionetteAndResolveTriggers(List.of(remaining));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With an empty library, the enter trigger offers no mill prompt and resolves (CR 701.17b)")
    void emptyLibraryOffersNoMillPrompt() {
        castDeathcapMarionetteAndResolveTriggers(List.of());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void acceptingTriggerMillsOnlyTopTwoCardsOfControllersLibrary() {
        Forest first = new Forest();
        Forest second = new Forest();
        Forest third = new Forest();
        Forest opponentsCard = new Forest();
        harness.setLibrary(player2, List.of(opponentsCard));
        castDeathcapMarionette(List.of(first, second, third));

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentsCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    private void castDeathcapMarionette() {
        castDeathcapMarionette(List.of(new Forest(), new Forest()));
    }

    private void castDeathcapMarionette(List<Forest> library) {
        castDeathcapMarionetteAndResolveTriggers(library);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    private void castDeathcapMarionetteAndResolveTriggers(List<Forest> library) {
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new DeathcapMarionette()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }
}
