package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AllColorWordsBecomeChosenColorEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.NotRulesText;
import com.github.laxika.magicalvibes.model.effect.RulesTextLabel;
import com.github.laxika.magicalvibes.model.effect.TextChangedEffects;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Layer 3 (CR 613.1c / 612): text-changing effects rewrite the WORDS of an object's abilities,
 * and everything downstream (layers 4-7, protection, mana abilities) sees the rewritten text.
 *
 * <p>The engine models an ability's words as the color ({@link CardColor}) and basic-land-type
 * ({@link CardSubtype}) parameters of its {@link CardEffect} records — including landwalk
 * keywords, whose land-type word is the subtype {@link Keyword#LANDWALK_MAP} maps them to.
 * This transformer applies a permanent's {@link TextReplacement}s (Mind Bend et al.) to one
 * effect instance, producing a rewritten instance and never mutating the frozen original.
 * Replacements compose in application order: replacement N applies to the output of N-1.
 * A transform that changes nothing returns the SAME instance — the layered pass keys its
 * managed-effect and filter-verdict maps by identity, so untouched effects must stay {@code ==}.
 *
 * <p>Effects, amounts, conditions, filters and subjects are all records, so one walk over a record's components
 * reaches every word of every effect, whatever wraps it: a new effect type needs nothing here. A component whose color
 * or subtype is not a word of the text is marked {@link NotRulesText}, and a string that repeats the text to players
 * {@link RulesTextLabel}. An effect that was rewritten is linked to its printed one ({@link TextChangedEffects}), so
 * the card's target groups still find it.
 */
public final class TextChangeTransformer {

    /** The lowercase color words a text-change stores in {@link TextReplacement}. */
    private static final Map<String, CardColor> COLOR_WORDS = Map.of(
            "white", CardColor.WHITE,
            "blue", CardColor.BLUE,
            "black", CardColor.BLACK,
            "red", CardColor.RED,
            "green", CardColor.GREEN);

    /** The capitalized basic land type words a text-change stores in {@link TextReplacement}. */
    private static final Map<String, CardSubtype> BASIC_LAND_WORDS = Map.of(
            "Plains", CardSubtype.PLAINS,
            "Island", CardSubtype.ISLAND,
            "Swamp", CardSubtype.SWAMP,
            "Mountain", CardSubtype.MOUNTAIN,
            "Forest", CardSubtype.FOREST);

    private static final Map<String, CardSubtype> CREATURE_TYPE_WORDS = GameQueryService.TEXT_CHANGE_CREATURE_TYPES.stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(
                    word -> CardSubtype.valueOf(word).getDisplayName(), CardSubtype::valueOf));

    /** Reverse of {@link Keyword#LANDWALK_MAP}: the walk keyword whose text contains a given
     *  land-type word. */
    private static final Map<CardSubtype, Keyword> LANDWALK_BY_LAND_TYPE = Map.of(
            CardSubtype.FOREST, Keyword.FORESTWALK,
            CardSubtype.MOUNTAIN, Keyword.MOUNTAINWALK,
            CardSubtype.ISLAND, Keyword.ISLANDWALK,
            CardSubtype.SWAMP, Keyword.SWAMPWALK,
            CardSubtype.PLAINS, Keyword.PLAINSWALK);

    /** "Outlaw" (CR 700.12). */
    private static final Set<CardSubtype> OUTLAWS = Set.of(CardSubtype.ASSASSIN, CardSubtype.MERCENARY,
            CardSubtype.PIRATE, CardSubtype.ROGUE, CardSubtype.WARLOCK);

    /** More subtypes than any text names one by one: a longer list is the types a player may choose from. */
    private static final int MOST_SUBTYPES_NAMED = 20;

    private static final ClassValue<WordedRecord> WORDED_RECORDS = new ClassValue<>() {
        @Override
        protected WordedRecord computeValue(Class<?> type) {
            return WordedRecord.of(type);
        }
    };

    private TextChangeTransformer() {
    }

    /** One replacement resolved to the domain values whose word it substitutes; exactly one of the color pair and the
     *  subtype pair is non-null (a text change never mixes the two classes). */
    private record Substitution(String fromWord, String toWord, CardColor fromColor, CardColor toColor,
                                CardSubtype fromSubtype, CardSubtype toSubtype) {
    }

    /**
     * The replacements a global color-word change (Swirl the Mists) imposes on EVERY object:
     * one entry per color word other than the chosen one, all pointing at the chosen word.
     * Derived from the battlefield on every query rather than stamped onto objects, so the
     * change starts and stops applying as the source enters and leaves.
     *
     * <p>Returns an empty list — the overwhelmingly common case — when no such permanent is on
     * the battlefield, which makes {@link #transform(CardEffect, List, List)} a no-op.
     */
    public static List<TextReplacement> globalColorWordReplacements(GameData gameData) {
        List<Permanent> sources = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.getChosenColor() != null && permanent.getCard().getStaticEffects().stream()
                        .anyMatch(AllColorWordsBecomeChosenColorEffect.class::isInstance)) {
                    sources.add(permanent);
                }
            }
        }
        if (sources.isEmpty()) {
            return List.of();
        }
        // Layer 3 applies in timestamp order (CR 613.7), so the most recent source's rewrite runs last.
        sources.sort(Comparator.comparingLong(Permanent::getTimestamp));
        List<TextReplacement> replacements = new ArrayList<>();
        for (Permanent source : sources) {
            String chosenWord = source.getChosenColor().name().toLowerCase(Locale.ROOT);
            for (String word : COLOR_WORDS.keySet()) {
                if (!word.equals(chosenWord)) {
                    replacements.add(new TextReplacement(word, chosenWord, false, source.getTimestamp()));
                }
            }
        }
        return replacements;
    }

    /**
     * Applies an object's own text replacements and then any global color-word change, which
     * — rewriting every color word to one word — subsumes whatever the object's own replacements
     * did to color words. An own replacement made after the global change (it carries a later
     * timestamp) is applied after it instead, so it can rewrite the word the global change supplied.
     */
    public static CardEffect transform(CardEffect effect, List<TextReplacement> own,
                                       List<TextReplacement> global) {
        return transform(effect, inOrder(own, global));
    }

    /**
     * {@code ability}, a triggered ability of a permanent, read through the permanent's own text replacements and any
     * global color-word change ({@link #transform(CardEffect, List, List)}'s order): what its trigger conditions watch
     * ("whenever a Beast enters", "when you control no Islands", CR 612.1), its options' conditions, its effects and its
     * targets. Returns the same instance when no replacement changes it.
     */
    public static TriggeredAbility transformTriggeredAbility(TriggeredAbility ability, List<TextReplacement> own,
                                                             List<TextReplacement> global) {
        return applyAll(ability, inOrder(own, global));
    }

    /**
     * {@code ability}, one of the triggered abilities of {@code permanent}'s own card, as the permanent's text now
     * reads. An ability another object's effect gave the permanent isn't part of its text (CR 612.3) and isn't read
     * through this. A permanent that left the battlefield keeps the text it had (CR 603.10a).
     */
    public static TriggeredAbility readTriggeredAbility(GameData gameData, Permanent permanent,
                                                        TriggeredAbility ability) {
        return transformTriggeredAbility(ability, gameData.textReplacements(permanent.getId()),
                globalColorWordReplacements(gameData));
    }

    /** {@link #readTriggeredAbility} for each of {@code abilities}, all of them of {@code permanent}'s own card. */
    public static List<TriggeredAbility> readTriggeredAbilities(GameData gameData, Permanent permanent,
                                                                List<TriggeredAbility> abilities) {
        if (abilities.isEmpty()) {
            return abilities;
        }
        List<TextReplacement> replacements = inOrder(gameData.textReplacements(permanent.getId()),
                globalColorWordReplacements(gameData));
        return replacements.isEmpty() ? abilities
                : abilities.stream().map(ability -> applyAll(ability, replacements)).toList();
    }

    /**
     * {@code abilities}, activated abilities of the same object's own text, as they read after {@code replacements}:
     * their costs, targets and restrictions as well as their effects (CR 602.1a, 612.1).
     */
    public static List<ActivatedAbility> transformActivatedAbilities(List<ActivatedAbility> abilities,
                                                                     List<TextReplacement> replacements) {
        return abilities.isEmpty() || replacements.isEmpty() ? abilities : applyAll(abilities, replacements);
    }

    /**
     * The activated abilities {@code permanent}'s own card gives it on the battlefield, as its text now reads: with the
     * text changes made to it and any global color-word change, in the printed order. An ability granted to it isn't part
     * of its text, so those changes never apply to it (CR 612.3).
     */
    public static List<ActivatedAbility> readActivatedAbilities(GameData gameData, Permanent permanent) {
        List<ActivatedAbility> printed = permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD);
        return printed.isEmpty() ? printed : transformActivatedAbilities(printed,
                inOrder(gameData.textReplacements(permanent.getId()), globalColorWordReplacements(gameData)));
    }

    /**
     * The object's own replacements, then the global ones; a timestamped own change is newer than the global rewrite
     * only if it was made later, so then the two lists are applied together in timestamp order (CR 613.7). The sort is
     * stable, so untimed own replacements stay ahead of the global ones.
     */
    public static List<TextReplacement> inOrder(List<TextReplacement> own, List<TextReplacement> global) {
        if (global.isEmpty()) {
            return own;
        }
        List<TextReplacement> inOrder = new ArrayList<>(own);
        inOrder.addAll(global);
        if (own.stream().anyMatch(replacement -> replacement.timestamp() > 0)) {
            inOrder.sort(Comparator.comparingLong(TextReplacement::timestamp));
        }
        return inOrder;
    }

    /**
     * Applies the given text replacements to the effect in order, returning the rewritten
     * effect — or the same instance when no replacement changes it.
     */
    public static CardEffect transform(CardEffect effect, List<TextReplacement> replacements) {
        return applyAll(effect, replacements);
    }

    private static <T> T applyAll(T value, List<TextReplacement> replacements) {
        T result = value;
        for (TextReplacement replacement : replacements) {
            Substitution substitution = resolve(replacement);
            if (substitution != null) {
                result = apply(result, substitution);
            }
        }
        return result;
    }

    /** The target restriction {@code filter} with its words changed, whatever it restricts (a permanent, a spell, a card). */
    public static TargetFilter transformTargetFilter(TargetFilter filter, List<TextReplacement> replacements) {
        return applyAll(filter, replacements);
    }

    public static Set<Keyword> transformKeywords(Set<Keyword> keywords, List<TextReplacement> replacements) {
        return applyAll(keywords, replacements);
    }

    /**
     * {@code printed}, the subtypes on an object's type line, as they read after {@code replacements} in the order they
     * were made: a basic land type or creature type word there is changed too (CR 612.1, 612.2).
     */
    public static List<CardSubtype> transformSubtypes(List<CardSubtype> printed, List<TextReplacement> replacements) {
        List<CardSubtype> read = printed;
        for (TextReplacement replacement : replacements) {
            CardSubtype from = subtypeForWord(replacement.fromWord());
            CardSubtype to = subtypeForWord(replacement.toWord());
            if (from != null && to != null && read.contains(from)) {
                read = read.stream().map(subtype -> subtype == from ? to : subtype).distinct().toList();
            }
        }
        return read;
    }

    /**
     * The subtypes on the type line of {@code card}, a card outside the battlefield: a spell on the stack has those its
     * text changes left it ({@code GameData.spellTextReplacements}), any other card its printed ones. The one read of a
     * spell's own subtypes.
     */
    public static List<CardSubtype> typeLineSubtypes(GameData gameData, Card card) {
        List<TextReplacement> changes = gameData == null ? null : gameData.spellTextReplacements.get(card.getId());
        return changes == null ? card.getSubtypes() : transformSubtypes(card.getSubtypes(), changes);
    }

    private static CardSubtype subtypeForWord(String word) {
        CardSubtype landType = basicLandTypeForWord(word);
        return landType != null ? landType : creatureTypeForWord(word);
    }

    /** The basic land type a text-change word denotes, or {@code null} for color words. */
    public static CardSubtype basicLandTypeForWord(String word) {
        return BASIC_LAND_WORDS.get(word);
    }

    /** The creature type denoted by a text-change word, or null for other words. */
    public static CardSubtype creatureTypeForWord(String word) {
        return CREATURE_TYPE_WORDS.get(word);
    }

    private static Substitution resolve(TextReplacement replacement) {
        String from = replacement.fromWord();
        String to = replacement.toWord();
        if (COLOR_WORDS.containsKey(from) && COLOR_WORDS.containsKey(to)) {
            return new Substitution(from, to, COLOR_WORDS.get(from), COLOR_WORDS.get(to), null, null);
        }
        for (Map<String, CardSubtype> words : List.of(BASIC_LAND_WORDS, CREATURE_TYPE_WORDS)) {
            if (words.containsKey(from) && words.containsKey(to)) {
                return new Substitution(from, to, null, null, words.get(from), words.get(to));
            }
        }
        return null;
    }

    /**
     * {@code value} with the words of {@code substitution} changed wherever it holds them: an effect, and every amount,
     * condition, filter, subject and wrapped effect inside it, is a record, so its color, subtype and landwalk keyword
     * components are read through the change and the record made again when one differs. Collections are read element by
     * element. An activated ability (one
     * of the object's own, or one its text quotes) is read part by part ({@link ActivatedAbility#withChangedText}). Any
     * other object (a card, a function) is returned as it is.
     */
    @SuppressWarnings("unchecked")
    private static <T> T apply(T value, Substitution substitution) {
        return (T) switch (value) {
            case null -> null;
            case CardColor color -> color == substitution.fromColor() ? substitution.toColor() : color;
            case CardSubtype subtype -> subtype == substitution.fromSubtype() ? substitution.toSubtype() : subtype;
            case Keyword keyword -> replaceLandwalk(keyword, substitution);
            case List<?> list -> applyToElements(list, substitution);
            case Set<?> set -> applyToElements(set, substitution);
            case Map<?, ?> map -> applyToEntries(map, substitution);
            case Record record -> applyToComponents(record, substitution);
            case ActivatedAbility ability -> ability.withChangedText(part -> part instanceof String text
                    ? replaceWords(text, substitution) : apply(part, substitution));
            default -> value;
        };
    }

    private static Record applyToComponents(Record record, Substitution substitution) {
        WordedRecord type = WORDED_RECORDS.get(record.getClass());
        Object[] values = null;
        for (WordedRecord.Component component : type.worded()) {
            Object before = component.read(record);
            Object after = component.label() ? replaceWords((String) before, substitution) : apply(before, substitution);
            if (after != before) {
                values = values != null ? values : type.values(record);
                values[component.index()] = after;
            }
        }
        if (values == null) {
            return record;
        }
        Record rewritten = type.create(values);
        if (record instanceof CardEffect original) {
            TextChangedEffects.record((CardEffect) rewritten, original);
        }
        return rewritten;
    }

    /** {@code elements} with each element's words changed, the same instance when none has one that changes. */
    private static Collection<?> applyToElements(Collection<?> elements, Substitution substitution) {
        if (elements.isEmpty() || namesNoSingleWord(elements)) {
            return elements;
        }
        if (elements.size() == COLOR_WORDS.size() - 1 && elements.iterator().next() instanceof CardColor) {
            return applyToColorsOtherThanOne(elements, substitution);
        }
        List<Object> result = new ArrayList<>(elements.size());
        boolean changed = false;
        for (Object element : elements) {
            Object rewritten = apply(element, substitution);
            changed |= rewritten != element;
            result.add(rewritten);
        }
        if (!changed) {
            return elements;
        }
        return elements instanceof Set<?> ? new LinkedHashSet<>(result) : result;
    }

    /** Four of the five colors stand for "a color other than white": the word is the color that isn't there. */
    private static Collection<?> applyToColorsOtherThanOne(Collection<?> colors, Substitution substitution) {
        if (substitution.fromColor() == null || colors.contains(substitution.fromColor())) {
            return colors;
        }
        List<CardColor> others = Stream.of(CardColor.values())
                .filter(color -> color != substitution.toColor())
                .toList();
        return colors instanceof Set<?> ? new LinkedHashSet<>(others) : others;
    }

    /** A map's keys and values with their words changed; unchanged when two keys would become the same word. */
    private static Map<?, ?> applyToEntries(Map<?, ?> map, Substitution substitution) {
        Map<Object, Object> result = new LinkedHashMap<>();
        boolean changed = false;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object key = apply(entry.getKey(), substitution);
            Object value = apply(entry.getValue(), substitution);
            changed |= key != entry.getKey() || value != entry.getValue();
            if (result.containsKey(key)) {
                return map;
            }
            result.put(key, value);
        }
        return changed ? result : map;
    }

    /**
     * Whether a collection of colors or subtypes stands for a term that names none of them, so no word of it can be
     * changed: every color ("colored"), every basic land type, the outlaws (CR 700.12), or a list of the types a player
     * may choose from.
     */
    private static boolean namesNoSingleWord(Collection<?> elements) {
        Object first = elements.iterator().next();
        if (first instanceof CardColor) {
            return elements.size() == COLOR_WORDS.size();
        }
        return first instanceof CardSubtype && (elements.size() > MOST_SUBTYPES_NAMED
                || elements.size() == OUTLAWS.size() && elements.containsAll(OUTLAWS)
                || elements.size() == BASIC_LAND_WORDS.size() && elements.containsAll(BASIC_LAND_WORDS.values()));
    }

    /** {@code text} with the substitution's word replaced where it stands alone, as printed or in lower case. */
    private static String replaceWords(String text, Substitution substitution) {
        if (text == null) {
            return null;
        }
        String result = text.replaceAll("\\b" + substitution.fromWord() + "\\b", substitution.toWord())
                .replaceAll("\\b" + substitution.fromWord().toLowerCase(Locale.ROOT) + "\\b",
                        substitution.toWord().toLowerCase(Locale.ROOT));
        return result.equals(text) ? text : result;
    }

    /** A landwalk keyword names a land type ("islandwalk", CR 702.14a); no other keyword holds a changeable word. */
    private static Keyword replaceLandwalk(Keyword keyword, Substitution substitution) {
        if (substitution.fromSubtype() == null || LANDWALK_BY_LAND_TYPE.get(substitution.fromSubtype()) != keyword) {
            return keyword;
        }
        return LANDWALK_BY_LAND_TYPE.getOrDefault(substitution.toSubtype(), keyword);
    }

    /**
     * How to read and remake a record type: the components that may hold a word ({@link NotRulesText} ones, and those
     * whose type can hold none, are left out) and the canonical constructor.
     */
    private record WordedRecord(Constructor<?> constructor, List<Method> accessors, List<Component> worded) {

        private record Component(int index, Method accessor, boolean label) {

            private Object read(Record record) {
                return invoke(accessor, record);
            }
        }

        private static WordedRecord of(Class<?> type) {
            RecordComponent[] components = type.getRecordComponents();
            List<Method> accessors = new ArrayList<>(components.length);
            List<Component> worded = new ArrayList<>();
            for (int i = 0; i < components.length; i++) {
                Method accessor = components[i].getAccessor();
                accessor.setAccessible(true);
                accessors.add(accessor);
                boolean label = components[i].isAnnotationPresent(RulesTextLabel.class);
                if (label || !components[i].isAnnotationPresent(NotRulesText.class) && mayHoldWord(components[i].getType())) {
                    worded.add(new Component(i, accessor, label));
                }
            }
            try {
                Constructor<?> constructor = type.getDeclaredConstructor(
                        Stream.of(components).map(RecordComponent::getType).toArray(Class<?>[]::new));
                constructor.setAccessible(true);
                return new WordedRecord(constructor, accessors, worded);
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException("No canonical constructor: " + type.getName(), e);
            }
        }

        private static boolean mayHoldWord(Class<?> type) {
            if (type == CardColor.class || type == CardSubtype.class || type == Keyword.class) {
                return true;
            }
            return !type.isPrimitive() && !type.isEnum() && type != String.class && type != UUID.class
                    && !Number.class.isAssignableFrom(type) && type != Boolean.class;
        }

        private Object[] values(Record record) {
            Object[] values = new Object[accessors.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = invoke(accessors.get(i), record);
            }
            return values;
        }

        private Record create(Object[] values) {
            try {
                return (Record) constructor.newInstance(values);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Can't rewrite " + constructor.getDeclaringClass().getName(), e);
            }
        }

        private static Object invoke(Method accessor, Record record) {
            try {
                return accessor.invoke(record);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Can't read " + accessor, e);
            }
        }
    }
}
