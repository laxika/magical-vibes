package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.p.PathToExile;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TimeReaper.class, PathToExile.class})
class TimeReaperTest extends BaseCardTest {

    @Test
    @DisplayName("Puts the damaged player's exiled card on the bottom of their library and gains 3 life")
    void putsDamagedPlayersExiledCardOnBottomAndGainsLife() {
        PathToExile exiledCard = new PathToExile();
        harness.setExile(player2, List.of(exiledCard));
        Permanent timeReaper = addCreatureReady(player1, new TimeReaper());
        timeReaper.setAttacking(true);

        resolveCombat();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, exiledCard.getId());
        resolveAllTriggers();

        assertThat(gd.findExiledCard(exiledCard.getId())).isNull();
        List<Card> library = gd.playerDecks.get(player2.getId());
        assertThat(library.getLast()).isSameAs(exiledCard);
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Offers only the exiled cards the damaged player owns as targets")
    void offersOnlyCardsTheDamagedPlayerOwns() {
        PathToExile theirCard = new PathToExile();
        PathToExile yourCard = new PathToExile();
        harness.setExile(player2, List.of(theirCard));
        harness.setExile(player1, List.of(yourCard));
        Permanent timeReaper = addCreatureReady(player1, new TimeReaper());
        timeReaper.setAttacking(true);

        resolveCombat();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(theirCard.getId())
                .doesNotContain(yourCard.getId());
    }

    @Test
    @DisplayName("Is removed without a target when only its controller's cards are in exile")
    void cannotTargetACardNotOwnedByTheDamagedPlayer() {
        PathToExile exiledCard = new PathToExile();
        harness.setExile(player1, List.of(exiledCard));
        Permanent timeReaper = addCreatureReady(player1, new TimeReaper());
        timeReaper.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.findExiledCard(exiledCard.getId())).isNotNull();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Can't target a face-down exiled card")
    void cannotTargetFaceDownExiledCard() {
        PathToExile exiledCard = new PathToExile();
        gd.addToExile(player2.getId(), exiledCard, null, true);
        Permanent timeReaper = addCreatureReady(player1, new TimeReaper());
        timeReaper.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.findExiledCard(exiledCard.getId())).isNotNull();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Gains no life when the target leaves exile before the ability resolves")
    void doesNotGainLifeWhenTargetLeavesExileBeforeResolution() {
        PathToExile exiledCard = new PathToExile();
        harness.setExile(player2, List.of(exiledCard));
        Permanent timeReaper = addCreatureReady(player1, new TimeReaper());
        timeReaper.setAttacking(true);

        resolveCombat();
        harness.handlePermanentChosen(player1, exiledCard.getId());
        assertThat(gd.stack).isNotEmpty();
        gd.removeFromExile(exiledCard.getId());
        gd.playerHands.get(player2.getId()).add(exiledCard);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).contains(exiledCard);
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(exiledCard);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Still resolves after Time Reaper leaves the battlefield")
    void triggerStillResolvesAfterTimeReaperLeavesBattlefield() {
        PathToExile exiledCard = new PathToExile();
        PathToExile libraryCard = new PathToExile();
        harness.setLibrary(player2, List.of(libraryCard));
        harness.setExile(player2, List.of(exiledCard));
        Permanent timeReaper = addCreatureReady(player1, new TimeReaper());
        timeReaper.setAttacking(true);

        resolveCombat();
        harness.handlePermanentChosen(player1, exiledCard.getId());
        assertThat(gd.stack).isNotEmpty();
        gd.playerBattlefields.get(player1.getId()).remove(timeReaper);
        gd.playerGraveyards.get(player1.getId()).add(timeReaper.getCard());
        resolveAllTriggers();

        assertThat(gd.findExiledCard(exiledCard.getId())).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(libraryCard, exiledCard);
        harness.assertLife(player1, 23);
        harness.assertLife(player2, 16);
    }
}
