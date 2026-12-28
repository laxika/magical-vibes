package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChandraFireArtisan.class, Forest.class, ChandrasPyrohelix.class, GrizzlyBears.class})
class ChandraFireArtisanTest extends BaseCardTest {

    @Test
    @DisplayName("+1 exiles the top card and grants permission to play it this turn")
    void plusOneExilesTopCardWithPlayPermission() {
        Permanent chandra = addReadyChandra(player1, 3);
        Card top = new Forest();
        harness.setLibrary(player1, List.of(top, new Forest()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(top.getId()));
        assertThat(ExilePlayPermissions.holder(gd, top.getId())).isEqualTo(player1.getId());
        assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN)).contains(top.getId());
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("-7 exiles seven cards and deals seven damage to the chosen opponent")
    void ultimateExilesSevenAndTriggersDamage() {
        addReadyChandra(player1, 7);
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            library.add(new Forest());
        }
        harness.setLibrary(player1, library);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(13);
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(7);
    }

    @Test
    @DisplayName("A land exiled by +1 can be played from exile")
    void exiledLandCanBePlayed() {
        addReadyChandra(player1, 4);
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.castFromExile(player1, land.getId());

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell exiled by +1 still needs its mana cost paid")
    void exiledSpellStillRequiresItsManaCost() {
        addReadyChandra(player1, 4);
        Card spell = new ChandraFireArtisan();
        harness.setLibrary(player1, List.of(spell));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromExile(player1, spell.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mana");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("A card not played this turn stays exiled without play permission")
    void unplayedCardStaysExiledAfterPlayPermissionExpires() {
        addReadyChandra(player1, 4);
        Card card = new Forest();
        harness.setLibrary(player1, List.of(card, new Forest()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passUntil(TurnStep.UPKEEP);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    @DisplayName("+1 with an empty library exiles nothing and deals no damage")
    void plusOneWithEmptyLibraryDoesNotDealDamage() {
        Permanent chandra = addReadyChandra(player1, 4);
        harness.setLibrary(player1, List.of());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("-7 with fewer than seven cards grants permission for every exiled card")
    void ultimateWithShortLibraryGrantsPermissionForEveryRemainingCard() {
        addReadyChandra(player1, 8);
        List<Card> cards = List.of(new Forest(), new Forest());
        harness.setLibrary(player1, cards);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyElementsOf(cards);
        for (Card card : cards) {
            assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
            assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN)).contains(card.getId());
        }
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(13);
    }

    @Test
    @DisplayName("Lethal damage deals only as much as the loyalty counters actually removed")
    void lethalDamageTriggersForOnlyTheCountersActuallyRemoved() {
        Permanent chandra = addReadyChandra(player1, 1);
        harness.setHand(player2, List.of(new ChandrasPyrohelix()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player2, 0, Map.of(chandra.getId(), 2));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Chandra, Fire Artisan");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Her damage can target herself, removing more counters and triggering again")
    void removalTriggerCanTargetChandraHerselfAndTriggerAgain() {
        Permanent chandra = addReadyChandra(player1, 4);
        harness.setHand(player2, List.of(new ChandrasPyrohelix()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player2, 0, Map.of(chandra.getId(), 2));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chandra.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Chandra, Fire Artisan");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Combat damage from several creatures at once removes her counters together and triggers once")
    void simultaneousCombatDamageTriggersOnce() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraFireArtisan());
        chandra.setCounterCount(CounterType.LOYALTY, 5);
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.clearPriorityPassed();
            harness.beginAttackerDeclarationInput();
            gs.declareAttackers(gd, player1, List.of(0, 1), Map.of(0, chandra.getId(), 1, chandra.getId()));
        });
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of());
        harness.handlePermanentChosen(player2, player1.getId());

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Chandra, Fire Artisan"));
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(16);
    }

    private Permanent addReadyChandra(Player player, int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new ChandraFireArtisan());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }
}
