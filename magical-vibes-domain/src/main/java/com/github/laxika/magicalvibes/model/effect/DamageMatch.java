package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerIdPredicate;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Which damage an ability is about: what it would be dealt to, what deals it, and whether it is combat damage. Pure
 * data that says nothing about what happens to the damage; {@code DamageMatcher} judges one source's damage to one
 * recipient against it as the damage would be dealt.
 *
 * @param permanents        the permanents it covers as recipients, or {@code null} for none
 * @param players           the players it covers as recipients, or {@code null} for none
 * @param dealers           the objects whose damage it covers ("that target creature would deal", "a source of your
 *                          choice"), found once as the spell or ability with it resolves and named by {@code sourceId}
 *                          or {@code sources} from then on, so a static ability has none; or {@code null}
 * @param sources           the sources whose damage it covers, judged on the source as it is, else as it last existed,
 *                          else (a spell, or a card an ability names as the source, such as an Equipment granting it)
 *                          on its card, with the ability's permanent as the filter's source; or {@code null} for any
 * @param sourceId          the one permanent, spell or other object whose damage it covers, the permanent a spell became
 *                          included (CR 609.7a); or {@code null}
 * @param sourceStay        for a spell, which of its card's stays in a graveyard {@code sourceId} last knew of; or -1
 * @param sourceControllers whose sources ("sources you control"), or {@code null} for anyone's
 * @param damage            all damage, only combat damage or only noncombat damage
 * @param sourceKind        whether only damage a spell deals ("if a spell would deal damage") is covered
 * @param spell             what the card of the spell that deals the damage must be ("an instant or sorcery spell of the
 *                          chosen color"), judged on the spell as it is rather than as a source of damage; or
 *                          {@code null} for any source {@code sourceKind} covers
 * @param sourceOfChosenColor only damage from sources of the color the ability's permanent chose last, judged on the
 *                          source's colors as a source of damage
 * @param relation          how the source and the recipient must relate
 */
public record DamageMatch(PermanentSubject permanents, PlayerSubject players, PermanentSubject dealers,
                          PermanentPredicate sources, UUID sourceId, long sourceStay, PlayerSubject sourceControllers,
                          DamageKind damage, SourceKind sourceKind, CardPredicate spell, boolean sourceOfChosenColor,
                          Relation relation) {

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
        return new DamageMatch(permanents, players, null, null, null, -1, null, DamageKind.ALL, SourceKind.ANY, null,
                false, Relation.ANY);
    }

    /** Whether it covers the damage of every source, so that who deals the damage makes no difference to it. */
    public boolean coversAnySource() {
        return dealers == null && sourceId == null && sources == null && sourceControllers == null
                && sourceKind == SourceKind.ANY && spell == null && !sourceOfChosenColor && relation == Relation.ANY;
    }

    /** Whether all of it is named by id, so that it is the same damage whoever controls the ability it belongs to. */
    public boolean namesOnlyObjects() {
        return withDealerNamed(null).coversAnySource()
                && (permanents == null || permanents instanceof PermanentSubject.Named)
                && (players == null || players instanceof PlayerSubject.Matching(PlayerSubject ignored, PlayerIdPredicate named));
    }

    /** The same damage dealt to these recipients instead; either may be {@code null}. */
    public DamageMatch withRecipients(PermanentSubject newPermanents, PlayerSubject newPlayers) {
        return new DamageMatch(newPermanents, newPlayers, dealers, sources, sourceId, sourceStay, sourceControllers,
                damage, sourceKind, spell, sourceOfChosenColor, relation);
    }

    /** Only damage {@code permanents} deal, found as the spell or ability resolves. */
    public DamageMatch dealtBy(PermanentSubject newDealers) {
        return new DamageMatch(permanents, players, newDealers, sources, sourceId, sourceStay, sourceControllers,
                damage, sourceKind, spell, sourceOfChosenColor, relation);
    }

    /** This with its dealers found: only damage from sources matching {@code filter} and what it already required. */
    public DamageMatch withDealersNamed(PermanentPredicate filter) {
        return dealtBy(null).from(sources == null ? filter : new PermanentAllOfPredicate(List.of(sources, filter)));
    }

    /** This with its dealer found: only damage from the object {@code id}. */
    public DamageMatch withDealerNamed(UUID id) {
        return withDealerNamed(id, -1);
    }

    /**
     * This with its dealer found, a spell: only damage from the card {@code id} until it has gone to a graveyard another
     * time than {@code stay}, since the card cast again is a new object (CR 400.7).
     */
    public DamageMatch withDealerNamed(UUID id, long stay) {
        return new DamageMatch(permanents, players, null, sources, id, stay, sourceControllers, damage, sourceKind,
                spell, sourceOfChosenColor, relation);
    }

    /** This with the color a player chose for "sources of the color of your choice" in place of the open choice. */
    public DamageMatch withChosenColor(CardColor color) {
        PermanentPredicate ofColor = new PermanentColorInPredicate(Set.of(color));
        return new DamageMatch(permanents, players, dealers,
                sources == null ? ofColor : new PermanentAllOfPredicate(List.of(sources, ofColor)), sourceId,
                sourceStay, sourceControllers, damage, sourceKind, spell, false, relation);
    }

    /** Only damage from sources matching {@code filter}. */
    public DamageMatch from(PermanentPredicate filter) {
        return new DamageMatch(permanents, players, dealers, filter, sourceId, sourceStay, sourceControllers, damage,
                sourceKind, spell, sourceOfChosenColor, relation);
    }

    /** Only damage from sources {@code controllers} control. */
    public DamageMatch fromSourcesControlledBy(PlayerSubject controllers) {
        return new DamageMatch(permanents, players, dealers, sources, sourceId, sourceStay, controllers, damage,
                sourceKind, spell, sourceOfChosenColor, relation);
    }

    /** Only damage {@code kind} of object deals. */
    public DamageMatch fromKind(SourceKind kind) {
        return new DamageMatch(permanents, players, dealers, sources, sourceId, sourceStay, sourceControllers, damage,
                kind, spell, sourceOfChosenColor, relation);
    }

    /** Only damage a spell whose card matches {@code filter} deals. */
    public DamageMatch fromSpells(CardPredicate filter) {
        return new DamageMatch(permanents, players, dealers, sources, sourceId, sourceStay, sourceControllers, damage,
                SourceKind.SPELL, filter, sourceOfChosenColor, relation);
    }

    /** Only damage from sources of the color the ability's permanent chose. */
    public DamageMatch fromSourcesOfChosenColor() {
        return new DamageMatch(permanents, players, dealers, sources, sourceId, sourceStay, sourceControllers, damage,
                sourceKind, spell, true, relation);
    }

    /** Only {@code kind} damage. */
    public DamageMatch only(DamageKind kind) {
        return new DamageMatch(permanents, players, dealers, sources, sourceId, sourceStay, sourceControllers, kind,
                sourceKind, spell, sourceOfChosenColor, relation);
    }

    /** Only damage whose source and recipient relate as {@code required}. */
    public DamageMatch where(Relation required) {
        return new DamageMatch(permanents, players, dealers, sources, sourceId, sourceStay, sourceControllers, damage,
                sourceKind, spell, sourceOfChosenColor, required);
    }
}
