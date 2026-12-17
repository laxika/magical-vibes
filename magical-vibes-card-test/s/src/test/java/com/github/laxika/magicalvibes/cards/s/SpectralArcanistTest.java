package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.a.Abrade;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LanternSpirit;
import com.github.laxika.magicalvibes.cards.v.Vitalize;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;
import com.github.laxika.magicalvibes.cards.t.ThornOfAmethyst;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SpectralArcanist.class, Vitalize.class, LanternSpirit.class, GrizzlyBears.class,
        Divination.class})
class SpectralArcanistTest extends BaseCardTest {

    @Test
    @DisplayName("Casts a qualifying instant or sorcery for free and exiles it")
    void castsSpellWithinSpiritCountAndExilesIt() {
        var spirit = harness.addToBattlefieldAndReturn(player1, new LanternSpirit());
        spirit.tap();
        Vitalize vitalize = new Vitalize();
        harness.setGraveyard(player1, List.of(vitalize, new GrizzlyBears()));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class))
                .isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(spirit.isTapped()).isFalse();
        harness.assertNotInGraveyard(player1, "Vitalize");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.findExiledCard(vitalize.getId())).isNotNull();
    }

    @Test
    @DisplayName("Does not cast a spell above the number of Spirits controlled")
    void doesNotCastSpellAboveSpiritCount() {
        Divination divination = new Divination();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(divination));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Divination");
    }

    @Test
    @CardUsed({RuleOfLaw.class})
    @DisplayName("Under Rule of Law the graveyard spell can't be cast after Spectral Arcanist itself, and stays there")
    void ruleOfLawStopsTheFreeCast() {
        var spirit = harness.addToBattlefieldAndReturn(player1, new LanternSpirit());
        spirit.tap();
        harness.addToBattlefield(player2, new RuleOfLaw());
        harness.setGraveyard(player1, List.of(new Vitalize()));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(spirit.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Vitalize");
    }

    @Test
    @CardUsed({ThornOfAmethyst.class})
    @DisplayName("The free cast still pays Thorn of Amethyst's cost increase")
    void freeCastPaysCostIncrease() {
        var spirit = harness.addToBattlefieldAndReturn(player1, new LanternSpirit());
        spirit.tap();
        harness.addToBattlefield(player2, new ThornOfAmethyst());
        Vitalize vitalize = new Vitalize();
        harness.setGraveyard(player1, List.of(vitalize));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == vitalize);
    }

    @Test
    @CardUsed({ThornOfAmethyst.class})
    @DisplayName("A free cast whose cost increase can't be paid leaves the card in the graveyard")
    void unpaidCostIncreaseLeavesCardInGraveyard() {
        var spirit = harness.addToBattlefieldAndReturn(player1, new LanternSpirit());
        spirit.tap();
        harness.addToBattlefield(player2, new ThornOfAmethyst());
        harness.setGraveyard(player1, List.of(new Vitalize()));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(spirit.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Vitalize");
    }

    @Test
    @CardUsed({ThornOfAmethyst.class, Shock.class, Mountain.class})
    @DisplayName("A targeted free cast chooses its target before its payment, cost increase included, is asked")
    void targetIsChosenBeforeTheCostIncrease() {
        var spirit = harness.addToBattlefieldAndReturn(player1, new LanternSpirit());
        spirit.tap();
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.addToBattlefield(player2, new ThornOfAmethyst());
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.assertInGraveyard(player1, "Shock");
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == shock
                && player2.getId().equals(entry.getTargetId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
    }

    @Test
    @CardUsed({ThornOfAmethyst.class, Shock.class, Mountain.class})
    @DisplayName("Not casting at the payment step after the target is chosen leaves the card in the graveyard")
    void declinedAfterTheTargetLeavesCardInGraveyard() {
        var spirit = harness.addToBattlefieldAndReturn(player1, new LanternSpirit());
        spirit.tap();
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new ThornOfAmethyst());
        harness.setGraveyard(player1, List.of(new Shock()));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Shock"));
        harness.assertInGraveyard(player1, "Shock");
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed({Abrade.class})
    @DisplayName("A modal spell cast from a graveyard is cast as its only mode that has a legal target")
    void offersOnlyModesWithALegalTarget() {
        harness.addToBattlefieldAndReturn(player1, new LanternSpirit()).tap();
        harness.addToBattlefieldAndReturn(player1, new LanternSpirit()).tap();
        harness.setGraveyard(player1, List.of(new Abrade()));
        harness.setHand(player1, List.of(new SpectralArcanist()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // Only the mode dealing damage to a creature has a legal target: it is chosen, and its target asked.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
    }
}
