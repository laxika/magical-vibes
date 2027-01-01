package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.d.Disfigure;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AirliftChaplain.class, AmbushParatrooper.class, AeronautCavalry.class,
        Disenchant.class, Disfigure.class, Forest.class, Plains.class, RestInPeace.class})
class AirliftChaplainTest extends BaseCardTest {

    @Test
    @DisplayName("ETB mills three and offers a milled Plains for the hand")
    void acceptsMilledPlains() {
        Plains plains = new Plains();
        harness.setLibrary(player1, plains, new Forest(), new Disenchant());

        Permanent chaplain = castAndResolveEtb();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(plains);
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("ETB offers a creature with mana value three or less")
    void acceptsLowManaValueCreature() {
        AmbushParatrooper bears = new AmbushParatrooper();
        harness.setLibrary(player1, bears, new AeronautCavalry(), new Forest());

        Permanent chaplain = castAndResolveEtb();

        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Aeronaut Cavalry", "Forest");
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Declining the only eligible card puts a +1/+1 counter on Airlift Chaplain")
    void declinesEligibleCardAndGetsCounter() {
        Plains plains = new Plains();
        harness.setLibrary(player1, plains, new Forest(), new Disenchant());

        Permanent chaplain = castAndResolveEtb();
        chooseOfferedCards(player1);

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(plains);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The counter is only put on the creature after all eligible offers are declined")
    void declinesAllEligibleCardsBeforeCounter() {
        harness.setLibrary(player1, new Plains(), new AmbushParatrooper(), new Forest());

        Permanent chaplain = castAndResolveEtb();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        chooseOfferedCards(player1);

        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("No eligible milled card automatically puts a +1/+1 counter on Airlift Chaplain")
    void noEligibleCardGetsCounter() {
        harness.setLibrary(player1, new Forest(), new Disenchant(), new AeronautCavalry());

        Permanent chaplain = castAndResolveEtb();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Accepting one eligible card leaves all other milled cards in the graveyard")
    void returnsOnlyOneOfMultipleEligibleCards() {
        Plains plains = new Plains();
        AmbushParatrooper creature = new AmbushParatrooper();
        harness.setLibrary(player1, plains, creature, new Forest());

        Permanent chaplain = castAndResolveEtb();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(plains);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A player can decline the first eligible card and return the second")
    void returnsSecondEligibleCard() {
        Plains plains = new Plains();
        AirliftChaplain milledChaplain = new AirliftChaplain();
        harness.setLibrary(player1, plains, milledChaplain, new Forest());

        Permanent chaplain = castAndResolveEtb();
        chooseOfferedCards(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(milledChaplain);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(plains).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A short library is milled completely and still allows returning a card")
    void shortLibraryStillReturnsCard() {
        Plains plains = new Plains();
        harness.setLibrary(player1, plains);

        Permanent chaplain = castAndResolveEtb();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(plains);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("An empty library still gives the counter")
    void emptyLibraryGetsCounter() {
        harness.setLibrary(player1, List.of());

        Permanent chaplain = castAndResolveEtb();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Eligible cards already in the graveyard cannot be returned")
    void cannotReturnPreviouslyGraveyardedCard() {
        Plains oldPlains = new Plains();
        harness.setGraveyard(player1, List.of(oldPlains));
        harness.setLibrary(player1, new Forest(), new Disenchant(), new AeronautCavalry());

        Permanent chaplain = castAndResolveEtb();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(oldPlains).hasSize(4);
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed(RestInPeace.class)
    @DisplayName("A milled card exiled by a replacement effect can still be put into the hand")
    void returnsMilledCardExiledInstead() {
        harness.addToBattlefield(player1, new RestInPeace());
        Plains plains = new Plains();
        harness.setLibrary(player1, plains, new Forest(), new Disenchant());

        Permanent chaplain = castAndResolveEtb();
        assertThat(gd.findExiledCard(plains.getId())).isNotNull();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(plains);
        assertThat(gd.findExiledCard(plains.getId())).isNull();
        assertThat(chaplain.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed(Disfigure.class)
    @DisplayName("If Airlift Chaplain dies in response, its ability still mills and offers only the milled cards")
    void stillMillsAndReturnsCardAfterSourceDies() {
        Plains plains = new Plains();
        harness.setLibrary(player1, plains, new Forest(), new Disenchant());
        killChaplainInResponse();

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .containsExactly(plains);
        chooseOfferedCards(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(plains);
        harness.assertInGraveyard(player1, "Airlift Chaplain");
    }

    @Test
    @CardUsed(Disfigure.class)
    @DisplayName("Declining after Airlift Chaplain died in response finishes the ability without a counter")
    void decliningAfterSourceDiesDoesNothing() {
        Plains plains = new Plains();
        harness.setLibrary(player1, plains, new Forest(), new Disenchant());
        killChaplainInResponse();

        resolveAllTriggers();
        chooseOfferedCards(player1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(plains);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    private void killChaplainInResponse() {
        harness.castFromHand(player1, new AirliftChaplain(), "{2}{W}");
        harness.passBothPriorities();
        Permanent chaplain = findPermanent(player1, "Airlift Chaplain");
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new Disfigure()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, chaplain.getId());
        harness.assertNotOnBattlefield(player1, "Airlift Chaplain");
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent castAndResolveEtb() {
        harness.castFromHand(player1, new AirliftChaplain(), "{2}{W}");
        resolveAllTriggers();
        return findPermanent(player1, "Airlift Chaplain");
    }
}
