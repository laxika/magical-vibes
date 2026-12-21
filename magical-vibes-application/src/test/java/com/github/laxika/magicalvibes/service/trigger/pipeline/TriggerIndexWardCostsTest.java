package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.cards.a.AmaliaBenavidesAguirre;
import com.github.laxika.magicalvibes.cards.a.ArmguardFamiliar;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NowhereToRun;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link TriggerIndex#wardCosts}: the "counter it unless that player pays" costs a permanent's abilities would ask of a
 * player whose spell or ability targets it, as a pure read.
 */
@CardUsed({ArmguardFamiliar.class, AmaliaBenavidesAguirre.class, NowhereToRun.class, GrizzlyBears.class})
@DisplayName("Ward costs of a permanent")
class TriggerIndexWardCostsTest extends BaseCardTest {

    private TriggerIndex triggerIndex() {
        return GameTestEngineContext.get().getBean(TriggerIndex.class);
    }

    private List<CostEffect> wardCostsAgainstPlayer1(Permanent permanent) {
        return triggerIndex().wardCosts(gd, permanent, player1.getId());
    }

    @Test
    @DisplayName("An opponent's ward {2} creature asks {2}")
    void manaWard() {
        Permanent familiar = harness.addToBattlefieldAndReturn(player2, new ArmguardFamiliar());

        assertThat(wardCostsAgainstPlayer1(familiar)).singleElement()
                .isInstanceOfSatisfying(PayManaCost.class, cost -> assertThat(cost.manaCost()).isEqualTo("{2}"));
    }

    @Test
    @DisplayName("A ward that pays life asks that life")
    void lifeWard() {
        Permanent amalia = harness.addToBattlefieldAndReturn(player2, new AmaliaBenavidesAguirre());

        assertThat(wardCostsAgainstPlayer1(amalia)).singleElement().isInstanceOf(PayLifeCost.class);
    }

    @Test
    @DisplayName("Ward asks nothing of the permanent's own controller")
    void ownControllerPaysNothing() {
        Permanent familiar = harness.addToBattlefieldAndReturn(player1, new ArmguardFamiliar());

        assertThat(wardCostsAgainstPlayer1(familiar)).isEmpty();
    }

    @Test
    @DisplayName("A permanent without ward asks nothing")
    void noWard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(wardCostsAgainstPlayer1(bears)).isEmpty();
    }

    @Test
    @DisplayName("While the targeting player's Nowhere to Run stops opponents' creatures' ward, it asks nothing")
    void suppressedWard() {
        Permanent familiar = harness.addToBattlefieldAndReturn(player2, new ArmguardFamiliar());
        harness.addToBattlefield(player1, new NowhereToRun());

        assertThat(wardCostsAgainstPlayer1(familiar)).isEmpty();
    }

    @Test
    @DisplayName("Suppressing ward keeps a creature's own non-ward \"counter it unless\" ability")
    void suppressionKeepsOwnNonWardCounter() {
        GrizzlyBears card = new GrizzlyBears();
        card.addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(3));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, card);
        harness.addToBattlefield(player1, new NowhereToRun());

        assertThat(wardCostsAgainstPlayer1(bears)).singleElement()
                .isInstanceOfSatisfying(PayManaCost.class, cost -> assertThat(cost.manaCost()).isEqualTo("{3}"));
    }

    @Test
    @DisplayName("Asking a permanent's ward costs changes nothing in the game")
    void pureRead() {
        Permanent familiar = harness.addToBattlefieldAndReturn(player2, new ArmguardFamiliar());
        String before = snapshot();

        wardCostsAgainstPlayer1(familiar);

        assertThat(snapshot()).isEqualTo(before);
    }

    private String snapshot() {
        return gd.playerBattlefields.values().stream()
                .map(battlefield -> battlefield.stream().map(p -> p.getId() + ":" + p.isTapped()).toList())
                .toList() + "|" + gd.stack.size() + "|" + gd.gameLog.size() + "|" + gd.interaction.isAwaitingInput()
                + "|" + gd.pendingMayAbilities.size();
    }
}
