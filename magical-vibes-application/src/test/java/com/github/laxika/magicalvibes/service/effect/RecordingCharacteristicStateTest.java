package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CantHaveOrGainKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.UsePowerForLethalDamageEffect;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.effect.DependencyFootprint.Characteristic;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The CR 613.8 dependency pruning in {@code LayerSystemService} skips a pair of trials when one
 * instance wrote nothing the other read, so it is only sound if every access to a trial state is
 * recorded. These tests pin that {@link RecordingCharacteristicState} overrides every public method
 * of {@link CharacteristicState} and records each one: a value-returning method as a read, a void
 * method as a write.
 */
class RecordingCharacteristicStateTest {

    private static final UUID PERMANENT_ID = UUID.randomUUID();
    private static final UUID GRANTOR = UUID.randomUUID();
    private static final ActivatedAbility ABILITY = new ActivatedAbility(false, "{W}",
            List.of(new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.source())), "Probe ability")
            .withGrantSource(GRANTOR);
    private static final List<CardEffect> GRANTED = List.of(
            new ProtectionFromColorsEffect(Set.of(CardColor.BLACK)),
            TargetingRestrictionEffect.hexproofFromColors(Set.of(CardColor.BLACK)),
            new GrantTriggeredAbilityEffect(new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                    UnlessPaysEffect.counterUnlessPays(2)), Subjects.attachedCreature()),
            new CantHaveOrGainKeywordEffect(Keyword.HEXPROOF),
            new UsePowerForLethalDamageEffect());

    @Test
    @DisplayName("Every public CharacteristicState method is overridden by the recording state")
    void everyPublicMethodIsOverridden() {
        List<String> missing = new ArrayList<>();
        for (Method method : publicInstanceMethods()) {
            try {
                RecordingCharacteristicState.class.getDeclaredMethod(method.getName(), method.getParameterTypes());
            } catch (NoSuchMethodException notOverridden) {
                missing.add(method.toGenericString());
            }
        }

        assertThat(missing).as("CharacteristicState methods RecordingCharacteristicState must override").isEmpty();
    }

    @Test
    @DisplayName("Every value-returning method records a read and every void method records a write")
    void everyMethodRecordsItsAccess() throws Exception {
        List<String> unrecorded = new ArrayList<>();
        for (Method method : publicInstanceMethods()) {
            DependencyFootprint footprint = new DependencyFootprint();
            RecordingCharacteristicState state = new RecordingCharacteristicState(seedState(), PERMANENT_ID, footprint);
            state.startRecording();

            method.invoke(state, arguments(method));

            boolean recorded = method.getReturnType() == void.class
                    ? footprint.mayChangeWhatIsReadBy(readsEverything())
                    : writesEverything().mayChangeWhatIsReadBy(footprint);
            if (!recorded) {
                unrecorded.add(method.toGenericString());
            }
        }

        assertThat(unrecorded).as("methods whose access the recording state does not record").isEmpty();
    }

    @Test
    @DisplayName("Every value a method changes is one a trial reading it would be rerun for")
    void everyChangeIsRecordedUnderWhatReadsIt() throws Exception {
        List<String> missed = new ArrayList<>();
        for (Method writer : publicInstanceMethods()) {
            if (writer.getReturnType() != void.class) continue;
            for (Object[] written : argumentLists(writer)) {
                CharacteristicState before = richState();
                DependencyFootprint writes = new DependencyFootprint();
                RecordingCharacteristicState after = new RecordingCharacteristicState(before, PERMANENT_ID, writes);
                after.startRecording();
                writer.invoke(after, written);
                for (Method reader : publicInstanceMethods()) {
                    if (reader.getReturnType() == void.class) continue;
                    for (Object[] read : argumentLists(reader)) {
                        if (reader.invoke(before, read).equals(reader.invoke(new CharacteristicState(after), read))) {
                            continue;
                        }
                        DependencyFootprint reads = new DependencyFootprint();
                        RecordingCharacteristicState readState =
                                new RecordingCharacteristicState(before, PERMANENT_ID, reads);
                        readState.startRecording();
                        reader.invoke(readState, read);
                        if (!writes.mayChangeWhatIsReadBy(reads)) {
                            missed.add(writer.getName() + Arrays.toString(written) + " changes " + reader.getName());
                        }
                    }
                }
            }
        }

        assertThat(missed).as("changes no reading trial would be rerun for").isEmpty();
    }

    @Test
    @DisplayName("Giving or removing a plain keyword leaves alone whether a static ability still exists")
    void keywordChangeDoesNotTouchAbilityExistence() {
        DependencyFootprint exists = new DependencyFootprint();
        exists.read(Characteristic.STATIC_ABILITIES, PERMANENT_ID);
        exists.read(Characteristic.ABILITY_LOSS, PERMANENT_ID);

        assertThat(writesOf(state -> state.addKeywords(List.of(Keyword.FLYING), 1L)).mayChangeWhatIsReadBy(exists))
                .isFalse();
        assertThat(writesOf(state -> state.removeKeyword(Keyword.FLYING, 1L)).mayChangeWhatIsReadBy(exists)).isFalse();
        assertThat(writesOf(state -> state.removeKeyword(Keyword.WARD, 1L)).mayChangeWhatIsReadBy(exists)).isTrue();
        assertThat(writesOf(state -> state.loseAllAbilities(1L)).mayChangeWhatIsReadBy(exists)).isTrue();
    }

    private static DependencyFootprint writesOf(Consumer<CharacteristicState> change) {
        DependencyFootprint writes = new DependencyFootprint();
        RecordingCharacteristicState state = new RecordingCharacteristicState(richState(), PERMANENT_ID, writes);
        state.startRecording();
        change.accept(state);
        return writes;
    }

    @Test
    @DisplayName("Nothing is recorded before recording starts")
    void nothingRecordedBeforeRecordingStarts() {
        DependencyFootprint footprint = new DependencyFootprint();
        RecordingCharacteristicState state = new RecordingCharacteristicState(seedState(), PERMANENT_ID, footprint);

        state.hasKeyword(Keyword.FLYING);
        state.addKeyword(Keyword.FLYING);

        assertThat(writesEverything().mayChangeWhatIsReadBy(footprint)).isFalse();
        assertThat(footprint.mayChangeWhatIsReadBy(readsEverything())).isFalse();
    }

    @Test
    @DisplayName("A non-ability rule is an operation, so a source losing its abilities changes what the rule does")
    void nonAbilityRuleIsLoggedAsAnOperation() {
        RecordingCharacteristicState state = new RecordingCharacteristicState(seedState(), PERMANENT_ID, null);
        state.startRecording();
        CardEffect rule = new UsePowerForLethalDamageEffect();

        state.addNonAbilityEffect(rule);

        assertThat(state.ops()).containsExactly("addNonAbilityEffect:" + rule);
    }

    private static List<Method> publicInstanceMethods() {
        return Arrays.stream(CharacteristicState.class.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .filter(method -> !Modifier.isStatic(method.getModifiers()))
                .filter(method -> !method.isSynthetic())
                .toList();
    }

    private static CharacteristicState seedState() {
        Card card = new Card();
        card.setName("Probe");
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        return new CharacteristicState(card, new Permanent(card));
    }

    /** A state with something of every kind a removal could take away. */
    private static CharacteristicState richState() {
        CharacteristicState state = seedState();
        state.addKeywords(List.of(Keyword.FLYING, Keyword.HEXPROOF, Keyword.FLANKING, Keyword.MELEE, Keyword.PERSIST));
        state.addColor(CardColor.GREEN);
        state.addSubtype(CardSubtype.ELF);
        state.addSupertype(CardSupertype.LEGENDARY);
        state.snapshotPrintedTriggerKeywords();
        state.snapshotSeededCharacteristics();
        state.addProtectionColors(List.of(CardColor.BLACK));
        GRANTED.forEach(state::addStaticEffect);
        state.addActivatedAbility(ABILITY);
        return state;
    }

    /** The argument lists to call {@code method} with: one per keyword, color and effect of {@link #richState}. */
    private static List<Object[]> argumentLists(Method method) {
        List<Object[]> lists = new ArrayList<>();
        for (int variant = 0; variant < GRANTED.size() + 3; variant++) {
            Object[] arguments = new Object[method.getParameterCount()];
            for (int i = 0; i < arguments.length; i++) {
                arguments[i] = richArgument(method, method.getGenericParameterTypes()[i], method.getParameterTypes()[i],
                        variant);
            }
            lists.add(arguments);
        }
        return lists;
    }

    private static Object richArgument(Method method, Type genericType, Class<?> type, int variant) {
        List<Keyword> keywords = List.of(Keyword.FLYING, Keyword.HEXPROOF, Keyword.WARD, Keyword.FLANKING,
                Keyword.PERSIST, Keyword.TRAMPLE);
        Keyword keyword = keywords.get(variant % keywords.size());
        CardColor color = variant % 2 == 0 ? CardColor.BLACK : CardColor.RED;
        if (type == Keyword.class) return keyword;
        if (type == CardColor.class) return color;
        if (type == CardSubtype.class) return variant % 2 == 0 ? CardSubtype.ELF : CardSubtype.GOBLIN;
        if (type == CardType.class) return variant % 2 == 0 ? CardType.CREATURE : CardType.ARTIFACT;
        if (type == CardSupertype.class) return variant % 2 == 0 ? CardSupertype.LEGENDARY : CardSupertype.SNOW;
        if (type == CardEffect.class) return GRANTED.get(variant % GRANTED.size());
        if (type == Class.class) return GRANTED.get(variant % GRANTED.size()).getClass();
        if (type == ActivatedAbility.class) return ABILITY;
        if (type == UUID.class) return GRANTOR;
        if (type == String.class) return ABILITY.getDescription();
        if (type == Predicate.class) return (Predicate<Object>) ignored -> true;
        if (Collection.class.isAssignableFrom(type)) {
            String elements = genericType.getTypeName();
            List<?> values = elements.contains("Keyword") ? List.of(keyword)
                    : elements.contains("CardColor") ? List.of(color)
                    : elements.contains("CardSubtype") ? List.of(CardSubtype.GOBLIN)
                    : elements.contains("CardType") ? List.of(CardType.ARTIFACT) : null;
            if (values == null) throw new IllegalArgumentException("No probe elements for " + method);
            return type == Set.class ? Set.copyOf(values) : values;
        }
        return argument(type);
    }

    private static DependencyFootprint writesEverything() {
        DependencyFootprint footprint = new DependencyFootprint();
        for (Characteristic characteristic : Characteristic.values()) {
            footprint.write(characteristic, PERMANENT_ID);
        }
        return footprint;
    }

    private static DependencyFootprint readsEverything() {
        DependencyFootprint footprint = new DependencyFootprint();
        for (Characteristic characteristic : Characteristic.values()) {
            footprint.read(characteristic, PERMANENT_ID);
        }
        return footprint;
    }

    private static Object[] arguments(Method method) {
        return Arrays.stream(method.getParameterTypes()).map(RecordingCharacteristicStateTest::argument).toArray();
    }

    private static Object argument(Class<?> type) {
        if (type == int.class) return 1;
        if (type == long.class || type == Long.class) return 1L;
        if (type == boolean.class) return true;
        if (type == String.class) return "Probe";
        if (type == UUID.class) return UUID.randomUUID();
        if (type.isEnum()) return type.getEnumConstants()[0];
        if (type == Set.class) return Set.of();
        if (Collection.class.isAssignableFrom(type)) return List.of();
        if (type == Predicate.class) return (Predicate<Object>) ignored -> false;
        if (type == CardEffect.class) return new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.source());
        if (type == Class.class) return GrantKeywordEffect.class;
        if (type == ActivatedAbility.class) {
            return new ActivatedAbility(false, "{W}",
                    List.of(new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.source())), "Probe ability");
        }
        throw new IllegalArgumentException("No probe argument for " + type
                + " — add one so the new CharacteristicState method is checked");
    }
}
