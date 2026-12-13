package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Stomp;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DispersalShield.class, Blaze.class, GiantSpider.class, GrizzlyBears.class,
        Ornithopter.class, SerraAngel.class, BonecrusherGiant.class, Stomp.class})
class DispersalShieldTest extends BaseCardTest {

    @Test
    @DisplayName("Counters a spell whose mana value equals the greatest mana value among your permanents")
    void countersSpellAtGreatestControlledPermanentManaValue() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        GrizzlyBears spell = new GrizzlyBears();
        harness.castFromHand(player1, spell, "{1}{G}");

        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Dispersal Shield");
    }

    @Test
    @DisplayName("May target a spell above the greatest mana value but does not counter it")
    void doesNotCounterSpellAboveGreatestControlledPermanentManaValue() {
        harness.addToBattlefield(player2, new GiantSpider());

        SerraAngel spell = new SerraAngel();
        harness.castFromHand(player1, spell, "{3}{W}{W}");

        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Serra Angel");
        harness.assertInGraveyard(player2, "Dispersal Shield");
    }

    @Test
    @DisplayName("Checks the greatest controlled permanent mana value when it resolves")
    void checksGreatestControlledPermanentManaValueOnResolution() {
        GrizzlyBears spell = new GrizzlyBears();
        harness.castFromHand(player1, spell, "{1}{G}");

        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.passPriority(player1);
        harness.castInstant(player2, 0, spell.getId());
        harness.addToBattlefield(player2, new GiantSpider());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(harness.getGameData().stack).isEmpty();
    }

    @Test
    @DisplayName("Counters a zero-mana spell when you control no permanents")
    void countersZeroManaSpellWithoutControlledPermanents() {
        Ornithopter spell = new Ornithopter();
        harness.castFromHand(player1, spell, "{0}");

        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertInGraveyard(player2, "Dispersal Shield");
    }

    @Test
    @DisplayName("Includes the announced X value in the target spell's mana value")
    void includesAnnouncedXValueInTargetSpellManaValue() {
        harness.addToBattlefield(player2, new GiantSpider());

        Blaze spell = new Blaze();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 3, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());

        harness.assertInGraveyard(player1, "Blaze");
        harness.assertInGraveyard(player2, "Dispersal Shield");
    }

    @Test
    @DisplayName("Does not use opponents' permanents to determine the threshold")
    void ignoresOpponentsPermanents() {
        harness.addToBattlefield(player1, new SerraAngel());
        harness.addToBattlefield(player2, new Ornithopter());

        GrizzlyBears spell = new GrizzlyBears();
        harness.castFromHand(player1, spell, "{1}{G}");
        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Dispersal Shield");
    }

    @Test
    @DisplayName("Does not counter an X spell whose announced mana value exceeds the threshold")
    void doesNotCounterXSpellAboveThreshold() {
        harness.addToBattlefield(player2, new GiantSpider());
        Blaze spell = new Blaze();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 4, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        harness.assertInGraveyard(player1, "Blaze");
        harness.assertInGraveyard(player2, "Dispersal Shield");
    }

    @Test
    @DisplayName("Uses the Adventure spell's mana value rather than its permanent face's mana value")
    void countersAdventureUsingAdventureManaValue() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        BonecrusherGiant spell = new BonecrusherGiant();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setHand(player2, List.of(new DispersalShield()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAdventure(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0,
                gd.stack.stream().filter(StackEntry::isCastWithAdventure).findFirst().orElseThrow()
                        .getTargetableId());

        harness.assertInGraveyard(player1, "Bonecrusher Giant");
        harness.assertInGraveyard(player2, "Dispersal Shield");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }
}
