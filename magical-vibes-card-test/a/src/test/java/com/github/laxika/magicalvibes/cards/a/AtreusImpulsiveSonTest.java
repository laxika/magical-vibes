package com.github.laxika.magicalvibes.cards.a;

import java.util.stream.IntStream;
import java.util.UUID;
import com.github.laxika.magicalvibes.cards.t.ThrasiosTritonHero;
import com.github.laxika.magicalvibes.cards.k.KratosStoicFather;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.PirImaginativeRascal;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.DeckDefinition;
import com.github.laxika.magicalvibes.carddata.LegalitySnapshot;
import com.github.laxika.magicalvibes.carddata.DeckLegalityRegistry;
import com.github.laxika.magicalvibes.service.DeckValidationService;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@CardUsed({AtreusImpulsiveSon.class, GrizzlyBears.class, KratosStoicFather.class, ThrasiosTritonHero.class,
        PirImaginativeRascal.class, Plains.class, Island.class, Mountain.class})
class AtreusImpulsiveSonTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card for each experience counter, then discards a card and deals 2 damage to the opponent")
    void drawsForExperienceDiscardsAndDamagesEachOpponent() {
        Permanent atreus = addReadyAtreus();
        gd.playerExperienceCounters.put(player1.getId(), 2);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(atreus.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Without experience counters it draws nothing but still discards and deals damage")
    void discardsAndDamagesWhenControllerHasNoExperience() {
        addReadyAtreus();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Without experience counters or cards in hand it still deals damage")
    void damagesOpponentWithNoExperienceAndEmptyHand() {
        addReadyAtreus();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Counts only its controller's experience counters as it resolves, and a drawn card can be discarded")
    void countsControllersExperienceAtResolutionAndCanDiscardDrawnCard() {
        addReadyAtreus();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        gd.playerExperienceCounters.put(player1.getId(), 1);
        gd.playerExperienceCounters.put(player2.getId(), 5);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, null);
        gd.playerExperienceCounters.put(player1.getId(), 2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("The ability still draws, discards and deals damage after Atreus dies in response")
    void abilityStillDrawsDiscardsAndDealsDamageAfterAtreusDies() {
        Permanent atreus = addReadyAtreus();
        gd.playerExperienceCounters.put(player1.getId(), 2);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new AtreusImpulsiveSon(), new AtreusImpulsiveSon()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, null);
        atreus.setMarkedDamage(4);
        harness.runStateBasedActions();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(atreus);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Can't be activated while Atreus is summoning sick")
    void cannotActivateWhileSummoningSick() {
        Permanent atreus = addReadyAtreus();
        atreus.setSummoningSick(true);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(atreus.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't be activated while Atreus is already tapped")
    void cannotActivateWhileTapped() {
        Permanent atreus = addReadyAtreus();
        atreus.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't be activated with only two mana available")
    void cannotActivateWithTooLittleMana() {
        Permanent atreus = addReadyAtreus();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(atreus.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addReadyAtreus() {
        return addCreatureReady(player1, new AtreusImpulsiveSon());
    }

    @Test
    @DisplayName("Atreus and Kratos, sharing Partner—Father & son, are the two commanders of a red, white and blue deck")
    void pairsWithKratosAsCommanders() {
        DeckValidationService validator = validator();
        List<Card> commanders = List.of(new AtreusImpulsiveSon(), new KratosStoicFather());

        assertThat(validator.validate(new DeckDefinition(mainDeck(98), List.of(), commanders), DeckFormat.COMMANDER)
                .errors()).isEmpty();
        assertThat(validator.validate(new DeckDefinition(mainDeck(99), List.of(), commanders), DeckFormat.COMMANDER)
                .errors()).containsExactly("Commander requires 98 main-deck cards plus two commanders.");
    }

    @Test
    @DisplayName("Atreus can't be paired with a commander whose partner ability is another one")
    void doesNotPairWithAnotherPartnerAbility() {
        assertThat(validator().canBeCommandersTogether(new AtreusImpulsiveSon(), new ThrasiosTritonHero())).isFalse();
        assertThat(validator().canBeCommandersTogether(new AtreusImpulsiveSon(), new PirImaginativeRascal())).isFalse();
    }

    @Test
    @DisplayName("A game with Atreus and Kratos as commanders starts with both in the command zone")
    void bothCommandersStartInTheCommandZone() {
        Player creator = new Player(UUID.randomUUID(), "Partners");
        Player joiner = new Player(UUID.randomUUID(), "Opponent");
        GameData game = harness.getGameSetupService().createGame("Partners", creator, "10e-white-theme-deck", false, null, false, DeckFormat.CASUAL);
        game.format = DeckFormat.COMMANDER;
        Card atreus = new AtreusImpulsiveSon();
        Card kratos = new KratosStoicFather();
        game.acceptedDecks.put(creator.getId(), new DeckDefinition(mainDeck(98), List.of(), List.of(atreus, kratos)));
        harness.getGameSetupService().joinGame(game, joiner, "10e-white-theme-deck",
                new DeckDefinition(mainDeck(99), List.of(), List.of(new KratosStoicFather())));

        assertThat(game.playerCommandZones.get(creator.getId())).containsExactly(atreus, kratos);
        assertThat(game.playerCommanders.get(creator.getId())).containsExactly(atreus, kratos);
        assertThat(game.startingDeckSizes.get(creator.getId())).isEqualTo(100);
        assertThat(game.startingDeckCardIds.get(creator.getId())).hasSize(100).contains(atreus.getId(), kratos.getId());
        harness.getGameRegistry().remove(game.id);
    }

    private static DeckValidationService validator() {
        DeckLegalityRegistry legalities = mock(DeckLegalityRegistry.class);
        when(legalities.status(any(), any())).thenReturn("legal");
        when(legalities.snapshot(any())).thenReturn(LegalitySnapshot.empty());
        return new DeckValidationService(legalities);
    }

    /** {@code size} basic lands, a third of them only in Kratos's color identity. */
    private static List<Card> mainDeck(int size) {
        return IntStream.range(0, size)
                .mapToObj(i -> i % 3 == 0 ? new Plains() : i % 3 == 1 ? new Island() : new Mountain())
                .map(Card.class::cast).toList();
    }
}
