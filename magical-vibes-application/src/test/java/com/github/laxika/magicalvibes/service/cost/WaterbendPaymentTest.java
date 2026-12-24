package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HamaTheBloodbender;
import com.github.laxika.magicalvibes.cards.i.InspiringStatuary;
import com.github.laxika.magicalvibes.cards.k.KataraBendingProdigy;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.cards.s.SuppressionField;
import com.github.laxika.magicalvibes.cards.t.TrainingGrounds;
import com.github.laxika.magicalvibes.cards.w.WaterWhip;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Waterbend's generic mana as part of the total cost it is paid in (CR 601.2f, 701.67b): what is added to and taken off
 * that cost, for an ability, a spell and a cast from exile.
 */
@CardUsed({KataraBendingProdigy.class, GrizzlyBears.class, SuppressionField.class, TrainingGrounds.class,
        HamaTheBloodbender.class, Divination.class, SphereOfResistance.class, WaterWhip.class, InspiringStatuary.class})
@DisplayName("Waterbend payment")
class WaterbendPaymentTest extends BaseCardTest {

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    private List<UUID> addBears(int count) {
        List<UUID> bears = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            bears.add(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId());
        }
        return bears;
    }

    private long tappedPermanents() {
        return gd.playerBattlefields.get(player1.getId()).stream().filter(Permanent::isTapped).count();
    }

    private int mana() {
        return gd.playerManaPools.get(player1.getId()).getTotalAllMana();
    }

    @Test
    @DisplayName("A tax on the ability needs mana beside the permanents tapped to waterbend")
    void taxIsPaidWithManaBesideTheTaps() {
        harness.addToBattlefield(player1, new KataraBendingProdigy());
        addBears(5);
        harness.addToBattlefield(player2, new SuppressionField());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("waterbend");
        assertThat(tappedPermanents()).isZero();
        assertThat(mana()).isEqualTo(1);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(tappedPermanents()).isEqualTo(6);
        assertThat(mana()).isZero();
    }

    @Test
    @DisplayName("A cost reduction takes generic mana off the waterbend cost too")
    void reductionAppliesToTheWaterbend() {
        harness.addToBattlefield(player1, new KataraBendingProdigy());
        harness.addToBattlefield(player1, new TrainingGrounds());
        addBears(3);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(tappedPermanents()).isEqualTo(4);
    }

    @Test
    @DisplayName("No more permanents than the reduced cost has mana can be tapped")
    void tapsNoMoreThanTheReducedCost() {
        harness.addToBattlefield(player1, new KataraBendingProdigy());
        harness.addToBattlefield(player1, new TrainingGrounds());
        addBears(6);

        harness.activateAbility(player1, 0, null, null);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.maxCount()).isEqualTo(4);
        List<UUID> tooFew = List.copyOf(choice.validIds()).subList(0, 3);
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, tooFew))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("at least 4");
        assertThat(tappedPermanents()).isZero();

        harness.handleMultiplePermanentsChosen(player1, List.copyOf(choice.validIds()).subList(0, 4));
        assertThat(gd.stack).hasSize(1);
        assertThat(tappedPermanents()).isEqualTo(4);
    }

    @Test
    @DisplayName("Whether the ability can be activated is judged with the mana asked about, not the player's pool")
    void legalityReadsTheHypotheticalPool() {
        Permanent katara = harness.addToBattlefieldAndReturn(player1, new KataraBendingProdigy());
        AbilityActivationService activations = GameTestEngineContext.get().getBean(AbilityActivationService.class);
        ManaPool pool = new ManaPool();
        pool.add(ManaColor.BLUE, 5);

        assertThat(activations.canActivateAbility(gd, player1.getId(), katara, 0, pool)).isTrue();
        assertThat(activations.canActivateAbility(gd, player1.getId(), katara, 0, new ManaPool())).isFalse();
    }

    @Test
    @DisplayName("An ability of a card in a graveyard is paid by waterbending too")
    void graveyardAbilityWaterbends() {
        Card card = new GrizzlyBears();
        card.addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(false, "{1}",
                List.of(new WaterbendCost(2), new GainLifeEffect(3)), "{1}, Waterbend {2}: You gain 3 life."));
        harness.setGraveyard(player1, List.of(card));
        harness.setLife(player1, 20);
        addBears(2);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(tappedPermanents()).isZero();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(tappedPermanents()).isEqualTo(2);
        assertThat(mana()).isZero();
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("A cast from exile by waterbending is offered only when its cost increase can be paid with mana")
    void exileCastPaysItsIncreaseWithMana() {
        Permanent hama = harness.addToBattlefieldAndReturn(player1, new HamaTheBloodbender());
        addBears(3);
        harness.addToBattlefield(player2, new SphereOfResistance());
        Card divination = new Divination();
        gd.addToExile(player2.getId(), divination, hama.getId());

        assertThat(exileCasts()).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(exileCasts()).extracting(CastOption::cardId).containsExactly(divination.getId());
    }

    private List<CastOption> exileCasts() {
        return GameTestEngineContext.get().getBean(CastLegality.class)
                .exileCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId()));
    }

    @Test
    @DisplayName("Improvise and waterbend can't tap more permanents together than the total cost has mana")
    void improviseAndWaterbendTogetherPayNoMoreThanTheCost() {
        Permanent statuary = harness.addToBattlefieldAndReturn(player1, new InspiringStatuary());
        List<UUID> bears = addBears(5);
        harness.setHand(player1, List.of(new WaterWhip()));
        harness.addMana(player1, ManaColor.BLUE, 7);

        assertThatThrownBy(() -> castWaterWhip(List.of(statuary.getId()), bears))
                .isInstanceOf(IllegalStateException.class);
        assertThat(tappedPermanents()).isZero();
        assertThat(mana()).isEqualTo(7);

        castWaterWhip(List.of(statuary.getId()), bears.subList(0, 4));
        assertThat(tappedPermanents()).isEqualTo(5);
        assertThat(mana()).isEqualTo(5);
    }

    @Test
    @DisplayName("One permanent can't be tapped for both improvise and waterbend")
    void samePermanentCannotPayTwice() {
        Permanent statuary = harness.addToBattlefieldAndReturn(player1, new InspiringStatuary());
        harness.setHand(player1, List.of(new WaterWhip()));
        harness.addMana(player1, ManaColor.BLUE, 7);

        assertThatThrownBy(() -> castWaterWhip(List.of(statuary.getId()), List.of(statuary.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(statuary.isTapped()).isFalse();
        assertThat(mana()).isEqualTo(7);
        assertThat(gd.stack).isEmpty();
    }

    private void castWaterWhip(List<UUID> improvised, List<UUID> waterbent) {
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(improvised)
                .pay(CostPayment.permanents(CostKey.additional(0), waterbent)).waterbendPaid(true).build());
    }
}
