package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Who pays a cost and for what: the payer, the card whose spell or ability has the cost, its permanent when the cost
 * is an activated ability's, and the {@link CostPurpose}.
 *
 * @param gameData          the game
 * @param payer             the player paying the cost
 * @param source            the spell being cast, or the card of the ability's source; for a spell cast it is never one
 *                          of the objects that pays its own cost (a spell leaves its zone before costs are paid,
 *                          CR 601.2a), so a hand-card cost offers the other cards of the hand
 * @param sourcePermanentId the permanent whose ability has the cost, or {@code null}
 * @param purpose           what the cost is paid for
 * @param causeControllerId the controller of the spell or ability asking for the cost: a payer other than this player
 *                          pays a cost an opponent's effect asks for (a discard it causes is caused by an opponent,
 *                          CR 701.9); the payer itself for a cast or an activation
 * @param entry             the resolving entry that asks for a resolution cost, whose source and target the cost's
 *                          filter is judged from ("another creature", "an Aura attached to it"), or {@code null}
 * @param sourceTapsToo     whether the activated ability also has {T} in its cost, so its source becomes tapped as
 *                          part of the same payment (an untap cost may then untap it, CR 601.2h)
 * @param ability           the activated ability whose cost it is, for a cost that reads what the ability's linked
 *                          abilities chose (CR 607.2d), or {@code null}
 * @param taken             the permanents the other costs of the same payment take from the battlefield, which a cost
 *                          that takes permanents can't be paid with (CR 118.3)
 */
public record CostContext(GameData gameData, Player payer, Card source, UUID sourcePermanentId,
                          CostPurpose purpose, UUID causeControllerId, StackEntry entry, boolean sourceTapsToo,
                          ActivatedAbility ability, Set<UUID> taken) {

    /** A context whose source is not tapped by the same payment. */
    public CostContext(GameData gameData, Player payer, Card source, UUID sourcePermanentId, CostPurpose purpose,
                       UUID causeControllerId, StackEntry entry) {
        this(gameData, payer, source, sourcePermanentId, purpose, causeControllerId, entry, false);
    }

    /** A context naming no activated ability. */
    public CostContext(GameData gameData, Player payer, Card source, UUID sourcePermanentId, CostPurpose purpose,
                       UUID causeControllerId, StackEntry entry, boolean sourceTapsToo) {
        this(gameData, payer, source, sourcePermanentId, purpose, causeControllerId, entry, sourceTapsToo, null,
                Set.of());
    }

    public CostContext {
        Objects.requireNonNull(gameData, "gameData");
        Objects.requireNonNull(payer, "payer");
        Objects.requireNonNull(purpose, "purpose");
        if (causeControllerId == null) {
            causeControllerId = payer.getId();
        }
        taken = Set.copyOf(taken);
    }

    /** The cost of casting {@code spell}, paid by its caster. */
    public static CostContext spellCast(GameData gameData, Player caster, Card spell) {
        return new CostContext(gameData, caster, spell, null, CostPurpose.SPELL_CAST, caster.getId(), null);
    }

    /** The cost of activating an ability of {@code source} (on {@code sourcePermanentId}, or from a zone: null). */
    public static CostContext activation(GameData gameData, Player activator, Card source, UUID sourcePermanentId) {
        return new CostContext(gameData, activator, source, sourcePermanentId, CostPurpose.ACTIVATION,
                activator.getId(), null);
    }

    /** What {@code payer} pays beside mana to turn their face-down {@code permanent} face up (CR 702.37e). */
    public static CostContext turningFaceUp(GameData gameData, Player payer, Permanent permanent) {
        return new CostContext(gameData, payer, permanent.getCard(), permanent.getId(), CostPurpose.SPECIAL_ACTION,
                payer.getId(), null);
    }

    /** A cost {@code payer} pays as an effect of {@code source}, controlled by {@code causeControllerId}, resolves. */
    public static CostContext resolution(GameData gameData, Player payer, Card source, UUID causeControllerId) {
        return new CostContext(gameData, payer, source, null, CostPurpose.RESOLUTION, causeControllerId, null);
    }

    /**
     * A cost {@code payer} pays as {@code entry} resolves: its source and controller ask for it, and its filter is
     * judged from it.
     */
    public static CostContext resolutionOf(GameData gameData, Player payer, Card source, StackEntry entry) {
        return new CostContext(gameData, payer, source, entry == null ? null : entry.getSourcePermanentId(),
                CostPurpose.RESOLUTION, entry == null ? null : entry.getControllerId(), entry);
    }

    /** This context, for an activated ability that also has {T} in its cost when {@code sourceTapsToo}. */
    public CostContext withSourceTapsToo(boolean sourceTapsToo) {
        return new CostContext(gameData, payer, source, sourcePermanentId, purpose, causeControllerId, entry,
                sourceTapsToo, ability, taken);
    }

    /** This context, for a cost of {@code ability}, which may have {T} in its cost too. */
    public CostContext withAbility(ActivatedAbility ability) {
        return new CostContext(gameData, payer, source, sourcePermanentId, purpose, causeControllerId, entry,
                ability.isRequiresTap(), ability, taken);
    }

    /** This context, for a payment whose other costs take the permanents {@code taken}. */
    public CostContext withTaken(Set<UUID> taken) {
        return new CostContext(gameData, payer, source, sourcePermanentId, purpose, causeControllerId, entry,
                sourceTapsToo, ability, taken);
    }

    /** The paying player's id. */
    public UUID payerId() {
        return payer.getId();
    }

    /** The permanent that granted {@link #ability}, none when it is its source's own. */
    public CostObjects granter() {
        UUID granterId = ability == null ? null : ability.getGrantSourcePermanentId();
        return granterId == null ? CostObjects.NONE : CostObjects.permanents(List.of(granterId));
    }

    /** Whether the cost's filter is read from {@link #sourcePermanentId}: an ability's or a face-down permanent's own cost. */
    public boolean judgedFromSourcePermanent() {
        return sourcePermanentId != null
                && (purpose == CostPurpose.ACTIVATION || purpose == CostPurpose.SPECIAL_ACTION);
    }

    /** Whether a player other than the payer's own effect asks for the cost (a discard caused by an opponent). */
    public boolean causedByOpponent() {
        return !payer.getId().equals(causeControllerId);
    }

    /**
     * Ends a payment's log line with what the cost is paid for: "to cast [spell].", "as an activation cost.",
     * "to turn [permanent] face up." or "for [source]." (a resolution cost), and builds it.
     */
    public GameLog.Builder endLogLine(GameLog.Builder line) {
        return switch (purpose) {
            case SPELL_CAST -> line.text(" to cast ").card(source).text(".");
            case ACTIVATION -> line.text(" as an activation cost.");
            case SPECIAL_ACTION -> line.text(" to turn ").card(source).text(" face up.");
            case RESOLUTION -> source != null ? line.text(" for ").card(source).text(".") : line.text(".");
        };
    }
}
