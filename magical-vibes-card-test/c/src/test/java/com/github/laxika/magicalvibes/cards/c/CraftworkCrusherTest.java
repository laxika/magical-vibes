package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CraftworkCrusher.class, GrizzlyBears.class, Forest.class})
class CraftworkCrusherTest extends BaseCardTest {

    private static final String DAMAGE = "This creature deals 4 damage to target creature or planeswalker";
    private static final String CADET = "Create a 2/2 colorless Wizard Soldier creature token named Cadet";
    private static final String DRAW = "Draw a card";

    @Test
    @DisplayName("Damage and Cadet modes kill the target creature and create a Cadet")
    void damageAndCadet() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castCrusher();
        chooseModes(DAMAGE, CADET);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        List<Permanent> cadets = findPermanents(player1, "Cadet");
        assertThat(cadets).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, cadets.getFirst())).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cadets.getFirst())).isEqualTo(2);
    }

    @Test
    @DisplayName("Cadet and draw modes create a Cadet and draw a card")
    void cadetAndDraw() {
        harness.setLibrary(player1, List.of(new Forest()));

        castCrusher();
        chooseModes(CADET, DRAW);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Cadet")).hasSize(1);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Damage and draw modes deal 4 damage and draw a card without making a Cadet")
    void damageAndDraw() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest()));

        castCrusher();
        chooseModes(DAMAGE, DRAW);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
        assertThat(findPermanents(player1, "Cadet")).isEmpty();
    }

    @Test
    @DisplayName("The damage mode can't target a player")
    void damageModeCannotTargetPlayer() {
        harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castCrusher();
        chooseModes(DAMAGE, CADET);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castCrusher() {
        harness.castFromHand(player1, new CraftworkCrusher(), "{3}{R}{R}{G}{G}");
        harness.passBothPriorities();
    }

    private void chooseModes(String first, String second) {
        harness.handleListChoice(player1, first);
        harness.handleListChoice(player1, second);
    }
}
