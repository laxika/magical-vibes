package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.a.AjaniSteadfast;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EntrustTheSpark.class, AjaniGoldmane.class, AjaniSteadfast.class, GrizzlyBears.class})
class EntrustTheSparkTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing a planeswalker searches a planeswalker card onto the battlefield")
    void sacrificeThenSearchPlaneswalker() {
        addPlaneswalker();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new AjaniSteadfast()));
        castEntrustTheSpark();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Ajani Goldmane");
        harness.assertInGraveyard(player1, "Ajani Goldmane");

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Ajani Steadfast");
        int index = IntStream.range(0, search.params().cards().size())
                .filter(i -> "Ajani Steadfast".equals(search.params().cards().get(i).getName()))
                .findFirst().orElseThrow();
        harness.handleCardChosen(player1, index);

        harness.assertOnBattlefield(player1, "Ajani Steadfast");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("Declining the sacrifice searches nothing")
    void decliningSearchesNothing() {
        addPlaneswalker();
        harness.setLibrary(player1, List.of(new AjaniSteadfast()));
        castEntrustTheSpark();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "Ajani Goldmane");
        harness.assertNotOnBattlefield(player1, "Ajani Steadfast");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Ajani Steadfast");
    }

    @Test
    @DisplayName("Without a planeswalker to sacrifice, no planeswalker is searched for")
    void noPlaneswalkerToSacrifice() {
        harness.setLibrary(player1, List.of(new AjaniSteadfast()));
        castEntrustTheSpark();

        assertThat(gd.interaction.activeInteraction()).isNull();

        harness.assertNotOnBattlefield(player1, "Ajani Steadfast");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Ajani Steadfast");
    }

    private void addPlaneswalker() {
        harness.addToBattlefieldAndReturn(player1, new AjaniGoldmane())
                .setCounterCount(CounterType.LOYALTY, 4);
    }

    private void castEntrustTheSpark() {
        harness.setHand(player1, List.of(new EntrustTheSpark()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }
}
