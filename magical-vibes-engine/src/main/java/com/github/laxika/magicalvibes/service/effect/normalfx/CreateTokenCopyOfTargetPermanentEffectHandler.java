package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.SubstituteTokenInstructions;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.PendingTokenCreationReplacement;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfChosenCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.CounterType;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Creates token copies of the permanents the effect's subject names. A target is read as the entry recorded it; every
 * other subject through {@link SubjectResolutionService}: "that creature" or "one of them" ({@code triggering()}),
 * each of them ({@code triggeringAll()}), the source's host ({@code attached()}), or one named permanent. A named
 * permanent that has left the battlefield is copied as it last existed (CR 608.2h, 111.12). The effect's own source
 * ({@code source()}) is copied as it is, else as it last existed on the battlefield, else as the source card
 * ({@link #resolveSourceCopies}).
 */
@Component
@RequiredArgsConstructor
public class CreateTokenCopyOfTargetPermanentEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final TokenCopySupport tokenCopySupport;
    private final com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService permanentCopierService;
    private final AmountEvaluationService amountEvaluationService;
    private final EsixTokenReplacementSupport esixTokenReplacementSupport;
    private final ObjectProvider<CreateTokenCopyOfChosenCreatureEffectHandler> chosenCreatureCopyHandler;
    private final SubjectResolutionService subjectResolutionService;
    private final com.github.laxika.magicalvibes.service.input.PlayerInputService playerInputService;

    static Card buildTokenCopyCard(Card sourceCard, CreateTokenCopyOfTargetPermanentEffect effect) {
        return TokenCopySupport.buildTokenCopyCard(sourceCard, effect);
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopyOfTargetPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var copyEffect = measurePowerToughness(gameData, entry, (CreateTokenCopyOfTargetPermanentEffect) effect);
        PermanentSubject subject = copyEffect.subject();
        if (subject instanceof PermanentSubject.Source) {
            resolveSourceCopies(gameData, entry, copyEffect);
            return;
        }

        // "A copy of one of them" (a triggering subject; a target subject copies only its targets).
        if (subject instanceof PermanentSubject.Triggering) {
            List<UUID> group = triggeringPermanentIds(gameData, entry, effect);
            if (group.size() > 1) {
                List<UUID> candidates = gameQueryService.choosablePermanentIds(gameData, group).stream()
                        .filter(id -> gameQueryService.findPermanentById(gameData, id) != null)
                        .toList();
                if (candidates.size() > 1) {
                    gameData.interaction.setPermanentChoiceContext(
                            new com.github.laxika.magicalvibes.model.PermanentChoiceContext
                                    .CreateTokenCopyOfOneOfTriggeringPermanents());
                    playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), candidates,
                            "Choose one of the creatures that entered to create a token copy of.");
                    return;
                }
            }
        }

        List<UUID> targetIds = switch (subject) {
            case PermanentSubject.Target ignored -> targetIds(entry, copyEffect);
            case PermanentSubject.Triggering ignored -> triggeringPermanentToCopy(gameData, entry, effect);
            default -> subjectResolutionService.permanentIds(gameData, entry, effect, subject);
        };
        resolveCopies(gameData, entry, copyEffect, targetIds);
    }

    /**
     * {@code copyEffect} with the power and toughness its copy exception measures as it resolves (CR 707.9b, 608.2h)
     * fixed: "half that creature's power" is read once, before any token is created.
     */
    private CreateTokenCopyOfTargetPermanentEffect measurePowerToughness(
            GameData gameData, StackEntry entry, CreateTokenCopyOfTargetPermanentEffect copyEffect) {
        if (!copyEffect.exceptions().measuresPowerToughness()) {
            return copyEffect;
        }
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        AmountContext context = AmountContext.forStackEntry(entry, sourcePermanent);
        return copyEffect.withMeasuredPowerToughness(
                amountEvaluationService.evaluate(gameData, copyEffect.exceptions().basePower(), context),
                amountEvaluationService.evaluate(gameData, copyEffect.exceptions().baseToughness(), context));
    }

    /**
     * Creates {@code copyEffect}'s tokens for each of {@code targetIds}, offering a "first time you would create
     * tokens" replacement (Esix, Mirrormind Crown, Moonlit Meditation) first.
     */
    private void resolveCopies(GameData gameData, StackEntry entry, CreateTokenCopyOfTargetPermanentEffect copyEffect,
                               List<UUID> targetIds) {
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int copyCount = amountEvaluationService.evaluate(
                gameData, copyEffect.amount(), AmountContext.forStackEntry(entry, sourcePermanent));
        if (copyCount <= 0) {
            return;
        }

        if (resolveEsixReplacement(gameData, entry, copyEffect, targetIds, copyCount)) {
            return;
        }

        if (targetIds.size() > 1 && !copyEffect.createForTargetController() && copyEffect.tokenController() == null
                && (copyEffect.chooseAttackTarget() || !copyEffect.tappedAndAttacking())) {
            // One instruction ("for each of X target permanents, create X tokens", "for each attacking creature,
            // create a tapped and attacking copy"): the action is processed simultaneously (CR 608.2f), so token
            // replacement effects only see permanents already on the battlefield (a Doubling Season token
            // created by this very spell doesn't double its siblings).
            List<Card> copySources = new java.util.ArrayList<>();
            for (UUID targetId : targetIds) {
                Permanent targetPermanent = gameQueryService.findPermanentById(gameData, targetId);
                if (targetPermanent != null) {
                    copySources.addAll(Collections.nCopies(copyCount, copySourceFor(targetPermanent)));
                    continue;
                }
                Card lastKnownCard = copyEffect.chooseAttackTarget()
                        ? null : lastKnownCopySource(gameData, entry, copyEffect, targetId);
                if (lastKnownCard != null) {
                    copySources.addAll(Collections.nCopies(copyCount, lastKnownCard));
                }
            }
            if (copyEffect.chooseAttackTarget()) {
                tokenCopySupport.createTokenCopiesChoosingAttackTargets(gameData, entry, copySources,
                        sourcePermanent, entry.getControllerId(), copyEffect);
                return;
            }
            tokenCopySupport.createTokenCopies(gameData, entry, copySources, sourcePermanent,
                    entry.getControllerId(), copyEffect, null);
            return;
        }
        createTogether(gameData, targetIds, targetId -> resolveForTarget(gameData, entry, copyEffect, targetId,
                copyCount));
    }

    /**
     * Runs {@code creation} for each of {@code keys} (the copied permanents, or the players who create): the token
     * creations of one instruction, so with more than one their tokens enter as one simultaneous token entry
     * ({@link GameData#beginSimultaneousTokenEntry}). Each player's creation stays their own, so they order their own
     * replacements (CR 616.1), but no token sees the others as it enters (CR 101.4, 614.12) and a "one or more"
     * enters ability triggers once. Each creation starts with the earlier ones' tokens kept off the battlefield
     * ({@link GameData#hideSimultaneousTokenEntryTokens}).
     */
    private static void createTogether(GameData gameData, List<UUID> keys, Consumer<UUID> creation) {
        boolean together = keys.size() > 1;
        if (together) {
            gameData.beginSimultaneousTokenEntry();
        }
        try {
            for (UUID key : keys) {
                gameData.hideSimultaneousTokenEntryTokens();
                creation.accept(key);
            }
        } finally {
            if (together) {
                gameData.endSimultaneousTokenEntry();
            }
        }
    }

    /**
     * Copies the effect's own source (embalm, eternalize, offspring, Splinter Twin, "each opponent creates a token
     * that's a copy of it"): the source permanent, else as it last existed on the battlefield (CR 608.2h, 113.7a: a
     * planeswalker gone with its loyalty paid), else the source card itself (a graveyard ability, a "when you cast this
     * spell" trigger). The counters measured as it resolves are fixed first, so the substitutes of a token-creation
     * replacement enter with them too. Copies entering attacking attack what their controller chooses (CR 508.4) when
     * the effect says so.
     */
    private void resolveSourceCopies(GameData gameData, StackEntry entry,
                                     CreateTokenCopyOfTargetPermanentEffect copyEffect) {
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        Permanent lastKnownSource = sourcePermanent != null ? sourcePermanent : entry.getSourcePermanentSnapshot();
        Card copied = lastKnownSource != null ? copySourceFor(lastKnownSource) : entry.getCard();
        if (copied == null) {
            return;
        }
        AmountContext amountContext = AmountContext.forStackEntry(entry, sourcePermanent);
        int amount = amountEvaluationService.evaluate(gameData, copyEffect.amount(), amountContext);
        if (amount <= 0) {
            return;
        }
        Map<CounterType, Integer> measured = new EnumMap<>(CounterType.class);
        copyEffect.dynamicInitialCounters().forEach((counterType, count) -> {
            int value = amountEvaluationService.evaluate(gameData, count, amountContext);
            if (value > 0) {
                measured.put(counterType, value);
            }
        });
        CreateTokenCopyOfTargetPermanentEffect resolved = copyEffect.withMeasuredCounters(measured);

        if (resolved.tokenController() != null) {
            // Each of those players creates their copies, so their "first time you would create tokens" replacements
            // are offered to them as the creation happens (TokenCopySupport), and all their copies enter together.
            createTogether(gameData, subjectResolutionService.players(gameData, entry, copyEffect,
                    resolved.tokenController()), creatorId -> tokenCopySupport.createTokenCopies(gameData, entry,
                    Collections.nCopies(amount, copied), sourcePermanent, creatorId, resolved, null));
            return;
        }
        if (replaceFirstTokenCreation(gameData, entry, amount, entry.getControllerId(),
                new SubstituteTokenInstructions(resolved, null, null))) {
            return;
        }
        tokenCopySupport.createSourceTokenCopies(gameData, entry, copied, amount, sourcePermanent, resolved,
                resolved.tappedAndAttacking() && resolved.chooseAttackTarget());
    }

    private static List<UUID> targetIds(StackEntry entry, CreateTokenCopyOfTargetPermanentEffect copyEffect) {
        List<UUID> targetIds = entry.targetsForBoundEffectGroup(copyEffect);
        if (targetIds == null) {
            return !entry.getTargetIds().isEmpty()
                    ? entry.getTargetIds()
                    : !entry.getTargetCardIds().isEmpty()
                    ? entry.getTargetCardIds()
                    : entry.getTargetId() == null ? List.of() : List.of(entry.getTargetId());
        }
        if (targetIds.isEmpty() && entry.getDeclaredTargetIds().isEmpty() && entry.getTargetId() != null) {
            return List.of(entry.getTargetId());
        }
        return targetIds;
    }

    /**
     * The permanents the trigger event was about, recorded on the entry: the group of a "one or more" event, else its
     * one permanent.
     */
    private List<UUID> triggeringPermanentIds(GameData gameData, StackEntry entry, CardEffect effect) {
        return subjectResolutionService.permanentIds(gameData, entry, effect, Subjects.triggeringAll());
    }

    /**
     * "That creature", or "one of them" when only one of the event's permanents that can be chosen is still on the
     * battlefield: that one; with none left, the first, copied as it last existed on the battlefield (CR 608.2h).
     * "One of them" leaves out the permanents that can't be chosen; a lone "that creature" involves no choice.
     */
    private List<UUID> triggeringPermanentToCopy(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> group = triggeringPermanentIds(gameData, entry, effect);
        List<UUID> ids = group.size() > 1 ? gameQueryService.choosablePermanentIds(gameData, group) : group;
        return ids.stream()
                .filter(id -> gameQueryService.findPermanentById(gameData, id) != null)
                .findFirst()
                .or(() -> ids.stream().findFirst())
                .map(List::of)
                .orElse(List.of());
    }

    /**
     * Refuses {@code chosenPermanentId} as the answer when no resolution waits for it or it is no longer one of the
     * creatures that triggered the paused ability.
     */
    public void checkTriggeringPermanentChoice(GameData gameData, UUID chosenPermanentId) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            throw new IllegalStateException("No effect is waiting for a creature choice");
        }
        if (!triggeringPermanentIds(gameData, entry, waitingCopyEffect(gameData, entry)).contains(chosenPermanentId)
                || gameQueryService.findPermanentById(gameData, chosenPermanentId) == null) {
            throw new IllegalStateException("Choose a creature that entered");
        }
    }

    private CreateTokenCopyOfTargetPermanentEffect waitingCopyEffect(GameData gameData, StackEntry entry) {
        return measurePowerToughness(gameData, entry,
                entry.getEffectsToResolve().stream()
                        .filter(CreateTokenCopyOfTargetPermanentEffect.class::isInstance)
                        .map(CreateTokenCopyOfTargetPermanentEffect.class::cast)
                        .findFirst().orElseThrow());
    }

    /**
     * Copies the creature chosen from the group that triggered the paused ability, an answer
     * {@link #checkTriggeringPermanentChoice} accepted.
     */
    public void completeTriggeringPermanentChoice(GameData gameData, UUID chosenPermanentId) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        CreateTokenCopyOfTargetPermanentEffect copyEffect = waitingCopyEffect(gameData, entry);
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int copyCount = amountEvaluationService.evaluate(
                gameData, copyEffect.amount(), AmountContext.forStackEntry(entry, sourcePermanent));
        resolveForTarget(gameData, entry, copyEffect, chosenPermanentId, copyCount);
    }

    /**
     * Mirrormind Crown, Moonlit Meditation: {@code tokenControllerId}, the player who would have created the replaced
     * tokens, creates {@code amount} token copies of the creature or permanent {@code attachmentId} is attached to
     * instead, with the replaced creation's {@code instructions}; nothing when that Aura or Equipment is no longer
     * attached to a permanent. Offers no replacement of its own.
     */
    public void createCopiesOfHost(GameData gameData, StackEntry entry, UUID attachmentId, int amount,
                                   UUID tokenControllerId, SubstituteTokenInstructions instructions) {
        Permanent attachment = gameQueryService.findPermanentById(gameData, attachmentId);
        UUID hostId = attachment == null ? null : attachment.getAttachedTo();
        Permanent host = hostId == null ? null : gameQueryService.findPermanentById(gameData, hostId);
        if (host == null) {
            return;
        }
        createSubstitutes(gameData, entry, host, amount, tokenControllerId, instructions);
    }

    /**
     * The tokens a "create ... instead" replacement (Esix, Mirrormind Crown, Moonlit Meditation) creates in place of
     * {@code entry}'s: {@code tokenControllerId} creates {@code amount} copies of {@code copied} with the replaced
     * creation's {@code instructions} (tapped and attacking, entering with counters, exiled or sacrificed later,
     * linked to the source), which still apply to the tokens created instead. They are created by {@code entry}
     * whoever creates them, so its source and controller keep the instructions (a delayed exile is controlled by the
     * creating ability's controller, CR 603.7e). Offers no replacement of its own.
     */
    public void createSubstitutes(GameData gameData, StackEntry entry, Permanent copied, int amount,
                                  UUID tokenControllerId, SubstituteTokenInstructions instructions) {
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        tokenCopySupport.createSubstituteTokenCopies(gameData, entry, copySourceFor(copied), amount,
                sourcePermanent, tokenControllerId, instructions);
    }

    /**
     * Esix, Fractal Bloom: the first token creation of the controller's turn may instead copy a chosen
     * creature. The offer parks the creation in {@code pendingTokenCreationReplacement}; this effect is
     * re-run once the optional replacement is answered and continues normally when it was declined.
     *
     * @return {@code true} when the effect has been fully handled by the replacement or is waiting for it
     */
    private boolean resolveEsixReplacement(GameData gameData, StackEntry entry,
                                           CreateTokenCopyOfTargetPermanentEffect copyEffect,
                                           List<UUID> targetIds, int copyCount) {
        SubstituteTokenInstructions instructions = new SubstituteTokenInstructions(copyEffect,
                replacedAttackTarget(gameData, entry, copyEffect, targetIds), null);
        if (gameData.pendingTokenCreationReplacement != null) {
            return replaceFirstTokenCreation(gameData, entry, copyCount, entry.getControllerId(), instructions);
        }
        if (copyEffect.createForTargetController() || copyEffect.tokenController() != null) {
            // Another player may create these copies: the replacements of whoever does are offered to them as the
            // creation happens (TokenCopySupport).
            return false;
        }
        // A copy of a permanent that left is made from its last known information (Red Sun's Twilight's destroyed
        // artifacts), so it is one of the tokens the replacement may replace.
        long existingTargets = targetIds.stream()
                .filter(targetId -> gameQueryService.findPermanentById(gameData, targetId) != null
                        || lastKnownCopySource(gameData, entry, copyEffect, targetId) != null)
                .count();
        if (existingTargets == 0) {
            return false;
        }
        return replaceFirstTokenCreation(gameData, entry, (int) (copyCount * existingTargets),
                entry.getControllerId(), instructions);
    }

    /**
     * What the replaced tapped-and-attacking copies would have attacked, for the substitutes: the entry's attacked
     * player or permanent, else what the first copied permanent attacks; {@code null} when the copies don't enter
     * attacking or their controller chooses.
     */
    private UUID replacedAttackTarget(GameData gameData, StackEntry entry,
                                      CreateTokenCopyOfTargetPermanentEffect copyEffect, List<UUID> targetIds) {
        if (!copyEffect.tappedAndAttacking() || copyEffect.chooseAttackTarget()) {
            return null;
        }
        if (entry.getAttackedTargetId() != null) {
            return entry.getAttackedTargetId();
        }
        return targetIds.stream()
                .map(targetId -> gameQueryService.findPermanentById(gameData, targetId))
                .filter(java.util.Objects::nonNull)
                .map(Permanent::getAttackTarget)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /**
     * The "first time you would create one or more tokens" replacements (Esix, Mirrormind Crown, Moonlit Meditation)
     * for a creation of {@code amount} tokens by {@code entry}'s controller, a token copy of any kind (Esix's ruling:
     * "This effect can apply to any token"). On the re-run after the answer: accepted, the substitutes are created and
     * {@code true} returned; declined, {@code false}, and the caller creates its tokens without a second offer.
     * Otherwise one available replacement is offered, the creation parked in {@code pendingTokenCreationReplacement}
     * for the re-run of the resolving effect, and {@code true} returned.
     *
     * @return {@code true} when the creation was replaced or waits for the answer
     */
    public boolean replaceFirstTokenCreation(GameData gameData, StackEntry entry, int amount) {
        return replaceFirstTokenCreation(gameData, entry, amount, entry.getControllerId());
    }

    /**
     * {@link #replaceFirstTokenCreation(GameData, StackEntry, int)} for {@code amount} tokens {@code creatorId} would
     * create ("target opponent creates a token that's a copy of it"): the replacements are that player's, offered to
     * them (CR 111.2), and that player creates the substitutes.
     */
    public boolean replaceFirstTokenCreation(GameData gameData, StackEntry entry, int amount, UUID creatorId) {
        return replaceFirstTokenCreation(gameData, entry, amount, creatorId, SubstituteTokenInstructions.NONE);
    }

    /**
     * {@link #replaceFirstTokenCreation(GameData, StackEntry, int, UUID)} for a creation whose {@code instructions}
     * the substitutes keep: the replacement changes which tokens are created, not what the creating effect does with
     * them.
     */
    public boolean replaceFirstTokenCreation(GameData gameData, StackEntry entry, int amount, UUID creatorId,
                                             SubstituteTokenInstructions instructions) {
        PendingTokenCreationReplacement pending = gameData.pendingTokenCreationReplacement;
        if (pending != null) {
            gameData.pendingTokenCreationReplacement = null;
            Boolean accepted = gameData.resolvedMayAccepted;
            gameData.resolvedMayAccepted = null;
            if (!Boolean.TRUE.equals(accepted)) {
                return false;
            }
            if (pending.copyChosenCreature()) {
                chosenCreatureCopyHandler.getObject().resolveFor(gameData, entry,
                        new CreateTokenCopyOfChosenCreatureEffect(pending.amount(), pending.replacementPermanentId()),
                        creatorId, instructions);
            } else {
                createCopiesOfHost(gameData, entry, pending.replacementPermanentId(), pending.amount(), creatorId,
                        instructions);
            }
            return true;
        }
        return esixTokenReplacementSupport.offerAttachedCopy(gameData, creatorId, amount, 0, 0)
                || esixTokenReplacementSupport.offer(gameData, creatorId, amount, 0, 0);
    }

    /**
     * The card a token copy of {@code targetPermanent} copies: its copiable values, or the original card of a
     * transformed daybound permanent.
     */
    Card copySourceFor(Permanent targetPermanent) {
        return targetPermanent.isTransformed()
                && targetPermanent.getOriginalCard().getBackFaceCard() != null
                && targetPermanent.getOriginalCard().hasKeyword(com.github.laxika.magicalvibes.model.Keyword.DAYBOUND)
                ? targetPermanent.getOriginalCard() : permanentCopierService.copiableCard(targetPermanent);
    }

    void resolveForTarget(GameData gameData, StackEntry entry,
                          CreateTokenCopyOfTargetPermanentEffect effect, UUID targetId) {
        resolveForTarget(gameData, entry, effect, targetId, 1);
    }

    void resolveForTarget(GameData gameData, StackEntry entry,
                          CreateTokenCopyOfTargetPermanentEffect effect, UUID targetId, int copyCount) {
        Permanent targetPermanent = gameQueryService.findPermanentById(gameData, targetId);
        if (targetPermanent == null) {
            resolveForDepartedTarget(gameData, entry, effect, targetId, copyCount);
            return;
        }
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (effect.tokenController() != null) {
            Card copySource = copySourceFor(targetPermanent);
            createTogether(gameData, subjectResolutionService.playersFor(gameData, entry, effect,
                    effect.tokenController(), targetId), creatorId -> tokenCopySupport.createTokenCopies(gameData,
                    entry, Collections.nCopies(copyCount, copySource), sourcePermanent, creatorId, effect, null));
            return;
        }
        UUID tokenControllerId = entry.getControllerId();
        if (effect.createForTargetController()) {
            UUID targetControllerId = gameQueryService.findPermanentController(gameData, targetId);
            if (targetControllerId != null) {
                tokenControllerId = targetControllerId;
            }
        }
        if (effect.chooseAttackTarget()) {
            tokenCopySupport.createTokenCopiesChoosingAttackTargets(gameData, entry,
                    Collections.nCopies(copyCount, copySourceFor(targetPermanent)), sourcePermanent,
                    tokenControllerId, effect);
            return;
        }
        UUID attackTargetId = effect.tappedAndAttacking()
                ? entry.getAttackedTargetId() != null
                ? entry.getAttackedTargetId()
                : targetPermanent.getAttackTarget()
                : null;
        List<UUID> attackTargetIds = attackTargetId == null ? null : List.of(attackTargetId);
        Card copySource = copySourceFor(targetPermanent);
        tokenCopySupport.createTokenCopies(gameData, entry, Collections.nCopies(copyCount, copySource),
                sourcePermanent, tokenControllerId, effect, attackTargetIds);
    }
    /**
     * Copies a target that left the battlefield before this resolution, using the card it had as it last
     * existed on the battlefield (CR 608.2h). Choices that depend on a live target are skipped.
     */
    private void resolveForDepartedTarget(GameData gameData, StackEntry entry,
                                          CreateTokenCopyOfTargetPermanentEffect effect, UUID targetId, int copyCount) {
        Card lastKnownCard = lastKnownCopySource(gameData, entry, effect, targetId);
        if (lastKnownCard == null || effect.chooseAttackTarget()) {
            return;
        }
        UUID tokenControllerId = entry.getControllerId();
        if (effect.createForTargetController()) {
            tokenControllerId = entry.getRemovedPermanentControllers().get(targetId);
            if (tokenControllerId == null) {
                return;
            }
        }
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (effect.tokenController() != null) {
            createTogether(gameData, subjectResolutionService.playersFor(gameData, entry, effect,
                    effect.tokenController(), targetId), creatorId -> tokenCopySupport.createTokenCopies(gameData,
                    entry, Collections.nCopies(copyCount, lastKnownCard), sourcePermanent, creatorId, effect, null));
            return;
        }
        UUID attackTargetId = effect.tappedAndAttacking() ? entry.getAttackedTargetId() : null;
        List<UUID> attackTargetIds = attackTargetId == null ? null : List.of(attackTargetId);
        tokenCopySupport.createTokenCopies(gameData, entry, Collections.nCopies(copyCount, lastKnownCard),
                sourcePermanent, tokenControllerId, effect, attackTargetIds);
    }

    /**
     * The card a token copy of {@code permanentId}, which has left the battlefield, copies: its copiable values as it
     * last existed there (CR 608.2h, 707.2), read from the departure snapshot the game kept of it the way a permanent
     * on the battlefield is read ({@link #copySourceFor}), so a face-down one copies as its face-down characteristics
     * (CR 708.2), a bestowed one as the creature it is printed as, and its copy effects are included while its
     * counters, Auras and other effects are not; else the card the entry recorded of it. A target counts only when
     * this resolution moved it (the entry recorded it): one that left before is an illegal target.
     */
    private Card lastKnownCopySource(GameData gameData, StackEntry entry, CreateTokenCopyOfTargetPermanentEffect effect,
                                     UUID permanentId) {
        Card recorded = entry.lastKnownPermanentCard(permanentId);
        if (recorded == null && effect.subject() instanceof PermanentSubject.Target) {
            return null;
        }
        Permanent departed = gameData.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> permanentId.equals(snapshot.getId()))
                .findFirst()
                .orElse(null);
        if (departed != null) {
            return copySourceFor(departed);
        }
        return PermanentCopierService.lastKnownCardToCopy(gameData, entry, permanentId, recorded);
    }
}
