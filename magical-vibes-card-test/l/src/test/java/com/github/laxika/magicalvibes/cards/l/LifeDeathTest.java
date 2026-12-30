package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.g.GaeasSkyfolk;
import com.github.laxika.magicalvibes.cards.y.YavimayaCoast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GrafdiggersCage.class, GrizzlyBears.class, LifeDeath.class, GaeasSkyfolk.class, YavimayaCoast.class})
class LifeDeathTest extends BaseCardTest {

    @Test
    void lifeAnimatesOnlyYourLandsAsOneOneCreaturesUntilEndOfTurn() {
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new YavimayaCoast());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player1, new YavimayaCoast());
        Permanent opposingLand = harness.addToBattlefieldAndReturn(player2, new YavimayaCoast());
        Permanent skyfolk = harness.addToBattlefieldAndReturn(player1, new GaeasSkyfolk());

        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();

        for (Permanent land : List.of(firstLand, secondLand)) {
            assertThat(gqs.isLand(gd, land)).isTrue();
            assertThat(gqs.isCreature(gd, land)).isTrue();
            assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(1);
        }
        assertThat(gqs.isLand(gd, opposingLand)).isTrue();
        assertThat(gqs.isCreature(gd, opposingLand)).isFalse();
        assertThat(gqs.isCreature(gd, skyfolk)).isTrue();
        assertThat(gqs.getEffectivePower(gd, skyfolk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, skyfolk)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        for (Permanent land : List.of(firstLand, secondLand)) {
            assertThat(gqs.isLand(gd, land)).isTrue();
            assertThat(gqs.isCreature(gd, land)).isFalse();
        }
    }

    @Test
    void deathReturnsYourTargetCreatureAndLosesItsManaValue() {
        Card creature = new GaeasSkyfolk();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 1, creature.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(creature.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(creature.getId()));
        harness.assertLife(player1, 18);
    }

    @Test
    void deathCannotTargetANonCreatureCard() {
        Card land = new YavimayaCoast();
        harness.setGraveyard(player1, List.of(land));
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void deathCannotTargetACreatureInAnOpponentsGraveyard() {
        Card creature = new GaeasSkyfolk();
        harness.setGraveyard(player2, List.of(creature));
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void lifeAffectsLandsPresentAtResolutionButNotLandsEnteringAfterward() {
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());

        Permanent landBeforeResolution = harness.addToBattlefieldAndReturn(player1, new YavimayaCoast());
        harness.passBothPriorities();
        Permanent landAfterResolution = harness.addToBattlefieldAndReturn(player1, new YavimayaCoast());

        assertThat(gqs.isCreature(gd, landBeforeResolution)).isTrue();
        assertThat(gqs.getEffectivePower(gd, landBeforeResolution)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, landBeforeResolution)).isEqualTo(1);
        assertThat(gqs.isLand(gd, landAfterResolution)).isTrue();
        assertThat(gqs.isCreature(gd, landAfterResolution)).isFalse();
    }

    @Test
    void lifeCanResolveWithoutAnyLandsOrGraveyardTargets() {
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Life // Death");
        harness.assertLife(player1, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void deathDoesNotLoseLifeWhenItsTargetLeavesTheGraveyard() {
        Card creature = new GaeasSkyfolk();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castSorcery(player1, 0, 1, creature.getId());

        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Gaea's Skyfolk");
        harness.assertLife(player1, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void deathReturnsOnlyTheChosenCreature() {
        Card chosen = new GaeasSkyfolk();
        Card other = new GaeasSkyfolk();
        harness.setGraveyard(player1, List.of(chosen, other));
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 1, chosen.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(chosen.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(other.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(other.getId()));
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("If the card can't enter the battlefield, you still lose life equal to its mana value (CR 101.3)")
    void deathLosesLifeThoughTheCardCannotEnter() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new LifeDeath()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player1, 0, 1, creature.getId());

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature);
        harness.assertLife(player1, 18);
    }
}
