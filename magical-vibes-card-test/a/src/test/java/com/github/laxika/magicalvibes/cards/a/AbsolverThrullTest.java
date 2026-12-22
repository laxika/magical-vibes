package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DuskmantleHouseOfShadow;
import com.github.laxika.magicalvibes.cards.h.HissingMiasma;
import com.github.laxika.magicalvibes.cards.m.Mortify;
import com.github.laxika.magicalvibes.cards.m.MourningThrull;
import com.github.laxika.magicalvibes.cards.r.Reclaim;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbsolverThrull.class, DuskmantleHouseOfShadow.class, HissingMiasma.class, MourningThrull.class,
        Mortify.class, Reclaim.class})
class AbsolverThrullTest extends BaseCardTest {

    @Test
    void entersWithoutAnyEnchantmentToTarget() {
        setupPlayer1Active();
        harness.setHand(player1, List.of(new AbsolverThrull()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Absolver Thrull");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void enterTriggerCanDestroyControllersEnchantment() {
        harness.addToBattlefield(player1, new HissingMiasma());

        castAbsolver(harness.getPermanentId(player1, "Hissing Miasma"));

        harness.assertNotOnBattlefield(player1, "Hissing Miasma");
        harness.assertInGraveyard(player1, "Hissing Miasma");
        harness.assertOnBattlefield(player1, "Absolver Thrull");
    }

    @Test
    void hauntDoesNotExileSourceIfTargetDiesBeforeResolution() {
        harness.addToBattlefield(player1, new AbsolverThrull());
        harness.addToBattlefield(player2, new MourningThrull());
        UUID creatureId = harness.getPermanentId(player2, "Mourning Thrull");
        destroyWithMortify(harness.getPermanentId(player1, "Absolver Thrull"));
        harness.handlePermanentChosen(player1, creatureId);

        destroyWithMortify(creatureId);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Absolver Thrull");
        harness.assertInGraveyard(player2, "Mourning Thrull");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .doesNotContain("Absolver Thrull");
    }

    @Test
    void entersAndDestroysTargetEnchantment() {
        harness.addToBattlefield(player2, new HissingMiasma());
        UUID enchantmentId = harness.getPermanentId(player2, "Hissing Miasma");
        castAbsolver(enchantmentId);

        harness.assertNotOnBattlefield(player2, "Hissing Miasma");
        harness.assertInGraveyard(player2, "Hissing Miasma");
    }

    @Test
    void deathExilesItHauntingTargetCreature() {
        harness.addToBattlefield(player2, new HissingMiasma());
        harness.addToBattlefield(player2, new MourningThrull());
        UUID enchantmentId = harness.getPermanentId(player2, "Hissing Miasma");
        UUID creatureId = harness.getPermanentId(player2, "Mourning Thrull");
        castAbsolver(enchantmentId);

        UUID absolverId = harness.getPermanentId(player1, "Absolver Thrull");
        destroyWithMortify(absolverId);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, creatureId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Absolver Thrull");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .contains("Absolver Thrull");
    }

    @Test
    void enterTriggerCannotTargetCreature() {
        harness.addToBattlefield(player2, new MourningThrull());
        UUID creatureId = harness.getPermanentId(player2, "Mourning Thrull");
        harness.setHand(player1, List.of(new AbsolverThrull()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, creatureId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an enchantment");
    }

    @Test
    void hauntedCreatureDeathDestroysTargetEnchantment() {
        harness.addToBattlefield(player2, new HissingMiasma());
        harness.addToBattlefield(player2, new HissingMiasma());
        harness.addToBattlefield(player2, new MourningThrull());
        UUID firstEnchantmentId = findPermanents(player2, "Hissing Miasma").getFirst().getId();
        UUID secondEnchantmentId = findPermanents(player2, "Hissing Miasma").get(1).getId();
        UUID creatureId = harness.getPermanentId(player2, "Mourning Thrull");
        castAbsolver(firstEnchantmentId);

        UUID absolverId = harness.getPermanentId(player1, "Absolver Thrull");
        destroyWithMortify(absolverId);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, creatureId);
        harness.passBothPriorities();

        destroyWithMortify(creatureId);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, secondEnchantmentId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Mourning Thrull");
        harness.assertNotOnBattlefield(player2, "Hissing Miasma");
        harness.assertInGraveyard(player2, "Hissing Miasma");
    }

    @Test
    @DisplayName("Haunt offers only creatures as targets")
    void hauntOffersOnlyCreatures() {
        harness.addToBattlefield(player1, new AbsolverThrull());
        harness.addToBattlefield(player2, new HissingMiasma());
        harness.addToBattlefield(player2, new MourningThrull());
        UUID creatureId = harness.getPermanentId(player2, "Mourning Thrull");

        destroyWithMortify(harness.getPermanentId(player1, "Absolver Thrull"));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(creatureId);
    }

    @Test
    @DisplayName("Stays in the graveyard when it dies with no creature to haunt")
    void staysInGraveyardWithNoCreatureToHaunt() {
        harness.addToBattlefield(player1, new AbsolverThrull());

        destroyWithMortify(harness.getPermanentId(player1, "Absolver Thrull"));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Absolver Thrull");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Stays exiled when the haunted creature dies with no enchantment to target")
    void hauntedCreatureDiesWithoutAnyEnchantment() {
        harness.addToBattlefield(player1, new AbsolverThrull());
        harness.addToBattlefield(player2, new MourningThrull());
        UUID creatureId = harness.getPermanentId(player2, "Mourning Thrull");
        destroyWithMortify(harness.getPermanentId(player1, "Absolver Thrull"));
        harness.handlePermanentChosen(player1, creatureId);
        harness.passBothPriorities();

        destroyWithMortify(creatureId);
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Mourning Thrull");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Absolver Thrull");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Haunt doesn't exile the card if it left the graveyard and came back before resolution")
    void hauntDoesNotExileCardThatLeftGraveyardAndCameBack() {
        AbsolverThrull absolver = new AbsolverThrull();
        harness.addToBattlefield(player1, absolver);
        harness.addToBattlefield(player1, new DuskmantleHouseOfShadow());
        harness.addToBattlefield(player2, new MourningThrull());
        harness.setLibrary(player1, List.of());
        destroyWithMortify(harness.getPermanentId(player1, "Absolver Thrull"));
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Mourning Thrull"));

        harness.setHand(player1, List.of(new Reclaim()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, absolver.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(absolver);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Absolver Thrull");
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Absolver Thrull");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    private void castAbsolver(UUID targetId) {
        setupPlayer1Active();
        harness.setHand(player1, List.of(new AbsolverThrull()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0, targetId);
        resolveAllTriggers();
    }

    private void destroyWithMortify(UUID targetId) {
        setupPlayer2Active();
        harness.setHand(player2, List.of(new Mortify()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, targetId);
    }

    private void setupPlayer1Active() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void setupPlayer2Active() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
