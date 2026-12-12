package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HexhavenBattalion.class, Forest.class, Plains.class, GrizzlyBears.class})
class HexhavenBattalionTest extends BaseCardTest {

    @Test
    @DisplayName("Creates three 2/2 Wizard Soldier Cadet tokens and a Jace token with 2 loyalty")
    void createsCadetsAndEmpowersJace() {
        castBattalion();

        List<Permanent> cadets = tokensNamed("Cadet");
        assertThat(cadets).hasSize(3).allSatisfy(c -> {
            assertThat(gqs.getEffectivePower(gd, c)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, c)).isEqualTo(2);
            assertThat(c.getCard().getSubtypes()).contains(CardSubtype.WIZARD, CardSubtype.SOLDIER);
            assertThat(c.getCard().getColor()).isNull();
        });
        List<Permanent> jaces = tokensNamed("Jace");
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("A second cast empowers the existing Jace token instead of creating another")
    void secondCastEmpowersExistingJace() {
        castBattalion();
        castBattalion();

        assertThat(tokensNamed("Cadet")).hasSize(6);
        List<Permanent> jaces = tokensNamed("Jace");
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Basic landcycling discards the card and puts a basic land into hand")
    void basicLandcycling() {
        harness.setHand(player1, List.of(new HexhavenBattalion()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setLibrary(player1, List.of(new Plains(), new GrizzlyBears()));

        harness.activateHandAbility(player1, 0, null);
        harness.assertInGraveyard(player1, "Hexhaven Battalion");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Plains");
        assertThat(tokensNamed("Cadet")).isEmpty();
        assertThat(tokensNamed("Jace")).isEmpty();
    }

    private void castBattalion() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new HexhavenBattalion()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }

    private List<Permanent> tokensNamed(String name) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && name.equals(p.getCard().getName()))
                .toList();
    }
}
