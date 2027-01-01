package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.TokenInstructions;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ParkedTokenCopyCreation;
import com.github.laxika.magicalvibes.model.PendingTokenCreationReplacement;
import com.github.laxika.magicalvibes.model.PendingTokenEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SimultaneousTokenEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.SubstituteTokenInstructions;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfChosenCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.replacement.TokenCopyBatch;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.SagaChapterService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Shared token-copy creation used by target-copy effects and last-known-information riders. */
@Component
@RequiredArgsConstructor
public class TokenCopySupport {

    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final SagaChapterService sagaChapterService;
    private final PlayerInputService playerInputService;
    private final com.github.laxika.magicalvibes.service.aura.AuraAttachmentService auraAttachmentService;
    private final ObjectProvider<AnimationSupport> animationSupport;
    private final ObjectProvider<BattlefieldEntryBatchSupport> battlefieldEntryBatchSupport;
    private final ObjectProvider<ReplacementOrderService> replacementOrderService;
    private final EsixTokenReplacementSupport esixTokenReplacementSupport;
    private final ObjectProvider<CreateTokenCopyOfChosenCreatureEffectHandler> chosenCreatureCopyHandler;
    private final ObjectProvider<CreateTokenCopyOfTargetPermanentEffectHandler> targetCopyHandler;

    /** Creates a copy of each of {@code sourceCards} for {@code entry}'s controller as one ordered event (CR 616.1). */
    public List<UUID> createTokenCopies(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                        CreateTokenCopyOfTargetPermanentEffect effect) {
        return createTokenCopies(gameData, entry, sourceCards, entry.getControllerId(), effect);
    }

    /** Creates a copy of each of {@code sourceCards} for {@code tokenControllerId} as one ordered event (CR 616.1). */
    public List<UUID> createTokenCopies(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                        UUID tokenControllerId, CreateTokenCopyOfTargetPermanentEffect effect) {
        return createTokenCopies(gameData, entry, sourceCards, tokenControllerId, effect, null);
    }

    /**
     * Creates a copy of each of {@code sourceCards} as one ordered token creation event (CR 616.1). Copies that enter
     * attacking attack {@code attackTargetId}, the player the effect says; with {@code null} the creating player
     * chooses for each of them as it enters, added tokens such as Queen Allenal's Soldier included (CR 508.4).
     */
    public List<UUID> createTokenCopies(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                        UUID tokenControllerId, CreateTokenCopyOfTargetPermanentEffect effect,
                                        UUID attackTargetId) {
        if (sourceCards == null || sourceCards.isEmpty()) {
            return List.of();
        }
        return createOrderedTokenCopies(gameData, entry, sourceCards, tokenControllerId, effect,
                allAttacking(sourceCards, attackTargetId), null, null, null, false, null, true);
    }

    /** {@code attackTargetId} as what the copies of each of {@code sourceCards} attack; {@code null} for none stated. */
    private static Map<Card, UUID> allAttacking(List<Card> sourceCards, UUID attackTargetId) {
        if (attackTargetId == null) {
            return null;
        }
        Map<Card, UUID> attackTargets = new IdentityHashMap<>();
        sourceCards.forEach(card -> attackTargets.put(card, attackTargetId));
        return attackTargets;
    }

    /**
     * Creates a copy of each of {@code sourceCards} as one ordered token creation event (CR 616.1), setting up every
     * token the event creates with {@code tokenRider} before it enters: the copies and the tokens a replacement adds
     * or substitutes (Queen Allenal's Soldier, Jinnie Fay's Cats or Dogs) alike, since the creating effect's
     * instructions apply to all of them. The ids are only returned when the creation doesn't pause for a choice.
     */
    public List<UUID> createTokenCopiesWithTokenRider(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                                      UUID tokenControllerId,
                                                      CreateTokenCopyOfTargetPermanentEffect effect,
                                                      Consumer<Permanent> tokenRider) {
        if (sourceCards == null || sourceCards.isEmpty()) {
            return List.of();
        }
        return createOrderedTokenCopies(gameData, entry, sourceCards, tokenControllerId, effect, null, null,
                tokenRider, null, false, null, true);
    }

    /**
     * Creates a copy of each of {@code sourceCards} as one ordered token creation event (CR 616.1), setting up every
     * token the event creates with {@code instructionRider} before it enters (given the card the token was created
     * for and its permanent, as {@link TokenCopyBatch#instructionRider()} describes: {@code null} for an added token,
     * the replaced copy's card for a Jinnie Fay substitute), and then running {@code afterEntry} with the game and
     * every token the event created, added and substituted tokens included, once they have all entered.
     * {@code afterEntry} is the continuation for the creating effect's follow-up work on its tokens, since the creation may pause for the replacement order,
     * Jinnie Fay or an Aura attachment choice and then finish on another call; it runs exactly once, on whichever
     * call the tokens enter, and must look permanents up through the given game rather than capture them.
     */
    public void createTokenCopiesThen(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                      UUID tokenControllerId, CreateTokenCopyOfTargetPermanentEffect effect,
                                      BiConsumer<Card, Permanent> instructionRider,
                                      BiConsumer<GameData, List<Permanent>> afterEntry) {
        if (sourceCards == null || sourceCards.isEmpty()) {
            return;
        }
        createOrderedTokenCopies(gameData, entry, sourceCards, tokenControllerId, effect, null, null, null,
                instructionRider, false, afterEntry, true);
    }

    /**
     * Creates the {@code amount} copies of {@code sourceCard} a "create ... instead" replacement (Esix, Fractal Bloom,
     * Mirrormind Crown, Moonlit Meditation) creates in place of the replaced creation's tokens, as one ordered token
     * creation event (CR 616.1), with that creation's {@code instructions}. Attacking substitutes attack what the
     * replaced creation says; with nothing said, the creating player chooses (CR 508.4). The creation's follow-up runs
     * once they entered.
     */
    public void createSubstituteTokenCopies(GameData gameData, StackEntry entry, Card sourceCard, int amount,
                                            UUID tokenControllerId, SubstituteTokenInstructions instructions) {
        if (sourceCard == null || amount <= 0) {
            return;
        }
        List<Card> sourceCards = Collections.nCopies(amount, sourceCard);
        createOrderedTokenCopies(gameData, entry, sourceCards, tokenControllerId, instructions.copyEffect(),
                allAttacking(sourceCards, instructions.attackTargetId()), null, instructions.tokenRider(),
                instructions.instructionRider(), false, instructions.afterEntry(), false);
    }

