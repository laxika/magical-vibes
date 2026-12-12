package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IsamaruHoundOfKonda;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FateshaperAspirant.class, GrizzlyBears.class, IsamaruHoundOfKonda.class})
class FateshaperAspirantTest extends BaseCardTest {

    private static final String RETURN = "Return target legendary card from your graveyard to your hand";
    private static final String COUNTER =
            "Put a +1/+1 counter on target creature. It gains vigilance and indestructible until end of turn";

    @Test
    @DisplayName("Return mode puts a legendary card from your graveyard into your hand")
    void returnsLegendaryCard() {
        IsamaruHoundOfKonda legend = new IsamaruHoundOfKonda();
        harness.setGraveyard(player1, List.of(legend));

        enterAspirant();
        harness.handleListChoice(player1, RETURN);
        harness.handleMultipleCardsChosen(player1, List.of(legend.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Isamaru, Hound of Konda");
        harness.assertNotInGraveyard(player1, "Isamaru, Hound of Konda");
    }

    @Test
    @DisplayName("Only legendary cards in your own graveyard can be targeted")
    void onlyOffersOwnLegendaryCards() {
        IsamaruHoundOfKonda legend = new IsamaruHoundOfKonda();
        harness.setGraveyard(player1, List.of(legend, new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new IsamaruHoundOfKonda()));

        enterAspirant();
        harness.handleListChoice(player1, RETURN);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).containsExactly(legend);
    }

    @Test
    @DisplayName("Counter mode adds a +1/+1 counter and grants vigilance and indestructible until end of turn")
    void countersAndGrantsKeywords() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        enterAspirant();
        harness.handleListChoice(player1, COUNTER);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.passUntil(TurnStep.CLEANUP);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    private void enterAspirant() {
        harness.castFromHand(player1, new FateshaperAspirant(), "{4}{W}");
        harness.passBothPriorities();
    }
}
