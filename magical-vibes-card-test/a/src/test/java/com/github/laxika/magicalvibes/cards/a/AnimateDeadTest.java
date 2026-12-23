package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.c.CrownOfTheAges;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.Replenish;
import com.github.laxika.magicalvibes.cards.s.SongOfTheDryads;
import com.github.laxika.magicalvibes.cards.s.StoneRain;
import com.github.laxika.magicalvibes.cards.w.WhiteKnight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ActOfAggression.class, AnimateDead.class, Clone.class, CrownOfTheAges.class, Disenchant.class,
        GrafdiggersCage.class, GrizzlyBears.class, Replenish.class, SongOfTheDryads.class, StoneRain.class,
        WhiteKnight.class})
class AnimateDeadTest extends BaseCardTest {

    private void reanimateGrizzlyBears() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castEnchantment(player1, 0, bears.getId());
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Animate Dead is put into the graveyard and the permanent is sacrificed when it stops being a creature")
    void fallsOffWhenEnchantedPermanentStopsBeingACreature() {
        reanimateGrizzlyBears();
        Permanent bears = findPermanent(player1, "Grizzly Bears");

        harness.setHand(player1, List.of(new SongOfTheDryads()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Animate Dead");

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Replenish leaves Animate Dead in the graveyard when no graveyard has a creature card (CR 303.4g)")
    void cannotEnterEnchantingACreatureOnTheBattlefield() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AnimateDead()));

        harness.castFromHand(player1, new Replenish(), "{3}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Animate Dead");
        harness.assertInGraveyard(player1, "Animate Dead");
    }

