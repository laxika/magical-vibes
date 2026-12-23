package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.MatterReshaper;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({AzulaCunningUsurper.class, GiantSpider.class, GrizzlyBears.class, Island.class, DryadArbor.class})
class AzulaCunningUsurperTest extends BaseCardTest {

    @Test
    @DisplayName("ETB exiles a nontoken creature and a nonland graveyard card, tracking both with Azula")
    void etbExilesAndTracksCards() {
        Card creature = new GiantSpider();
        Card graveyardLand = new Island();
        Card graveyardCard = new GrizzlyBears();
        Permanent targetCreature = harness.addToBattlefieldAndReturn(player2, creature);
        harness.setGraveyard(player2, List.of(graveyardLand, graveyardCard));

        Permanent azula = castAzula(player2.getId());

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(targetCreature.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getId)
                .containsExactly(graveyardLand.getId());
        assertThat(gd.getCardsExiledByPermanent(azula.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(creature.getId(), graveyardCard.getId());
    }

    @Test
    @DisplayName("Firebending adds red mana through combat and empties it afterward")
    void firebendingAddsManaUntilEndOfCombat() {
        Permanent azula = addCreatureReady(player1, new AzulaCunningUsurper());

        declareAttackers(List.of(0));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);

        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .contains(azula);
    }

    @Test
    @DisplayName("The controller may cast an exiled card with any mana during their turn as though it had flash")
    void castsTrackedCardWithAnyManaAndFlash() {
        Card graveyardCard = new GrizzlyBears();
        harness.addToBattlefield(player2, new GiantSpider());
        harness.setGraveyard(player2, List.of(graveyardCard));
        Permanent azula = castAzula(player2.getId());
        Card exiledCard = gd.getCardsExiledByPermanent(azula.getId()).stream()
                .filter(card -> card.getId().equals(graveyardCard.getId()))
                .findFirst()
                .orElseThrow();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castFromExile(player1, exiledCard.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(exiledCard.getId()));
    }

    @Test
    @DisplayName("Tracked cards cannot be cast during an opponent's turn")
    void cannotCastTrackedCardDuringOpponentsTurn() {
        Card graveyardCard = new GrizzlyBears();
        harness.addToBattlefield(player2, new GiantSpider());
        harness.setGraveyard(player2, List.of(graveyardCard));
        Permanent azula = castAzula(player2.getId());
        Card exiledCard = gd.getCardsExiledByPermanent(azula.getId()).stream()
                .filter(card -> card.getId().equals(graveyardCard.getId()))
                .findFirst()
                .orElseThrow();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFromExile(player1, exiledCard.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Opponent chooses both cards and resolution continues in order")
    void opponentChoosesBothCardsAndResolutionContinuesInOrder() {
        Permanent spider = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
        Card bears = new GrizzlyBears();
        Permanent bearPermanent = harness.addToBattlefieldAndReturn(player2, bears);
        Card graveyardSpider = new GiantSpider();
        Card graveyardBears = new GrizzlyBears();
        Card land = new Island();
        harness.setGraveyard(player2, List.of(land, graveyardSpider, graveyardBears));

        Permanent azula = castAzula(player2.getId());
        harness.handlePermanentChosen(player2, bearPermanent.getId());
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactlyInAnyOrder(graveyardSpider, graveyardBears);
        harness.handleMultipleCardsChosen(player2, List.of(graveyardBears.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(spider);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(land, graveyardSpider);
        assertThat(gd.getCardsExiledByPermanent(azula.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(bears.getId(), graveyardBears.getId());
    }

    @Test
    @DisplayName("Exiles graveyard card even without creature")
    void exilesGraveyardCardEvenWithoutCreature() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));

        Permanent azula = castAzula(player2.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(azula.getId()))
                .extracting(Card::getId).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Exiles creature when graveyard contains only lands")
    void exilesCreatureWhenGraveyardContainsOnlyLands() {
        Card spider = new GiantSpider();
        Card land = new Island();
        harness.addToBattlefield(player2, spider);
        harness.setGraveyard(player2, List.of(land));

        Permanent azula = castAzula(player2.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(land);
        assertThat(gd.getCardsExiledByPermanent(azula.getId()))
                .extracting(Card::getId).containsExactly(spider.getId());
    }

    @Test
    @DisplayName("May cast both tracked cards during same turn")
    void mayCastBothTrackedCardsDuringSameTurn() {
        Card spider = new GiantSpider();
        Card bears = new GrizzlyBears();
        harness.addToBattlefield(player2, spider);
        harness.setGraveyard(player2, List.of(bears));
        castAzula(player2.getId());
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castFromExile(player1, spider.getId());
        harness.passBothPriorities();
        harness.castFromExile(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(spider.getId(), bears.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A creature token isn't exiled, and the graveyard card still is")
    void creatureTokenIsNotExiled() {
        Card token = new GiantSpider();
        token.setToken(true);
        Permanent tokenPermanent = harness.addToBattlefieldAndReturn(player2, token);
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));

        Permanent azula = castAzula(player2.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(tokenPermanent);
        assertThat(gd.getCardsExiledByPermanent(azula.getId()))
                .extracting(Card::getId).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("The enters ability can't target Azula's controller")
    void cannotTargetController() {
        assertThatThrownBy(() -> castAzula(player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    @Test
    @CardUsed(MatterReshaper.class)
    @DisplayName("Colored mana pays the {C} in an exiled spell's cost, as mana of any type can be spent (CR 118.14)")
    void coloredManaPaysColorlessSymbol() {
        Card exiled = new MatterReshaper();
        harness.setGraveyard(player2, List.of(exiled));
        castAzula(player2.getId());
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Matter Reshaper");
    }

    @Test
    @CardUsed(Murder.class)
    @DisplayName("The exiled cards can't be cast after Azula leaves the battlefield")
    void cannotCastExiledCardAfterAzulaLeaves() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));
        Permanent azula = castAzula(player2.getId());
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, azula.getId());
        harness.assertInGraveyard(player1, "Azula, Cunning Usurper");
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromExile(player1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
    }

    private Permanent castAzula(java.util.UUID targetPlayerId) {
        Card azulaCard = new AzulaCunningUsurper();
        harness.setHand(player1, List.of(azulaCard));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0, targetPlayerId);
        harness.passBothPriorities();
        harness.passBothPriorities();

        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(azulaCard.getId()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("An exiled land creature can't be played, as the exiled cards may only be cast (CR 305.1)")
    void cannotPlayAnExiledLandCreature() {
        Card arbor = new DryadArbor();
        harness.addToBattlefield(player2, arbor);
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        Permanent azula = castAzula(player2.getId());
        assertThat(gd.getCardsExiledByPermanent(azula.getId())).contains(arbor);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromExile(player1, arbor.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(arbor.getId())).isNotNull();
    }
}
