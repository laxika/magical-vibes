package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.e.EmergenceZone;
import com.github.laxika.magicalvibes.cards.k.KitchenImp;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.s.SanitariumSkeleton;
import com.github.laxika.magicalvibes.cards.s.SilverbackShaman;
import com.github.laxika.magicalvibes.cards.s.SparkReaper;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BagOfHolding.class, SilverbackShaman.class, SanitariumSkeleton.class,
        EmergenceZone.class, SparkReaper.class, KitchenImp.class, LeylineOfTheVoid.class, MindRot.class})
class BagOfHoldingTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card, then discards and tracks the discarded card with the Bag")
    void drawsThenDiscardsAndTracksCard() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Card discarded = new SilverbackShaman();
        Card drawn = new SilverbackShaman();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(discarded.getId()).sourcePermanentId()).isEqualTo(bag.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(discarded.getId()));
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(drawn.getId()));
    }

    @Test
    @DisplayName("Sacrifice returns every card exiled with the Bag to its owner's hand")
    void sacrificeReturnsAllExiledCardsToOwnersHands() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Card firstDiscard = new SilverbackShaman();
        Card secondDiscard = new SilverbackShaman();
        harness.setHand(player1, List.of(firstDiscard, secondDiscard));
        harness.setLibrary(player1, List.of(new SilverbackShaman(), new SilverbackShaman()));
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        bag.untap();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        bag.untap();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.assertInGraveyard(player1, "Bag of Holding");
        assertThat(gd.playerHands.get(player1.getId()))
                .doesNotContain(firstDiscard, secondDiscard);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(firstDiscard.getId()))
                .anyMatch(card -> card.getId().equals(secondDiscard.getId()));
        assertThat(gd.getCardsExiledByPermanent(bag.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Bag of Holding");
    }

    @Test
    @DisplayName("With an empty hand, the card just drawn is discarded and exiled with the Bag")
    void emptyHandDiscardsTheCardJustDrawn() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Card drawn = new SilverbackShaman();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(drawn.getId()).sourcePermanentId()).isEqualTo(bag.getId());
    }

    @Test
    @DisplayName("A discarded card returned to hand before the trigger resolves stays in hand")
    void doesNotExileDiscardedCardThatReturnedToHandBeforeTriggerResolves() {
        harness.addToBattlefield(player1, new BagOfHolding());
        Card skeleton = new SanitariumSkeleton();
        harness.setHand(player1, List.of(skeleton));
        harness.setLibrary(player1, List.of(new SilverbackShaman()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(skeleton);
        assertThat(gd.findExiledCard(skeleton.getId())).isNull();
    }

    @Test
    @DisplayName("A discarded card that left the graveyard and came back before the trigger resolves isn't exiled")
    void doesNotExileNewGraveyardObjectAfterDiscardedCardLeavesAndReturns() {
        harness.addToBattlefield(player1, new BagOfHolding());
        harness.addToBattlefield(player1, new EmergenceZone());
        Permanent reaper = harness.addToBattlefieldAndReturn(player1, new SparkReaper());
        Card skeleton = new SanitariumSkeleton();
        harness.setHand(player1, List.of(skeleton));
        harness.setLibrary(player1, List.of(new SilverbackShaman(), new SilverbackShaman()));
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, 1, null, null);
        harness.passBothPriorities();
        harness.castCreature(player1, gd.playerHands.get(player1.getId()).indexOf(skeleton));
        harness.passBothPriorities();
        Permanent returnedSkeleton = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(skeleton.getId()))
                .findFirst().orElseThrow();
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(reaper),
                null, null);
        harness.handlePermanentChosen(player1, returnedSkeleton.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(skeleton);
        assertThat(gd.findExiledCard(skeleton.getId())).isNull();
    }

    @Test
    @DisplayName("A card discarded to an opponent's spell is exiled with the Bag")
    void exilesCardDiscardedToOpponentsSpell() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Card discarded = new SilverbackShaman();
        harness.setHand(player1, List.of(discarded));

        castMindRot(player2, player1);
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(discarded.getId()).sourcePermanentId()).isEqualTo(bag.getId());
    }

    @Test
    @DisplayName("A card an opponent discards isn't exiled")
    void doesNotExileCardOpponentDiscards() {
        harness.addToBattlefield(player1, new BagOfHolding());
        Card discarded = new SilverbackShaman();
        harness.setHand(player2, List.of(discarded));

        castMindRot(player1, player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(discarded);
        assertThat(gd.findExiledCard(discarded.getId())).isNull();
    }

    @Test
    @DisplayName("With two Bags, only the Bag that exiled the card can return it")
    void otherBagCannotReturnTheCard() {
        Permanent firstBag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Permanent secondBag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Card discarded = new SilverbackShaman();
        harness.setHand(player1, List.of(discarded));

        castMindRot(player2, player1);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent holder = gd.getCardsExiledByPermanent(firstBag.getId()).isEmpty() ? secondBag : firstBag;
        Permanent other = holder == firstBag ? secondBag : firstBag;
        assertThat(gd.getCardsExiledByPermanent(holder.getId())).containsExactly(discarded);
        assertThat(gd.getCardsExiledByPermanent(other.getId())).isEmpty();

        harness.forceActivePlayer(player1);
        sacrificeForReturn(other);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(discarded.getId())).isNotNull();

        sacrificeForReturn(holder);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A Bag sacrificed in response to its discard trigger leaves the discarded card exiled")
    void sacrificingInResponseToDiscardTriggerLeavesCardExiled() {
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Card discarded = new SilverbackShaman();
        Card drawn = new SilverbackShaman();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        bag.untap();
        sacrificeForReturn(bag);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.findExiledCard(discarded.getId())).isNotNull();
    }

    @Test
    @DisplayName("Under an opponent's Leyline of the Void, neither the discarded card nor the sacrificed Bag is returned")
    void leylineOfTheVoidKeepsDiscardedCardAndBagExiled() {
        harness.addToBattlefield(player2, new LeylineOfTheVoid());
        BagOfHolding bagCard = new BagOfHolding();
        Permanent bag = harness.addToBattlefieldAndReturn(player1, bagCard);
        Card discarded = new SilverbackShaman();
        Card drawn = new SilverbackShaman();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        bag.untap();
        sacrificeForReturn(bag);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.findExiledCard(discarded.getId())).isNotNull();
        assertThat(gd.findExiledCard(bagCard.getId())).isNotNull();
    }

    @Test
    @DisplayName("A discarded madness card its owner declines to cast is exiled with the Bag from the graveyard")
    @CardUsed({BagOfHolding.class, KitchenImp.class, SilverbackShaman.class})
    void exilesDeclinedMadnessCardFromGraveyard() {
        harness.setAutoOrderTriggers(player1, false);
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfHolding());
        Card imp = new KitchenImp();
        harness.setHand(player1, List.of(imp));
        harness.setLibrary(player1, List.of(new SilverbackShaman()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        // The Bag's trigger goes on the stack first, so the madness trigger resolves before it.
        harness.chooseTriggerToStackNext(player1, "Bag of Holding");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(imp);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(imp);
        assertThat(gd.getCardsExiledByPermanent(bag.getId())).containsExactly(imp);
    }

    private void castMindRot(Player caster, Player target) {
        harness.forceActivePlayer(caster);
        harness.setHand(caster, List.of(new MindRot()));
        harness.addMana(caster, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(caster, 0, target.getId());
        harness.handleCardChosen(target, 0);
    }

    private void sacrificeForReturn(Permanent bag) {
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bag), 1, null, null);
        harness.passBothPriorities();
    }
}