    /**
     * Creates, for each of {@code opponentIds}, a copy of each of {@code sourceCards} as one ordered token creation
     * event (CR 616.1), for "for each opponent, create a token copy that [does something with] that opponent" (encore).
     * Every token the event creates is set up with {@code tokenRider} and then with {@code opponentInstruction},
     * given the opponent the token was created for, before it enters: the copies a doubler adds and Jinnie Fay's
     * substitutes get the opponent of the copy they double or replace, and tokens a replacement adds (Queen Allenal's
     * Soldier) the first opponent.
     */
    public void createTokenCopiesForEachOpponent(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                                 UUID tokenControllerId,
                                                 CreateTokenCopyOfTargetPermanentEffect effect,
                                                 List<UUID> opponentIds, Consumer<Permanent> tokenRider,
                                                 BiConsumer<UUID, Permanent> opponentInstruction) {
        if (sourceCards == null || sourceCards.isEmpty() || opponentIds == null || opponentIds.isEmpty()) {
            return;
        }
        List<Card> copiedCards = new ArrayList<>();
        Map<Card, UUID> opponentsByCard = new IdentityHashMap<>();
        for (int i = 0; i < opponentIds.size(); i++) {
            for (Card sourceCard : sourceCards) {
                Card copiedCard = i == 0 ? sourceCard : sourceCard.createRuntimeCopy();
                copiedCards.add(copiedCard);
                opponentsByCard.put(copiedCard, opponentIds.get(i));
            }
        }
        BiConsumer<Card, Permanent> instructionRider = (copiedCard, token) -> opponentInstruction.accept(
                copiedCard == null ? opponentIds.getFirst() : opponentsByCard.get(copiedCard), token);
        createOrderedTokenCopies(gameData, entry, copiedCards, tokenControllerId, effect, null, null, tokenRider,
                instructionRider, false, null, true);
    }

    /**
     * Creates, for each of {@code opponentIds}, a copy of each of {@code sourceCards} attacking that opponent, as one
     * ordered token creation event (CR 616.1). The effect names what each copy attacks, so there is no choice
     * (CR 508.4): the copies a doubler adds attack the same opponent as the copies they double, and tokens a
     * replacement adds (Queen Allenal's Soldier) attack the first opponent. Every token the event creates is set up
     * with {@code tokenRider} before it enters, as in {@link #createTokenCopiesWithTokenRider}.
     */
    public void createTokenCopiesAttackingEachOpponent(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                                       UUID tokenControllerId,
                                                       CreateTokenCopyOfTargetPermanentEffect effect,
                                                       List<UUID> opponentIds, Consumer<Permanent> tokenRider) {
        createTokenCopiesForEachOpponent(gameData, entry, sourceCards, tokenControllerId, effect, opponentIds,
                tokenRider, false);
    }

    /**
     * Creates, for each of {@code opponentIds}, a copy of each of {@code sourceCards} attacking that opponent or a
     * planeswalker they control (myriad), as one ordered token creation event (CR 616.1). Once the replacements have
     * fixed which tokens are created, the creating player chooses for each creature token between its opponent and
     * that opponent's planeswalkers as it enters (CR 508.4): the copies a doubler adds choose among the same
     * opponent's, and tokens a replacement adds (Queen Allenal's Soldier) among the first opponent's.
     */
    public void createTokenCopiesAttackingEachOpponentOrTheirPlaneswalkers(GameData gameData, StackEntry entry,
                                                                           List<Card> sourceCards,
                                                                           UUID tokenControllerId,
                                                                           CreateTokenCopyOfTargetPermanentEffect effect,
                                                                           List<UUID> opponentIds) {
        createTokenCopiesForEachOpponent(gameData, entry, sourceCards, tokenControllerId, effect, opponentIds,
                null, true);
    }

    private void createTokenCopiesForEachOpponent(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                                  UUID tokenControllerId,
                                                  CreateTokenCopyOfTargetPermanentEffect effect,
                                                  List<UUID> opponentIds, Consumer<Permanent> tokenRider,
                                                  boolean orTheirPlaneswalkers) {
        if (sourceCards == null || sourceCards.isEmpty() || opponentIds == null || opponentIds.isEmpty()) {
            return;
        }
        // The event keys copy groups and attack targets by copied card, so each further opponent's copies come from
        // a runtime copy of the card: the same copiable values, but a group of its own with its own target.
        List<Card> copiedCards = new ArrayList<>();
        Map<Card, UUID> attackTargets = new IdentityHashMap<>();
        for (int i = 0; i < opponentIds.size(); i++) {
            for (Card sourceCard : sourceCards) {
                Card copiedCard = i == 0 ? sourceCard : sourceCard.createRuntimeCopy();
                copiedCards.add(copiedCard);
                attackTargets.put(copiedCard, opponentIds.get(i));
            }
        }
        createOrderedTokenCopies(gameData, entry, copiedCards, tokenControllerId, effect, attackTargets, null,
                tokenRider, null, orTheirPlaneswalkers, null, true);
    }

