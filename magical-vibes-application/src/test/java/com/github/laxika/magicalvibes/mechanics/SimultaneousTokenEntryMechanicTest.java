package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MirrormindCrown;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterPermanentsOfTypesTappedEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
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
    @DisplayName("While the next player orders their token replacements, the tokens the first player created aren't on the battlefield")
    void earlierPlayersTokensAreOffTheBattlefieldWhileTheNextPlayerAnswers() {
        harness.addToBattlefield(player2, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player2, new ParallelLives());
        castSpell(token("Greeter", greeter()).forController(Subjects.eachPlayer()));

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order.playerId()).isEqualTo(player2.getId());
        assertThat(findPermanents(player1, "Greeter")).isEmpty();

        harness.handleListChoice(player2, order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Greeter")).singleElement()
                .matches(permanent -> permanent.getCard().isToken());
        // A Greeter for player 1, two Greeters and a Soldier for player 2, all entering together.
        harness.assertLife(player1, 23);
        harness.assertLife(player2, 26);
    }

    @Test
    @DisplayName("When both players must order their token replacements, the second is asked only after the first answers")
    void secondPlayersReplacementOrderWaitsForTheFirstAnswer() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        harness.addToBattlefield(player2, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player2, new ParallelLives());
        castSpell(token("Greeter", greeter()).forController(Subjects.eachPlayer()));

        PendingInteraction.ColorChoice first = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(first.playerId()).isEqualTo(player1.getId());
        assertThat(gd.hasPendingInteraction(PendingInteraction.ColorChoice.class)).isFalse();
        harness.handleListChoice(player1, first.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());

        PendingInteraction.ColorChoice second = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(second.playerId()).isEqualTo(player2.getId());
        assertThat(findPermanents(player1, "Greeter")).isEmpty();
        harness.handleListChoice(player2, second.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());
        resolveAllTriggers();

        // Two Greeters and a Soldier for each player, all six entering together: each Greeter sees the five others.
        assertThat(findPermanents(player1, "Greeter")).hasSize(2);
        assertThat(findPermanents(player2, "Greeter")).hasSize(2);
        harness.assertLife(player1, 30);
        harness.assertLife(player2, 30);
    }

    @Test
    @DisplayName("After the next player accepts a token replacement, the creation counts every player's tokens")
    void creationResumedAfterAReplacementOfferCountsEveryPlayersTokens() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent crown = harness.addToBattlefieldAndReturn(player2, new MirrormindCrown());
        crown.setAttachedTo(bears.getId());
        castSpell(token("Plain", null).forController(Subjects.eachPlayer()),
                new GainLifeEffect(new AmountThisWay(StepKind.CREATE_TOKEN), Subjects.you()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(findPermanents(player1, "Plain")).hasSize(1);
        assertThat(findPermanents(player2, "Grizzly Bears")).hasSize(2);
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Tokens created after the next player answers a replacement offer enter in one event with the earlier ones")
    void tokensCreatedAroundAReplacementOfferEnterInOneEvent() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent crown = harness.addToBattlefieldAndReturn(player2, new MirrormindCrown());
        crown.setAttachedTo(bears.getId());
        harness.addToBattlefield(player1, tokenWatcher());
        castSpell(token("Plain", null).forController(Subjects.eachPlayer()));

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Token Watcher"));
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Token Watcher")).hasSize(1);
    }

    @Test
    @DisplayName("After the next player orders their token replacements, the creation counts every player's tokens")
    void creationAfterAReplacementOrderCountsEveryPlayersTokens() {
        harness.addToBattlefield(player2, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player2, new ParallelLives());
        castSpell(token("Plain", null).forController(Subjects.eachPlayer()),
                new GainLifeEffect(new AmountThisWay(StepKind.CREATE_TOKEN), Subjects.you()));

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player2, order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());
        resolveAllTriggers();

        // A Plain for player 1, two Plains and a Soldier for player 2.
        harness.assertLife(player1, 24);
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
    @DisplayName("An Aura copy created in the same event can't enchant a token the event created before it")
    void auraCopyOfTheSameEventCantEnchantAnEarlierTokenOfIt() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player1, new Pacifism());
        pacifism.setAttachedTo(bears.getId());
        Card spell = spell(SequenceEffect.simultaneous(
                token("Greeter", greeter()).forController(Subjects.you()),
                new CreateTokenCopyOfTargetPermanentEffect()));
        spell.target(new PermanentPredicateTargetFilter(new PermanentHasSubtypePredicate(CardSubtype.AURA),
                "Target must be an Aura"));
        harness.setHand(player1, List.of(spell));
        harness.castSorcery(player1, 0, pacifism.getId());
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice host =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(host.validPermanentIds()).containsExactlyInAnyOrder(bears.getId(), elves.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Greeter"));

        harness.handlePermanentChosen(player1, elves.getId());

        assertThat(findPermanent(player1, "Greeter").getCard().isToken()).isTrue();
        assertThat(findPermanents(player1, "Pacifism")).filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement().matches(copy -> elves.getId().equals(copy.getAttachedTo()));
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

    /** "Whenever one or more tokens enter, you gain 1 life." */
    private static Card tokenWatcher() {
        Card card = new Card();
        card.setName("Token Watcher");
        card.setType(CardType.ENCHANTMENT);
        card.addTrigger(new TriggerCondition(Triggers.enters(Triggers.TOKEN, ObjectRelation.ANY)),
                TriggerOptions.ONE_OR_MORE, new GainLifeEffect(1));
        return card;
    }

    /** "Whenever another creature enters, you gain 1 life." */
    private static Ability greeter() {
        return new TriggeredAbility(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER), new GainLifeEffect(1));
    }

    private static CreateTokenEffect token(String name, Ability ability) {
        return new CreateTokenEffect(1, name, 1, 1, CardColor.WHITE, List.of(CardSubtype.SOLDIER), Set.of(), Set.of(),
                ability == null ? List.of() : List.of(ability));
    }

    private void castSpell(CardEffect... effects) {
        harness.setHand(player1, List.of(spell(effects)));
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }

    private static Card spell(CardEffect... effects) {
        Card spell = new Card();
        spell.setName("Token Event");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{0}");
        for (CardEffect effect : effects) {
            spell.addSpellEffect(effect);
        }
        return spell;
    }
}
