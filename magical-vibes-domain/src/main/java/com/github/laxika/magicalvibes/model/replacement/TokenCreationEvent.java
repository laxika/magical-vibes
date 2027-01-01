package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A token creation event whose replacement effects are being ordered: count replacements (Xorn,
 * Doubling Season, Parallel Lives, Halving Season), "those tokens plus ..." additions (Queen
 * Allenal of Ruadach, Quina Qu Gourmet, Chatterfang, Worldwalker Helm, Stridehangar Automaton, Donatello,
 * Tippy-Toe, a solved Case of the Pilfered Proof, Bilbo), Academy Manufactor's "one of each" and the replacements
 * that change what kind of token is created (Divine Visitation, Fisher's Talent). The
 * player creating the tokens orders the effects (CR 616.1); once all of them have applied, {@link #tokenCount()} tokens are created from
 * {@link #token()} together with every group of {@link #addedTokens()}.
 *
 * <p>An event in which a token-copy effect (populate, CR 701.36a, included) creates copies, described by
 * {@link #copyBatch()}, has no blueprint of its own: {@link #copyOf()}
 * is the token being copied, {@link #tokenCount()} counts the copies and {@link #token()} only describes their kind
 * (types, subtypes, name and colour) for the effects that look at it. A token-copy effect copying several
 * different cards in one event puts the copies of each other card in a copy group of {@link #addedTokens()}
 * ({@link TokenGroup#copyOf()}), so a count replacement rewrites each card's copies.
 *
 * @param controllerId      the player creating the tokens, who orders the effects
 * @param tokenCount        the number of tokens from {@link #token()} as the event currently stands
 * @param token             the blueprint of the tokens being created
 * @param power             the evaluated power of the tokens
 * @param toughness         the evaluated toughness of the tokens
 * @param sourceSetCode     the set code of the source creating the tokens
 * @param creatureToken     whether the tokens of {@link #token()} are creatures, which decides whether creature-only effects apply
 * @param addedTokens       the other tokens created by the same event: the blueprint's simultaneous tokens and the
 *                          tokens replacement effects added, one group per distinct blueprint in a canonical order
 * @param copyOf            the token whose copies {@link #tokenCount()} counts, or {@code null} when they are created
 *                          from {@link #token()}
 * @param copyBatch         how a token-copy effect builds and enters its copies of {@link #copyOf()}, or {@code null}
 *                          for blueprint events
 * @param attackSide        what the event's tokens that enter attacking may attack when the creating effect specified it
 *                          ("a token that's attacking that player"), or {@code null} for their controller's choice
 *                          (CR 508.4); a token-copy event keeps it in {@link #copyBatch()}
 * @param resultOfStep      whether a step of a resolution creates the tokens, so they are "those tokens" of its later
 *                          steps, rather than a replacement or cost that happens to apply while something resolves; a
 *                          token-copy event always is
 */
public record TokenCreationEvent(UUID controllerId, int tokenCount, Set<String> appliedKeys, CreateTokenEffect token,
                                 int power, int toughness, String sourceSetCode,
                                 boolean creatureToken, List<TokenGroup> addedTokens, Card copyOf,
                                 TokenCopyBatch copyBatch, AttackTargetRestriction.Side attackSide,
                                 boolean resultOfStep) implements ReplacementEvent {

    private static final Comparator<TokenGroup> GROUP_ORDER = Comparator
            .comparing((TokenGroup group) -> group.blueprint().profile().name())
            .thenComparing(group -> group.blueprint().toString())
            .thenComparing((TokenGroup group) -> group.added());

    /**
     * {@code count} tokens of one blueprint that the event creates besides those of {@link #token()}.
     *
     * <p>A token-copy event that copies several different cards ({@link #copyBatch()}) holds the copies of every
     * card but {@link #copyOf()} as copy groups: {@code copyOf} is the card those tokens copy, {@code blueprint}
     * only describes their kind and {@code copyCreature} says whether they enter as creatures.
     *
     * <p>When Jinnie Fay, Divine Visitation or Fisher's Talent replaces tokens of a token-copy event, the replacing
     * tokens are substitute groups ({@code substitute}): tokens created from {@code blueprint} in place of tokens the creating effect makes, which
     * keep its instructions, and {@code copyOf} is then the card the tokens they replace copied, or {@code null} when
     * they replace tokens a replacement added.
     *
     * @param blueprint    the blueprint of the tokens, or the kind of the copies of a copy group
     * @param count        the number of tokens as the event currently stands
     * @param copyOf       the card a copy group's tokens copy, the card the replaced copies of a substitute group
     *                     copied, or {@code null} for tokens created from {@code blueprint}
     * @param copyCreature whether a copy group's tokens are creatures; ignored for blueprint and substitute groups
     * @param substitute   whether the tokens are created from {@code blueprint} in place of tokens of the creating
     *                     effect (Jinnie Fay, Divine Visitation, Fisher's Talent in a token-copy event)
     * @param added        whether a replacement added the tokens to the event (Chatterfang's Squirrels, Queen Allenal's
     *                     Soldier), or they replace tokens one added: they aren't "it" or "that token" of the creating
     *                     effect's "create a token, then attach this to it"
     */
    public record TokenGroup(CreateTokenEffect blueprint, int count, Card copyOf, boolean copyCreature,
                             boolean substitute, boolean added) {

        public TokenGroup(CreateTokenEffect blueprint, int count) {
            this(blueprint, count, null, false, false, false);
        }

        /** {@code count} tokens of {@code blueprint} a replacement added to the event (Chatterfang's Squirrels). */
        public static TokenGroup added(CreateTokenEffect blueprint, int count) {
            return new TokenGroup(blueprint, count, null, false, false, true);
        }

        /** {@code count} copies of {@code copyOf}, whose kind {@code kind} describes. */
        public static TokenGroup copies(CreateTokenEffect kind, int count, Card copyOf, boolean creature) {
            return new TokenGroup(kind, count, copyOf, creature, false, false);
        }

        /**
         * {@code count} tokens of {@code blueprint} created in place of tokens of the creating effect, which were
         * copies of {@code replacedCopyOf}, or tokens a replacement added when it is {@code null}.
         */
        public static TokenGroup substitutes(CreateTokenEffect blueprint, int count, Card replacedCopyOf) {
            return new TokenGroup(blueprint, count, replacedCopyOf, false, true, false);
        }

        /**
         * {@code count} tokens of {@code blueprint} created in place of this group's tokens (Jinnie Fay, Divine
         * Visitation, Fisher's Talent): a substitute group of the card this group's copies copied, or a blueprint
         * group; added tokens' substitutes are still added.
         */
        public TokenGroup replacedBy(CreateTokenEffect replacement, int newCount, boolean asSubstitute) {
            return new TokenGroup(replacement, newCount, copyOf, false, asSubstitute, added);
        }

        /** Whether the group's tokens are copies of {@link #copyOf()} rather than created from {@link #blueprint()}. */
        public boolean copies() {
            return copyOf != null && !substitute;
        }

        public boolean creature() {
            return copies() ? copyCreature : blueprint.profile().type() == CardType.CREATURE;
        }

        /** This group with {@code newCount} tokens. */
        public TokenGroup withCount(int newCount) {
            return new TokenGroup(blueprint, newCount, copyOf, copyCreature, substitute, added);
        }

        private boolean sameTokens(TokenGroup other) {
            return copyOf == other.copyOf && substitute == other.substitute && added == other.added
                    && blueprint.equals(other.blueprint);
        }
    }

    public TokenCreationEvent {
        appliedKeys = Set.copyOf(appliedKeys);
        addedTokens = canonical(addedTokens == null ? List.of() : addedTokens);
    }

    public TokenCreationEvent(UUID controllerId, int tokenCount, Set<String> appliedKeys, CreateTokenEffect token,
                              int power, int toughness, String sourceSetCode,
                              boolean creatureToken) {
        this(controllerId, tokenCount, appliedKeys, token, power, toughness, sourceSetCode,
                creatureToken, List.of(), null, null, null, false);
    }

    public TokenCreationEvent(UUID controllerId, int tokenCount, Set<String> appliedKeys, CreateTokenEffect token,
                              int power, int toughness, String sourceSetCode,
                              boolean creatureToken,
                              List<TokenGroup> addedTokens) {
        this(controllerId, tokenCount, appliedKeys, token, power, toughness, sourceSetCode,
                creatureToken, addedTokens, null, null, null, false);
    }

    /**
     * An event in which a token-copy effect creates {@code count} copies of {@code copyOf}, built and entered as
     * {@code batch} describes once the event's replacements have applied.
     */
    public static TokenCreationEvent copies(UUID controllerId, int count, Card copyOf, CreateTokenEffect kind,
                                            boolean creatureToken, String sourceSetCode, TokenCopyBatch batch) {
        return new TokenCreationEvent(controllerId, count, Set.of(), kind, 0, 0, sourceSetCode,
                creatureToken, List.of(), copyOf, batch, null, true);
    }

    /** Merges groups of equal blueprints copying the same card, if any, and sorts them, so the order effects added them in doesn't matter. */
    private static List<TokenGroup> canonical(List<TokenGroup> groups) {
        List<TokenGroup> merged = new ArrayList<>();
        for (TokenGroup group : groups) {
            int index = -1;
            for (int i = 0; i < merged.size(); i++) {
                if (merged.get(i).sameTokens(group)) {
                    index = i;
                    break;
                }
            }
            if (index < 0) {
                merged.add(group);
            } else {
                merged.set(index, group.withCount(merged.get(index).count() + group.count()));
            }
        }
        merged.removeIf(group -> group.count() <= 0);
        merged.sort(GROUP_ORDER);
        return List.copyOf(merged);
    }

    @Override
    public UUID chooserId() {
        return controllerId;
    }

    /** The total number of tokens the event creates as it currently stands. */
    @Override
    public int amount() {
        return tokenCount + addedTokens.stream().mapToInt(TokenGroup::count).sum();
    }

    public TokenCreationEvent withTokenCount(int newTokenCount) {
        return new TokenCreationEvent(controllerId, newTokenCount, appliedKeys, token, power, toughness,
                sourceSetCode, creatureToken, addedTokens, copyOf, copyBatch,
                attackSide, resultOfStep);
    }

    public TokenCreationEvent withAddedTokens(List<TokenGroup> newAddedTokens) {
        return new TokenCreationEvent(controllerId, tokenCount, appliedKeys, token, power, toughness,
                sourceSetCode, creatureToken, newAddedTokens, copyOf, copyBatch,
                attackSide, resultOfStep);
    }

    /** This event whose attacking tokens may attack only what {@code side} leaves, or anything when it is {@code null}. */
    public TokenCreationEvent withAttackSide(AttackTargetRestriction.Side side) {
        return new TokenCreationEvent(controllerId, tokenCount, appliedKeys, token, power, toughness,
                sourceSetCode, creatureToken, addedTokens, copyOf, copyBatch, side, resultOfStep);
    }

    /** This event, its tokens what a step of a resolution creates ({@link #resultOfStep()}). */
    public TokenCreationEvent asResultOfStep() {
        return new TokenCreationEvent(controllerId, tokenCount, appliedKeys, token, power, toughness,
                sourceSetCode, creatureToken, addedTokens, copyOf, copyBatch, attackSide, true);
    }

    /**
     * This event creating its {@link #tokenCount()} tokens from {@code newToken} instead, a replacement that changes
     * what is created (Divine Visitation, Fisher's Talent): the replaced tokens' abilities are gone.
     */
    public TokenCreationEvent withToken(CreateTokenEffect newToken, int newPower, int newToughness,
                                        boolean newCreatureToken) {
        return new TokenCreationEvent(controllerId, tokenCount, appliedKeys, newToken, newPower, newToughness,
                sourceSetCode, newCreatureToken, addedTokens, copyOf, copyBatch,
                attackSide, resultOfStep);
    }

    /** This event with {@code count} more tokens of {@code blueprint}, added by a replacement ({@link TokenGroup#added}). */
    public TokenCreationEvent plus(CreateTokenEffect blueprint, int count) {
        List<TokenGroup> groups = new ArrayList<>(addedTokens);
        groups.add(TokenGroup.added(blueprint, count));
        return withAddedTokens(groups);
    }

    @Override
    public TokenCreationEvent withApplied(String key) {
        Set<String> keys = new HashSet<>(appliedKeys);
        keys.add(key);
        return new TokenCreationEvent(controllerId, tokenCount, keys, token, power, toughness,
                sourceSetCode, creatureToken, addedTokens, copyOf, copyBatch,
                attackSide, resultOfStep);
    }

    @Override
    public TokenCreationEvent withoutAppliedKeys() {
        return new TokenCreationEvent(controllerId, tokenCount, Set.of(), token, power, toughness,
                sourceSetCode, creatureToken, addedTokens, copyOf, copyBatch,
                attackSide, resultOfStep);
    }
}
