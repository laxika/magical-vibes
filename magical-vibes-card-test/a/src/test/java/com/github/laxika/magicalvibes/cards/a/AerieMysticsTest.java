package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ConstrictingTendrils;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.v.ValeronOutlander;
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

@CardUsed({AerieMystics.class, ValeronOutlander.class, ConstrictingTendrils.class, LightningBolt.class})
class AerieMysticsTest extends BaseCardTest {

    @Test
    @DisplayName("Ability grants shroud to creatures you control, not the opponent's")
    void grantsShroudToOwnCreatures() {
        Permanent mystics = addCreatureReady(player1, new AerieMystics());
        Permanent ally = addCreatureReady(player1, new ValeronOutlander());
        Permanent enemy = addCreatureReady(player2, new ValeronOutlander());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, ally, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, enemy, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Shroud wears off at end of turn")
    void shroudWearsOffAtEndOfTurn() {
        Permanent mystics = addCreatureReady(player1, new AerieMystics());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isTrue();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Ability requires {1}{G}{U}")
    void requiresEnoughMana() {
        addCreatureReady(player1, new AerieMystics());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Creatures arriving before resolution gain shroud, creatures arriving afterwards do not")
    void affectsCreaturesPresentAtResolutionOnly() {
        Permanent mystics = harness.addToBattlefieldAndReturn(player1, new AerieMystics());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isFalse();
        Permanent arrivingBeforeResolution = harness.addToBattlefieldAndReturn(player1, new ValeronOutlander());
        harness.passBothPriorities();
        Permanent arrivingAfterResolution = harness.addToBattlefieldAndReturn(player1, new ValeronOutlander());

        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, arrivingBeforeResolution, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, arrivingAfterResolution, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Ability can be activated repeatedly while the source is summoning sick, tapped and shrouded")
    void canActivateWhileSummoningSickTappedAndAlreadyShrouded() {
        Permanent mystics = harness.addToBattlefieldAndReturn(player1, new AerieMystics());
        mystics.tap();
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        Permanent lateCreature = harness.addToBattlefieldAndReturn(player1, new ValeronOutlander());
        assertThat(gqs.hasKeyword(gd, lateCreature, Keyword.SHROUD)).isFalse();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, lateCreature, Keyword.SHROUD)).isTrue();
        assertThat(mystics.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Neither player can target a creature that gained shroud")
    void shroudPreventsBothPlayersFromTargetingProtectedCreature() {
        Permanent mystics = addCreatureReady(player1, new AerieMystics());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.setHand(player1, List.of(new ConstrictingTendrils()));
        harness.setHand(player2, List.of(new ConstrictingTendrils()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, mystics.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, mystics.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Ability still grants shroud when Aerie Mystics dies in response")
    @CardUsed({AerieMystics.class, ValeronOutlander.class, LightningBolt.class})
    void resolvesAfterSourceDies() {
        Permanent mystics = addCreatureReady(player1, new AerieMystics());
        Permanent ally = addCreatureReady(player1, new ValeronOutlander());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, mystics.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Aerie Mystics");
        assertThat(gqs.hasKeyword(gd, ally, Keyword.SHROUD)).isFalse();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, ally, Keyword.SHROUD)).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A spell fails to resolve when its target gains shroud in response")
    void gainingShroudInResponseMakesTargetedSpellFailToResolve() {
        Permanent mystics = addCreatureReady(player1, new AerieMystics());
        int originalPower = gqs.getEffectivePower(gd, mystics);
        harness.setHand(player1, List.of(new ConstrictingTendrils()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castInstant(player1, 0, mystics.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, mystics, Keyword.SHROUD)).isTrue();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, mystics)).isEqualTo(originalPower);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Constricting Tendrils");
    }
}
