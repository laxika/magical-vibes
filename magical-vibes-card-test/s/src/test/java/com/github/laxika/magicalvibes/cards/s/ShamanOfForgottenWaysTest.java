package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ShamanOfForgottenWays.class, GrizzlyBears.class})
class ShamanOfForgottenWaysTest extends BaseCardTest {

    @Test
    @DisplayName("The first ability adds two creature-spell-only mana in any combination of colors")
    void addsTwoCreatureSpellOnlyMana() {
        Permanent shaman = addReadyShaman();

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.GREEN)).isZero();
        assertThat(pool.get(ManaColor.BLUE)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(shaman.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The formidable ability cannot be activated below total power eight")
    void formidableAbilityRequiresTotalPowerEight() {
        addReadyShaman();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 9);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The formidable ability sets each life total to that player's creature count")
    void formidableAbilitySetsLifeTotalsToCreatureCounts() {
        addReadyShaman();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 9);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(1);
    }

    private Permanent addReadyShaman() {
        return addCreatureReady(player1, new ShamanOfForgottenWays());
    }

    @Test
    void generatedManaCanPayForCreatureSpell() {
        addReadyShaman();
        harness.setHand(player1, List.of(new ShamanOfForgottenWays()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "BLUE");
        assertThat(gd.stack).isEmpty();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(ManaRestriction.CreatureSpells.class::isInstance)).isZero();
    }

    @Test
    void generatedManaCannotPayForFormidableActivation() {
        addReadyShaman();
        addReadyShaman();
        addReadyShaman();
        addReadyShaman();
        harness.addMana(player1, ManaColor.COLORLESS, 9);

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "GREEN");

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void formidableCountsCreaturesAtResolutionWithoutRecheckingPower() {
        Permanent shaman = addReadyShaman();
        addReadyShaman();
        addReadyShaman();
        addReadyShaman();
        harness.addToBattlefield(player2, new ShamanOfForgottenWays());
        harness.addMana(player1, ManaColor.COLORLESS, 9);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setLife(player1, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        assertThat(shaman.isTapped()).isTrue();
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, shaman));
        harness.addToBattlefield(player2, new ShamanOfForgottenWays());
        harness.passBothPriorities();

        harness.assertLife(player1, 3);
        harness.assertLife(player2, 2);
    }

    @Test
    void formidableSetsPlayerWithNoCreaturesToZeroLife() {
        addReadyShaman();
        addReadyShaman();
        addReadyShaman();
        addReadyShaman();
        harness.addMana(player1, ManaColor.COLORLESS, 9);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 4);
        harness.assertLife(player2, 0);
        assertThat(gd.status).isEqualTo(com.github.laxika.magicalvibes.model.GameStatus.FINISHED);
    }
}
