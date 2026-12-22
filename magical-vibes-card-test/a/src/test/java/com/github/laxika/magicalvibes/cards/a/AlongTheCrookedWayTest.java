package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.Disentomb;
import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.g.GoblinAssailant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.o.OrcishArtillery;
import com.github.laxika.magicalvibes.cards.t.TormodsCrypt;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlongTheCrookedWay.class, Disentomb.class, FirdochCore.class, GoblinAssailant.class, GrizzlyBears.class,
        LightningBolt.class, MaskwoodNexus.class, Opalescence.class, OrcishArtillery.class, TormodsCrypt.class})
class AlongTheCrookedWayTest extends BaseCardTest {

    @Test
    @DisplayName("Enters and returns a target creature card from your graveyard to your hand")
    void returnsTargetCreatureCardToHand() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AlongTheCrookedWay()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(creature.getId());

        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        resolveAllTriggers();

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("ETB targets only creature cards in your graveyard")
    void targetsOnlyOwnCreatureCards() {
        Card noncreature = new LightningBolt();
        Card opponentCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(noncreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AlongTheCrookedWay()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertInGraveyard(player1, "Lightning Bolt");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Leaving your graveyard amasses Goblins 1")
    void amassesGoblinsWhenCreatureCardLeavesGraveyard() {
        addAlongTheCrookedWay();
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new Disentomb()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0, creature.getId());
        resolveAllTriggers();

        Permanent army = findPermanent(player1, "Goblin Army");
        assertThat(army.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(army.getCard().getSubtypes()).containsExactly(CardSubtype.GOBLIN, CardSubtype.ARMY);
        assertThat(gqs.getEffectivePower(gd, army)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, army)).isEqualTo(1);
    }

    @Test
    @DisplayName("Amass adds a Goblin subtype to an existing Army")
    void amassesOnExistingArmy() {
        addAlongTheCrookedWay();
        Permanent army = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.subtype(gd, army, CardSubtype.ARMY);
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new Disentomb()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0, creature.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin Army")).isEmpty();
        assertThat(army.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(PermanentGrants.subtypesOf(gd, army)).contains(CardSubtype.GOBLIN);
    }

    @Test
    @DisplayName("The activation grants menace only to your Goblins and Orcs until end of turn")
    void activationGrantsMenaceToGoblinsAndOrcs() {
        addAlongTheCrookedWay();
        Permanent goblin = addCreatureReady(player1, new GoblinAssailant());
        Permanent orc = addCreatureReady(player1, new OrcishArtillery());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingGoblin = addCreatureReady(player2, new GoblinAssailant());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, goblin, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, orc, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bear, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingGoblin, Keyword.MENACE)).isFalse();

        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, goblin, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, orc, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("Its own ETB return triggers amass")
    void ownEtbReturnTriggersAmass() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AlongTheCrookedWay()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        resolveAllTriggers();

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(findPermanents(player1, "Goblin Army")).hasSize(1);
        assertThat(findPermanent(player1, "Goblin Army")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("With multiple Armies, only the chosen Army gets the counter and Goblin subtype")
    void choosesOneOfMultipleArmies() {
        addAlongTheCrookedWay();
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.subtype(gd, first, CardSubtype.ARMY);
        PermanentGrants.subtype(gd, second, CardSubtype.ARMY);
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new Disentomb()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0, creature.getId());
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, second.getId());
        resolveAllTriggers();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(PermanentGrants.subtypesOf(gd, first)).doesNotContain(CardSubtype.GOBLIN);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(PermanentGrants.subtypesOf(gd, second)).contains(CardSubtype.GOBLIN);
        assertThat(findPermanents(player1, "Goblin Army")).isEmpty();
    }

    @Test
    @DisplayName("Goblins entering after the activation resolves do not gain menace")
    void activationDoesNotAffectLaterGoblins() {
        addAlongTheCrookedWay();
        Permanent existing = addCreatureReady(player1, new GoblinAssailant());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        Permanent later = harness.addToBattlefieldAndReturn(player1, new GoblinAssailant());

        assertThat(gqs.hasKeyword(gd, existing, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, later, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("A creature leaving an opponent's graveyard does not trigger amass")
    void opponentGraveyardDoesNotTriggerAmass() {
        addAlongTheCrookedWay();
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(creature));
        harness.setHand(player2, List.of(new Disentomb()));
        harness.forceActivePlayer(player2);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castSorcery(player2, 0, creature.getId());
        resolveAllTriggers();

        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(findPermanents(player1, "Goblin Army")).isEmpty();
        assertThat(findPermanents(player2, "Goblin Army")).isEmpty();
    }

    @Test
    @DisplayName("Each creature card leaving at once amasses separately on the same Army, and noncreature cards don't")
    void simultaneousDeparturesAmassOncePerCreatureCard() {
        addAlongTheCrookedWay();
        harness.addToBattlefield(player1, new TormodsCrypt());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new LightningBolt(), new GoblinAssailant()));

        harness.activateAbility(player1, 1, null, player1.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin Army")).hasSize(1);
        assertThat(findPermanent(player1, "Goblin Army")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The activation grants menace to a noncreature Goblin, which keeps it when it becomes a creature")
    void activationGrantsMenaceToNoncreatureGoblin() {
        addAlongTheCrookedWay();
        Permanent core = addCreatureReady(player1, new FirdochCore());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, core)).isTrue();
        assertThat(gqs.hasKeyword(gd, core, Keyword.MENACE)).isTrue();
    }

    @Test
    @DisplayName("The activation grants menace to the enchantment itself while it is a Goblin creature")
    void activationGrantsMenaceToItselfWhileGoblin() {
        Permanent way = addCreatureReady(player1, new AlongTheCrookedWay());
        harness.addToBattlefield(player1, new Opalescence());
        harness.addToBattlefield(player1, new MaskwoodNexus());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(gqs.isCreature(gd, way)).isTrue();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, way, Keyword.MENACE)).isTrue();
    }

    private void addAlongTheCrookedWay() {
        harness.addToBattlefield(player1, new AlongTheCrookedWay());
    }
}
