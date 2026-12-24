package com.github.laxika.magicalvibes.model.trigger;

import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DamageMatch.DamageKind;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerChosenBySourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Per;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DamageDealtTriggerTest {

    private static final PermanentPredicate DRAGON = new PermanentHasSubtypePredicate(CardSubtype.DRAGON);
    private static final CardColorPredicate RED = new CardColorPredicate(CardColor.RED);

    @Test
    @DisplayName("A damage-dealt trigger functions from the battlefield")
    void functionsFromTheBattlefield() {
        assertThat(Triggers.dealtDamage().defaultZones()).isEqualTo(AbilityZones.BATTLEFIELD);
        assertThat(Triggers.youAreDealtDamage().defaultZones()).isEqualTo(AbilityZones.BATTLEFIELD);
    }

    @Test
    @DisplayName("Naming what kind of source deals the damage makes it trigger once for each source")
    void aSourceFilterTriggersForEachSource() {
        assertThat(Triggers.dealtDamage().per()).isEqualTo(Per.RECIPIENT);

        DamageDealtTrigger byDragonOrRedSpell = Triggers.dealtDamage().withDamageSourceFilter(DRAGON)
                .withDamageSourceSpellFilter(RED);

        assertThat(byDragonOrRedSpell.per()).isEqualTo(Per.SOURCE_AND_RECIPIENT);
        assertThat(byDragonOrRedSpell.source().permanent()).isEqualTo(DRAGON);
        assertThat(byDragonOrRedSpell.source().spell()).isEqualTo(RED);
        assertThatThrownBy(() -> byDragonOrRedSpell.withDamageSourceSpellFilter(RED))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A filter on the damaged permanent narrows the kind of permanent the trigger already names")
    void aDamagedPermanentFilterNarrowsTheTriggersOwn() {
        assertThat(Triggers.permanentYouControlDealtDamage().withFilter(DRAGON).recipient().permanent())
                .isEqualTo(DRAGON);
        assertThat(Triggers.creatureDealtDamage().withFilter(DRAGON).recipient().permanent())
                .isEqualTo(new PermanentAllOfPredicate(List.of(Triggers.CREATURE, DRAGON)));
        assertThatThrownBy(() -> Triggers.dealtDamage().withFilter(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("A filter needs a recipient of its kind, and excess damage a permanent")
    void rejectsFiltersOfARecipientItDoesNotHave() {
        PlayerChosenBySourcePredicate chosen = new PlayerChosenBySourcePredicate();
        assertThat(Triggers.playerDealtDamage().withDamagedPlayerFilter(chosen).recipient().playerFilter())
                .isEqualTo(chosen);
        assertThatThrownBy(() -> Triggers.playerDealtDamage().withDamagedFilter(DRAGON))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> Triggers.dealtDamage().withDamagedPlayerFilter(chosen))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DamageDealtTrigger(DamageDealtTrigger.Source.ANY,
                Triggers.playerDealtDamage().recipient(), Triggers.playerDealtDamage().kind(), Per.RECIPIENT, true))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("\"One or more\" is said by the trigger, not by the ability's options")
    void rejectsOneOrMoreAsAnOption() {
        assertThatThrownBy(() -> new Card().addTrigger(Triggers.dealtDamage(), TriggerOptions.ONE_OR_MORE,
                new DrawCardEffect(1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A filter is on the source when the trigger names one, and on the damaged permanent otherwise")
    void aFilterIsOnWhatTheTriggerIsAbout() {
        assertThat(Triggers.sourceYouControlDealsDamage().withFilter(DRAGON).source().permanent()).isEqualTo(DRAGON);
        assertThat(Triggers.sourceDealsDamage().withFilter(DRAGON).source().permanent()).isEqualTo(DRAGON);
        assertThat(Triggers.creatureDealsDamageToCreature().withFilter(DRAGON).source().permanent())
                .isEqualTo(new PermanentAllOfPredicate(List.of(Triggers.CREATURE, DRAGON)));
        assertThat(Triggers.dealsDamageToCreature().withDamagedFilter(DRAGON).recipient().permanent())
                .isEqualTo(new PermanentAllOfPredicate(List.of(Triggers.CREATURE, DRAGON)));
    }

    @Test
    @DisplayName("Narrowing the source of \"a source deals damage\" keeps it once for all that source deals")
    void aNarrowedSourceStillTriggersOnceForAllItDeals() {
        assertThat(Triggers.sourceDealsDamage().withFilter(DRAGON).withDamageSourceSpellFilter(RED).per())
                .isEqualTo(Per.SOURCE);
        assertThat(Triggers.sourceDealsDamageToYou().withFilter(DRAGON).withNonPermanentSourceFilter(RED).per())
                .isEqualTo(Per.SOURCE_AND_RECIPIENT);
        assertThat(Triggers.oneOrMoreSourcesYouControlDealDamageToPlayer().withFilter(DRAGON).per())
                .isEqualTo(Per.RECIPIENT);
    }

    @Test
    @DisplayName("A source that isn't a permanent has a spell filter or a nonpermanent-source filter, not both")
    void rejectsTwoFiltersOfANonpermanentSource() {
        assertThatThrownBy(() -> Triggers.sourceDealsDamage().withDamageSourceSpellFilter(RED)
                .withNonPermanentSourceFilter(RED)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Triggers.sourceDealsDamage().withNonPermanentSourceFilter(RED)
                .withNonPermanentSourceFilter(RED)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Combat damage only and one or more recipients are said by the trigger")
    void saysCombatDamageAndOneOrMoreRecipients() {
        assertThat(Triggers.dealsDamageToCreature().withCombatDamageOnly().kind()).isEqualTo(DamageKind.COMBAT);
        assertThat(Triggers.dealsDamageToCreature().toOneOrMore().per()).isEqualTo(Per.SOURCE);
    }
}
