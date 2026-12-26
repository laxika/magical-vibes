package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.a.AshayaSoulOfTheWild;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.CounterType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EumidianWastewaker.class, Forest.class, GrizzlyBears.class, LeylineOfTheVoid.class,
        AshayaSoulOfTheWild.class, com.github.laxika.magicalvibes.cards.t.TamiyoCollectorOfTales.class, com.github.laxika.magicalvibes.cards.l.LibraryOfLeng.class})
class EumidianWastewakerTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking counts lands discarded or sacrificed and draws that many cards")
    void attackCountsLandsPutIntoGraveyards() {
        Permanent wastewaker = addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        harness.handleListChoice(player1,
                ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactly("Grizzly Bears", "Grizzly Bears");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wastewaker);
    }

    @Test
    @DisplayName("Encore creates a hasty attacking token and sacrifices it at the next end step")
    void encoreCreatesAndSacrificesToken() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new EumidianWastewaker()));
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Eumidian Wastewaker");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(gqs.hasKeyword(gd, token, com.github.laxika.magicalvibes.model.Keyword.HASTE)).isTrue();
        assertThat(token.isAttacking()).isFalse();

        int tokenIndex = gd.playerBattlefields.get(player1.getId()).indexOf(token);
        declareAttackers(List.of(tokenIndex));

        assertThat(token.isTapped()).isTrue();
        assertThat(token.isAttacking()).isTrue();
        assertThat(token.getAttackTarget()).isEqualTo(player2.getId());

        harness.passBothPriorities();
        harness.handleListChoice(player1,
                ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player1, 0);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Eumidian Wastewaker")).isEmpty();
    }

    @Test
    @CardUsed({com.github.laxika.magicalvibes.cards.r.RestInPeace.class})
    @DisplayName("A sacrificed land that is exiled instead of going to a graveyard draws no card (ruling)")
    void sacrificedLandExiledInsteadDrawsNothing() {
        addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.r.RestInPeace());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player1, 0);

        harness.assertNotOnBattlefield(player2, "Forest");
        harness.assertNotInGraveyard(player2, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet.class,
            com.github.laxika.magicalvibes.cards.n.NecromancersMagemark.class})
    @DisplayName("A sacrificed creature's death replacement is chosen before the chosen card is discarded")
    void deathReplacementIsAskedBeforeTheDiscard() {
        addCreatureReady(player1, new EumidianWastewaker());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new com.github.laxika.magicalvibes.cards.n.NecromancersMagemark())
                .setAttachedTo(bears.getId());
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handleListChoice(player2, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOf(ChoiceContext.ZoneMoveChoice.class);
        assertThat(gd.playerHands.get(player2.getId())).extracting(card -> card.getName()).containsExactly("Forest");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);

        harness.handleListChoice(player1, "Return it to its owner's hand (Necromancer's Magemark)");

        assertThat(gd.playerHands.get(player1.getId())).contains(bears.getCard());
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Both players choose before anything is discarded or sacrificed, then all happen together (ruling)")
    void bothPlayersChooseBeforeAnyoneActs() {
        addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player1, 0);

        PendingInteraction.ColorChoice defendingChoice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(defendingChoice).isNotNull();
        assertThat(defendingChoice.playerId()).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Forest");
        harness.assertNotInGraveyard(player1, "Forest");

        harness.handleListChoice(player2, ChoiceContext.DiscardOrSacrificeChoice.SACRIFICE);

        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.playerHands.get(player2.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears", "Grizzly Bears");
    }

    @Test
    @DisplayName("A chosen permanent stays on the battlefield until the defending player has chosen too")
    void chosenPermanentIsSacrificedAfterEveryChoice() {
        addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, ChoiceContext.DiscardOrSacrificeChoice.SACRIFICE);
        harness.handlePermanentChosen(player1, findPermanent(player1, "Forest").getId());

        assertThat(findPermanents(player1, "Forest")).hasSize(1);
        harness.handleListChoice(player2, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player2, 0);

        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears", "Grizzly Bears");
    }

    @Test
    @DisplayName("A discarded land that a replacement exiles instead draws no card (ruling)")
    void discardedLandExiledInsteadDrawsNothing() {
        addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefield(player2, new LeylineOfTheVoid());
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player2, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player2, 0);

        harness.assertNotInGraveyard(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(card -> card.getName())
                .contains("Forest");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A sacrificed creature that is a land only on the battlefield draws no card (ruling)")
    void sacrificedLandOnlyOnBattlefieldDrawsNothing() {
        addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefield(player2, new AshayaSoulOfTheWild());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player2, "Ashaya, Soul of the Wild");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A defending player nothing can make discard or sacrifice is asked nothing and does neither")
    void asksNothingOfAPlayerWhoCannotBeMadeToDoEither() {
        addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefieldAndReturn(player2, new com.github.laxika.magicalvibes.cards.t.TamiyoCollectorOfTales())
                .setCounterCount(CounterType.LOYALTY, 4);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertOnBattlefield(player2, "Tamiyo, Collector of Tales");
    }

    @Test
    @DisplayName("A discarded land put on top of the library instead isn't counted, and the sacrifice waits for that answer")
    void landsPutOnTheLibraryInsteadAreNotCounted() {
        addCreatureReady(player1, new EumidianWastewaker());
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.l.LibraryOfLeng());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, findPermanent(player1, "Forest").getId());
        harness.handleListChoice(player2, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player2, 0);
        harness.assertOnBattlefield(player1, "Forest");
        harness.handleMayAbilityChosen(player2, true);

        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.playerDecks.get(player2.getId()).getFirst().getName()).isEqualTo("Forest");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet.class,
            com.github.laxika.magicalvibes.cards.n.NecromancersMagemark.class})
    @DisplayName("A sacrificed creature's death replacement is chosen before the other player's discard, Library of Leng or not")
    void deathReplacementIsAskedBeforeADiscardThatMayGoOnTheLibrary() {
        addCreatureReady(player1, new EumidianWastewaker());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new com.github.laxika.magicalvibes.cards.n.NecromancersMagemark())
                .setAttachedTo(bears.getId());
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet());
        harness.addToBattlefield(player2, new com.github.laxika.magicalvibes.cards.l.LibraryOfLeng());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handleListChoice(player2, ChoiceContext.DiscardOrSacrificeChoice.DISCARD);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOf(ChoiceContext.ZoneMoveChoice.class);
        harness.handleListChoice(player1, "Return it to its owner's hand (Necromancer's Magemark)");
        assertThat(gd.playerHands.get(player2.getId())).extracting(card -> card.getName()).containsExactly("Forest");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(bears.getCard());
        assertThat(gd.playerDecks.get(player2.getId()).getFirst().getName()).isEqualTo("Forest");
    }
}
