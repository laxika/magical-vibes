package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HexhavenInvigorator.class, Shock.class, Island.class, Mountain.class, Plains.class, GreenwoodSentinel.class})
class HexhavenInvigoratorTest extends BaseCardTest {

    @Test
    @DisplayName("Being dealt 2 damage lets its controller search for up to two land cards that enter tapped")
    void searchesForThatManyLandsTapped() {
        setupAndShock();

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .allMatch(c -> c.hasType(CardType.LAND));
        harness.handleCardChosen(player2, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        List<Permanent> lands = lands();
        assertThat(lands).hasSize(2).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Declining the trigger searches for nothing")
    void decliningSearchesNothing() {
        setupAndShock();

        harness.handleMayAbilityChosen(player2, false);

        assertThat(lands()).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(4);
    }

    private void setupAndShock() {
        harness.addToBattlefield(player2, new HexhavenInvigorator());
        harness.setLibrary(player2, List.of(new Island(), new Mountain(), new Plains(), new GreenwoodSentinel()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player2, "Hexhaven Invigorator"));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    private List<Permanent> lands() {
        return gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .toList();
    }
}
