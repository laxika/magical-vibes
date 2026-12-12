package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.j.JayemdaeTome;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NextOfKin.class, DoomBlade.class, HillGiant.class, GrizzlyBears.class,
        MarchOfTheMachines.class, JayemdaeTome.class})
class NextOfKinTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a creature with lesser mana value from hand and returns the Aura attached to it at the next end step")
    void putsCreatureFromHandAndReattachesAura() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        NextOfKin aura = new NextOfKin();
        Card replacement = new GrizzlyBears();
        castAura(dyingCreature, aura);

        destroyDyingCreature(dyingCreature.getId(), replacement);

        assertThat(offeredCardIds()).containsExactly(replacement.getId());
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));
        Permanent entered = findPermanent(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(aura);

        returnAuraAtNextEndStep();
        Permanent returnedAura = findPermanent(player1, "Next of Kin");
        assertThat(returnedAura.getAttachedTo()).isEqualTo(entered.getId());
    }

    @Test
    @DisplayName("Can put a creature card with lesser mana value from the command zone")
    void putsCreatureFromCommandZoneAndReattachesAura() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        NextOfKin aura = new NextOfKin();
        Card replacement = new GrizzlyBears();
        replacement.setOwnerId(player1.getId());
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(replacement)));
        castAura(dyingCreature, aura);

        destroyDyingCreature(dyingCreature.getId(), null);

        assertThat(offeredCardIds()).containsExactly(replacement.getId());
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));
        Permanent entered = findPermanent(player1, "Grizzly Bears");
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
        assertThat(entered.getEnteredFromZone()).isEqualTo(Zone.COMMAND);

        returnAuraAtNextEndStep();
        assertThat(findPermanent(player1, "Next of Kin").getAttachedTo()).isEqualTo(entered.getId());
    }

    @Test
    @DisplayName("Offers creature cards from hand and the command zone together in one choice")
    void offersHandAndCommandZoneTogether() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        castAura(dyingCreature, new NextOfKin());
        Card inCommandZone = new GrizzlyBears();
        inCommandZone.setOwnerId(player1.getId());
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(inCommandZone)));
        Card inHand = new GrizzlyBears();

        destroyDyingCreature(dyingCreature.getId(), inHand);

        assertThat(offeredCardIds()).containsExactlyInAnyOrder(inHand.getId(), inCommandZone.getId());
    }

    @Test
    @DisplayName("Choosing no card puts nothing and leaves the Aura in the graveyard")
    void mayDeclinePuttingCreatureOntoBattlefield() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        Card replacement = new GrizzlyBears();
        castAura(dyingCreature, new NextOfKin());
        destroyDyingCreature(dyingCreature.getId(), replacement);

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).contains(replacement);
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
        returnAuraAtNextEndStep();
        harness.assertNotOnBattlefield(player1, "Next of Kin");
        harness.assertInGraveyard(player1, "Next of Kin");
    }

    @Test
    @DisplayName("Offers neither cards of equal mana value, noncreature cards nor graveyard cards")
    void excludesEqualManaValueNoncreaturesAndGraveyardCards() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        castAura(dyingCreature, new NextOfKin());
        Card replacement = new GrizzlyBears();
        Card equalManaValue = new HillGiant();
        Card noncreature = new NextOfKin();
        Card graveyardCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCreature));
        harness.setHand(player1, List.of(new DoomBlade(), replacement, equalManaValue, noncreature));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, dyingCreature.getId());
        resolveAllTriggers();

        assertThat(offeredCardIds()).containsExactly(replacement.getId());
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("When it enchants an opponent's creature, its controller puts a card from their own hand")
    void opponentCreatureDeathUsesAuraControllersHand() {
        Permanent dyingCreature = addCreatureReady(player2, new HillGiant());
        castAura(dyingCreature, new NextOfKin());
        Card replacement = new GrizzlyBears();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        destroyDyingCreature(dyingCreature.getId(), replacement);

        assertThat(offeredCardIds()).containsExactly(replacement.getId());
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        returnAuraAtNextEndStep();
        assertThat(findPermanent(player1, "Next of Kin").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Grizzly Bears").getId());
    }

    @Test
    @DisplayName("Doesn't return the Aura when the creature put has left the battlefield by the end step")
    void doesNotReturnAuraIfReplacementCreatureDiesBeforeEndStep() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        castAura(dyingCreature, new NextOfKin());
        Card replacement = new GrizzlyBears();
        destroyDyingCreature(dyingCreature.getId(), replacement);
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));
        destroyDyingCreature(findPermanent(player1, "Grizzly Bears").getId(), null);

        returnAuraAtNextEndStep();

        harness.assertNotOnBattlefield(player1, "Next of Kin");
        harness.assertInGraveyard(player1, "Next of Kin");
    }

    @Test
    @DisplayName("The return uses the stack, so the creature can be destroyed in response and the Aura stays put")
    void delayedReturnUsesStackAndAllowsResponses() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        castAura(dyingCreature, new NextOfKin());
        Card replacement = new GrizzlyBears();
        destroyDyingCreature(dyingCreature.getId(), replacement);
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);

        harness.assertNotOnBattlefield(player1, "Next of Kin");
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new DoomBlade()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Grizzly Bears").getId());
        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Next of Kin");
    }

    @Test
    @DisplayName("Doesn't return an Aura card that left the graveyard and came back, a new object")
    void doesNotReturnAuraThatLeftTheGraveyard() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        NextOfKin aura = new NextOfKin();
        castAura(dyingCreature, aura);
        Card replacement = new GrizzlyBears();
        destroyDyingCreature(dyingCreature.getId(), replacement);
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));
        gd.markGraveyardExit(aura.getId());
        gd.markGraveyardEntry(aura);

        returnAuraAtNextEndStep();

        harness.assertNotOnBattlefield(player1, "Next of Kin");
        harness.assertInGraveyard(player1, "Next of Kin");
    }

    @Test
    @DisplayName("Returns the Aura under the ability's controller's control rather than its owner's")
    void returnsAuraUnderTriggerControllersControlRatherThanOwners() {
        Permanent dyingCreature = addCreatureReady(player1, new HillGiant());
        NextOfKin aura = new NextOfKin();
        aura.setOwnerId(player2.getId());
        castAura(dyingCreature, aura);
        Card replacement = new GrizzlyBears();
        destroyDyingCreature(dyingCreature.getId(), replacement);
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));

        returnAuraAtNextEndStep();

        harness.assertNotOnBattlefield(player2, "Next of Kin");
        assertThat(findPermanent(player1, "Next of Kin").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Grizzly Bears").getId());
    }

    @Test
    @DisplayName("Triggers when an animated artifact dies, offering a creature with lesser mana value than it had")
    void triggersWhenAnimatedArtifactCreatureDies() {
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        Permanent tome = addCreatureReady(player1, new JayemdaeTome());
        Card replacement = new GrizzlyBears();
        castAura(tome, new NextOfKin());

        destroyDyingCreature(tome.getId(), replacement);

        assertThat(offeredCardIds()).containsExactly(replacement.getId());
        harness.handleMultipleCardsChosen(player1, List.of(replacement.getId()));
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    private List<java.util.UUID> offeredCardIds() {
        var choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        return choice.cards().stream().map(Card::getId).toList();
    }

    private void castAura(Permanent creature, NextOfKin aura) {
        harness.setHand(player1, List.of(aura));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();
    }

    private void destroyDyingCreature(java.util.UUID creatureId, Card replacement) {
        List<Card> hand = new ArrayList<>(List.of(new DoomBlade()));
        if (replacement != null) {
            hand.add(replacement);
        }
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, hand);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, creatureId);
        resolveAllTriggers();
    }

    private void returnAuraAtNextEndStep() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();
    }
}
