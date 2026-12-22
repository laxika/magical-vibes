package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.o.OverwhelmingDenial;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbstruseInterference.class, GrizzlyBears.class, Island.class, OverwhelmingDenial.class})
class AbstruseInterferenceTest extends BaseCardTest {

    @Test
    @DisplayName("Counters the spell and creates an Eldrazi Scion when its controller cannot pay")
    void countersSpellAndCreatesScionWhenControllerCannotPay() {
        castInterference(2);

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertScionCreated();
    }

    @Test
    @DisplayName("Does not counter the spell when its controller pays and still creates an Eldrazi Scion")
    void doesNotCounterWhenControllerPays() {
        castInterference(3);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertScionCreated();
    }

    @Test
    @DisplayName("Cannot target a permanent")
    void cannotTargetPermanent() {
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new AbstruseInterference()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, island.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Declining an affordable payment counters the spell and still creates a Scion")
    void countersSpellWhenControllerDeclinesPayment() {
        castInterference(3);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertScionCreated();
    }

    @Test
    @DisplayName("Does not create a Scion when its sole target leaves the stack before resolution")
    void doesNotCreateScionWhenTargetBecomesIllegal() {
        GrizzlyBears bears = castInterference(2);
        harness.passPriority(player2);
        harness.setHand(player1, List.of(new AbstruseInterference()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(countPermanents(player1, "Eldrazi Scion")).isEqualTo(1);

        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Abstruse Interference");
        harness.assertNotOnBattlefield(player2, "Eldrazi Scion");
        assertThat(countPermanents(player1, "Eldrazi Scion")).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates a Scion without countering a spell that can't be countered")
    void createsScionWhenTargetCannotBeCountered() {
        GrizzlyBears bears = new GrizzlyBears();
        OverwhelmingDenial denial = new OverwhelmingDenial();
        harness.setHand(player1, List.of(bears, denial));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castInstant(player1, 0, bears.getId());
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AbstruseInterference()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player2, 0, denial.getId());

        assertScionCreated();
        harness.assertInGraveyard(player2, "Abstruse Interference");
        harness.assertNotInGraveyard(player1, "Overwhelming Denial");

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Overwhelming Denial");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An Eldrazi Scion can be sacrificed for colorless mana")
    void scionCanBeSacrificedForColorlessMana() {
        castInterference(2);
        harness.passBothPriorities();

        Permanent scion = findPermanent(player2, "Eldrazi Scion");
        int scionIndex = gd.playerBattlefields.get(player2.getId()).indexOf(scion);
        harness.activateAbility(player2, scionIndex, null, null);

        assertThat(countPermanents(player2, "Eldrazi Scion")).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    private GrizzlyBears castInterference(int bearsMana) {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, bearsMana);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AbstruseInterference()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castInstant(player2, 0, bears.getId());
        return bears;
    }

    private void assertScionCreated() {
        assertThat(countPermanents(player2, "Eldrazi Scion")).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Eldrazi Scion");
        Permanent scion = findPermanent(player2, "Eldrazi Scion");
        assertThat(scion.getCard().getColor()).isNull();
        assertThat(scion.getCard().getSubtypes()).containsExactly(CardSubtype.ELDRAZI, CardSubtype.SCION);
        assertThat(gqs.getEffectivePower(gd, scion)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, scion)).isEqualTo(1);
    }
}
