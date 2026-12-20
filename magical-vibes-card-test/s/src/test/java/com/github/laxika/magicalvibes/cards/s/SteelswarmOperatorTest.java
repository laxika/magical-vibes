package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.c.CopperMyr;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IcyManipulator;
import com.github.laxika.magicalvibes.cards.t.TemporalAdept;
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

@CardUsed({SteelswarmOperator.class, CopperMyr.class, IcyManipulator.class, GrizzlyBears.class, TemporalAdept.class,
        ScrapworkMutt.class})
class SteelswarmOperatorTest extends BaseCardTest {

    @Test
    void firstAbilityAddsArtifactSpellOnlyMana() {
        addReadyOperator();

        harness.activateAbility(player1, 0, 0, null, null);

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpellsOnly.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    void firstAbilityManaCastsArtifactButCannotPayArtifactAbility() {
        addReadyOperator();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new CopperMyr()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactSpellsOnly.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    void firstAbilityManaCannotPayArtifactAbility() {
        addReadyOperator();
        addReadyIcyManipulator();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    void secondAbilityManaPaysArtifactAbility() {
        addReadyOperator();
        addReadyIcyManipulator();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.activateAbility(player1, 1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    void secondAbilityManaCannotCastArtifactSpell() {
        addReadyOperator();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new CopperMyr()));

        harness.activateAbility(player1, 0, 1, null, null);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isEqualTo(2);
    }

    @Test
    void firstAbilityManaCannotCastNonartifactSpell() {
        addReadyOperator();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactSpellsOnly.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    void secondAbilityManaCannotCastNonartifactSpell() {
        addReadyOperator();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isEqualTo(2);
    }

    @Test
    void bothAbilitiesRequireAnUntappedSource() {
        Permanent operator = addCreatureReady(player1, new SteelswarmOperator());
        operator.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactSpellsOnly.class::isInstance, ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    void bothAbilitiesCannotBeActivatedWhileSummoningSick() {
        harness.addToBattlefield(player1, new SteelswarmOperator());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactSpellsOnly.class::isInstance, ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    void firstAbilityManaPaysColoredArtifactSpellCostImmediately() {
        Permanent operator = addCreatureReady(player1, new SteelswarmOperator());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new SteelswarmOperator()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(operator.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactSpellsOnly.class::isInstance, ManaColor.BLUE)).isZero();
    }

    @Test
    void secondAbilityManaCannotPayNonartifactAbility() {
        addReadyOperator();
        Permanent adept = addCreatureReady(player1, new TemporalAdept());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(adept.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Second ability's mana pays the unearth cost of an artifact card in the graveyard")
    void secondAbilityManaPaysArtifactCardAbilityInGraveyard() {
        addReadyOperator();
        harness.setGraveyard(player1, List.of(new ScrapworkMutt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Scrapwork Mutt");
        assertThat(findPermanent(player1, "Scrapwork Mutt")).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
    }

    private void addReadyOperator() {
        addCreatureReady(player1, new SteelswarmOperator());
    }

    private void addReadyIcyManipulator() {
        addCreatureReady(player1, new IcyManipulator());
    }
}
