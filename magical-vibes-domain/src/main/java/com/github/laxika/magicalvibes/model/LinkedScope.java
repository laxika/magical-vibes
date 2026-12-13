package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * Which of a permanent's abilities a linked choice belongs to ({@link Permanent#getLinkedChoice(LinkedChoice, String)}):
 * the copy effect supplying them (CR 707.7) and, for abilities the permanent gained from another object, the gain they
 * came through (CR 607.5). Abilities of different scopes are never linked to each other, so a gained ability whose
 * linked ability wasn't gained with it reads no choice (CR 607.5a).
 *
 * @param copyScopeId the copy effect supplying the abilities ({@link Card#getCopyScopeId()}); {@code null} for the
 *                    abilities the permanent has as no copy
 * @param gainLink    the gain the abilities came through ({@code ActivatedAbility.getGainLink()},
 *                    {@code TriggeredAbility.gainLink()}); {@code null} for the permanent's own abilities
 */
public record LinkedScope(UUID copyScopeId, String gainLink) {

    /**
     * The gain link of the abilities one gain gave an object: {@code gainId} names the gain, the lending object for a
     * continuous "has all activated abilities of" (its abilities are gained together, by that effect, CR 607.5) or a
     * fresh id for each resolution of a one-shot "gains the activated abilities of" (each resolution is its own effect).
     */
    public static String gainLink(UUID gainId) {
        return "gained:" + gainId;
    }
}
