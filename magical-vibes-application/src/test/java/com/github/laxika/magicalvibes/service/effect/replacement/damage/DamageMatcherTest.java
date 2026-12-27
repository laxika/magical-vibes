package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DamageMatcherTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @InjectMocks private DamageMatcher matcher;

    private final GameData gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player");
    private final UUID controllerId = UUID.randomUUID();

    @Test
    @DisplayName("A spell's damage is dealt by the spell's card")
    void spellDealsItsDamage() {
        Card spell = new Card();
        StackEntry entry = StackEntry.carrier(StackEntryType.INSTANT_SPELL, spell, controllerId, "Spell", List.of(),
                null, null);

        assertThat(matcher.isDealtBy(gd, damage(entry, null), spell.getId())).isTrue();
        assertThat(matcher.isDealtBy(gd, damage(entry, null), UUID.randomUUID())).isFalse();
    }

    @Test
    @DisplayName("An ability's damage is dealt by its permanent")
    void permanentDealsItsAbilitysDamage() {
        Permanent creature = onBattlefield();

        assertThat(matcher.isDealtBy(gd, damage(ability(creature), creature), creature.getId())).isTrue();
        assertThat(matcher.isDealtBy(gd, damage(ability(creature), creature), onBattlefield().getId())).isFalse();
    }

    @Test
    @DisplayName("Damage an ability says an Equipment deals is the Equipment's, not the creature's with the ability")
    void namedObjectDealsTheDamage() {
        Permanent creature = onBattlefield();
        Permanent equipment = onBattlefield();
        StackEntry entry = ability(creature);
        entry.setDamageSourceCard(equipment.getCard());

        assertThat(matcher.isDealtBy(gd, damage(entry, creature), equipment.getId())).isTrue();
        assertThat(matcher.isDealtBy(gd, damage(entry, creature), creature.getId())).isFalse();
    }

    @Test
    @DisplayName("Damage a spell has a creature deal is the creature's")
    void explicitSourceDealsTheDamage() {
        Permanent creature = onBattlefield();
        Card spell = new Card();
        StackEntry entry = StackEntry.carrier(StackEntryType.SORCERY_SPELL, spell, controllerId, "Bite", List.of(),
                null, null);

        assertThat(matcher.isDealtBy(gd, damage(entry, creature), creature.getId())).isTrue();
        assertThat(matcher.isDealtBy(gd, damage(entry, creature), spell.getId())).isFalse();
    }

    @Test
    @DisplayName("A named spell is another source once its card went to a graveyard and is cast again")
    void namedSpellCastAgainIsAnotherSource() {
        Card spell = new Card();
        StackEntry entry = StackEntry.carrier(StackEntryType.INSTANT_SPELL, spell, controllerId, "Spell", List.of(),
                null, null);
        DamageMatch named = DamageMatch.to(null, Subjects.eachPlayer())
                .withDealerNamed(spell.getId(), gd.graveyardEntryVersion(spell.getId()));
        DamageMatcher.Holder holder = new DamageMatcher.Holder(null, null, null, controllerId);
        lenient().when(gameQueryService.isDealtBySpell(entry)).thenReturn(true);
        assertThat(matcher.matches(gd, holder, named, damage(entry, null))).isTrue();

        gd.markGraveyardEntry(spell);

        assertThat(matcher.matches(gd, holder, named, damage(entry, null))).isFalse();
    }

    @Test
    @DisplayName("\"If a [quality] spell would deal damage\" is judged on the card of the spell that deals it")
    void spellFilterIsJudgedOnTheSpell() {
        Card spell = new Card();
        StackEntry entry = StackEntry.carrier(StackEntryType.INSTANT_SPELL, spell, controllerId, "Spell", List.of(),
                null, null);
        CardTypePredicate filter = new CardTypePredicate(CardType.INSTANT);
        DamageMatch match = DamageMatch.to(null, Subjects.eachPlayer()).fromSpells(filter);
        DamageMatcher.Holder holder = new DamageMatcher.Holder(null, null, null, controllerId);
        when(gameQueryService.isDealtBySpell(entry)).thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(eq(spell), eq(filter), any(), eq(gd), any()))
                .thenReturn(true, false);

        assertThat(matcher.matches(gd, holder, match, damage(entry, null))).isTrue();
        assertThat(matcher.matches(gd, holder, match, damage(entry, null))).isFalse();
    }

    private Permanent onBattlefield() {
        Permanent permanent = new Permanent(new Card());
        lenient().when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
        return permanent;
    }

    private StackEntry ability(Permanent permanent) {
        return StackEntry.carrier(StackEntryType.ACTIVATED_ABILITY, permanent.getCard(), controllerId, "Ability",
                List.of(), null, permanent.getId());
    }

    private DamageMatcher.Damage damage(StackEntry entry, Permanent explicitSource) {
        return new DamageMatcher.Damage(UUID.randomUUID(), null, null, entry, entry.getCard(), explicitSource,
                controllerId, false, explicitSource == null || explicitSource.getId().equals(entry.getSourcePermanentId()),
                Set.of());
    }
}