    /**
     * Creates a copy of each of {@code sourceCards} attached to the permanent at the same index of {@code hosts}, as
     * one ordered token creation event (CR 616.1), and then runs {@code afterEntry} as {@link #createTokenCopiesThen}
     * does. An Aura copy enters attached to its host rather than having its controller choose what it enchants, and
     * the copies a doubler adds are attached to the same host as the copies they double; an Aura copy that couldn't
     * enchant its host isn't created (CR 303.4g). Attaching other copies, such as Equipment, is left to
     * {@code afterEntry}.
     */
    public void createTokenCopiesAttachedToThen(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                                UUID tokenControllerId,
                                                CreateTokenCopyOfTargetPermanentEffect effect, List<Permanent> hosts,
                                                BiConsumer<GameData, List<Permanent>> afterEntry) {
        // The event keys copy groups by copied card, so a card copied onto a further host comes from a runtime copy
        // of it: the same copiable values, but a group of its own attached to its own host.
        List<Card> copiedCards = new ArrayList<>();
        Map<Card, UUID> hostIds = new IdentityHashMap<>();
        for (int i = 0; i < sourceCards.size(); i++) {
            Card sourceCard = sourceCards.get(i);
            Permanent host = hosts.get(i);
            Card template = buildTokenCopyCard(sourceCard, effect, entry.getCard());
            if (template.isAura() && !template.isEnchantZone()
                    && !auraAttachmentService.canEnchant(gameData, template, tokenControllerId, host)) {
                continue;
            }
            Card copiedCard = hostIds.containsKey(sourceCard) ? sourceCard.createRuntimeCopy() : sourceCard;
            copiedCards.add(copiedCard);
            hostIds.put(copiedCard, host.getId());
        }
        if (copiedCards.isEmpty()) {
            return;
        }
        BiConsumer<Card, Permanent> attachToHost = (copiedCard, copy) -> {
            if (copy.getCard().isAura() && !copy.getCard().isEnchantZone()) {
                copy.setAttachedTo(hostIds.get(copiedCard));
            }
        };
        createOrderedTokenCopies(gameData, entry, copiedCards, tokenControllerId, effect, null, attachToHost, null,
                null, false, afterEntry, true);
    }

    /**
     * Creates a copy of each of {@code sourceCards} as one token creation event whose count replacements and
     * additions the creating player orders (CR 616.1). The copies of the first card are the event's own tokens and
     * the copies of every other card a copy group, so a doubler doubles each card's copies. With
     * {@code offerFirstCreationReplacements}, the creating player is first offered their "the first time you would
     * create one or more tokens" replacement (Esix, Fractal Bloom; Mirrormind Crown, Moonlit Meditation), which
     * applies to any token (Esix ruling), and the creation waits for the answer; the tokens such a replacement creates
     * instead are created without it. The creation may pause for either choice and then continue through
     * {@link #answerFirstCreationReplacement} or {@link #createCopiesAfterReplacementOrder}; the ids are only
     * returned when it doesn't.
     */
    private List<UUID> createOrderedTokenCopies(GameData gameData, StackEntry entry, List<Card> sourceCards,
                                                UUID tokenControllerId,
                                                CreateTokenCopyOfTargetPermanentEffect effect,
                                                Map<Card, UUID> attackTargets,
                                                BiConsumer<Card, Permanent> copyRider,
                                                Consumer<Permanent> tokenRider,
                                                BiConsumer<Card, Permanent> instructionRider,
                                                boolean orTheirPlaneswalkers,
                                                BiConsumer<GameData, List<Permanent>> afterEntry,
                                                boolean offerFirstCreationReplacements) {
        List<Card> distinctCards = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (Card sourceCard : sourceCards) {
            int index = -1;
            for (int i = 0; i < distinctCards.size(); i++) {
                if (distinctCards.get(i) == sourceCard) {
                    index = i;
                    break;
                }
            }
            if (index < 0) {
                distinctCards.add(sourceCard);
                counts.add(1);
            } else {
                counts.set(index, counts.get(index) + 1);
            }
        }
        List<TokenCreationEvent.TokenGroup> copyGroups = new ArrayList<>();
        for (int i = 1; i < distinctCards.size(); i++) {
            Card template = buildTokenCopyCard(distinctCards.get(i), effect, entry.getCard());
            copyGroups.add(TokenCreationEvent.TokenGroup.copies(TokenCreationReplacementSupport.copyKind(template),
                    counts.get(i), distinctCards.get(i), TokenCreationReplacementSupport.entersAsCreature(template)));
        }
        Card sourceCard = distinctCards.getFirst();
        Card template = buildTokenCopyCard(sourceCard, effect, entry.getCard());
        TokenCreationEvent event = TokenCreationEvent.copies(tokenControllerId, counts.getFirst(), sourceCard,
                TokenCreationReplacementSupport.copyKind(template),
                TokenCreationReplacementSupport.entersAsCreature(template),
                entry.getCard() == null ? null : entry.getCard().getSetCode(),
                new TokenCopyBatch(entry, effect, attackTargets, orTheirPlaneswalkers, copyRider, tokenRider,
                        instructionRider, afterEntry))
                .withAddedTokens(copyGroups);
        if (offerFirstCreationReplacements && waitsForFirstCreationReplacement(gameData, event)) {
            return List.of();
        }
        return createAfterReplacementOrder(gameData, event);
    }

    /** Has the creating player order the replacements of {@code event} (CR 616.1) and creates its tokens once done. */
    private List<UUID> createAfterReplacementOrder(GameData gameData, TokenCreationEvent event) {
        var outcome = replacementOrderService.getObject().run(gameData, event);
        if (outcome instanceof ReplacementOrderService.Outcome.Completed<TokenCreationEvent> completed) {
            return createCopiesAfterReplacementOrder(gameData, completed.event());
        }
        return List.of();
    }

    /**
     * Whether {@code event} waits: behind a creation already waiting for a first-token-creation answer, which happens
     * first, or for its creating player's answer to such a replacement, offered now.
     */
    private boolean waitsForFirstCreationReplacement(GameData gameData, TokenCreationEvent event) {
        if (gameData.parkedTokenCopyCreation != null) {
            gameData.deferredTokenCopyCreations.add(event);
            return true;
        }
        int amount = event.tokenCount() + event.addedTokens().stream()
                .mapToInt(TokenCreationEvent.TokenGroup::count).sum();
        return esixTokenReplacementSupport.parkCreation(gameData, event.controllerId(), amount, event);
    }

