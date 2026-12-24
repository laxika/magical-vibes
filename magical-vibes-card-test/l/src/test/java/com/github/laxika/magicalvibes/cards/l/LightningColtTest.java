package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.c.ChandraHopesBeacon;
import com.github.laxika.magicalvibes.cards.e.Everdream;
import com.github.laxika.magicalvibes.cards.f.FellBeastsShriek;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvasionOfTarkir;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LightningColt.class, GrizzlyBears.class, Forest.class, ChandraHopesBeacon.class,
        InvasionOfTarkir.class, Everdream.class, FellBeastsShriek.class})
class LightningColtTest extends BaseCardTest {

    @Test
    void entersAndDealsThreeDamageToTargetPlayer() {
        castAndResolveLightningColt(player2.getId());

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        harness.assertOnBattlefield(player1, "Lightning Colt");
    }

    @Test
    void entersAndDealsThreeDamageToTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castAndResolveLightningColt(target.getId());

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    void cannotTargetALand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new LightningColt()));
        addLightningColtMana();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void canTargetItsController() {
        castAndResolveLightningColt(player1.getId());

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player1, "Lightning Colt");
    }

    @Test
    void canTargetACreatureItsControllerControls() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAndResolveLightningColt(target.getId());

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    void dealsThreeDamageToAPlaneswalker() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ChandraHopesBeacon());
        target.setCounterCount(CounterType.LOYALTY, 5);

        castAndResolveLightningColt(target.getId());

        assertThat(target.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Chandra, Hope's Beacon");
        harness.assertLife(player2, 20);
    }

    @Test
    void canTargetABattleAndRemoveThreeDefenseCounters() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new InvasionOfTarkir());
        target.setCounterCount(CounterType.DEFENSE, 5);
        target.setProtectorPlayerId(player1.getId());

        castAndResolveLightningColt(target.getId());

        assertThat(target.getCounterCount(CounterType.DEFENSE)).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Invasion of Tarkir");
        harness.assertLife(player2, 20);
    }

    @Test
    void canBeCastDuringAnOpponentsEndStep() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.ensurePriority(player1);

        castAndResolveLightningColt(player2.getId());

        harness.assertLife(player2, 17);
        harness.assertOnBattlefield(player1, "Lightning Colt");
    }

    @Test
    void damageTriggerStillResolvesAfterLightningColtLeaves() {
        harness.setHand(player1, List.of(new LightningColt()));
        addLightningColtMana();
        harness.castCreature(player1, 0, player2.getId());
        harness.passBothPriorities();
        Permanent source = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Lightning Colt"));
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .destroyPermanentToGraveyard(gd, source));

        resolveAllTriggers();

        harness.assertLife(player2, 17);
        harness.assertInGraveyard(player1, "Lightning Colt");
    }

    @Test
    void damageTriggerDoesNotResolveWhenItsTargetLeaves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningColt()));
        addLightningColtMana();
        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .destroyPermanentToGraveyard(gd, target));

        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player1, "Lightning Colt");
        assertThat(gd.stack).isEmpty();
    }

    /**
     * Lightning Colt is an instant as well as a creature, so cards may be spliced onto it (CR 702.47a). No ruling says
     * what the spliced text then does; these tests follow the reading that it is a spell ability of an instant spell,
     * followed as the spell resolves (CR 113.3a), after which the creature enters the battlefield (CR 608.3).
     */
    @Nested
    @DisplayName("With a card spliced onto it")
    class Spliced {

        @Test
        @DisplayName("Pays the splice cost, follows the spliced text as it resolves, then enters the battlefield")
        void followsTheSplicedTextThenEnters() {
            harness.setLibrary(player1, List.of(new Forest()));
            harness.setHand(player1, List.of(new LightningColt(), new Everdream()));
            addLightningColtMana();
            harness.addMana(player1, ManaColor.BLUE, 3);

            harness.castWithSplice(player1, 0, null, List.of(1));

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Everdream");

            harness.passBothPriorities();

            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                    .containsExactly("Everdream", "Forest");
            harness.assertOnBattlefield(player1, "Lightning Colt");
            harness.assertNotInGraveyard(player1, "Lightning Colt");
        }

        @Test
        @DisplayName("Its own enters ability still chooses its target as it triggers")
        void entersAbilityStillTriggers() {
            harness.setHand(player1, List.of(new LightningColt(), new Everdream()));
            addLightningColtMana();
            harness.addMana(player1, ManaColor.BLUE, 3);

            harness.castWithSplice(player1, 0, null, List.of(1));
            harness.passBothPriorities();
            harness.handlePermanentChosen(player1, player2.getId());
            resolveAllTriggers();

            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("Can't be cast with a splice cost its caster can't pay, and nothing is spent")
        void unpayableSpliceCostRefusesTheCast() {
            harness.setHand(player1, List.of(new LightningColt(), new Everdream()));
            addLightningColtMana();
            harness.addMana(player1, ManaColor.BLUE, 2);

            assertThat(harness.publishedGameState(player1).playableCardIndices()).contains(0);
            assertThatThrownBy(() -> harness.castWithSplice(player1, 0, null, List.of(1)))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(7);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Stays on the stack while a player answers for the spliced text, and enters once it is done")
        void waitsForTheSplicedTextsChoice() {
            Permanent first = addCreatureReady(player2, new GrizzlyBears());
            Permanent second = addCreatureReady(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new LightningColt(), new FellBeastsShriek()));
            addLightningColtMana();
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castWithSplice(player1, 0, null, List.of(1));
            harness.passBothPriorities();

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL));
            harness.assertNotOnBattlefield(player1, "Lightning Colt");

            harness.handlePermanentChosen(player2, second.getId());

            assertThat(first.isTapped()).isFalse();
            assertThat(second.isTapped()).isTrue();
            harness.assertOnBattlefield(player1, "Lightning Colt");
            harness.assertNotInGraveyard(player1, "Lightning Colt");

            harness.handlePermanentChosen(player1, player2.getId());
            resolveAllTriggers();

            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("Spliced text with a target deals its damage to it, and the enters ability chooses its own target")
        void splicedTargetIsTheSplicedTextsAlone() {
            Permanent target = addCreatureReady(player2, new GrizzlyBears());
            castWithSplicedBolt(target);

            harness.passBothPriorities();

            assertThat(target.getMarkedDamage()).isEqualTo(2);
            harness.assertOnBattlefield(player1, "Lightning Colt");

            harness.handlePermanentChosen(player1, player2.getId());
            resolveAllTriggers();

            harness.assertInGraveyard(player2, "Grizzly Bears");
            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("Doesn't resolve when the spliced text's only target is illegal, so the creature doesn't enter")
        void doesNotResolveWithAnIllegalSplicedTarget() {
            Permanent target = addCreatureReady(player2, new GrizzlyBears());
            castWithSplicedBolt(target);
            harness.inMutationScope(() -> harness.getPermanentRemovalService()
                    .destroyPermanentToGraveyard(gd, target));

            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            harness.assertNotOnBattlefield(player1, "Lightning Colt");
            harness.assertInGraveyard(player1, "Lightning Colt");
            harness.assertLife(player2, 20);
        }

        /** Casts Lightning Colt with "2 damage to any target", spliced for {R}, aimed at {@code target}. */
        private void castWithSplicedBolt(Permanent target) {
            Card bolt = new Card() {
                {
                    addSpellEffect(DealDamageEffect.toAnyTarget(2));
                    addStaticEffect(SpliceEffect.ontoInstantOrSorcery("{R}"));
                }
            };
            bolt.setName("Splice Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");
            bolt.setColor(CardColor.RED);
            harness.setHand(player1, List.of(new LightningColt(), bolt));
            addLightningColtMana();
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castWithSplice(player1, 0, target.getId(), List.of(1));
        }
    }

    private void castAndResolveLightningColt(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new LightningColt()));
        addLightningColtMana();
        harness.castCreature(player1, 0, targetId);
        resolveAllTriggers();
    }

    private void addLightningColtMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
    }
}