    @Test
    @DisplayName("Replenish puts Animate Dead onto the battlefield enchanting the only creature card in a graveyard")
    void replenishEnchantsTheOnlyCreatureCard() {
        harness.setGraveyard(player1, List.of(new AnimateDead()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        harness.castFromHand(player1, new Replenish(), "{3}{W}");
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(findPermanent(player1, "Animate Dead").getAttachedTo()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("Replenish has its controller choose which creature card in a graveyard Animate Dead enchants")
    void replenishAsksWhichCreatureCard() {
        harness.setGraveyard(player1, List.of(new AnimateDead(), new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new WhiteKnight(), new StoneRain()));

        harness.castFromHand(player1, new Replenish(), "{3}{W}");
        harness.passBothPriorities();

        var choice = gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice.cardPool()).extracting(card -> card.getName())
                .containsExactlyInAnyOrder("Grizzly Bears", "White Knight");
        harness.assertNotOnBattlefield(player1, "Animate Dead");
        int knightIndex = choice.cardPool().get(0).getName().equals("White Knight") ? 0 : 1;
        harness.handleGraveyardCardChosen(player1, knightIndex);
        harness.assertOnBattlefield(player1, "Animate Dead");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "White Knight");
    }

    @Test
    @DisplayName("The creature is sacrificed when Animate Dead leaves after having lost its abilities")
    void delayedSacrificeSurvivesAuraLosingItsAbilities() {
        reanimateGrizzlyBears();
        Permanent aura = findPermanent(player1, "Animate Dead");

        harness.setHand(player1, List.of(new SongOfTheDryads()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castEnchantment(player1, 0, aura.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Animate Dead");
        harness.assertOnBattlefield(player1, "Grizzly Bears");

        harness.setHand(player1, List.of(new StoneRain()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player1, 0, aura.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Animate Dead");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("No sacrifice ability triggers when Animate Dead leaves before its enters ability resolves (CR 603.7a)")
    void noDelayedTriggerBeforeEntersAbilityResolves() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player1, List.of(new AnimateDead(), new Disenchant()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Animate Dead").getId());

        harness.assertInGraveyard(player1, "Animate Dead");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A reanimated Clone may enter as a copy and stays enchanted by Animate Dead")
    void reanimatedCloneEntersAsEnchantedCopy() {
        Permanent original = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Clone clone = new Clone();
        harness.setGraveyard(player1, List.of(clone));
        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castEnchantment(player1, 0, clone.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        resolveAllTriggers();

        Permanent copy = findPermanent(player1, "Grizzly Bears");
        assertThat(findPermanent(player1, "Animate Dead").getAttachedTo()).isEqualTo(copy.getId());
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, original)).isEqualTo(2);
    }

    @Test
    @DisplayName("Casting Animate Dead targeting a creature card in a graveyard puts it on the stack")
    void castingPutsOnStack() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ENCHANTMENT_SPELL);
        assertThat(gd.stack.getFirst().getTargetZone()).isEqualTo(Zone.GRAVEYARD);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(targetId);
    }

    @Test
    @DisplayName("Resolving reanimates the creature under your control with the Aura attached")
    void reanimatesAndAttaches() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears).isNotNull();
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Animate Dead")
                        && bears.getId().equals(p.getAttachedTo()));
    }

    @Test
    @DisplayName("Enchanted creature gets -1/-0")
    void enchantedCreatureGetsDebuff() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Reanimates a creature from an opponent's graveyard under your control")
    void reanimatesFromOpponentGraveyard() {
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player2.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("When the Aura leaves the battlefield, the reanimated creature is sacrificed")
    void sacrificesCreatureWhenAuraLeaves() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead(), new Disenchant()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent aura = findPermanent(player1, "Animate Dead");
        assertThat(aura).isNotNull();

        harness.addMana(player1, ManaColor.WHITE, 2);
        // Disenchant is now at hand index 0 (Animate Dead was cast out of hand).
        harness.castInstant(player1, 0, aura.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Fizzling after the target leaves the graveyard puts Animate Dead into its owner's graveyard")
    void fizzlesIfTargetLeavesGraveyardBeforeResolution() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        gd.playerGraveyards.get(player1.getId()).clear();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Animate Dead");
    }

    @Test
    @DisplayName("A creature with protection from black is not legally enchanted and is sacrificed")
    void sacrificesCreatureThatAnimateDeadCannotEnchant() {
        harness.setGraveyard(player1, List.of(new WhiteKnight()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "White Knight");
        harness.assertInGraveyard(player1, "White Knight");
        harness.assertInGraveyard(player1, "Animate Dead");
    }

    @Test
    @DisplayName("Destroying Animate Dead before its reanimation ability resolves leaves the target in the graveyard")
    void canDestroyAuraBeforeReanimationAbilityResolves() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();

        Permanent aura = findPermanent(player1, "Animate Dead");
        assertThat(aura).isNotNull();

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A reanimated opponent creature returns to its owner's graveyard when Animate Dead leaves")
    void sacrificesOpponentCreatureIntoItsOwnersGraveyard() {
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player2.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent aura = findPermanent(player1, "Animate Dead");
        assertThat(aura).isNotNull();

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, aura.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A Grafdigger's Cage keeps a targeted opponent creature in its owner's graveyard")
    void blockedOpponentCreatureStaysInItsOwnersGraveyard() {
        harness.enterBattlefieldAndReturn(player1, new GrafdiggersCage());
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player2.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Animate Dead");
    }

    @Test
    @DisplayName("Cannot target a noncreature card in a graveyard")
    void cannotTargetNoncreatureCard() {
        harness.setGraveyard(player1, List.of(new Disenchant()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target card must be a creature card");
    }

    @Test
    @DisplayName("Protection removes the Aura before a separate sacrifice trigger resolves")
    void protectedCreatureSurvivesUntilSacrificeTriggerResolves() {
        harness.setGraveyard(player1, List.of(new WhiteKnight()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();
        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Animate Dead");
        harness.assertOnBattlefield(player1, "White Knight");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "White Knight");
        harness.assertInGraveyard(player1, "White Knight");
    }

    @Test
    @DisplayName("Crown of the Ages cannot move Animate Dead to a different creature")
    void cannotMoveToCreatureItDidNotReanimate() {
        Permanent crown = harness.addToBattlefieldAndReturn(player1, new CrownOfTheAges());
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();
        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        resolveAllTriggers();

        Permanent aura = findPermanent(player1, "Animate Dead");
        Permanent reanimatedCreature = findPermanent(player1, "Grizzly Bears");
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(crown),
                null, aura.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(aura.getAttachedTo()).isEqualTo(reanimatedCreature.getId());
        assertThat(gqs.getEffectivePower(gd, reanimatedCreature)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, otherCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Destroying the Aura leaves the creature alive until the sacrifice trigger resolves")
    void auraRemovalUsesSeparateSacrificeTrigger() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();
        harness.setHand(player1, List.of(new AnimateDead(), new Disenchant()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        resolveAllTriggers();

        Permanent aura = findPermanent(player1, "Animate Dead");
        Permanent creature = findPermanent(player1, "Grizzly Bears");
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());

        harness.assertInGraveyard(player1, "Animate Dead");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);

        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("When the Aura leaves, the creature's current controller sacrifices it")
    void currentControllerSacrificesWhenAuraLeaves() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();
        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();
        Permanent aura = findPermanent(player1, "Animate Dead");
        Permanent bears = findPermanent(player1, "Grizzly Bears");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ActOfAggression(), new Disenchant()));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castAndResolveInstant(player2, 0, bears.getId());
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player2, 0, aura.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Doesn't resolve if the targeted card left the graveyard and came back")
    void doesNotReturnATargetThatLeftTheGraveyardAndCameBack() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player1, List.of(new AnimateDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, bears.getId());
        gd.markGraveyardExit(bears.getId());
        gd.markGraveyardEntry(bears);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Animate Dead");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }
}
