package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GoblinMatron;
import com.github.laxika.magicalvibes.cards.m.MotherBear;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AmorphousAxe.class, GoblinMatron.class, MotherBear.class})
class AmorphousAxeTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +3/+0 and every creature type")
    void equippedCreatureGetsBoostAndEveryCreatureType() {
        Permanent creature = addCreatureReady(player1, new MotherBear());
        Permanent axe = addAxeReady(player1);
        axe.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(gqs.countControlledSubtypePermanents(gd, player1.getId(), CardSubtype.BEAR)).isEqualTo(1);
        assertThat(gqs.countControlledSubtypePermanents(gd, player1.getId(), CardSubtype.ELF)).isEqualTo(1);
        assertThat(gqs.countControlledSubtypePermanents(gd, player1.getId(), CardSubtype.SLIVER)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.CHANGELING)).isFalse();
    }

    @Test
    @DisplayName("Amorphous Axe can equip a creature for {3}")
    void equipsCreature() {
        Permanent axe = addAxeReady(player1);
        Permanent creature = addCreatureReady(player1, new MotherBear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(axe.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Equipped creature loses the Axe's effects when it is removed")
    void effectsEndWhenAxeLeavesBattlefield() {
        Permanent creature = addCreatureReady(player1, new MotherBear());
        Permanent axe = addAxeReady(player1);
        axe.setAttachedTo(creature.getId());

        gd.playerBattlefields.get(player1.getId()).remove(axe);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.CHANGELING)).isFalse();
        assertThat(gqs.countControlledSubtypePermanents(gd, player1.getId(), CardSubtype.ELF)).isZero();
    }

    @Test
    @DisplayName("Re-equipping moves the effects only when the ability resolves")
    void reequippingMovesEffectsOnResolution() {
        Permanent axe = addAxeReady(player1);
        Permanent first = addCreatureReady(player1, new MotherBear());
        Permanent second = addCreatureReady(player1, new MotherBear());
        axe.setAttachedTo(first.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, second.getId());

        assertThat(axe.getAttachedTo()).isEqualTo(first.getId());
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(2);
        assertThat(gqs.countControlledSubtypePermanents(gd, player1.getId(), CardSubtype.ELF)).isEqualTo(1);

        harness.passBothPriorities();

        assertThat(axe.getAttachedTo()).isEqualTo(second.getId());
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(5);
        assertThat(gqs.countControlledSubtypePermanents(gd, player1.getId(), CardSubtype.ELF)).isEqualTo(1);
    }

    @Test
    @DisplayName("Equip cannot target an opponent's creature")
    void cannotEquipOpponentsCreature() {
        Permanent axe = addAxeReady(player1);
        Permanent creature = addCreatureReady(player2, new MotherBear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature you control");

        assertThat(axe.getAttachedTo()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("Equip cannot be activated outside a main phase")
    void cannotEquipDuringCombat() {
        addAxeReady(player1);
        Permanent creature = addCreatureReady(player1, new MotherBear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    @DisplayName("An illegal equip target leaves the Axe attached to its previous creature")
    void failedReequipPreservesPreviousAttachment() {
        Permanent axe = addAxeReady(player1);
        Permanent first = addCreatureReady(player1, new MotherBear());
        Permanent second = addCreatureReady(player1, new MotherBear());
        axe.setAttachedTo(first.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, second.getId());
        gd.playerBattlefields.get(player1.getId()).remove(second);
        harness.passBothPriorities();

        assertThat(axe.getAttachedTo()).isEqualTo(first.getId());
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(5);
        assertThat(gqs.countControlledSubtypePermanents(gd, player1.getId(), CardSubtype.ELF)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Creature cards in the library don't become every creature type while the Axe is on the battlefield")
    void creatureCardsInLibraryKeepTheirTypes() {
        Permanent creature = addCreatureReady(player1, new MotherBear());
        Permanent axe = addAxeReady(player1);
        axe.setAttachedTo(creature.getId());
        MotherBear bearCard = new MotherBear();
        harness.setLibrary(player1, List.of(bearCard));

        harness.castFromHand(player1, new GoblinMatron(), "{2}{R}");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bearCard);
        assertThat(gameLogContains("finds no Goblin cards")).isTrue();
    }

    @Test
    @DisplayName("The Axe's effects apply to an equipped creature an opponent controls and to no other creature")
    void affectsEquippedCreatureControlledByOpponent() {
        Permanent axe = addAxeReady(player1);
        Permanent own = addCreatureReady(player1, new MotherBear());
        Permanent equipped = addCreatureReady(player2, new MotherBear());
        Permanent other = addCreatureReady(player2, new MotherBear());
        axe.setAttachedTo(equipped.getId());

        assertThat(gqs.getEffectivePower(gd, equipped)).isEqualTo(5);
        assertThat(gqs.hasEffectiveSubtype(gd, equipped, CardSubtype.ELF)).isTrue();
        assertThat(gqs.getEffectivePower(gd, own)).isEqualTo(2);
        assertThat(gqs.hasEffectiveSubtype(gd, own, CardSubtype.ELF)).isFalse();
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
        assertThat(gqs.hasEffectiveSubtype(gd, other, CardSubtype.ELF)).isFalse();
    }

    private Permanent addAxeReady(com.github.laxika.magicalvibes.model.Player player) {
        return addCreatureReady(player, new AmorphousAxe());
    }
}
