package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.b.BasiliskCollar;
import com.github.laxika.magicalvibes.cards.c.CunningSparkmage;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MagetasBoon;
import com.github.laxika.magicalvibes.cards.r.RhysticCave;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VintaraSnapper.class, RhysticCave.class, MagetasBoon.class, BasiliskCollar.class, CunningSparkmage.class,
        Forest.class})
class VintaraSnapperTest extends BaseCardTest {

    @Test
    @DisplayName("Vintara Snapper has shroud when its controller controls no untapped lands")
    void hasShroudWithNoUntappedLands() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Vintara Snapper loses shroud while its controller controls an untapped land")
    void losesShroudWithUntappedLand() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        harness.addToBattlefield(player1, new RhysticCave());

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Vintara Snapper has shroud when all lands its controller controls are tapped")
    void hasShroudWithOnlyTappedLands() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        Permanent cave = harness.addToBattlefieldAndReturn(player1, new RhysticCave());
        cave.tap();

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Vintara Snapper loses shroud when a controlled land becomes untapped")
    void losesShroudWhenLandBecomesUntapped() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        Permanent cave = harness.addToBattlefieldAndReturn(player1, new RhysticCave());
        cave.tap();

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isTrue();

        cave.untap();

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Vintara Snapper ignores untapped lands controlled by an opponent")
    void ignoresOpponentsUntappedLand() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        harness.addToBattlefield(player2, new RhysticCave());

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Vintara Snapper ignores untapped nonland permanents")
    void ignoresUntappedNonlandPermanents() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        harness.addToBattlefield(player1, new VintaraSnapper());

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isTrue();
    }

    @Test
    void shroudPreventsControllerFromTargeting() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        harness.setHand(player1, List.of(new MagetasBoon()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, snapper.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shroud");
    }

    @Test
    void shroudPreventsOpponentFromTargeting() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player2, new VintaraSnapper());
        harness.setHand(player1, List.of(new MagetasBoon()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, snapper.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shroud");
    }

    @Test
    void gainingShroudBeforeResolutionInvalidatesTarget() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player2, new VintaraSnapper());
        Permanent cave = harness.addToBattlefieldAndReturn(player2, new RhysticCave());
        harness.setHand(player1, List.of(new MagetasBoon()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castEnchantment(player1, 0, snapper.getId());
        cave.tap();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Mageta's Boon");
        harness.assertNotOnBattlefield(player1, "Mageta's Boon");
        harness.assertOnBattlefield(player2, "Vintara Snapper");
    }

    @Test
    void gainingShroudDoesNotRemoveAnAlreadyAttachedAura() {
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        Permanent cave = harness.addToBattlefieldAndReturn(player1, new RhysticCave());
        harness.setHand(player1, List.of(new MagetasBoon()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castEnchantment(player1, 0, snapper.getId());
        harness.passBothPriorities();

        cave.tap();
        harness.runStateBasedActions();

        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isTrue();
        harness.assertOnBattlefield(player1, "Mageta's Boon");
        assertThat(gqs.getEffectivePower(gd, snapper)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, snapper)).isEqualTo(4);
    }

    @Test
    @DisplayName("Tapping the last lands to pay for equip leaves the Snapper a legal target, though it has shroud as equip resolves")
    void tappingLastLandsForEquipKeepsTargetLegal() {
        Permanent collar = harness.addToBattlefieldAndReturn(player1, new BasiliskCollar());
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        tapForestsToPay(2);
        assertThat(gqs.hasKeyword(gd, snapper, Keyword.SHROUD)).isTrue();

        harness.activateAbility(player1, 0, null, snapper.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()).subList(2, 4)).allMatch(Permanent::isTapped);

        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(collar.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Equip attaches to the Snapper when a land is untapped again before it resolves")
    void equipsWhenLandUntapsBeforeResolution() {
        Permanent collar = harness.addToBattlefieldAndReturn(player1, new BasiliskCollar());
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        tapForestsToPay(2);
        harness.activateAbility(player1, 0, null, snapper.getId());

        gd.playerBattlefields.get(player1.getId()).getLast().untap();
        harness.passBothPriorities();

        assertThat(collar.getAttachedTo()).isEqualTo(snapper.getId());
    }

    @Test
    @DisplayName("Lands whose mana was already spent don't make the Snapper a legal target again")
    void spentManaDoesNotLiftShroud() {
        harness.addToBattlefield(player1, new BasiliskCollar());
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        tapForestsToPay(2);
        gd.playerManaPools.get(player1.getId()).clear();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, snapper.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shroud");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()).subList(2, 4)).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("An opponent's lands tapped for mana don't let another player target the Snapper")
    void opponentsTapsDoNotLiftShroud() {
        Permanent sparkmage = harness.addToBattlefieldAndReturn(player2, new CunningSparkmage());
        sparkmage.setSummoningSick(false);
        Permanent snapper = harness.addToBattlefieldAndReturn(player1, new VintaraSnapper());
        harness.addToBattlefield(player1, new Forest());
        harness.tapPermanentToPayFor(player1, 1, ManaPaymentIntent.unspecified());

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, snapper.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shroud");
        assertThat(sparkmage.isTapped()).isFalse();
    }

    private void tapForestsToPay(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        int size = gd.playerBattlefields.get(player1.getId()).size();
        for (int i = size - count; i < size; i++) {
            harness.tapPermanentToPayFor(player1, i, ManaPaymentIntent.unspecified());
        }
    }
}
