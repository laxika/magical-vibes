package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.DreadshipReef;
import com.github.laxika.magicalvibes.cards.m.Mossdog;
import com.github.laxika.magicalvibes.cards.p.Piracy;
import com.github.laxika.magicalvibes.cards.r.RemoteFarm;
import com.github.laxika.magicalvibes.cards.s.SubterraneanHangar;
import com.github.laxika.magicalvibes.cards.t.TerrainGenerator;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HarvestMage.class, Forest.class, Mossdog.class, TerrainGenerator.class,
        RemoteFarm.class, SubterraneanHangar.class, DreadshipReef.class})
class HarvestMageTest extends BaseCardTest {

    @Test
    @DisplayName("Activating Harvest Mage replaces a land's mana with one chosen color")
    void replacesLandManaWithChosenColor() {
        setupMainPhase();
        addReadyHarvestMage();
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Mossdog");
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.tapPermanent(player1, 1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Harvest Mage's replacement ends at the end of the turn")
    void replacementEndsAtEndOfTurn() {
        setupMainPhase();
        addReadyHarvestMage();
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.tapPermanent(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Harvest Mage lets you choose a different color for each land tap")
    void choosesColorSeparatelyForEachLandTap() {
        setupMainPhase();
        addReadyHarvestMage();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.tapPermanent(player1, 1);
        harness.handleListChoice(player1, "BLUE");
        harness.tapPermanent(player1, 2);
        harness.handleListChoice(player1, "RED");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Harvest Mage replaces an activated land mana ability")
    void replacesActivatedLandManaAbility() {
        setupMainPhase();
        addReadyHarvestMage();
        Permanent land = harness.addToBattlefieldAndReturn(player1, new TerrainGenerator());
        land.untap();
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.activateAbility(player1, 1, 0, null, null);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Harvest Mage does not change an opponent's land mana")
    void doesNotReplaceOpponentsMana() {
        setupMainPhase();
        addReadyHarvestMage();
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.tapPermanent(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @CardUsed(Piracy.class)
    @DisplayName("Harvest Mage replaces the mana of an opponent's land you tap (\"if you tap a land for mana\")")
    void replacesManaOfAnOpponentsLandYouTap() {
        setupMainPhase();
        addReadyHarvestMage();
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.castFromHand(player1, new Piracy(), "{U}{U}");
        harness.passBothPriorities();

        harness.tapForeignLandForMana(player1, forest.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "RED");

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.RED)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Harvest Mage replaces multiple mana with one while preserving costs and sacrifice")
    void replacesAmountAndPreservesOtherEffects() {
        setupMainPhase();
        addReadyHarvestMage();
        Permanent farm = harness.addToBattlefieldAndReturn(player1, new RemoteFarm());
        farm.setCounterCount(CounterType.DEPLETION, 1);
        farm.untap();
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, 0, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        harness.assertInGraveyard(player1, "Remote Farm");
        harness.assertNotOnBattlefield(player1, "Remote Farm");
    }

    @Test
    @DisplayName("Harvest Mage does not waive a storage land's counter removal cost")
    void stillRemovesStorageCounters() {
        setupMainPhase();
        addReadyHarvestMage();
        Permanent hangar = harness.addToBattlefieldAndReturn(player1, new SubterraneanHangar());
        hangar.setCounterCount(CounterType.STORAGE, 3);
        hangar.untap();
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "BLUE");

        assertThat(hangar.getCounterCount(CounterType.STORAGE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Harvest Mage cannot replace a mana production event that produces no mana")
    void emptyStorageLandProducesNoMana() {
        setupMainPhase();
        addReadyHarvestMage();
        Permanent hangar = harness.addToBattlefieldAndReturn(player1, new SubterraneanHangar());
        hangar.untap();
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, 1, null, null);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(hangar.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Harvest Mage leaves mana abilities without a tap cost unchanged")
    void doesNotReplaceManaFromAbilityWithoutTapCost() {
        setupMainPhase();
        addReadyHarvestMage();
        Permanent reef = harness.addToBattlefieldAndReturn(player1, new DreadshipReef());
        reef.setCounterCount(CounterType.STORAGE, 3);
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "BLUE");
        harness.handleListChoice(player1, "BLUE");

        assertThat(reef.getCounterCount(CounterType.STORAGE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    private void setupMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void addReadyHarvestMage() {
        Permanent mage = harness.addToBattlefieldAndReturn(player1, new HarvestMage());
        mage.setSummoningSick(false);
    }
}
