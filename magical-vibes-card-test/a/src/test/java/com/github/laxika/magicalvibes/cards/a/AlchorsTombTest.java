package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BarbaryApes;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlchorsTomb.class, BarbaryApes.class})
class AlchorsTombTest extends BaseCardTest {

    @Test
    @DisplayName("The target becomes only the chosen color and stays that color after the turn ends")
    void targetBecomesOneChosenColorIndefinitely() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AlchorsTomb());
        Permanent apes = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, apes.getId());
        assertThat(tomb.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.RED);

        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));
        apes.resetModifiers();

        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("Cannot target a permanent an opponent controls")
    void canTargetOnlyAPermanentYouControl() {
        harness.addToBattlefield(player1, new AlchorsTomb());
        Permanent opponentApes = harness.addToBattlefieldAndReturn(player2, new BarbaryApes());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, opponentApes.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can target itself, a colorless noncreature permanent")
    void canTargetANoncreaturePermanentYouControl() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AlchorsTomb());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, tomb.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gqs.getEffectiveColors(gd, tomb)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("A later activation replaces the color chosen for an earlier one")
    void laterActivationReplacesThePreviouslyChosenColor() {
        harness.addToBattlefield(player1, new AlchorsTomb());
        harness.addToBattlefield(player1, new AlchorsTomb());
        Permanent apes = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, null, apes.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        harness.activateAbility(player1, 1, 0, null, apes.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WHITE");

        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.WHITE);
        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));
        apes.resetModifiers();
        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.WHITE);
    }

    @Test
    @DisplayName("Cannot target a permanent spell on the stack")
    void cannotTargetAPermanentSpellOnTheStack() {
        harness.addToBattlefield(player1, new AlchorsTomb());
        BarbaryApes apes = new BarbaryApes();
        harness.castFromHand(player1, apes, "{1}{G}");
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, apes.getId(), Zone.STACK))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A target that changes controllers before resolution is illegal and keeps its color")
    void targetThatChangesControllersBeforeResolutionIsNotRecolored() {
        harness.addToBattlefield(player1, new AlchorsTomb());
        Permanent apes = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, apes.getId());

        gd.playerBattlefields.get(player1.getId()).remove(apes);
        gd.playerBattlefields.get(player2.getId()).add(apes);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("The target keeps the chosen color after Alchor's Tomb leaves the battlefield")
    void chosenColorOutlastsTheSource() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AlchorsTomb());
        Permanent apes = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, apes.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLACK");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, tomb));

        harness.assertInGraveyard(player1, "Alchor's Tomb");
        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.BLACK);
    }

    @Test
    @DisplayName("The ability still resolves when Alchor's Tomb leaves the battlefield in response")
    void resolvesAfterTheSourceLeft() {
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, new AlchorsTomb());
        Permanent apes = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, apes.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, tomb));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("Colorless is not a color that can be chosen")
    void colorlessCannotBeChosen() {
        harness.addToBattlefield(player1, new AlchorsTomb());
        Permanent apes = harness.addToBattlefieldAndReturn(player1, new BarbaryApes());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, apes.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleListChoice(player1, "COLORLESS"))
                .isInstanceOf(RuntimeException.class);
        assertThat(gqs.getEffectiveColors(gd, apes)).containsExactly(CardColor.GREEN);
    }
}
