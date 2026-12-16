package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FrostpeakYeti.class})
class FrostpeakYetiTest extends BaseCardTest {

    @Test
    @DisplayName("The activated ability requires snow mana")
    void requiresSnowMana() {
        Permanent yeti = addYeti();
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isFalse();
    }

    @Test
    @DisplayName("The activated ability makes Frostpeak Yeti unblockable this turn")
    void abilityMakesSelfUnblockable() {
        Permanent yeti = addYeti();
        addAbilityMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isTrue();
    }

    @Test
    @DisplayName("The unblockable effect wears off at end of turn")
    void unblockableWearsOffAtEndOfTurn() {
        Permanent yeti = addYeti();
        addAbilityMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isFalse();
    }

    @Test
    @DisplayName("Exactly one ordinary mana and one snow mana of any color pay the ability cost")
    void exactPaymentWithNonblueSnowMana() {
        Permanent yeti = addYeti();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        pool.add(ManaColor.RED, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isFalse();
        assertThat(pool.getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isTrue();
    }

    @Test
    @DisplayName("One snow mana cannot also pay the generic part of the ability cost")
    void requiresSeparateManaForGenericCost() {
        Permanent yeti = addYeti();
        gd.playerManaPools.get(player1.getId()).add(ManaColor.BLUE, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isFalse();
    }

    @Test
    @DisplayName("A tapped and summoning-sick Frostpeak Yeti can activate its ability")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent yeti = addYeti();
        yeti.setSummoningSick(true);
        yeti.tap();
        addAbilityMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isTrue();
        assertThat(yeti.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The ability affects only the Frostpeak Yeti that activated it")
    void affectsOnlyItsSource() {
        Permanent yeti = addYeti();
        Permanent otherYeti = harness.addToBattlefieldAndReturn(player1, new FrostpeakYeti());
        addAbilityMana();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, yeti)).isTrue();
        assertThat(gqs.hasCantBeBlocked(gd, otherYeti)).isFalse();
    }

    private Permanent addYeti() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return addCreatureReady(player1, new FrostpeakYeti());
    }

    private void addAbilityMana() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        pool.add(ManaColor.BLUE, 2);
        pool.add(ManaColor.BLUE, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
    }
}
