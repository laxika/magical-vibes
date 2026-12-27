package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GideonBlackblade;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.model.effect.CantBeChosenEffect;
import com.github.laxika.magicalvibes.cards.d.DemonBolt;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.r.RighteousValkyrie;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AscentOfTheWorthy.class, GrizzlyBears.class, Shock.class,
        AxgardCavalry.class, DemonBolt.class, RighteousValkyrie.class})
class AscentOfTheWorthyTest extends BaseCardTest {

    @Test
    @DisplayName("Chapter I redirects damage from your other creatures to the chosen creature")
    void chapterIRedirectsDamageToChosenCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.castFromHand(player1, new AscentOfTheWorthy(), "{1}{W}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent chosen = findPermanents(player1, "Grizzly Bears").getFirst();
        Permanent damagedCreature = findPermanents(player1, "Grizzly Bears").get(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(chosen.getId(), damagedCreature.getId());
        harness.handlePermanentChosen(player1, chosen.getId());

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, damagedCreature.getId());

        assertThat(damagedCreature.getMarkedDamage()).isZero();
        assertThat(chosen.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.shields(RedirectDamageEffect.class)).hasSize(1);
    }

    @Test
    @CardUsed(Pyroclasm.class)
    @DisplayName("A creature that can't be chosen is not offered, so the other creature is chosen unasked (CR 608.2d)")
    void creatureThatCantBeChosenIsNotOffered() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent unchoosable = findPermanents(player1, "Grizzly Bears").getFirst();
        Permanent chosen = findPermanents(player1, "Grizzly Bears").get(1);
        TestCards.mutableCard(unchoosable).addStaticEffect(new CantBeChosenEffect());
        harness.castFromHand(player1, new AscentOfTheWorthy(), "{1}{W}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.setHand(player2, List.of(new Pyroclasm()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castSorcery(player2, 0, 0);
        harness.passBothPriorities();

        assertThat(unchoosable.getMarkedDamage()).isZero();
        assertThat(findPermanents(player1, "Grizzly Bears")).containsExactly(unchoosable);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(chosen.getCard());
    }

    @Test
    @DisplayName("Chapter III returns a creature with a flying counter and Angel Warrior subtypes")
    void chapterIIIReturnsCreatureAsAngelWarrior() {
        harness.addToBattlefield(player1, new AscentOfTheWorthy());
        Permanent saga = findPermanent(player1, "Ascent of the Worthy");
        saga.setCounterCount(CounterType.LORE, 2);
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(gd.playerGraveyards.get(player1.getId()).getFirst().getId());

        harness.handleMultipleCardsChosen(player1, List.of(choice.validCardIds().getFirst()));
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Grizzly Bears");
        assertThat(returned.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isTrue();
        assertThat(PermanentGrants.subtypesOf(gd, returned))
                .contains(CardSubtype.ANGEL, CardSubtype.WARRIOR);
    }

    @Test
    @DisplayName("Damage redirection expires when the controller's next turn begins")
    void redirectionExpiresAtControllersNextTurn() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new AscentOfTheWorthy());
        Permanent saga = findPermanent(player1, "Ascent of the Worthy");
        saga.setCounterCount(CounterType.LORE, 0);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        Permanent chosen = findPermanents(player1, "Grizzly Bears").getFirst();
        harness.handlePermanentChosen(player1, chosen.getId());

