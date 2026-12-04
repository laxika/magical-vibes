package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OathOfLimDL.class, BalduvianBears.class, Forest.class, Incinerate.class})
class OathOfLimDLTest extends BaseCardTest {

    @Test
    @DisplayName("Losing life with no other permanents and empty hand does nothing")
    void lifeLossIgnoredWhenNothingToGive() {
        Permanent oath = harness.addToBattlefieldAndReturn(player1, new OathOfLimDL());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of());

        loseLife(2);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(oath);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Controller may discard instead of sacrificing for each life lost")
    void mayDiscardPerLifeLost() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        harness.addToBattlefield(player1, new BalduvianBears());
        harness.setHand(player1, List.of(new Forest(), new Forest()));
        harness.setLife(player1, 20);

        loseLife(2);

        // The only stack object is the Oath trigger itself, still resolving while the discard is asked (CR 608.2n).
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY));
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Balduvian Bears");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(c -> c.getName().equals("Forest")).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Damage dealt to the controller triggers the life-loss ability")
    void damageToControllerTriggersLifeLossAbility() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of(new Incinerate()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.setLife(player1, 20);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        // Second life point, empty hand: the Bears is the only permanent to sacrifice, so it goes unasked.

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Balduvian Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Controller may sacrifice another permanent (including a land) instead of discarding")
    void maySacrificeOtherPermanentIncludingLand() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new BalduvianBears()));
        harness.setLife(player1, 20);

        loseLife(2);

        // Not discarding: the Forest is the only other permanent, so it is sacrificed without a choice.
        harness.handleMayAbilityChosen(player1, false);

        // Discarding is optional even when the remaining sacrifice is impossible.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertInHand(player1, "Balduvian Bears");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertOnBattlefield(player1, "Oath of Lim-Dûl");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Cannot sacrifice Oath of Lim-Dûl itself to satisfy the trigger")
    void cannotSacrificeSelf() {
        Permanent oath = harness.addToBattlefieldAndReturn(player1, new OathOfLimDL());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        loseLife(2);

        // Only sacrifice is possible (empty hand) and Oath isn't a legal choice, so the Bears goes unasked; second
        // life point: only Oath remains — nothing legal to sacrifice and empty hand → nothing.
        assertThat(gd.playerBattlefields.get(player1.getId())).containsOnly(oath);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A source that left the battlefield is no longer excluded from the choice")
    void sourceLeavingBattlefieldBeforeResolutionDoesNotExcludeOtherPermanents() {
        Permanent oath = harness.addToBattlefieldAndReturn(player1, new OathOfLimDL());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player1.getId(), 1, "test"));
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, oath));
        harness.passBothPriorities();

        // The Bears is the only permanent left to sacrifice, so it goes without a choice.
        harness.assertInGraveyard(player1, "Oath of Lim-Dûl");
        harness.assertInGraveyard(player1, "Balduvian Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("{B}{B}: Draw a card")
    void activatedAbilityDrawsACard() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.BLACK, 2);
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 1);
    }

    @Test
    @DisplayName("May decline to discard when only Oath remains")
    void mayKeepHandWhenNoOtherPermanentCanBeSacrificed() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        harness.setHand(player1, List.of(new Forest()));

        loseLife(1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Forest");
        harness.assertOnBattlefield(player1, "Oath of Lim-Dûl");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent losing life does not trigger Oath")
    void opponentLifeLossDoesNotTrigger() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        harness.addToBattlefield(player1, new BalduvianBears());
        harness.setHand(player1, List.of(new Forest()));
        harness.setLife(player2, 20);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 2, "test"));

        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertOnBattlefield(player1, "Balduvian Bears");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Paying life triggers the ability for the amount paid")
    void payingLifeTriggersPenalty() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifePayment(gd, player1.getId(), 1, "test"));
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        harness.assertInGraveyard(player1, "Forest");
        harness.assertOnBattlefield(player1, "Oath of Lim-Dûl");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A different Oath can be sacrificed to satisfy the trigger")
    void anotherOathCanBeSacrificed() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new OathOfLimDL());
        harness.setHand(player1, List.of());

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player1.getId(), 1, "test"));
        Permanent second = harness.addToBattlefieldAndReturn(player1, new OathOfLimDL());
        harness.passBothPriorities();

        // The other Oath is the only permanent this Oath may sacrifice, so it goes without a choice.

        assertThat(gd.playerBattlefields.get(player1.getId())).containsOnly(first);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void loseLife(int amount) {
        harness.inMutationScope(() -> harness.getLifeSupport().applyLifeLoss(gd, player1.getId(), amount, "test"));
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getEventValue()).isEqualTo(amount);
        harness.passBothPriorities();
    }

    @Test
    @CardUsed(com.github.laxika.magicalvibes.cards.h.HithlainRope.class)
    @DisplayName("A permanent that can't be sacrificed isn't sacrificed for the Oath")
    void permanentThatCantBeSacrificedIsNotSacrificed() {
        harness.addToBattlefield(player1, new OathOfLimDL());
        harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.h.HithlainRope());
        harness.setHand(player1, List.of());
        harness.setLife(player1, 20);

        loseLife(1);

        harness.assertOnBattlefield(player1, "Hithlain Rope");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