    /**
     * Carries out the answer to the first-token-creation replacement offered for the parked token-copy creation.
     * Accepted, its creating player creates the replacement's tokens instead (Esix's after they choose the creature)
     * with the creation's instructions: its riders, its follow-up and what its tapped and attacking tokens attack, but
     * not its copy exceptions (CR 707.9); a token-specific instruction is given no copied card, as for a token a
     * replacement adds. Declined, the creation goes on, and another such replacement of that player's may still be
     * offered for it.
     */
    public void answerFirstCreationReplacement(GameData gameData, boolean accepted) {
        ParkedTokenCopyCreation parked = gameData.parkedTokenCopyCreation;
        if (parked == null) {
            throw new IllegalStateException("No token creation waits for a replacement answer");
        }
        gameData.parkedTokenCopyCreation = null;
        TokenCreationEvent creation = parked.creation();
        if (!accepted) {
            if (!waitsForFirstCreationReplacement(gameData, creation)) {
                createAfterReplacementOrder(gameData, creation);
            }
            return;
        }
        TokenCopyBatch batch = creation.copyBatch();
        SubstituteTokenInstructions instructions = new SubstituteTokenInstructions(batch.effect(),
                batch.attackTargetOf(creation.copyOf()), batch.afterEntry(), batch.tokenRider(),
                batch.instructionRider());
        PendingTokenCreationReplacement replacement = parked.replacement();
        if (replacement.copyChosenCreature()) {
            chosenCreatureCopyHandler.getObject().resolveFor(gameData, batch.entry(),
                    new CreateTokenCopyOfChosenCreatureEffect(replacement.amount(),
                            replacement.replacementPermanentId()),
                    replacement.creatorId(), instructions);
        } else {
            targetCopyHandler.getObject().createCopiesOfHost(gameData, batch.entry(),
                    replacement.replacementPermanentId(), replacement.amount(), replacement.creatorId(),
                    instructions);
        }
    }

    /**
     * Makes the token-copy creations deferred behind a creation that waited for a first-token-creation answer, in
     * order, once that creation is done and nothing else is waiting; each is offered its creating player's
     * replacement in turn, and stops the rest while it waits for the answer.
     */
    public void createDeferredTokenCopies(GameData gameData) {
        while (gameData.parkedTokenCopyCreation == null && !gameData.deferredTokenCopyCreations.isEmpty()
                && gameData.pendingMayAbilities.isEmpty() && !gameData.interaction.isAwaitingInput()) {
            TokenCreationEvent creation = gameData.deferredTokenCopyCreations.removeFirst();
            if (!waitsForFirstCreationReplacement(gameData, creation)) {
                createAfterReplacementOrder(gameData, creation);
            }
        }
    }

    /**
     * Builds and enters the copies and the added tokens of a token-copy event whose replacements have all been
     * applied in the order the creating player chose, Jinnie Fay's and the token-kind replacements (Divine Visitation,
     * Fisher's Talent) included, so they aren't replaced again as they enter. All of them enter together. An added
     * token (Queen Allenal's Soldier, Chatterfang's Squirrels, Stridehangar Automaton's Thopter, ...) copies nothing,
     * but the creating effect's instructions apply to it, "those tokens gain haste" included (Queen Allenal, Chatterfang
     * and Stridehangar Automaton rulings); an "except it has haste" exception is part of the copy (CR 707.9a), so an
     * added token doesn't get it.
     */
    public List<UUID> createCopiesAfterReplacementOrder(GameData gameData, TokenCreationEvent event) {
        TokenCopyBatch batch = event.copyBatch();
        StackEntry entry = batch.entry();
        CreateTokenCopyOfTargetPermanentEffect effect = batch.effect();
        UUID tokenControllerId = event.controllerId();
        List<Permanent> tokens = new ArrayList<>();
        List<UUID> attackTargets = new ArrayList<>();
        List<Card> copiedCards = new ArrayList<>();
        UUID firstAttackTarget = batch.attackTargetOf(event.copyOf());
        addPreparedCopies(gameData, batch, tokenControllerId, event.copyOf(), event.tokenCount(), tokens);
        attackTargets.addAll(Collections.nCopies(tokens.size() - attackTargets.size(), firstAttackTarget));
        copiedCards.addAll(Collections.nCopies(tokens.size() - copiedCards.size(), event.copyOf()));
        for (TokenCreationEvent.TokenGroup group : event.addedTokens()) {
            int groupStart = tokens.size();
            addGroup(gameData, batch, event, group, firstAttackTarget, tokens, attackTargets, copiedCards);
            if (group.added()) {
                tokens.subList(groupStart, tokens.size())
                        .forEach(token -> entry.recordAddedByReplacement(token.getId()));
            }
        }
        tokens.forEach(token -> token.setTokenKindReplacementsApplied(true));
        if (batch.tokenRider() != null) {
            tokens.forEach(batch.tokenRider());
        }
        if (batch.instructionRider() != null) {
            for (int i = 0; i < tokens.size(); i++) {
                batch.instructionRider().accept(copiedCards.get(i), tokens.get(i));
            }
        }
        if (effect.instructions().attacking()) {
            // What each attacks is settled with its other as-enters choices (PreEntryChoiceSupport, CR 508.4).
            for (int i = 0; i < tokens.size(); i++) {
                Permanent token = tokens.get(i);
                token.enterAttacking(true);
                if (batch.orTheirPlaneswalkers()) {
                    token.setEntryAttackSide(new AttackTargetRestriction.Side(attackTargets.get(i), true));
                } else if (attackTargets.get(i) != null) {
                    token.setAttackTarget(attackTargets.get(i));
                }
            }
        }
        // The tokens enter in one event (CR 603.2c), also when the creating player's replacement order resumes the
        // creation outside the resolution's own batch: the abilities they trigger wait for the batch to close, so
        // their choices begin after the resolving ability finishes (Lucy MacLean's draw comes first).
        gameData.rulesEvents.beginBatch();
        try {
            return putPreparedTokenCopiesOntoBattlefield(gameData, entry, tokens, tokenControllerId,
                    effect, batch.afterEntry());
        } finally {
            gameData.rulesEvents.endBatch();
        }
    }

