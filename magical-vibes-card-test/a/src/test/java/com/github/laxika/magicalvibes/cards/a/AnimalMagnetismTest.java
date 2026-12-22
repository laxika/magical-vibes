package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnimalMagnetism.class, ElvishWarrior.class, Shock.class, Forest.class, GrafdiggersCage.class})
class AnimalMagnetismTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent chooses a revealed creature, which enters under the controller's control")
    void opponentChoosesCreatureForBattlefield() {
        Card firstCreature = new ElvishWarrior();
        Card nonCreatureOne = new Shock();
        Card secondCreature = new ElvishWarrior();
        Card nonCreatureTwo = new Forest();
        Card nonCreatureThree = new Shock();
        Card untouched = new Shock();
        Card spell = new AnimalMagnetism();
        harness.setLibrary(player1, List.of(
                firstCreature, nonCreatureOne, secondCreature, nonCreatureTwo, nonCreatureThree, untouched));
        harness.castFromHand(player1, spell, "{4}{G}");
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validCardIds()).containsExactly(firstCreature.getId(), secondCreature.getId());
        assertThat(choice.minCount()).isEqualTo(1);
        assertThat(choice.maxCount()).isEqualTo(1);

        harness.handleMultipleCardsChosen(player2, List.of(secondCreature.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard())
                .containsExactly(secondCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(spell, firstCreature, nonCreatureOne,
                        nonCreatureTwo, nonCreatureThree);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The opponent must choose exactly one revealed creature and can retry an invalid choice")
    void opponentMustChooseExactlyOneRevealedCreature() {
        Card firstCreature = new ElvishWarrior();
        Card secondCreature = new ElvishWarrior();
        Card nonCreature = new Shock();
        Card unrevealedCreature = new ElvishWarrior();
        Card spell = new AnimalMagnetism();
        harness.setLibrary(player1, List.of(firstCreature, secondCreature, nonCreature,
                new Forest(), new Shock(), unrevealedCreature));
        harness.castFromHand(player1, spell, "{4}{G}");
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(firstCreature.getId()))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2,
                List.of())).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2,
                List.of(firstCreature.getId(), secondCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2,
                List.of(nonCreature.getId()))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2,
                List.of(unrevealedCreature.getId()))).isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player2, List.of(firstCreature.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard())
                .containsExactly(firstCreature);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(spell, secondCreature, nonCreature)
                .hasSize(5);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unrevealedCreature);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("If no creature is revealed, all revealed cards go to the graveyard")
    void noCreatureIsRevealed() {
        Card first = new Shock();
        Card second = new Forest();
        Card third = new Shock();
        Card fourth = new Forest();
        Card fifth = new Shock();
        Card spell = new AnimalMagnetism();
        harness.setLibrary(player1, List.of(first, second, third, fourth, fifth));
        harness.castFromHand(player1, spell, "{4}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(spell, first, second, third, fourth, fifth);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A short library reveals all remaining cards, and a lone revealed creature is put onto the battlefield unasked")
    void shortLibraryRevealsAllRemainingCards() {
        Card creature = new ElvishWarrior();
        Card nonCreature = new Shock();
        Card anotherNonCreature = new Forest();
        AnimalMagnetism spell = new AnimalMagnetism();
        harness.setLibrary(player1, List.of(creature, nonCreature, anotherNonCreature));
        harness.castFromHand(player1, spell, "{4}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard())
                .containsExactly(creature);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(spell, nonCreature, anotherNonCreature);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With Grafdigger's Cage on the battlefield, the chosen creature stays in the library and only the rest go to the graveyard")
    void chosenCreatureThatCantEnterStaysInLibrary() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card chosen = new ElvishWarrior();
        Card otherCreature = new ElvishWarrior();
        Card nonCreature = new Shock();
        Card spell = new AnimalMagnetism();
        harness.setLibrary(player1, List.of(chosen, otherCreature, nonCreature));
        harness.castFromHand(player1, spell, "{4}{G}");
        harness.passBothPriorities();

        harness.handleMultipleCardsChosen(player2, List.of(chosen.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(chosen);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(spell, otherCreature, nonCreature);
    }

    @Test
    @DisplayName("An empty library resolves without opening a choice")
    void emptyLibraryResolvesWithoutChoice() {
        AnimalMagnetism spell = new AnimalMagnetism();
        harness.setLibrary(player1, List.of());
        harness.castFromHand(player1, spell, "{4}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }
}
