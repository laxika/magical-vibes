package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.t.Thragtusk;
import com.github.laxika.magicalvibes.cards.k.KitesailLarcenist;
import com.github.laxika.magicalvibes.cards.a.ActOfTreason;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.o.OblivionRing;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GuffRewritesHistory.class, ActOfTreason.class, Forest.class, GrizzlyBears.class, OblivionRing.class,
        KitesailLarcenist.class, Thragtusk.class, Galvanoth.class})
class GuffRewritesHistoryTest extends BaseCardTest {

    @Test
    @DisplayName("A creature that lost its abilities to a permanent shuffled in with it leaves without them (CR 603.10a)")
    void shuffledTogetherWithWhatRemovedItsAbilities() {
        Permanent thragtusk = harness.addToBattlefieldAndReturn(player2, new Thragtusk());
        harness.setHand(player1, List.of(new KitesailLarcenist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0, List.of(thragtusk.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));

        castGuff(List.of(harness.getPermanentId(player1, "Kitesail Larcenist"), thragtusk.getId()));
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Shuffles one eligible permanent per player and offers each controller their own exiled card")
    void shufflesTargetsAndOffersEachControllerTheirOwnCard() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent ownEnchantment = harness.addToBattlefieldAndReturn(player1, new OblivionRing());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));
        castGuff(List.of(ownCreature.getId(), opponentCreature.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownCreature);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownLand, ownEnchantment);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opponentCreature);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1)
                .allMatch(card -> card.hasType(CardType.LAND));
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1)
                .allMatch(card -> card.hasType(CardType.LAND));
        assertThat(gd.findExiledCard(ownCreature.getCard().getId())).isNotNull();
        assertThat(gd.findExiledCard(opponentCreature.getCard().getId())).isNotNull();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);
    }

    @Test
    @DisplayName("A player may cast the nonland card exiled for them without paying its mana cost")
    void mayCastExiledCardForFree() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));
        castGuff(List.of(ownCreature.getId(), opponentCreature.getId()));

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(ownCreature.getCard().getId()));
        assertThat(gd.findExiledCard(ownCreature.getCard().getId())).isNull();
        assertThat(gd.findExiledCard(opponentCreature.getCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Both players may cast their own card, the later cast's spell on top of the stack")
    void bothPlayersMayCastTheirOwnCard() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));
        castGuff(List.of(ownCreature.getId(), opponentCreature.getId()));

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(ownCreature.getCard().getId());
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(opponentCreature.getCard().getId());
        assertThat(gd.stack.getLast().getControllerId()).isEqualTo(player2.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getName().equals("Guff Rewrites History"));

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(ownCreature.getCard().getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(opponentCreature.getCard().getId()));
    }

    @Test
    @DisplayName("On an opponent's turn the active player is offered their cast first")
    void activePlayerIsOfferedFirst() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        castGuff(List.of(ownCreature.getId(), opponentCreature.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player2.getId());
        assertThat(gd.stack.getLast().getControllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The player who controlled a shuffled permanent exiles from their library, not its owner")
    void controllerNotOwnerExiles() {
        Permanent stolenCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ActOfTreason()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0, stolenCreature.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(stolenCreature);
        GrizzlyBears ownNonland = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Forest(), ownNonland));
        Forest opponentLand = new Forest();
        harness.setLibrary(player2, List.of(opponentLand));

        castGuff(List.of(stolenCreature.getId()));

        assertThat(gd.playerDecks.get(player2.getId()))
                .anyMatch(card -> card.getId().equals(stolenCreature.getCard().getId()))
                .contains(opponentLand)
                .hasSize(2);
        assertThat(gd.findExiledCard(ownNonland.getId())).isNotNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("The caster must target their own eligible permanent as well as the opponent's")
    void cannotOmitCastersEligiblePermanent() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareGuff();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An opponent with an eligible permanent cannot be omitted")
    void cannotOmitOpponentsEligiblePermanent() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        prepareGuff();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(ownCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A player with only lands and enchantments is skipped")
    void skipsPlayerWithoutEligiblePermanent() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent opponentEnchantment = harness.addToBattlefieldAndReturn(player2, new OblivionRing());
        harness.setLibrary(player1, List.of());
        GrizzlyBears untouchedCard = new GrizzlyBears();
        harness.setLibrary(player2, List.of(untouchedCard));

        castGuff(List.of(ownCreature.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentLand, opponentEnchantment);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(untouchedCard);
        assertThat(gd.findExiledCard(ownCreature.getCard().getId())).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("A shuffled token still lets its controller exile a nonland and returns exiled lands")
    void tokenTargetStillOffersFreeCastAndReturnsLands() {
        GrizzlyBears token = new GrizzlyBears();
        token.setToken(true);
        Permanent ownToken = harness.addToBattlefieldAndReturn(player1, token);
        Forest firstLand = new Forest();
        Forest secondLand = new Forest();
        GrizzlyBears nonland = new GrizzlyBears();
        harness.setLibrary(player1, List.of(firstLand, secondLand, nonland));

        castGuff(List.of(ownToken.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownToken);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(firstLand, secondLand);
        assertThat(gd.findExiledCard(firstLand.getId())).isNull();
        assertThat(gd.findExiledCard(secondLand.getId())).isNull();
        assertThat(gd.findExiledCard(nonland.getId())).isNotNull();
        assertThat(gd.findExiledCard(token.getId())).isNull();
        harness.handleMayAbilityChosen(player1, false);
    }

    @Test
    @DisplayName("If an affected library contains only lands, they all return and no cast is offered")
    void allLandLibraryReturnsWithoutCastOffer() {
        GrizzlyBears token = new GrizzlyBears();
        token.setToken(true);
        Permanent ownToken = harness.addToBattlefieldAndReturn(player1, token);
        Forest firstLand = new Forest();
        Forest secondLand = new Forest();
        harness.setLibrary(player1, List.of(firstLand, secondLand));

        castGuff(List.of(ownToken.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(firstLand, secondLand);
        assertThat(gd.findExiledCard(firstLand.getId())).isNull();
        assertThat(gd.findExiledCard(secondLand.getId())).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("A free cast refuses targets that leave out a player with an eligible permanent and asks again (CR 601.2c)")
    void freeCastRefusesTargetsLeavingAPlayerOut() {
        Permanent galvanoth = harness.addToBattlefieldAndReturn(player1, new Galvanoth());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent opponentOther = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        GuffRewritesHistory guff = new GuffRewritesHistory();
        harness.setLibrary(player1, List.of(guff, new Forest()));
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        for (List<java.util.UUID> refused : List.of(List.<java.util.UUID>of(), List.of(galvanoth.getId()),
                List.of(opponentCreature.getId()), List.of(opponentCreature.getId(), opponentOther.getId()))) {
            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, refused))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        }

        harness.handleMultiplePermanentsChosen(player1, List.of(galvanoth.getId(), opponentCreature.getId()));

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(guff);
            assertThat(entry.getTargetIds()).containsExactly(galvanoth.getId(), opponentCreature.getId());
        });
    }

    private void castGuff(List<java.util.UUID> targetIds) {
        prepareGuff();
        harness.castAndResolveInstant(player1, 0, targetIds);
    }

    private void prepareGuff() {
        harness.setHand(player1, List.of(new GuffRewritesHistory()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
