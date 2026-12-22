package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.e.EnormousBaloth;
import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.s.SolarBlast;
import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BaneOfTheLiving.class, BreakOpen.class, EnormousBaloth.class, FugitiveWizard.class, SolarBlast.class,
        SoulSummons.class})
class BaneOfTheLivingTest extends BaseCardTest {

    @Test
    @DisplayName("Turning Bane of the Living face up gives all creatures -X/-X")
    void turnsFaceUpAndWeakensAllCreaturesByPaidX() {
        harness.addToBattlefield(player1, new FugitiveWizard());
        harness.addToBattlefield(player2, new FugitiveWizard());
        Permanent opponentBaloth = harness.addToBattlefieldAndReturn(player2, new EnormousBaloth());
        Permanent bane = castFaceDown();

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bane));
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Fugitive Wizard");
        harness.assertNotOnBattlefield(player2, "Fugitive Wizard");
        assertThat(gqs.getEffectivePower(gd, opponentBaloth)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, opponentBaloth)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, bane)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bane)).isEqualTo(1);
    }

    @Test
    @DisplayName("Bane of the Living's face-up debuff wears off at end of turn")
    void faceUpDebuffWearsOffAtEndOfTurn() {
        Permanent opponentBaloth = harness.addToBattlefieldAndReturn(player2, new EnormousBaloth());
        Permanent bane = castFaceDown();

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bane));
        harness.handleXValueChosen(player1, 1);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, opponentBaloth)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, opponentBaloth)).isEqualTo(6);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, opponentBaloth)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, opponentBaloth)).isEqualTo(7);
    }

    @Test
    @DisplayName("Choosing zero for morph leaves creatures unchanged")
    void zeroXDoesNotWeakenCreatures() {
        Permanent wizard = harness.addToBattlefieldAndReturn(player2, new FugitiveWizard());
        Permanent bane = castFaceDown();

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bane));
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(bane.isFaceDown()).isFalse();
        assertThat(gqs.getEffectivePower(gd, wizard)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, wizard)).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Bane of the Living");
    }

    @Test
    @DisplayName("Bane can die to its own debuff without sparing other creatures")
    void lethalXAlsoKillsBane() {
        harness.addToBattlefield(player2, new FugitiveWizard());
        Permanent baloth = harness.addToBattlefieldAndReturn(player2, new EnormousBaloth());
        Permanent bane = castFaceDown();

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bane));
        harness.handleXValueChosen(player1, 3);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Bane of the Living");
        harness.assertInGraveyard(player2, "Fugitive Wizard");
        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(4);
    }

    @Test
    @DisplayName("Creatures entering after the trigger resolves are not weakened")
    void laterCreaturesAreNotAffected() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player2, new EnormousBaloth());
        Permanent bane = castFaceDown();

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bane));
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        Permanent wizard = harness.addToBattlefieldAndReturn(player2, new FugitiveWizard());
        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, wizard)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, wizard)).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Fugitive Wizard");
    }

    @Test
    @DisplayName("Turned face up by an opponent's Break Open, X is 0 and no creature is weakened")
    @CardUsed({BaneOfTheLiving.class, BreakOpen.class, FugitiveWizard.class})
    void turnedFaceUpByAnEffectUsesZeroForX() {
        Permanent wizard = harness.addToBattlefieldAndReturn(player2, new FugitiveWizard());
        Permanent bane = castFaceDown();

        harness.setHand(player2, List.of(new BreakOpen()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, bane.getId());

        assertThat(bane.isFaceDown()).isFalse();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bane)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bane)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, wizard)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, wizard)).isEqualTo(1);
    }

    @Test
    @DisplayName("The trigger keeps the paid X when Bane of the Living dies in response")
    @CardUsed({BaneOfTheLiving.class, EnormousBaloth.class, SolarBlast.class})
    void triggerKeepsXWhenBaneDiesInResponse() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player2, new EnormousBaloth());
        Permanent bane = castFaceDown();

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bane));
        harness.handleXValueChosen(player1, 2);

        harness.setHand(player2, List.of(new SolarBlast()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player2, 0, bane.getId());

        harness.assertInGraveyard(player1, "Bane of the Living");
        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(7);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(5);
    }

    @Test
    @DisplayName("A manifested Bane can be turned face up for its morph cost with X when its mana cost is payable too")
    @CardUsed({BaneOfTheLiving.class, EnormousBaloth.class, SoulSummons.class})
    void manifestedBaneTurnsFaceUpForMorphCostWithX() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player2, new EnormousBaloth());
        harness.setLibrary(player1, List.of(new BaneOfTheLiving()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();
        Permanent bane = findPermanent(player1, "Bane of the Living");
        assertThat(bane.isManifested()).isTrue();

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bane));
        harness.handleListChoice(player1, "Morph cost");
        harness.handleXValueChosen(player1, 2);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(bane.isFaceDown()).isFalse();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, bane)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bane)).isEqualTo(1);
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new BaneOfTheLiving()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return findPermanent(player1, "Bane of the Living");
    }
}
