package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.k.KarnsSylex;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** What a cost's handler tells an activation about it: why it can't be paid, what it asks for, when it is paid. */
@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class, KarnsSylex.class})
class ActivationCostAnswersTest extends BaseCardTest {

    private <C extends CostEffect> CostHandler<C> handler(C cost) {
        return GameTestEngineContext.get().getBean(CostHandlerRegistry.class).handlerFor(cost);
    }

    private CostContext activation(Permanent source) {
        return CostContext.activation(gd, player1, source.getCard(), source.getId());
    }

    private <C extends CostEffect> List<String> cannotPay(CostContext context, C cost, int xValue) {
        return handler(cost).cannotPay(context, cost, xValue).map(GameText::renderPublic).stream().toList();
    }

    @Test
    @DisplayName("A cost of graveyard cards names their kind and how many it needs when there are too few")
    void namesTheMissingGraveyardCards() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        ExileCardsFromGraveyardCost two = new ExileCardsFromGraveyardCost(2, null);
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        assertThat(cannotPay(activation(forest), two, 0))
                .containsExactly("Not enough matching cards in graveyard to exile (need 2)");

        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new HillGiant()));
        assertThat(cannotPay(activation(forest), two, 0)).isEmpty();
    }

    @Test
    @DisplayName("Exiling X graveyard cards takes any number of them for an ability, whose X that gives, but exactly "
            + "the announced X for a spell")
    void exilingXCardsAsksForAnyNumberInAnActivation() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new HillGiant()));
        ExileCardsFromGraveyardCost x = ExileCardsFromGraveyardCost.x();

        CostQuestion ability = handler(x).question(activation(forest), x, 0).orElseThrow();
        CostQuestion spell = handler(x).question(CostContext.spellCast(gd, player1, new GrizzlyBears()), x, 2)
                .orElseThrow();

        assertThat(ability.minimum()).isZero();
        assertThat(ability.maximum()).isEqualTo(Integer.MAX_VALUE);
        assertThat(spell.minimum()).isEqualTo(2);
        assertThat(spell.maximum()).isEqualTo(2);
    }

    @Test
    @DisplayName("Costs with a random element or library cards are paid last, a chosen discard isn't (CR 601.2h)")
    void saysWhatIsPaidLast() {
        assertThat(paidLast(new DiscardRandomCardCost(1))).isTrue();
        assertThat(paidLast(new MillControllerCost(2))).isTrue();
        assertThat(paidLast(new ExileTopCardOfLibraryCost(1))).isTrue();
        assertThat(paidLast(new DiscardCardTypeCost(null, null))).isFalse();
    }

    private <C extends CostEffect> boolean paidLast(C cost) {
        return handler(cost).paidLast(cost);
    }

    @Test
    @DisplayName("Karn's Sylex stops life paid for an ability, but not for a mana ability")
    void lifeForAManaAbilityIsStillPayable() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player2, new KarnsSylex());
        PayLifeCost life = new PayLifeCost(1);
        ActivatedAbility draw = new ActivatedAbility(false, null, List.of(life, new DrawCardEffect()),
                "Pay 1 life: Draw a card.");
        ActivatedAbility mana = new ActivatedAbility(false, null, List.of(life, new AwardManaEffect(ManaColor.GREEN)),
                "Pay 1 life: Add {G}.");

        assertThat(cannotPay(activation(forest).withAbility(draw), life, 0))
                .containsExactly("Players can't pay life to activate abilities");
        assertThat(cannotPay(activation(forest).withAbility(mana), life, 0)).isEmpty();
    }
}
