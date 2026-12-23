package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.cards.j.Jokulhaups;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.a.ArcaneDenial;
import com.github.laxika.magicalvibes.cards.m.MakeshiftMannequin;
import com.github.laxika.magicalvibes.cards.w.WildAesthir;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KrovikanHorror.class, WildAesthir.class, ArcaneDenial.class, MakeshiftMannequin.class, BalduvianBears.class, Jokulhaups.class})
class KrovikanHorrorTest extends BaseCardTest {

    @Test
    @DisplayName("Triggers at end step with a creature card directly above it")
    void triggersWithCreatureDirectlyAbove() {
        KrovikanHorror horror = new KrovikanHorror();
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));

        advanceToEndStep(player1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(horror.getId());
    }

    @Test
    @DisplayName("Accepting returns it from the graveyard to its owner's hand")
    void acceptReturnsToHand() {
        KrovikanHorror horror = new KrovikanHorror();
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(horror.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(horror.getId()));
    }

    @Test
    @DisplayName("Declining keeps it in the graveyard")
    void declineKeepsInGraveyard() {
        KrovikanHorror horror = new KrovikanHorror();
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));

        advanceToEndStep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(horror.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(horror.getId()));
    }

    @Test
    @DisplayName("Does not trigger when the card directly above is not a creature")
    void doesNotTriggerWithNoncreatureDirectlyAbove() {
        harness.setGraveyard(player1, List.of(new KrovikanHorror(), new ArcaneDenial(), new WildAesthir()));

        advanceToEndStep(player1);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when it is the top card of the graveyard")
    void doesNotTriggerWhenOnTop() {
        harness.setGraveyard(player1, List.of(new WildAesthir(), new KrovikanHorror()));

        advanceToEndStep(player1);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Triggers on an opponent's end step too")
    void triggersOnOpponentEndStep() {
        KrovikanHorror horror = new KrovikanHorror();
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));

        advanceToEndStep(player2);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(horror.getId());
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Does not return it if the condition is false when the ability resolves")
    void doesNotReturnWhenConditionFailsBeforeResolution() {
        KrovikanHorror horror = new KrovikanHorror();
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));

        advanceToEndStep(player1);
        harness.setGraveyard(player1, List.of(horror));
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Krovikan Horror");
    }

    @Test
    @DisplayName("Activated ability sacrifices a creature and deals 1 damage to a player")
    void abilityDealsOneDamageToPlayer() {
        addCreatureReady(player1, new KrovikanHorror());
        addCreatureReady(player1, new WildAesthir());
        UUID aesthir = harness.getPermanentId(player1, "Wild Aesthir");
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handlePermanentChosen(player1, aesthir);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        harness.assertInGraveyard(player1, "Wild Aesthir");
        harness.assertOnBattlefield(player1, "Krovikan Horror");
    }

    @Test
    @DisplayName("Activated ability can sacrifice Krovikan Horror itself")
    void abilityCanSacrificeSource() {
        addCreatureReady(player1, new KrovikanHorror());
        addCreatureReady(player1, new WildAesthir());
        UUID horror = harness.getPermanentId(player1, "Krovikan Horror");
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handlePermanentChosen(player1, horror);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        harness.assertInGraveyard(player1, "Krovikan Horror");
        harness.assertOnBattlefield(player1, "Wild Aesthir");
    }

    @Test
    @DisplayName("Activated ability can kill a 1-toughness creature")
    void abilityDamagesCreature() {
        addCreatureReady(player1, new KrovikanHorror());
        addCreatureReady(player1, new WildAesthir());
        UUID fodder = harness.getPermanentId(player1, "Wild Aesthir");
        harness.addToBattlefield(player2, new WildAesthir());
        UUID victim = harness.getPermanentId(player2, "Wild Aesthir");
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, victim);
        harness.handlePermanentChosen(player1, fodder);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Wild Aesthir");
    }

    @Test
    @DisplayName("A noncreature put directly above it before resolution prevents the return")
    void noncreatureAbovePreventsReturnAtResolution() {
        KrovikanHorror horror = new KrovikanHorror();
        WildAesthir creature = new WildAesthir();
        harness.setGraveyard(player1, List.of(horror, creature));

        advanceToEndStep(player1);
        harness.setGraveyard(player1, List.of(horror, new ArcaneDenial(), creature));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Krovikan Horror");
        harness.assertNotInHand(player1, "Krovikan Horror");
    }

    @Test
    @DisplayName("The creature directly above it need not be the same creature at resolution")
    void differentCreatureAboveStillAllowsReturn() {
        KrovikanHorror horror = new KrovikanHorror();
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));

        advanceToEndStep(player1);
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Krovikan Horror");
        harness.assertNotInGraveyard(player1, "Krovikan Horror");
        harness.assertInGraveyard(player1, "Wild Aesthir");
    }

    @Test
    @DisplayName("A summoning-sick Horror can activate and pays the sacrifice before damage resolves")
    void summoningSickSourceCanActivateAndPaysSacrificeImmediately() {
        harness.addToBattlefield(player1, new KrovikanHorror());
        harness.addToBattlefield(player1, new WildAesthir());
        UUID fodder = harness.getPermanentId(player1, "Wild Aesthir");
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.handlePermanentChosen(player1, fodder);

        harness.assertInGraveyard(player1, "Wild Aesthir");
        harness.assertNotOnBattlefield(player1, "Wild Aesthir");
        harness.assertLife(player1, 20);

        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        harness.assertOnBattlefield(player1, "Krovikan Horror");
    }

    @Test
    @DisplayName("An old end-step trigger cannot return a Horror that left and reentered the graveyard")
    void oldTriggerCannotReturnNewGraveyardObject() {
        KrovikanHorror horror = new KrovikanHorror();
        harness.setGraveyard(player1, List.of(horror, new WildAesthir()));
        harness.addToBattlefield(player1, new KrovikanHorror());
        harness.addToBattlefield(player1, new WildAesthir());
        UUID fodder = harness.getPermanentId(player1, "Wild Aesthir");
        harness.setHand(player1, List.of(new MakeshiftMannequin()));

        advanceToEndStep(player1);
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.castInstant(player1, 0, horror.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        UUID returnedHorror = gd.playerBattlefields.get(player1.getId()).get(2).getId();
        harness.activateAbility(player1, 2, null, player2.getId());
        harness.handlePermanentChosen(player1, returnedHorror);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handlePermanentChosen(player1, fodder);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        // CR 603.5: the optional trigger still asks on resolution, but it can't find the new graveyard object.
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotInHand(player1, "Krovikan Horror");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(horror.getId()));
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(activePlayer, TurnStep.END_STEP);
    }

    @Test
    @DisplayName("Its owner orders it and a creature destroyed at the same time")
    void ownerOrdersItWithACreatureDestroyedTogether() {
        KrovikanHorror card = new KrovikanHorror();
        harness.addToBattlefield(player1, new BalduvianBears());
        harness.addToBattlefield(player1, card);
        harness.setHand(player1, List.of(new Jokulhaups()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.ColorChoice prompt =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(prompt).isNotNull();
        assertThat(prompt.context()).isInstanceOf(ChoiceContext.GraveyardArrangement.class);
        harness.handleListChoice(player1, prompt.options().stream()
                .filter(option -> option.endsWith("Krovikan Horror")).findFirst().orElseThrow());

        assertThat(gd.playerGraveyards.get(player1.getId()).getFirst().getId()).isEqualTo(card.getId());
    }
}
