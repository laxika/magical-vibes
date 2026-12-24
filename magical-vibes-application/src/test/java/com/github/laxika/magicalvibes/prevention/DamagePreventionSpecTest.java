package com.github.laxika.magicalvibes.prevention;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PreventAllDamageToTargetFromColorlessSourcesEffect;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pariah;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.SourceKeyedRedirectShield;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Family-level regression spec for the damage-prevention machinery, pinned BEFORE collapsing the
 * shield-creating {@code Prevent*Effect} records onto a parameterized spec record. These tests fix
 * the cross-cutting <em>consumption</em> semantics of the shield state slots
 * ({@code DamagePreventionService}) that no single card test pins: consumption ordering across
 * shield kinds, non-consumption when a stronger prevention already applies, combat/noncombat
 * windows, one-decrement-per-event color prevention, and the damage-can't-be-prevented bypass.
 * Per-card creation semantics stay pinned by the ~54 user-card tests.
 */
class DamagePreventionSpecTest extends BaseCardTest {

    @Nested
    @DisplayName("Shield consumption ordering")
    class ConsumptionOrdering {

        @Test
        @DisplayName("The creature's controller orders the global and creature shields; choosing the global one spends it first")
        void globalConsumedBeforeCreatureShield() {
            Permanent bears = addCreature(player2);
            gd.addGlobalDamagePreventionShield(1);
            gd.addPermanentDamagePreventionShield(bears.getId(), 5);

            shockPermanent(bears.getId());

            // CR 616.1: two prevention effects apply to the same damage, so the affected creature's controller
            // chooses which applies first.
            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
            assertThat(choice.playerId()).isEqualTo(player2.getId());
            harness.handleListChoice(player2, choice.options().stream()
                    .filter(option -> option.startsWith("Prevent damage with the shared shield"))
                    .findFirst().orElseThrow());

            assertThat(gd.globalDamagePreventionShield()).isZero();
            assertThat(gd.permanentDamagePreventionShield(bears.getId())).isEqualTo(4);
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        }

        @Test
        @DisplayName("A creature shield persists across damage events until exhausted")
        void creatureShieldPersistsAcrossEvents() {
            Permanent bears = addCreature(player2);
            gd.addPermanentDamagePreventionShield(bears.getId(), 3);

            harness.setHand(player1, List.of(new Shock(), new Shock()));
            harness.addMana(player1, ManaColor.RED, 2);

            harness.castInstant(player1, 0, bears.getId());
            harness.passBothPriorities();
            assertThat(gd.permanentDamagePreventionShield(bears.getId())).isEqualTo(1);

            harness.castInstant(player1, 0, bears.getId());
            harness.passBothPriorities();

            // Second Shock: 1 prevented, 1 marked — the 2/2 survives with 1 damage.
            assertThat(gd.permanentDamagePreventionShield(bears.getId())).isZero();
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        }

        @Test
        @DisplayName("Full player prevention does not consume the player's amount shield")
        void fullPlayerPreventionDoesNotConsumeAmountShield() {
            Prevention.addOnPlayer(gd, PreventDamageEffect.toYouAnd(Subjects.creaturesYouControl()), player2.getId());
            gd.addPlayerDamagePreventionShield(player2.getId(), 3);
            harness.setLife(player2, 20);

            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
            assertThat(gd.playerDamagePreventionShields().get(player2.getId())).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("A prevention granted as a quoted ability")
    class GrantedPrevention {

        @Test
        @DisplayName("\"Prevent all damage that would be dealt to this creature\" granted by a resolved effect protects that creature")
        void grantedPreventionProtectsTheCreatureThatHasIt() {
            Permanent bears = addCreature(player2);
            grantOnPermanent(new GrantEffectEffect(PreventDamageEffect.to(Subjects.source()),
                    Subjects.target()), bears);

            shockPermanent(bears.getId());

            assertThat(bears.getMarkedDamage()).isZero();
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        }

        @Test
        @DisplayName("A later \"loses all abilities\" ends a granted prevention")
        void laterAbilityLossEndsGrantedPrevention() {
            Permanent bears = addCreature(player2);
            grantOnPermanent(new GrantEffectEffect(PreventDamageEffect.to(Subjects.source()),
                    Subjects.target()), bears);
            grantOnPermanent(new LosesAllAbilitiesEffect(Subjects.target(), Duration.UNTIL_END_OF_TURN), bears);

            shockPermanent(bears.getId());

            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        }

        private void grantOnPermanent(CardEffect effect, Permanent permanent) {
            gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Test grant", null,
                    player2.getId(), effect, permanent.getId(), null, null, Duration.UNTIL_END_OF_TURN,
                    gd.nextTimestamp()));
        }
    }

