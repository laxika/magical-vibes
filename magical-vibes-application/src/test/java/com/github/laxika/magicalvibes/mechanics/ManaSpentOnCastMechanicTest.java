package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AllStarKicker;
import com.github.laxika.magicalvibes.cards.b.BlessingOfFrost;
import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KalainReclusivePainter;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MaelstromNexus;
import com.github.laxika.magicalvibes.cards.s.SlayingFire;
import com.github.laxika.magicalvibes.cards.s.SoulBurn;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WildgrowthArchaic;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.ArtifactManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.CaveManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.model.amount.DesertManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.ManaOfColorSpentToCast;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.SnowManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToCast;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * "Mana spent to cast this spell" is a fact about one spell: it has it from the moment it is cast until it has resolved,
 * whatever resolves before it, the permanent it becomes keeps it (CR 400.7d), and no other object has it.
 */
class ManaSpentOnCastMechanicTest extends BaseCardTest {

    @BeforeEach
    void mainPhaseWithEmptyHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    /** The first spell {@code player1} casts has cascade, which finds nothing to cast. */
    private void firstSpellHasCascade() {
        harness.addToBattlefield(player1, new MaelstromNexus());
        harness.setLibrary(player1, List.of(new Forest()));
    }

    private void addMana(Player player, ManaColor color, int amount, ManaSourceTrait... traits) {
        gd.playerManaPools.get(player.getId()).add(ManaUnit.of(color, ManaProvenance.of(traits)), amount);
    }

    /** Resolves the stack, answering nothing. */
    private void resolveStack() {
        for (int i = 0; i < 10 && !gd.stack.isEmpty(); i++) {
            harness.passBothPriorities();
        }
        assertThat(gd.stack).isEmpty();
    }

