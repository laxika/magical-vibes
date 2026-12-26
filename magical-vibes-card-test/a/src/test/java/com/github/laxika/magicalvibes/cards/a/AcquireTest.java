package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CompositeGolem;
import com.github.laxika.magicalvibes.cards.e.EarlyFrost;
import com.github.laxika.magicalvibes.cards.g.GraftedWargear;
import com.github.laxika.magicalvibes.cards.i.IchorWellspring;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Acquire.class, CompositeGolem.class, EarlyFrost.class, GraftedWargear.class, IchorWellspring.class})
class AcquireTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a chosen artifact from an opponent's library onto the battlefield under your control")
    void putsChosenArtifactOntoBattlefieldUnderYourControl() {
        harness.setLibrary(player2, List.of(new EarlyFrost(), new GraftedWargear()));
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(1);

        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Grafted Wargear");
        harness.assertNotOnBattlefield(player2, "Grafted Wargear");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1)
                .anyMatch(card -> card.getName().equals("Early Frost"));
        assertThat(gameLogContains(gd.playerIdToName.get(player2.getId()) + " shuffles their library.")).isTrue();
        harness.assertInGraveyard(player1, "Acquire");
    }

    @Test
    @DisplayName("May decline to find an artifact")
    void mayDeclineToFindArtifact() {
        harness.setLibrary(player2, List.of(new GraftedWargear(), new EarlyFrost()));
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, -1);

        harness.assertNotOnBattlefield(player1, "Grafted Wargear");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2)
                .anyMatch(card -> card.getName().equals("Grafted Wargear"));
        assertThat(gameLogContains("shuffles their library.")).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Acquire");
    }

    @Test
    @DisplayName("Does not prompt when the target library has no artifact")
    void noArtifactDoesNotPrompt() {
        harness.setLibrary(player2, List.of(new EarlyFrost()));
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        harness.assertNotOnBattlefield(player1, "Grafted Wargear");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1)
                .anyMatch(card -> card.getName().equals("Early Frost"));
        assertThat(gameLogContains("shuffles their library.")).isTrue();
        harness.assertInGraveyard(player1, "Acquire");
    }

    @Test
    @DisplayName("An empty opponent library still shuffles without prompting")
    void emptyLibraryStillShuffles() {
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gameLogContains("shuffles their library.")).isTrue();
        harness.assertInGraveyard(player1, "Acquire");
    }

    @Test
    @DisplayName("Takes exactly one artifact and leaves the other in the opponent's library")
    void takesOnlyOneArtifact() {
        GraftedWargear first = new GraftedWargear();
        GraftedWargear second = new GraftedWargear();
        harness.setLibrary(player2, List.of(first, second));
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(first, second);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getId().equals(second.getId()))
                .hasSize(1)
                .allMatch(permanent -> !permanent.isTapped());
        harness.assertNotOnBattlefield(player2, "Grafted Wargear");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(first);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gameLogContains(gd.playerIdToName.get(player2.getId()) + " shuffles their library.")).isTrue();
        harness.assertInGraveyard(player1, "Acquire");
    }

    @Test
    @DisplayName("An artifact creature card can be found and enters under your control")
    void findsArtifactCreature() {
        CompositeGolem golem = new CompositeGolem();
        GraftedWargear wargear = new GraftedWargear();
        harness.setLibrary(player2, List.of(new EarlyFrost(), golem, wargear));
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(golem, wargear);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Composite Golem");
        harness.assertNotOnBattlefield(player2, "Composite Golem");
        harness.assertNotOnBattlefield(player1, "Grafted Wargear");
    }

    @Test
    @DisplayName("A noncreature artifact's enters ability triggers under your control (CR 603.6a)")
    void noncreatureArtifactEntersAbilityTriggers() {
        harness.setLibrary(player1, List.of(new EarlyFrost()));
        harness.setLibrary(player2, List.of(new IchorWellspring()));
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Ichor Wellspring");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Early Frost");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot target yourself")
    void cannotTargetYourself() {
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
