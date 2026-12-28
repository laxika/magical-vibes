package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.d.DrannithMagistrate;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PyreOfTheWorldTree;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.v.VolcanicSpite;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battle.BattleDefeatSupport;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Forest.class, InvasionOfKaldheim.class, Island.class, Mountain.class,
        PyreOfTheWorldTree.class, VolcanicSpite.class, DrannithMagistrate.class, ThaliaGuardianOfThraben.class})
class InvasionOfKaldheimTest extends BaseCardTest {

    @Test
    @DisplayName("Entering exiles the hand, draws that many and lets those cards be played")
    void etbExilesHandDrawsTheSameNumberAndAllowsPlayingThoseCards() {
        Card exiledLand = new Forest();
        Card exiledSpell = new VolcanicSpite();
        Card drawnLand = new Island();
        Card drawnSpell = new Mountain();
        harness.setLibrary(player1, List.of(drawnLand, drawnSpell));
        harness.setHand(player1, List.of(new InvasionOfKaldheim(), exiledLand, exiledSpell));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnLand, drawnSpell);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(exiledLand.getId(), exiledSpell.getId());
        assertThat(ExilePlayPermissions.holders(gd))
                .containsEntry(exiledLand.getId(), player1.getId())
                .containsEntry(exiledSpell.getId(), player1.getId());

        harness.castFromExile(player1, exiledLand.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == exiledLand);
    }

    @Test
    @DisplayName("Defeating the Siege casts Pyre of the World Tree transformed")
    void defeatCastsPyreOfTheWorldTreeTransformed() {
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfKaldheim());
        battle.setCounterCount(CounterType.DEFENSE, 0);

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent pyre = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof PyreOfTheWorldTree)
                .findFirst()
                .orElseThrow();
        assertThat(pyre.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Discarding a land to Pyre deals 2 damage and exiles the top card to play")
    void discardingLandWithPyreDealsDamageAndExilesTopCardForPlay() {
        Permanent pyre = harness.addToBattlefieldAndReturn(player1, new InvasionOfKaldheim());
        pyre.setCard(new PyreOfTheWorldTree());
        pyre.setTransformed(true);
        Card discardedLand = new Forest();
        Card topCard = new VolcanicSpite();
        gd.playerDecks.get(player1.getId()).addFirst(topCard);
        harness.setHand(player1, List.of(discardedLand));
        int lifeBefore = gd.getLife(player2.getId());

        harness.activateAbility(player1, 0, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());
    }

    @Test
    @DisplayName("A defeated Siege may be left in exile instead of casting its back face")
    void defeatedSiegeMayBeLeftInExileInsteadOfCastingItsBackFace() {
        InvasionOfKaldheim card = new InvasionOfKaldheim();
        Permanent battle = harness.addToBattlefieldAndReturn(player1, card);
        battle.setCounterCount(CounterType.DEFENSE, 0);

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities).isNotEmpty();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Entering with an empty hand draws and exiles nothing")
    void enteringWithAnEmptyHandDoesNotDrawOrExileAnything() {
        Card topCard = new Mountain();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new InvasionOfKaldheim()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Pyre's activation cost can't be paid with a nonland card")
    void pyreCannotPayItsActivationCostWithANonlandCard() {
        harness.addToBattlefield(player1, new PyreOfTheWorldTree());
        Card nonland = new VolcanicSpite();
        harness.setHand(player1, List.of(nonland));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(nonland);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Pyre still deals damage when its discard trigger finds an empty library")
    void pyreStillDealsDamageWhenItsDiscardTriggerFindsAnEmptyLibrary() {
        harness.addToBattlefield(player1, new PyreOfTheWorldTree());
        Card land = new Forest();
        harness.setHand(player1, List.of(land));
        harness.setLibrary(player1, List.of());
        int lifeBefore = gd.getLife(player2.getId());

        harness.activateAbility(player1, 0, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(land);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The exiled hand stays playable through its controller's next turn only")
    void handExilePermissionLastsThroughTheControllersNextTurnOnly() {
        Card exiledLand = new Forest();
        harness.setHand(player1, List.of(new InvasionOfKaldheim(), exiledLand));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(exiledLand.getId(), player1.getId());
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(exiledLand.getId(), player1.getId());
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(exiledLand.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(exiledLand);
    }

    @Test
    @DisplayName("Pyre's exile permission ends with the current turn")
    void pyresExilePermissionExpiresAtTheEndOfTheCurrentTurn() {
        harness.addToBattlefield(player1, new PyreOfTheWorldTree());
        Card land = new Forest();
        Card topCard = new Mountain();
        gd.playerDecks.get(player1.getId()).addFirst(topCard);
        harness.setHand(player1, List.of(land));

        harness.activateAbility(player1, 0, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(topCard.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
    }

    @Test
    @DisplayName("The transformed Siege permanent was cast from exile")
    void transformedSiegeWasCastFromExile() {
        defeatAndAcceptCast(new InvasionOfKaldheim());
        harness.passBothPriorities();

        Permanent pyre = findPyre();
        assertThat(pyre.getCastFromZone()).isEqualTo(Zone.EXILE);
    }

    @Test
    @DisplayName("An opponent's Drannith Magistrate stops the transformed cast and the Siege stays exiled")
    void drannithMagistrateStopsTransformedCast() {
        harness.addToBattlefield(player2, new DrannithMagistrate());
        InvasionOfKaldheim card = new InvasionOfKaldheim();

        defeatAndAcceptCast(card);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Thalia's tax is paid for the noncreature back face cast without paying its mana cost")
    void thaliaTaxIsPaidForNoncreatureBackFace() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addMana(player1, ManaColor.RED, 1);

        defeatAndAcceptCast(new InvasionOfKaldheim());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        assertThat(findPyre().isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Without mana for Thalia's tax the back face can't be cast and the Siege stays exiled")
    void unpaidThaliaTaxLeavesSiegeExiled() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        InvasionOfKaldheim card = new InvasionOfKaldheim();

        defeatAndAcceptCast(card);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    private void defeatAndAcceptCast(InvasionOfKaldheim card) {
        Permanent battle = harness.addToBattlefieldAndReturn(player1, card);
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
    }

    private Permanent findPyre() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof PyreOfTheWorldTree)
                .findFirst()
                .orElseThrow();
    }
}
