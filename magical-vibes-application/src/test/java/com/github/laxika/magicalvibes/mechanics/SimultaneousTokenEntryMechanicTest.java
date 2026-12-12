package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterPermanentsOfTypesTappedEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tokens that several players create in one event, or that the steps of one simultaneous event create, enter the
 * battlefield together: none of them affects how another enters (CR 614.12), and every one of them is checked for
 * enters abilities once all are on the battlefield (CR 603.6a).
 */
class SimultaneousTokenEntryMechanicTest extends BaseCardTest {

    @Test
    @DisplayName("A token another player creates in the same event doesn't make a token enter tapped")
    void eachPlayersTokenIgnoresTheOthersEntryReplacement() {
        castSpell(token("Warden", new StaticAbility(List.of(
                new EnterPermanentsOfTypesTappedEffect(Set.of(CardType.CREATURE), true))))
                .forController(Subjects.eachPlayer()));

        assertThat(findPermanent(player1, "Warden").isTapped()).isFalse();
        assertThat(findPermanent(player2, "Warden").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Each player's token sees the token the other player creates in the same event enter")
    void eachPlayersTokenSeesTheOtherEnter() {
        castSpell(token("Greeter", greeter()).forController(Subjects.eachPlayer()));
        resolveAllTriggers();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("A player who orders their token replacements still creates at the same time as the other player")
    void aPlayerWhoOrdersReplacementsStillCreatesAtTheSameTime() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        castSpell(token("Greeter", greeter()).forController(Subjects.eachPlayer()));

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order.playerId()).isEqualTo(player1.getId());
        assertThat(order.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());
        resolveAllTriggers();

        // Two Greeters and a Soldier for player 1, a Greeter for player 2, all entering together: each Greeter sees
        // the three other tokens enter.
        harness.assertLife(player1, 26);
        harness.assertLife(player2, 23);
    }

    @Test
    @DisplayName("Tokens the steps of one simultaneous event create see each other enter")
    void simultaneousStepsTokensSeeEachOtherEnter() {
        castSpell(SequenceEffect.simultaneous(
                token("Greeter", greeter()).forController(Subjects.you()),
                token("Greeter", greeter()).forController(Subjects.eachOpponent())));
        resolveAllTriggers();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("Tokens of separate effects enter one after the other")
    void separateEffectsTokensEnterInTurn() {
        castSpell(token("Greeter", greeter()).forController(Subjects.you()),
                token("Greeter", greeter()).forController(Subjects.eachOpponent()));
        resolveAllTriggers();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);
    }

    /** "Whenever another creature enters, you gain 1 life." */
    private static Ability greeter() {
        return new TriggeredAbility(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER), new GainLifeEffect(1));
    }

    private static CreateTokenEffect token(String name, Ability ability) {
        return new CreateTokenEffect(1, name, 1, 1, CardColor.WHITE, List.of(CardSubtype.SOLDIER), Set.of(), Set.of(),
                List.of(ability));
    }

    private void castSpell(CardEffect... effects) {
        Card spell = new Card();
        spell.setName("Token Event");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{0}");
        for (CardEffect effect : effects) {
            spell.addSpellEffect(effect);
        }
        harness.setHand(player1, List.of(spell));
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }
}