    private static Stream<Arguments> amounts() {
        return Stream.of(
                Arguments.of("total", new ManaSpentToCast(), new ManaSourceTrait[0]),
                Arguments.of("colors", new ColorsSpentToCast(), new ManaSourceTrait[0]),
                Arguments.of("red", new ManaOfColorSpentToCast(ManaColor.RED), new ManaSourceTrait[0]),
                Arguments.of("snow", new SnowManaSpentToCast(), new ManaSourceTrait[]{ManaSourceTrait.SNOW}),
                Arguments.of("Treasure", new TreasureManaSpentToCast(),
                        new ManaSourceTrait[]{ManaSourceTrait.TREASURE}),
                Arguments.of("artifact", new ArtifactManaSpentToCast(),
                        new ManaSourceTrait[]{ManaSourceTrait.ARTIFACT}),
                Arguments.of("Treasure as artifact", new ArtifactManaSpentToCast(),
                        new ManaSourceTrait[]{ManaSourceTrait.TREASURE}),
                Arguments.of("Cave", new CaveManaSpentToCast(), new ManaSourceTrait[]{ManaSourceTrait.CAVE}),
                Arguments.of("Desert", new DesertManaSpentToCast(), new ManaSourceTrait[]{ManaSourceTrait.DESERT}));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("amounts")
    @DisplayName("A spell reads the mana spent on it after an ability it triggered as it was cast has resolved")
    void spellReadsItsManaAfterItsCascadeResolved(String name, DynamicAmount amount, ManaSourceTrait[] traits) {
        firstSpellHasCascade();
        Card bolt = new LightningBolt();
        bolt.addSpellEffect(new GainLifeEffect(amount));
        harness.setHand(player1, List.of(bolt));
        addMana(player1, ManaColor.RED, 1, traits);

        harness.castInstant(player1, 0, player2.getId());
        assertThat(gd.stack).hasSize(2);
        resolveStack();

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Slaying Fire deals 4 damage for three red mana after its cascade has resolved")
    void adamantAfterCascade() {
        firstSpellHasCascade();
        harness.setHand(player1, List.of(new SlayingFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, player2.getId());
        assertThat(gd.stack).hasSize(2);
        resolveStack();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Blessing of Frost distributes a counter for each snow mana after its cascade has resolved")
    void snowManaAfterCascade() {
        firstSpellHasCascade();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new BlessingOfFrost()));
        addMana(player1, ManaColor.GREEN, 4, ManaSourceTrait.SNOW);

        harness.castSorcery(player1, 0, 0);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 4);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Soul Burn gains life for the black mana spent on X after its cascade has resolved")
    void manaSpentOnXAfterCascade() {
        firstSpellHasCascade();
        harness.setHand(player1, List.of(new SoulBurn()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castSorcery(player1, 0, 3, player2.getId());
        assertThat(gd.stack).hasSize(2);
        resolveStack();

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Wildgrowth Archaic counts the colors spent on a creature spell after the spell's cascade has resolved")
    void colorsOfTheTriggeringSpellAfterItsCascade() {
        harness.addToBattlefieldAndReturn(player1, new WildgrowthArchaic())
                .setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        firstSpellHasCascade();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(3);
        resolveStack();

        assertThat(findPermanent(player1, "Grizzly Bears").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A spell's own cast trigger reads the mana spent on the spell after the spell was countered")
    void castTriggerAfterItsSpellWasCountered() {
        Card bolt = new LightningBolt();
        bolt.addTrigger(Triggers.youCastThisSpell(), new GainLifeEffect(new TreasureManaSpentToCast()));
        harness.setHand(player1, List.of(bolt));
        addMana(player1, ManaColor.RED, 1, ManaSourceTrait.TREASURE);
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, player2.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, bolt.getId());
        assertThat(gd.stack).hasSize(1);
        resolveStack();

        harness.assertLife(player2, 20);
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("A creature's enters ability reads the mana spent on it after the creature has died")
    void entersAbilityAfterThePermanentLeft() {
        castBearsThatCountTheirColors(false);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Grizzly Bears"));
        resolveStack();

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("An activated ability of a permanent reads the mana spent on it, also turns later")
    void activatedAbilityReadsItsSpell() {
        castBearsThatCountTheirColors(true);
        resolveStack();
        gd.turnNumber += 2;

        harness.activateAbility(player1, 0, null, null);
        resolveStack();

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("No mana was spent on the copy of a creature spell")
    void copyOfACreatureSpell() {
        Card bears = castBearsThatCountTheirColors(false);
        harness.setHand(player1, List.of(new DoubleMajor()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
        harness.assertLife(player1, 20);

        resolveStack();
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(2);
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("A permanent that leaves and returns wasn't cast, so no mana was spent on it")
    void returnedPermanentHasNone() {
        castBearsThatCountTheirColors(false);
        resolveStack();
        harness.assertLife(player1, 22);
        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Grizzly Bears"));
        resolveStack();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Only the mana of its latest cast was spent on a card cast again")
    void castAgain() {
        castBearsThatCountTheirColors(false);
        resolveStack();
        harness.assertLife(player1, 22);
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Grizzly Bears"));

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player1);
        harness.castCreature(player1, 0);
        resolveStack();

        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("A cast that failed for want of mana leaves nothing to the next cast of the card")
    void failedCastIsRolledBack() {
        harness.setHand(player1, List.of(new SlayingFire()));
        harness.addMana(player1, ManaColor.RED, 2);
        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, player2.getId());
        resolveStack();

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("No mana was spent on a spell cascade casts without paying its mana cost")
    void freeCast() {
        Card bolt = new LightningBolt();
        bolt.addSpellEffect(new GainLifeEffect(new ColorsSpentToCast()));
        harness.addToBattlefield(player1, new MaelstromNexus());
        harness.setLibrary(player1, List.of(bolt));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveStack();

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The colors of mana a player who assists pays were spent to cast the spell too")
    void assistingPlayersColors() {
        harness.addToBattlefieldAndReturn(player1, new WildgrowthArchaic())
                .setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        castAssistedKicker(false);

        assertThat(findPermanent(player1, "All-Star Kicker").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Mana from the Treasures of a player who assists was spent to cast the spell too")
    void assistingPlayersTreasures() {
        harness.addToBattlefield(player1, new KalainReclusivePainter());
        castAssistedKicker(true);

        assertThat(findPermanent(player1, "All-Star Kicker").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    /** All-Star Kicker, cast with red mana and kicked by {@code player2}'s white, blue and black mana. */
    private void castAssistedKicker(boolean treasures) {
        ManaSourceTrait[] traits = treasures ? new ManaSourceTrait[]{ManaSourceTrait.TREASURE} : new ManaSourceTrait[0];
        harness.setHand(player1, List.of(new AllStarKicker()));
        harness.addMana(player1, ManaColor.RED, 2);
        for (ManaColor color : List.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK)) {
            addMana(player2, color, 1, traits);
        }
        harness.castKickedCreature(player1, 0);
        harness.handleListChoice(player1, "Bob");
        harness.handleListChoice(player2, "Pay {3}");
        resolveStack();
    }

    /**
     * Casts Grizzly Bears for {G}{W} that gain a life for each color of mana spent to cast them, as they enter or when
     * their ability is activated.
     */
    private Card castBearsThatCountTheirColors(boolean activated) {
        Card bears = new GrizzlyBears();
        GainLifeEffect gain = new GainLifeEffect(new ColorsSpentToCast());
        if (activated) {
            bears.addActivatedAbility(new ActivatedAbility(false, null, List.of(gain), "0: Gain life."));
        } else {
            bears.addTrigger(Triggers.enters(ObjectRelation.THIS), gain);
        }
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreature(player1, 0);
        return bears;
    }
}
