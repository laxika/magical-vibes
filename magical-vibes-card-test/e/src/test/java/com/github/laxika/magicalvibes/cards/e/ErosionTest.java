package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.b.BogImp;
import com.github.laxika.magicalvibes.cards.c.CourageousResolve;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.n.NecromancersMagemark;
import com.github.laxika.magicalvibes.cards.o.Oasis;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Erosion.class, Oasis.class, Island.class, BogImp.class, Disenchant.class, CourageousResolve.class})
class ErosionTest extends BaseCardTest {

    @Test
    @DisplayName("Can enchant a land with Erosion")
    void canEnchantLand() {
        Permanent land = addLand(player2);

        harness.setHand(player1, List.of(new Erosion()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castEnchantment(player1, 0, land.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cannot enchant a non-land creature")
    void cannotEnchantCreature() {
        addLand(player2); // a legal target exists so the Aura is playable
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BogImp());

        harness.setHand(player1, List.of(new Erosion()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a land");
    }

    @Test
    @DisplayName("Resolving Erosion attaches it to the target land")
    void resolvingAttachesToLand() {
        Permanent land = addLand(player2);

        harness.setHand(player1, List.of(new Erosion()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castEnchantment(player1, 0, land.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Erosion")
                        && p.isAttached()
                        && p.getAttachedTo().equals(land.getId()));
    }

    @Test
    @DisplayName("Enchanted land's controller may pay {1} to save the land")
    void paysManaToSaveLand() {
        Permanent land = addLand(player2);
        attachErosion(land);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities(); // resolve trigger -> prompt
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).description().renderPublic())
                .isEqualTo("Pay {1}?");
        harness.handleMayAbilityChosen(player2, true);

        harness.assertOnBattlefield(player2, "Oasis");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(0);
    }

    @Test
    @DisplayName("With no mana, controller pays 1 life to save the land")
    void paysLifeToSaveLand() {
        Permanent land = addLand(player2);
        attachErosion(land);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities(); // resolve trigger -> prompt
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertOnBattlefield(player2, "Oasis");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Controller can choose life instead of mana when both payment alternatives are available")
    void choosesLifeWhenBothPaymentAlternativesAreAvailable() {
        Permanent land = addLand(player2);
        attachErosion(land);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.passBothPriorities();

        payUnlessAlternative(player2, "Pay 1 life");

        harness.assertOnBattlefield(player2, "Oasis");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Declining the payment destroys the enchanted land")
    void decliningDestroysLand() {
        Permanent land = addLand(player2);
        attachErosion(land);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities(); // resolve trigger -> prompt
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player2, "Oasis");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Controller can choose life instead of mana when both payment alternatives are available")
    void canChooseLifeInsteadOfManaWhenBothAreAvailable() {
        Permanent land = addLand(player2);
        attachErosion(land);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.passBothPriorities();
        payUnlessAlternative(player2, "Pay 1 life");

        harness.assertOnBattlefield(player2, "Oasis");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Erosion does NOT trigger during the aura controller's own upkeep")
    void doesNotFireDuringAuraControllerUpkeep() {
        Permanent land = addLand(player2);
        attachErosion(land);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertOnBattlefield(player2, "Oasis");
    }

    @Test
    @DisplayName("Removing Erosion in response does not stop its upkeep ability")
    void removingAuraDoesNotStopUpkeepAbility() {
        Permanent land = addLand(player2);
        attachErosion(land);
        UUID erosionId = harness.getPermanentId(player1, "Erosion");

        advanceToUpkeep(player2);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castInstant(player2, 0, erosionId);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Erosion");

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player2, "Oasis");
        harness.assertInGraveyard(player2, "Oasis");
    }

    @Test
    @DisplayName("Controller may decline even when both payment alternatives are available")
    void declinesWhenBothPaymentsAreAvailable() {
        Permanent land = addLand(player2);
        attachErosion(land);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.passBothPriorities();
        payUnlessAlternative(player2, null);

        harness.assertNotOnBattlefield(player2, "Oasis");
        harness.assertInGraveyard(player2, "Oasis");
        harness.assertInGraveyard(player1, "Erosion");
        harness.assertLife(player2, lifeBefore);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Erosion triggers on its controller's upkeep when enchanting their own land")
    void triggersForOwnLand() {
        Permanent land = addLand(player1);
        attachErosion(land);
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Oasis");
        harness.assertLife(player1, lifeBefore - 1);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, DryadArbor.class, NecromancersMagemark.class})
    @DisplayName("Declining the may prompt asks for a Dryad Arbor's death replacement before it is destroyed")
    void declinedMayPromptAsksForTheDeathReplacementBeforeTheArborIsDestroyed() {
        Permanent arbor = setUpEnchantedArborAgainstKalitas();

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        payUnlessAlternative(player2, null);

        assertDeathReplacementAskedWhileArborStays(arbor);

        harness.handleListChoice(player2, MAGEMARK_RETURN);

        assertArborReturnedToHand(arbor);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, DryadArbor.class, NecromancersMagemark.class})
    @DisplayName("Refusing both payments asks for a Dryad Arbor's death replacement before it is destroyed")
    void refusedPaymentChoiceAsksForTheDeathReplacementBeforeTheArborIsDestroyed() {
        Permanent arbor = setUpEnchantedArborAgainstKalitas();

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.passBothPriorities();
        payUnlessAlternative(player2, null);

        assertDeathReplacementAskedWhileArborStays(arbor);

        harness.handleListChoice(player2, MAGEMARK_RETURN);

        assertArborReturnedToHand(arbor);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, DryadArbor.class, NecromancersMagemark.class, PlatinumEmperion.class})
    @DisplayName("When life can't be paid and the {1} the Arbor could make is declined, asks for its death replacement before it is destroyed")
    void unpayableLifeAndDeclinedManaAsksForTheDeathReplacementBeforeTheArborIsDestroyed() {
        Permanent arbor = setUpEnchantedArborAgainstKalitas();
        harness.addToBattlefield(player2, new PlatinumEmperion());

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        // The Arbor can tap for mana while asked (CR 605.3a), so only the {1} is asked: life can't be paid.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).description().renderPublic())
                .isEqualTo("Pay {1}?");
        harness.handleMayAbilityChosen(player2, false);

        assertDeathReplacementAskedWhileArborStays(arbor);

        harness.handleListChoice(player2, MAGEMARK_RETURN);

        assertArborReturnedToHand(arbor);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, DryadArbor.class, NecromancersMagemark.class, PlatinumEmperion.class})
    @DisplayName("Accepting when nothing can be paid any more asks for a Dryad Arbor's death replacement before it is destroyed")
    void acceptingWithNothingLeftAsksForTheDeathReplacementBeforeTheArborIsDestroyed() {
        Permanent arbor = setUpEnchantedArborAgainstKalitas();

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        harness.addToBattlefield(player2, new PlatinumEmperion());
        harness.handleMayAbilityChosen(player2, true);

        assertDeathReplacementAskedWhileArborStays(arbor);

        harness.handleListChoice(player2, MAGEMARK_RETURN);

        assertArborReturnedToHand(arbor);
        harness.assertLife(player2, 20);
    }

    private static final String MAGEMARK_RETURN = "Return it to its owner's hand (Necromancer's Magemark)";

    private Permanent setUpEnchantedArborAgainstKalitas() {
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent arbor = harness.addToBattlefieldAndReturn(player2, new DryadArbor());
        harness.addToBattlefieldAndReturn(player2, new NecromancersMagemark()).setAttachedTo(arbor.getId());
        attachErosion(arbor);
        return arbor;
    }

    private void assertDeathReplacementAskedWhileArborStays(Permanent arbor) {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder(MAGEMARK_RETURN, "Kalitas, Traitor of Ghet");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(arbor);
        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("Dryad Arbor is destroyed"))
                .isEmpty();
    }

    private void assertArborReturnedToHand(Permanent arbor) {
        assertThat(gd.playerHands.get(player2.getId())).contains(arbor.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(arbor);
        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("Dryad Arbor is destroyed"))
                .hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .doesNotContain("Zombie");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A controller who can't lose life (Courageous Resolve) and has no mana can't pay, and the land is destroyed (CR 119.8)")
    void controllerWhoCantLoseLifeCantPayLife() {
        Permanent land = addLand(player2);
        attachErosion(land);
        advanceToUpkeep(player2);
        harness.setLife(player2, 5);
        harness.setHand(player2, List.of(new CourageousResolve()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castInstant(player2, 0);
        harness.passBothPriorities();
        assertThat(gqs.canPlayerLoseLife(gd, player2.getId())).isFalse();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertNotOnBattlefield(player2, "Oasis");
        harness.assertLife(player2, 5);
    }

    @Test
    @DisplayName("A controller who can't lose life is still offered {1} while an untapped land could make it (CR 605.3a)")
    void controllerWhoCantLoseLifeIsOfferedManaFromAnUntappedLand() {
        Permanent land = addLand(player2);
        harness.addToBattlefield(player2, new Island());
        attachErosion(land);
        advanceToUpkeep(player2);
        harness.setLife(player2, 5);
        harness.setHand(player2, List.of(new CourageousResolve()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castInstant(player2, 0);
        harness.passBothPriorities();
        assertThat(gqs.canPlayerLoseLife(gd, player2.getId())).isFalse();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.tapPermanent(player2, 1);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertOnBattlefield(player2, "Oasis");
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("A controller with an untapped land and an empty pool may still save the land with 1 life")
    void controllerWithAnUntappedLandPaysLife() {
        Permanent land = addLand(player2);
        harness.addToBattlefield(player2, new Island());
        attachErosion(land);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        PendingInteraction.MayAbilityChoice asked;
        while ((asked = gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)) != null) {
            harness.handleMayAbilityChosen(player2, asked.description().renderPublic().contains("life"));
        }

        harness.assertOnBattlefield(player2, "Oasis");
        harness.assertLife(player2, lifeBefore - 1);
        assertThat(gd.playerBattlefields.get(player2.getId()).get(1).isTapped()).isFalse();
    }

    private void attachErosion(Permanent land) {
        Permanent erosion = harness.addToBattlefieldAndReturn(player1, new Erosion());
        erosion.setAttachedTo(land.getId());
    }

    private Permanent addLand(Player player) {
        return harness.addToBattlefieldAndReturn(player, new Oasis());
    }

}