    /**
     * Builds the tokens of one added group of a token-copy event: substitutes, copies of another card, or tokens a
     * replacement added from a blueprint, with the attack target and copied card of each.
     */
    private void addGroup(GameData gameData, TokenCopyBatch batch, TokenCreationEvent event,
                          TokenCreationEvent.TokenGroup group, UUID firstAttackTarget, List<Permanent> tokens,
                          List<UUID> attackTargets, List<Card> copiedCards) {
        UUID tokenControllerId = event.controllerId();
        if (group.substitute()) {
            addSubstitutes(gameData, batch, tokenControllerId, group, event.sourceSetCode(), tokens);
            attackTargets.addAll(Collections.nCopies(tokens.size() - attackTargets.size(),
                    group.copyOf() == null ? firstAttackTarget : batch.attackTargetOf(group.copyOf())));
            copiedCards.addAll(Collections.nCopies(tokens.size() - copiedCards.size(), group.copyOf()));
            return;
        }
        if (group.copies()) {
            addPreparedCopies(gameData, batch, tokenControllerId, group.copyOf(), group.count(), tokens);
            attackTargets.addAll(Collections.nCopies(tokens.size() - attackTargets.size(),
                    batch.attackTargetOf(group.copyOf())));
            copiedCards.addAll(Collections.nCopies(tokens.size() - copiedCards.size(), group.copyOf()));
            return;
        }
        CreateTokenEffect blueprint = group.blueprint();
        for (int i = 0; i < group.count(); i++) {
            Card addedCard = TokenCardFactory.create(blueprint.profile(), blueprint.tokenPower(),
                    blueprint.tokenToughness(), event.sourceSetCode());
            tokens.add(newToken(gameData, batch, addedCard));
            attackTargets.add(firstAttackTarget);
            copiedCards.add(null);
        }
    }

    /** Builds {@code count} copies of {@code sourceCard} with the batch's exceptions and riders into {@code tokens}. */
    private void addPreparedCopies(GameData gameData, TokenCopyBatch batch, UUID tokenControllerId, Card sourceCard,
                                   int count, List<Permanent> tokens) {
        CreateTokenCopyOfTargetPermanentEffect effect = batch.effect();
        for (int copy = 0; copy < count; copy++) {
            Permanent preparedToken = newToken(gameData, batch, buildTokenCopyCard(sourceCard, effect, batch.entry().getCard()));
            if (batch.copyRider() != null) {
                batch.copyRider().accept(sourceCard, preparedToken);
            }
            tokens.add(preparedToken);
        }
    }

    /**
     * Builds the {@code group.count()} Cats or Dogs Jinnie Fay substituted for tokens of the batch into
     * {@code tokens}. They aren't copies, so the copy rider doesn't apply, but they get the creating effect's riders
     * (haste, granted death trigger), since anything else the creating effect specifies still applies to her tokens
     * (Jinnie Fay ruling, 2022-04-29).
     */
    private static void addSubstitutes(GameData gameData, TokenCopyBatch batch, UUID tokenControllerId,
                                       TokenCreationEvent.TokenGroup group, String setCode, List<Permanent> tokens) {
        CreateTokenEffect blueprint = group.blueprint();
        for (int i = 0; i < group.count(); i++) {
            Card substitute = TokenCardFactory.create(blueprint.profile(), blueprint.tokenPower(),
                    blueprint.tokenToughness(), setCode);
            tokens.add(newToken(gameData, batch, substitute));
        }
    }

    /**
     * A token of {@code batch} with {@code tokenCard}, which has what the creating effect says it gains for as long as
     * it exists ("it gains haste and 'When this token dies, draw a card'"). That isn't part of the copiable values, so
     * it is an effect on the permanent a copy of the token won't pick up (CR 707.2).
     */
    private static Permanent newToken(GameData gameData, TokenCopyBatch batch, Card tokenCard) {
        Permanent token = new Permanent(tokenCard);
        TokenInstructions instructions = batch.effect().instructions();
        if (!instructions.gains().isEmpty() && instructions.gainsFor().equals(Duration.PERMANENT)) {
            gameData.addEffectOnPermanent(batch.entry(), new GrantKeywordEffect(instructions.gains(), Subjects.target()),
                    token.getId(), Duration.PERMANENT);
        }
        instructions.gainedAbilities().forEach(ability -> gameData.grantAbilityToPermanent(batch.entry(), ability,
                token.getId(), Duration.PERMANENT));
        return token;
    }

