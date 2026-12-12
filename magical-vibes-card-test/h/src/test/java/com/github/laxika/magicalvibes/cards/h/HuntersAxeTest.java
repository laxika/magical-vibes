package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.d.DireWolfProwler;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({HuntersAxe.class, DireWolfProwler.class})
class HuntersAxeTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +2/+0")
    void equippedCreatureGetsBoost() {
        Permanent creature = addCreatureReady(player1, new DireWolfProwler());
        int power = gqs.getEffectivePower(gd, creature);
        int toughness = gqs.getEffectiveToughness(gd, creature);
        attachAxe(creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(power + 2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(toughness);
    }

    @Test
    @DisplayName("Attacking lets the controller give the equipped creature trample")
    void attackGrantsTrample() {
        Permanent creature = addCreatureReady(player1, new DireWolfProwler());
        attachAxe(creature);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "TRAMPLE");

        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Attacking lets the controller give the equipped creature deathtouch, which wears off at end of turn")
    void attackGrantsDeathtouchUntilEndOfTurn() {
        Permanent creature = addCreatureReady(player1, new DireWolfProwler());
        attachAxe(creature);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "DEATHTOUCH");

        assertThat(gqs.hasKeyword(gd, creature, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("An unequipped creature attacking doesn't trigger the ability")
    void unequippedCreatureDoesNotTrigger() {
        Permanent equipped = addCreatureReady(player1, new DireWolfProwler());
        Permanent other = addCreatureReady(player1, new DireWolfProwler());
        attachAxe(equipped);

        declareAttackers(player1, List.of(1));

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, other, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, other, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Equip {2} attaches it to a creature you control")
    void equipAttaches() {
        Permanent axe = harness.addToBattlefieldAndReturn(player1, new HuntersAxe());
        Permanent creature = addCreatureReady(player1, new DireWolfProwler());
        int power = gqs.getEffectivePower(gd, creature);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(axe.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(power + 2);
    }

    @Test
    @DisplayName("Equip can't target a creature an opponent controls")
    void equipRejectsOpponentCreature() {
        harness.addToBattlefieldAndReturn(player1, new HuntersAxe());
        Permanent opponent = addCreatureReady(player2, new DireWolfProwler());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, opponent.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void attachAxe(Permanent host) {
        Permanent axe = harness.addToBattlefieldAndReturn(player1, new HuntersAxe());
        axe.setAttachedTo(host.getId());
    }
}
