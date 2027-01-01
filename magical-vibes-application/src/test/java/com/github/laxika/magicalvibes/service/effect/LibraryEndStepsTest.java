package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** "Its owner puts it on their choice of the top or bottom of their library": every choice, then one departure. */
@CardUsed({AirElemental.class, GrizzlyBears.class, HillGiant.class})
class LibraryEndStepsTest extends BaseCardTest {

    private final Card oldCard1 = new AirElemental();
    private final Card oldCard2 = new AirElemental();

    private Permanent bears;
    private Permanent giant;
    private Permanent opposing;

    @BeforeEach
    void creatures() {
        harness.forceActivePlayer(player1);
        bears = addCreatureReady(player1, new GrizzlyBears());
        giant = addCreatureReady(player1, new HillGiant());
        opposing = addCreatureReady(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(oldCard1));
        harness.setLibrary(player2, List.of(oldCard2));
    }

    /** Resolves an ability of player 1's that targets {@code targetIds}, then gains them 1 life. */
    private void resolve(UUID... targetIds) {
        gd.stack.add(TestStackDoor.triggered(new AirElemental(), player1.getId(), "Test ability",
                new ArrayList<>(List.of(new PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffect(),
                        new GainLifeEffect(1))), 0, List.of(targetIds)));
        harness.passBothPriorities();
    }

    private PendingInteraction.ColorChoice question() {
        return gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
    }

    private void assertNothingLeft() {
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears, giant);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposing);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The owners choose in turn order, whatever the order of the targets, and then all the creatures leave (CR 101.4)")
    void ownersChooseInTurnOrderBeforeAnythingLeaves() {
        resolve(opposing.getId(), bears.getId());

        assertThat(question().playerId()).isEqualTo(player1.getId());
        assertNothingLeft();
        harness.handleListChoice(player1, "Top");
        assertThat(question().playerId()).isEqualTo(player2.getId());
        assertNothingLeft();
        harness.handleListChoice(player2, "Bottom");

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears.getCard(), oldCard1);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(oldCard2, opposing.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("An owner with several creatures going to the bottom arranges them there, then the ability goes on (CR 401.4)")
    void ownerArrangesSeveralAtTheBottom() {
        resolve(bears.getId(), giant.getId());
        harness.handleListChoice(player1, "Bottom");
        harness.handleListChoice(player1, "Bottom");

        arrange(giant.getCard(), bears.getCard());

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(oldCard1, giant.getCard(), bears.getCard());
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("An owner with several creatures going to the top arranges them there (CR 401.4)")
    void ownerArrangesSeveralOnTop() {
        resolve(bears.getId(), giant.getId());
        harness.handleListChoice(player1, "Top");
        harness.handleListChoice(player1, "Top");

        arrange(giant.getCard(), bears.getCard());

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(giant.getCard(), bears.getCard(), oldCard1);
        harness.assertLife(player1, 21);
    }

    /** Answers the open order with {@code cards}, the first nearest the top; the ability hasn't gone on yet. */
    private void arrange(Card... cards) {
        PendingInteraction.LibraryReorder order =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(order).isNotNull();
        assertThat(order.playerId()).isEqualTo(player1.getId());
        harness.assertLife(player1, 20);
        List<UUID> offered = order.cards().stream().map(Card::getId).toList();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(
                List.of(cards).stream().map(card -> offered.indexOf(card.getId())).toList()));
    }

    @Test
    @DisplayName("One creature at each end leaves nothing to arrange")
    void oneAtEachEndIsNotArranged() {
        resolve(bears.getId(), giant.getId());
        harness.handleListChoice(player1, "Top");
        harness.handleListChoice(player1, "Bottom");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears.getCard(), oldCard1, giant.getCard());
    }

    @Test
    @DisplayName("A target that has left the battlefield is not asked about")
    void departedTargetIsNotAskedAbout() {
        gd.playerBattlefields.get(player1.getId()).remove(bears);

        resolve(bears.getId(), opposing.getId());

        assertThat(question().playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, "Top");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposing.getCard(), oldCard2);
    }

    @Test
    @DisplayName("The question doesn't name a face-down creature to its owner while another player controls it (CR 708.5)")
    void questionHidesAFaceDownCreature() {
        // Owned by player 2, controlled by player 1: the owner who is asked may not look at it.
        Card stolen = new HillGiant();
        stolen.setOwnerId(player2.getId());
        Permanent giant = addCreatureReady(player1, stolen);
        giant.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        resolve(giant.getId());

        assertThat(question().playerId()).isEqualTo(player2.getId());
        assertThat(question().prompt().renderFor(player2.getId())).doesNotContain("Hill Giant");
        harness.handleListChoice(player2, "Top");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(giant.getCard(), oldCard2);
    }

    @Test
    @DisplayName("A game copied at the second question goes on from it on its own")
    void copiedGameAnswersIndependently() {
        resolve(bears.getId(), opposing.getId());
        harness.handleListChoice(player1, "Top");
        GameData copy = gd.simulationCopy();

        gs.handleInteractionAnswer(copy, player2, new InteractionAnswer.ListChoiceMade("Top"));
        assertNothingLeft();
        harness.handleListChoice(player2, "Bottom");

        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getId)
                .containsExactly(oldCard2.getId(), opposing.getCard().getId());
        assertThat(copy.playerDecks.get(player2.getId())).extracting(Card::getId)
                .containsExactly(opposing.getCard().getId(), oldCard2.getId());
        assertThat(copy.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(bears.getCard().getId(), oldCard1.getId());
    }
}