    private List<UUID> putPreparedTokenCopiesOntoBattlefield(GameData gameData, StackEntry entry,
                                                            List<Permanent> tokens, UUID tokenControllerId,
                                                            CreateTokenCopyOfTargetPermanentEffect effect,
                                                            BiConsumer<GameData, List<Permanent>> afterEntry) {
        for (int i = 0; i < tokens.size(); i++) {
            Permanent token = tokens.get(i);
            if (!token.getCard().isAura() || token.getCard().isEnchantZone() || token.isAttached()) continue;
            var enchantable = auraAttachmentService.enchantableObjects(gameData, token.getCard(), tokenControllerId);
            List<UUID> hosts = new ArrayList<>(enchantable.permanentIds());
            hosts.removeIf(id -> gameQueryService.cantBeEnchantedByOtherAuras(gameData,
                    gameQueryService.findPermanentById(gameData, id)));
            hosts.addAll(enchantable.playerIds());
            enchantable.graveyardCards().forEach(card -> hosts.add(card.getId()));
            if (hosts.isEmpty()) continue;
            if (hosts.size() == 1) {
                token.setAttachedTo(hosts.getFirst());
            } else {
                var context = new PermanentChoiceContext.PreparedTokenCopyAttachments(tokenControllerId, entry, effect,
                        tokens, i, afterEntry);
                if (!enchantable.graveyardCards().isEmpty()) {
                    battlefieldEntryBatchSupport.getObject().beginGraveyardCardHostChoice(gameData, tokenControllerId,
                            token.getCard(), enchantable.graveyardCards(), context);
                    return List.of();
                }
                playerInputService.beginRulePermanentChoice(gameData, tokenControllerId, hosts, context,
                        GameText.builder().text("Choose what ").ref(FaceDownVisibility.ref(gameData, token))
                                .text(" will enchant.").build());
                return List.of();
            }
        }
        tokens = tokens.stream().filter(token -> !token.getCard().isAura()
                || token.getCard().isEnchantZone() || token.isAttached()).toList();
        for (Permanent token : tokens) {
            // "Enters with an additional counter" (CR 122.6): the counters are there as it enters, so
            // entry triggers that read power or counters see them.
            effect.instructions().measuredCounters().forEach(token::enterWithCounters);
            // An instruction, over which an "enters untapped" replacement applies (CR 614.1d).
            if (effect.instructions().tapped()) {
                token.tap();
            }
        }
        var creation = new PermanentChoiceContext.PreparedTokenCopyAttachments(tokenControllerId, entry, effect,
                tokens, tokens.size(), afterEntry);
        Set<CardType> tappedTypes = enterTappedTypes(gameData);
        PendingTokenEntry tokenEntry = battlefieldEntryBatchSupport.getObject().settleTokenEntry(gameData,
                PendingTokenEntry.of(creation, tokens.stream()
                .map(token -> new BattlefieldEntryRequest(tokenControllerId, token, tappedTypes, List.of(),
                        entry.getTokenCopyXValue(), false, List.of()))
                .toList()));
        return tokenEntry == null ? List.of() : placeTokenCopies(gameData, tokenEntry);
    }

    /** Puts token copies whose as-enters choices are all made onto the battlefield. */
    public void completeTokenEntryChoices(GameData gameData, PendingTokenEntry answered) {
        placeTokenCopies(gameData, answered);
    }

    /** The types of permanents that enter tapped now, before any token of the event entered. */
    private Set<CardType> enterTappedTypes(GameData gameData) {
        SimultaneousTokenEntry together = gameData.simultaneousTokenEntry;
        Set<CardType> types = EnumSet.noneOf(CardType.class);
        types.addAll(together != null
                ? together.enterTappedTypes(() -> battlefieldEntryService.snapshotEnterTappedTypes(gameData))
                : battlefieldEntryService.snapshotEnterTappedTypes(gameData));
        return types;
    }

    /** Puts the copies onto the battlefield together, each as its entry says. */
    private List<UUID> placeTokenCopies(GameData gameData, PendingTokenEntry tokenEntry) {
        var creation = tokenEntry.copies();
        StackEntry entry = creation.entry();
        UUID tokenControllerId = creation.controllerId();
        CreateTokenCopyOfTargetPermanentEffect effect = creation.copyEffect();
        BiConsumer<GameData, List<Permanent>> afterEntry = creation.afterEntry();
        List<Permanent> tokens = tokenEntry.entries().stream().map(BattlefieldEntryRequest::permanent).toList();
        // CR 614.12: the tokens enter together, so none applies its own entry replacements to the others. Inside a
        // simultaneous token entry that is every token of the event, whichever creation placed it.
        SimultaneousTokenEntry together = gameData.simultaneousTokenEntry;
        Set<CardType> enterTappedTypes = enterTappedTypes(gameData);
        List<Permanent> simultaneouslyEntered = tokens;
        if (together != null) {
            together.entered().addAll(tokens);
            simultaneouslyEntered = together.entered();
        }
        List<UUID> createdIds = new ArrayList<>();
        for (BattlefieldEntryRequest request : tokenEntry.entriesInOrder()) {
            if (request == null) {
                continue;
            }
            Permanent tokenPermanent = request.permanent();
            battlefieldEntryService.resumeEntry(gameData,
                    request.withBatchState(tokenPermanent, enterTappedTypes, simultaneouslyEntered));
            entry.addCreatedToken(tokenPermanent.getId(),
                    gameQueryService.findPermanentController(gameData, tokenPermanent.getId()));
            createdIds.add(tokenPermanent.getId());
            if (effect.linkedToSource() && entry.getSourcePermanentId() != null) {
                gameData.sourceCreatedTokens
                        .computeIfAbsent(entry.getSourcePermanentId(), ignored -> ConcurrentHashMap.newKeySet())
                        .add(tokenPermanent.getId());
            }

            scheduleLater(gameData, entry, tokenControllerId, tokenPermanent, effect.instructions().later());
            if (effect.instructions().gainsFor().equals(Duration.UNTIL_END_OF_TURN)) {
                Set<Keyword> gained = GainableAbilities.keywords(gameQueryService, gameData, tokenPermanent,
                        effect.instructions().gains());
                if (!gained.isEmpty()) {
                    gameData.addEffectOnPermanent(entry, new GrantKeywordEffect(gained, Subjects.target()),
                            tokenPermanent.getId(), Duration.UNTIL_END_OF_TURN);
                }
            }

            Card sourceCard = tokenPermanent.getCard();
            // A copy with no name copies a face-down permanent's values (CR 707.2), described as that source was.
            gameLogService.append(gameData, "".equals(sourceCard.getName())
                    ? GameLog.text("A token copy of " + Permanent.FACE_DOWN_PERMANENT + " is created.")
                    : GameLog.textCardText("A token copy of ", sourceCard, " is created."));
        }
        List<Permanent> enteredTokens = tokens;
        // Run in the game the entry ends in, which may be a simulated copy of this one: each token is read from it.
        Consumer<GameData> entryNotifications = game -> {
            List<Permanent> entered = enteredTokens.stream()
                    .map(token -> gameQueryService.findPermanentById(game, token.getId()))
                    .filter(Objects::nonNull).toList();
            for (Permanent token : entered) {
                if (!token.isFaceDown() && token.getCard().isSaga()) {
                    sagaChapterService.initializeSaga(game, token, token.getCard(), tokenControllerId);
                }
            }
            battlefieldEntryBatchSupport.getObject().processEntries(game, entered);
        };
        gameData.notifyTokensEntered(entryNotifications);
        animateTokensThatAreNotCreatures(gameData, entry, tokens, tokenControllerId, effect);
        if (afterEntry != null) {
            afterEntry.accept(gameData, tokens);
        }
        return createdIds;
    }