    @Nested
    @DisplayName("A static redirection keyed by a spell quality")
    class StaticSpellRedirection {

        @Test
        @DisplayName("Redirects each matching spell's damage to its controller while the permanent has the ability")
        void redirectsEveryMatchingSpellToItsController() {
            addRedirectingEnchantment(player2);
            harness.setLife(player1, 20);
            harness.setLife(player2, 20);

            shockPlayer2();
            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(16);
        }

        @Test
        @DisplayName("Stops redirecting once the permanent loses its abilities")
        void endsWhenThePermanentLosesItsAbilities() {
            Permanent enchantment = addRedirectingEnchantment(player2);
            gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Test ability loss", null,
                    player1.getId(), new LosesAllAbilitiesEffect(Subjects.target(), Duration.UNTIL_END_OF_TURN),
                    enchantment.getId(), null, null, Duration.UNTIL_END_OF_TURN, gd.nextTimestamp()));
            harness.setLife(player1, 20);
            harness.setLife(player2, 20);

            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("\"You\" is the permanent's controller, not its owner")
        void protectsTheControllerNotTheOwner() {
            Permanent enchantment = addRedirectingEnchantment(player2);
            gd.playerBattlefields.get(player2.getId()).remove(enchantment);
            gd.playerBattlefields.get(player1.getId()).add(enchantment);
            harness.setLife(player1, 20);
            harness.setLife(player2, 20);

            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        }

