package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.t.TaintedField;
import com.github.laxika.magicalvibes.cards.t.TerohsFaithful;
import com.github.laxika.magicalvibes.cards.u.Unhinge;
import com.github.laxika.magicalvibes.model.CardColor;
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

@CardUsed({StrengthOfLunacy.class, StrengthOfIsolation.class, TerohsFaithful.class,
        TaintedField.class, Unhinge.class})
class StrengthOfLunacyTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +2/+1 and protection from white")
    void enchantedCreatureGetsBoostAndProtection() {
        Permanent faithful = addCreatureReady(player1, new TerohsFaithful());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new StrengthOfLunacy());
        aura.setAttachedTo(faithful.getId());

        assertThat(gqs.getEffectivePower(gd, faithful)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, faithful)).isEqualTo(5);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, faithful, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, faithful, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Removing Strength of Lunacy removes its bonuses")
    void effectsStopWhenRemoved() {
        Permanent faithful = addCreatureReady(player1, new TerohsFaithful());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new StrengthOfLunacy());
        aura.setAttachedTo(faithful.getId());

        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThat(gqs.getEffectivePower(gd, faithful)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, faithful)).isEqualTo(4);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, faithful, CardColor.WHITE)).isFalse();
    }

    @Test
    @DisplayName("Resolving Strength of Lunacy attaches it to a creature")
    void resolvesAndAttaches() {
        Permanent faithful = addCreatureReady(player1, new TerohsFaithful());
        harness.setHand(player1, List.of(new StrengthOfLunacy()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, faithful.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getClass() == StrengthOfLunacy.class
                        && faithful.getId().equals(permanent.getAttachedTo()));
    }

    @Test
    @DisplayName("Cannot enchant a noncreature permanent")
    void cannotTargetNonCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new TaintedField());
        harness.setHand(player1, List.of(new StrengthOfLunacy()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Madness casts Strength of Lunacy for black mana")
    void madnessCastsForBlackMana() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TerohsFaithful());
        StrengthOfLunacy lunacy = discardViaUnhinge();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(lunacy.getId())
                        && target.getId().equals(permanent.getAttachedTo()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Declining madness puts Strength of Lunacy into the graveyard")
    void decliningMadnessPutsItIntoGraveyard() {
        StrengthOfLunacy lunacy = discardViaUnhinge();

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getId().equals(lunacy.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(lunacy.getId()));
    }

    @Test
    @DisplayName("Protection from white prevents white Auras from targeting the enchanted creature")
    void protectionFromWhitePreventsWhiteAuraTargeting() {
        Permanent faithful = addCreatureReady(player1, new TerohsFaithful());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new StrengthOfLunacy());
        aura.setAttachedTo(faithful.getId());
        harness.setHand(player1, List.of(new StrengthOfIsolation()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, faithful.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection from white");
    }

    @Test
    @DisplayName("Strength of Lunacy can enchant an opponent's creature without affecting other creatures")
    void enchantsOpponentCreatureOnly() {
        Permanent target = addCreatureReady(player2, new TerohsFaithful());
        Permanent other = addCreatureReady(player1, new TerohsFaithful());
        harness.setHand(player1, List.of(new StrengthOfLunacy()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(5);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.WHITE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(4);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, other, CardColor.WHITE)).isFalse();
    }

    @Test
    @DisplayName("Two Strength of Lunacy Auras stack their boosts")
    void multipleAurasStack() {
        Permanent target = addCreatureReady(player1, new TerohsFaithful());
        harness.setHand(player1, List.of(new StrengthOfLunacy(), new StrengthOfLunacy()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(6);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.WHITE)).isTrue();
    }

    @Test
    @DisplayName("Madness without a legal creature target puts the Aura into the graveyard without spending mana")
    void madnessWithoutTargets() {
        StrengthOfLunacy lunacy = discardViaUnhinge();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getId().equals(lunacy.getId()));
        harness.assertInGraveyard(player1, "Strength of Lunacy");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Madness cannot be paid with only colorless mana")
    void madnessRequiresBlackMana() {
        addCreatureReady(player1, new TerohsFaithful());
        StrengthOfLunacy lunacy = discardViaUnhinge();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        // Its target is chosen before its cost is paid (CR 601.2c, 601.2h); the unpayable cast is then undone.
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getId().equals(lunacy.getId()));
        harness.assertInGraveyard(player1, "Strength of Lunacy");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    private StrengthOfLunacy discardViaUnhinge() {
        StrengthOfLunacy lunacy = new StrengthOfLunacy();
        harness.setHand(player1, List.of(lunacy));
        harness.setHand(player2, List.of(new Unhinge()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        return lunacy;
    }
}
