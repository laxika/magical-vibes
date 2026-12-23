package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.ChainLightning;
import com.github.laxika.magicalvibes.cards.d.Deflection;
import com.github.laxika.magicalvibes.cards.e.EnchantmentAlteration;
import com.github.laxika.magicalvibes.cards.f.FireWhip;
import com.github.laxika.magicalvibes.cards.g.GiantStrength;
import com.github.laxika.magicalvibes.cards.r.Replenish;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BartelRuneaxe.class, GiantStrength.class, BarbaryApes.class, ChainLightning.class,
        EnchantmentAlteration.class, Replenish.class, Deflection.class, FireWhip.class})
class BartelRuneaxeTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking does not cause Bartel Runeaxe to tap")
    void vigilanceKeepsBartelUntappedWhenAttacking() {
        Permanent bartel = addCreatureReady(player1, new BartelRuneaxe());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        assertThat(bartel.isTapped()).isFalse();
        assertThat(bartel.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Its controller's Aura spells cannot target Bartel Runeaxe")
    void ownAuraSpellsCannotTargetBartel() {
        Permanent bartel = harness.addToBattlefieldAndReturn(player1, new BartelRuneaxe());
        harness.setHand(player1, List.of(new GiantStrength()));
        harness.addMana(player1, ManaColor.RED, 2);
        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, bartel.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be enchanted by other Auras");
    }

    @Test
    @DisplayName("An Aura on the battlefield can be moved onto Bartel Runeaxe")
    void auraCanMoveOntoBartelWithoutBeingCast() {
        Permanent ape = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        Permanent bartel = harness.addToBattlefieldAndReturn(player2, new BartelRuneaxe());
        int powerBefore = gqs.getEffectivePower(gd, bartel);
        harness.setHand(player1, List.of(new GiantStrength()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castEnchantment(player1, 0, ape.getId());
        harness.passBothPriorities();
        Permanent aura = findPermanent(player1, "Giant Strength");

        harness.setHand(player1, List.of(new EnchantmentAlteration()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(aura.getAttachedTo()).isEqualTo(bartel.getId());
        assertThat(gqs.getEffectivePower(gd, bartel)).isEqualTo(powerBefore + 2);
    }

    @Test
    @DisplayName("An Aura returning from a graveyard can enchant Bartel Runeaxe")
    void auraReturningFromGraveyardCanEnchantBartel() {
        Permanent bartel = harness.addToBattlefieldAndReturn(player2, new BartelRuneaxe());
        int powerBefore = gqs.getEffectivePower(gd, bartel);
        GiantStrength aura = new GiantStrength();
        harness.setGraveyard(player1, List.of(aura));

        harness.castFromHand(player1, new Replenish(), "{3}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Giant Strength");
        assertThat(findPermanent(player1, "Giant Strength").getAttachedTo()).isEqualTo(bartel.getId());
        harness.assertNotInGraveyard(player1, "Giant Strength");
        assertThat(gqs.getEffectivePower(gd, bartel)).isEqualTo(powerBefore + 2);
    }


    @Test
    @DisplayName("Aura spells cannot target Bartel Runeaxe")
    void auraSpellsCannotTargetBartelRuneaxe() {
        Permanent bartel = harness.addToBattlefieldAndReturn(player2, new BartelRuneaxe());

        harness.setHand(player1, List.of(new GiantStrength()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, bartel.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be enchanted by other Auras");
    }

    @Test
    @DisplayName("Non-Aura spells can target Bartel Runeaxe")
    void nonAuraSpellsCanTargetBartelRuneaxe() {
        Permanent bartel = harness.addToBattlefieldAndReturn(player2, new BartelRuneaxe());

        harness.setHand(player1, List.of(new ChainLightning()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorcery(player1, 0, bartel.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Chain Lightning"));
    }

    @Test
    @DisplayName("Aura spells can target other creatures")
    void auraSpellsCanTargetOtherCreatures() {
        Permanent ape = harness.addToBattlefieldAndReturn(player2, new BarbaryApes());

        harness.setHand(player1, List.of(new GiantStrength()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castEnchantment(player1, 0, ape.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ape)).isEqualTo(4);
    }

    @Test
    @DisplayName("An Aura spell's target cannot be changed to Bartel Runeaxe")
    void auraSpellCannotBeRedirectedToBartel() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        Permanent otherApes = harness.addToBattlefieldAndReturn(player2, new BarbaryApes());
        Permanent bartel = harness.addToBattlefieldAndReturn(player2, new BartelRuneaxe());
        GiantStrength aura = new GiantStrength();
        harness.setHand(player1, List.of(aura));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setHand(player2, List.of(new Deflection()));
        harness.addMana(player2, ManaColor.BLUE, 4);

        harness.castEnchantment(player1, 0, originalTarget.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, aura.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(otherApes.getId())
                .doesNotContain(bartel.getId());
        harness.handlePermanentChosen(player2, otherApes.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Giant Strength").getAttachedTo()).isEqualTo(otherApes.getId());
    }

    @Test
    @DisplayName("An activated ability of an Aura can target Bartel Runeaxe")
    void activatedAbilityOfAuraCanTargetBartel() {
        Permanent apes = addCreatureReady(player1, new BarbaryApes());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FireWhip());
        aura.setAttachedTo(apes.getId());
        Permanent bartel = harness.addToBattlefieldAndReturn(player2, new BartelRuneaxe());

        harness.activateAbility(player1, 1, null, bartel.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Fire Whip");
        assertThat(bartel.getMarkedDamage()).isEqualTo(1);
    }
}
