package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.List;
import java.util.UUID;

/**
 * A "you may" question waiting to be asked, and what an accepted answer resolves.
 *
 * <p>{@code description} is the question as {@link GameText}: an object it names is a reference made as the question
 * is built, so the prompt names a face-down permanent or spell only to a player who may look at it (CR 708.5, 708.6)
 * and is rendered for the player it is sent to. Text every player reads, such as an exception message, uses its
 * {@link GameText#renderPublic()}.
 */
public record PendingMayAbility(
        Card sourceCard,
        UUID controllerId,
        List<CardEffect> effects,
        GameText description,
        UUID targetCardId,
        String manaCost,
        UUID sourcePermanentId,
        int lifeCost,
        int additionalLifeCost,
        UUID attackedTargetId,
        UUID activePlayerId,
        UUID choicePlayerId,
        Permanent sourcePermanentSnapshot,
        UUID sourceControllerId,
        UUID triggeringCardId,
        int eventValue,
        UUID triggeringPermanentId,
        Integer sourcePowerAtTrigger,
        Integer xValue,
        Integer triggeringPermanentToughnessAtTrigger,
        long triggeringCardGraveyardEntryVersion,
        Card heldCard,
        UUID grantingPermanentId,
        StackEntry triggeringSpellSnapshot,
        long sourceGraveyardEntryVersion,
        String gainLink
) {

    /**
     * Constructor for a question no gained ability asked ({@link #gainLink}: the gain through which the asking ability's
     * source gained it from another object, which the stack entry the accepted ability resolves as keeps,
     * {@code StackEntry.setGainLink}).
     */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue, UUID triggeringPermanentId, Integer sourcePowerAtTrigger,
                             Integer xValue, Integer triggeringPermanentToughnessAtTrigger,
                             long triggeringCardGraveyardEntryVersion, Card heldCard, UUID grantingPermanentId,
                             StackEntry triggeringSpellSnapshot, long sourceGraveyardEntryVersion) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId, lifeCost,
                additionalLifeCost, attackedTargetId, activePlayerId, choicePlayerId, sourcePermanentSnapshot,
                sourceControllerId, triggeringCardId, eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion, heldCard,
                grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, null);
    }

    /**
     * Constructor recording no graveyard stay of the source card ({@code -1}). {@code sourceGraveyardEntryVersion} is
     * the graveyard incarnation the asking ability's source card had as the ability triggered ("this card" of an
     * ability that triggered from a graveyard), which the stack entry the accepted ability resolves as keeps
     * ({@code StackEntry.setSourceGraveyardEntryVersion}); {@link #triggeringCardGraveyardEntryVersion} is the triggering
     * card's own (CR 400.7).
     */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue, UUID triggeringPermanentId, Integer sourcePowerAtTrigger,
                             Integer xValue, Integer triggeringPermanentToughnessAtTrigger,
                             long triggeringCardGraveyardEntryVersion, Card heldCard, UUID grantingPermanentId,
                             StackEntry triggeringSpellSnapshot) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue,
                triggeringPermanentId, sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger,
                triggeringCardGraveyardEntryVersion, heldCard, grantingPermanentId, triggeringSpellSnapshot, -1L);
    }

    /**
     * Constructor for a question asked by an ability whose trigger event was about no spell. {@code
     * triggeringSpellSnapshot} is the triggering spell of the stack entry that asked it ("copy that spell"), which the
     * entry the accepted ability resolves as carries ({@code StackEntry.getTriggeringSpellSnapshot()}).
     */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue, UUID triggeringPermanentId, Integer sourcePowerAtTrigger,
                             Integer xValue, Integer triggeringPermanentToughnessAtTrigger,
                             long triggeringCardGraveyardEntryVersion, Card heldCard, UUID grantingPermanentId) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue,
                triggeringPermanentId, sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger,
                triggeringCardGraveyardEntryVersion, heldCard, grantingPermanentId, null);
    }

    /**
     * Constructor for a question no granted triggered ability asked. {@code grantingPermanentId} is the permanent that
     * granted the triggered ability that asked it (the Equipment of "you may sacrifice this Equipment"), which the
     * stack entry the accepted ability resolves as carries ({@code StackEntry.getGrantingPermanentId()}).
     */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue, UUID triggeringPermanentId, Integer sourcePowerAtTrigger,
                             Integer xValue, Integer triggeringPermanentToughnessAtTrigger,
                             long triggeringCardGraveyardEntryVersion, Card heldCard) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue,
                triggeringPermanentId, sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger,
                triggeringCardGraveyardEntryVersion, heldCard, null);
    }

    /**
     * Constructor without a held card: the card, in no zone, that a resolving ability held out of its destination
     * until this question is answered ("you may put it onto the battlefield; otherwise put it into your hand").
     */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue, UUID triggeringPermanentId, Integer sourcePowerAtTrigger,
                             Integer xValue, Integer triggeringPermanentToughnessAtTrigger,
                             long triggeringCardGraveyardEntryVersion) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue,
                triggeringPermanentId, sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger,
                triggeringCardGraveyardEntryVersion, null);
    }

    /** Backward-compatible constructor without a triggering card graveyard entry version ({@code -1}: none). */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue, UUID triggeringPermanentId, Integer sourcePowerAtTrigger,
                             Integer xValue, Integer triggeringPermanentToughnessAtTrigger) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue,
                triggeringPermanentId, sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger, -1L);
    }

    /** Backward-compatible constructor without a triggering permanent toughness snapshot. */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue, UUID triggeringPermanentId, Integer sourcePowerAtTrigger,
                             Integer xValue) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue,
                triggeringPermanentId, sourcePowerAtTrigger, xValue, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId,
                             int eventValue) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue,
                null, null, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, UUID triggeringCardId) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId, 0);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId, int eventValue) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, null, eventValue, null, null, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot, UUID sourceControllerId) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, sourceControllerId, null, 0);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId, UUID choicePlayerId,
                             Permanent sourcePermanentSnapshot) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId,
                choicePlayerId, sourcePermanentSnapshot, null, null, 0);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, UUID sourceControllerId) {
        this(sourceCard, controllerId, effects, description, targetCardId, null, null,
                0, 0, null, null, null, null, sourceControllerId, null, 0);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId, UUID activePlayerId) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, activePlayerId, null, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost,
                             UUID attackedTargetId) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, attackedTargetId, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description) {
        this(sourceCard, controllerId, effects, description, null, null, null, 0, 0, null, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description, UUID targetCardId) {
        this(sourceCard, controllerId, effects, description, targetCardId, null, null, 0, 0, null, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description, UUID targetCardId, String manaCost) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, null, 0, 0, null, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description, UUID targetCardId, String manaCost, UUID sourcePermanentId) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                0, 0, null, null);
    }

    /** Creates a may ability that retains a source power captured when its trigger was created. */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID sourcePermanentId, Integer sourcePowerAtTrigger) {
        this(sourceCard, controllerId, effects, description, null, null, sourcePermanentId,
                0, 0, null, null, null, null, null, null, 0, null, sourcePowerAtTrigger, null);
    }

    /** Creates a may ability that retains the X announced by its source spell. */
    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID sourcePermanentId, Integer sourcePowerAtTrigger, Integer xValue) {
        this(sourceCard, controllerId, effects, description, null, null, sourcePermanentId,
                0, 0, null, null, null, null, null, null, 0, null, sourcePowerAtTrigger, xValue);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description, UUID targetCardId, String manaCost, UUID sourcePermanentId, int additionalLifeCost) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                0, additionalLifeCost, null, null);
    }

    public PendingMayAbility(Card sourceCard, UUID controllerId, List<CardEffect> effects, GameText description,
                             UUID targetCardId, String manaCost, UUID sourcePermanentId,
                             int lifeCost, int additionalLifeCost) {
        this(sourceCard, controllerId, effects, description, targetCardId, manaCost, sourcePermanentId,
                lifeCost, additionalLifeCost, null, null);
    }

    /** Retains the triggering context when a cast choice delegates to another existing effect. */
    public PendingMayAbility withEffects(List<CardEffect> updatedEffects) {
        return new PendingMayAbility(sourceCard, controllerId, List.copyOf(updatedEffects), description,
                targetCardId, manaCost, sourcePermanentId, lifeCost, additionalLifeCost,
                attackedTargetId, activePlayerId, choicePlayerId, sourcePermanentSnapshot,
                sourceControllerId, triggeringCardId, eventValue, triggeringPermanentId,
                sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion,
                heldCard, grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, gainLink);
    }

    public PendingMayAbility withSourceControllerId(UUID updatedSourceControllerId) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, updatedSourceControllerId, triggeringCardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion,
                heldCard, grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, gainLink);
    }

    /**
     * This ability with {@code cardId} as the card the trigger event was about ("that card") and the graveyard
     * incarnation it had ({@code -1}: none), carried from the stack entry that asked the question.
     */
    public PendingMayAbility withTriggeringCard(UUID cardId, long graveyardEntryVersion) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, cardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, graveyardEntryVersion,
                heldCard, grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, gainLink);
    }

    /**
     * This ability with {@code version} as the graveyard incarnation its source card had as the asking ability
     * triggered ({@code -1}: none), carried from the stack entry that asked the question.
     */
    public PendingMayAbility withSourceGraveyardEntryVersion(long version) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion, heldCard,
                grantingPermanentId, triggeringSpellSnapshot, version, gainLink);
    }

    /** This ability holding {@code card}, which the resolving ability held out of its destination. */
    public PendingMayAbility withHeldCard(Card card) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion, card,
                grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, gainLink);
    }

    /** This ability as asked by an ability whose trigger event was about {@code spell}, which it keeps a copy of. */
    public PendingMayAbility withTriggeringSpell(StackEntry spell) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion, heldCard,
                grantingPermanentId, spell == null ? null : new StackEntry(spell), sourceGraveyardEntryVersion, gainLink);
    }

    /** This ability as asked by a triggered ability that {@code permanentId} granted. */
    public PendingMayAbility withGrantingPermanentId(UUID permanentId) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion, heldCard, permanentId,
                triggeringSpellSnapshot, sourceGraveyardEntryVersion, gainLink);
    }

    /** This ability as asked by an ability its source gained through {@code link} ({@link #gainLink}). */
    public PendingMayAbility withGainLink(String link) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion, heldCard,
                grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, link);
    }

    public PendingMayAbility withEventValue(int updatedEventValue) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId,
                updatedEventValue, triggeringPermanentId, sourcePowerAtTrigger, xValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion,
                heldCard, grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, gainLink);
    }

    public PendingMayAbility withXValue(Integer updatedXValue) {
        return new PendingMayAbility(sourceCard, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId,
                activePlayerId, choicePlayerId, sourcePermanentSnapshot, sourceControllerId, triggeringCardId,
                eventValue, triggeringPermanentId, sourcePowerAtTrigger, updatedXValue,
                triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion,
                heldCard, grantingPermanentId, triggeringSpellSnapshot, sourceGraveyardEntryVersion, gainLink);
    }

    /**
     * Whether this question offers a cast that belongs to the choice group {@code groupId}: a graveyard, exiled or hand
     * card's offer made with the others of one round of a "cast up to N spells" effect, of which accepting one
     * withdraws the rest.
     */
    public boolean offersCastInChoiceGroup(UUID groupId) {
        return groupId != null && effects.stream().anyMatch(effect -> switch (effect) {
            case CastCardEffect offer -> groupId.equals(offer.choiceGroupId());
            case MayPlayExiledCardWithoutPayingManaCostEffect offer -> groupId.equals(offer.choiceGroupId());
            case MayCastFromHandWithoutPayingManaCostEffect offer -> groupId.equals(offer.choiceGroupId());
            default -> false;
        });
    }

    /** Copies pending entry requests whose permanent has not entered the battlefield yet. */
    public PendingMayAbility deepCopyEntryRequests() {
        List<CardEffect> copiedEffects = effects.stream().map(effect ->
                effect instanceof com.github.laxika.magicalvibes.model.effect.UnleashEffect unleash
                        && unleash.entryRequest() != null
                        ? (CardEffect) new com.github.laxika.magicalvibes.model.effect.UnleashEffect(
                                unleash.entryRequest().deepCopy())
                        : effect instanceof com.github.laxika.magicalvibes.model.effect.RiotEffect riot
                        && riot.entryRequest() != null
                        ? new com.github.laxika.magicalvibes.model.effect.RiotEffect(riot.entryRequest().deepCopy(),
                                riot.remainingChoices(), riot.counterChoices(), riot.hasteChosen())
                        : effect instanceof com.github.laxika.magicalvibes.model.effect.TributeEffect tribute
                        && tribute.entryRequest() != null
                        ? tribute.forEntry(tribute.entryRequest().deepCopy())
                        : effect instanceof com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersWithCountersEffect reveal
                        && reveal.entryRequest() != null
                        ? reveal.forEntry(reveal.entryRequest().deepCopy())
                        : effect instanceof com.github.laxika.magicalvibes.model.effect.MayHaveItEnterTappedEffect tapped
                        && tapped.entryRequest() != null
                        ? tapped.forEntry(tapped.entryRequest().deepCopy()) : effect).toList();
        return new PendingMayAbility(sourceCard, controllerId, copiedEffects, description, targetCardId,
                manaCost, sourcePermanentId, lifeCost, additionalLifeCost,
                attackedTargetId, activePlayerId, choicePlayerId, sourcePermanentSnapshot,
                sourceControllerId, triggeringCardId, eventValue, triggeringPermanentId,
                sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger, triggeringCardGraveyardEntryVersion,
                heldCard, grantingPermanentId,
                triggeringSpellSnapshot == null ? null : new StackEntry(triggeringSpellSnapshot),
                sourceGraveyardEntryVersion, gainLink);
    }

    /** This question asked about {@code card} in place of its source card (a copy that changed to the face cast). */
    public PendingMayAbility withSourceCard(Card card) {
        return new PendingMayAbility(card, controllerId, effects, description, targetCardId, manaCost,
                sourcePermanentId, lifeCost, additionalLifeCost, attackedTargetId, activePlayerId, choicePlayerId,
                sourcePermanentSnapshot, sourceControllerId, triggeringCardId, eventValue, triggeringPermanentId,
                sourcePowerAtTrigger, xValue, triggeringPermanentToughnessAtTrigger,
                triggeringCardGraveyardEntryVersion, heldCard, grantingPermanentId, triggeringSpellSnapshot,
                sourceGraveyardEntryVersion, gainLink);
    }
}
