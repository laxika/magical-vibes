package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.Duskwalker;
import com.github.laxika.magicalvibes.cards.g.GoblinSpy;
import com.github.laxika.magicalvibes.cards.s.ShivanZombie;
import com.github.laxika.magicalvibes.cards.y.YawgmothsAgenda;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AndraditeLeech.class, Duskwalker.class, GoblinSpy.class, ShivanZombie.class, YawgmothsAgenda.class})
class AndraditeLeechTest extends BaseCardTest {

    @Test
    @DisplayName("Black spells cast by the controller require an additional black mana")
    void controllerBlackSpellsRequireAdditionalBlackMana() {
        harness.addToBattlefield(player1, new AndraditeLeech());
        harness.setHand(player1, List.of(new Duskwalker()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("The controller can cast a black spell with the additional black mana")
    void controllerBlackSpellsCanPayAdditionalBlackMana() {
        harness.addToBattlefield(player1, new AndraditeLeech());

        harness.castFromHand(player1, new Duskwalker(), "{B}{B}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Nonblack spells cast by the controller are not taxed")
    void controllerNonblackSpellsAreNotTaxed() {
        harness.addToBattlefield(player1, new AndraditeLeech());

        harness.castFromHand(player1, new GoblinSpy(), "{R}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent's black spells are not taxed")
    void opponentBlackSpellsAreNotTaxed() {
        harness.addToBattlefield(player1, new AndraditeLeech());
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new Duskwalker(), "{B}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The activated ability gives this creature +1/+1 until end of turn")
    void activatedAbilityBoostsSelf() {
        Permanent leech = addCreatureReady(player1, new AndraditeLeech());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, leech)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, leech)).isEqualTo(1);
    }

    @Test
    @DisplayName("The activated ability's boost wears off at end of turn")
    void activatedAbilityBoostExpiresAtEndOfTurn() {
        Permanent leech = addCreatureReady(player1, new AndraditeLeech());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(PermanentGrants.powerBoostOf(gd, leech)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, leech)).isZero();
    }

    @Test
    @DisplayName("Multiple Leeches each add one black mana to black spells")
    void multipleLeechesIncreaseCostCumulatively() {
        harness.addToBattlefield(player1, new AndraditeLeech());
        harness.addToBattlefield(player1, new AndraditeLeech());
        harness.setHand(player1, List.of(new Duskwalker()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A Leech does not increase its own cost before entering the battlefield")
    void leechDoesNotTaxItselfOnStack() {
        harness.castFromHand(player1, new AndraditeLeech(), "{2}{B}");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Andradite Leech");
    }

    @Test
    @DisplayName("A summoning-sick Leech can activate repeatedly for one black mana each")
    void summoningSickLeechCanActivateRepeatedly() {
        Permanent leech = harness.addToBattlefieldAndReturn(player1, new AndraditeLeech());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.stack).hasSize(2);
        assertThat(PermanentGrants.powerBoostOf(gd, leech)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, leech)).isZero();

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, leech)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, leech)).isEqualTo(2);
    }

    @Test
    @DisplayName("A multicolored spell that is black costs one more black mana")
    @CardUsed({AndraditeLeech.class, ShivanZombie.class})
    void multicoloredBlackSpellIsTaxed() {
        harness.addToBattlefield(player1, new AndraditeLeech());

        harness.castFromHand(player1, new ShivanZombie(), "{B}{B}{R}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A black noncreature spell costs one more black mana")
    @CardUsed({AndraditeLeech.class, YawgmothsAgenda.class})
    void blackNoncreatureSpellIsTaxed() {
        harness.addToBattlefield(player1, new AndraditeLeech());

        harness.castFromHand(player1, new YawgmothsAgenda(), "{3}{B}{B}{B}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A kicked black spell costs one more black mana on top of its kicker cost")
    @CardUsed({AndraditeLeech.class, Duskwalker.class})
    void kickedBlackSpellIsTaxedOnce() {
        harness.addToBattlefield(player1, new AndraditeLeech());
        harness.setHand(player1, List.of(new Duskwalker()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castKickedCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castKickedCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
