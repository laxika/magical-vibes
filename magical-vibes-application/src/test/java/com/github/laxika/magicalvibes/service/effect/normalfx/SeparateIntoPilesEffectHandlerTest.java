package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrizzlyBears.class, GiantSpider.class})
class SeparateIntoPilesEffectHandlerTest extends BaseCardTest {

    private static final SeparateIntoPilesEffect EACH_OPPONENT = SeparateIntoPilesEffect.eachSeparatesTheirOwn(
            Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()), Subjects.you(),
            "creatures");

    @Nested
    @DisplayName("Each player separates their own")
    class EachSeparatesTheirOwn {

        @Test
        @DisplayName("Every player separates in turn order before the chooser is asked for any pile")
        void everyPlayerSeparatesBeforeAnyPileIsChosen() {
            Player player3 = harness.addOpponent("Charlie");
            Permanent bears2 = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addToBattlefield(player2, new GiantSpider());
            Permanent bears3 = harness.addToBattlefieldAndReturn(player3, new GrizzlyBears());

            resolve(EACH_OPPONENT, ChooseOptionEffect.each(Subjects.you(), "One", "Two"));

            assertThat(separator()).isEqualTo(player2.getId());
            harness.handleMultiplePermanentsChosen(player2, List.of(bears2.getId()));
            assertThat(separator()).isEqualTo(player3.getId());
            harness.handleMultiplePermanentsChosen(player3, List.of(bears3.getId()));

            PendingInteraction.MayAbilityChoice first = pileChoice();
            assertThat(first.playerId()).isEqualTo(player1.getId());
            assertThat(first.description().renderFor(player1.getId())).startsWith("Choose one of Bob's piles.");
            harness.handleMayAbilityChosen(player1, true);
            PendingInteraction.MayAbilityChoice second = pileChoice();
            assertThat(second.playerId()).isEqualTo(player1.getId());
            assertThat(second.description().renderFor(player1.getId())).startsWith("Choose one of Charlie's piles.");
            harness.handleMayAbilityChosen(player1, false);

            assertThat(gd.pendingEffectResolutionEntry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(bears2.getId());
        }

        @Test
        @DisplayName("A player who controls none of the permanents separates nothing")
        void playerWithNoneIsSkipped() {
            Player player3 = harness.addOpponent("Charlie");
            Permanent bears3 = harness.addToBattlefieldAndReturn(player3, new GrizzlyBears());

            resolve(EACH_OPPONENT, ChooseOptionEffect.each(Subjects.you(), "One", "Two"));

            assertThat(separator()).isEqualTo(player3.getId());
            harness.handleMultiplePermanentsChosen(player3, List.of(bears3.getId()));
            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.pendingEffectResolutionEntry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(bears3.getId());
        }
    }

    @Nested
    @DisplayName("The controller separates each player's permanents")
    class ControllerSeparates {

        @Test
        @DisplayName("Each player chooses one of their piles right after the controller separates them")
        void eachPileIsChosenRightAfterItsSeparation() {
            Player player3 = harness.addOpponent("Charlie");
            Permanent bears2 = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent bears3 = harness.addToBattlefieldAndReturn(player3, new GrizzlyBears());

            resolve(SeparateIntoPilesEffect.permanents(
                    Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()), "creatures"),
                    ChooseOptionEffect.each(Subjects.you(), "One", "Two"));

            assertThat(separator()).isEqualTo(player1.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(bears2.getId()));
            PendingInteraction.MayAbilityChoice first = pileChoice();
            assertThat(first.playerId()).isEqualTo(player2.getId());
            assertThat(first.description().renderFor(player2.getId())).startsWith("Choose a pile.");
            harness.handleMayAbilityChosen(player2, false);

            assertThat(separator()).isEqualTo(player1.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(bears3.getId()));
            assertThat(pileChoice().playerId()).isEqualTo(player3.getId());
            harness.handleMayAbilityChosen(player3, true);

            assertThat(gd.pendingEffectResolutionEntry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(bears3.getId());
        }
    }

    private UUID separator() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId();
    }

    private PendingInteraction.MayAbilityChoice pileChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
    }

    private void resolve(CardEffect... effects) {
        Card card = new Card();
        card.setName("Source");
        card.setType(CardType.SORCERY);
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, card, player1.getId(), "Source",
                List.of(effects)));
        harness.forceActivePlayer(player1);
        harness.passBothPriorities();
    }
}
