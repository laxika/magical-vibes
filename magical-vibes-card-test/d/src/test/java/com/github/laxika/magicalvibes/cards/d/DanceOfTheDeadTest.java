package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.s.SongOfTheDryads;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.c.CrownOfTheAges;
import com.github.laxika.magicalvibes.cards.o.OrderOfTheWhiteShield;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DanceOfTheDead.class, BalduvianBears.class, Disenchant.class, OrderOfTheWhiteShield.class,
        CrownOfTheAges.class})
class DanceOfTheDeadTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving reanimates the creature tapped under your control with the Aura attached")
    void reanimatesTappedAndAttaches() {
        Permanent bears = reanimateBears();

        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Dance of the Dead")
                        && bears.getId().equals(p.getAttachedTo()));
        harness.assertNotInGraveyard(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Enchanted creature gets +1/+1")
    void enchantedCreatureGetsBoost() {
        Permanent bears = reanimateBears();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("Enchanted creature does not untap during its controller's untap step")
    void enchantedCreatureDoesNotUntap() {
        Permanent bears = reanimateBears();
        assertThat(bears.isTapped()).isTrue();

        advanceToUpkeep(player1);

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enchanted creature's controller pays {1}{B} at upkeep to untap it")
    void controllerPaysToUntap() {
        Permanent bears = reanimateBears();

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.passBothPriorities(); // resolve upkeep trigger -> may-pay prompt

        harness.handleMayAbilityChosen(player1, true);

        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Declining the {1}{B} payment leaves the creature tapped")
    void decliningLeavesTapped() {
        Permanent bears = reanimateBears();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLACK, 2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Without any way to pay, nothing is asked and it leaves the creature tapped")
    void cannotPayLeavesTapped() {
        Permanent bears = reanimateBears();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("When the Aura leaves the battlefield, the reanimated creature is sacrificed")
    void sacrificesCreatureWhenAuraLeaves() {
        reanimateBears();
        Permanent aura = findPermanent(player1, "Dance of the Dead");
        assertThat(aura).isNotNull();

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, aura.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Cannot target a noncreature card in a graveyard")
    void cannotTargetNoncreatureCard() {
        harness.setGraveyard(player1, List.of(new Disenchant()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new DanceOfTheDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
    }

    @Test
    @DisplayName("A creature with protection from black cannot remain enchanted")
    void protectionFromBlackCausesAuraAndCreatureToLeave() {
        harness.setGraveyard(player1, List.of(new OrderOfTheWhiteShield()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new DanceOfTheDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Order of the White Shield");
        harness.assertInGraveyard(player1, "Order of the White Shield");
        harness.assertInGraveyard(player1, "Dance of the Dead");
    }

    @Test
    @DisplayName("Reanimates a creature from an opponent's graveyard under your control")
    void reanimatesFromOpponentGraveyard() {
        harness.setGraveyard(player2, List.of(new BalduvianBears()));
        UUID targetId = gd.playerGraveyards.get(player2.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new DanceOfTheDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        assertThat(gd.stack.getFirst().getTargetZone()).isEqualTo(Zone.GRAVEYARD);
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent bears = findPermanent(player1, "Balduvian Bears");
        assertThat(bears).isNotNull();
        assertThat(bears.isTapped()).isTrue();
        harness.assertNotOnBattlefield(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("Protection prevents attachment but sacrifice waits for its trigger to resolve")
    void protectionLeavesCreatureAliveUntilSacrificeResolves() {
        harness.setGraveyard(player1, List.of(new OrderOfTheWhiteShield()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();
        harness.setHand(player1, List.of(new DanceOfTheDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Order of the White Shield");
        harness.assertOnBattlefield(player1, "Dance of the Dead");

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Dance of the Dead");
        harness.assertOnBattlefield(player1, "Order of the White Shield");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Order of the White Shield");
        harness.assertNotOnBattlefield(player1, "Order of the White Shield");
    }

    @Test
    @DisplayName("Removing the Aura before its enter trigger resolves prevents reanimation")
    void removingAuraBeforeEnterTriggerPreventsReanimation() {
        harness.setGraveyard(player1, List.of(new BalduvianBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();
        harness.setHand(player1, List.of(new DanceOfTheDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Dance of the Dead").getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Balduvian Bears");
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player1, "Dance of the Dead");
    }

    @Test
    @DisplayName("Crown of the Ages cannot move the Aura to a creature it did not reanimate")
    void cannotMoveToAnotherCreature() {
        Permanent reanimated = reanimateBears();
        Permanent aura = findPermanent(player1, "Dance of the Dead");
        Permanent other = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        Permanent crown = harness.addToBattlefieldAndReturn(player1, new CrownOfTheAges());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(crown),
                null, aura.getId());
        resolveAllTriggers();

        assertThat(aura.getAttachedTo()).isEqualTo(reanimated.getId());
        assertThat(gqs.getEffectivePower(gd, reanimated)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
    }

    private Permanent reanimateBears() {
        harness.setGraveyard(player1, List.of(new BalduvianBears()));
        UUID targetId = gd.playerGraveyards.get(player1.getId()).getFirst().getId();

        harness.setHand(player1, List.of(new DanceOfTheDead()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, targetId);
        resolveAllTriggers();

        Permanent bears = findPermanent(player1, "Balduvian Bears");
        assertThat(bears).isNotNull();
        return bears;
    }

    @Test
    @CardUsed(SongOfTheDryads.class)
    @DisplayName("Dance of the Dead is put into the graveyard and the permanent is sacrificed when it stops being a creature")
    void fallsOffWhenEnchantedPermanentStopsBeingACreature() {
        Permanent creature = reanimateBears();

        harness.setHand(player1, List.of(new SongOfTheDryads()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Dance of the Dead");
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player1, "Balduvian Bears");
    }
}
