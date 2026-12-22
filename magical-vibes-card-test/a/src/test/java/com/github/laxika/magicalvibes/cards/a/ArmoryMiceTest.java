package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HopefulVigil;
import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.cards.t.TorchTheTower;
import com.github.laxika.magicalvibes.cards.t.TwistedFealty;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmoryMice.class, Forest.class, GrizzlyBears.class, HopefulVigil.class, SoulSummons.class,
        TorchTheTower.class, TwistedFealty.class})
class ArmoryMiceTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +0/+2 after two nonland permanents enter under your control this turn")
    void getsToughnessBoostAfterTwoNonlandPermanentsEnter() {
        Permanent mice = castArmoryMice();

        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(1);

        castGrizzlyBears();

        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);
    }

    @Test
    @DisplayName("Does not count lands toward celebration")
    void doesNotCountLands() {
        Permanent mice = castArmoryMice();
        harness.enterBattlefieldAndReturn(player1, new Forest());

        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(1);
    }

    @Test
    @DisplayName("Celebration ends when the turn changes")
    void celebrationEndsAtTurnChange() {
        Permanent mice = castArmoryMice();
        castGrizzlyBears();

        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);

        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(1);
    }

    @Test
    @DisplayName("Opponent's nonland entries do not enable celebration")
    void doesNotCountOpponentEntries() {
        Permanent mice = castArmoryMice();

        harness.enterBattlefieldAndReturn(player2, new ArmoryMice());
        harness.enterBattlefieldAndReturn(player2, new ArmoryMice());

        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counts entries before Armory Mice arrives and includes its own entry")
    void countsEarlierEntriesAndItsOwnEntry() {
        harness.enterBattlefieldAndReturn(player1, new ArmoryMice());

        Permanent mice = castArmoryMice();

        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);
    }

    @Test
    @DisplayName("More than two entries do not increase the celebration bonus")
    void bonusDoesNotScaleWithAdditionalEntries() {
        Permanent mice = castArmoryMice();
        harness.enterBattlefieldAndReturn(player1, new ArmoryMice());
        harness.enterBattlefieldAndReturn(player1, new ArmoryMice());

        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);
    }

    @Test
    @DisplayName("A permanent that entered this turn still counts after it leaves the battlefield")
    void countsEntryThatLeftTheBattlefield() {
        Permanent earlier = harness.enterBattlefieldAndReturn(player1, new ArmoryMice());
        castTorchTheTower(earlier);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(earlier);

        Permanent mice = castArmoryMice();

        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);
    }

    @Test
    @DisplayName("The toughness bonus lets it survive 2 damage")
    void survivesTwoDamageWhileCelebrating() {
        Permanent mice = castArmoryMice();
        castGrizzlyBears();

        castTorchTheTower(mice);

        assertThat(mice.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(mice);
    }

    @Test
    @DisplayName("A created token counts as a nonland permanent entering")
    void countsTokens() {
        Permanent mice = harness.addToBattlefieldAndReturn(player1, new ArmoryMice());
        harness.castFromHand(player1, new HopefulVigil(), "{1}{W}");
        harness.passBothPriorities();
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(1);

        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Knight")).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);
    }

    @Test
    @DisplayName("A land card manifested face down counts, because it entered as a nonland creature")
    void countsManifestedLandCard() {
        Permanent mice = castArmoryMice();
        harness.setLibrary(player1, List.of(new Forest()));

        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isFaceDown).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);
    }

    @Test
    @DisplayName("After changing control, it counts the entries under its new controller's control")
    void usesNewControllersEntries() {
        Permanent mice = harness.addToBattlefieldAndReturn(player2, new ArmoryMice());
        harness.enterBattlefieldAndReturn(player1, new ArmoryMice());
        harness.enterBattlefieldAndReturn(player1, new ArmoryMice());
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(1);

        harness.setHand(player1, List.of(new TwistedFealty()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, List.of(mice.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(mice);
        assertThat(gqs.getEffectivePower(gd, mice)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mice)).isEqualTo(3);
    }

    private Permanent castArmoryMice() {
        harness.castFromHand(player1, new ArmoryMice(), "{1}{W}");
        harness.passBothPriorities();
        return findPermanent(player1, "Armory Mice");
    }

    private void castGrizzlyBears() {
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
    }

    private void castTorchTheTower(Permanent target) {
        harness.setHand(player1, List.of(new TorchTheTower()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
