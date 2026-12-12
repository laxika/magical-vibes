package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SomethingWorthSaving.class, GrizzlyBears.class, Forest.class, Shock.class})
class SomethingWorthSavingTest extends BaseCardTest {

    @BeforeEach
    void setUp() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Test
    @DisplayName("Mills four, puts a chosen permanent card into hand, and gains 1 life")
    void millsReturnsPermanentAndGainsLife() {
        GrizzlyBears bears = new GrizzlyBears();
        setTopCards(bears, new Shock(), new Shock(), new Shock());
        int life = gd.getLife(player1.getId());

        cast();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.getLife(player1.getId())).isEqualTo(life + 1);
    }

    @Test
    @DisplayName("A land is a permanent card and can be put into hand")
    void returnsLand() {
        Forest forest = new Forest();
        setTopCards(forest, new Shock(), new Shock(), new Shock());

        cast();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(forest);
    }

    @Test
    @DisplayName("Offers no choice when no permanent card is milled, still gains 1 life")
    void noPermanentMilled() {
        setTopCards(new Shock(), new Shock(), new Shock(), new Shock());
        int life = gd.getLife(player1.getId());

        cast();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getLife(player1.getId())).isEqualTo(life + 1);
    }

    @Test
    @DisplayName("May decline to put a card into hand and still gains 1 life")
    void mayDecline() {
        GrizzlyBears bears = new GrizzlyBears();
        setTopCards(bears, new Forest(), new Shock(), new Shock());
        int life = gd.getLife(player1.getId());

        cast();
        chooseOfferedCards(player1);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getLife(player1.getId())).isEqualTo(life + 1);
    }

    private void cast() {
        harness.setHand(player1, List.of(new SomethingWorthSaving()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
    }

    private void setTopCards(Card... cards) {
        harness.setLibrary(player1, List.of(cards));
    }
}
