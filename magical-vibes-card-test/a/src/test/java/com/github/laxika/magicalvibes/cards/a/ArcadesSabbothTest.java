package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DurkwoodBoars;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcadesSabboth.class, DurkwoodBoars.class})
class ArcadesSabbothTest extends BaseCardTest {

    @Test
    @DisplayName("Untapped creatures you control that are not attacking get +0/+2")
    void boostsUntappedNonattackingCreaturesYouControl() {
        Permanent arcades = addCreatureReady(player1, new ArcadesSabboth());
        Permanent boars = harness.addToBattlefieldAndReturn(player1, new DurkwoodBoars());

        assertThat(gqs.getEffectiveToughness(gd, arcades)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(6);
    }

    @Test
    @DisplayName("The static bonus is removed while a creature is tapped or attacking")
    void staticBonusFollowsTapAndAttackState() {
        addCreatureReady(player1, new ArcadesSabboth());
        Permanent boars = harness.addToBattlefieldAndReturn(player1, new DurkwoodBoars());

        boars.tap();
        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(4);

        boars.untap();
        boars.setAttacking(true);
        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(4);
    }

    @Test
    @DisplayName("The static bonus does not affect an opponent's creature")
    void doesNotBoostOpponentCreature() {
        addCreatureReady(player1, new ArcadesSabboth());
        Permanent boars = harness.addToBattlefieldAndReturn(player2, new DurkwoodBoars());

        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(4);
    }

    @Test
    @DisplayName("Tapped Arcades still boosts other untapped creatures")
    void tappedSourceStillBoostsOtherCreatures() {
        Permanent arcades = addCreatureReady(player1, new ArcadesSabboth());
        Permanent boars = harness.addToBattlefieldAndReturn(player1, new DurkwoodBoars());

        arcades.tap();

        assertThat(gqs.getEffectiveToughness(gd, arcades)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(6);

        arcades.untap();
        assertThat(gqs.getEffectiveToughness(gd, arcades)).isEqualTo(9);
    }

    @Test
    @DisplayName("Untapped blocking creatures retain the bonus")
    void boostsUntappedBlockers() {
        addCreatureReady(player1, new ArcadesSabboth());
        Permanent boars = harness.addToBattlefieldAndReturn(player1, new DurkwoodBoars());

        boars.setBlocking(true);

        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(6);
    }

    @Test
    @DisplayName("Arcades does not demand payment during an opponent's upkeep")
    void doesNotTriggerDuringOpponentUpkeep() {
        addCreatureReady(player1, new ArcadesSabboth());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Arcades Sabboth");
    }

    @Test
    @DisplayName("Repeated activations work while tapped and boost only Arcades")
    void repeatedActivationsWhileTapped() {
        Permanent arcades = addCreatureReady(player1, new ArcadesSabboth());
        Permanent boars = harness.addToBattlefieldAndReturn(player1, new DurkwoodBoars());
        arcades.tap();
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, arcades)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(6);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Paying {G}{W}{U} during upkeep keeps Arcades Sabboth on the battlefield")
    void payingUpkeepCostKeepsArcadesSabboth() {
        giveManaSource(player1);
        giveManaSource(player2);
        addCreatureReady(player1, new ArcadesSabboth());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(countPermanents(player1, "Arcades Sabboth")).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Declining the upkeep payment sacrifices Arcades Sabboth")
    void decliningUpkeepCostSacrificesArcadesSabboth() {
        giveManaSource(player1);
        giveManaSource(player2);
        addCreatureReady(player1, new ArcadesSabboth());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(countPermanents(player1, "Arcades Sabboth")).isZero();
    }

    @Test
    @DisplayName("Three mana of the wrong colors cannot pay the upkeep cost")
    void wrongColorsCannotPayUpkeepCost() {
        giveManaSource(player1);
        giveManaSource(player2);
        addCreatureReady(player1, new ArcadesSabboth());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Arcades Sabboth");
        harness.assertInGraveyard(player1, "Arcades Sabboth");
    }

    @Test
    @DisplayName("Without any way to pay, Arcades is sacrificed and its static bonus ends")
    void unpayableUpkeepSacrificesArcadesAndEndsBonus() {
        addCreatureReady(player1, new ArcadesSabboth());
        Permanent boars = harness.addToBattlefieldAndReturn(player1, new DurkwoodBoars());

        advanceToUpkeep(player1);
        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(6);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Arcades Sabboth");
        harness.assertOnBattlefield(player1, "Durkwood Boars");
        assertThat(gqs.getEffectiveToughness(gd, boars)).isEqualTo(4);
    }

    @Test
    @DisplayName("{W} gives Arcades Sabboth +0/+1 until end of turn")
    void activatedAbilityBoostsUntilEndOfTurn() {
        Permanent arcades = addCreatureReady(player1, new ArcadesSabboth());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, arcades)).isEqualTo(10);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, arcades)).isEqualTo(9);
    }
}
