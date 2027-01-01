package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.cards.a.Abundance;
import com.github.laxika.magicalvibes.cards.d.DakmorSalvage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.t.ThoughtReflection;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.FlipCoinWinEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The cards an instruction drew are known to the step after it, whichever of its draws waited for an answer. */
@CardUsed({Abundance.class, DakmorSalvage.class, GrizzlyBears.class, HillGiant.class, ThoughtReflection.class})
class DrawnThisWayStepsTest extends BaseCardTest {

    private static final CardEffect GAIN_LIFE_FOR_EACH = new GainLifeEffect(new AmountThisWay(StepKind.DRAW));

    private List<Card> library;

    @BeforeEach
    void libraries() {
        harness.forceActivePlayer(player1);
        library = cards(8);
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    private static List<Card> cards(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new GrizzlyBears());
        }
        return cards;
    }

    private StackEntry resolve(CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(new HillGiant(), player1.getId(), "Test ability",
                new ArrayList<>(List.of(effects)));
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    private void assertDrawn(StackEntry entry, int life, List<Card> thoseCards) {
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player1, 20 + life);
        StepOutcome drawn = entry.getResolutionResults().outcome(StepKind.DRAW);
        assertThat(drawn.amount()).isEqualTo(life);
        assertThat(drawn.movedCards()).extracting(MovedCard::cardId)
                .containsExactlyElementsOf(thoseCards.stream().map(Card::getId).toList());
    }

    private void dredgeOnDraw(int dredged) {
        for (int i = 1; i < dredged; i++) {
            harness.handleGraveyardCardChosen(player1, -1);
        }
        harness.assertLife(player1, 20);
        harness.handleGraveyardCardChosen(player1, 0);
    }

    @Test
    @DisplayName("With nothing to ask, all three cards are drawn this way")
    void nothingWaits() {
        assertDrawn(resolve(new DrawCardEffect(3), GAIN_LIFE_FOR_EACH), 3, library.subList(0, 3));
    }

    @Test
    @DisplayName("A dredge in place of the first draw is not a draw, and the two draws after it count")
    void firstDrawWaits() {
        harness.setGraveyard(player1, List.of(new DakmorSalvage()));
        StackEntry entry = resolve(new DrawCardEffect(3), GAIN_LIFE_FOR_EACH);

        dredgeOnDraw(1);

        assertDrawn(entry, 2, library.subList(2, 4));
    }

    @Test
    @DisplayName("A dredge in place of the second draw is not a draw, and the draws before and after it count")
    void middleDrawWaits() {
        harness.setGraveyard(player1, List.of(new DakmorSalvage()));
        StackEntry entry = resolve(new DrawCardEffect(3), GAIN_LIFE_FOR_EACH);

        dredgeOnDraw(2);

        assertDrawn(entry, 2, List.of(library.get(0), library.get(3)));
    }

    @Test
    @DisplayName("A dredge in place of the last draw is not a draw, and the two draws before it count")
    void lastDrawWaits() {
        harness.setGraveyard(player1, List.of(new DakmorSalvage()));
        StackEntry entry = resolve(new DrawCardEffect(3), GAIN_LIFE_FOR_EACH);

        dredgeOnDraw(3);

        assertDrawn(entry, 2, library.subList(0, 2));
    }

    @Test
    @DisplayName("Every draw asked about and made anyway counts")
    void everyDrawWaits() {
        harness.setGraveyard(player1, List.of(new DakmorSalvage()));
        StackEntry entry = resolve(new DrawCardEffect(3), GAIN_LIFE_FOR_EACH);

        for (int i = 0; i < 3; i++) {
            harness.assertLife(player1, 20);
            harness.handleGraveyardCardChosen(player1, -1);
        }

        assertDrawn(entry, 3, library.subList(0, 3));
    }

    @Test
    @DisplayName("Two players who draw in turn order and both wait have what each of them drew counted for that player")
    void bothPlayersWait() {
        harness.setGraveyard(player1, List.of(new DakmorSalvage()));
        harness.setGraveyard(player2, List.of(new DakmorSalvage()));
        List<Card> theirs = cards(8);
        harness.setLibrary(player2, theirs);
        StackEntry entry = resolve(new DrawCardEffect(2, Subjects.eachPlayer()), GAIN_LIFE_FOR_EACH);

        answerDredge(player1, 0);
        answerDredge(player2, -1);
        harness.assertLife(player1, 20);
        answerDredge(player2, -1);

        assertDrawn(entry, 3, List.of(library.get(2), theirs.get(0), theirs.get(1)));
        StepOutcome drawn = entry.getResolutionResults().outcome(StepKind.DRAW);
        assertThat(drawn.amountByPlayer()).containsEntry(player1.getId(), 1).containsEntry(player2.getId(), 2);
    }

    private void answerDredge(Player player, int index) {
        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player.getId());
        harness.handleGraveyardCardChosen(player, index);
    }

    @Test
    @DisplayName("The cards two draws in place of one draw are drawn this way, but neither is the card this one drew")
    void replacementsDrawsWait() {
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setGraveyard(player1, List.of(new DakmorSalvage()));
        StackEntry entry = resolve(new DrawCardEffect(1), GAIN_LIFE_FOR_EACH);

        harness.handleListChoice(player1, "Thought Reflection");
        harness.handleGraveyardCardChosen(player1, -1);
        harness.handleGraveyardCardChosen(player1, -1);

        assertDrawn(entry, 2, List.of());
    }

    @Test
    @DisplayName("Two draw instructions that both wait each know their own cards")
    void twoInstructionsWait() {
        harness.addToBattlefield(player1, new Abundance());
        StackEntry entry = resolve(new DrawCardEffect(1), GAIN_LIFE_FOR_EACH, new DrawCardEffect(1), GAIN_LIFE_FOR_EACH);

        harness.handleMayAbilityChosen(player1, false);
        harness.assertLife(player1, 21);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player1, 22);
        assertThat(entry.getResolutionResults().outcome(StepKind.DRAW).objectIds())
                .containsExactly(library.get(1).getId());
    }

    @Test
    @DisplayName("A draw made for a won coin flip counts for the step after the flip once its question is answered")
    void drawInAWrapperWaits() {
        harness.addToBattlefield(player1, new Abundance());
        harness.forceCoinFlips(true);
        StackEntry entry = resolve(new FlipCoinWinEffect(new DrawCardEffect(1)), GAIN_LIFE_FOR_EACH);

        harness.assertLife(player1, 20);
        harness.handleMayAbilityChosen(player1, false);

        assertDrawn(entry, 1, library.subList(0, 1));
    }

    @Test
    @DisplayName("A copy of the game made while a draw waits goes on with its own draws")
    void copiedWhileWaiting() {
        harness.setGraveyard(player1, List.of(new DakmorSalvage()));
        StackEntry entry = resolve(new DrawCardEffect(3), GAIN_LIFE_FOR_EACH);

        GameData copy = gd.simulationCopy();
        dredgeOnDraw(1);

        assertDrawn(entry, 2, library.subList(2, 4));
        assertThat(copy.pendingEffectResolutionEntry).isNotSameAs(entry);
        assertThat(copy.pendingEffectResolutionEntry.getResolutionResults().outcome(StepKind.DRAW))
                .isEqualTo(StepOutcome.NONE);
        assertThat(copy.playerHands.get(player1.getId())).isEmpty();
    }
}
