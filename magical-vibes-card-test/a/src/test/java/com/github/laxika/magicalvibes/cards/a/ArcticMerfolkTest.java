package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.f.ForsakenCity;
import com.github.laxika.magicalvibes.cards.w.WildEvocation;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcticMerfolk.class, AncientSpider.class, Clone.class, DoubleMajor.class, ForsakenCity.class})
class ArcticMerfolkTest extends BaseCardTest {

    @Test
    @DisplayName("Cast without kicker without returning a creature")
    void castWithoutKicker() {
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent merfolk = findPermanent(player1, "Arctic Merfolk");
        assertThat(merfolk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Kicker returns a creature and puts a +1/+1 counter on Arctic Merfolk")
    void castWithKicker() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AncientSpider());
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castKickedCreatureWithPermanent(player1, 0, creature.getId());
        harness.passBothPriorities();

        Permanent merfolk = findPermanent(player1, "Arctic Merfolk");
        assertThat(merfolk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertInHand(player1, "Ancient Spider");
    }

    @Test
    @DisplayName("Cannot kick without returning a creature")
    void cannotKickWithoutReturningCreature() {
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castKickedCreatureWithPermanent(player1, 0, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("return");
    }

    @Test
    @DisplayName("Cannot kick by returning an opponent's creature")
    void cannotReturnOpponentsCreatureForKicker() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new AncientSpider());
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castKickedCreatureWithPermanent(player1, 0, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("control");
    }

    @Test
    @DisplayName("Cannot kick by returning a noncreature permanent")
    void cannotReturnNonCreatureForKicker() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new ForsakenCity());
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castKickedCreatureWithPermanent(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("return cost");
    }

    @Test
    @DisplayName("A tapped creature can pay kicker and is returned before the spell resolves")
    void returnsTappedCreatureDuringCasting() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AncientSpider());
        creature.tap();
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castKickedCreatureWithPermanent(player1, 0, creature.getId());

        harness.assertNotOnBattlefield(player1, "Ancient Spider");
        harness.assertInHand(player1, "Ancient Spider");
        harness.assertNotOnBattlefield(player1, "Arctic Merfolk");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Arctic Merfolk")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Kicker returns a controlled creature to its owner's hand")
    void returnsControlledCreatureToOpponentsHand() {
        AncientSpider spider = new AncientSpider();
        spider.setOwnerId(player2.getId());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, spider);
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castKickedCreatureWithPermanent(player1, 0, creature.getId());

        harness.assertNotOnBattlefield(player1, "Ancient Spider");
        harness.assertInHand(player2, "Ancient Spider");
        harness.assertNotInHand(player1, "Ancient Spider");

        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Arctic Merfolk")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Entering without being cast offers no kicker, returns no creature and adds no counter")
    void entersWithoutBeingCastIsNotKicked() {
        harness.addToBattlefield(player1, new AncientSpider());

        Permanent merfolk = harness.enterBattlefieldAndReturn(player1, new ArcticMerfolk());

        assertThat(merfolk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertOnBattlefield(player1, "Ancient Spider");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A copy of the kicked spell is also kicked, so its token enters with a +1/+1 counter")
    @CardUsed({ArcticMerfolk.class, AncientSpider.class, DoubleMajor.class})
    void copyOfKickedSpellEntersWithCounter() {
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new AncientSpider());
        ArcticMerfolk merfolk = new ArcticMerfolk();
        harness.setHand(player1, List.of(merfolk));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castKickedCreatureWithPermanent(player1, 0, spider.getId());

        harness.setHand(player1, List.of(new DoubleMajor()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, merfolk.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> copies = findPermanents(player1, "Arctic Merfolk");
        assertThat(copies).hasSize(2);
        assertThat(copies).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(copies).allSatisfy(permanent ->
                assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @DisplayName("Clone entering as a copy of a kicked Arctic Merfolk isn't kicked and enters with no counter")
    @CardUsed({ArcticMerfolk.class, AncientSpider.class, Clone.class})
    void cloneOfKickedMerfolkHasNoCounter() {
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new AncientSpider());
        harness.setHand(player1, List.of(new ArcticMerfolk()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castKickedCreatureWithPermanent(player1, 0, spider.getId());
        harness.passBothPriorities();
        Permanent merfolk = findPermanent(player1, "Arctic Merfolk");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, merfolk.getId());

        assertThat(merfolk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanents(player1, "Arctic Merfolk"))
                .filteredOn(permanent -> permanent.getOriginalCard() instanceof Clone)
                .singleElement()
                .satisfies(clone ->
                        assertThat(clone.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    @Nested
    @DisplayName("Kicked outside the hand")
    @CardUsed({ArcticMerfolk.class, AncientSpider.class, WildEvocation.class})
    class KickedOutsideTheHand {

        @Test
        @DisplayName("A \"cast it if able\" cast from the hand offers its kicker and returns the chosen creature")
        void handCastIfAbleOffersTheKicker() {
            harness.addToBattlefield(player1, new AncientSpider());
            harness.addToBattlefield(player1, new WildEvocation());
            harness.setHand(player1, List.of(new ArcticMerfolk()));
            advanceToUpkeep(player1);
            harness.passBothPriorities();

            // Its only creature is returned for the kicker unasked.
            harness.handleListChoice(player1, "Pay the kicker cost (return a creature to its owner's hand)");
            harness.passBothPriorities();

            harness.assertInHand(player1, "Ancient Spider");
            assertThat(findPermanent(player1, "Arctic Merfolk").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("Cast from exile with a play permission, it is kicked by returning a creature")
        void castFromExileIsKickedByReturningACreature() {
            Permanent spider = harness.addToBattlefieldAndReturn(player1, new AncientSpider());
            ArcticMerfolk merfolk = new ArcticMerfolk();
            harness.setExile(player1, List.of(merfolk));
            gd.grantExilePlayPermission(merfolk.getId(), player1.getId(), Duration.PERMANENT);
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .fromExileCardId(merfolk.getId()).kicked(true)
                    .pay(CostPayment.permanent(CostKey.kicker(0), spider.getId())).build());
            harness.passBothPriorities();

            harness.assertInHand(player1, "Ancient Spider");
            assertThat(findPermanent(player1, "Arctic Merfolk").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                    .isEqualTo(1);
        }
    }
}
