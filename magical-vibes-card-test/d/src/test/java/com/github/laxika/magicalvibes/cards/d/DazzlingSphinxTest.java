package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.b.Brainstorm;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DazzlingSphinx.class, Forest.class, Divination.class, Brainstorm.class})
class DazzlingSphinxTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage reveals until an instant or sorcery and offers it for free")
    void combatDamageOffersFirstInstantOrSorcery() {
        Card forest = new Forest();
        Card divination = new Divination();
        harness.setLibrary(player2, List.of(forest, divination));

        Permanent sphinx = addCreatureReady(player1, new DazzlingSphinx());
        sphinx.setAttacking(true);
        resolveCombat();

        PendingInteraction.MayAbilityChoice offer =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(offer).isNotNull();
        assertThat(offer.playerId()).isEqualTo(player1.getId());
        assertThat(offer.description().renderPublic()).contains(divination.getName());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(divination.getId())
                && entry.getEntryType() == StackEntryType.SORCERY_SPELL
                && entry.getControllerId().equals(player1.getId()));
    }

    @Test
    @DisplayName("The exiled cards stay in exile while the free cast is offered")
    void cardsAreInExileWhileTheFreeCastDecisionIsPending() {
        Card skipped = new DazzlingSphinx();
        Card instant = new Brainstorm();
        Card untouched = new DazzlingSphinx();
        harness.setLibrary(player2, List.of(skipped, instant, untouched));

        Permanent sphinx = addCreatureReady(player1, new DazzlingSphinx());
        sphinx.setAttacking(true);
        resolveCombat();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(untouched);
        assertThat(gd.exiledCards.stream().map(entry -> entry.card().getId()))
                .contains(skipped.getId(), instant.getId());
    }

    @Test
    @DisplayName("The instant is cast from exile and the skipped cards go to the bottom of the damaged player's library")
    void instantIsCastFromExileAndSkippedCardsReturnToTheDamagedPlayersLibrary() {
        Card skipped = new DazzlingSphinx();
        Card instant = new Brainstorm();
        Card untouched = new DazzlingSphinx();
        harness.setLibrary(player2, List.of(skipped, instant, untouched));

        Permanent sphinx = addCreatureReady(player1, new DazzlingSphinx());
        sphinx.setAttacking(true);
        resolveCombat();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(untouched, skipped);
        assertThat(gd.stack).anySatisfy(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(instant.getId());
            assertThat(entry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
            assertThat(entry.getControllerId()).isEqualTo(player1.getId());
            assertThat(entry.getSourceZone()).isEqualTo(Zone.EXILE);
        });
        assertThat(gd.exiledCards.stream().map(entry -> entry.card().getId()))
                .doesNotContain(skipped.getId(), instant.getId());
    }

    @Test
    @DisplayName("Declining puts every exiled card below the untouched library")
    void decliningReturnsAllExiledCardsBelowTheUntouchedLibrary() {
        Card skipped = new DazzlingSphinx();
        Card instant = new Brainstorm();
        Card untouched = new DazzlingSphinx();
        harness.setLibrary(player2, List.of(skipped, instant, untouched));

        Permanent sphinx = addCreatureReady(player1, new DazzlingSphinx());
        sphinx.setAttacking(true);
        resolveCombat();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player2.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player2.getId()).getFirst()).isSameAs(untouched);
        assertThat(gd.playerDecks.get(player2.getId()).subList(1, 3))
                .containsExactlyInAnyOrder(skipped, instant);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(instant.getId()));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A library without an instant or sorcery is returned without a cast offer")
    void libraryWithoutAnInstantOrSorceryIsReturnedWithoutACastOffer() {
        Card first = new DazzlingSphinx();
        Card second = new DazzlingSphinx();
        harness.setLibrary(player2, List.of(first, second));

        Permanent sphinx = addCreatureReady(player1, new DazzlingSphinx());
        sphinx.setAttacking(true);
        resolveCombat();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.exiledCards.stream().map(entry -> entry.card().getId()))
                .doesNotContain(first.getId(), second.getId());
    }

    @Test
    @DisplayName("An empty library offers no cast and causes no loss")
    void emptyLibraryDoesNotOfferACastOrCauseALoss() {
        harness.setLibrary(player2, List.of());

        Permanent sphinx = addCreatureReady(player1, new DazzlingSphinx());
        sphinx.setAttacking(true);
        resolveCombat();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }
}
