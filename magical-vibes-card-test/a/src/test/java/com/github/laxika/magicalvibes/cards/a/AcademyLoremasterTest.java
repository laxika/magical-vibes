package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.s.SpiritOfTheLabyrinth;
import com.github.laxika.magicalvibes.cards.y.YavimayaIconoclast;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AcademyLoremaster.class, YavimayaIconoclast.class})
class AcademyLoremasterTest extends BaseCardTest {

    private void advanceToDraw(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        gd.turnNumber = 2;
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.DRAW);
    }

    @Test
    @DisplayName("The draw-step player may draw an extra card and their spells cost {2} more this turn")
    void acceptingExtraDrawTaxesDrawStepPlayersSpells() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        int handBefore = gd.playerHands.get(player2.getId()).size();

        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 2);

        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new YavimayaIconoclast()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Declining the extra draw does not tax spells")
    void decliningExtraDrawDoesNotTaxSpells() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        int handBefore = gd.playerHands.get(player2.getId()).size();

        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 1);

        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new YavimayaIconoclast()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The controller is also taxed when they accept their own extra draw")
    void acceptingOwnExtraDrawTaxesControllerSpells() {
        harness.addToBattlefield(player1, new AcademyLoremaster());

        advanceToDraw(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new YavimayaIconoclast()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Accepting the draw requires two additional mana for every spell")
    void acceptedDrawRequiresAdditionalManaForEachSpell() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new YavimayaIconoclast(), new YavimayaIconoclast()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Accepting two Loremaster draws adds both spell taxes")
    void multipleAcceptedDrawsStackTheirTaxes() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        harness.addToBattlefield(player2, new AcademyLoremaster());
        int handBefore = gd.playerHands.get(player2.getId()).size();
        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 3);

        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new YavimayaIconoclast()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castCreature(player2, 0);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(SpiritOfTheLabyrinth.class)
    @DisplayName("A player who can't draw another card this turn isn't offered the draw and their spells aren't taxed")
    void prohibitedDrawCannotBeChosen() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        harness.addToBattlefield(player1, new SpiritOfTheLabyrinth());
        int handBefore = gd.playerHands.get(player2.getId()).size();

        advanceToDraw(player2);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 1);

        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new YavimayaIconoclast()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player2, 0);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(ArgivianPhalanx.class)
    @DisplayName("Affinity reduces the added {2} as well as the spell's own generic cost")
    void costReductionAppliesAfterTheTax() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        for (int i = 0; i < 7; i++) {
            harness.addToBattlefield(player2, new YavimayaIconoclast());
        }
        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new ArgivianPhalanx()));
        harness.addMana(player2, ManaColor.WHITE, 1);

        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed(Omniscience.class)
    @DisplayName("A spell cast without paying its mana cost still costs {2}")
    void freeSpellStillPaysTheTax() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        harness.addToBattlefield(player2, new Omniscience());
        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new YavimayaIconoclast()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed(Opt.class)
    @DisplayName("Another player's spells aren't taxed when the draw-step player accepts the draw")
    void acceptedDrawDoesNotTaxOtherPlayers() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.setHand(player1, List.of(new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The spell tax expires at the end of the turn")
    void taxExpiresAtEndOfTurn() {
        harness.addToBattlefield(player1, new AcademyLoremaster());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        advanceToDraw(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.DRAW);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player2, TurnStep.DRAW);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new YavimayaIconoclast()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player2, 0);
        assertThat(gd.stack).hasSize(1);
    }
}
