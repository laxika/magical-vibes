package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.o.OblivionRing;
import com.github.laxika.magicalvibes.cards.w.Wispmare;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Aethersnipe.class, Island.class, OblivionRing.class, Wispmare.class})
class AethersnipeTest extends BaseCardTest {

    // ===== Hardcast =====

    @Test
    @DisplayName("Hardcast: ETB returns target nonland permanent to owner's hand and Aethersnipe stays")
    void hardcastBouncesTargetAndStays() {
        harness.addToBattlefield(player2, new Wispmare());
        UUID targetId = harness.getPermanentId(player2, "Wispmare");
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0, 0, targetId);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Wispmare");
        harness.assertInHand(player2, "Wispmare");
        harness.assertOnBattlefield(player1, "Aethersnipe");
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        harness.addToBattlefield(player1, new Wispmare()); // valid target so spell is playable
        harness.addToBattlefield(player2, new Island());
        UUID targetId = harness.getPermanentId(player2, "Island");
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a nonland permanent");
    }

    // ===== Evoke =====

    @Test
    @DisplayName("Evoke: paying only {1}{U}{U}, ETB still bounces the target")
    void evokeBouncesTarget() {
        harness.addToBattlefield(player2, new Wispmare());
        UUID targetId = harness.getPermanentId(player2, "Wispmare");
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreatureWithEvoke(player1, 0, targetId);
        resolveAllTriggers();

        harness.assertInHand(player2, "Wispmare");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("Evoke: Aethersnipe is sacrificed as it enters")
    void evokeSacrificesSelf() {
        harness.addToBattlefield(player2, new Wispmare());
        UUID targetId = harness.getPermanentId(player2, "Wispmare");
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreatureWithEvoke(player1, 0, targetId);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Aethersnipe");
        harness.assertInGraveyard(player1, "Aethersnipe");
    }

    @Test
    @DisplayName("ETB does nothing if its target is gone before resolution")
    void etbDoesNothingIfTargetLeavesBeforeResolution() {
        harness.addToBattlefield(player2, new Wispmare());
        UUID targetId = harness.getPermanentId(player2, "Wispmare");
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0, 0, targetId);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player2.getId()).clear();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aethersnipe");
    }

    @Test
    @DisplayName("Evoke sacrifice still resolves when the bounce target leaves")
    void evokeSacrificesEvenIfBounceTargetLeaves() {
        var target = harness.addToBattlefieldAndReturn(player2, new Wispmare());
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreatureWithEvoke(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, target));
        resolveAllTriggers();

        harness.assertInHand(player2, "Wispmare");
        harness.assertNotOnBattlefield(player1, "Aethersnipe");
        harness.assertInGraveyard(player1, "Aethersnipe");
    }

    @Test
    @DisplayName("ETB can return an enchantment controlled by its controller")
    void bouncesOwnNoncreaturePermanent() {
        harness.addToBattlefield(player1, new OblivionRing());
        UUID targetId = harness.getPermanentId(player1, "Oblivion Ring");
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0, 0, targetId);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Oblivion Ring");
        harness.assertInHand(player1, "Oblivion Ring");
        harness.assertOnBattlefield(player1, "Aethersnipe");
    }

    @Test
    @DisplayName("Aethersnipe must return itself when it is the only nonland permanent")
    void returnsItselfWhenOnlyNonlandPermanent() {
        harness.addToBattlefield(player2, new Island());
        harness.castFromHand(player1, new Aethersnipe(), "{5}{U}");
        harness.passBothPriorities();

        UUID aethersnipeId = harness.getPermanentId(player1, "Aethersnipe");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(aethersnipeId);
        harness.handlePermanentChosen(player1, aethersnipeId);
        resolveAllTriggers();

        harness.assertInHand(player1, "Aethersnipe");
        harness.assertNotOnBattlefield(player1, "Aethersnipe");
        harness.assertOnBattlefield(player2, "Island");
    }

    @Test
    @DisplayName("The target returns to its owner's hand rather than its controller's")
    void returnsTargetToItsOwner() {
        Wispmare target = new Wispmare();
        target.setOwnerId(player1.getId());
        UUID targetId = harness.addToBattlefieldAndReturn(player2, target).getId();
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0, targetId);
        resolveAllTriggers();

        harness.assertInHand(player1, "Wispmare");
        harness.assertNotInHand(player2, "Wispmare");
        harness.assertNotOnBattlefield(player2, "Wispmare");
    }

    @Test
    @DisplayName("Evoked Aethersnipe can return itself to hand before the evoke sacrifice resolves")
    void evokedReturnsItselfBeforeSacrifice() {
        evokeTargetingItself();
        chooseFirstOnStack("sacrifice");
        resolveAllTriggers();

        harness.assertInHand(player1, "Aethersnipe");
        harness.assertNotOnBattlefield(player1, "Aethersnipe");
        harness.assertNotInGraveyard(player1, "Aethersnipe");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Evoked Aethersnipe stays in the graveyard when the sacrifice resolves before it returns itself")
    void evokedSacrificedBeforeReturningItself() {
        evokeTargetingItself();
        chooseFirstOnStack("ETB ability");
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Aethersnipe");
        harness.assertNotInHand(player1, "Aethersnipe");
        harness.assertNotOnBattlefield(player1, "Aethersnipe");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The return ability still resolves after the evoke sacrifice resolves first")
    void returnsTargetAfterSacrifice() {
        harness.setAutoOrderTriggers(player1, false);
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new Wispmare()).getId();
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreatureWithEvoke(player1, 0, targetId);
        harness.passBothPriorities();
        chooseFirstOnStack("ETB ability");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aethersnipe");
        harness.assertOnBattlefield(player2, "Wispmare");

        resolveAllTriggers();

        harness.assertInHand(player2, "Wispmare");
        harness.assertNotOnBattlefield(player2, "Wispmare");
    }

    private void evokeTargetingItself() {
        harness.setAutoOrderTriggers(player1, false);
        harness.setHand(player1, List.of(new Aethersnipe()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreatureWithEvoke(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Aethersnipe"));
    }

    /** Puts the trigger whose option contains {@code text} on the stack first, so it resolves last. */
    private void chooseFirstOnStack(String text) {
        var order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.contains(text)).findFirst().orElseThrow());
    }
}
