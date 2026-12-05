package com.github.laxika.magicalvibes.cards.c;

import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.Card;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.v.VexyrIchTekiksHeir;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VexyrIchTekiksHeir.class, CruciasTitanOfTheWaves.class, GrizzlyBears.class, HillGiant.class, Shock.class})
class CruciasTitanOfTheWavesTest extends BaseCardTest {

    @Test
    @DisplayName("Ambitious: discarding makes a Treasure and seeks a card with greater mana value")
    void ambitiousCreatesTreasureAndSeeksGreaterManaValueCard() {
        GrizzlyBears discarded = new GrizzlyBears();
        GrizzlyBears equal = new GrizzlyBears();
        HillGiant greater = new HillGiant();
        Shock lesser = new Shock();
        harness.addToBattlefield(player1, new CruciasTitanOfTheWaves());
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(equal, greater, lesser));

        resolveEndStepTrigger(true, "Ambitious");

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).contains(greater);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(equal, lesser);
    }

    @Test
    @DisplayName("Expedient: discarding makes a Treasure and seeks a card with lesser mana value")
    void expedientCreatesTreasureAndSeeksLesserManaValueCard() {
        GrizzlyBears discarded = new GrizzlyBears();
        GrizzlyBears equal = new GrizzlyBears();
        HillGiant greater = new HillGiant();
        Shock lesser = new Shock();
        harness.addToBattlefield(player1, new CruciasTitanOfTheWaves());
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(equal, greater, lesser));

        resolveEndStepTrigger(true, "Expedient");

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).contains(lesser);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(equal, greater);
    }

    @Test
    @DisplayName("Declining the discard does nothing")
    void decliningDoesNothing() {
        GrizzlyBears cardInHand = new GrizzlyBears();
        HillGiant libraryCard = new HillGiant();
        harness.addToBattlefield(player1, new CruciasTitanOfTheWaves());
        harness.setHand(player1, List.of(cardInHand));
        harness.setLibrary(player1, List.of(libraryCard));

        advanceToEndStep(player1);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(cardInHand);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    @DisplayName("The Treasure and the mode choice happen while the trigger that discarded is still resolving")
    void treasureAndModeChoiceHappenDuringTheSameResolutionAsTheDiscard() {
        GrizzlyBears discarded = new GrizzlyBears();
        HillGiant greater = new HillGiant();
        harness.addToBattlefield(player1, new CruciasTitanOfTheWaves());
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(greater));

        advanceToEndStep(player1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        harness.handleListChoice(player1, "Ambitious");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(greater);
    }

    private void resolveEndStepTrigger(boolean acceptDiscard, String mode) {
        advanceToEndStep(player1);
        harness.handleMayAbilityChosen(player1, acceptDiscard);
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, mode);
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The seek doesn't shuffle the library, and it triggers a \"whenever you seek\" ability")
    void seekDoesNotShuffleTheLibrary() {
        GrizzlyBears discarded = new GrizzlyBears();
        HillGiant greater = new HillGiant();
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            library.add(new Shock());
        }
        library.add(greater);
        harness.addToBattlefield(player1, new CruciasTitanOfTheWaves());
        harness.addToBattlefield(player1, new VexyrIchTekiksHeir());
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, library);
        List<Card> rest = List.copyOf(library.subList(0, 8));

        resolveEndStepTrigger(true, "Ambitious");
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).contains(greater);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(rest);
        assertThat(countPermanents(player1, "Phyrexian Golem")).isEqualTo(1);
    }
}
