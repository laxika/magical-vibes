package com.github.laxika.magicalvibes.carddata;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CardSet;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AddAnotherCounterOfChosenTypeToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.AdjustChosenCounterOnTargetEffect;
import com.github.laxika.magicalvibes.model.effect.AllLandsProduceChosenColorUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCounterForEachControlledCounterKindEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseLandOfEachBasicTypeThenDestroyEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOneEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerChoosesPermanentsThenDestroyRestEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerChoosesPlanarModeEffect;
import com.github.laxika.magicalvibes.model.effect.EumidianWastewakerEffect;
import com.github.laxika.magicalvibes.model.effect.MoveCounterFromSourceToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerDestroysPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.RaidingPartyEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveUpToCountersFromAllPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerChoosesOneEffect;
import com.github.laxika.magicalvibes.model.effect.TimeTravelEffect;
import com.github.laxika.magicalvibes.model.effect.TormentOfHailfireEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Some effects ask a player something in a prompt that names their source as plain text to everybody. That is right
 * only while the source has the ability itself, face up: a face-down permanent has no abilities of its own (CR 708.2),
 * but it can be granted one, and the other players may not look at it (CR 708.5). So no card may give an ability with one of these
 * effects to another object. A card that must needs the prompt's source name to be a {@code GameText} reference first;
 * {@code PlayerTextArchTest} allows these prompts their {@code String} for this reason.
 */
@Tag("scryfall")
class GrantedAbilitySourceNameInvariantTest {

    private static final Set<Class<? extends CardEffect>> EFFECTS_NAMING_THEIR_SOURCE = Set.of(
            AddAnotherCounterOfChosenTypeToTargetEffect.class,
            AdjustChosenCounterOnTargetEffect.class,
            AllLandsProduceChosenColorUntilEndOfTurnEffect.class,
            ChooseCounterForEachControlledCounterKindEffect.class,
            ChooseLandOfEachBasicTypeThenDestroyEffect.class,
            ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOneEffect.class,
            EachPlayerChoosesPermanentsThenDestroyRestEffect.class,
            EachPlayerChoosesPlanarModeEffect.class,
            EumidianWastewakerEffect.class,
            MoveCounterFromSourceToTargetCreatureEffect.class,
            PlayerDestroysPermanentsEffect.class,
            RaidingPartyEffect.class,
            RemoveUpToCountersFromAllPermanentsEffect.class,
            TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentEffect.class,
            TargetPlayerChoosesOneEffect.class,
            TimeTravelEffect.class,
            TormentOfHailfireEffect.class);

    @Test
    @DisplayName("No card gives another object an ability whose prompt names its source as plain text")
    void noCardGrantsAnEffectThatNamesItsSource() {
        Card.clearOracleRegistry();
        CardRegistry registry = new CardRegistry(SharedCacheLoaders.storedSets());
        registry.load();

        Set<String> violations = new TreeSet<>();
        Set<Class<?>> found = new HashSet<>();
        Set<Class<?>> checked = new HashSet<>();
        for (CardSet set : CardSet.values()) {
            for (CardPrinting printing : registry.getPrintings(set)) {
                Card card = printing.factory().get();
                if (checked.add(card.getClass())) {
                    Scan scan = new Scan(card.getClass().getSimpleName(), violations, found);
                    scan.visitCard(card);
                }
            }
        }

        assertThat(found).as("sanity: cards have these effects themselves").hasSizeGreaterThan(10);
        assertThat(violations).as("abilities given to another object that name their source as plain text").isEmpty();
    }

    /** Walks everything one card's abilities hold, noting whether an effect gives away the ability it is reached in. */
    private record Scan(String cardName, Set<String> violations, Set<Class<?>> found, Set<Object> path) {

        private Scan(String cardName, Set<String> violations, Set<Class<?>> found) {
            this(cardName, violations, found, Collections.newSetFromMap(new IdentityHashMap<>()));
        }

        private void visitCard(Card card) {
            visit(card.getAbilities(), null, null);
            visit(card.getActivatedAbilities(), null, null);
            if (card.getBackFaceCard() != null) {
                visitCard(card.getBackFaceCard());
            }
        }

        private void visit(Object value, CardEffect holder, CardEffect giver) {
            switch (value) {
                case null -> {
                }
                case Collection<?> values -> values.forEach(each -> visit(each, holder, giver));
                case Map<?, ?> values -> values.values().forEach(each -> visit(each, holder, giver));
                case Optional<?> optional -> optional.ifPresent(each -> visit(each, holder, giver));
                case ActivatedAbility ability -> visit(ability.getEffects(), holder, holder == null ? giver : holder);
                case Record record when path.add(record) -> {
                    CardEffect effect = record instanceof CardEffect cardEffect ? cardEffect : holder;
                    if (EFFECTS_NAMING_THEIR_SOURCE.contains(record.getClass())) {
                        found.add(record.getClass());
                        if (giver != null) {
                            violations.add(cardName + ": " + giver.getClass().getSimpleName() + " gives "
                                    + record.getClass().getSimpleName());
                        }
                    }
                    // A delayed or turn-long trigger is still an ability of the object whose effect makes it.
                    CardEffect nextGiver = record instanceof Ability && holder != null
                            && !(holder instanceof RegisterGlobalTriggeredAbilityEffect) ? holder : giver;
                    for (RecordComponent component : record.getClass().getRecordComponents()) {
                        visit(read(component, record), effect, nextGiver);
                    }
                    path.remove(record);
                }
                default -> {
                }
            }
        }

        private static Object read(RecordComponent component, Record record) {
            try {
                component.getAccessor().setAccessible(true);
                return component.getAccessor().invoke(record);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot read " + record.getClass().getName() + "." + component, e);
            }
        }
    }
}
