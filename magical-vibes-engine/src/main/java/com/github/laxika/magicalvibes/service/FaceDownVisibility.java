package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameLogSegment;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileFromHandToImprintEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPlayerHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardFaceDownInsteadOfDrawReplacement;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardsToExileFaceDownPileEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.event.VisualCueService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The one rule for whether a spell or ability on the stack, or a permanent, gives away a face-down card (CR 708.2,
 * 708.5): the stack views, the name prompts, the game log and every text that names such an object ask it.
 *
 * <p>It is also the only factory of {@link GameText.ObjectRef}, the reference a {@link GameText} names an object by:
 * {@link #ref(GameData, Permanent)}, {@link #ref(GameData, StackEntry)}, {@link #ref(GameData, Card)},
 * {@link #exiledRef(GameData, UUID)} and {@link #descriptionRef(GameData, StackEntry)} work out who may look at the
 * object as the text is built, over every seat, with the same rules as {@link #maySee}, {@link #maySeeOnStack} and
 * {@link #exileViewers(GameData, UUID)}. Make the reference while the object still exists (CR 400.7).
 *
 * <p>The {@code String}-returning {@code publicName}, {@code nameShownTo}, {@code descriptionShownTo} and
 * {@code sourceName} are deprecated for removal: nothing outside this class calls them any more. Text names an object
 * through a reference, rendered with {@link GameText#renderPublic()} where every player reads it.
 */
public final class FaceDownVisibility {

    private static final String FACE_DOWN_CARD = "a face-down card";

    private FaceDownVisibility() {
    }

    /**
     * Whether the stack shows the name of {@code entry}'s card: not a spell cast face down (CR 708.4), nor the source
     * of an ability that is or last was face down on the battlefield (CR 708.2) or lies face down in exile (CR 406.3).
     */
    public static boolean showsNameOnStack(GameData gameData, StackEntry entry) {
        Card card = entry.getCard();
        if (card == null || entry.isCastFaceDown()) {
            return false;
        }
        if (!isAbility(entry)) {
            return true;
        }
        if (gameData.isExiledFaceDown(card.getId()) || VisualCueService.Source.of(gameData, entry).name() == null) {
            return false;
        }
        // An ability may name its source by the card alone, without the permanent.
        return findFaceDownPermanent(gameData, card.getId()) == null;
    }

    /**
     * Whether {@code viewerId}, or nobody in particular when null, may see {@code entry}'s card: everybody when the
     * stack shows its name, else the player who may look at it, which is the controller of the face-down spell or
     * permanent (CR 708.5) or a player allowed to look at the exiled card (CR 406.3), and whoever controls that
     * player (CR 724.4).
     */
    public static boolean maySeeOnStack(GameData gameData, StackEntry entry, UUID viewerId) {
        Card card = entry.getCard();
        if (card == null || showsNameOnStack(gameData, entry)) {
            return true;
        }
        if (viewerId == null) {
            return false;
        }
        if (maySeeAs(gameData, entry, viewerId)) {
            return true;
        }
        return viewerId.equals(gameData.mindControllerPlayerId()) && gameData.mindControlledPlayerId() != null
                && maySeeAs(gameData, entry, gameData.mindControlledPlayerId());
    }

    /**
     * Whether {@code viewerId}, or nobody in particular when null, may look at {@code permanent}'s card: everybody
     * while it is face up, else the player who controls it now, phased out or not (CR 708.5), and whoever controls that
     * player (CR 724.4).
     */
    public static boolean maySee(GameData gameData, Permanent permanent, UUID viewerId) {
        if (!permanent.isFaceDown()) {
            return true;
        }
        if (viewerId == null) {
            return false;
        }
        return controls(gameData, viewerId, permanent)
                || viewerId.equals(gameData.mindControllerPlayerId()) && gameData.mindControlledPlayerId() != null
                && controls(gameData, gameData.mindControlledPlayerId(), permanent);
    }

    private static boolean maySeeAs(GameData gameData, StackEntry entry, UUID playerId) {
        if (entry.isCastFaceDown()) {
            return playerId.equals(entry.getControllerId());
        }
        UUID cardId = entry.getCard().getId();
        if (gameData.isExiledFaceDown(cardId)) {
            return mayLookAtExiledCard(gameData, cardId, playerId);
        }
        Permanent source = faceDownSource(gameData, entry);
        return source != null && controls(gameData, playerId, source);
    }

    /**
     * Whether {@code playerId} may look at the card {@code cardId} that is exiled face down (CR 406.3): one of
     * {@link #exileViewers(GameData, UUID)}. Every view, prompt and log line that may show such a card asks this.
     */
    public static boolean mayLookAtExiledCard(GameData gameData, UUID cardId, UUID playerId) {
        return playerId != null && exileViewers(gameData, cardId).contains(playerId);
    }

    /**
     * The id {@code viewerId} is sent for the card {@code cardId}: while it is exiled face down and that player may
     * not look at it, its {@link ExiledCardEntry#hiddenId()}, so an id seen while the card was public doesn't name it
     * (CR 400.7, 406.3); else the card's id. {@link GameData#cardIdOfHiddenExile} maps an answer back.
     */
    public static UUID exiledCardIdShownTo(GameData gameData, UUID cardId, UUID viewerId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        return exiled == null || !exiled.faceDown() || mayLookAtExiledCard(gameData, cardId, viewerId)
                ? cardId : exiled.hiddenId();
    }

    /**
     * The players who may look at the face-down exiled card {@code cardId}, or none when it isn't exiled face down:
     * see {@link #exileViewers(GameData, Permanent, UUID, ExiledCardEntry)}, with the permanent it was exiled with
     * found on the battlefield.
     */
    public static Set<UUID> exileViewers(GameData gameData, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled == null || !exiled.faceDown()) {
            return Set.of();
        }
        for (UUID controllerId : gameData.orderedPlayerIds) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(controllerId, List.of())) {
                // Who may look at it (CR 406.3): the permanent it is exiled with, as it is now.
                if (permanent.getId().equals(exiled.sourcePermanentId())
                        || gameData.imprintedCards.get(permanent.getCard().getId()) == exiled.card()) {
                    return exileViewers(gameData, permanent, controllerId, exiled);
                }
            }
        }
        return exileViewers(gameData, null, null, exiled);
    }

    /**
     * The players who may look at {@code exiled}, a card exiled face down (CR 406.3), the one answer the game view and
     * every prompt read: each player a resolution or control change granted a look ({@code GameData.exileLookViewers}),
     * and, while {@code source} (the permanent it was exiled with, controlled by {@code sourceControllerId}) is on the
     * battlefield, the player who exiled it or else that controller, unless the source's abilities exile it so that
     * nobody may look: a draw replaced by a face-down exile, a face-down pile, a face-down imprint from the hand, an
     * intel counter, a face-down library exile without "you may look", or a hand exiled face down. Whoever controls
     * one of those players may look at it too (CR 724.4).
     */
    public static Set<UUID> exileViewers(GameData gameData, Permanent source, UUID sourceControllerId,
                                         ExiledCardEntry exiled) {
        Set<UUID> viewers = new LinkedHashSet<>();
        if (source != null && grantsImplicitLook(gameData, source.getCard(), exiled)) {
            viewers.add(exiled.exilerId() != null ? exiled.exilerId() : sourceControllerId);
        }
        viewers.addAll(gameData.exileLookViewers(exiled.card().getId()));
        UUID controlled = gameData.mindControlledPlayerId();
        if (controlled != null && viewers.contains(controlled)) {
            viewers.add(gameData.mindControllerPlayerId());
        }
        return viewers;
    }

    private static boolean grantsImplicitLook(GameData gameData, Card source, ExiledCardEntry exiled) {
        if (source.getStaticEffects().stream().anyMatch(ExileTopCardFaceDownInsteadOfDrawReplacement.class::isInstance)
                || source.getOwnEntryEffects().stream()
                .anyMatch(SearchLibraryForCardsToExileFaceDownPileEffect.class::isInstance)
                || gameData.exiledCardHasCounter(exiled.card().getId(), CounterType.INTEL)) {
            return false;
        }
        List<CardEffect> effects = Stream.of(source.getCastingCostsAndSpellEffects().stream(),
                        source.getStaticEffects().stream(), source.getTriggeredEffects().stream(),
                        source.getOwnEntryEffects().stream(),
                        source.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                                .flatMap(ability -> ability.getEffects().stream()))
                .flatMap(stream -> stream)
                .flatMap(FaceDownVisibility::unwrapped)
                .toList();
        return effects.stream().noneMatch(effect -> effect instanceof ExileFromHandToImprintEffect imprint
                        && imprint.faceDown()
                        || effect instanceof ExileTopCardsToSourceEffect exile
                        && exile.faceDown() && !exile.mayLookAtFaceDownCards()
                        || effect instanceof ExileTargetPlayerHandEffect hand && hand.faceDown());
    }

    /** {@code effect} and the steps it wraps: a "you may" choice's effect, a sequence's steps. */
    public static Stream<CardEffect> unwrapped(CardEffect effect) {
        return switch (effect) {
            case MayEffect may -> Stream.concat(Stream.of(effect), unwrapped(may.wrapped()));
            case SequenceEffect sequence -> Stream.concat(Stream.of(effect),
                    sequence.steps().stream().flatMap(FaceDownVisibility::unwrapped));
            default -> Stream.of(effect);
        };
    }

    /** Whether {@code playerId} controls {@code permanent}, on the battlefield or phased out. */
    private static boolean controls(GameData gameData, UUID playerId, Permanent permanent) {
        return Stream.of(gameData.playerBattlefields.get(playerId), gameData.phasedOutPermanents.get(playerId))
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .anyMatch(candidate -> candidate.getId().equals(permanent.getId()));
    }

    /**
     * The face-down permanent that is the source of the ability {@code entry}, as it is on the battlefield or else as
     * it last was there; null when there is none.
     */
    public static Permanent faceDownSource(GameData gameData, StackEntry entry) {
        if (!isAbility(entry)) {
            return null;
        }
        UUID sourceId = entry.getSourcePermanentId();
        if (sourceId != null) {
            for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
                for (Permanent permanent : battlefield) {
                    if (permanent.getId().equals(sourceId) && permanent.isFaceDown()) {
                        return permanent;
                    }
                }
            }
        }
        Card card = entry.getCard();
        Permanent byCard = card == null ? null : findFaceDownPermanent(gameData, card.getId());
        if (byCard != null) {
            return byCard;
        }
        Permanent snapshot = entry.getSourcePermanentSnapshot();
        return snapshot != null && snapshot.isFaceDown() ? snapshot : null;
    }

    /**
     * A reference to {@code permanent}: its card's name to each player who may look at it ({@link #maySee}: its
     * controller and that player's controller, CR 708.5, 724.4), else {@link #publicName(GameData, Permanent)}. Every
     * player may look at a face-up permanent.
     */
    public static GameText.ObjectRef ref(GameData gameData, Permanent permanent) {
        Card card = permanent.getCard();
        if (!permanent.isFaceDown()) {
            return GameText.ObjectRef.visible(card);
        }
        return new GameText.ObjectRef(card, publicName(gameData, permanent),
                viewers(gameData, viewerId -> maySee(gameData, permanent, viewerId)));
    }

    /**
     * A reference to {@code entry}'s card: its name to each player who may see it on the stack
     * ({@link #maySeeOnStack}), else "a face-down spell" or "a face-down card". Every player may look at a card the
     * stack names. For an entry with a card; {@link #descriptionRef} also takes one without.
     */
    public static GameText.ObjectRef ref(GameData gameData, StackEntry entry) {
        Card card = entry.getCard();
        if (maySeeOnStack(gameData, entry, null)) {
            return GameText.ObjectRef.visible(card);
        }
        return new GameText.ObjectRef(card, nameShownTo(gameData, entry, null), stackViewers(gameData, entry));
    }

    /**
     * A reference to {@code card}, which may be a spell, a permanent or an exiled card: as
     * {@link #ref(GameData, StackEntry)} while it is a face-down spell, as {@link #ref(GameData, Permanent)} while it
     * is a face-down permanent, as {@link #exiledRef} while it is exiled face down, else a card every player may look
     * at. A spell decides over a permanent, as in {@link #publicName(GameData, Card)}.
     */
    public static GameText.ObjectRef ref(GameData gameData, Card card) {
        for (StackEntry entry : gameData.stack) {
            if (!isAbility(entry) && entry.getCard() != null && card.getId().equals(entry.getCard().getId())) {
                return entry.isCastFaceDown() ? ref(gameData, entry) : GameText.ObjectRef.visible(card);
            }
        }
        Permanent permanent = findFaceDownPermanent(gameData, card.getId());
        if (permanent != null) {
            return ref(gameData, permanent);
        }
        return gameData.isExiledFaceDown(card.getId())
                ? exiledRef(gameData, card.getId()) : GameText.ObjectRef.visible(card);
    }

    /**
     * A reference to the exiled card {@code cardId}: while it is exiled face down, its name only to
     * {@link #exileViewers(GameData, UUID)} (CR 406.3) and "a face-down card" to everyone else; else a card every
     * player may look at. Every reference to a card exiled face down is made here, so the name rules stay with the id
     * rules of {@link #exiledCardIdShownTo}.
     *
     * @throws IllegalArgumentException when {@code cardId} isn't in exile
     */
    public static GameText.ObjectRef exiledRef(GameData gameData, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled == null) {
            throw new IllegalArgumentException("Card " + cardId + " is not in exile");
        }
        if (!exiled.faceDown()) {
            return GameText.ObjectRef.visible(exiled.card());
        }
        return new GameText.ObjectRef(exiled.card(), FACE_DOWN_CARD, exileViewers(gameData, cardId));
    }

    /**
     * A reference read as {@code entry}'s description by each player who may see its card on the stack
     * ({@link #maySeeOnStack}), else as "a face-down spell" or "an ability of a face-down card": the reference
     * {@link #descriptionShownTo} renders. An entry with no description reads as its card's name.
     */
    public static GameText.ObjectRef descriptionRef(GameData gameData, StackEntry entry) {
        Card card = entry.getCard();
        String description = entry.getDescription() != null ? entry.getDescription()
                : card != null ? Permanent.displayName(card) : "";
        if (maySeeOnStack(gameData, entry, null)) {
            return new GameText.ObjectRef(card, description, description, GameText.ALL);
        }
        return new GameText.ObjectRef(card, description, descriptionShownTo(gameData, entry, null),
                stackViewers(gameData, entry));
    }

    private static Set<UUID> stackViewers(GameData gameData, StackEntry entry) {
        return viewers(gameData, viewerId -> maySeeOnStack(gameData, entry, viewerId));
    }

    /** The seated players for whom {@code maySee} holds, which takes in a player's controller (CR 724.4). */
    private static Set<UUID> viewers(GameData gameData, Predicate<UUID> maySee) {
        Set<UUID> viewers = new LinkedHashSet<>();
        synchronized (gameData.orderedPlayerIds) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (maySee.test(playerId)) {
                    viewers.add(playerId);
                }
            }
        }
        return viewers;
    }

    /** The name of {@code entry}'s card as {@code viewerId}, or everybody when null, may be told it. */
    @Deprecated(forRemoval = true)
    public static String nameShownTo(GameData gameData, StackEntry entry, UUID viewerId) {
        if (maySeeOnStack(gameData, entry, viewerId)) {
            return Permanent.displayName(entry.getCard());
        }
        return entry.isCastFaceDown() ? StackEntry.FACE_DOWN_SPELL : FACE_DOWN_CARD;
    }

    /**
     * {@code permanent}'s name as {@code viewerId}, or everybody when null, may be told it: its card's to a player who
     * may look at it, so that player can tell their face-down permanents apart (CR 708.6), else
     * {@link #publicName(GameData, Permanent)}. Only for a text that player alone reads, such as their prompt.
     */
    @Deprecated(forRemoval = true)
    public static String nameShownTo(GameData gameData, Permanent permanent, UUID viewerId) {
        return maySee(gameData, permanent, viewerId) ? Permanent.displayName(permanent.getCard())
                : publicName(gameData, permanent);
    }

    /** {@code entry}'s description as {@code viewerId}, or everybody when null, may be told it. */
    @Deprecated(forRemoval = true)
    public static String descriptionShownTo(GameData gameData, StackEntry entry, UUID viewerId) {
        if (maySeeOnStack(gameData, entry, viewerId)) {
            return entry.getDescription();
        }
        if (entry.isCastFaceDown()) {
            return StackEntry.FACE_DOWN_SPELL;
        }
        return "an ability of " + FACE_DOWN_CARD;
    }

    /** {@code card}'s name where everybody reads it, for a card that may be a face-down spell or permanent. */
    @Deprecated(forRemoval = true)
    public static String publicName(GameData gameData, Card card) {
        String hidden = faceDownLabel(gameData, card.getId());
        return hidden == null ? Permanent.displayName(card) : hidden;
    }

    /**
     * The name of {@code entry}'s source where everybody reads it: the log, or what an effect is shown as granted by.
     */
    @Deprecated(forRemoval = true)
    public static String sourceName(GameData gameData, StackEntry entry) {
        return nameShownTo(gameData, entry, null);
    }

    /**
     * {@code permanent}'s name where everybody reads it: none while it's face down on the battlefield or phased out
     * (CR 708.5). Once it has left, its card's name, which its owner reveals as it moves (CR 708.9).
     */
    @Deprecated(forRemoval = true)
    public static String publicName(GameData gameData, Permanent permanent) {
        return permanent.isFaceDown() ? publicName(gameData, permanent.getCard())
                : Permanent.displayName(permanent.getCard());
    }

    /** {@link #publicName(GameData, Permanent)} for a permanent that is on the battlefield as the text is built. */
    @Deprecated(forRemoval = true)
    public static String publicName(Permanent permanent) {
        return permanent.isFaceDown() ? Permanent.FACE_DOWN_PERMANENT : Permanent.displayName(permanent.getCard());
    }

    /**
     * {@code logEntry} as the log keeps it, with who may read each card fixed as it is written: a card segment every
     * player may look at so far is narrowed to {@link #ref(GameData, Card)}, so a face-down spell, permanent or card
     * in exile is named only to the players who may look at it now (CR 708.5, 406.3), and keeps that after it is
     * revealed (CR 708.9); a segment already narrowed is kept. A plain label built for a hidden name that begins the
     * line is capitalized. The line is rendered per player by {@link GameLogEntry#renderFor}.
     */
    static GameLogEntry withVisibility(GameData gameData, GameLogEntry logEntry) {
        List<GameLogSegment> segments = new ArrayList<>(logEntry.segments());
        boolean changed = false;
        if (!segments.isEmpty() && segments.getFirst() instanceof GameLogSegment.Text text
                && text.value().startsWith("a face-down ")) {
            segments.set(0, GameLogSegment.text(capitalized(text.value())));
            changed = true;
        }
        for (int i = 0; i < segments.size(); i++) {
            if (segments.get(i) instanceof GameLogSegment.CardSegment segment
                    && segment.ref().mayLook().equals(GameText.ALL)) {
                GameText.ObjectRef ref = ref(gameData, segment.card());
                if (!ref.equals(segment.ref())) {
                    segments.set(i, new GameLogSegment.CardSegment(ref));
                    changed = true;
                }
            }
        }
        return changed ? new GameLogEntry(segments) : logEntry;
    }

    private static String capitalized(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String faceDownLabel(GameData gameData, UUID cardId) {
        for (StackEntry entry : gameData.stack) {
            if (!isAbility(entry) && entry.getCard() != null && cardId.equals(entry.getCard().getId())) {
                // The spell decides: one cast from the battlefield with spellmorph is face up before it leaves there.
                return entry.isCastFaceDown() ? StackEntry.FACE_DOWN_SPELL : null;
            }
        }
        return findFaceDownPermanent(gameData, cardId) == null ? null : Permanent.FACE_DOWN_PERMANENT;
    }

    private static Permanent findFaceDownPermanent(GameData gameData, UUID cardId) {
        return Stream.concat(gameData.playerBattlefields.values().stream(),
                        gameData.phasedOutPermanents.values().stream())
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(permanent -> permanent.isFaceDown()
                        && (cardId.equals(permanent.getCard().getId())
                        || cardId.equals(permanent.getOriginalCard().getId())))
                .findFirst()
                .orElse(null);
    }

    private static boolean isAbility(StackEntry entry) {
        return entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY;
    }
}
