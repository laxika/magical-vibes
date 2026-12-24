package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.rules.DepartedAttachments;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * What one departing permanent looked like immediately before its {@link DepartureBatch} was performed,
 * so leaves-the-battlefield abilities of every object in the same event look back in time (CR 603.10a).
 *
 * @param permanent                   last-known copy, with its effective card and last-known power and toughness
 * @param controllerId                its controller immediately before it left
 * @param ownerId                     who controls it when no control effect applies, whose zone it goes to
 * @param creature                    whether it was a creature immediately before it left
 * @param triggerKeywordInstances     its persist and undying instance counts, creature or not (CR 702.79a, 702.93a)
 * @param grantedZoneChangeAbilities  continuously granted abilities that trigger on a zone change, its own ("when
 *                                    this dies") or another object's ("whenever a creature dies")
 * @param attachments                 the Auras and Equipment attached to it immediately before it left (CR 608.2h)
 */
public record DepartureSnapshot(Permanent permanent, UUID controllerId, UUID ownerId, boolean creature,
                                Map<Keyword, Integer> triggerKeywordInstances,
                                List<TriggeredAbility> grantedZoneChangeAbilities,
                                DepartedAttachments attachments) {

    public DepartureSnapshot {
        Objects.requireNonNull(permanent, "permanent");
        triggerKeywordInstances = Map.copyOf(triggerKeywordInstances);
        grantedZoneChangeAbilities = List.copyOf(grantedZoneChangeAbilities);
        attachments = attachments == null ? DepartedAttachments.NONE : attachments;
    }

    /** A snapshot of a permanent its owner controlled, with nothing attached. */
    public DepartureSnapshot(Permanent permanent, UUID controllerId, boolean creature,
                             Map<Keyword, Integer> triggerKeywordInstances,
                             List<TriggeredAbility> grantedZoneChangeAbilities) {
        this(permanent, controllerId, controllerId, creature, triggerKeywordInstances, grantedZoneChangeAbilities,
                DepartedAttachments.NONE);
    }

    /** Its power immediately before it left (CR 608.2h). */
    public int power() {
        return permanent.getLastKnownPower();
    }

    public UUID permanentId() {
        return permanent.getId();
    }

    /** Copies the mutable last-known permanent; everything else is immutable. */
    public DepartureSnapshot deepCopy() {
        return new DepartureSnapshot(new Permanent(permanent), controllerId, ownerId, creature, triggerKeywordInstances,
                grantedZoneChangeAbilities, attachments);
    }
}
