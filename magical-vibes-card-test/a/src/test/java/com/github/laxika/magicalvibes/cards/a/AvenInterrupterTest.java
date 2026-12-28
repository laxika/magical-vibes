package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MisthollowGriffin;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Shock.class, AvenInterrupter.class, GrizzlyBears.class, MisthollowGriffin.class, ThinkTwice.class})
class AvenInterrupterTest extends BaseCardTest {

    private void exileAndPlotOpponentSpell(GrizzlyBears bears) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(bears));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.setHand(player1, List.of(new AvenInterrupter()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(bears.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("ETB exiles and plots the target spell")
    void etbExilesAndPlotsTargetSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        exileAndPlotOpponentSpell(bears);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(card -> card.getId())
                .contains(bears.getId());
        assertThat(gd.plottedCardIds).contains(bears.getId());
    }

    @Test
    @DisplayName("A plotted spell cannot be cast until a later turn and is cast as a sorcery for free")
    void plottedSpellWaitsForLaterTurn() {
        GrizzlyBears bears = new GrizzlyBears();
        exileAndPlotOpponentSpell(bears);

        assertThatThrownBy(() -> harness.castFromExile(player2, bears.getId()))
                .hasMessageContaining("on the turn it became plotted");

        harness.passUntil(player2, TurnStep.DECLARE_ATTACKERS);
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player2, List.of(), null, null);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.DECLARE_ATTACKERS);
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(), null, null);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.GREEN, 2); // Aven Interrupter taxes this exile cast.
        harness.castFromExile(player2, bears.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).noneMatch(card -> card.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Opponents' spells cast from graveyards cost {2} more")
    void taxesOpponentGraveyardSpell() {
        harness.addToBattlefield(player1, new AvenInterrupter());
        ThinkTwice thinkTwice = new ThinkTwice();
        harness.setGraveyard(player2, List.of(thinkTwice));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castFlashback(player2, 0))
                .hasMessageContaining("Not enough mana");

        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveFlashback(player2, 0, null);

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(card -> card.getId())
                .contains(thinkTwice.getId());
    }

    private ThinkTwice exileAndPlotOpponentInstant() {
        ThinkTwice spell = new ThinkTwice();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(spell));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.setHand(player1, List.of(new AvenInterrupter()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castInstant(player2, 0);
        harness.passPriority(player2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, spell.getId());
        harness.passBothPriorities();
        return spell;
    }

    private void advanceToInterrupterControllersNextMainPhase() {
        harness.passUntil(player2, TurnStep.DECLARE_ATTACKERS);
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player2, List.of(), null, null);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
    }

    @Test
    @DisplayName("A plotted instant cannot be cast during another player's turn")
    void plottedInstantCannotBeCastOnOpponentsTurn() {
        ThinkTwice spell = exileAndPlotOpponentInstant();
        advanceToInterrupterControllersNextMainPhase();
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castFromExile(player2, spell.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(spell);
    }

    @Test
    @DisplayName("A plotted instant cannot be cast in response to a spell")
    void plottedInstantCannotBeCastWithNonemptyStack() {
        ThinkTwice spell = exileAndPlotOpponentInstant();
        advanceToInterrupterControllersNextMainPhase();
        harness.passUntil(player1, TurnStep.DECLARE_ATTACKERS);
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(), null, null);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new ThinkTwice()));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.castInstant(player2, 0);

        assertThatThrownBy(() -> harness.castFromExile(player2, spell.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(spell);
    }

    @Test
    @DisplayName("A plotted instant can be cast in a later main phase for only the exile tax")
    void plottedInstantCanBeCastAtSorceryTiming() {
        ThinkTwice spell = exileAndPlotOpponentInstant();
        advanceToInterrupterControllersNextMainPhase();
        harness.passUntil(player1, TurnStep.DECLARE_ATTACKERS);
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(), null, null);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castFromExile(player2, spell.getId()))
                .hasMessageContaining("Not enough mana");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(spell);

        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castFromExile(player2, spell.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Think Twice");
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(spell);
    }

    @Test
    @DisplayName("A plotted creature with flash cannot be cast during another player's turn")
    void plottedFlashCreatureCannotBeCastOnOpponentsTurn() {
        AvenInterrupter spell = new AvenInterrupter();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(spell));
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.setHand(player1, List.of(new AvenInterrupter()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, spell.getId());
        harness.passBothPriorities();
        advanceToInterrupterControllersNextMainPhase();
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castFromExile(player2, spell.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(spell);
    }

    @Test
    @DisplayName("The controller's graveyard spells are not taxed")
    void doesNotTaxControllersGraveyardSpell() {
        harness.addToBattlefield(player1, new AvenInterrupter());
        ThinkTwice spell = new ThinkTwice();
        harness.setGraveyard(player1, List.of(spell));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("Opponents' spells cast from exile for their mana cost cost {2} more")
    void taxesOpponentExileSpellCastForItsManaCost() {
        harness.addToBattlefield(player1, new AvenInterrupter());
        MisthollowGriffin griffin = new MisthollowGriffin();
        harness.setExile(player2, List.of(griffin));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.BLUE, 5);

        assertThatThrownBy(() -> harness.castFromExile(player2, griffin.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(griffin);

        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castFromExile(player2, griffin.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Misthollow Griffin");
    }

    @Test
    @DisplayName("The controller's exile spells are not taxed")
    void doesNotTaxControllersExileSpell() {
        harness.addToBattlefield(player1, new AvenInterrupter());
        MisthollowGriffin griffin = new MisthollowGriffin();
        harness.setExile(player1, List.of(griffin));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castFromExile(player1, griffin.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Misthollow Griffin");
    }

    @Test
    @DisplayName("A plotted card that may be cast from exile by its own ability can be cast for its mana cost on the turn it became plotted")
    void plottedCardKeepsItsOwnPermissionToBeCastFromExile() {
        MisthollowGriffin griffin = new MisthollowGriffin();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(griffin));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.setHand(player1, List.of(new AvenInterrupter()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, griffin.getId());
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(griffin);

        harness.addMana(player2, ManaColor.BLUE, 6); // {2}{U}{U} and Aven Interrupter's {2}.
        harness.castNaming(HandAlternativeCost.MANA_COST_ID,
                () -> harness.castFromExile(player2, griffin.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Misthollow Griffin");
    }

    @Test
    @DisplayName("Entering with no spell on the stack exiles nothing and asks for no target")
    void entersWithNoSpellToTarget() {
        harness.castFromHand(player1, new AvenInterrupter(), "{1}{W}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aven Interrupter");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.plottedCardIds).isEmpty();
    }

    @Test
    @DisplayName("Opponent spells cast from hand are not taxed")
    void doesNotTaxOpponentHandSpell() {
        harness.addToBattlefield(player1, new AvenInterrupter());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new ThinkTwice()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player2, 0);

        harness.assertInGraveyard(player2, "Think Twice");
    }

    @Test
    @DisplayName("A plotted instant that another permission lets be cast keeps that permission's timing and costs")
    void plottedCardKeepsAnotherPermissionToPlayIt() {
        Shock shock = new Shock();
        gd.addToExile(player1.getId(), shock);
        gd.plottedCardIds.add(shock.getId());
        gd.grantExilePlayPermission(shock.getId(), player1.getId(), Duration.UNTIL_END_OF_TURN);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.castFromExile(player1, shock.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, shock.getId(), player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }
}
