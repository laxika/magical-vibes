package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.h.HaakonStromgaldScourge;
import com.github.laxika.magicalvibes.cards.y.YargleGluttonOfUrborg;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;
import com.github.laxika.magicalvibes.model.CounterType;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GeodeGolem.class, YargleGluttonOfUrborg.class, HaakonStromgaldScourge.class})
class GeodeGolemTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage offers the controller's commander for free")
    void castsCommanderFromCommandZoneWithoutPayingMana() {
        addAttackingGeodeGolem();
        Card commander = putCommanderInCommandZone();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(commander.getId())
                && entry.getSourceZone() == Zone.COMMAND);
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
        assertThat(gd.commanderTaxByCardId).containsEntry(commander.getId(), 2);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Yargle, Glutton of Urborg");
    }

    @Test
    @DisplayName("Declining leaves the commander in the command zone")
    void decliningLeavesCommanderInCommandZone() {
        addAttackingGeodeGolem();
        Card commander = putCommanderInCommandZone();

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerCommandZones.get(player1.getId())).extracting(Card::getId)
                .containsExactly(commander.getId());
    }

    @Test
    @DisplayName("Does not offer a card when the controller has no commander")
    void doesNotOfferWithoutCommander() {
        addAttackingGeodeGolem();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Commander tax must be paid even when the mana cost is waived")
    void paysCommanderTax() {
        addAttackingGeodeGolem();
        Card commander = putCommanderInCommandZone();
        gd.commanderTaxByCardId.put(commander.getId(), 2);

        resolveCombatAndTrigger();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(commander.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.commanderTaxByCardId).containsEntry(commander.getId(), 4);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Yargle, Glutton of Urborg");
    }

    @Test
    @DisplayName("An unpaid commander tax prevents casting")
    void cannotCastWithoutCommanderTaxMana() {
        addAttackingGeodeGolem();
        Card commander = putCommanderInCommandZone();
        gd.commanderTaxByCardId.put(commander.getId(), 2);

        resolveCombatAndTrigger();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(commander.getId()));
        assertThat(gd.playerCommandZones.get(player1.getId())).extracting(Card::getId)
                .containsExactly(commander.getId());
        assertThat(gd.commanderTaxByCardId).containsEntry(commander.getId(), 2);
    }

    @Test
    @CardUsed({GeodeGolem.class, YargleGluttonOfUrborg.class, HaakonStromgaldScourge.class})
    @DisplayName("Casting restrictions still apply to the commander")
    void cannotCastHaakonFromCommandZone() {
        addAttackingGeodeGolem();
        Card commander = new HaakonStromgaldScourge();
        gd.makeCommander(player1.getId(), commander);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(commander)));

        resolveCombatAndTrigger();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(commander.getId()));
        assertThat(gd.playerCommandZones.get(player1.getId())).extracting(Card::getId)
                .containsExactly(commander.getId());
    }

    @Test
    @DisplayName("A commander arriving before trigger resolution can be cast")
    void commanderMayEnterCommandZoneAfterCombatDamage() {
        addAttackingGeodeGolem();
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, this::resolveCombat);
        // The "may" is chosen as the trigger resolves (CR 603.5), so only the trigger exists yet.
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Geode Golem"));
        Card commander = putCommanderInCommandZone();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(commander.getId()));
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Yargle, Glutton of Urborg");
    }

    private Permanent addAttackingGeodeGolem() {
        Permanent geode = addCreatureReady(player1, new GeodeGolem());
        geode.setAttacking(true);
        return geode;
    }

    private Card putCommanderInCommandZone() {
        Card commander = new YargleGluttonOfUrborg();
        gd.makeCommander(player1.getId(), commander);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(commander)));
        return commander;
    }

    private void resolveCombatAndTrigger() {
        resolveCombat();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("An opponent's Teferi, Time Raveler stops the cast, and the commander stays in the command zone")
    void opponentsTeferiStopsTheCast() {
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        addAttackingGeodeGolem();
        Card commander = putCommanderInCommandZone();

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(commander.getId()));
        assertThat(gd.playerCommandZones.get(player1.getId())).extracting(Card::getId)
                .containsExactly(commander.getId());
        assertThat(gd.commanderTaxByCardId).containsEntry(commander.getId(), 0);
    }

    @Test
    @CardUsed({GeodeGolem.class, YargleGluttonOfUrborg.class, HaakonStromgaldScourge.class})
    @DisplayName("A commander that isn't the first card in the command zone can be cast")
    void castsACommanderBesideAnother() {
        addAttackingGeodeGolem();
        Card other = new HaakonStromgaldScourge();
        Card commander = new YargleGluttonOfUrborg();
        gd.playerCommanders.put(player1.getId(), List.of(other, commander));
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(other, commander)));
        resolveCombatAndTrigger();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(commander.getId()));
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(other);
    }
}
