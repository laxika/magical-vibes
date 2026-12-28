package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrizzlyBears.class, Ornithopter.class, VisionQuest.class, VivVisionTeenSynthezoid.class,
        GrafdiggersCage.class,
        OppositionAgent.class,
        PsychogenicProbe.class})
class VisionQuestTest extends BaseCardTest {

    @Test
    @DisplayName("Searches the graveyard and puts the artifact creature onto the battlefield without haste at X=0")
    void searchesGraveyardWithoutHasteAtZero() {
        Card ornithopter = new Ornithopter();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(ornithopter));
        castVisionQuest(0);

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice.params().cards()).containsExactly(ornithopter);

        harness.handleCardFound(player1, ornithopter);

        Permanent found = findPermanent(player1, "Ornithopter");
        assertThat(found.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, found, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Searches the library, adds X counters, and grants haste when X is at least four")
    void searchesLibraryWithCountersAndHasteAtFour() {
        Card ornithopter = new Ornithopter();
        harness.setLibrary(player1, List.of(ornithopter, new GrizzlyBears()));
        harness.setGraveyard(player1, List.of());
        castVisionQuest(4);

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice.params().cards()).containsExactly(ornithopter);

        harness.handleCardFound(player1, ornithopter);

        Permanent found = findPermanent(player1, "Ornithopter");
        assertThat(found.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, found, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Finding no card must not grant haste to an existing creature")
    void noMatchDoesNotGrantHaste() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of());

        castVisionQuest(4);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Grizzly Bears"), Keyword.HASTE)).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Failing to find a library card must not grant haste to an existing creature")
    void decliningSearchDoesNotGrantHaste() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Ornithopter()));
        harness.setGraveyard(player1, List.of());

        castVisionQuest(4);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, -1);

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Grizzly Bears"), Keyword.HASTE)).isFalse();
        harness.assertNotOnBattlefield(player1, "Ornithopter");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Leaving the library out, it takes the only match in the graveyard and doesn't search or shuffle the library")
    void withoutTheLibraryNothingIsShuffled() {
        Card ornithopter = new Ornithopter();
        Card libraryOrnithopter = new Ornithopter();
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(libraryOrnithopter));
        harness.setGraveyard(player1, List.of(ornithopter));

        castVisionQuest(4);
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Ornithopter").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryOrnithopter);
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isFalse();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The searched library is shuffled once, after the creature entered")
    void searchedLibraryIsShuffledOnce() {
        Card ornithopter = new Ornithopter();
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player1, List.of(ornithopter));

        castVisionQuest(1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, ornithopter);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Ornithopter");
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isTrue();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Under Grafdigger's Cage the creature found stays in the graveyard, nothing gains haste and the library is shuffled")
    void foundCreatureThatCannotEnterStays() {
        Card ornithopter = new Ornithopter();
        harness.addToBattlefield(player2, new GrafdiggersCage());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player1, List.of(ornithopter));

        castVisionQuest(4);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, ornithopter);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertNotOnBattlefield(player1, "Ornithopter");
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Under an opponent's Opposition Agent a creature found in the graveyard is exiled and never enters")
    void oppositionAgentExilesAGraveyardFind() {
        Card ornithopter = new Ornithopter();
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player1, List.of(ornithopter));

        castVisionQuest(4);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player2, ornithopter);

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertNotInGraveyard(player1, "Ornithopter");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(ornithopter);
        assertThat(ExilePlayPermissions.holder(gd, ornithopter.getId())).isEqualTo(player2.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An artifact creature with mana value exactly X is eligible and has no haste at X=3")
    void includesManaValueEqualToX() {
        Card viv = new VivVisionTeenSynthezoid();
        harness.setLibrary(player1, List.of(viv));
        harness.setGraveyard(player1, List.of());

        castVisionQuest(3);
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice.params().cards()).containsExactly(viv);
        harness.handleCardFound(player1, viv);

        Permanent found = findPermanent(player1, "Viv Vision, Teen Synthezoid");
        assertThat(found.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, found, Keyword.HASTE)).isFalse();
        harness.assertNotInGraveyard(player1, "Viv Vision, Teen Synthezoid");
    }

    @Test
    @DisplayName("Artifact creatures above X are excluded from both search zones")
    void excludesManaValueAboveX() {
        Card ornithopter = new Ornithopter();
        harness.setLibrary(player1, List.of(new VivVisionTeenSynthezoid(), ornithopter));
        harness.setGraveyard(player1, List.of(new VivVisionTeenSynthezoid()));

        castVisionQuest(2);
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice.params().cards()).containsExactly(ornithopter);
        harness.handleCardFound(player1, ornithopter);

        assertThat(findPermanent(player1, "Ornithopter").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(2);
        harness.assertNotOnBattlefield(player1, "Viv Vision, Teen Synthezoid");
        harness.assertInGraveyard(player1, "Viv Vision, Teen Synthezoid");
    }

    @Test
    @DisplayName("Haste is granted only to the creature found, even when another creature is controlled")
    void grantsHasteOnlyToFoundCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card ornithopter = new Ornithopter();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(ornithopter));

        castVisionQuest(4);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, ornithopter);

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Ornithopter"), Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Grizzly Bears"), Keyword.HASTE)).isFalse();
        harness.assertNotInGraveyard(player1, "Ornithopter");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Ornithopter"), Keyword.HASTE)).isFalse();
        assertThat(findPermanent(player1, "Ornithopter").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(4);
    }

    private void castVisionQuest(int xValue) {
        harness.setHand(player1, List.of(new VisionQuest()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, xValue);
        harness.castAndResolveSorcery(player1, 0, xValue);
    }
}
