package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.c.CosisTrickster;
import com.github.laxika.magicalvibes.cards.d.DevotedRetainer;
import com.github.laxika.magicalvibes.cards.l.LanternKami;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Mindblaze.class, DevotedRetainer.class, LanternKami.class, Mountain.class})
class MindblazeTest extends BaseCardTest {

    private void giveMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
    }

    private void castAt(List<Card> library) {
        harness.setLibrary(player2, library);
        harness.setHand(player1, List.of(new Mindblaze()));
        giveMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        harness.setHand(player1, List.of(new Mindblaze()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Resolving prompts the caster for a card name, then a number")
    void promptsForNameThenNumber() {
        castAt(new ArrayList<>(List.of(new DevotedRetainer(), new LanternKami())));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Devoted Retainer");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        assertThat(((PendingInteraction.XValueChoice) gd.interaction.activeInteraction()).minValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deals 8 damage when the library holds exactly the chosen number of copies")
    void dealsEightOnExactMatch() {
        castAt(new ArrayList<>(List.of(
                new DevotedRetainer(), new DevotedRetainer(), new LanternKami())));

        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 2);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(12);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Deals no damage when the count does not match the chosen number")
    void noDamageOnMiss() {
        castAt(new ArrayList<>(List.of(
                new DevotedRetainer(), new DevotedRetainer(), new LanternKami())));

        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 1);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(3);
    }

    @Test
    @DisplayName("A name with no copies in the library never matches a positive guess")
    void noCopiesNeverMatches() {
        harness.setLibrary(player1, new ArrayList<>(List.of(new DevotedRetainer())));
        castAt(new ArrayList<>(List.of(new LanternKami(), new LanternKami())));

        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 1);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Deals no damage for a positive guess against an empty library")
    void emptyLibraryDoesNotMatchPositiveGuess() {
        harness.setLibrary(player1, new ArrayList<>(List.of(new DevotedRetainer())));
        castAt(new ArrayList<>());

        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 1);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Rejects a non-positive number choice")
    void rejectsZeroNumberChoice() {
        harness.setLibrary(player1, new ArrayList<>(List.of(new DevotedRetainer())));
        castAt(new ArrayList<>());

        harness.handleListChoice(player1, "Devoted Retainer");

        assertThatThrownBy(() -> harness.handleXValueChosen(player1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Rejects a land name choice")
    void rejectsLandNameChoice() {
        harness.setLibrary(player1, new ArrayList<>(List.of(new Mountain())));
        castAt(new ArrayList<>(List.of(new Mountain())));

        assertThatThrownBy(() -> harness.handleListChoice(player1, "Mountain"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Rejects a land name even when no card with that name is in the game")
    void rejectsLandNameAbsentFromGame() {
        castAt(new ArrayList<>(List.of(new DevotedRetainer())));

        assertThatThrownBy(() -> harness.handleListChoice(player1, "Mountain"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A guess above the number of copies in a one-card library deals no damage")
    void guessAboveLibraryCountMisses() {
        castAt(new ArrayList<>(List.of(new DevotedRetainer())));
        harness.handleListChoice(player1, "Devoted Retainer");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        harness.handleXValueChosen(player1, 2);

        harness.assertLife(player2, 20);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The target player reveals every card of their library, which stays in the library")
    void revealsWholeLibrary() {
        castAt(new ArrayList<>(List.of(new LanternKami(), new LanternKami(), new DevotedRetainer())));

        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 1);

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(line -> line.contains("reveals Lantern Kami, Lantern Kami, Devoted Retainer"));
        harness.assertLife(player2, 12);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Counts only the target player's library, not the caster's")
    void countsOnlyTargetLibrary() {
        harness.setLibrary(player1, new ArrayList<>(List.of(new DevotedRetainer(), new DevotedRetainer())));
        castAt(new ArrayList<>(List.of(new DevotedRetainer())));

        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 1);

        harness.assertLife(player2, 12);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The caster may target their own library and takes the damage on an exact match")
    void canTargetSelf() {
        harness.setLibrary(player1, List.of(new DevotedRetainer(), new LanternKami()));
        harness.setHand(player1, List.of(new Mindblaze()));
        giveMana();

        harness.castAndResolveSorcery(player1, 0, player1.getId());
        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 1);

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 20);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        harness.assertInGraveyard(player1, "Mindblaze");
    }

    @Test
    @CardUsed(CosisTrickster.class)
    @DisplayName("The target player's shuffle is a shuffle that abilities see (CR 701.24a)")
    void shuffleTriggersShuffleAbilities() {
        Permanent trickster = harness.addToBattlefieldAndReturn(player1, new CosisTrickster());
        castAt(new ArrayList<>(List.of(new DevotedRetainer(), new LanternKami())));

        harness.handleListChoice(player1, "Devoted Retainer");
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(trickster.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
