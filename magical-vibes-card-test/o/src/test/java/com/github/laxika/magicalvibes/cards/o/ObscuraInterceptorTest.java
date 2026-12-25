package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ObscuraInterceptor.class, GrizzlyBears.class, Mountain.class, Murder.class})
class ObscuraInterceptorTest extends BaseCardTest {

    @Test
    void enteringConnivesAndReturnsTargetSpell() {
        Card targetSpell = castTargetSpellAndInterceptor(new GrizzlyBears(), new Mountain());
        discardByName("Grizzly Bears");

        Permanent interceptor = findPermanent(player1, "Obscura Interceptor");
        assertThat(interceptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);

        harness.handleMultiplePermanentsChosen(player1, List.of(targetSpell.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    void enteringStillReturnsTargetSpellWhenLandIsDiscarded() {
        Card targetSpell = castTargetSpellAndInterceptor(new Mountain(), new GrizzlyBears());
        discardByName("Mountain");

        Permanent interceptor = findPermanent(player1, "Obscura Interceptor");
        assertThat(interceptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);

        harness.handleMultiplePermanentsChosen(player1, List.of(targetSpell.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    void mayChooseNotToReturnASpell() {
        Card targetSpell = castTargetSpellAndInterceptor(new Mountain(), new GrizzlyBears());
        discardByName("Mountain");
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(targetSpell.getId()));
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
    }

    @Test
    void connivesWithoutAnySpellToReturn() {
        harness.setLibrary(player1, List.of(new Mountain()));
        harness.castFromHand(player1, new ObscuraInterceptor(), "{1}{W}{U}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        discardByName("Mountain");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertOnBattlefield(player1, "Obscura Interceptor");
    }

    @Test
    void stillConnivesAndReturnsSpellAfterLeavingBattlefield() {
        ObscuraInterceptor targetSpell = new ObscuraInterceptor();
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, targetSpell, "{1}{W}{U}{B}");
        harness.passPriority(player2);
        harness.castFromHand(player1, new ObscuraInterceptor(), "{1}{W}{U}{B}");
        harness.setLibrary(player1, List.of(new Mountain()));
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0,
                harness.getPermanentId(player1, "Obscura Interceptor"));
        harness.assertInGraveyard(player1, "Obscura Interceptor");
        harness.passBothPriorities();
        discardByName("Mountain");
        harness.handleMultiplePermanentsChosen(player1, List.of(targetSpell.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player2, "Obscura Interceptor");
        harness.assertInGraveyard(player1, "Mountain");
        assertThat(gd.stack).isEmpty();
    }

    private Card castTargetSpellAndInterceptor(Card drawnCard, Card cardToKeep) {
        GrizzlyBears targetSpell = new GrizzlyBears();

        harness.setHand(player1, List.of(new ObscuraInterceptor(), cardToKeep));
        harness.setLibrary(player1, List.of(drawnCard));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, targetSpell, "{1}{G}");
        harness.passPriority(player2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        return targetSpell;
    }

    private void discardByName(String cardName) {
        List<Card> hand = gd.playerHands.get(player1.getId());
        int index = -1;
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getName().equals(cardName)) {
                index = i;
                break;
            }
        }
        assertThat(index).as("card '%s' is in hand", cardName).isGreaterThanOrEqualTo(0);
        harness.handleCardChosen(player1, index);
    }
}
