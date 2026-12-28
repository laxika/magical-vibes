package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.e.Evacuation;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WarpedDevotion;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class CommanderGameTest extends BaseCardTest {
    private Card commander() {
        Card card = new Card(); card.setName("Test Commander"); card.setType(CardType.CREATURE);
        card.setSupertypes(Set.of(CardSupertype.LEGENDARY)); card.setManaCost("{1}"); card.setPower(2); card.setToughness(2);
        card.setOwnerId(player1.getId()); card.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), card);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(card)));
        gd.currentStep = TurnStep.PRECOMBAT_MAIN; gd.activePlayerId = player1.getId(); gd.priorityPassedBy.clear();
        return card;
    }
    private void cast(Card card) {
        gs.castCommander(gd, player1, card.getId(), () -> gs.playCard(gd, player1, CastRequest.forCard(0).build()));
    }
    @Test void castsFromCommandWithoutChangingHandAndIncreasesTax() {
        Card card = commander();
        var hand = List.copyOf(gd.playerHands.get(player1.getId()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        cast(card);
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(hand);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(card.getId()) && entry.getSourceZone() == Zone.COMMAND);
        assertThat(gd.commanderTaxByCardId.get(card.getId())).isEqualTo(2);
        assertThat(gd.commandCastCardId).isNull();
    }
    @Test void failedCastDoesNotSpendTaxOrRemoveCommander() {
        Card card = commander();
        gd.commanderTaxByCardId.put(card.getId(), 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> cast(card)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(card);
        assertThat(gd.commanderTaxByCardId.get(card.getId())).isEqualTo(2);
        assertThat(gd.commandCastCardId).isNull();
    }
    @Test void graveyardReturnMayBeDeclinedAndIsNotOfferedAgain() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        gd.playerGraveyards.get(player1.getId()).add(card);
        harness.runStateBasedActions();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.CommanderReturnChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.runStateBasedActions();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
    @Test void graveyardReturnPreservesTax() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        gd.commanderTaxByCardId.put(card.getId(), 4);
        gd.playerGraveyards.get(player1.getId()).add(card);
        harness.runStateBasedActions(); harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(card);
        assertThat(gd.playerCommandZones.get(player1.getId())).contains(card);
        assertThat(gd.commanderTaxByCardId.get(card.getId())).isEqualTo(4);
    }
    @Test void commanderDamageLossIgnoresLifeAndSimulationMapsAreIndependent() {
        Card card = commander();
        gd.playerLifeTotals.put(player2.getId(), 100);
        gd.commanderDamageReceived.put(player2.getId(), new HashMap<>(Map.of(card.getId(), 20)));
        GameData copy = gd.simulationCopy();
        copy.commanderDamageReceived.get(player2.getId()).put(card.getId(), 21);
        assertThat(gd.commanderDamageReceived.get(player2.getId()).get(card.getId())).isEqualTo(20);
        harness.runStateBasedActions(); assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        gd.commanderDamageReceived.get(player2.getId()).put(card.getId(), 21);
        harness.runStateBasedActions(); assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test void handReplacementLetsOwnerKeepCommanderInHand() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        gd.addCardToHand(player1.getId(), card);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(card);
        harness.runStateBasedActions();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Put it into its owner's hand");
        assertThat(gd.playerHands.get(player1.getId())).contains(card);
        assertThat(gd.heldMoves).isEmpty();
    }
    @Test void libraryReplacementLetsOwnerReturnCommanderToCommandZone() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        gd.playerDecks.get(player1.getId()).addFirst(card);
        harness.runStateBasedActions(); harness.handleListChoice(player1, "Put it into the command zone");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(card);
        assertThat(gd.playerCommandZones.get(player1.getId())).contains(card);
    }
    @Test void bouncingCommanderDoesNotCountAsReturnedToHandWhenReplaced() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, card);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, permanent));
        harness.runStateBasedActions(); harness.handleListChoice(player1, "Put it into the command zone");
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(card);
        assertThat(gd.playerCommandZones.get(player1.getId())).contains(card);
        assertThat(DepartureHistory.departures(gd.turnHistory())
                .anyMatch(departure -> departure.to() == Zone.HAND)).isFalse();
    }
    @Test void combatDamageTracksCommanderIdentity() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, card);
        permanent.setAttacking(true); permanent.setSummoningSick(false);
        gd.playerLifeTotals.put(player2.getId(), 40);
        harness.resolveCombatDamage();
        assertThat(gd.commanderDamageReceived.get(player2.getId()).get(card.getId())).isEqualTo(2);
    }

    @Test void commanderSetupUsesFortyLifeAndNinetyNineCardLibrary() {
        var setup = harness.getGameSetupService();
        Player creator = new Player(UUID.randomUUID(), "Commander creator");
        Player joiner = new Player(UUID.randomUUID(), "Commander joiner");
        GameData game = setup.createGame("Commander setup", creator, "10e-white-theme-deck", false, null, false, DeckFormat.CASUAL);
        game.format = DeckFormat.COMMANDER;
        Card first = new Card(); first.setName("First commander"); first.setType(CardType.CREATURE);
        Card second = new Card(); second.setName("Second commander"); second.setType(CardType.CREATURE);
        List<Card> firstDeck = new ArrayList<>(), secondDeck = new ArrayList<>();
        for (int i = 0; i < 99; i++) { firstDeck.add(new Card()); secondDeck.add(new Card()); }
        game.acceptedDecks.put(creator.getId(), new DeckDefinition(firstDeck, List.of(), List.of(first)));
        setup.joinGame(game, joiner, "10e-white-theme-deck", new DeckDefinition(secondDeck, List.of(), List.of(second)));
        for (Player player : List.of(creator, joiner)) {
            assertThat(game.getLife(player.getId())).isEqualTo(40);
            assertThat(game.playerHands.get(player.getId())).hasSize(7);
            assertThat(game.playerDecks.get(player.getId())).hasSize(92);
            assertThat(game.playerCommandZones.get(player.getId())).hasSize(1);
            assertThat(game.startingDeckSizes.get(player.getId())).isEqualTo(100);
        }
        harness.getGameRegistry().remove(game.id);
    }

    @Test void recastPaysTwoAdditionalMana() {
        Card card = commander(); harness.addMana(player1, ManaColor.COLORLESS, 1); cast(card);
        gd.stack.clear(); gd.playerCommandZones.get(player1.getId()).add(card); gd.priorityPassedBy.clear();
        harness.addMana(player1, ManaColor.COLORLESS, 3); cast(card);
        assertThat(gd.commanderTaxByCardId.get(card.getId())).isEqualTo(4);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
    @Test void preventedCombatDamageDoesNotCount() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, card);
        permanent.setAttacking(true); permanent.setSummoningSick(false);
        Prevention.add(gd, PreventDamageEffect.to(Subjects.eachPlayer()).combatOnly());
        harness.resolveCombatDamage();
        assertThat(gd.commanderDamageReceived.getOrDefault(player2.getId(), Map.of()).getOrDefault(card.getId(), 0)).isZero();
    }
    @Test void copyingACommanderDoesNotCopyItsDesignation() {
        Card commander = commander();
        Card body = new Card(); body.setName("Copy"); body.setType(CardType.CREATURE); body.setPower(2); body.setToughness(2);
        Permanent copy = harness.addToBattlefieldAndReturn(player1, body); copy.setCard(commander);
        copy.setAttacking(true); copy.setSummoningSick(false);
        harness.resolveCombatDamage();
        assertThat(gd.commanderDamageReceived.getOrDefault(player2.getId(), Map.of())).isEmpty();
    }

    private Card component(String name) {
        Card card = new Card(); card.setName(name); card.setType(CardType.CREATURE);
        card.setPower(3); card.setToughness(3); card.setOwnerId(player1.getId()); card.freeze();
        return card;
    }

    private void attackPlayer2With(Permanent permanent) {
        permanent.setAttacking(true); permanent.setSummoningSick(false);
        gd.playerLifeTotals.put(player2.getId(), 40);
        harness.resolveCombatDamage();
    }

    @Test
    @DisplayName("A creature your commander mutated onto deals its combat damage as that commander")
    void creatureTheCommanderMutatedOntoDealsCommanderDamage() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        Card host = component("Host");
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, host);
        permanent.getMutatedComponentCards().addAll(List.of(card, host));

        attackPlayer2With(permanent);

        assertThat(gd.commanderDamageReceived.get(player2.getId())).containsExactly(Map.entry(card.getId(), 3));
    }

    @Test
    @DisplayName("A permanent your commander melded into deals its combat damage as that commander")
    void permanentTheCommanderMeldedIntoDealsCommanderDamage() {
        Card card = commander(); gd.playerCommandZones.get(player1.getId()).clear();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, component("Meld Result"));
        permanent.getMeldComponentCards().addAll(List.of(card, component("Meld Partner")));

        attackPlayer2With(permanent);

        assertThat(gd.commanderDamageReceived.get(player2.getId())).containsExactly(Map.entry(card.getId(), 3));
    }

    @Test
    @DisplayName("A melded permanent is the commander only of the player whose commander is one of its cards")
    void meldedPermanentIsItsPlayersCommanderOnly() {
        Card card = commander();
        Permanent melded = harness.addToBattlefieldAndReturn(player2, component("Meld Result"));
        melded.getMeldComponentCards().addAll(List.of(component("Meld Partner"), card));
        Permanent other = harness.addToBattlefieldAndReturn(player1, component("Other"));

        assertThat(gd.isCommander(melded)).isTrue();
        assertThat(gd.isCommanderOf(player1.getId(), melded)).isTrue();
        assertThat(gd.isCommanderOf(player2.getId(), melded)).isFalse();
        assertThat(gd.isCommander(other)).isFalse();
    }

    /** A second commander of player 1 beside {@link #commander()}, costing {2}. */
    private Card secondCommander() {
        Card card = new Card(); card.setName("Second Commander"); card.setType(CardType.CREATURE);
        card.setSupertypes(Set.of(CardSupertype.LEGENDARY)); card.setManaCost("{2}"); card.setPower(3); card.setToughness(3);
        card.setOwnerId(player1.getId()); card.freeze();
        gd.addCommander(player1.getId(), card);
        gd.playerCommandZones.get(player1.getId()).add(card);
        return card;
    }

    @Test
    @DisplayName("Either of two commanders can be cast, and each has its own commander tax")
    void castsEitherOfTwoCommandersWithSeparateTax() {
        Card first = commander(); Card second = secondCommander();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        cast(second);
        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(second.getId());
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(first);
        assertThat(gd.commanderTaxByCardId).containsEntry(first.getId(), 0).containsEntry(second.getId(), 2);

        gd.stack.clear(); gd.priorityPassedBy.clear();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        cast(first);
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.commanderTaxByCardId).containsEntry(first.getId(), 2).containsEntry(second.getId(), 2);
    }

    @Test
    @DisplayName("A second commander that can't be paid for stays in the command zone beside the first")
    void failedCastKeepsBothCommanders() {
        Card first = commander(); Card second = secondCommander();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> cast(second)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.commanderTaxByCardId.get(second.getId())).isZero();
    }

    @Test
    @DisplayName("Combat damage from two commanders is counted for each separately toward 21")
    void commanderDamageIsCountedPerCommander() {
        Card first = commander(); Card second = secondCommander();
        gd.playerLifeTotals.put(player2.getId(), 100);
        gd.commanderDamageReceived.put(player2.getId(), new HashMap<>(Map.of(first.getId(), 20, second.getId(), 20)));
        harness.runStateBasedActions();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        gd.commanderDamageReceived.get(player2.getId()).put(second.getId(), 21);
        harness.runStateBasedActions();
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Two commanders in the graveyard are each offered to return to the command zone")
    void bothCommandersMayReturnToTheCommandZone() {
        Card first = commander(); Card second = secondCommander();
        gd.playerCommandZones.get(player1.getId()).clear();
        gd.playerGraveyards.get(player1.getId()).add(first);
        gd.playerGraveyards.get(player1.getId()).add(second);
        harness.runStateBasedActions(); harness.handleMayAbilityChosen(player1, true);
        harness.runStateBasedActions(); harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The state sent to a player names the commanders the decks started with")
    void viewNamesTheDecksCommanders() {
        Card first = commander(); Card second = secondCommander();
        gd.acceptedDecks.put(player1.getId(), new DeckDefinition(List.of(), List.of(), List.of(first, second)));
        var view = harness.publishedGameState(player2).commander();
        assertThat(view.commanders().get(player1.getId())).containsExactly(first.getId(), second.getId());
        assertThat(view.commanderNames()).containsOnly(Map.entry(first.getId(), "Test Commander"),
                Map.entry(second.getId(), "Second Commander"));
    }

    @Test
    @DisplayName("Two commanders both start in the command zone and count toward the 100-card starting deck")
    void setupPutsBothCommandersIntoTheCommandZone() {
        var setup = harness.getGameSetupService();
        Player creator = new Player(UUID.randomUUID(), "Partners creator");
        GameData game = setup.createGame("Partners setup", creator, "10e-white-theme-deck", false, null, false, DeckFormat.CASUAL);
        game.format = DeckFormat.COMMANDER;
        Card first = new Card(); first.setName("First commander"); first.setType(CardType.CREATURE);
        Card second = new Card(); second.setName("Second commander"); second.setType(CardType.CREATURE);
        List<Card> main = new ArrayList<>();
        for (int i = 0; i < 98; i++) main.add(new Card());
        game.acceptedDecks.put(creator.getId(), new DeckDefinition(main, List.of(), List.of(first, second)));
        setup.joinGame(game, new Player(UUID.randomUUID(), "Partners joiner"), "10e-white-theme-deck",
                new DeckDefinition(new ArrayList<>(List.of(new Card(), new Card(), new Card(), new Card(), new Card(), new Card(),
                        new Card())), List.of(), List.of()));
        assertThat(game.playerCommandZones.get(creator.getId())).containsExactly(first, second);
        assertThat(game.playerCommanders.get(creator.getId())).containsExactly(first, second);
        assertThat(game.commanderTaxByCardId).containsEntry(first.getId(), 0).containsEntry(second.getId(), 0);
        assertThat(game.playerDecks.get(creator.getId())).hasSize(91);
        assertThat(game.startingDeckSizes.get(creator.getId())).isEqualTo(100);
        assertThat(game.startingDeckCardIds.get(creator.getId())).hasSize(100).contains(first.getId(), second.getId());
        assertThat(first.getOwnerId()).isEqualTo(creator.getId());
        harness.getGameRegistry().remove(game.id);
    }

    @Test
    @DisplayName("The color chosen for a commander is set and announced as it is put into the command zone, and copied for simulation")
    void setupAppliesTheColorChosenForACommander() {
        var setup = harness.getGameSetupService();
        Player creator = new Player(UUID.randomUUID(), "Color creator");
        GameData game = setup.createGame("Color setup", creator, "10e-white-theme-deck", false, null, false, DeckFormat.CASUAL);
        game.format = DeckFormat.COMMANDER;
        Card chooser = new Card(); chooser.setName("Chooser"); chooser.setType(CardType.CREATURE);
        chooser.setCardText("If Chooser is your commander, choose a color before the game begins. Chooser is the chosen color.");
        Card plain = new Card(); plain.setName("Plain"); plain.setType(CardType.CREATURE);
        List<Card> main = new ArrayList<>(), other = new ArrayList<>();
        for (int i = 0; i < 98; i++) { main.add(new Card()); other.add(new Card()); }
        game.acceptedDecks.put(creator.getId(), new DeckDefinition(main, List.of(), List.of(chooser, plain),
                Map.of(chooser.getId(), CardColor.GREEN, plain.getId(), CardColor.RED)));
        setup.joinGame(game, new Player(UUID.randomUUID(), "Color joiner"), "10e-white-theme-deck",
                new DeckDefinition(other, List.of(), List.of()));

        for (GameData each : List.of(game, game.simulationCopy())) {
            assertThat(each.colorsOf(chooser)).containsExactly(CardColor.GREEN);
            assertThat(each.colorIdentityOf(chooser)).containsExactly(CardColor.GREEN);
            assertThat(each.colorsOf(plain)).isEmpty();
        }
        assertThat(game.gameLog).extracting(GameLogEntry::plainText)
                .contains("Color creator chose green as the color of Chooser.")
                .noneMatch(line -> line.contains("color of Plain"));
        harness.getGameRegistry().remove(game.id);
    }

    @Test
    @DisplayName("A commander its owner puts into the command zone was never returned to a hand, alone or with others")
    void replacedReturnToHandIsNotAReturnToHand() {
        for (Card bounce : List.of(new Unsummon(), new Evacuation())) {
            harness.addToBattlefield(player1, new WarpedDevotion());
            Card commander = commander();
            gd.playerCommandZones.get(player1.getId()).clear();
            Permanent permanent = harness.addToBattlefieldAndReturn(player1, commander);
            castAtSorcerySpeed(bounce, permanent);

            harness.handleListChoice(player1, "Put it into the command zone");

            assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(commander);
            assertThat(gd.stack).isEmpty();
            assertThat(gd.turnHistory().events(ZoneChangeEvent.class).filter(move -> move.card() == commander))
                    .last().satisfies(move -> assertThat(move.to()).isEqualTo(Zone.COMMAND));
        }
    }

    @Test
    @DisplayName("A commander kept in its owner's hand triggers the abilities that see it return there")
    void keptReturnToHandTriggers() {
        harness.addToBattlefield(player1, new WarpedDevotion());
        Card commander = commander();
        gd.playerCommandZones.get(player1.getId()).clear();
        castAtSorcerySpeed(new Unsummon(), harness.addToBattlefieldAndReturn(player1, commander));

        harness.handleListChoice(player1, "Put it into its owner's hand");

        assertThat(gd.playerHands.get(player1.getId())).contains(commander);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isInstanceOf(WarpedDevotion.class));
    }

    @Test
    @DisplayName("The abilities of what left with a commander look back once its owner has chosen, in a simulation copy too")
    void lookBackWaitsForTheCommander() {
        harness.addToBattlefield(player1, new WarpedDevotion());
        Card commander = commander();
        gd.playerCommandZones.get(player1.getId()).clear();
        harness.addToBattlefield(player2, new GrizzlyBears());
        castAtSorcerySpeed(new Evacuation(), harness.addToBattlefieldAndReturn(player1, commander));
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() instanceof WarpedDevotion);
        assertThat(gd.simulationCopy().heldMoves).hasSize(1);

        harness.handleListChoice(player1, "Put it into the command zone");

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isInstanceOf(WarpedDevotion.class));
    }

    @Test
    @DisplayName("A commander milled under Wheel of Sun and Moon may go to the command zone and isn't ordered with the others")
    void milledCommanderUnderWheel() {
        Card commander = commander();
        gd.playerCommandZones.get(player1.getId()).clear();
        harness.addToBattlefieldAndReturn(player2, new WheelOfSunAndMoon()).setAttachedTo(player1.getId());
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Evacuation(), bears));
        // Put into the library as the game would have found it there: its owner has settled that.
        gd.settledCommanderMove(commander.getId(),
                () -> gd.playerDecks.get(player1.getId()).addFirst(commander));
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(GraveyardService.class).resolveMillPlayer(gd, player1.getId(), 2));
        harness.runStateBasedActions();

        harness.handleListChoice(player1, "Put it into its owner's library");

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3).startsWith(bears).containsOnlyOnce(commander);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void castAtSorcerySpeed(Card bounce, Permanent target) {
        harness.setHand(player1, List.of(bounce));
        harness.addMana(player1, ManaColor.BLUE, 5);
        if (bounce instanceof Unsummon) {
            harness.castAndResolveInstant(player1, 0, target.getId());
        } else {
            harness.castAndResolveInstant(player1, 0);
        }
    }
}
