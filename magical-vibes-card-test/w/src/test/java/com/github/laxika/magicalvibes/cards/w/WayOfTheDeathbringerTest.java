package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({WayOfTheDeathbringer.class, LilianaVess.class, GrizzlyBears.class})
class WayOfTheDeathbringerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 5, creating a Jace token with 5 loyalty")
    void entersEmpowersJaceFive() {
        harness.setHand(player1, List.of(new WayOfTheDeathbringer()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(tokensNamed("Jace")).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(5));
    }

    @Test
    @DisplayName("Granted -2: sacrificing a creature creates a 4/4 green Beast with trample")
    void sacrificeCreatesBeast() {
        harness.addToBattlefield(player1, new WayOfTheDeathbringer());
        harness.addToBattlefield(player1, new LilianaVess());
        GrizzlyBears bears = new GrizzlyBears();
        harness.addToBattlefield(player1, bears);
        harness.addToBattlefield(player1, new GrizzlyBears());
        liliana().setCounterCount(CounterType.LOYALTY, 5);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        Permanent sacrifice = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard() == bears).findFirst().orElseThrow();
        harness.handlePermanentChosen(player1, sacrifice.getId());

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
        assertThat(tokensNamed("Beast")).singleElement().satisfies(b -> {
            assertThat(b.getEffectivePower()).isEqualTo(4);
            assertThat(b.getEffectiveToughness()).isEqualTo(4);
            assertThat(gqs.hasKeyword(gd, b, Keyword.TRAMPLE)).isTrue();
        });
    }

    @Test
    @DisplayName("Declining the sacrifice creates no Beast")
    void decliningCreatesNothing() {
        harness.addToBattlefield(player1, new WayOfTheDeathbringer());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new GrizzlyBears());
        liliana().setCounterCount(CounterType.LOYALTY, 5);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(tokensNamed("Beast")).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> "Grizzly Bears".equals(p.getCard().getName()));
    }

    @Test
    @DisplayName("With no creature to sacrifice, no Beast is created")
    void noCreatureCreatesNothing() {
        harness.addToBattlefield(player1, new WayOfTheDeathbringer());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 5);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(
                PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(tokensNamed("Beast")).isEmpty();
    }

    @Test
    @DisplayName("An opponent's planeswalkers don't gain the -2")
    void opponentPlaneswalkersDoNotGainAbility() {
        harness.addToBattlefield(player1, new WayOfTheDeathbringer());
        harness.addToBattlefield(player2, new LilianaVess());
        harness.forceActivePlayer(player2);
        gd.playerBattlefields.get(player2.getId()).getFirst().setCounterCount(CounterType.LOYALTY, 5);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private List<Permanent> tokensNamed(String name) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && name.equals(p.getCard().getName()))
                .toList();
    }

    private Permanent liliana() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
