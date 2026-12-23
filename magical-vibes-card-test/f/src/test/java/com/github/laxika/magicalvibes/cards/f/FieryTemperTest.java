package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AvenTrooper;
import com.github.laxika.magicalvibes.cards.u.Unhinge;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FieryTemper.class, AvenTrooper.class, Unhinge.class})
class FieryTemperTest extends BaseCardTest {

    /** Force player1 to discard Fiery Temper via Unhinge from player2. */
    private FieryTemper discardViaUnhinge() {
        FieryTemper temper = new FieryTemper();
        harness.setHand(player1, List.of(temper));
        harness.setHand(player2, List.of(new Unhinge()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        return temper;
    }

    @Test
    @DisplayName("Deals 3 damage to target player")
    void deals3DamageToPlayer() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new FieryTemper()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Deals 3 damage to target creature, destroying a 1/1")
    void deals3DamageToCreature() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new AvenTrooper()).getId();
        harness.setHand(player1, List.of(new FieryTemper()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Aven Trooper");
    }

    @Test
    @DisplayName("Discarding Fiery Temper exiles it and offers madness cast")
    void discardTriggersMadness() {
        FieryTemper temper = discardViaUnhinge();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(temper.getId()));
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getLast().getDescription()).contains("madness");

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("Declining madness cast puts the card into the graveyard")
    void decliningMadnessGoesToGraveyard() {
        FieryTemper temper = discardViaUnhinge();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getId().equals(temper.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(temper.getId()));
    }

    @Test
    @DisplayName("Accepting madness cast pays {R} and deals 3 damage to any target")
    void acceptingMadnessDealsDamage() {
        harness.setLife(player2, 20);
        discardViaUnhinge();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertInGraveyard(player1, "Fiery Temper");
    }

    @Test
    @DisplayName("A madness cast pays its cost only once its target is chosen")
    void madnessCostIsPaidAfterTheTargetIsChosen() {
        FieryTemper temper = discardViaUnhinge();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);

        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == temper);
    }

    @Test
    @DisplayName("Can target its own controller")
    void canDamageController() {
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new FieryTemper()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player1.getId());

        harness.assertLife(player1, 17);
        harness.assertInGraveyard(player1, "Fiery Temper");
    }

    @Test
    @DisplayName("Madness can target a creature during the opponent's turn")
    void madnessCanDamageCreature() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new AvenTrooper()).getId();
        FieryTemper temper = discardViaUnhinge();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Aven Trooper");
        harness.assertInGraveyard(player2, "Aven Trooper");
        harness.assertInGraveyard(player1, "Fiery Temper");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getId().equals(temper.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Unpayable madness puts the card into the graveyard without dealing damage")
    void unpayableMadnessGoesToGraveyard() {
        harness.setLife(player2, 20);
        FieryTemper temper = discardViaUnhinge();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        // Its target is chosen before its cost is paid (CR 601.2c, 601.2h); the unpayable cast is then undone.
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Fiery Temper");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getId().equals(temper.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Madness cast can be paid with mana spendable only on spells cast from exile")
    void madnessPaidWithExileSpellMana() {
        harness.setLife(player2, 20);
        discardViaUnhinge();
        addRestrictedRed(new ManaRestriction.ExiledSpells());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Madness cast can be paid with mana that can't be spent on spells cast from hand")
    void madnessPaidWithNonHandSpellMana() {
        harness.setLife(player2, 20);
        discardViaUnhinge();
        addRestrictedRed(new ManaRestriction.NonHandSpells());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Mana spendable only on spells cast from exile can't cast it from hand")
    void exileSpellManaCannotCastFromHand() {
        harness.setHand(player1, List.of(new FieryTemper()));
        addRestrictedRed(new ManaRestriction.ExiledSpells());
        addRestrictedRed(new ManaRestriction.ExiledSpells());
        addRestrictedRed(new ManaRestriction.ExiledSpells());

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void addRestrictedRed(ManaRestriction restriction) {
        gd.playerManaPools.get(player1.getId()).add(
                new ManaUnit(ManaColor.RED, restriction, Set.of(), ManaProvenance.NONE, ManaExpiry.STEP), 1);
    }

    @Test
    @DisplayName("Madness can't cast the card if it left exile and was exiled again before the trigger resolved")
    void madnessDoesNotFollowTheCardIntoANewExileStay() {
        FieryTemper temper = discardViaUnhinge();
        harness.addMana(player1, ManaColor.RED, 1);
        gd.removeFromExile(temper.getId());
        gd.addToExile(player1.getId(), temper);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.findExiledCard(temper.getId())).isNotNull();
    }
}
