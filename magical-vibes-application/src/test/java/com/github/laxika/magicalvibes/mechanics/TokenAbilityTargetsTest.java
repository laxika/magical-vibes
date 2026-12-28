package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A created token has no card that says what its abilities target: each of its triggered abilities says it itself
 * ({@link TriggeredAbility#withTargetFilter}), so two of them can target differently.
 */
@CardUsed({Forest.class, GrizzlyBears.class})
class TokenAbilityTargetsTest extends BaseCardTest {

    @Test
    @DisplayName("Two attack abilities of one token each choose their target by their own filter")
    void eachAbilityOfATokenChoosesByItsOwnFilter() {
        Permanent token = createToken(
                new TriggeredAbility(Triggers.attacks(), new DestroyTargetPermanentEffect())
                        .withTargetFilter(TargetFilters.land()),
                new TriggeredAbility(Triggers.attacks(), new GrantKeywordEffect(Keyword.FLYING, Subjects.target()))
                        .withTargetFilter(TargetFilters.creature()));
        token.setSummoningSick(false);
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(token)));

        assertThat(targetChoices()).containsExactly(forest.getId());
        harness.handlePermanentChosen(player1, forest.getId());
        assertThat(targetChoices()).containsExactlyInAnyOrder(token.getId(), bears.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(bears);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("An ability triggered by tapping a land for mana chooses its target by its own filter")
    void aTappedForManaAbilityChoosesByItsOwnFilter() {
        createToken(new TriggeredAbility(Triggers.youTapLandForMana(), new DestroyTargetPermanentEffect())
                .withTargetFilter(TargetFilters.creature()));
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        gs.tapPermanent(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(forest), null);

        assertThat(targetChoices()).contains(bears.getId()).doesNotContain(forest.getId());
    }

    /** The token {@code player1} creates as a spell resolves: a 2/2 Giant with {@code abilities}. */
    private Permanent createToken(TriggeredAbility... abilities) {
        Card spell = new Card();
        spell.setName("Token Maker");
        spell.setType(CardType.SORCERY);
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1.getId(), "Token Maker",
                List.of(new CreateTokenEffect(CardType.CREATURE, 1, "Giant", 2, 2, CardColor.RED, null,
                        List.of(CardSubtype.GIANT), Set.of(), Set.of(), false, false, List.of(abilities), List.of(),
                        false, false, false, 0, Set.of()))));
        harness.passBothPriorities();
        return findPermanent(player1, "Giant");
    }

    private Set<UUID> targetChoices() {
        return Set.copyOf(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds());
    }
}
