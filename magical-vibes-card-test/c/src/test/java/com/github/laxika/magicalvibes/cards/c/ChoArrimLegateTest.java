package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.v.Vendetta;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChoArrimLegate.class, Plains.class, Swamp.class, Vendetta.class})
class ChoArrimLegateTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast for free when an opponent controls a Swamp and you control a Plains")
    void castsForAlternateCost() {
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player2, new Swamp());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player1, List.of(new ChoArrimLegate()));

        harness.castWithAlternateCost(player1, 0, (UUID) null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Cho-Arrim Legate");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("Cannot use the alternate cost without an opponent-controlled Swamp")
    void alternateCostRequiresOpponentSwamp() {
        harness.addToBattlefield(player1, new Plains());
        harness.setHand(player1, List.of(new ChoArrimLegate()));

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, (UUID) null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot use the alternate cost when only the caster controls a Swamp")
    void alternateCostDoesNotUseCasterSwamp() {
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Swamp());
        harness.setHand(player1, List.of(new ChoArrimLegate()));

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, (UUID) null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot use the alternate cost without a controller-controlled Plains")
    void alternateCostRequiresControllerPlains() {
        harness.addToBattlefield(player2, new Swamp());
        harness.setHand(player1, List.of(new ChoArrimLegate()));

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, (UUID) null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Has protection from black")
    void hasProtectionFromBlack() {
        Permanent legate = harness.addToBattlefieldAndReturn(player1, new ChoArrimLegate());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, legate, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, legate, CardColor.RED)).isFalse();
    }

    @Test
    @DisplayName("Can be cast normally for its mana cost")
    void castsNormally() {
        harness.castFromHand(player1, new ChoArrimLegate(), "{2}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Cho-Arrim Legate");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void castsForFreeWithNoManaEvenWhenQualifyingLandsAreTapped() {
        harness.addToBattlefieldAndReturn(player1, new Plains()).tap();
        harness.addToBattlefieldAndReturn(player2, new Swamp()).tap();
        harness.setHand(player1, List.of(new ChoArrimLegate()));

        harness.castWithAlternateCost(player1, 0, (UUID) null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Cho-Arrim Legate");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void alternateCostDoesNotUseOpponentPlains() {
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new Swamp());
        harness.setHand(player1, List.of(new ChoArrimLegate()));

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, (UUID) null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void alternateCostDoesNotGrantFlash() {
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player2, new Swamp());
        harness.setHand(player1, List.of(new ChoArrimLegate()));
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, (UUID) null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void protectionPreventsTargetingByBlackSpells() {
        Permanent legate = harness.addToBattlefieldAndReturn(player2, new ChoArrimLegate());
        harness.setHand(player1, List.of(new Vendetta()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, legate.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Cho-Arrim Legate");
        assertThat(gd.stack).isEmpty();
    }
}