    /**
     * Sets up what happens to {@code token} later. One resolution's tokens share a single "exile them at end of combat"
     * delayed trigger; the source card is the batching key. The ability that created a delayed trigger keeps
     * controlling it and remains its source, even if a token changes control (CR 603.7e), but a sacrifice at the next
     * end step is for the player who created the token, only while they control it.
     */
    private static void scheduleLater(GameData gameData, StackEntry entry, UUID tokenControllerId, Permanent token,
                                      DelayedPermanentActionKind later) {
        if (later == null) {
            return;
        }
        DelayedPermanentAction action = new DelayedPermanentAction(token.getId(), later);
        if (later == DelayedPermanentActionKind.SACRIFICE_AT_END_STEP) {
            DelayedPermanentActions.schedule(gameData, tokenControllerId, entry.getCard(), entry.getSourcePermanentId(),
                    action, ActivePlayer.ANY);
        } else {
            DelayedPermanentActions.schedule(gameData, entry, action, ActivePlayer.ANY);
        }
    }

    /**
     * Applies the effect's post-entry animation to each token that is not a creature. The tokens have
     * already entered as plain copies, so entry triggers did not see the animation's types.
     */
    private void animateTokensThatAreNotCreatures(GameData gameData, StackEntry entry, List<Permanent> tokens,
                                                  UUID tokenControllerId,
                                                  CreateTokenCopyOfTargetPermanentEffect effect) {
        AnimatePermanentsEffect animation = effect.animateIfNotCreature();
        if (animation == null) {
            return;
        }
        int power = ((Fixed) animation.power()).value();
        int toughness = ((Fixed) animation.toughness()).value();
        String sourceName = entry.getCard() == null ? effect.exceptions().name() : entry.getCard().getName();
        for (Permanent token : tokens) {
            if (gameQueryService.findPermanentById(gameData, token.getId()) == null
                    || gameQueryService.isCreature(gameData, token)) {
                continue;
            }
            animationSupport.getObject().animatePermanently(gameData, token, animation, power, toughness,
                    sourceName, entry.getSourcePermanentId(), entry.getControllerId());
        }
    }

    /** Resumes the token-copy batch after one legal, untargeted Aura attachment choice. */
    public void completeTokenCopyAttachmentChoice(GameData gameData, UUID attachmentId,
            PermanentChoiceContext.PreparedTokenCopyAttachments context) {
        context.tokens().get(context.choosingIndex()).setAttachedTo(attachmentId);
        putPreparedTokenCopiesOntoBattlefield(gameData, context.entry(), context.tokens(),
                context.controllerId(), context.copyEffect(), context.afterEntry());
    }

    /**
     * The card of a token that's a copy of {@code sourceCard} with {@code effect}'s exceptions, all of them part of its
     * copiable values (CR 707.9). The copy's back face or flipped half is built by the same copy (CR 707.8a) and gets
     * the exceptions too; a prepare spell back face ignores them.
     *
     * @param targetingSourceCard the card whose target groups the targets of an added ability were declared in
     */
    private static Card buildTokenCopyCard(Card sourceCard, CreateTokenCopyOfTargetPermanentEffect effect,
                                           Card targetingSourceCard) {
        CopyExceptions exceptions = effect.exceptions();
        boolean powerToughnessSet = exceptions.power() != null;
        boolean creatureTypesSet = !exceptions.creatureTypes().isEmpty();
        // A copy given its color doesn't copy an ability that defines its color (CR 707.9d).
        boolean colorSet = exceptions.colors() != null;

        Card tokenCard = new Card();
        tokenCard.setName(exceptions.name() != null ? exceptions.name() : sourceCard.getName());
        setCopiedTypes(tokenCard, sourceCard, exceptions);
        tokenCard.setManaCost(exceptions.noManaCost() || sourceCard.getManaCost() == null
                ? "" : sourceCard.getManaCost());
        tokenCard.copyRoomDoorsFrom(sourceCard);
        tokenCard.setToken(true);
        // An inset frame stays part of the copy and ignores the copy exceptions (CR 723.3c).
        tokenCard.copyInsetFrameFrom(sourceCard);
        if (sourceCard.getBackFaceCard() != null && !sourceCard.isModalDoubleFaced()) {
            Card backFace = sourceCard.getBackFaceCard();
            if (backFace.hasType(CardType.INSTANT) || backFace.hasType(CardType.SORCERY)) {
                tokenCard.setBackFaceCard(backFace);
            } else {
                Card otherFace = buildTokenCopyCard(backFace, effect, targetingSourceCard);
                if (sourceCard.isFlipCard()) {
                    tokenCard.setFlippedHalf(otherFace);
                } else {
                    tokenCard.setBackFaceCard(otherFace);
                }
            }
        }
        setCopiedColors(tokenCard, sourceCard, exceptions);
        EnumSet<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
        if (sourceCard.getSupertypes() != null) {
            supertypes.addAll(sourceCard.getSupertypes());
        }
        supertypes.removeAll(exceptions.removedSupertypes());
        supertypes.addAll(exceptions.addedSupertypes());
        tokenCard.setSupertypes(supertypes);
        tokenCard.setPower(powerToughnessSet ? exceptions.fixedPower() : sourceCard.getPower());
        tokenCard.setToughness(powerToughnessSet ? exceptions.fixedToughness() : sourceCard.getToughness());
        tokenCard.setLoyalty(exceptions.startingLoyalty() != null
                ? exceptions.startingLoyalty() : sourceCard.getLoyalty());
        tokenCard.setAttachRestriction(sourceCard.getAttachRestriction());
        tokenCard.setCardText(sourceCard.getCardText());
        tokenCard.copyMorphFrom(sourceCard);
        tokenCard.setSetCode(sourceCard.getSetCode());
        tokenCard.setCollectorNumber(sourceCard.getCollectorNumber());

        Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
        if (sourceCard.getKeywords() != null) {
            keywords.addAll(sourceCard.getKeywords());
        }
        keywords.addAll(exceptions.addedKeywords());
        if (creatureTypesSet) {
            keywords.remove(Keyword.CHANGELING);
        }
        if (colorSet) {
            keywords.remove(Keyword.DEVOID);
        }
        keywords.removeAll(exceptions.withoutKeywords());
        if (!keywords.isEmpty()) {
            tokenCard.setKeywords(keywords);
        }

        tokenCard.addCastingCostsAndSpellEffectsFrom(sourceCard,
                copied -> !powerToughnessSet || !copied.isPowerToughnessDefining());
        tokenCard.addStaticAbilitiesFrom(sourceCard, copied -> (!powerToughnessSet || !copied.isPowerToughnessDefining())
                && !(colorSet && definesOwnColor(copied))
                && !(creatureTypesSet && PermanentCopierService.definesOwnCreatureTypes(copied)));
        for (TriggeredAbility ability : sourceCard.getTriggeredAbilities()) {
            if (!powerToughnessSet || ability.effects().stream()
                    .noneMatch(registration -> registration.effect().isPowerToughnessDefining())) {
                tokenCard.addTriggeredAbility(ability);
            }
        }
        tokenCard.copyTargetingFrom(sourceCard);
        for (Ability ability : exceptions.addedAbilities()) {
            if (ability instanceof StaticAbility statik) {
                statik.effects().forEach(added -> tokenCard.addStaticEffect(statik.zones(), added));
            } else if (ability instanceof TriggeredAbility triggered) {
                // The token's added abilities are its own objects on the stack, as every triggered ability is,
                // not part of the copied card's abilities (CR 603.3).
                tokenCard.addTriggeredAbilityWithTargetingFrom(targetingSourceCard, triggered);
            }
        }
        for (ActivatedAbility ability : sourceCard.getActivatedAbilities(Zone.BATTLEFIELD)) {
            tokenCard.addActivatedAbility(ability);
        }
        if (!exceptions.withoutEffects().isEmpty()) {
            tokenCard.removeEffectsIf(copied -> exceptions.withoutEffects().contains(copied.getClass()));
        }
        return tokenCard;
    }

