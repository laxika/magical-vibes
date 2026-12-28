package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.n.NyxbornRollicker;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.Rancor;
import com.github.laxika.magicalvibes.cards.t.TimeWarp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmoryPaladin.class, GiantGrowth.class, GrizzlyBears.class, LeoninScimitar.class,
        NyxbornRollicker.class, Rancor.class, Plains.class, TimeWarp.class})
class ArmoryPaladinTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the top card when you cast an Equipment spell")
    void exilesTopCardForEquipmentSpell() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(topCard.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Exiles the top card when you cast an Aura spell")
    void exilesTopCardForAuraSpell() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new Rancor()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(topCard.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Does not trigger for a non-Aura, non-Equipment spell")
    void doesNotTriggerForOtherSpells() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(topCard.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("The exiled spell can be cast by paying its normal mana cost")
    void castsExiledSpell() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castFromExile(player1, topCard.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.findExiledCard(topCard.getId())).isNull();
    }

    @Test
    @DisplayName("An opponent's Equipment spell does not trigger the ability")
    void opponentEquipmentDoesNotTrigger() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new LeoninScimitar()));
        harness.addMana(player2, ManaColor.WHITE, 1);

        harness.castArtifact(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.findExiledCard(topCard.getId())).isNull();
    }

    @Test
    @DisplayName("Casting Equipment with an empty library still resolves the spell")
    void emptyLibraryDoesNothing() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Leonin Scimitar");
        assertThat(ExilePlayPermissions.holders(gd)).isEmpty();
    }

    @Test
    @DisplayName("Play permission lasts through the next turn and then expires without moving the card")
    void permissionExpiresAfterNextTurn() {
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        finishTurnAndAdvanceToMain(player2);
        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
        finishTurnAndAdvanceToMain(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
        finishTurnAndAdvanceToMain(player2);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(topCard.getId());
        assertThat(gd.findExiledCard(topCard.getId())).isNotNull();
    }

    @Test
    @DisplayName("The exiled card can be played as a land")
    void playsExiledLand() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.castFromExile(player1, topCard.getId());

        harness.assertOnBattlefield(player1, "Plains");
        assertThat(gd.findExiledCard(topCard.getId())).isNull();
    }

    @Test
    @DisplayName("Permission expires at the end of your next turn even when it is an extra turn")
    void permissionExpiresAfterExtraTurn() {
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new LeoninScimitar(), new TimeWarp()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();

        finishTurnAndAdvanceToMain(player1);
        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
        finishTurnAndAdvanceToMain(player2);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(topCard.getId());
        assertThat(gd.findExiledCard(topCard.getId())).isNotNull();
    }

    @Test
    @DisplayName("The ability resolves before the spell, and an exiled land can't be played until the stack is empty")
    void exiledLandWaitsForAnEmptyStack() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
        harness.assertNotOnBattlefield(player1, "Leonin Scimitar");
        assertThatThrownBy(() -> harness.castFromExile(player1, topCard.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(topCard.getId())).isNotNull();

        harness.passBothPriorities();
        harness.castFromExile(player1, topCard.getId());

        harness.assertOnBattlefield(player1, "Plains");
    }

    @Test
    @DisplayName("Casting an exiled Equipment card triggers the ability again")
    void castingExiledEquipmentTriggersAgain() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card exiledEquipment = new LeoninScimitar();
        Card nextCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(exiledEquipment, nextCard));
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nextCard);

        harness.castFromExile(player1, exiledEquipment.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(ExilePlayPermissions.holder(gd, nextCard.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The exiled card can still be cast after Armory Paladin leaves the battlefield")
    void permissionOutlastsArmoryPaladin() {
        Permanent paladin = harness.addToBattlefieldAndReturn(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, paladin));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castFromExile(player1, topCard.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Armory Paladin");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature card cast bestowed is an Aura spell and triggers the ability")
    void bestowedSpellTriggers() {
        Permanent paladin = harness.addToBattlefieldAndReturn(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new NyxbornRollicker()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castWithAlternateCost(player1, 0, paladin.getId());
        harness.passBothPriorities();

        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("A card with bestow cast as a creature spell does not trigger the ability")
    void bestowCardCastAsCreatureDoesNotTrigger() {
        harness.addToBattlefield(player1, new ArmoryPaladin());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new NyxbornRollicker()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Nyxborn Rollicker");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
    }

    private void finishTurnAndAdvanceToMain(com.github.laxika.magicalvibes.model.Player nextPlayer) {
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(nextPlayer, TurnStep.PRECOMBAT_MAIN);
    }
}
