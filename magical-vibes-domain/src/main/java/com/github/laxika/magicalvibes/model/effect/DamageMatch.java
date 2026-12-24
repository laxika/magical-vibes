package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Which damage an ability is about: what it would be dealt to, what deals it, and whether it is combat damage. Pure
 * data that says nothing about what happens to the damage; {@code DamageMatcher} judges one source's damage to one
 * recipient against it as the damage would be dealt.
 *
 * @param permanents        the permanents it covers as recipients, or {@code null} for none
 * @param players           the players it covers as recipients, or {@code null} for none
 * @param sources           the sources whose damage it covers, judged on the source as it is, else as it last existed,
 *                          else (a spell, or a card an ability names as the source, such as an Equipment granting it)
 *                          on its card, with the ability's permanent as the filter's source; or {@code null} for any
 * @param sourceControllers whose sources ("sources you control"), or {@code null} for anyone's
 * @param damage            all damage, only combat damage or only noncombat damage
 * @param sourceKind        whether only damage a spell deals ("if a spell would deal damage") is covered
 * @param sourceOfChosenColor only damage from sources of the color the ability's permanent chose last, judged on the
 *                          source's colors as a source of damage
 * @param relation          how the source and the recipient must relate
 */
public record DamageMatch(PermanentSubject permanents, PlayerSubject players, PermanentPredicate sources,
                          PlayerSubject sourceControllers, DamageKind damage, SourceKind sourceKind,
                          boolean sourceOfChosenColor, Relation relation) {

    /** Combat damage, noncombat damage or both. */
    public enum DamageKind {
        ALL,
        COMBAT,
        NONCOMBAT;

        /** Whether damage that is or isn't combat damage is this kind. */
        public boolean covers(boolean combat) {
            return this == ALL || (this == COMBAT) == combat;
        }
    }

    /** Which objects deal the damage. */
    public enum SourceKind {
        /** Any source. */
        ANY,
        /** Only a spell itself; not a permanent a spell makes fight or deal damage. */
        SPELL,
        /** Only an instant or sorcery spell itself. */
        INSTANT_OR_SORCERY_SPELL
    }

    /** How the source of the damage relates to what it would be dealt to. */
    public enum Relation {
        /** Not at all. */
        ANY,
        /** The spell or ability that deals the damage targets the recipient. */
        TARGETS_RECIPIENT,
        /** The source is another object that shares a color with the recipient, as a source of damage. */
        SHARES_A_COLOR_WITH_RECIPIENT
    }

    public DamageMatch {
        if (permanents == null && players == null) {
            throw new IllegalArgumentException("Damage is dealt to at least one permanent or player");
        }
        if (damage == null) {
            damage = DamageKind.ALL;
        }
        if (sourceKind == null) {
            sourceKind = SourceKind.ANY;
        }
        if (relation == null) {
            relation = Relation.ANY;
        }
    }

    /** All damage that would be dealt to {@code permanents} and {@code players}; either may be {@code null}. */
    public static DamageMatch to(PermanentSubject permanents, PlayerSubject players) {
        return new DamageMatch(permanents, players, null, null, DamageKind.ALL, SourceKind.ANY, false, Relation.ANY);
    }

    /** Whether resolving any of the subjects reads a stack entry, so a static ability can't use this. */
    public boolean needsStackEntry() {
        return permanents != null && permanents.needsStackEntry()
                || players != null && players.needsStackEntry()
                || sourceControllers != null && sourceControllers.needsStackEntry();
    }

    /** Only damage from sources matching {@code filter}. */
    public DamageMatch from(PermanentPredicate filter) {
        return new DamageMatch(permanents, players, filter, sourceControllers, damage, sourceKind, sourceOfChosenColor,
                relation);
    }

    /** Only damage from sources {@code controllers} control. */
    public DamageMatch fromSourcesControlledBy(PlayerSubject controllers) {
        return new DamageMatch(permanents, players, sources, controllers, damage, sourceKind, sourceOfChosenColor,
                relation);
    }

    /** Only damage {@code kind} of object deals. */
    public DamageMatch fromKind(SourceKind kind) {
        return new DamageMatch(permanents, players, sources, sourceControllers, damage, kind, sourceOfChosenColor,
                relation);
    }

    /** Only damage from sources of the color the ability's permanent chose. */
    public DamageMatch fromSourcesOfChosenColor() {
        return new DamageMatch(permanents, players, sources, sourceControllers, damage, sourceKind, true, relation);
    }

    /** Only {@code kind} damage. */
    public DamageMatch only(DamageKind kind) {
        return new DamageMatch(permanents, players, sources, sourceControllers, kind, sourceKind, sourceOfChosenColor,
                relation);
    }

    /** Only damage whose source and recipient relate as {@code required}. */
    public DamageMatch where(Relation required) {
        return new DamageMatch(permanents, players, sources, sourceControllers, damage, sourceKind, sourceOfChosenColor,
                required);
    }
}
