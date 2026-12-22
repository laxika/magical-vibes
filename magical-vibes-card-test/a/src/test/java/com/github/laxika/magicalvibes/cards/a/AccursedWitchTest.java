package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CurseOfTheBloodyTome;
import com.github.laxika.magicalvibes.cards.d.DuskmantleHouseOfShadow;
import com.github.laxika.magicalvibes.cards.i.InfectiousCurse;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.m.Moonmist;
import com.github.laxika.magicalvibes.cards.r.Reclaim;
import com.github.laxika.magicalvibes.cards.s.SearingSpear;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AccursedWitch.class, InfectiousCurse.class, MindRot.class, SearingSpear.class,
        CurseOfTheBloodyTome.class, DuskmantleHouseOfShadow.class, Reclaim.class, Moonmist.class})
class AccursedWitchTest extends BaseCardTest {

    @Test
    @DisplayName("When it dies, it returns transformed attached to target opponent")
    void diesAndReturnsTransformedAttachedToTargetOpponent() {
        Permanent witch = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        harness.setHand(player2, List.of(new SearingSpear()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, witch.getId());
        harness.passBothPriorities();

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice) {
            harness.handlePermanentChosen(player1, player2.getId());
        }
        harness.passBothPriorities();

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(witch.getOriginalCard().getId()))
                .findFirst()
                .orElseThrow();
        assertThat(returned.getCard()).isInstanceOf(InfectiousCurse.class);
        assertThat(returned.isTransformed()).isTrue();
        assertThat(returned.getAttachedTo()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("An opponent's spell that targets the Witch costs {1} less")
    void frontFaceReducesOpponentSpellTargetingIt() {
        Permanent witch = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        harness.setHand(player2, List.of(new SearingSpear()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, witch.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("The Curse's controller pays {1} less for a spell that targets the enchanted player")
    void backFaceReducesControllerSpellTargetingEnchantedPlayer() {
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        curse.setCard(curse.getOriginalCard().getBackFaceCard());
        curse.setTransformed(true);
        curse.setAttachedTo(player2.getId());
        harness.setHand(player1, List.of(new MindRot()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, player2.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("A Curse aimed at the enchanted player shows as playable at the reduced cost and casts for it")
    void curseTargetingEnchantedPlayerIsPlayableAtReducedCost() {
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        curse.setCard(curse.getOriginalCard().getBackFaceCard());
        curse.setTransformed(true);
        curse.setAttachedTo(player2.getId());
        harness.setHand(player1, List.of(new CurseOfTheBloodyTome()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);

        harness.castEnchantment(player1, 0, player2.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("At the enchanted player's upkeep, that player loses 1 life and the Curse's controller gains 1 life")
    void enchantedPlayerLosesLifeAndControllerGainsLifeAtUpkeep() {
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        curse.setCard(curse.getOriginalCard().getBackFaceCard());
        curse.setTransformed(true);
        curse.setAttachedTo(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("The Witch doesn't reduce the cost of its controller's own spell that targets it")
    void frontFaceDoesNotReduceItsControllersSpell() {
        Permanent witch = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        harness.setHand(player1, List.of(new SearingSpear()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, witch.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A second Witch that isn't targeted gives no additional reduction")
    void anotherWitchDoesNotGiveAnAdditionalReduction() {
        Permanent witch = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        harness.addToBattlefield(player1, new AccursedWitch());
        harness.setHand(player2, List.of(new SearingSpear()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, witch.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("The Curse doesn't reduce the enchanted player's own spells")
    void backFaceDoesNotReduceAnotherPlayersSpell() {
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        curse.setCard(curse.getOriginalCard().getBackFaceCard());
        curse.setTransformed(true);
        curse.setAttachedTo(player2.getId());
        harness.setHand(player2, List.of(new SearingSpear()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, player2.getId());

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The Curse doesn't reduce spells that target a player it doesn't enchant")
    void backFaceDoesNotReduceSpellsTargetingOtherPlayers() {
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        curse.setCard(curse.getOriginalCard().getBackFaceCard());
        curse.setTransformed(true);
        curse.setAttachedTo(player2.getId());
        harness.setHand(player1, List.of(new SearingSpear()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player1.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The Curse doesn't trigger during the upkeep of a player it doesn't enchant")
    void doesNotTriggerDuringUnenchantedPlayersUpkeep() {
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        curse.setCard(curse.getOriginalCard().getBackFaceCard());
        curse.setTransformed(true);
        curse.setAttachedTo(player2.getId());

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Doesn't return if it was exiled from the graveyard before the trigger resolved")
    void doesNotReturnIfRemovedFromGraveyardBeforeTriggerResolves() {
        Permanent witch = harness.addToBattlefieldAndReturn(player1, new AccursedWitch());
        harness.setHand(player2, List.of(new SearingSpear()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, witch.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Accursed Witch");
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice) {
            harness.handlePermanentChosen(player1, player2.getId());
        }
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(witch.getOriginalCard()));
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Infectious Curse");
        harness.assertNotOnBattlefield(player1, "Accursed Witch");
    }

    @Test
    @DisplayName("Doesn't return if it left the graveyard and came back before the trigger resolved")
    void doesNotReturnIfItLeftGraveyardAndCameBack() {
        AccursedWitch card = new AccursedWitch();
        Permanent witch = harness.addToBattlefieldAndReturn(player1, card);
        harness.addToBattlefield(player1, new DuskmantleHouseOfShadow());
        harness.setLibrary(player1, List.of());
        harness.setHand(player2, List.of(new SearingSpear()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, witch.getId());
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice) {
            harness.handlePermanentChosen(player1, player2.getId());
        }
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Reclaim()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, card.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(card);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Accursed Witch");
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Accursed Witch");
        harness.assertNotOnBattlefield(player1, "Infectious Curse");
    }

    @Test
    @DisplayName("Transforming on the battlefield puts the unattached Curse into the graveyard without a dies trigger")
    void transformingInPlacePutsUnattachedCurseIntoGraveyard() {
        harness.addToBattlefield(player1, new AccursedWitch());

        harness.castFromHand(player1, new Moonmist(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Accursed Witch");
        harness.assertNotOnBattlefield(player1, "Accursed Witch");
        harness.assertNotOnBattlefield(player1, "Infectious Curse");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A Witch controlled by another player returns under that player's control, attached to its owner")
    void stolenWitchReturnsUnderItsLastControllersControl() {
        Permanent witch = harness.addToBattlefieldAndReturn(player2, new AccursedWitch());
        setOwnerAndController(witch, player2, player1);
        harness.setHand(player2, List.of(new SearingSpear()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, witch.getId());
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice) {
            harness.handlePermanentChosen(player1, player2.getId());
        }
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Infectious Curse").getAttachedTo()).isEqualTo(player2.getId());
        harness.assertNotInGraveyard(player2, "Accursed Witch");
    }
}
