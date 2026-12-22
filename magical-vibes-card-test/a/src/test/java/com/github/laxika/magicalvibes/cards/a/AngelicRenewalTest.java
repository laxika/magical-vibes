package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CruelEdict;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.StalkingStones;
import com.github.laxika.magicalvibes.cards.s.StealEnchantment;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelicRenewal.class, CruelEdict.class, GrafdiggersCage.class, GrizzlyBears.class, WrathOfGod.class,
        StalkingStones.class, StealEnchantment.class})
class AngelicRenewalTest extends BaseCardTest {

    /** Player 2 edicts away player 1's only creature, firing Angelic Renewal's death trigger. */
    private void killPlayerOnesCreature() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new CruelEdict()));
        harness.addMana(player2, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.passBothPriorities();
    }

    private void putIntoGraveyard(Permanent permanent) {
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, permanent));
    }

    @Test
    @DisplayName("Accepting sacrifices the enchantment and returns the dead creature to the battlefield")
    void acceptReturnsCreature() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        harness.addToBattlefield(player1, new GrizzlyBears());

        killPlayerOnesCreature();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Angelic Renewal");
        harness.assertInGraveyard(player1, "Angelic Renewal");
    }

    @Test
    @DisplayName("Sacrifices Renewal but returns nothing while Grafdigger's Cage stops creature cards entering from graveyards")
    void grafdiggersCageStopsTheReturn() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrafdiggersCage());

        killPlayerOnesCreature();

        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Angelic Renewal");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining leaves the enchantment on the battlefield and the creature in the graveyard")
    void declineKeepsEnchantment() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        harness.addToBattlefield(player1, new GrizzlyBears());

        killPlayerOnesCreature();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "Angelic Renewal");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not trigger on an opponent's creature dying")
    void doesNotTriggerOnOpponentCreatureDeath() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Angelic Renewal");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Triggers for a creature you own even when an opponent controls it")
    void triggersForOwnedCreatureControlledByOpponent() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        GrizzlyBears ownedBears = new GrizzlyBears();
        ownedBears.setOwnerId(player1.getId());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, ownedBears);
        gd.stolenCreatures.put(bears.getId(), player1.getId());

        putIntoGraveyard(bears);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Angelic Renewal");
    }

    @Test
    @DisplayName("Does not trigger for an opponent-owned creature even when you control it")
    void doesNotTriggerForOpponentOwnedCreatureControlledByYou() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        GrizzlyBears ownedBears = new GrizzlyBears();
        ownedBears.setOwnerId(player2.getId());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, ownedBears);
        gd.stolenCreatures.put(bears.getId(), player2.getId());

        putIntoGraveyard(bears);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Angelic Renewal");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not return the creature if Angelic Renewal leaves before its trigger resolves")
    void doesNotReturnCreatureIfRenewalLeavesBeforeResolution() {
        Permanent renewal = harness.addToBattlefieldAndReturn(player1, new AngelicRenewal());
        harness.addToBattlefield(player1, new GrizzlyBears());

        killPlayerOnesCreature();
        putIntoGraveyard(renewal);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Angelic Renewal");
    }

    @Test
    @DisplayName("Only returns one creature when multiple creatures die simultaneously")
    void onlyReturnsOneCreatureAfterSimultaneousDeaths() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());

        harness.castFromHand(player1, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Angelic Renewal");
        assertThat(gd.playerGraveyards.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Grizzly Bears")))
                .hasSize(1);
    }

    @Test
    @DisplayName("Sacrifices Renewal but returns nothing when the creature has left the graveyard")
    void creatureLeavingGraveyardDoesNotPreventSacrifice() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        GrizzlyBears bears = new GrizzlyBears();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, bears);

        putIntoGraveyard(creature);
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removeCardFromGraveyardById(gd, bears.getId());
            harness.getPermanentRemovalService()
                    .addCardToHandFromGraveyard(gd, player1.getId(), player1.getId(), bears);
        });
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Angelic Renewal");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
    }

    @Test
    @DisplayName("An older trigger cannot return a creature that left the graveyard and died again")
    void olderTriggerDoesNotReturnNewGraveyardObject() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        GrizzlyBears bears = new GrizzlyBears();
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, bears);
        putIntoGraveyard(firstCreature);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removeCardFromGraveyardById(gd, bears.getId()));
        Permanent returnedCreature = harness.enterBattlefieldAndReturn(player1, bears);
        putIntoGraveyard(returnedCreature);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Angelic Renewal");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cannot sacrifice Renewal after another player gains control of it")
    void cannotSacrificeRenewalControlledByOpponent() {
        Permanent renewal = harness.addToBattlefieldAndReturn(player1, new AngelicRenewal());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        putIntoGraveyard(creature);

        harness.addToBattlefieldAndReturn(player2, new StealEnchantment()).setAttachedTo(renewal.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();

        harness.assertOnBattlefield(player2, "Angelic Renewal");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Returns an animated land that died as a creature, no longer animated")
    void returnsAnimatedNoncreatureCard() {
        Permanent stones = harness.addToBattlefieldAndReturn(player1, new StalkingStones());
        harness.addToBattlefield(player1, new AngelicRenewal());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, stones)).isTrue();

        putIntoGraveyard(stones);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Angelic Renewal");
        harness.assertNotInGraveyard(player1, "Stalking Stones");
        Permanent returned = findPermanent(player1, "Stalking Stones");
        assertThat(returned.getId()).isNotEqualTo(stones.getId());
        assertThat(gqs.isCreature(gd, returned)).isFalse();
    }

    @Test
    @DisplayName("Does not trigger when a noncreature permanent is put into your graveyard")
    void doesNotTriggerForNoncreaturePermanent() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        Permanent stones = harness.addToBattlefieldAndReturn(player1, new StalkingStones());

        putIntoGraveyard(stones);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Angelic Renewal");
        harness.assertInGraveyard(player1, "Stalking Stones");
    }

    @Test
    @DisplayName("Sacrificing for a token creature does not return that token")
    void tokenCreatureIsNotReturned() {
        harness.addToBattlefield(player1, new AngelicRenewal());
        GrizzlyBears tokenCard = new GrizzlyBears();
        tokenCard.setToken(true);
        Permanent token = harness.addToBattlefieldAndReturn(player1, tokenCard);

        putIntoGraveyard(token);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Angelic Renewal");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }
}
