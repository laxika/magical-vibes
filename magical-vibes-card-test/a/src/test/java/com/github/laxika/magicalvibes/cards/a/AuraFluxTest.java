package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CourserOfKruphix;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.e.EnchantedEvening;
import com.github.laxika.magicalvibes.cards.e.Erase;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.k.Knighthood;
import com.github.laxika.magicalvibes.cards.p.PlagueBeetle;
import com.github.laxika.magicalvibes.cards.r.Rancor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuraFlux.class, Knighthood.class, PlagueBeetle.class})
class AuraFluxTest extends BaseCardTest {

    private Permanent addAuraFlux(Player controller) {
        return harness.addToBattlefieldAndReturn(controller, new AuraFlux());
    }

    private Permanent addKnighthood(Player controller) {
        return harness.addToBattlefieldAndReturn(controller, new Knighthood());
    }

    @Test
    @DisplayName("Declining to pay {2} sacrifices another enchantment")
    void decliningPaymentSacrificesAnotherEnchantment() {
        giveManaSource(player1);
        giveManaSource(player2);
        Permanent auraFlux = addAuraFlux(player1);
        Permanent knighthood = addKnighthood(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Knighthood");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(auraFlux);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(knighthood);
    }

    @Test
    @DisplayName("Paying {2} keeps another enchantment on the battlefield")
    void payingKeepsAnotherEnchantment() {
        giveManaSource(player1);
        giveManaSource(player2);
        Permanent auraFlux = addAuraFlux(player1);
        Permanent knighthood = addKnighthood(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(auraFlux, knighthood);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Aura Flux does not tax itself")
    void doesNotTaxItself() {
        Permanent auraFlux = addAuraFlux(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(auraFlux);
    }

    @Test
    @DisplayName("Aura Flux does not grant abilities while it has no abilities")
    void doesNotGrantAbilitiesWhileItHasNoAbilities() {
        Permanent auraFlux = addAuraFlux(player1);
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, auraFlux);
        Permanent knighthood = addKnighthood(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(auraFlux, knighthood);
    }

    @Test
    @DisplayName("Aura Flux taxes enchantments controlled by an opponent")
    void taxesOpponentsEnchantment() {
        giveManaSource(player1);
        giveManaSource(player2);
        addAuraFlux(player2);
        addKnighthood(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Knighthood");
    }

    @Test
    @DisplayName("Aura Flux does not tax creatures")
    void doesNotTaxCreatures() {
        Permanent auraFlux = addAuraFlux(player1);
        Permanent beetle = harness.addToBattlefieldAndReturn(player1, new PlagueBeetle());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(auraFlux, beetle);
    }

    @Test
    @DisplayName("Two Aura Fluxes tax each other")
    void twoAuraFluxesTaxEachOther() {
        giveManaSource(player1);
        giveManaSource(player2);
        Permanent firstAuraFlux = addAuraFlux(player1);
        Permanent secondAuraFlux = addAuraFlux(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .doesNotContain(firstAuraFlux, secondAuraFlux);
    }

    @Test
    @DisplayName("Multiple Aura Fluxes give another enchantment multiple upkeep abilities")
    void multipleAuraFluxesGiveAnotherEnchantmentMultipleUpkeepAbilities() {
        giveManaSource(player1);
        giveManaSource(player2);
        Permanent firstAuraFlux = addAuraFlux(player1);
        Permanent secondAuraFlux = addAuraFlux(player1);
        Permanent knighthood = addKnighthood(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 8);

        for (int i = 0; i < 4; i++) {
            assertThat(gd.interaction.activeInteraction())
                    .as("upkeep ability %s", i + 1)
                    .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
            harness.handleMayAbilityChosen(player1, true);
            if (i < 3) {
                harness.passBothPriorities();
            }
        }

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .contains(firstAuraFlux, secondAuraFlux, knighthood);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @CardUsed({AuraFlux.class, CourserOfKruphix.class, Humility.class})
    @DisplayName("Later Humility removes the upkeep ability from an enchantment creature")
    void laterHumilityRemovesGrantedUpkeepAbility() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.enterBattlefieldAndReturn(player2, new AuraFlux());
        Permanent courser = harness.enterBattlefieldAndReturn(player1, new CourserOfKruphix());
        harness.enterBattlefieldAndReturn(player1, new Humility());

        advanceToUpkeep(player1);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Humility");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(courser);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({AuraFlux.class, CourserOfKruphix.class, Humility.class})
    @DisplayName("Later Aura Flux grants its upkeep ability after Humility removes abilities")
    void laterAuraFluxGrantsAbilityAfterHumility() {
        giveManaSource(player1);
        giveManaSource(player2);
        Permanent courser = harness.enterBattlefieldAndReturn(player1, new CourserOfKruphix());
        Permanent humility = harness.enterBattlefieldAndReturn(player1, new Humility());
        harness.enterBattlefieldAndReturn(player2, new AuraFlux());

        advanceToUpkeep(player1);

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(courser, humility);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({AuraFlux.class, Knighthood.class, Erase.class})
    @DisplayName("Removing Aura Flux does not remove an already triggered upkeep ability")
    void upkeepAbilitySurvivesAuraFluxLeavingBattlefield() {
        giveManaSource(player1);
        giveManaSource(player2);
        Permanent auraFlux = addAuraFlux(player1);
        addKnighthood(player1);

        advanceToUpkeep(player1);
        harness.setHand(player1, List.of(new Erase()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, auraFlux.getId());

        harness.assertNotOnBattlefield(player1, "Aura Flux");
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Knighthood");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An enchantment is sacrificed when its controller has no way to pay {2}")
    void sacrificedWhenControllerCannotPay() {
        Permanent auraFlux = addAuraFlux(player1);
        addKnighthood(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Knighthood");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(auraFlux);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({AuraFlux.class, EnchantedEvening.class, PlagueBeetle.class})
    @DisplayName("A creature that another effect makes an enchantment is taxed")
    void taxesCreatureThatBecameAnEnchantment() {
        giveManaSource(player1);
        giveManaSource(player2);
        addAuraFlux(player2);
        harness.addToBattlefield(player2, new EnchantedEvening());
        harness.addToBattlefield(player1, new PlagueBeetle());

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Plague Beetle");
    }

    @Test
    @CardUsed({AuraFlux.class, PlagueBeetle.class, Rancor.class})
    @DisplayName("An Aura on an opponent's creature is taxed during the upkeep of the Aura's controller")
    void taxesControllerOfAuraOnOpponentsCreature() {
        giveManaSource(player1);
        giveManaSource(player2);
        addAuraFlux(player2);
        Permanent beetle = harness.addToBattlefieldAndReturn(player2, new PlagueBeetle());
        Permanent rancor = harness.addToBattlefieldAndReturn(player1, new Rancor());
        rancor.setAttachedTo(beetle.getId());

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.assertNotOnBattlefield(player1, "Rancor");

        // Rancor's own ability triggers on the sacrifice.
        harness.passBothPriorities();
        harness.assertInHand(player1, "Rancor");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(beetle);
    }

    @Test
    @DisplayName("An enchantment is not taxed during another player's upkeep")
    void onlyActivePlayersEnchantmentsAreTaxed() {
        addAuraFlux(player1);
        Permanent knighthood = addKnighthood(player2);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(knighthood);
    }
}
