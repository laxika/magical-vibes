package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A "whenever a [filtered] creature deals combat damage to an opponent" watcher judges its filter with itself as the
 * source ({@code DamageDealtTriggers}), so "a creature of the chosen type" reads its choice and "another creature" excludes
 * it; a gained such ability reads the choice made under its gain only (CR 607.5a).
 */
@CardUsed({RagingGoblin.class, GrizzlyBears.class})
class SourceRelativeCombatDamageFilterTest extends BaseCardTest {

    private static final String GAIN_LINK = LinkedScope.gainLink(UUID.randomUUID());

    private static Card watcher(TriggeredAbility ability) {
        Card card = new Card();
        card.setName("Combat Damage Watcher");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setPower(1);
        card.setToughness(1);
        card.addTriggeredAbility(ability);
        return card;
    }

    private static TriggeredAbility chosenTypeAbility() {
        return new TriggeredAbility(Triggers.creatureDealsCombatDamageToOpponent()
                .withFilter(new PermanentHasSourceChosenSubtypePredicate()), new GainLifeEffect(1));
    }

    private int lifeGainedAfterCombat(Permanent attacker) {
        int before = gd.playerLifeTotals.get(player1.getId());
        attacker.setAttacking(true);
        resolveCombat();
        resolveAllTriggers();
        return gd.playerLifeTotals.get(player1.getId()) - before;
    }

    @Test
    @DisplayName("A creature of the watcher's chosen type triggers its printed ability")
    void creatureOfChosenTypeTriggersPrintedAbility() {
        Permanent watcher = harness.addToBattlefieldAndReturn(player1, watcher(chosenTypeAbility()));
        watcher.setChosenSubtype(CardSubtype.GOBLIN);

        assertThat(lifeGainedAfterCombat(addCreatureReady(player1, new RagingGoblin()))).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature not of the watcher's chosen type doesn't trigger its printed ability")
    void creatureOfAnotherTypeDoesNotTrigger() {
        Permanent watcher = harness.addToBattlefieldAndReturn(player1, watcher(chosenTypeAbility()));
        watcher.setChosenSubtype(CardSubtype.GOBLIN);

        assertThat(lifeGainedAfterCombat(addCreatureReady(player1, new GrizzlyBears()))).isZero();
    }

    @Test
    @DisplayName("A gained ability triggers for the type chosen under its gain")
    void gainedAbilityReadsTypeChosenUnderItsGain() {
        Permanent watcher = harness.addToBattlefieldAndReturn(player1,
                watcher(chosenTypeAbility().withGainLink(GAIN_LINK)));
        watcher.setChosenSubtype(CardSubtype.BEAR);
        watcher.updateChoices(GAIN_LINK, choices -> choices.withSubtype(CardSubtype.GOBLIN));

        assertThat(lifeGainedAfterCombat(addCreatureReady(player1, new RagingGoblin()))).isEqualTo(1);
    }

    @Test
    @DisplayName("A gained ability doesn't trigger for the watcher's own chosen type")
    void gainedAbilityIgnoresOwnChosenType() {
        Permanent watcher = harness.addToBattlefieldAndReturn(player1,
                watcher(chosenTypeAbility().withGainLink(GAIN_LINK)));
        watcher.setChosenSubtype(CardSubtype.GOBLIN);
        watcher.updateChoices(GAIN_LINK, choices -> choices.withSubtype(CardSubtype.BEAR));

        assertThat(lifeGainedAfterCombat(addCreatureReady(player1, new RagingGoblin()))).isZero();
    }

    private static TriggeredAbility anotherCreatureAbility() {
        return new TriggeredAbility(Triggers.creatureDealsCombatDamageToOpponent()
                .withFilter(new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())),
                new GainLifeEffect(1));
    }

    @Test
    @DisplayName("\"Another creature\" doesn't trigger for the watcher's own combat damage")
    void anotherCreatureExcludesTheWatcher() {
        Permanent watcher = addCreatureReady(player1, watcher(anotherCreatureAbility()));

        assertThat(lifeGainedAfterCombat(watcher)).isZero();
    }

    @Test
    @DisplayName("\"Another creature\" triggers for another creature's combat damage")
    void anotherCreatureTriggersForOtherCreatures() {
        harness.addToBattlefieldAndReturn(player1, watcher(anotherCreatureAbility()));

        assertThat(lifeGainedAfterCombat(addCreatureReady(player1, new GrizzlyBears()))).isEqualTo(1);
    }
}
