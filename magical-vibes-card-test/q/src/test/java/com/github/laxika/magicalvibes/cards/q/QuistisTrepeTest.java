package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.a.AbzanCharm;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InscriptionOfRuin;
import com.github.laxika.magicalvibes.cards.f.Fireball;
import com.github.laxika.magicalvibes.cards.f.FireMagic;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({QuistisTrepe.class, Shock.class, GrizzlyBears.class, Fireball.class, FireMagic.class,
        HillGiant.class, AbzanCharm.class, InscriptionOfRuin.class})
class QuistisTrepeTest extends BaseCardTest {

    @Test
    @DisplayName("ETB targets instant or sorcery cards from either graveyard")
    void etbTargetsEitherGraveyard() {
        Shock ownShock = new Shock();
        Shock opposingShock = new Shock();
        GrizzlyBears opposingBears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownShock));
        harness.setGraveyard(player2, List.of(opposingShock, opposingBears));
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(ownShock.getId(), opposingShock.getId());
    }

    @Test
    @DisplayName("Casts the chosen spell with any mana and exiles it after resolution")
    void castsWithAnyManaAndExilesAfterResolution() {
        Shock shock = new Shock();
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.setLife(player2, 20);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(shock.getId()));
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getId().equals(shock.getId()));
    }

    @Test
    @DisplayName("Declining the cast leaves the spell in its owner's graveyard")
    void decliningLeavesTheSpellInItsOwnersGraveyard() {
        Shock shock = new Shock();
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(shock);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(shock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A spell that can't be paid for stays in its owner's graveyard")
    void unpayableSpellRemainsInItsOwnersGraveyard() {
        Shock shock = new Shock();
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(shock);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Casting a spell with X from a graveyard asks for X")
    void paidGraveyardCastAllowsChoosingX() {
        Fireball fireball = new Fireball();
        harness.setGraveyard(player1, List.of(fireball));
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(fireball.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("A tiered spell asks for its mode before it is cast")
    void tieredSpellRequiresChoosingAModeBeforeItIsCast() {
        FireMagic fireMagic = new FireMagic();
        harness.setGraveyard(player1, List.of(fireMagic));
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 9);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(fireMagic.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(fireMagic.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("The chosen tier's cost is added to the graveyard cast")
    void chosenTierAddsItsCostToTheGraveyardCast() {
        FireMagic fireMagic = new FireMagic();
        harness.setGraveyard(player1, List.of(fireMagic));
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 9);

        castFromGraveyardWithMode(fireMagic, "Firaga");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Hill Giant");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(fireMagic.getId()));
    }

    @Test
    @DisplayName("A tier that can't be paid for leaves the spell in the graveyard")
    void unaffordableTierLeavesTheSpellInTheGraveyard() {
        FireMagic fireMagic = new FireMagic();
        harness.setGraveyard(player1, List.of(fireMagic));
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 8);

        castFromGraveyardWithMode(fireMagic, "Firaga");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(fireMagic.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(5);
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("The only tier its mana can pay beside the mana cost is cast for the mana cost alone, unasked")
    void cheapestTierCastsForTheManaCostAlone() {
        FireMagic fireMagic = new FireMagic();
        harness.setGraveyard(player1, List.of(fireMagic));
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(fireMagic.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        // One blue mana is left: Fire's {0} tier is the only one it can pay, so no tier is asked (CR 702.183a).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        harness.passBothPriorities();

        Permanent giant = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Hill Giant")).findFirst().orElseThrow();
        assertThat(giant.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("A targeted mode chosen for the graveyard cast takes its target")
    void targetedModeChosenFromTheGraveyardTakesItsTarget() {
        AbzanCharm charm = new AbzanCharm();
        harness.setGraveyard(player1, List.of(charm));
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        castFromGraveyardWithMode(charm, "Exile target creature");
        harness.handlePermanentChosen(player1, giant.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Hill Giant");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getId().equals(giant.getCard().getId()));
    }

    @Test
    @DisplayName("A mode without a legal target isn't offered for the graveyard cast")
    void modeWithoutALegalTargetIsNotOffered() {
        AbzanCharm charm = new AbzanCharm();
        harness.setGraveyard(player1, List.of(charm));
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(charm.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // No creature has power 3 or greater, so the exile mode can't be chosen (CR 700.2a).
        PendingInteraction.ColorChoice modeChoice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(modeChoice.options())
                .containsExactly("You draw two cards and you lose 2 life",
                        "Distribute two +1/+1 counters among one or two target creatures");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(charm.getId()));
    }

    @Test
    @DisplayName("A later targeted mode is judged by its own target filter, not the first mode's")
    void laterTargetedModeTakesItsTarget() {
        AbzanCharm charm = new AbzanCharm();
        harness.setGraveyard(player1, List.of(charm));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        castFromGraveyardWithMode(charm, "Distribute two +1/+1 counters");
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(charm.getId()));
    }

    @Test
    @DisplayName("A \"one or two target creatures\" mode cast from the graveyard may take two targets")
    void oneOrTwoTargetModeTakesTwoTargets() {
        AbzanCharm charm = new AbzanCharm();
        harness.setGraveyard(player1, List.of(charm));
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        castFromGraveyardWithMode(charm, "Distribute two +1/+1 counters");
        PendingInteraction.MultiPermanentChoice targets =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(targets.maxCount()).isEqualTo(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), giant.getId()));
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(charm.getId()));
    }

    @Test
    @DisplayName("A \"one or two target creatures\" mode cast from the graveyard needs at least one target")
    void oneOrTwoTargetModeNeedsATarget() {
        AbzanCharm charm = new AbzanCharm();
        harness.setGraveyard(player1, List.of(charm));
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        castFromGraveyardWithMode(charm, "Distribute two +1/+1 counters");

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("A modal spell cast from the graveyard may be kicked with mana of any type, then choose two modes")
    void kickedModalSpellFromTheGraveyardChoosesTwoModes() {
        InscriptionOfRuin inscription = new InscriptionOfRuin();
        harness.setGraveyard(player2, List.of(inscription));
        harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new QuistisTrepe()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 7);
        harness.handleMultipleCardsChosen(player1, List.of(inscription.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(harness.promptText(player1)).contains("kicker");
        harness.handleListChoice(player1, "Pay the kicker cost ({2}{B}{B})");
        harness.handleListChoice(player1, "Target opponent discards two cards");
        harness.handleListChoice(player1, "Destroy target creature with mana value 3 or less");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack.getLast().isKicked()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    private void castFromGraveyardWithMode(Card spell, String modeLabel) {
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.ColorChoice modeChoice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, modeChoice.options().stream()
                .filter(option -> option.startsWith(modeLabel)).findFirst().orElseThrow());
    }
}
