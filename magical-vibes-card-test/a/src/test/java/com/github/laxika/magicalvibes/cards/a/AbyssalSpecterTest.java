package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Fog;
import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AbyssalSpecter.class, Fog.class, Incinerate.class, Island.class, WindDrake.class})
class AbyssalSpecterTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage to a player makes that player discard a card of their choice")
    void combatDamageMakesDamagedPlayerDiscard() {
        addCreatureReady(player1, new AbyssalSpecter());
        harness.setHand(player2, List.of(new WindDrake(), new Island()));

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("No trigger when the Specter is blocked and deals no combat damage to a player")
    void noTriggerWhenBlocked() {
        addCreatureReady(player1, new AbyssalSpecter());
        addCreatureReady(player2, new WindDrake());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();
        resolveAllTriggers();

        // No combat damage reached the player, so no discard was prompted.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class)).isNull();
    }

    @Test
    @DisplayName("A damaged player with an empty hand has no card to discard")
    void emptyHandDoesNotCreateDiscardChoice() {
        addCreatureReady(player1, new AbyssalSpecter());
        harness.setHand(player2, List.of());
        int graveyardSizeBefore = gd.playerGraveyards.get(player2.getId()).size();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(graveyardSizeBefore);
    }

    @Test
    @DisplayName("Noncombat damage to a player also makes that player discard a card")
    void noncombatDamageMakesDamagedPlayerDiscard() {
        Permanent specter = addPingingSpecter();
        harness.setHand(player2, List.of(new WindDrake()));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(specter),
                null, player2.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("Noncombat damage to its controller makes that player discard a card")
    void noncombatDamageToControllerMakesControllerDiscard() {
        Permanent specter = addPingingSpecter();
        Island island = new Island();
        harness.setHand(player1, List.of(island));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(specter),
                null, player1.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(island);
    }

    @Test
    @DisplayName("The damaged player still discards when the Specter dies with its trigger on the stack")
    void discardStillHappensAfterSpecterDies() {
        Permanent specter = addPingingSpecter();
        WindDrake drake = new WindDrake();
        harness.setHand(player1, List.of(new Incinerate()));
        harness.setHand(player2, List.of(drake));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(specter),
                null, player2.getId());
        harness.passBothPriorities(); // resolve the damage ability, leaving the discard trigger on the stack
        assertThat(gd.stack).hasSize(1);

        harness.castInstant(player1, 0, specter.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Abyssal Specter");
        PendingInteraction.DiscardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());

        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(drake);
    }

    @Test
    @DisplayName("Prevented combat damage does not make the defending player discard")
    void preventedCombatDamageDoesNotTriggerDiscard() {
        addCreatureReady(player1, new AbyssalSpecter());
        Island island = new Island();
        harness.setHand(player1, List.of(new Fog()));
        harness.setHand(player2, List.of(island));
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 20);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class)).isNull();
        assertThat(gd.playerHands.get(player2.getId())).contains(island);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    private Permanent addPingingSpecter() {
        AbyssalSpecter card = new AbyssalSpecter();
        card.addActivatedAbility(new ActivatedAbility(true, null,
                List.of(DealDamageEffect.toAnyTarget(1)), "{T}: This creature deals 1 damage to any target."));
        return addCreatureReady(player1, card);
    }

    private void resolveCombatAndTrigger() {
        declareAttackers(List.of(0));
        resolveCombat();
        harness.passBothPriorities(); // resolve what combat damage triggered
    }

    @Test
    @DisplayName("Damage to its controller also makes that player discard a card")
    void damageToControllerMakesControllerDiscard() {
        Permanent specter = addPingingSpecter();
        harness.setHand(player1, List.of(new Island()));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(specter),
                null, player1.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Noncombat damage to a creature does not cause its controller to discard")
    void noncombatDamageToCreatureDoesNotTriggerDiscard() {
        Permanent specter = addPingingSpecter();
        Permanent drake = addCreatureReady(player2, new WindDrake());
        Island island = new Island();
        harness.setHand(player2, List.of(island));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(specter),
                null, drake.getId());
        resolveAllTriggers();

        assertThat(drake.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(island);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The defending player discards when the other player attacks with the Specter")
    void opponentControlledSpecterMakesDefenderDiscard() {
        addCreatureReady(player2, new AbyssalSpecter());
        Island island = new Island();
        WindDrake drake = new WindDrake();
        harness.setHand(player1, List.of(island, drake));

        declareAttackers(player2, List.of(0));
        resolveCombat(player2);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(island);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(drake);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
