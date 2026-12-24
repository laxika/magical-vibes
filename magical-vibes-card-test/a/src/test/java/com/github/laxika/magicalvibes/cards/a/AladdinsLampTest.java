package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChainsOfMephistopheles;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.n.NotionThief;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThoughtReflection;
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

@CardUsed({AladdinsLamp.class, ChainsOfMephistopheles.class, Forest.class, GrizzlyBears.class, HillGiant.class,
        LlanowarElves.class, NotionThief.class, Shatter.class, Swamp.class, ThoughtReflection.class})
class AladdinsLampTest extends BaseCardTest {

    private void activateLamp(int x) {
        activateLamp(0, x);
    }

    private void activateLamp(int permanentIndex, int x) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, x);
        harness.activateAbility(player1, permanentIndex, x, null);
        harness.passBothPriorities(); // resolve the ability — registers the delayed next-draw replacement
    }

    private List<Card> deck() {
        return gd.playerDecks.get(player1.getId());
    }

    private List<String> handNames() {
        return gd.playerHands.get(player1.getId()).stream().map(Card::getName).toList();
    }

    @Test
    @DisplayName("Next draw looks at the top X cards; the chosen one is drawn, the rest go to the bottom")
    void digReplacesNextDraw() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Forest(), new Swamp(), new GrizzlyBears(), new HillGiant()));

        activateLamp(3);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        // Look at the top 3 cards: [Llanowar Elves, Forest, Swamp].
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(3);

        harness.handleCardChosen(player1, 1); // keep Forest, draw it

        assertThat(handNames()).containsExactly("Forest");
        // The untouched card below the looked-at three is now on top.
        assertThat(deck().getFirst().getName()).isEqualTo("Grizzly Bears");
        // The two unchosen looked-at cards are on the bottom (order is random).
        List<String> bottomTwo = deck().subList(deck().size() - 2, deck().size())
                .stream().map(Card::getName).toList();
        assertThat(bottomTwo).containsExactlyInAnyOrder("Llanowar Elves", "Swamp");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Only the next draw is replaced — a later draw is an ordinary draw")
    void replacementIsOneShot() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Forest(), new Swamp(), new GrizzlyBears()));

        activateLamp(2);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.handleCardChosen(player1, 0); // keep Llanowar Elves

        // A second draw is ordinary — no look-at interaction is offered.
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(handNames()).containsExactly("Llanowar Elves", "Swamp");
    }

    @Test
    @DisplayName("X of 1 just draws the top card — nothing goes to the bottom")
    void xOfOneDrawsNormally() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest()));

        activateLamp(1);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(handNames()).containsExactly("Llanowar Elves");
    }

    @Test
    @DisplayName("If the library has fewer than X cards, all available cards are considered")
    void xLargerThanLibraryUsesAvailableCards() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest()));

        activateLamp(5);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).hasSize(2);

        harness.handleCardChosen(player1, 1);

        assertThat(handNames()).containsExactly("Forest");
        assertThat(deck()).hasSize(1);
        assertThat(deck().getFirst().getName()).isEqualTo("Llanowar Elves");
    }

    @Test
    @DisplayName("A second Lamp replaces the draw the first Lamp's replacement makes, so both looks come before one card is drawn")
    void multipleReplacementsChain() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Forest(), new Swamp(), new GrizzlyBears(), new HillGiant()));

        activateLamp(0, 2);
        activateLamp(1, 2);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.handleListChoice(player1, "Aladdin's Lamp (X=2) (1)");
        PendingInteraction.LibrarySearch firstSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(firstSearch).isNotNull();
        assertThat(firstSearch.params().cards()).hasSize(2);

        harness.handleCardChosen(player1, 0);

        PendingInteraction.LibrarySearch secondSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(secondSearch).isNotNull();
        assertThat(secondSearch.params().cards()).hasSize(2);

        harness.handleCardChosen(player1, 0);

        assertThat(handNames()).hasSize(1);
        assertThat(deck()).hasSize(4);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The draw its replacement makes is a new draw another replacement (Chains of Mephistopheles) replaces")
    @CardUsed(ChainsOfMephistopheles.class)
    void anotherReplacementReplacesTheLampsDraw() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        GrizzlyBears handCard = new GrizzlyBears();
        harness.setHand(player1, List.of(handCard));
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest(), new Swamp()));

        activateLamp(2);
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.handleListChoice(player1, "Aladdin's Lamp (X=2)");
        harness.handleCardChosen(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        assertThat(handNames()).containsExactly("Grizzly Bears");
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(handNames()).containsExactly("Forest");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(handCard);
        assertThat(deck().getFirst().getName()).isEqualTo("Swamp");
    }

    @Test
    @DisplayName("X cannot be 0")
    void cannotChooseZeroForX() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("X must be at least 1");
    }

    @Test
    @DisplayName("The drawing player chooses which Lamp replacement applies first")
    void multipleLampsOfferReplacementOrderBeforeLooking() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Forest(), new Swamp(), new GrizzlyBears(), new HillGiant()));

        activateLamp(0, 2);
        activateLamp(1, 3);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        // Neither look may begin until the affected player chooses which replacement to apply.
        assertThat(deck()).hasSize(5);
        assertThat(handNames()).isEmpty();
    }

    @Test
    @DisplayName("An opponent's draw does not consume the controller's delayed replacement")
    void opponentDrawDoesNotConsumeReplacement() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest(), new Swamp()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new HillGiant()));

        activateLamp(2);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player2, "Grizzly Bears");

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.handleCardChosen(player1, 1);

        assertThat(handNames()).containsExactly("Forest");
        assertThat(deck().getFirst().getName()).isEqualTo("Swamp");
    }

    @Test
    @DisplayName("A multi-card draw finishes the Lamp replacement before drawing the remaining cards")
    void multiCardDrawResumesAfterLampChoice() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Forest(), new Swamp(), new GrizzlyBears(), new HillGiant()));

        activateLamp(3);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));
        assertThat(handNames()).isEmpty();
        harness.handleCardChosen(player1, 1);

        assertThat(handNames()).containsExactly("Forest", "Grizzly Bears");
        assertThat(deck().getFirst().getName()).isEqualTo("Hill Giant");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(ThoughtReflection.class)
    @DisplayName("The draw generated by an X = 1 replacement can be replaced again")
    void xOfOneAllowsAnotherDrawReplacement() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest(), new Swamp()));

        activateLamp(1);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        // Both replace the draw, so the drawing player chooses which applies first (CR 616.1).
        harness.handleListChoice(player1, "Aladdin's Lamp (X=1)");

        assertThat(handNames()).containsExactly("Llanowar Elves", "Forest");
        assertThat(deck()).hasSize(1);
    }

    @Test
    @DisplayName("Activated in the upkeep, it replaces the draw step's draw, and the draw it makes is still the first of that draw step")
    void replacesDrawStepDrawWhichStaysTheFirstOne() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.addToBattlefield(player2, new NotionThief());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest(), new Swamp()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        gd.turnNumber = 2;
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 2, null);
        harness.passBothPriorities(); // resolve the ability
        harness.passBothPriorities(); // go to the draw step

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 1);

        // Notion Thief leaves the first card drawn in the draw step alone.
        assertThat(handNames()).containsExactly("Forest");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(deck()).extracting(Card::getName).containsExactly("Swamp", "Llanowar Elves");
    }

    @Test
    @DisplayName("The replacement still applies after the Lamp has left the battlefield")
    void replacementOutlivesTheLamp() {
        Permanent lamp = harness.addToBattlefieldAndReturn(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shatter()));
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest(), new Swamp()));

        activateLamp(2);
        harness.addMana(player2, ManaColor.RED, 2);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, lamp.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Aladdin's Lamp");

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.handleCardChosen(player1, 1);

        assertThat(handNames()).containsExactly("Forest");
        assertThat(deck()).extracting(Card::getName).containsExactly("Swamp", "Llanowar Elves");
    }

    @Test
    @DisplayName("Two activations of the same Lamp both apply to one draw")
    void sameLampActivatedTwiceChains() {
        Permanent lamp = harness.addToBattlefieldAndReturn(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Forest(), new Swamp(), new GrizzlyBears()));

        activateLamp(2);
        lamp.untap();
        activateLamp(2);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.handleCardChosen(player1, 0); // keep Llanowar Elves on top, Forest to the bottom

        PendingInteraction.LibrarySearch secondLook =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(secondLook).isNotNull();
        assertThat(secondLook.params().cards()).extracting(Card::getName)
                .containsExactly("Llanowar Elves", "Swamp");
        harness.handleCardChosen(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(handNames()).containsExactly("Swamp");
        assertThat(deck()).extracting(Card::getName)
                .containsExactly("Grizzly Bears", "Forest", "Llanowar Elves");
    }

    @Test
    @DisplayName("The delayed replacement expires at end of turn if the player never draws")
    void replacementExpiresAtCleanup() {
        harness.addToBattlefield(player1, new AladdinsLamp());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new LlanowarElves(), new Forest(), new Swamp()));

        activateLamp(3);

        // End the turn without drawing — the "this turn" replacement expires at cleanup.
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(handNames()).containsExactly("Llanowar Elves");
    }
}
