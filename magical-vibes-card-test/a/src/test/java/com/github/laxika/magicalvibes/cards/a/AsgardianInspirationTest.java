package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LukkaCoppercoatOutcast;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TormodsCrypt;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AsgardianInspiration.class, Forest.class, GrizzlyBears.class, LukkaCoppercoatOutcast.class, Shock.class,
        TormodsCrypt.class})
class AsgardianInspirationTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the top card with play permission until end of turn")
    void exilesTopCardWithPlayPermission() {
        Shock topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new AsgardianInspiration()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());
        assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN)).contains(topCard.getId());
    }

    @Test
    @DisplayName("May pay {2} to return it after your source deals noncombat damage to an opponent")
    void mayPayToReturnAfterControlledSourceDealsNoncombatDamage() {
        AsgardianInspiration inspiration = new AsgardianInspiration();
        harness.setGraveyard(player1, List.of(inspiration));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Asgardian Inspiration");
    }

    @Test
    @DisplayName("An opponent's noncombat damage does not trigger it")
    void opponentSourceDoesNotTriggerIt() {
        AsgardianInspiration inspiration = new AsgardianInspiration();
        harness.setGraveyard(player1, List.of(inspiration));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(gd.pendingMayAbilities).isEmpty();
        harness.assertInGraveyard(player1, "Asgardian Inspiration");
    }

    @Test
    @DisplayName("The exiled spell can be cast by paying its mana cost")
    void castsExiledSpellWithMana() {
        Shock topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new AsgardianInspiration()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.castFromExile(player1, topCard.getId(), player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(topCard);
        harness.assertInGraveyard(player1, "Shock");
    }

    @Test
    @DisplayName("Declining the payment leaves the card in the graveyard")
    void decliningPaymentLeavesCardInGraveyard() {
        harness.setGraveyard(player1, List.of(new AsgardianInspiration()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Asgardian Inspiration");
        harness.assertNotInHand(player1, "Asgardian Inspiration");
    }

    @Test
    @DisplayName("Damage to yourself does not trigger the graveyard ability")
    void selfDamageDoesNotTriggerIt() {
        harness.setGraveyard(player1, List.of(new AsgardianInspiration()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player1.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        harness.assertLife(player1, 18);
        harness.assertInGraveyard(player1, "Asgardian Inspiration");
    }

    @Test
    @DisplayName("An empty library leaves nothing to exile and the spell resolves")
    void emptyLibraryStillResolves() {
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new AsgardianInspiration()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Asgardian Inspiration");
    }

    @Test
    @DisplayName("The exile permission does not waive the spell's mana cost")
    void cannotCastExiledSpellWithoutMana() {
        Shock topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new AsgardianInspiration()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThatThrownBy(() -> harness.castFromExile(player1, topCard.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Without any way to pay, nothing is asked and it cannot pay the two-mana return cost")
    void insufficientManaDoesNotReturnCard() {
        harness.setGraveyard(player1, List.of(new AsgardianInspiration()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        harness.assertInGraveyard(player1, "Asgardian Inspiration");
        harness.assertNotInHand(player1, "Asgardian Inspiration");
    }

    @Test
    @CardUsed({GrizzlyBears.class, LukkaCoppercoatOutcast.class})
    @DisplayName("Triggers once for each source you control that deals noncombat damage to an opponent at once")
    void triggersForEachSourceDealingDamageAtOnce() {
        Permanent lukka = harness.addToBattlefieldAndReturn(player1, new LukkaCoppercoatOutcast());
        lukka.setCounterCount(CounterType.LOYALTY, 7);
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AsgardianInspiration()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        assertThat(gd.stack)
                .extracting(entry -> entry.getCard().getName())
                .containsExactly("Asgardian Inspiration", "Asgardian Inspiration");
    }

    @Test
    @CardUsed(GrizzlyBears.class)
    @DisplayName("Combat damage to an opponent does not trigger the graveyard ability")
    void combatDamageDoesNotTriggerIt() {
        harness.setGraveyard(player1, List.of(new AsgardianInspiration()));
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Asgardian Inspiration");
    }

    @Test
    @CardUsed(TormodsCrypt.class)
    @DisplayName("Isn't returned from exile when it left the graveyard before the trigger resolved")
    void doesNotReturnAfterLeavingGraveyard() {
        AsgardianInspiration inspiration = new AsgardianInspiration();
        harness.addToBattlefield(player1, new TormodsCrypt());
        harness.setGraveyard(player1, List.of(inspiration));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(inspiration);
        harness.passBothPriorities();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(inspiration);
        harness.assertNotInHand(player1, "Asgardian Inspiration");
    }

    @Test
    @CardUsed(Forest.class)
    @DisplayName("A land exiled this way can be played")
    void playsExiledLand() {
        Forest topCard = new Forest();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new AsgardianInspiration()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.castFromExile(player1, topCard.getId());

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(topCard);
    }

    @Test
    @DisplayName("The exiled card can no longer be cast on the next turn")
    void playPermissionEndsWithTheTurn() {
        Shock topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new AsgardianInspiration()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, topCard.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
    }
}
