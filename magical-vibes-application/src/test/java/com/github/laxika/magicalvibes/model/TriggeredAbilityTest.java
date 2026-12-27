package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TriggeredAbilityTest {

    @Test
    @DisplayName("Whatever triggers it, an ability can name its own target filter, which its copies keep")
    void anyTriggeredAbilityNamesItsOwnTargetFilter() {
        TargetFilter creature = TargetFilters.creature();
        TriggeredAbility endStep = new TriggeredAbility(Triggers.endStep(ActivePlayer.YOU), new DrawCardEffect(1))
                .withTargetFilter(creature);

        assertThat(endStep.targetFilter()).isSameAs(creature);
        assertThat(endStep.withEffects(endStep.effects()).targetFilter()).isSameAs(creature);
    }

    private static final List<EffectRegistration> ZOMBIE =
            List.of(new EffectRegistration(CreateTokenEffect.blackZombie(1)));

    @Test
    void aSingleTriggerFunctionsFromItsDefaultZones() {
        Trigger trigger = Triggers.chaosEnsues();

        TriggeredAbility ability = new TriggeredAbility(trigger, TriggerOptions.DEFAULT, ZOMBIE);

        assertThat(ability.conditions()).containsExactly(new TriggerCondition(trigger, AbilityZones.COMMAND));
        assertThat(ability.effects()).isEqualTo(ZOMBIE);
    }

    @Test
    void keepsEffectsThatHappenAtTheSameTimeAsTheOneBefore() {
        EffectRegistration first = new EffectRegistration(new DrawCardEffect(1));
        EffectRegistration simultaneous = new EffectRegistration(new DrawCardEffect(2), true);

        TriggeredAbility ability = new TriggeredAbility(Triggers.youLoseControlOfThis(),
                TriggerOptions.DEFAULT, List.of(first, simultaneous));

        assertThat(ability.effects()).containsExactly(first, simultaneous);
    }

    @Test
    void holdsUnmodifiableCopiesOfItsConditionsAndEffects() {
        List<TriggerCondition> conditions =
                new ArrayList<>(List.of(new TriggerCondition(Triggers.youLoseControlOfThis())));
        List<EffectRegistration> effects = new ArrayList<>(ZOMBIE);
        TriggeredAbility ability = new TriggeredAbility(conditions, TriggerOptions.DEFAULT, effects);

        conditions.clear();
        effects.clear();

        assertThat(ability.conditions()).hasSize(1);
        assertThat(ability.effects()).isEqualTo(ZOMBIE);
        assertThatThrownBy(() -> ability.effects().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void needsATriggerConditionAndAnEffect() {
        Trigger trigger = Triggers.youLoseControlOfThis();

        assertThatThrownBy(() -> new TriggeredAbility(List.of(), TriggerOptions.DEFAULT, ZOMBIE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TriggeredAbility(trigger, TriggerOptions.DEFAULT, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TriggeredAbility(trigger, null, ZOMBIE))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void firstEffectCannotBeSimultaneousWithAPreviousOne() {
        EffectRegistration simultaneous = new EffectRegistration(new DrawCardEffect(1), true);

        assertThatThrownBy(() -> new TriggeredAbility(Triggers.youLoseControlOfThis(),
                TriggerOptions.DEFAULT, List.of(simultaneous)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anInstanceOfAnAbilityKeepsItsOwnLimitKeyAndTheWithersKeepTheInstance() {
        TriggeredAbility ability = new TriggeredAbility(Triggers.thisManaAbilityResolves(),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN), new DrawCardEffect(1));

        TriggeredAbility fromOne = ability.withInstance("granted-by:one");
        TriggeredAbility fromTwo = ability.withInstance("granted-by:two");

        assertThat(ability.instance()).isNull();
        assertThat(fromOne).isNotEqualTo(fromTwo);
        assertThat(fromOne.limitKey()).isNotEqualTo(fromTwo.limitKey()).isNotEqualTo(ability.limitKey());
        assertThat(ability.withInstance("granted-by:one").limitKey()).isEqualTo(fromOne.limitKey());
        assertThat(fromOne.withEffects(ZOMBIE).instance()).isEqualTo("granted-by:one");
    }

    @Test
    void abilitiesDifferingOnlyInAOneComponentWrapperKeepTheirOwnLimitKeys() {
        CardTypePredicate land = new CardTypePredicate(CardType.LAND);
        TriggerOptions onceEachTurn = TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN);
        TriggeredAbility seekLand = new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), onceEachTurn,
                new SeekLibraryEffect(1, land));
        TriggeredAbility seekNonland = new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), onceEachTurn,
                new SeekLibraryEffect(1, new CardNotPredicate(land)));

        assertThat(seekLand.limitKey()).isNotEqualTo(seekNonland.limitKey());
        assertThat(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), onceEachTurn,
                new SeekLibraryEffect(1, new CardTypePredicate(CardType.LAND))).limitKey())
                .isEqualTo(seekLand.limitKey());
    }

    @Test
    void aSpellLandPlayOrActivationAbilityHasNoLegacyView() {
        TriggeredAbility cast = new TriggeredAbility(Triggers.youCastSpell(), new DrawCardEffect(1));
        TriggeredAbility landPlay = new TriggeredAbility(Triggers.youPlayLand(), new DrawCardEffect(1));
        TriggeredAbility activation = new TriggeredAbility(Triggers.youActivateAbility(), new DrawCardEffect(1));
        TriggeredAbility enters = new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), new DrawCardEffect(1));

        assertThatThrownBy(cast::ownEntryEffects).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(landPlay::ownEntryEffects).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(activation::ownEntryEffects).isInstanceOf(IllegalStateException.class);
        assertThat(enters.ownEntryEffects()).isEqualTo(enters.effects());
    }

    @Test
    void aStepAbilityHasNoLegacyViewAndIsFoundByTriggerAndZone() {
        Card card = new Card();
        card.addTrigger(new TriggerCondition(Triggers.upkeep(ActivePlayer.YOU), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceIsTapped()), new DrawCardEffect(1));
        TriggeredAbility upkeep = card.getTriggeredAbilities().getFirst();

        assertThatThrownBy(upkeep::ownEntryEffects).isInstanceOf(IllegalStateException.class);
        assertThat(card.getTriggeredAbilities(Triggers.upkeep(ActivePlayer.YOU), Zone.GRAVEYARD))
                .containsExactly(upkeep);
        assertThat(card.getTriggeredAbilities(Triggers.upkeep(ActivePlayer.YOU), Zone.BATTLEFIELD)).isEmpty();
        assertThat(card.getTriggeredAbilities(Triggers.upkeep(ActivePlayer.YOU))).containsExactly(upkeep);
        assertThat(card.getTriggeredAbilities(Triggers.endStep(ActivePlayer.YOU))).isEmpty();
    }

    @Test
    @DisplayName("Only an ability that triggers on another ability triggering says so (CR 603.3b)")
    void triggersOnAbilityTriggering() {
        assertThat(java.util.stream.Stream.of(Triggers.finalChapterAbilityTriggers(),
                Triggers.attackingCreatureYouControlAbilityTriggers(),
                Triggers.permanentEnteringCausesAbilityToTrigger()))
                .allMatch(trigger -> new TriggeredAbility(trigger, new DrawCardEffect(1)).triggersOnAbilityTriggering());
        assertThat(java.util.stream.Stream.of(Triggers.finalChapterAbilityResolves(), Triggers.attacks(),
                Triggers.becomesStationed()))
                .noneMatch(trigger -> new TriggeredAbility(trigger, new DrawCardEffect(1)).triggersOnAbilityTriggering());
    }
}
