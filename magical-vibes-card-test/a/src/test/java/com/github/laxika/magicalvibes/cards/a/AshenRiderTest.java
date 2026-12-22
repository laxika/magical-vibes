package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.SylvanCaryatid;
import com.github.laxika.magicalvibes.cards.v.VoyagesEnd;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshenRider.class, Forest.class, GrizzlyBears.class, Murder.class, SylvanCaryatid.class, VoyagesEnd.class})
class AshenRiderTest extends BaseCardTest {

    @Test
    @DisplayName("When Ashen Rider enters, exile target permanent")
    void entersExilesTargetPermanent() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AshenRider()));
        harness.addMana(player1, ManaColor.WHITE, 6);
        harness.addMana(player1, ManaColor.BLACK, 2);

        UUID forestId = harness.getPermanentId(player2, "Forest");

        harness.castCreature(player1, 0, 0, forestId);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Ashen Rider");
        harness.assertNotOnBattlefield(player2, "Forest");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Forest"));
    }

    @Test
    @DisplayName("When Ashen Rider dies, exile target permanent")
    void diesExilesTargetPermanent() {
        harness.addToBattlefield(player1, new AshenRider());
        harness.addToBattlefield(player2, new Forest());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        UUID ashenRiderId = harness.getPermanentId(player1, "Ashen Rider");
        UUID forestId = harness.getPermanentId(player2, "Forest");

        harness.castAndResolveInstant(player2, 0, ashenRiderId);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, forestId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ashen Rider");
        harness.assertNotOnBattlefield(player2, "Forest");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Forest"));
    }

    @Test
    @DisplayName("The dies trigger can exile a permanent its own controller controls")
    void diesCanExileOwnPermanent() {
        harness.addToBattlefield(player1, new AshenRider());
        harness.addToBattlefield(player1, new Forest());
        murderAshenRider();

        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Forest"));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Ashen Rider");
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Forest"));
    }

    @Test
    @DisplayName("The dies trigger does nothing when no permanent is left to target")
    void diesWithoutLegalTarget() {
        harness.addToBattlefield(player1, new AshenRider());
        murderAshenRider();

        harness.assertInGraveyard(player1, "Ashen Rider");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The dies trigger cannot target an opponent's permanent with hexproof")
    void diesCannotTargetHexproofPermanent() {
        harness.addToBattlefield(player1, new AshenRider());
        Permanent caryatid = harness.addToBattlefieldAndReturn(player2, new SylvanCaryatid());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        murderAshenRider();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, caryatid.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, forest.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Sylvan Caryatid");
        harness.assertNotOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Triggers when it enters without being cast")
    void triggersWhenEnteringWithoutBeingCast() {
        harness.addToBattlefield(player2, new Forest());
        harness.enterBattlefieldAndReturn(player1, new AshenRider());
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Forest"));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Ashen Rider");
        harness.assertNotOnBattlefield(player2, "Forest");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Forest"));
    }

    private void murderAshenRider() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Ashen Rider"));
    }

    @Test
    @DisplayName("The enters trigger can exile Ashen Rider itself, which does not trigger its death")
    void entersCanExileItselfWithoutTriggeringDeath() {
        harness.setHand(player1, List.of(new AshenRider()));
        harness.addMana(player1, ManaColor.WHITE, 6);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Ashen Rider"));
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Ashen Rider");
        harness.assertNotInGraveyard(player1, "Ashen Rider");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Ashen Rider"));
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The enters trigger still exiles its target after Ashen Rider returns to hand")
    void enteringTriggerResolvesAfterSourceReturnsToHand() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new AshenRider()));
        harness.setHand(player2, List.of(new VoyagesEnd()));
        harness.setLibrary(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 6);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0, harness.getPermanentId(player2, "Forest"));
        harness.passBothPriorities();
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Ashen Rider"));
        resolveAllTriggers();

        harness.assertInHand(player1, "Ashen Rider");
        harness.assertNotOnBattlefield(player2, "Forest");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Forest"));
    }

    @Test
    @DisplayName("Returning Ashen Rider to hand does not trigger its death ability")
    void returningToHandDoesNotTriggerDeath() {
        harness.addToBattlefield(player1, new AshenRider());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new VoyagesEnd()));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Ashen Rider"));
        resolveAllTriggers();

        harness.assertInHand(player1, "Ashen Rider");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
