package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ScalesoulGnome.class, Forest.class, GrizzlyBears.class, ThayanEvokers.class})
class ScalesoulGnomeTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage to a player discovers X, where X is that damage")
    void discoversUsingCombatDamage() {
        Forest land = new Forest();
        GrizzlyBears discovered = new GrizzlyBears();
        harness.setLibrary(player1, List.of(land, discovered));
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new ScalesoulGnome());

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(discovered);

        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(discovered);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Casting a spell from exile conjures a duplicate of it into your hand")
    void conjuresDuplicateWhenSpellIsCastFromExile() {
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new ScalesoulGnome());
        GrizzlyBears spell = new GrizzlyBears();
        gd.addToExile(player1.getId(), spell);
        gd.grantExilePlayPermission(spell.getId(), player1.getId(), Duration.PERMANENT);
        prepareMainPhase(player1);

        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.GREEN, 2);
        harness.castFromExile(player1, spell.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(duplicate.getId()).isNotEqualTo(spell.getId());
        assertThat(duplicate.isConjured()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == spell);
    }

    @Test
    @DisplayName("Playing a land from exile conjures a duplicate of it into your hand")
    void conjuresDuplicateWhenLandIsPlayedFromExile() {
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new ScalesoulGnome());
        Forest land = new Forest();
        gd.addToExile(player1.getId(), land);
        gd.grantExilePlayPermission(land.getId(), player1.getId(), Duration.PERMANENT);
        prepareMainPhase(player1);

        harness.castFromExile(player1, land.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(duplicate.getId()).isNotEqualTo(land.getId());
        assertThat(duplicate.isConjured()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == land);
    }

    @Test
    @DisplayName("Casting the discovered card from exile conjures a duplicate of it")
    void castingDiscoveredCardConjuresDuplicate() {
        GrizzlyBears discovered = new GrizzlyBears();
        harness.setLibrary(player1, List.of(discovered));
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new ScalesoulGnome());

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(duplicate.getName()).isEqualTo(discovered.getName());
        assertThat(duplicate.getId()).isNotEqualTo(discovered.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == discovered);
    }

    @Test
    @DisplayName("Discover skips cards above the damage dealt and leaves unrevealed cards alone")
    void discoverSkipsCardsAboveDamageAmountAndLeavesUnrevealedCardsOnTop() {
        ScalesoulGnome tooExpensive = new ScalesoulGnome();
        GrizzlyBears discovered = new GrizzlyBears();
        Forest unrevealed = new Forest();
        harness.setLibrary(player1, List.of(tooExpensive, discovered, unrevealed));
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new ScalesoulGnome());

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(discovered);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(discovered);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unrevealed, tooExpensive);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Playing cards from your hand conjures nothing")
    void playingCardsFromHandDoesNotConjureDuplicates() {
        GrizzlyBears spell = new GrizzlyBears();
        Forest land = new Forest();
        harness.setHand(player1, List.of(land, spell));
        addCreatureReady(player1, new ScalesoulGnome());
        prepareMainPhase(player1);

        harness.playLand(player1, 0);
        resolveAllTriggers();
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == spell)
                .anyMatch(permanent -> permanent.getCard() == land);
    }

    @Test
    @DisplayName("An opponent's plays from exile conjure nothing")
    void opponentsExilePlaysDoNotConjureDuplicates() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        addCreatureReady(player1, new ScalesoulGnome());
        Forest land = new Forest();
        GrizzlyBears spell = new GrizzlyBears();
        harness.setExile(player2, List.of(land, spell));
        gd.grantExilePlayPermission(land.getId(), player2.getId(), Duration.PERMANENT);
        gd.grantExilePlayPermission(spell.getId(), player2.getId(), Duration.PERMANENT);
        prepareMainPhase(player2);

        harness.castFromExile(player2, land.getId());
        resolveAllTriggers();
        harness.addMana(player2, com.github.laxika.magicalvibes.model.ManaColor.GREEN, 2);
        harness.castFromExile(player2, spell.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard() == spell)
                .anyMatch(permanent -> permanent.getCard() == land);
    }

    private void prepareMainPhase(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Conjuring the duplicate triggers conjure abilities")
    void conjuringTheDuplicateTriggersConjureAbilities() {
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new ScalesoulGnome());
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        GrizzlyBears spell = new GrizzlyBears();
        gd.addToExile(player1.getId(), spell);
        gd.grantExilePlayPermission(spell.getId(), player1.getId(), Duration.PERMANENT);
        prepareMainPhase(player1);

        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.GREEN, 2);
        harness.castFromExile(player1, spell.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
