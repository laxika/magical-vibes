package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The modes and targets of a triggered ability are judged by its own event (CR 603.3c, 603.3d)")
@CardUsed({GrizzlyBears.class, HillGiant.class})
class TriggerTargetChoiceTest extends BaseCardTest {

    private static final String DESTROY = "Destroy";
    private static final String GAIN = "Gain life";

    private static Card creature(String manaCost) {
        Card card = new Card();
        card.setName("Modal Beast");
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setPower(2);
        card.setToughness(4);
        return card;
    }

    /** "Choose one — Destroy target permanent {@code restriction}; or you gain 1 life", its mode chosen as it triggers. */
    private static CardEffect destroyOrGainLife(PermanentPredicate... restriction) {
        return new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(DESTROY, new DestroyTargetPermanentEffect(),
                        new PermanentPredicateTargetFilter(new PermanentAllOfPredicate(List.of(restriction)),
                                "Target must be a creature the ability can destroy")),
                new ChooseOneEffect.ChooseOneOption(GAIN, new GainLifeEffect(1)))));
    }

    private List<String> offeredModes() {
        return gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options();
    }

    private List<java.util.UUID> offeredTargets() {
        return gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds();
    }

    private void castWithX(int x) {
        Card card = creature("{X}{G}");
        card.addTrigger(Triggers.enters(ObjectRelation.THIS), destroyOrGainLife(
                new PermanentIsCreaturePredicate(), new PermanentManaValueAtMostXPredicate()));
        castWithMana(card, 1 + x, x);
    }

    private void castWithMana(Card card, int mana, int x) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, mana);
        harness.castCreature(player1, 0, x);
        harness.passBothPriorities();
    }

    private void dealCombatDamageWith(Card card) {
        addCreatureReady(player1, card);
        // With no creature able to block, the attack goes on to its damage.
        gd.playerBattlefields.get(player2.getId()).forEach(Permanent::tap);
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).size() - 1));
    }

    @Test
    @DisplayName("A chosen mode's target is judged with the ability's X")
    void chosenModesTargetReadsX() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());

        castWithX(2);
        assertThat(offeredModes()).containsExactly(DESTROY, GAIN);
        harness.handleListChoice(player1, DESTROY);

        assertThat(offeredTargets()).contains(bears.getId())
                .doesNotContain(findPermanent(player2, "Hill Giant").getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A mode whose target the ability's X rules out is not offered (CR 700.2b)")
    void modeWithoutATargetForXIsNotOffered() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        castWithX(0);

        assertThat(offeredModes()).containsExactly(GAIN);
    }

    @Test
    @DisplayName("A chosen mode's target is judged by the damage dealt and the player dealt it")
    void chosenModesTargetReadsTheEvent() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());
        Card card = creature("{G}");
        card.addTrigger(Triggers.dealsDamageToPlayer(), destroyOrGainLife(
                new PermanentIsCreaturePredicate(), new PermanentControlledByTriggeringPlayerPredicate(),
                new PermanentManaValueAtMostEventValuePredicate()));

        dealCombatDamageWith(card);

        assertThat(offeredModes()).containsExactly(DESTROY, GAIN);
        harness.handleListChoice(player1, DESTROY);
        assertThat(offeredTargets()).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("A mode with a target only the player who wasn't dealt the damage controls is not offered")
    void modeWithoutATargetOfThatPlayerIsNotOffered() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card card = creature("{G}");
        card.addTrigger(Triggers.dealsDamageToPlayer(), destroyOrGainLife(
                new PermanentIsCreaturePredicate(), new PermanentControlledByTriggeringPlayerPredicate()));

        dealCombatDamageWith(card);

        assertThat(offeredModes()).containsExactly(GAIN);
    }

    /** "Up to one target player": the ability may target its own controller, or nobody. */
    private record UpToOneTargetPlayerEffect() implements CardEffect {

        @Override
        public TargetSpec targetSpec() {
            return new GainLifeEffect(1, Subjects.targetPlayer()).targetSpec();
        }

        @Override
        public boolean hasOptionalTarget() {
            return true;
        }
    }

    private void triggerUpToOneTargetPlayer() {
        Card card = creature("{G}");
        card.addTrigger(Triggers.enters(ObjectRelation.THIS), new UpToOneTargetPlayerEffect());
        castWithMana(card, 1, 0);
    }

    @Test
    @DisplayName("\"Up to one target player\" can target the ability's controller")
    void upToOneTargetPlayerCanBeYourself() {
        triggerUpToOneTargetPlayer();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validPlayerIds())
                .containsExactlyInAnyOrder(player1.getId(), player2.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(player1.getId()));

        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Choosing none for \"up to one target player\" puts the ability on the stack without a target")
    void upToOneTargetPlayerCanBeNobody() {
        triggerUpToOneTargetPlayer();

        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getLast().getTargetId()).isNull();
    }
}
