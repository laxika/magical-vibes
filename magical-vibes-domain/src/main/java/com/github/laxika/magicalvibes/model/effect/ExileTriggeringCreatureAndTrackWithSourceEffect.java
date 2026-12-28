package com.github.laxika.magicalvibes.model.effect;

/**
 * Death-trigger effect for Colfenor's Urn: exile the dying creature card from the
 * graveyard it went to and track it as "exiled with" the source (via
 * {@code GameData.exiledCards} by source ID), so the source can later
 * count and return those cards. The card that died is the stack entry's triggering card.
 *
 * @param abilityLink the link recorded on the exiled card when the ability was gained, so only the abilities gained with
 *                    it read it (CR 607.5); {@code null} for the source's own ability
 */
public record ExileTriggeringCreatureAndTrackWithSourceEffect(String abilityLink) implements CardEffect {

    public ExileTriggeringCreatureAndTrackWithSourceEffect() {
        this(null);
    }
}
