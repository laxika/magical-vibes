package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AudaciousKnuckleblade.class, GrizzlyBears.class})
@DisplayName("Audacious Knuckleblade")
class AudaciousKnucklebladeTest extends BaseCardTest {

    @Test
    @DisplayName("The green Exhaust ability seeks a tapped copy onto the battlefield")
    void greenExhaustAbilitySeeksTappedCopy() {
        harness.addToBattlefield(player1, new AudaciousKnuckleblade());
        Card sought = new AudaciousKnuckleblade();
        harness.setLibrary(player1, List.of(sought));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        Permanent entered = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() == sought)
                .findFirst()
                .orElseThrow();
        assertThat(entered.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The blue Exhaust ability surveils two cards and untaps the source")
    void blueExhaustAbilitySurveilsAndUntapsSource() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AudaciousKnuckleblade());
        source.tap();
        Card top = new GrizzlyBears();
        Card second = new AudaciousKnuckleblade();
        harness.setLibrary(player1, List.of(top, second));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards())
                .containsExactly(top, second);
        harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));

        assertThat(source.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The red Exhaust ability gives all creatures you control haste until end of turn")
    void redExhaustAbilityGrantsHasteToAllOwnCreatures() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AudaciousKnuckleblade());
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ally, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponent, Keyword.HASTE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ally, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Each Exhaust ability can be activated only once")
    void eachExhaustAbilityCanBeActivatedOnlyOnce() {
        harness.addToBattlefield(player1, new AudaciousKnuckleblade());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once");
    }

    @Test
    @DisplayName("Seeking takes only one card named Audacious Knuckleblade and leaves the rest of the library in order")
    void seekTakesOnlyOneMatchingCard() {
        harness.addToBattlefield(player1, new AudaciousKnuckleblade());
        Card top = new GrizzlyBears();
        Card sought = new AudaciousKnuckleblade();
        Card bottom = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top, sought, bottom));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId()).getLast().getCard()).isSameAs(sought);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top, bottom);
    }

    @Test
    @DisplayName("Seeking with no card named Audacious Knuckleblade in the library does nothing")
    void seekWithoutMatchDoesNothing() {
        harness.addToBattlefield(player1, new AudaciousKnuckleblade());
        Card other = new GrizzlyBears();
        harness.setLibrary(player1, List.of(other));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(other);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Surveil can put one card into the graveyard and keep the other before the source untaps")
    void surveilCanPutCardIntoGraveyard() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AudaciousKnuckleblade());
        source.tap();
        Card top = new GrizzlyBears();
        Card second = new AudaciousKnuckleblade();
        harness.setLibrary(player1, List.of(top, second));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(source.isTapped()).isTrue();
        harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(1), List.of(0)));

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(top);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second);
        assertThat(source.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The source still untaps when the library is empty")
    void untapsWithEmptyLibrary() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AudaciousKnuckleblade());
        source.tap();
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(source.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A creature that arrives after the red ability resolves doesn't gain haste")
    void laterCreatureDoesNotGainHaste() {
        harness.addToBattlefield(player1, new AudaciousKnuckleblade());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        Permanent late = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, late, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Using one Exhaust ability uses up neither the source's others nor the same ability of a sought copy")
    void exhaustAbilitiesAreTrackedSeparately() {
        harness.addToBattlefield(player1, new AudaciousKnuckleblade());
        Card firstSought = new AudaciousKnuckleblade();
        harness.setLibrary(player1, List.of(firstSought));
        harness.addMana(player1, ManaColor.GREEN, 9);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once");

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        Permanent copy = gd.playerBattlefields.get(player1.getId()).get(1);
        assertThat(gqs.hasKeyword(gd, copy, Keyword.HASTE)).isTrue();

        Card secondSought = new AudaciousKnuckleblade();
        harness.setLibrary(player1, List.of(secondSought));
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3);
        assertThat(gd.playerBattlefields.get(player1.getId()).getLast().getCard()).isSameAs(secondSought);
    }
}
