package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WayOfTheHealer.class, LilianaVess.class, GrizzlyBears.class})
class WayOfTheHealerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 5, creating a Jace token with 5 loyalty")
    void entersEmpowersJaceFive() {
        harness.setHand(player1, List.of(new WayOfTheHealer()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(jaces()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(5));
    }

    @Test
    @DisplayName("Planeswalkers you control gain -2: create a 2/2 Cadet token, then surveil 1")
    void grantedMinusTwoCreatesCadetAndSurveils() {
        Card top = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top));
        harness.addToBattlefield(player1, new WayOfTheHealer());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 5);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(p -> {
                    assertThat(p.getCard().isToken()).isTrue();
                    assertThat(p.getCard().getName()).isEqualTo("Cadet");
                    assertThat(p.getEffectivePower()).isEqualTo(2);
                    assertThat(p.getEffectiveToughness()).isEqualTo(2);
                });
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(top);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(top);
    }

    @Test
    @DisplayName("The granted -2 can't be activated with fewer than 2 loyalty")
    void cannotActivateWithoutEnoughLoyalty() {
        harness.addToBattlefield(player1, new WayOfTheHealer());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An opponent's planeswalkers don't gain the -2")
    void opponentPlaneswalkersDoNotGainAbility() {
        harness.addToBattlefield(player1, new WayOfTheHealer());
        harness.addToBattlefield(player2, new LilianaVess());
        harness.forceActivePlayer(player2);
        Permanent opposing = gd.playerBattlefields.get(player2.getId()).getFirst();
        opposing.setCounterCount(CounterType.LOYALTY, 5);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private List<Permanent> jaces() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }

    private Permanent liliana() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