    /** Gives the copy the copied colors with the exceptions to them. */
    private static void setCopiedColors(Card tokenCard, Card sourceCard, CopyExceptions exceptions) {
        List<CardColor> given = exceptions.colors();
        tokenCard.setColor(given == null ? sourceCard.getColor() : given.isEmpty() ? null : given.getFirst());
        List<CardColor> colors = new ArrayList<>();
        if (given != null) {
            colors.addAll(given);
        } else if (sourceCard.getColors() != null) {
            colors.addAll(sourceCard.getColors());
        }
        for (CardColor added : exceptions.addedColors()) {
            if (!colors.contains(added)) {
                colors.add(added);
            }
        }
        tokenCard.setColors(colors);
    }

    /**
     * Gives the copy the copied card types and subtypes with the exceptions to them. Card types it is given replace the
     * copied ones, and the subtypes of a type it lost go with it (CR 205.1a); creature types it is given replace only
     * its creature types. A subtype it is given in addition is one it can have (CR 205.3d): a copied land becomes no
     * Zombie.
     */
    private static void setCopiedTypes(Card tokenCard, Card sourceCard, CopyExceptions exceptions) {
        Set<CardType> given = exceptions.cardTypes();
        tokenCard.setType(sourceCard.getType());
        Set<CardType> additional = EnumSet.noneOf(CardType.class);
        if (given.isEmpty()) {
            additional.addAll(sourceCard.getAdditionalTypes());
            additional.addAll(exceptions.addedCardTypes());
            additional.remove(sourceCard.getType());
        } else {
            additional.addAll(given);
            CardType primary = additional.iterator().next();
            additional.remove(primary);
            tokenCard.setType(primary);
        }
        tokenCard.setAdditionalTypes(additional);

        List<CardSubtype> subtypes = new ArrayList<>();
        if (sourceCard.getSubtypes() != null) {
            subtypes.addAll(sourceCard.getSubtypes());
        }
        if (!exceptions.creatureTypes().isEmpty()) {
            subtypes.removeIf(CardSubtype::isCreatureType);
            subtypes.addAll(exceptions.creatureTypes());
        }
        boolean canHaveCreatureTypes = tokenCard.hasType(CardType.CREATURE) || tokenCard.hasType(CardType.KINDRED);
        for (CardSubtype added : exceptions.addedSubtypes()) {
            if (!subtypes.contains(added) && (canHaveCreatureTypes || !added.isCreatureType())) {
                subtypes.add(added);
            }
        }
        if (given.equals(Set.of(CardType.CREATURE))) {
            subtypes.removeIf(subtype -> !subtype.isCreatureType());
        } else if (!given.isEmpty()) {
            subtypes.removeIf(subtype -> !canHaveCreatureTypes && subtype.isCreatureType()
                    || !given.contains(CardType.LAND) && CardSubtype.landTypes().contains(subtype)
                    || !given.contains(CardType.PLANESWALKER) && CardSubtype.planeswalkerTypes().contains(subtype));
        }
        tokenCard.setSubtypes(subtypes);
    }

    /** "This is [color]" or "this is all colors": a static ability of the copied card defining its own color. */
    private static boolean definesOwnColor(CardEffect effect) {
        return effect instanceof GrantColorEffect grant && grant.subject() instanceof PermanentSubject.Source
                && grant.filter() == null && !grant.ofChosenColor();
    }
}
