package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FblthpKnowsTheWay.class, Forest.class, Island.class, Mountain.class, Plains.class, Swamp.class,
        GrizzlyBears.class})
class FblthpKnowsTheWayTest extends BaseCardTest {

    @Test
    @DisplayName("Power equals the number of basic land types among lands you control; toughness stays 2")
    void powerEqualsDomain() {
        Permanent fblthp = harness.addToBattlefieldAndReturn(player1, new FblthpKnowsTheWay());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new Swamp());

        assertThat(gqs.getEffectivePower(gd, fblthp)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, fblthp)).isEqualTo(2);
    }

    @Test
    @DisplayName("With no lands its power is 0")
    void powerZeroWithoutLands() {
        Permanent fblthp = harness.addToBattlefieldAndReturn(player1, new FblthpKnowsTheWay());

        assertThat(gqs.getEffectivePower(gd, fblthp)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, fblthp)).isEqualTo(2);
    }

    @Test
    @DisplayName("Enters trigger searches for up to X basic lands with different names into hand")
    void searchesUpToXDifferentBasics() {
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Island(), new Mountain(),
                new GrizzlyBears()));
        castFblthp(2);

        assertThat(offeredNames()).containsExactlyInAnyOrder("Forest", "Forest", "Island", "Mountain");
        harness.handleCardChosen(player1, offeredNames().indexOf("Forest"));

        assertThat(offeredNames()).containsExactlyInAnyOrder("Island", "Mountain");
        harness.handleCardChosen(player1, offeredNames().indexOf("Island"));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Island");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Mountain", "Grizzly Bears");
    }

    @Test
    @DisplayName("May stop before finding X basic lands")
    void mayFindFewer() {
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Plains()));
        castFblthp(3);

        harness.handleCardChosen(player1, offeredNames().indexOf("Plains"));
        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Plains");
    }

    @Test
    @DisplayName("X=0 finds no cards")
    void xZeroFindsNothing() {
        harness.setLibrary(player1, List.of(new Forest(), new Island()));
        castFblthp(0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        harness.assertOnBattlefield(player1, "Fblthp, Knows the Way");
    }

    private void castFblthp(int x) {
        harness.setHand(player1, List.of(new FblthpKnowsTheWay()));
        harness.addMana(player1, ManaColor.GREEN, x + 2);
        harness.castCreatureForX(player1, 0, x, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private List<String> offeredNames() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().stream().map(Card::getName).toList();
    }
}