        assertThat(gd.shields(RedirectDamageEffect.class)).hasSize(1);
        saga.setCounterCount(CounterType.LORE, 2);
        harness.setHand(player1, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player2, TurnStep.UPKEEP);
        assertThat(gd.shields(RedirectDamageEffect.class)).hasSize(1);
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.UPKEEP);
        assertThat(gd.shields(RedirectDamageEffect.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Chapters I and II choose a creature only on resolution, after responses")
    void creatureIsChosenAfterResponses(int initialLore) {
        harness.addToBattlefield(player1, new AxgardCavalry());
        harness.addToBattlefield(player1, new AxgardCavalry());
        harness.addToBattlefield(player1, new AscentOfTheWorthy());
        findPermanent(player1, "Ascent of the Worthy").setCounterCount(CounterType.LORE, initialLore);
        Permanent removed = findPermanents(player1, "Axgard Cavalry").getFirst();
        Permanent remaining = findPermanents(player1, "Axgard Cavalry").get(1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.setHand(player2, List.of(new DemonBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player2, 0, removed.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(removed);

        harness.passBothPriorities();
        // The only creature left is chosen unasked.
        assertThat(gd.interaction.isAwaitingInput()).isFalse();

        harness.addToBattlefield(player1, new AxgardCavalry());
        Permanent newcomer = findPermanents(player1, "Axgard Cavalry").get(1);
        harness.setHand(player2, List.of(new DemonBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player2, 0, newcomer.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(newcomer).doesNotContain(remaining);
        assertThat(newcomer.getMarkedDamage()).isZero();

        harness.setHand(player2, List.of(new DemonBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player2, 0, newcomer.getId());
        harness.assertNotOnBattlefield(player1, "Axgard Cavalry");
    }

    @Test
    @DisplayName("Chapter III returns a non-Angel as an Angel for entry triggers")
    void returnedCreatureTriggersAngelEntryAbility() {
        harness.addToBattlefield(player1, new RighteousValkyrie());
        harness.addToBattlefield(player1, new AscentOfTheWorthy());
        findPermanent(player1, "Ascent of the Worthy").setCounterCount(CounterType.LORE, 2);
        harness.setGraveyard(player1, List.of(new AxgardCavalry()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(choice.validCardIds().getFirst()));
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Axgard Cavalry");
        assertThat(returned.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isTrue();
        harness.passBothPriorities();
        harness.assertLife(player1, 22);
        harness.assertNotOnBattlefield(player1, "Ascent of the Worthy");
        harness.assertInGraveyard(player1, "Ascent of the Worthy");
    }

    @Test
    @DisplayName("Combat damage to a blocking creature is dealt to the chosen creature instead")
    void combatDamageIsRedirected() {
        Permanent chosen = addCreatureReady(player1, new AxgardCavalry());
        Permanent blocker = addCreatureReady(player1, new AxgardCavalry());
        castAscentChoosing(player1, chosen);
        Permanent attacker = addCreatureReady(player2, new AxgardCavalry());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        int blockerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(blocker);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(blockerIndex, 0)));
        resolveCombat(player2);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(blocker).doesNotContain(chosen);
        assertThat(blocker.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(attacker);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Combat damage to each of two blocking creatures is dealt to the chosen creature instead")
    void combatDamageToSeveralCreaturesIsRedirected() {
        Permanent chosen = addCreatureReady(player1, new RighteousValkyrie());
        Permanent firstBlocker = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondBlocker = addCreatureReady(player1, new GrizzlyBears());
        castAscentChoosing(player1, chosen);
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player2, List.of(0, 1));
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        gs.declareBlockers(gd, player1, List.of(
                new BlockerAssignment(battlefield.indexOf(firstBlocker), 0),
                new BlockerAssignment(battlefield.indexOf(secondBlocker), 1)));
        resolveCombat(player2);

        assertThat(battlefield).contains(firstBlocker, secondBlocker).doesNotContain(chosen);
        assertThat(firstBlocker.getMarkedDamage()).isZero();
        assertThat(secondBlocker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Damage to you or to an opponent's creature is not redirected")
    void otherDamageIsNotRedirected() {
        Permanent chosen = addCreatureReady(player1, new AxgardCavalry());
        addCreatureReady(player1, new AxgardCavalry());
        castAscentChoosing(player1, chosen);
        Permanent opposing = addCreatureReady(player2, new AxgardCavalry());

        harness.setHand(player2, List.of(new Shock(), new Shock()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.castAndResolveInstant(player2, 0, opposing.getId());

        harness.assertLife(player1, 18);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposing);
        assertThat(chosen.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed(ActOfTreason.class)
    @DisplayName("Damage is still redirected to the chosen creature after an opponent gains control of it")
    void redirectsToChosenCreatureAnOpponentControls() {
        Permanent chosen = addCreatureReady(player1, new AxgardCavalry());
        Permanent other = addCreatureReady(player1, new AxgardCavalry());
        castAscentChoosing(player1, chosen);
        stealWithActOfTreason(chosen);

        castDemonBolt(other);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(other);
        assertThat(other.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(chosen);
    }

    @Test
    @CardUsed(ActOfTreason.class)
    @DisplayName("Damage redirected to a creature an opponent controls is redirected again by that opponent's own Ascent")
    void opponentsAscentRedirectsAlreadyRedirectedDamage() {
        Permanent chosen = addCreatureReady(player1, new AxgardCavalry());
        Permanent other = addCreatureReady(player1, new AxgardCavalry());
        castAscentChoosing(player1, chosen);
        stealWithActOfTreason(chosen);
        Permanent opponentsChosen = addCreatureReady(player2, new AxgardCavalry());
        castAscentChoosing(player2, opponentsChosen);

        castDemonBolt(other);

        assertThat(other.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(other);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(chosen).doesNotContain(opponentsChosen);
    }

    @Test
    @DisplayName("With two Ascents, damage to one chosen creature can be kept on that creature")
    void damageToOneOfTwoChosenCreaturesCanStayThere() {
        Permanent first = addCreatureReady(player1, new AxgardCavalry());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        castAscentChoosing(player1, first);
        castAscentChoosing(player1, second);

        castDemonBolt(first);

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).as("the choice between the two redirections").isNotNull();
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> !option.contains("Grizzly Bears")).findFirst().orElseThrow());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(second).doesNotContain(first);
        assertThat(second.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed(GideonBlackblade.class)
    @DisplayName("Damage is still redirected to the chosen creature while it is a planeswalker that isn't a creature")
    void redirectsToAPlaneswalkerThatIsNoLongerACreature() {
        Permanent gideon = harness.addToBattlefieldAndReturn(player1, new GideonBlackblade());
        gideon.setCounterCount(CounterType.LOYALTY, 4);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.castFromHand(player1, new AscentOfTheWorthy(), "{1}{W}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, gideon.getId());

        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, findPermanent(player1, "Grizzly Bears").getId());

        assertThat(findPermanent(player1, "Grizzly Bears").getMarkedDamage()).isZero();
        assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    /** Casts Ascent of the Worthy on {@code player}'s turn and resolves its first chapter, choosing {@code chosen}. */
    private void castAscentChoosing(Player player, Permanent chosen) {
        startMainPhase(player);
        harness.castFromHand(player, new AscentOfTheWorthy(), "{1}{W}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player, chosen.getId());
    }

    private void stealWithActOfTreason(Permanent creature) {
        startMainPhase(player2);
        harness.setHand(player2, List.of(new ActOfTreason()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castSorcery(player2, 0, creature.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
    }

    private void castDemonBolt(Permanent target) {
        harness.setHand(player2, List.of(new DemonBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player2, 0, target.getId());
    }

    private void startMainPhase(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
