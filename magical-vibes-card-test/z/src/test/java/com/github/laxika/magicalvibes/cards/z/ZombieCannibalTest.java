package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.s.StrionicResonator;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({StrionicResonator.class, ZombieCannibal.class, ZombieAssassin.class, ZombieInfestation.class})
class ZombieCannibalTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage may exile one chosen card from the damaged player's graveyard")
    void combatDamageExilesOneChosenCard() {
        ZombieAssassin assassin = new ZombieAssassin();
        ZombieInfestation infestation = new ZombieInfestation();
        harness.setGraveyard(player2, List.of(assassin, infestation));

        attackDealingDamage();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.maxCount()).isEqualTo(1);

        harness.handleMultipleCardsChosen(player1, List.of(infestation.getId()));
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Zombie Assassin");
        harness.assertNotInGraveyard(player2, "Zombie Infestation");
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(infestation);
    }

    @Test
    @DisplayName("Declining the optional graveyard exile exiles nothing")
    void decliningExileExilesNothing() {
        ZombieAssassin assassin = new ZombieAssassin();
        harness.setGraveyard(player2, List.of(assassin));

        attackDealingDamage();

        harness.handleMultipleCardsChosen(player1, List.of(assassin.getId()));
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Zombie Assassin");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Only the damaged player's graveyard is offered")
    void controllerGraveyardIsNotOffered() {
        ZombieAssassin ownAssassin = new ZombieAssassin();
        ZombieInfestation theirInfestation = new ZombieInfestation();
        harness.setGraveyard(player1, List.of(ownAssassin));
        harness.setGraveyard(player2, List.of(theirInfestation));

        attackDealingDamage();

        List<UUID> valid = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds();
        assertThat(valid).containsExactly(theirInfestation.getId());
    }

    @Test
    @DisplayName("Combat damage to a creature does not trigger the graveyard exile")
    void damageToCreatureDoesNotTriggerAbility() {
        ZombieAssassin graveyardCard = new ZombieAssassin();
        harness.setGraveyard(player2, List.of(graveyardCard));

        Permanent attacker = addCreatureReady(player1, new ZombieCannibal());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new ZombieAssassin());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player2, "Zombie Assassin");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("An empty graveyard presents no choice")
    void emptyGraveyardPresentsNoChoice() {
        harness.setGraveyard(player2, List.of());
        Permanent attacker = addCreatureReady(player1, new ZombieCannibal());
        attacker.setAttacking(true);

        harness.forceActivePlayer(player1);
        harness.resolveCombatDamage();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A target must be chosen even when the controller intends to decline exile")
    void targetSelectionIsMandatory() {
        ZombieAssassin assassin = new ZombieAssassin();
        harness.setGraveyard(player2, List.of(assassin));

        attackDealingDamage();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.minCount()).isEqualTo(1);
        assertThat(choice.validCardIds()).containsExactly(assassin.getId());
    }

    @Test
    @DisplayName("A copy of the trigger may target another card of the damaged player's graveyard, and only of theirs")
    void aCopyOfTheTriggerCanTargetAnotherCard() {
        ZombieAssassin assassin = new ZombieAssassin();
        ZombieInfestation infestation = new ZombieInfestation();
        harness.setGraveyard(player1, List.of(new ZombieAssassin()));
        harness.setGraveyard(player2, List.of(assassin, infestation));
        Permanent resonator = addCreatureReady(player1, new StrionicResonator());
        attackDealingDamage();
        harness.handleMultipleCardsChosen(player1, List.of(assassin.getId()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(resonator), null,
                gd.stack.getFirst().getTargetableId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(infestation.getId());
        harness.handlePermanentChosen(player1, infestation.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactlyInAnyOrder(assassin, infestation);
    }

    private void attackDealingDamage() {
        Permanent zombieCannibal = addCreatureReady(player1, new ZombieCannibal());
        zombieCannibal.setAttacking(true);
        resolveCombat();
    }
}