        /**
         * An enchantment {@code owner} owns and controls with "if an instant or sorcery spell would deal damage to you,
         * it deals that damage to its controller instead".
         */
        private Permanent addRedirectingEnchantment(com.github.laxika.magicalvibes.model.Player owner) {
            Card card = new Card();
            card.setName("Test Redirecting Enchantment");
            card.setType(CardType.ENCHANTMENT);
            card.setOwnerId(owner.getId());
            card.addStaticEffect(SourceKeyedRedirectShield.ofSpellDamageToYou(CardPredicateUtils.instantOrSorcery()));
            Permanent permanent = new Permanent(card);
            gd.playerBattlefields.get(owner.getId()).add(permanent);
            return permanent;
        }
    }

    @Nested
    @DisplayName("Combat / noncombat windows")
    class CombatWindows {

        @Test
        @DisplayName("A combat-only creature flag does not stop noncombat damage")
        void combatOnlyCreatureFlagDoesNotStopNoncombat() {
            Permanent bears = addCreature(player2);
            Prevention.addOnPermanent(gd, PreventDamageEffect.allCombatToTargetCreatures(), bears.getId());

            shockPermanent(bears.getId());

            // Shock's 2 noncombat damage kills the 2/2 despite the Foxfire-style combat flag.
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        }

        @Test
        @DisplayName("Fog's combat-only flag does not stop noncombat damage to a player")
        void fogFlagDoesNotStopNoncombatPlayerDamage() {
            Prevention.add(gd, PreventDamageEffect.allCombat());
            harness.setLife(player2, 20);

            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        }

        @Test
        @DisplayName("Prevent-all-to-creatures does not protect players")
        void allCreaturesFlagDoesNotProtectPlayers() {
            Prevention.add(gd, PreventDamageEffect.to(Subjects.allCreatures()));
            harness.setLife(player2, 20);

            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        }

        @Test
        @DisplayName("Damage-from-attackers player flag prevents unblocked combat damage")
        void attackersFlagPreventsCombatDamage() {
            Prevention.addOnPlayer(gd, PreventDamageEffect.toYou().from(new PermanentIsAttackingPredicate()), player2.getId());
            harness.setLife(player2, 20);

            Permanent attacker = new Permanent(new GrizzlyBears());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            gd.playerBattlefields.get(player1.getId()).add(attacker);

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_BLOCKERS);
            harness.clearPriorityPassed();
            harness.passBothPriorities();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        }

        @Test
        @CardUsed(GrizzlyBears.class)
        @DisplayName("Take the Bait prevention protects the player and their planeswalkers")
        void controllerAndPlaneswalkerCombatPrevention() {
            Card planeswalkerCard = new Card();
            planeswalkerCard.setName("Test Planeswalker");
            planeswalkerCard.setType(CardType.PLANESWALKER);
            Permanent planeswalker = new Permanent(planeswalkerCard);
            planeswalker.setCounterCount(CounterType.LOYALTY, 5);
            gd.playerBattlefields.get(player2.getId()).add(planeswalker);

            Permanent attackerToPlayer = new Permanent(new GrizzlyBears());
            attackerToPlayer.setSummoningSick(false);
            attackerToPlayer.setAttacking(true);
            gd.playerBattlefields.get(player1.getId()).add(attackerToPlayer);

            Permanent attackerToPlaneswalker = new Permanent(new GrizzlyBears());
            attackerToPlaneswalker.setSummoningSick(false);
            attackerToPlaneswalker.setAttacking(true);
            attackerToPlaneswalker.setAttackTarget(planeswalker.getId());
            gd.playerBattlefields.get(player1.getId()).add(attackerToPlaneswalker);

            Prevention.addOnPlayer(gd, PreventDamageEffect.toYouAnd(Subjects.controlledBy(Subjects.you(), new PermanentIsPlaneswalkerPredicate())).combatOnly(), player2.getId());
            harness.setLife(player2, 20);
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_BLOCKERS);
            harness.clearPriorityPassed();
            harness.passBothPriorities();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
            assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("Color prevention")
    class ColorPrevention {

        @Test
        @DisplayName("Target-specific colorless prevention stops colorless damage")
        void targetSpecificColorlessPreventionStopsColorlessDamage() {
            Permanent bears = addCreature(player2);
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, null,
                    new PreventAllDamageToTargetFromColorlessSourcesEffect(), bears.getId(),
                    Duration.UNTIL_END_OF_TURN));

            harness.setHand(player1, List.of(colorlessDamageSpell()));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.castInstant(player1, 0, bears.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
            assertThat(bears.getMarkedDamage()).isZero();
        }
    }

    @Nested
    @DisplayName("A static prevention")
    class StaticPrevention {

        @Test
        @DisplayName("Two effects of one permanent that each prevent 1 of a source's damage prevent 2")
        void eachPartialPreventionApplies() {
            addEnchantment(PreventDamageEffect.toYou().preventing(1),
                    PreventDamageEffect.toYou().preventing(1));
            harness.setLife(player2, 20);

            shockPlayer2();
            answerFirstOption();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("One that prevented part of the damage to you doesn't apply again once that damage is redirected to your creature")
        void staysSpentAfterRedirection() {
            addEnchantment(PreventDamageEffect.toYouAnd(Subjects.permanentsYouControl()).preventing(1));
            Permanent bears = addCreature(player2);
            Permanent pariah = harness.addToBattlefieldAndReturn(player2, new Pariah());
            pariah.setAttachedTo(bears.getId());
            harness.setLife(player2, 20);

            shockPlayer2();
            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            harness.handleListChoice(player2, choice.options().stream()
                    .filter(option -> option.startsWith("Prevent 1 of the damage")).findFirst().orElseThrow());

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
            assertThat(bears.getMarkedDamage()).isEqualTo(1);
        }

        @Test
        @DisplayName("It prevents nothing while damage can't be prevented")
        void preventsNothingWhileDamageCantBePrevented() {
            addEnchantment(PreventDamageEffect.toYou());
            gd.addShield(new DamageCantBePreventedThisTurnEffect());
            harness.setLife(player2, 20);

            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        }

        private void addEnchantment(CardEffect... effects) {
            Card card = new Card();
            card.setName("Test Ward");
            card.setType(CardType.ENCHANTMENT);
            for (CardEffect effect : effects) {
                card.addStaticEffect(effect);
            }
            harness.addToBattlefield(player2, card);
        }

        private void answerFirstOption() {
            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            if (choice != null) {
                harness.handleListChoice(player2, choice.options().getFirst());
            }
        }
    }

    @Nested
    @DisplayName("Damage can't be prevented")
    class CantBePrevented {

        @Test
        @DisplayName("The turn flag bypasses shields without consuming them")
        void bypassesShieldsWithoutConsuming() {
            gd.addShield(new DamageCantBePreventedThisTurnEffect());
            gd.addGlobalDamagePreventionShield(3);
            harness.setLife(player2, 20);

            shockPlayer2();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
            assertThat(gd.globalDamagePreventionShield()).isEqualTo(3);
        }
    }

    // ===== Helpers =====

    private Permanent addCreature(com.github.laxika.magicalvibes.model.Player owner) {
        Permanent creature = new Permanent(new GrizzlyBears());
        creature.setSummoningSick(false);
        gd.playerBattlefields.get(owner.getId()).add(creature);
        return creature;
    }

    private void shockPermanent(UUID targetId) {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
    }

    private void shockPlayer2() {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
    }

    private Card colorlessDamageSpell() {
        Card card = new Card();
        card.setName("Colorless Bolt");
        card.setType(CardType.INSTANT);
        card.setManaCost("{1}");
        card.addSpellEffect(DealDamageEffect.toTargetCreature(4));
        return card;
    }
}
