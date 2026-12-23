package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.service.effect.normalfx.CastOfferRounds;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordsToKickedSpellEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOwnCastCostUnlessRevealSubtypeEffect;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * The one step every cast takes as its spell becomes cast (CR 601.2i), whichever route cast it: the hand's cast
 * pipeline ({@link SpellCastingService}) and every effect that casts a spell while it resolves (CR 608.2g, 707.12).
 * Each route puts its spell on the stack, its costs paid (CR 601.2h), and hands it here, which
 * <ul>
 *   <li>stamps what the spell was cast as: its face's characteristics (a face-down spell's are only those of a
 *   face-down spell, CR 708.4), the keywords its splice, kicker and split-second grants give it, the mana spent on it,
 *   whether it was cast during its caster's main phase and whether its caster controlled a Dragon, Faerie, Mount or
 *   modified creature as it was cast;</li>
 *   <li>charges the commander tax of a spell cast from the command zone (CR 903.8);</li>
 *   <li>records the cast and logs it, with the card a reveal-or-pay cost revealed;</li>
 *   <li>emits the cast event ({@link SpellEvents#cast}), which triggers the spell-cast abilities, and the
 *   becomes-the-target event of the targets it chose (CR 601.2c);</li>
 *   <li>puts the triggers its costs and its mana abilities held onto the stack above it.</li>
 * </ul>
 * It is the only code that records a spell cast and emits the cast event ({@code SpellCastFinalizerArchTest}), so a
 * new cast-time stamp is written here once and every route gets it. What happens after (state-based actions,
 * priority, the resolution that cast it going on) stays with the route.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpellCastFinalizer {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final GameLogService gameLogService;
    private final CardRevealService cardRevealService;
    private final SpellEvents spellEvents;
    private final TargetTriggers targetTriggers;

    /**
     * One spell becoming cast.
     *
     * @param casterId          the player who cast it
     * @param card              the card it was cast from: the stack entry's card, or the physical card the hand's cast
     *                          pipeline removed for it, sharing its id
     * @param entry             the spell on the stack, or {@code null} when the hand's cast pipeline couldn't find it
     *                          on top of the stack
     * @param castZone          the zone it was cast from (CR 601.2a), {@code null} for the hand; the command zone when
     *                          the cast is a commander's
     * @param castModalBackFace it was cast as the back face of a modal double-faced card, so its spell-cast triggers
     *                          see that face's characteristics
     * @param log               the log line the cast writes, or {@code null} for "[player] casts [spell]", naming the
     *                          library, exile, the battlefield or outside the game when it was cast from there
     * @param exiledFrom        its exile entry as it left exile, naming the permanent and copy effect it was exiled
     *                          with, or {@code null} for the one the cast recorded as it began, if any
     * @param beholdRevealedCard the hand card the cast chose to reveal for the spell's explicit "costs {N} more unless
     *                          you reveal a [subtype] card" cost, revealed now, or {@code null} when it chose none
     */
    public record BecomesCast(UUID casterId, Card card, StackEntry entry, Zone castZone, boolean castModalBackFace,
                              GameLogEntry log, ExiledCardEntry exiledFrom, Card beholdRevealedCard) {

        /** {@code entry}, cast by its controller from {@code castZone}, becomes cast. */
        public static BecomesCast of(StackEntry entry, Zone castZone) {
            return new BecomesCast(entry.getControllerId(), entry.getCard(), entry, castZone, false, null, null, null);
        }

        /** This cast, writing {@code castLog} instead of the default log line. */
        public BecomesCast logged(GameLogEntry castLog) {
            return new BecomesCast(casterId, card, entry, castZone, castModalBackFace, castLog, exiledFrom,
                    beholdRevealedCard);
        }

        /** This cast, of a card that left exile as {@code exiledEntry}. */
        public BecomesCast exiledFrom(ExiledCardEntry exiledEntry) {
            return new BecomesCast(casterId, card, entry, castZone, castModalBackFace, log, exiledEntry,
                    beholdRevealedCard);
        }
    }

    /** {@code entry}, cast by its controller from {@code castZone} and just put on the stack, becomes cast. */
    public void becomesCast(GameData gameData, StackEntry entry, Zone castZone) {
        becomesCast(gameData, BecomesCast.of(entry, castZone));
    }

    /**
     * CR 601.2i: the spell just put on the stack becomes cast: what it is cast as is recorded, spell cast and
     * becomes-the-target abilities trigger, and the triggers its costs and its mana abilities held go on the stack
     * above it.
     */
    public void becomesCast(GameData gameData, BecomesCast cast) {
        UUID playerId = cast.casterId();
        Card card = cast.card();
        StackEntry castEntry = cast.entry();
        Zone castZone = cast.castZone() != null ? cast.castZone() : Zone.HAND;
        Card castCharacteristics = castCharacteristics(castEntry, card, cast.castModalBackFace());

        // An offer from among several cards this cast took ends its round, before anything else is asked: the
        // round's other offers are withdrawn (Shell of the Last Kappa's "cast a spell from among them").
        if (castEntry != null && !castEntry.isCopy()) {
            CastOfferRounds.cast(gameData, castEntry.getPhysicalCard() != null
                    ? castEntry.getPhysicalCard().getId() : card.getId());
        }
        if (castEntry != null) {
            castEntry.getGrantedKeywordsWhileOnStack()
                    .addAll(gameData.getSpellCastSplicedKeywords(card.getId()));
        }
        gameData.clearSpellCastSplicedKeywords(card.getId());

        if (castEntry != null && castEntry.wasKicked()) {
            for (CardEffect staticEffect : card.getStaticEffects()) {
                if (staticEffect instanceof GrantKeywordsToKickedSpellEffect marker) {
                    castEntry.getGrantedKeywordsWhileOnStack().addAll(marker.keywords());
                }
            }
        }
        if (castEntry != null && gameQueryService.hasArtifactManaSplitSecond(gameData, playerId, card.getId())) {
            castEntry.setArtifactManaSplitSecond(true);
        }
        if (castEntry != null && gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card,
                Keyword.SPLIT_SECOND, castEntry.getSourceZone() != null ? castEntry.getSourceZone() : castZone)) {
            castEntry.getGrantedKeywordsWhileOnStack().add(Keyword.SPLIT_SECOND);
        }

        UUID commanderId = gameData.pendingCommandCasts.remove(card.getId());
        if (commanderId == null && playerId.equals(gameData.commandCastPlayerId)) {
            commanderId = gameData.commandCastCardId;
        }
        if (commanderId == null && castZone == Zone.COMMAND) {
            commanderId = card.getId();
        }
        boolean commandCast = commanderId != null;
        if (commandCast) {
            if (castEntry != null) castEntry.setSourceZone(Zone.COMMAND);
            castZone = Zone.COMMAND;
            gameData.commanderTaxByCardId.merge(commanderId, 2, Integer::sum);
        }
        if (castEntry != null) {
            stampCastDuringMainPhase(gameData, castEntry, playerId);
        } else {
            stampLatestCastDuringMainPhase(gameData, playerId, card);
        }
        recordSpellCastPreservingEntryCounters(gameData, playerId, castCharacteristics);
        gameData.priorityPassedBy.clear();
        if (castEntry != null && gameData.wordOfCommandCardId != null
                && gameData.wordOfCommandCardId.equals(card.getId())) {
            gameData.wordOfCommandCastingCard = false;
            gameData.wordOfCommandAwaitingCardResolution = true;
            // Word of Command finishes resolving once the card is cast, which ends the control; the
            // controller regains it while the cast spell itself resolves (StackResolutionService).
            if (gameData.wordOfCommandControllerPlayerId != null && gameData.wordOfCommandControlledPlayerId != null) {
                gameData.endPlayerControl(gameData.wordOfCommandControllerPlayerId,
                        gameData.wordOfCommandControlledPlayerId);
            }
        }

        String playerName = gameData.playerIdToName.get(playerId);
        revealForRevealOrPayCosts(gameData, playerId, playerName, card, castCharacteristics,
                cast.beholdRevealedCard());

        gameLogService.append(gameData, cast.log() != null ? cast.log() : GameLog.builder()
                .text(playerName + " casts ")
                .card(castCharacteristics)
                .text(switch (castZone) {
                    case LIBRARY -> " from the top of their library.";
                    case EXILE -> " from exile.";
                    case BATTLEFIELD -> " from the battlefield.";
                    case OUTSIDE_GAME -> " from outside the game.";
                    default -> ".";
                })
                .build());

        log.info("Game {} - {} casts {} from {}", gameData.id, playerName, castCharacteristics.getName(), castZone);

        if (castEntry != null) {
            castEntry.setManaSpentToCast(gameData.getSpellCastManaSpent(card.getId()));
            castEntry.setColorsSpentToCast(gameData.getSpellCastColorsSpent(card.getId()));
            castEntry.setManaSpentOnCast(gameData.manaSpentOnCast(card.getId()));
            castEntry.setControlledMountAsCast(controlsCreatureOfSubtype(gameData, playerId, CardSubtype.MOUNT));
            castEntry.setControlledDragonAsCast(controlsCreatureOfSubtype(gameData, playerId, CardSubtype.DRAGON));
            castEntry.setControlledModifiedCreatureAsCast(controlsModifiedCreature(gameData, playerId));
            castEntry.setControlledFaerieAsCast(controlsCreatureOfSubtype(gameData, playerId, CardSubtype.FAERIE));
        }
        boolean castFaceDown = castEntry != null && castEntry.isCastFaceDown();
        if (commandCast) {
            spellEvents.cast(gameData, castCharacteristics, playerId, Zone.COMMAND, null, castFaceDown);
        } else {
            ExiledCardEntry recordedExile = gameData.castFromExileEntries.remove(
                    castEntry != null && castEntry.getPhysicalCard() != null
                            ? castEntry.getPhysicalCard().getId() : card.getId());
            spellEvents.cast(gameData, castCharacteristics, playerId, castZone,
                    cast.exiledFrom() != null ? cast.exiledFrom() : recordedExile,
                    castFaceDown);
        }
        if (castEntry != null) {
            targetTriggers.checkCastSpellTargetTriggers(gameData, castEntry);
        } else {
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData);
        }
        gameData.putSpellCastCostTriggersOnStack();
        // CR 603.3: Flush triggers deferred from mana abilities activated to pay for this spell.
        // They go on top of the spell (and spell-cast triggers) so they resolve first.
        // A held one chooses its target as it goes there (CR 603.3d), when the caster's route next passes priority.
        if (!gameData.pendingManaAbilityTriggers.isEmpty()) {
            List<StackEntry> deferred = List.copyOf(gameData.pendingManaAbilityTriggers);
            gameData.pendingManaAbilityTriggers.clear();
            gameData.putManaAbilityTriggersOnStack(deferred);
        }
    }

    /**
     * The characteristics the spell was cast with: a face-down spell's are those of a nameless 2/2 creature (CR 708.4);
     * a spell cast as a card's Adventure, Omen, disturb, transformed or modal back face has that face's. A modal
     * double-faced instant or sorcery cast as its back face is copied from that face (CR 707.2), so its entry keeps it.
     */
    private static Card castCharacteristics(StackEntry castEntry, Card card, boolean castModalBackFace) {
        if (castEntry == null) {
            return card;
        }
        if (castEntry.isCastFaceDown()) {
            Card faceDown = new Card();
            faceDown.setName("");
            faceDown.setType(CardType.CREATURE);
            faceDown.setPower(2);
            faceDown.setToughness(2);
            Card characteristics = card.createRuntimeCopyWithFace(faceDown);
            // The printing would name the card wherever these characteristics are shown (CR 708.5).
            characteristics.setSetCode(null);
            characteristics.setCollectorNumber(null);
            characteristics.freeze();
            return characteristics;
        }
        if (card.getBackFaceCard() != null
                && (castEntry.isCastWithAdventure() || castEntry.isCastWithOmen()
                || castEntry.isCastWithDisturb() || castEntry.isCastTransformed() || castModalBackFace)) {
            Card characteristics = card.createRuntimeCopyWithFace(card.getBackFaceCard());
            characteristics.freeze();
            if (castModalBackFace && (castEntry.getEntryType() == StackEntryType.INSTANT_SPELL
                    || castEntry.getEntryType() == StackEntryType.SORCERY_SPELL)) {
                castEntry.setCastCard(characteristics);
            }
            return characteristics;
        }
        return castEntry.getCard();
    }

    /**
     * Logs and reveals the card each "costs {N} more unless you reveal a [subtype] card" cost of the spell revealed: the
     * card chosen for it ({@code chosenRevealed}), else the first matching card in its caster's hand.
     */
    private void revealForRevealOrPayCosts(GameData gameData, UUID playerId, String playerName, Card card,
                                           Card castCharacteristics, Card chosenRevealed) {
        for (CardEffect staticEffect : castCharacteristics.getStaticEffects()) {
            CardEffect unwrappedStatic = staticEffect instanceof ConditionalEffect conditional
                    && conditionEvaluationService.isMet(gameData, conditional.condition(),
                    ConditionContext.forCasting(playerId))
                    ? conditional.wrapped() : staticEffect;
            if (unwrappedStatic instanceof IncreaseOwnCastCostUnlessRevealSubtypeEffect revealCost) {
                Card revealed = revealCost.explicitSelection()
                        ? chosenRevealed
                        : gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                        .filter(candidate -> !candidate.getId().equals(card.getId()))
                        .filter(candidate -> gameQueryService.cardHasSubtype(
                                candidate, revealCost.subtype(), gameData, playerId))
                        .findFirst().orElse(null);
                if (revealed != null) {
                    gameLogService.append(gameData, GameLog.builder()
                            .text(playerName + " reveals ")
                            .card(revealed)
                            .text(" from their hand to cast ")
                            .card(castCharacteristics)
                            .text(".").build());
                    cardRevealService.revealToAllPlayers(gameData, playerId,
                            GameEventFact.RevealZone.HAND, List.of(revealed));
                }
            }
        }
    }

    /**
     * Keeps this cast's payment and permission grants when recording the cast consumes other entry grants. A stale
     * grant of an earlier cast was already dropped as this cast started ({@link GameData#clearSpellEntryGrants}).
     */
    private static void recordSpellCastPreservingEntryCounters(GameData gameData, UUID playerId, Card card) {
        Integer entryCounters = gameData.spellAdditionalEnterCounters.remove(card.getId());
        gameData.recordSpellCast(playerId, card);
        if (entryCounters != null) {
            gameData.spellAdditionalEnterCounters.merge(card.getId(), entryCounters, Integer::sum);
        }
    }

    private static void stampCastDuringMainPhase(GameData gameData, StackEntry entry, UUID playerId) {
        entry.setCastDuringMainPhase(playerId.equals(gameData.activePlayerId)
                && (gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN));
    }

    private static void stampLatestCastDuringMainPhase(GameData gameData, UUID playerId, Card card) {
        for (int i = gameData.stack.size() - 1; i >= 0; i--) {
            StackEntry entry = gameData.stack.get(i);
            if (entry.getCard() != null && entry.getCard().getId().equals(card.getId())) {
                stampCastDuringMainPhase(gameData, entry, playerId);
                return;
            }
        }
    }

    private boolean controlsCreatureOfSubtype(GameData gameData, UUID playerId, CardSubtype subtype) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .anyMatch(permanent -> gameQueryService.effectiveCreatureSubtypes(gameData, permanent)
                        .contains(subtype));
    }

    private boolean controlsModifiedCreature(GameData gameData, UUID playerId) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent)
                        && predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentIsModifiedPredicate()));
    }
}
