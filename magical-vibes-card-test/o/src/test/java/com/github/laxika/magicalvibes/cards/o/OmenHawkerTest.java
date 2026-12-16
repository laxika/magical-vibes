package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KillerWhale;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OmenHawker.class, KillerWhale.class, GrizzlyBears.class})
class OmenHawkerTest extends BaseCardTest {

    @Test
    void addsBlueAndColorlessAbilityOnlyMana() {
        addCreatureReady(player1, new OmenHawker());

        harness.activateAbility(player1, 0, 0, null, null);

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.BLUE)).isZero();
        assertThat(pool.get(ManaColor.COLORLESS)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    void abilityOnlyManaCanPayForAnActivatedAbility() {
        addCreatureReady(player1, new OmenHawker());
        addCreatureReady(player1, new KillerWhale());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Killer Whale"), Keyword.FLYING)).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    void abilityOnlyManaCannotPayForACreatureSpell() {
        addCreatureReady(player1, new OmenHawker());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    void manaAbilityTapsHawkerAndResolvesWithoutUsingTheStack() {
        Permanent hawker = addCreatureReady(player1, new OmenHawker());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(hawker.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    void abilityOnlyBlueManaCannotPayForABlueCreatureSpell() {
        addCreatureReady(player1, new OmenHawker());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new OmenHawker()));
        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new OmenHawker());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    void cannotActivateAgainWhileTapped() {
        addCreatureReady(player1, new OmenHawker());
        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Abilities.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
    }
}
