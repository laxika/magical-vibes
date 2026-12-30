package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardStaticEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.LosesStaticAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticEffectTypes;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.combat.CombatHelper;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Answers which static abilities are in force: those a permanent has, printed or granted to it, while it has them
 * (CR 604.2), those of a face-up plane or phenomenon (CR 901.7) and those of an emblem (CR 114.4). Conditions are
 * judged and sequences flattened, so a caller sees only effects that apply now, with the text as it reads now
 * (CR 612.1). A rule another object applies to a permanent without giving it an ability is among them too; triggered
 * abilities, and the keywords and protection colors the layers keep apart, are not. Neither are schemes, whose static
 * abilities only the layers read.
 *
 * <p><b>Inside the layers the answer isn't final.</b> While a layered pass builds its board, or a permanent's static bonus
 * is being assembled ({@link GameQueryService#isStaticEvaluationActive()}), a permanent has only the abilities granted
 * to it so far: later effects of the pass, and grants only the assembly makes (inside a condition), are missing, and
 * abilities that a later effect takes away are still there. Such an answer is right for the effect being applied and
 * must not be kept or used for a question asked outside.
 *
 * <p>A question about a type first passes over every object that can't answer for it ({@link StaticEffectTypes}), which
 * is most questions on most boards. Test JVMs compare each answer with one that passes over nothing.
 */
@Component
public class StaticAbilitiesInForce {

    /** Test JVMs run with {@code -DverifyStaticEffectTypes=true}. */
    private static final boolean TYPES_VERIFIED = Boolean.getBoolean("verifyStaticEffectTypes");

    @Autowired
    @Lazy
    private GameQueryService gameQueryService;

    @Autowired
    @Lazy
    private LayerSystemService layerSystemService;

    @Autowired
    @Lazy
    private ConditionEvaluationService conditionEvaluationService;

    /**
     * One static effect in force.
     *
     * @param effect       the effect, without the condition or sequence it came in
     * @param permanent    the permanent it is in force for: the one that has it, or {@code null} for a plane's or an
     *                     emblem's
     * @param card         that permanent's card, the plane's, or the emblem's source, which may be {@code null}
     * @param sourceId     the id of that permanent or {@link PlanarObject}, {@code null} for an emblem, which has none
     * @param controllerId "you"
     * @param key          tells the effect from every other one of the answer, and stays the same while its source keeps
     *                     its abilities, so a player who orders effects can name it
     * @param timestamp    that permanent's, plane's or emblem's
     * @param source       the source in a prompt: a face-down permanent is named only to the players who may look at it
     *                     (CR 708.5)
     */
    public record InForce<T extends CardEffect>(T effect, Permanent permanent, Card card, UUID sourceId,
                                                UUID controllerId, String key, long timestamp,
                                                GameText source) {

        /** The id of {@link #card}, {@code null} for an emblem without one. */
        public UUID cardId() {
            return card == null ? null : card.getId();
        }

        /** The id of the card the source itself is, whatever it copies or has turned into: what "another" leaves out. */
        public UUID originalCardId() {
            return permanent == null ? cardId() : permanent.getOriginalCard().getId();
        }

        /** Tells the source from every other one, an emblem too. */
        public String sourceKey() {
            return key.substring(0, key.indexOf('/'));
        }

        /** The name of {@link #card}, hidden from nobody: only for what the controller alone reads. */
        public String sourceName() {
            return card == null || card.getName() == null ? "Emblem" : card.getName();
        }

        /** The context its conditions are judged in. */
        public ConditionContext conditionContext() {
            return permanent != null ? ConditionContext.forStaticEffect(permanent, controllerId)
                    : ConditionContext.forCommandZoneStaticEffect(card, controllerId);
        }
    }

    /**
     * Every static effect of {@code type} in force: the permanents' in turn order and then each battlefield's order,
     * each permanent's own before the granted ones, then the emblems', then the planes'.
     */
    public <T extends CardEffect> List<InForce<T>> all(GameData gameData, Class<T> type) {
        return inForce(gameData, null, type);
    }

    /** As {@link #all}, for the permanents and emblems {@code playerId} controls and, for the planar controller, the planes. */
    public <T extends CardEffect> List<InForce<T>> controlledBy(GameData gameData, UUID playerId, Class<T> type) {
        return playerId == null ? List.of() : inForce(gameData, playerId, type);
    }

    /** Whether a static effect of {@code type} is in force anywhere. */
    public boolean any(GameData gameData, Class<? extends CardEffect> type) {
        return !all(gameData, type).isEmpty();
    }

    /** Whether a static effect of {@code type} is in force for {@code permanent}, its own or a granted one. */
    public boolean has(GameData gameData, Permanent permanent, Class<? extends CardEffect> type) {
        return !of(gameData, permanent, type).isEmpty();
    }

    /** The static effects of {@code type} in force for {@code permanent}, its own before the granted ones. */
    public <T extends CardEffect> List<T> of(GameData gameData, Permanent permanent, Class<T> type) {
        return of(gameData, permanent, gameQueryService.findPermanentController(gameData, permanent.getId()), type);
    }

    /** As {@link #of(GameData, Permanent, Class)}, for a caller that knows the permanent's controller. */
    public <T extends CardEffect> List<T> of(GameData gameData, Permanent permanent, UUID controllerId, Class<T> type) {
        List<T> found = new ArrayList<>();
        addOwn(gameData, permanent, controllerId, type, found);
        // Inside a pass the permanent's bonus is at hand; without one, asking for it costs more than the board's types.
        if (layerSystemService.activePass(gameData) != null || anyGrants(gameData, type)) {
            addOfType(granted(gameData, permanent, controllerId), type, found);
        } else if (TYPES_VERIFIED) {
            verifyNone(type, "granted", granted(gameData, permanent, controllerId));
        }
        return found;
    }

    /**
     * The static effects of {@code type} from {@code permanent}'s own abilities: for a rule that treats those apart from
     * the granted ones, such as one that takes only the printed protection away.
     */
    public <T extends CardEffect> List<T> ownOf(GameData gameData, Permanent permanent, UUID controllerId, Class<T> type) {
        List<T> found = new ArrayList<>();
        addOwn(gameData, permanent, controllerId, type, found);
        return found;
    }

    private <T extends CardEffect> void addOwn(GameData gameData, Permanent permanent, UUID controllerId, Class<T> type,
                                               List<T> found) {
        if (LayerSystemService.currentCard(gameData, permanent).getStaticEffectTypes().mayHold(type)) {
            addOfType(own(gameData, permanent, controllerId), type, found);
        } else if (TYPES_VERIFIED) {
            // Without judging conditions: this one may ask from inside one of the permanent's own.
            List<CardEffect> possible = new ArrayList<>();
            LayerSystemService.currentCard(gameData, permanent).getStaticEffects()
                    .forEach(effect -> addPossible(effect, possible));
            verifyNone(type, "own", possible);
        }
    }

    /** The static effects of {@code type} other objects grant {@code permanent}. */
    public <T extends CardEffect> List<T> grantedTo(GameData gameData, Permanent permanent, Class<T> type) {
        List<T> found = new ArrayList<>();
        addOfType(granted(gameData, permanent, gameQueryService.findPermanentController(gameData, permanent.getId())),
                type, found);
        return found;
    }

    /**
     * The static effects of {@code type} in force for the Auras, Equipment and Fortifications attached to {@code host}:
     * their own abilities (CR 604.2), so {@code host} losing its abilities doesn't end them. What an attachment is
     * granted is left out: it is about the attachment itself (Guardian Beast's rule for an Equipment). None for an
     * attachment whose effects its host's controller ignores this turn (Volrath's Curse).
     */
    public <T extends CardEffect> List<InForce<T>> attachedTo(GameData gameData, Permanent host, Class<T> type) {
        Map<Permanent, UUID> attachments = new LinkedHashMap<>();
        for (UUID controllerId : gameData.orderedPlayerIds) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(controllerId, List.of())) {
                if (permanent.isAttached() && host.getId().equals(permanent.getAttachedTo())) {
                    attachments.put(permanent, controllerId);
                }
            }
        }
        if (attachments.isEmpty()) {
            return List.of();
        }
        UUID hostControllerId = gameQueryService.findPermanentController(gameData, host.getId());
        return gameQueryService.withQueryScope(gameData, () -> {
            List<InForce<T>> found = new ArrayList<>();
            attachments.forEach((attachment, controllerId) -> {
                if (!gameData.ignoresEffectOf(attachment.getId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class,
                        hostControllerId)) {
                    List<T> effects = new ArrayList<>();
                    addOfType(own(gameData, attachment, controllerId), type, effects);
                    addOf(gameData, attachment, controllerId, effects, type, found);
                }
            });
            return found;
        });
    }

    private static <T extends CardEffect> void addOfType(List<CardEffect> effects, Class<T> type, List<T> found) {
        for (CardEffect effect : effects) {
            if (type.isInstance(effect)) {
                found.add(type.cast(effect));
            }
        }
    }

    private static void verifyNone(Class<? extends CardEffect> type, String kind, List<CardEffect> effects) {
        verify(type, kind, List.of(), effects.stream().filter(type::isInstance).toList());
    }

    /** Adds what of {@code effect} could apply, whatever its conditions say. */
    private static void addPossible(CardEffect effect, List<CardEffect> possible) {
        switch (effect) {
            case ConditionalEffect conditional -> addPossible(conditional.wrapped(), possible);
            case EnchantedPermanentConditionalEffect conditional -> {
                if (conditional.ifMatch() != null) addPossible(conditional.ifMatch(), possible);
                if (conditional.ifNotMatch() != null) addPossible(conditional.ifNotMatch(), possible);
            }
            case SequenceEffect sequence -> sequence.steps().forEach(step -> addPossible(step, possible));
            default -> possible.add(effect);
        }
    }

    private <T extends CardEffect> List<InForce<T>> inForce(GameData gameData, UUID playerId, Class<T> type) {
        List<InForce<T>> found = new ArrayList<>();
        List<Held<T>> own = own(gameData, playerId, type);
        List<Held<T>> granted = granted(gameData, playerId, type);
        if (!own.isEmpty() || !granted.isEmpty()) {
            for (UUID controllerId : controllers(gameData, playerId)) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
                if (battlefield == null) continue;
                for (Permanent permanent : battlefield) {
                    List<T> effects = new ArrayList<>();
                    addOf(permanent, own, effects);
                    addOf(permanent, granted, effects);
                    addOf(gameData, permanent, controllerId, effects, type, found);
                }
            }
        }
        List<Emblem> emblems = List.copyOf(gameData.emblems);
        for (int i = 0; i < emblems.size(); i++) {
            Emblem emblem = emblems.get(i);
            if (playerId == null || playerId.equals(emblem.controllerId())) {
                addOfCommandZone(gameData, emblem.sourceCard(), null, emblem.staticEffects(), emblem.controllerId(),
                        type, "emblem-" + i, emblem.timestamp(), emblem.source(), found);
            }
        }
        if (gameData.planechase != null && (playerId == null || playerId.equals(gameData.planechase.controllerId))) {
            for (PlanarObject plane : gameData.planechase.faceUp) {
                if (plane.getCard().getStaticEffectTypes().mayHold(type)) {
                    addOfCommandZone(gameData, plane.getCard(), plane.getId(), plane.getCard().getStaticEffects(),
                            gameData.planechase.controllerId, type, plane.getId().toString(), plane.getTimestamp(),
                            GameText.of(GameText.ObjectRef.visible(plane.getCard())), found);
                }
            }
        }
        return found;
    }

    private static <T extends CardEffect> void addOf(Permanent permanent,
                                                     List<Held<T>> effects,
                                                     List<T> found) {
        for (Held<T> active : effects) {
            if (active.permanent() == permanent) {
                found.add(active.effect());
            }
        }
    }

    private static <T extends CardEffect> void addOf(GameData gameData, Permanent permanent, UUID controllerId,
                                                     List<T> effects, Class<T> type, List<InForce<T>> found) {
        for (int i = 0; i < effects.size(); i++) {
            found.add(new InForce<>(effects.get(i), permanent, permanent.getCard(), permanent.getId(), controllerId,
                    key(permanent.getId().toString(), type, i), permanent.getTimestamp(),
                    GameText.of(FaceDownVisibility.ref(gameData, permanent))));
        }
    }

    private <T extends CardEffect> void addOfCommandZone(GameData gameData, Card card, UUID sourceId,
                                                         List<CardEffect> effects, UUID controllerId, Class<T> type, String sourceKey,
                                                         long timestamp, GameText source, List<InForce<T>> found) {
        List<CardEffect> active = new ArrayList<>();
        for (CardEffect effect : effects) {
            addActive(gameData, null, card, controllerId, effect, active);
        }
        List<T> ofType = new ArrayList<>();
        addOfType(active, type, ofType);
        for (int i = 0; i < ofType.size(); i++) {
            found.add(new InForce<>(ofType.get(i), null, card, sourceId, controllerId, key(sourceKey, type, i),
                    timestamp, source));
        }
    }

    private static String key(String sourceKey, Class<? extends CardEffect> type, int number) {
        return sourceKey + "/" + type.getSimpleName() + "/" + number;
    }

    /** A static effect in force and the permanent that has it. */
    private record Held<T extends CardEffect>(T effect, Permanent permanent) {
    }

    /**
     * The static effects of {@code type} from the permanents' own abilities, on every battlefield or on that of
     * {@code playerId}, in turn order and then each battlefield's order.
     */
    private <T extends CardEffect> List<Held<T>> own(GameData gameData, UUID playerId, Class<T> type) {
        List<Held<T>> found = anyPrints(gameData, playerId, type)
                ? collectOwn(gameData, playerId, type, true) : List.of();
        if (TYPES_VERIFIED) {
            verify(type, "own", found, collectOwn(gameData, playerId, type, false));
        }
        return found;
    }

    /** The static effects of {@code type} other objects have the permanents have, in the order of {@link #own}. */
    private <T extends CardEffect> List<Held<T>> granted(GameData gameData, UUID playerId, Class<T> type) {
        List<Held<T>> found = anyGrants(gameData, type)
                ? collectGranted(gameData, playerId, type) : List.of();
        if (TYPES_VERIFIED && found.isEmpty()) {
            verify(type, "granted", found, collectGranted(gameData, playerId, type));
        }
        return found;
    }

    private static void verify(Class<?> type, String kind, List<?> found, List<?> complete) {
        if (!found.equals(complete)) {
            throw new IllegalStateException("The static effect types of an object leave out " + kind + " "
                    + type.getSimpleName() + ": found " + found.size() + " of " + complete.size() + " " + complete);
        }
    }

    private static List<UUID> controllers(GameData gameData, UUID playerId) {
        return playerId == null ? gameData.orderedPlayerIds : List.of(playerId);
    }

    private boolean anyPrints(GameData gameData, UUID playerId, Class<? extends CardEffect> type) {
        StaticEffectTypes board = boardTypes(gameData);
        if (board != null && !board.mayHold(type)) {
            return false;
        }
        for (UUID controllerId : controllers(gameData, playerId)) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (LayerSystemService.currentCard(gameData, permanent).getStaticEffectTypes().mayHold(type)) {
                    return true;
                }
            }
        }
        return false;
    }

    private <T extends CardEffect> List<Held<T>> collectOwn(
            GameData gameData, UUID playerId, Class<T> type, boolean byTypes) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<Held<T>> found = new ArrayList<>();
            for (UUID controllerId : controllers(gameData, playerId)) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
                if (battlefield == null) continue;
                for (Permanent permanent : battlefield) {
                    if (byTypes && !LayerSystemService.currentCard(gameData, permanent).getStaticEffectTypes()
                            .mayHold(type)) continue;
                    for (CardEffect effect : own(gameData, permanent, controllerId)) {
                        if (type.isInstance(effect)) {
                            found.add(new Held<>(type.cast(effect), permanent));
                        }
                    }
                }
            }
            return found;
        });
    }

    private <T extends CardEffect> List<Held<T>> collectGranted(
            GameData gameData, UUID playerId, Class<T> type) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<Held<T>> found = new ArrayList<>();
            for (UUID controllerId : controllers(gameData, playerId)) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
                if (battlefield == null) continue;
                for (Permanent permanent : battlefield) {
                    for (CardEffect effect : granted(gameData, permanent, controllerId)) {
                        if (type.isInstance(effect)) {
                            found.add(new Held<>(type.cast(effect), permanent));
                        }
                    }
                }
            }
            return found;
        });
    }

    /**
     * The effects of {@code permanent}'s own static abilities in force under {@code controllerId}. Judged once per pass
     * ({@link LayerSystemService.Pass#activeStaticEffects}), except inside the layers, whose answers aren't final.
     */
    private List<CardEffect> own(GameData gameData, Permanent permanent, UUID controllerId) {
        LayerSystemService.Pass pass = layerSystemService.activePass(gameData);
        if (pass == null || GameQueryService.isStaticEvaluationActive()) {
            return judgeOwn(gameData, permanent, controllerId);
        }
        return pass.activeStaticEffects(permanent, controllerId, () -> judgeOwn(gameData, permanent, controllerId));
    }

    private List<CardEffect> judgeOwn(GameData gameData, Permanent permanent, UUID controllerId) {
        if (permanent.isFaceDown()) {
            return List.of();
        }
        List<CardEffect> declared = LayerSystemService.currentCard(gameData, permanent).getStaticEffects();
        if (declared.isEmpty() || gameQueryService.hasLostPrintedAbilities(gameData, permanent)) {
            return List.of();
        }
        List<CardEffect> active = new ArrayList<>();
        for (CardEffect effect : gameQueryService.asTextChanged(gameData, permanent, declared)) {
            addActive(gameData, permanent, permanent.getCard(), controllerId, effect, active);
        }
        if (active.isEmpty()) {
            return active;
        }
        // "Loses 'prevent all damage that would be dealt to this creature'" (Glittering Lion, CR 613.1f).
        for (FloatingContinuousEffect loss : gameData.floatingEffectsOnPermanent(
                permanent.getId(), LosesStaticAbilitiesEffect.class)) {
            Class<? extends CardEffect> lost = ((LosesStaticAbilitiesEffect) loss.effect()).effectType();
            active.removeIf(effect -> effect.getClass() == lost);
        }
        if (CombatHelper.hasLostPrintedLandwalk(gameData, permanent)) {
            active.removeIf(CharacteristicState::isLandwalk);
        }
        return active;
    }

    private List<CardEffect> granted(GameData gameData, Permanent permanent, UUID controllerId) {
        List<CardEffect> grants;
        if (GameQueryService.isStaticEvaluationActive()) {
            LayerSystemService.Pass pass = layerSystemService.activePass(gameData);
            CharacteristicState state = pass == null || pass.board() == null ? null
                    : pass.board().states().get(permanent.getId());
            grants = state == null ? List.of() : state.getGrantedStaticEffects();
        } else {
            grants = gameQueryService.computeStaticBonus(gameData, permanent).grantedEffects();
        }
        if (grants.isEmpty()) {
            return grants;
        }
        List<CardEffect> active = new ArrayList<>();
        for (CardEffect effect : List.copyOf(grants)) {
            // The mark of a triggered ability the permanent has, not a static one.
            if (!(effect instanceof GrantTriggeredAbilityEffect)) {
                addActive(gameData, permanent, permanent.getCard(), controllerId, effect, active);
            }
        }
        return active;
    }

    /** Adds what of {@code effect} applies now; {@code permanent} is {@code null} for a plane's or an emblem's. */
    private void addActive(GameData gameData, Permanent permanent, Card card, UUID controllerId, CardEffect effect,
                           List<CardEffect> active) {
        if (effect instanceof ConditionalEffect conditional) {
            ConditionContext context = permanent != null ? ConditionContext.forStaticEffect(permanent, controllerId)
                    : ConditionContext.forCommandZoneStaticEffect(card, controllerId);
            if (conditionEvaluationService.isMet(gameData, conditional.condition(), context)) {
                addActive(gameData, permanent, card, controllerId, conditional.wrapped(), active);
            }
        } else if (effect instanceof EnchantedPermanentConditionalEffect conditional) {
            Permanent host = permanent == null || !permanent.isAttached() ? null
                    : gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
            CardEffect branch = host == null ? null
                    : gameQueryService.matchesEnchantedPermanentPredicate(gameData, permanent, controllerId, host,
                    conditional.filter()) ? conditional.ifMatch() : conditional.ifNotMatch();
            if (branch != null) {
                addActive(gameData, permanent, card, controllerId, branch, active);
            }
        } else if (effect instanceof SequenceEffect sequence) {
            for (CardEffect step : sequence.steps()) {
                addActive(gameData, permanent, card, controllerId, step, active);
            }
        } else {
            active.add(effect);
        }
    }

    /**
     * The types of static effect the board can answer for, collected once per finished pass; {@code null} without one,
     * where collecting them costs more than looking for the one type.
     */
    private StaticEffectTypes boardTypes(GameData gameData) {
        LayerSystemService.Pass pass = layerSystemService.activePass(gameData);
        return pass == null || !pass.isBoardReady() ? null : pass.staticEffectTypes(() -> {
            Set<Class<? extends CardEffect>> own = new HashSet<>();
            gameData.forEachPermanent((controllerId, permanent) ->
                    own.addAll(LayerSystemService.currentCard(gameData, permanent).getStaticEffectTypes().own()));
            Set<Class<? extends CardEffect>> granted = new HashSet<>();
            anyGrantedTypes(gameData, types -> {
                granted.addAll(types);
                return false;
            });
            return new StaticEffectTypes(own, granted, Set.of());
        });
    }

    /** Whether anything the layers read can have a permanent have an effect of {@code type}. */
    private boolean anyGrants(GameData gameData, Class<? extends CardEffect> type) {
        StaticEffectTypes board = boardTypes(gameData);
        return board != null ? board.mayGrant(type)
                : anyGrantedTypes(gameData, types -> StaticEffectTypes.mayGrant(types, type));
    }

    /**
     * Whether {@code test} accepts the types one of the objects grants whose effects the layers read: the sources
     * {@link LayerSystemService} collects its effects from. An emblem's grants are triggered abilities only.
     */
    private boolean anyGrantedTypes(GameData gameData, Predicate<Set<Class<? extends CardEffect>>> test) {
        LayerSystemService.Pass pass = layerSystemService.activePass(gameData);
        Permanent entering = pass == null ? null : pass.enteringPermanent();
        if (entering != null && anyTypesBroughtBy(gameData, entering, test)) {
            return true;
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                for (Permanent permanent : battlefield) {
                    if (anyTypesBroughtBy(gameData, permanent, test)) return true;
                }
            }
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard != null) {
                for (Card card : graveyard) {
                    if (card.getStaticEffectTypes().mayHold(GraveyardStaticEffect.class)
                            && test.test(card.getStaticEffectTypes().granted())) return true;
                }
            }
            for (Card scheme : gameData.faceUpSchemes(playerId)) {
                if (test.test(scheme.getStaticEffectTypes().granted())) return true;
            }
        }
        for (StackEntry spell : LayerSystemService.stackStaticSources(gameData)) {
            if (test.test(spell.getCard().getStaticEffectTypes().granted())) return true;
        }
        if (gameData.planechase != null) {
            for (PlanarObject plane : gameData.planechase.faceUp) {
                if (test.test(plane.getCard().getStaticEffectTypes().granted())) return true;
            }
        }
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (test.test(floating.effect().grantedStaticEffectTypes())) return true;
            }
        }
        return false;
    }

    /**
     * As {@link #anyGrantedTypes}, for {@code permanent}'s own abilities, those its card perpetually gained, its
     * counters and its being suspected.
     */
    private static boolean anyTypesBroughtBy(GameData gameData, Permanent permanent,
                                             Predicate<Set<Class<? extends CardEffect>>> test) {
        if (test.test(LayerSystemService.currentCard(gameData, permanent).getStaticEffectTypes().granted())
                || permanent.isSuspected() && test.test(Set.of(CantBlockEffect.class))) {
            return true;
        }
        for (CounterType counter : permanent.getCounters().keySet()) {
            if (counter.hexproofFromColor() != null) {
                if (test.test(Set.of(TargetingRestrictionEffect.class))) return true;
                break;
            }
        }
        return anyPerpetualTypes(gameData, permanent.getCard(), test)
                || permanent.getOriginalCard() != null && permanent.getOriginalCard() != permanent.getCard()
                && anyPerpetualTypes(gameData, permanent.getOriginalCard(), test);
    }

    private static boolean anyPerpetualTypes(GameData gameData, Card card,
                                             Predicate<Set<Class<? extends CardEffect>>> test) {
        for (Ability ability : gameData.perpetualAbilities(card.getId())) {
            if (ability instanceof StaticAbility statik) {
                for (CardEffect effect : statik.effects()) {
                    if (test.test(StaticEffectTypes.givenWith(effect))) return true;
                }
            }
        }
        return false;
    }
}
