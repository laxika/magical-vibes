package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.c.CourserOfKruphix;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GladeOfThePumpSpells.class, GrizzlyBears.class, CrucibleOfWorlds.class, CourserOfKruphix.class})
class GladeOfThePumpSpellsTest extends BaseCardTest {

    @Test
    @DisplayName("Playing it from the hand pays its mana cost and pumps the chosen creature")
    void playingItPaysItsAdditionalLandCostAndPumpsAChosenCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GladeOfThePumpSpells()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.playLand(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.getTotal()).isZero();
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Can't be played from the hand without the mana for its cost")
    void cannotPlayItWithoutItsManaCost() {
        harness.setHand(player1, List.of(new GladeOfThePumpSpells()));

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Taps for two green mana")
    void tapsForTwoGreenMana() {
        Permanent glade = harness.addToBattlefieldAndReturn(player1, new GladeOfThePumpSpells());
        glade.setSummoningSick(false);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        assertThat(glade.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Its entering trigger may target no creature")
    void canDeclineToTargetAnAvailableCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GladeOfThePumpSpells()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.playLand(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Glade of the Pump Spells");
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Can pump an opponent's creature until end of turn")
    void canPumpOpponentsCreatureAndBothBonusesExpire() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GladeOfThePumpSpells()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.playLand(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Playing it from a graveyard still needs the mana for its cost")
    void playingFromGraveyardStillRequiresMana() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        harness.setGraveyard(player1, List.of(new GladeOfThePumpSpells()));

        assertThatThrownBy(() -> harness.playLandFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Glade of the Pump Spells");
        harness.assertNotOnBattlefield(player1, "Glade of the Pump Spells");
    }

    @Test
    @DisplayName("Playing it from a graveyard pays its mana cost")
    void playingFromGraveyardConsumesMana() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new GladeOfThePumpSpells()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.playLandFromGraveyard(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Glade of the Pump Spells");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Generic mana can't pay the green mana its cost needs")
    void genericManaCannotReplaceTheRequiredGreenMana() {
        harness.setHand(player1, List.of(new GladeOfThePumpSpells()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Glade of the Pump Spells");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("A graveyard Glade is offered only with the mana its cost needs, as its play agrees")
    void graveyardLandListAsksForItsManaCost() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        harness.setGraveyard(player1, List.of(new GladeOfThePumpSpells()));

        assertThat(harness.publishedGameState(player1).playableGraveyardLandIndices()).isEmpty();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThat(harness.publishedGameState(player1).playableGraveyardLandIndices()).containsExactly(0);
    }

    @Test
    @DisplayName("Playing it from exile is offered only with the mana its cost needs, and pays it")
    void playingFromExilePaysItsManaCost() {
        GladeOfThePumpSpells glade = new GladeOfThePumpSpells();
        harness.setExile(player1, List.of(glade));
        gd.grantExilePlayPermission(glade.getId(), player1.getId(), Duration.PERMANENT);

        assertThat(harness.publishedGameState(player1).playableExileCards()).isEmpty();
        assertThatThrownBy(() -> harness.castFromExile(player1, glade.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertNotOnBattlefield(player1, "Glade of the Pump Spells");

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .anyMatch(view -> view.id().equals(glade.getId()));
        harness.castFromExile(player1, glade.getId());

        harness.assertOnBattlefield(player1, "Glade of the Pump Spells");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Playing it from the top of the library is offered only with the mana its cost needs, and pays it")
    void playingFromLibraryTopPaysItsManaCost() {
        harness.addToBattlefield(player1, new CourserOfKruphix());
        harness.setLibrary(player1, List.of(new GladeOfThePumpSpells()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThat(harness.publishedGameState(player1).playableLibraryTopCards()).isEmpty();
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        harness.assertNotOnBattlefield(player1, "Glade of the Pump Spells");

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThat(harness.publishedGameState(player1).playableLibraryTopCards()).hasSize(1);
        harness.castFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Glade of the Pump Spells");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
