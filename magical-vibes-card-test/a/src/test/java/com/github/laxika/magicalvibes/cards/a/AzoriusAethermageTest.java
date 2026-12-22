package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.e.Evacuation;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AzoriusAethermage.class, Boomerang.class, Evacuation.class, Forest.class, GrizzlyBears.class, Humility.class,
        Island.class, RaiseTheAlarm.class})
class AzoriusAethermageTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {1} after a permanent returns to your hand draws a card")
    void payingAfterPermanentReturnsDrawsCard() {
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.addToBattlefield(player1, new AzoriusAethermage());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        castAndResolveBounce(target.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).contains(drawnCard);
    }

    @Test
    @DisplayName("Declining the payment after a permanent returns draws no card")
    void decliningPaymentDrawsNoCard() {
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.addToBattlefield(player1, new AzoriusAethermage());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        castAndResolveBounce(target.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target.getOriginalCard());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(drawnCard);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Returning a creature token to your hand triggers the ability")
    void returningTokenTriggers() {
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.addToBattlefield(player1, new AzoriusAethermage());
        harness.setHand(player1, List.of(new RaiseTheAlarm(), new Boomerang()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0);
        Permanent token = findPermanents(player1, "Soldier").getFirst();
        harness.addMana(player1, ManaColor.BLUE, 3);

        castAndResolveBounce(token.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(findPermanents(player1, "Soldier")).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
    }

    @Test
    @DisplayName("Creatures returned together with Aethermage each trigger it, except an opponent's")
    void simultaneousReturnsTriggerOncePerOwnedPermanent() {
        Forest firstDraw = new Forest();
        Forest secondDraw = new Forest();
        Forest undrawn = new Forest();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw, undrawn));
        Permanent aethermage = harness.addToBattlefieldAndReturn(player1, new AzoriusAethermage());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Evacuation()));
        harness.addMana(player1, ManaColor.BLUE, 8);

        harness.castAndResolveInstant(player1, 0);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(
                aethermage.getOriginalCard(), ownBears.getOriginalCard(), firstDraw, secondDraw);
        assertThat(gd.playerHands.get(player2.getId())).contains(opposingBears.getOriginalCard());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(undrawn);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Without any way to pay, nothing is asked: it draws no card")
    void acceptingPaymentWithoutEnoughManaDrawsNoCard() {
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.addToBattlefield(player1, new AzoriusAethermage());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        castAndResolveBounce(target.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerHands.get(player1.getId())).contains(target.getOriginalCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawnCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(drawnCard);
    }

    @Test
    @DisplayName("Returning Azorius Aethermage itself still triggers its ability")
    void returningItselfTriggersItsAbility() {
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));
        Permanent aethermage = harness.addToBattlefieldAndReturn(player1, new AzoriusAethermage());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        castAndResolveBounce(aethermage.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getName().equals("Azorius Aethermage"));
        assertThat(gd.playerHands.get(player1.getId())).contains(drawnCard);
    }

    @Test
    @DisplayName("Returning an opponent's permanent does not trigger Azorius Aethermage")
    void returningOpponentsPermanentDoesNotTrigger() {
        harness.addToBattlefield(player1, new AzoriusAethermage());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player2.getId())).contains(target.getOriginalCard());
    }

    @Test
    @DisplayName("Your permanent returning from an opponent's battlefield triggers the ability")
    void ownedPermanentControlledByOpponentTriggers() {
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.addToBattlefield(player1, new AzoriusAethermage());
        GrizzlyBears bear = new GrizzlyBears();
        bear.setOwnerId(player1.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player2, bear);
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        castAndResolveBounce(target.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bear, drawnCard);
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(bear);
    }

    @Test
    @DisplayName("An opponent's permanent you control returning to their hand does not trigger")
    void controlledPermanentOwnedByOpponentDoesNotTrigger() {
        harness.addToBattlefield(player1, new AzoriusAethermage());
        GrizzlyBears bear = new GrizzlyBears();
        bear.setOwnerId(player2.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player1, bear);
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player2.getId())).contains(bear);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bear);
    }

    @Test
    @DisplayName("Two Aethermages require separate payments for their draws")
    void twoAethermagesHaveSeparatePayments() {
        Forest firstDraw = new Forest();
        Forest secondDraw = new Forest();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));
        harness.addToBattlefield(player1, new AzoriusAethermage());
        harness.addToBattlefield(player1, new AzoriusAethermage());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        castAndResolveBounce(target.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target.getOriginalCard(), firstDraw);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondDraw);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Humility removes Aethermage's return-to-hand trigger")
    void humilitySuppressesReturnToHandTrigger() {
        harness.addToBattlefield(player1, new AzoriusAethermage());
        harness.addToBattlefield(player2, new Humility());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target.getOriginalCard());
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    private void castAndResolveBounce(UUID targetId) {
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.passBothPriorities();
    }
}
