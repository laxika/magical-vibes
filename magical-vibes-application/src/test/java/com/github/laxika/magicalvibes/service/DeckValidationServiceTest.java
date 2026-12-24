package com.github.laxika.magicalvibes.service;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.carddata.*;
import com.github.laxika.magicalvibes.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeckValidationServiceTest {
    private final DeckLegalityRegistry registry = mock(DeckLegalityRegistry.class);
    private final DeckValidationService validator = new DeckValidationService(registry);
    DeckValidationServiceTest() {
        when(registry.status(any(), any())).thenReturn("legal");
        when(registry.snapshot(any())).thenReturn(LegalitySnapshot.empty());
    }
    private Card card(String name, CardType type) {
        Card card = new Card(); card.setName(name); card.setType(type); card.setManaCost("{1}"); return card;
    }
    private Card land() {
        Card land = card("Plains", CardType.LAND); land.setSupertypes(Set.of(CardSupertype.BASIC));
        land.setSubtypes(List.of(CardSubtype.PLAINS)); land.setColorIdentity(List.of(CardColor.WHITE)); return land;
    }
    private Card commander() {
        Card commander = card("Commander", CardType.CREATURE); commander.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        commander.setColorIdentity(List.of(CardColor.WHITE)); return commander;
    }
    @Test void acceptsCommanderAndNinetyNineBasicLands() {
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(99, land()), List.of(), List.of(commander())), DeckFormat.COMMANDER).valid()).isTrue();
    }
    @Test void rejectsWrongIdentityAndDuplicatesAcrossPrintings() {
        Card first = card("Blue Spell", CardType.INSTANT); first.setColorIdentity(List.of(CardColor.BLUE));
        Card reprint = card("Blue Spell", CardType.INSTANT); reprint.setColorIdentity(List.of(CardColor.BLUE));
        List<Card> main = new ArrayList<>(Collections.nCopies(97, land())); main.add(first); main.add(reprint);
        var errors = validator.validate(new DeckDefinition(main, List.of(), List.of(commander())), DeckFormat.COMMANDER).errors();
        assertThat(errors).anyMatch(error -> error.contains("maximum 1")).anyMatch(error -> error.contains("color identity"));
    }
    @Test void restrictedCopiesCountSideboard() {
        Card restricted = card("Restricted", CardType.ARTIFACT);
        when(registry.status(restricted, DeckFormat.VINTAGE)).thenReturn("restricted");
        List<Card> main = new ArrayList<>(Collections.nCopies(59, land())); main.add(restricted);
        assertThat(validator.validate(new DeckDefinition(main, List.of(restricted), List.of()), DeckFormat.VINTAGE).errors())
                .anyMatch(error -> error.contains("maximum 1"));
    }
    @Test void unknownLegalityNeverPassesRestrictedFormat() {
        when(registry.status(any(), eq(DeckFormat.MODERN))).thenReturn("unknown");
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(60, land()), List.of(), List.of()), DeckFormat.MODERN).valid()).isFalse();
    }
    @Test void unlimitedCopyExceptionDoesNotOverrideColorIdentity() {
        Card rats = card("Rats", CardType.CREATURE); rats.setCardText("A deck can have any number of cards named Rats.");
        rats.setColorIdentity(List.of(CardColor.BLACK));
        var errors = validator.validate(new DeckDefinition(Collections.nCopies(99, rats), List.of(), List.of(commander())), DeckFormat.COMMANDER).errors();
        assertThat(errors).noneMatch(error -> error.contains("maximum")).anyMatch(error -> error.contains("color identity"));
    }
    @Test void standardChecksBothDeckAndSideboardSize() {
        var errors = validator.validate(new DeckDefinition(Collections.nCopies(59, land()), Collections.nCopies(16, land()), List.of()), DeckFormat.STANDARD).errors();
        assertThat(errors).anyMatch(error -> error.contains("60")).anyMatch(error -> error.contains("15"));
    }

    @Test void recognizesLegendaryCreaturesDefinedOutsideTheBattlefield() {
        Card grist = card("Grist", CardType.PLANESWALKER);
        grist.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        grist.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.BecomeCreatureOutsideBattlefieldEffect(
                1, 1, List.of(CardSubtype.INSECT)));
        assertThat(validator.eligibleCommander(grist)).isTrue();
    }
    @Test
    @org.junit.jupiter.api.DisplayName("A registered token printing is rejected in every format, in the main deck and the sideboard")
    void rejectsRegisteredTokensInEveryFormat() {
        CardPrintingRegistry.registerTokenClass("RegisteredToken");
        Card token = new RegisteredToken();
        token.setName("Angel");
        token.setType(CardType.CREATURE);
        for (DeckFormat format : DeckFormat.values()) {
            List<Card> main = new ArrayList<>(Collections.nCopies(60, land()));
            assertThat(validator.validate(new DeckDefinition(main, List.of(token), List.of()), format).errors())
                    .anyMatch(error -> error.startsWith("Angel: tokens"));
            main.add(token);
            assertThat(validator.validate(new DeckDefinition(main, List.of(), List.of()), format).errors())
                    .anyMatch(error -> error.startsWith("Angel: tokens"));
        }
    }
    private static class RegisteredToken extends Card { }

    private Card legend(String name, String text, CardColor identity) {
        Card card = commander(); card.setName(name); card.setCardText(text); card.setColorIdentity(List.of(identity));
        return card;
    }
    private Card background(String name) {
        Card card = card(name, CardType.ENCHANTMENT); card.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        card.setSubtypes(List.of(CardSubtype.BACKGROUND)); return card;
    }
    private Card doctor(CardSubtype... subtypes) {
        Card card = legend("Doctor", "Whenever you attack, draw a card.", CardColor.BLUE); card.setSubtypes(List.of(subtypes));
        return card;
    }
    private void assertPair(Card first, Card second, boolean legal) {
        assertThat(validator.canBeCommandersTogether(first, second)).isEqualTo(legal);
        assertThat(validator.canBeCommandersTogether(second, first)).isEqualTo(legal);
    }

    @Test
    @DisplayName("Two commanders with partner lead 98 other cards of either one's color identity")
    void acceptsTwoCommandersWithCombinedIdentity() {
        Card island = card("Island", CardType.LAND); island.setSupertypes(Set.of(CardSupertype.BASIC));
        island.setSubtypes(List.of(CardSubtype.ISLAND)); island.setColorIdentity(List.of(CardColor.BLUE));
        Card swamp = card("Swamp", CardType.LAND); swamp.setSupertypes(Set.of(CardSupertype.BASIC));
        swamp.setSubtypes(List.of(CardSubtype.SWAMP)); swamp.setColorIdentity(List.of(CardColor.BLACK));
        List<Card> commanders = List.of(legend("A", "Flying, Partner", CardColor.WHITE), legend("B", "Partner", CardColor.BLUE));
        List<Card> main = new ArrayList<>(Collections.nCopies(49, land())); main.addAll(Collections.nCopies(49, island));
        assertThat(validator.validate(new DeckDefinition(main, List.of(), commanders), DeckFormat.COMMANDER).errors()).isEmpty();
        main.add(swamp);
        assertThat(validator.validate(new DeckDefinition(main, List.of(), commanders), DeckFormat.COMMANDER).errors())
                .containsExactly("Commander requires 98 main-deck cards plus two commanders.",
                        "Swamp: outside the commander's color identity.");
    }

    @Test
    @DisplayName("No commander, two commanders without a shared partner ability and three commanders are all rejected")
    void rejectsWrongCommanderSets() {
        Card first = legend("A", "Partner", CardColor.WHITE);
        Card second = legend("B", "Vigilance", CardColor.WHITE);
        Card third = legend("C", "Partner", CardColor.WHITE);
        Card fourth = legend("D", "Partner", CardColor.WHITE);
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(99, land()), List.of(), List.of()), DeckFormat.COMMANDER).errors())
                .containsExactly("Select a commander.");
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(98, land()), List.of(), List.of(first, second)), DeckFormat.COMMANDER).errors())
                .containsExactly("A and B can't be your commanders together: no partner ability allows this pair.");
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(97, land()), List.of(), List.of(first, third, fourth)), DeckFormat.COMMANDER).errors())
                .containsExactly("A deck can't have more than two commanders.");
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(60, land()), List.of(), List.of(first, third)), DeckFormat.MODERN).errors())
                .containsExactly("Only Commander decks may designate a commander.");
    }

    @Test
    @DisplayName("Partner needs partner on both legendary cards, and mentioning partner isn't having it")
    void partnerNeedsPartnerOnBoth() {
        Card partner = legend("A", "Partner (You can have two commanders if both have partner.)", CardColor.WHITE);
        assertPair(partner, legend("B", "Flying, Partner\nDraw a card.", CardColor.BLUE), true);
        assertPair(partner, legend("B", "Creatures you control with partner have flying.", CardColor.BLUE), false);
        Card nonlegendary = legend("B", "Partner", CardColor.BLUE); nonlegendary.setSupertypes(Set.of());
        assertPair(partner, nonlegendary, false);
    }

    @Test
    @DisplayName("Partner—[text] needs the same text on both cards")
    void partnerTextNeedsTheSameText() {
        Card father = legend("A", "Partner—Father & son (You can have two commanders if both have this ability.)", CardColor.WHITE);
        assertPair(father, legend("B", "Reach\nPartner—Father & son", CardColor.BLUE), true);
        assertPair(father, legend("B", "Partner—Survivors", CardColor.BLUE), false);
        assertPair(legend("A", "Partner—Friends forever", CardColor.WHITE), legend("B", "Partner—Friends forever", CardColor.BLUE), true);
        assertPair(legend("A", "Partner—Character select", CardColor.WHITE), legend("B", "Partner—Character select", CardColor.BLUE), true);
    }

    @Test
    @DisplayName("Partner with [name] needs each card to name the other")
    void partnerWithNeedsEachToNameTheOther() {
        Card pir = legend("Pir, Imaginative Rascal", "Partner with Toothy, Imaginary Friend (When this creature enters, ...)", CardColor.GREEN);
        assertPair(pir, legend("Toothy, Imaginary Friend", "Partner with Pir, Imaginative Rascal", CardColor.BLUE), true);
        assertPair(pir, legend("Toothy, Imaginary Friend", "Partner with Someone Else", CardColor.BLUE), false);
        assertPair(pir, legend("Someone Else", "Partner with Pir, Imaginative Rascal", CardColor.BLUE), false);
        Card itself = legend("Twins", "Partner with itself", CardColor.RED);
        assertPair(itself, legend("Twins", "Partner with itself", CardColor.RED), true);
        assertPair(itself, legend("Others", "Partner with itself", CardColor.RED), false);
    }

    @Test
    @DisplayName("Different partner abilities can't be combined, but a card with two of them can use either")
    void differentPartnerAbilitiesDoNotCombine() {
        Card partner = legend("A", "Partner", CardColor.WHITE);
        Card partnerWithA = legend("B", "Partner with A", CardColor.BLUE);
        Card partnerText = legend("C", "Partner—Survivors", CardColor.BLUE);
        Card companion = legend("D", "Doctor's companion", CardColor.BLUE);
        Card choosesBackground = legend("E", "Choose a Background", CardColor.BLUE);
        List<Card> variants = List.of(partner, partnerWithA, partnerText, companion, choosesBackground);
        for (Card first : variants) {
            for (Card second : variants) if (first != second) assertPair(first, second, false);
        }
        Card both = legend("F", "Partner\nChoose a Background", CardColor.BLUE);
        assertPair(both, partner, true);
        assertPair(both, background("Sage"), true);
        assertPair(both, choosesBackground, false);
    }

    @Test
    @DisplayName("Choose a Background needs a legendary Background enchantment, which can't be a commander on its own")
    void chooseABackgroundNeedsABackground() {
        Card chooser = legend("A", "Choose a Background (You can have a Background as a second commander.)", CardColor.WHITE);
        assertPair(chooser, background("Sage"), true);
        assertPair(chooser, legend("B", "Choose a Background", CardColor.BLUE), false);
        assertPair(background("Sage"), background("Hermit"), false);
        assertPair(legend("B", "Vigilance", CardColor.BLUE), background("Sage"), false);
        Card nonlegendary = background("Sage"); nonlegendary.setSupertypes(Set.of());
        assertPair(chooser, nonlegendary, false);
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(99, land()), List.of(), List.of(background("Sage"))), DeckFormat.COMMANDER).errors())
                .contains("The selected card cannot be your commander.");
    }

    @Test
    @DisplayName("Doctor's companion needs a legendary Time Lord Doctor with no other creature type")
    void doctorsCompanionNeedsATimeLordDoctor() {
        Card companion = legend("Companion", "Doctor's companion (You can have two commanders if the other is the Doctor.)", CardColor.WHITE);
        assertPair(companion, doctor(CardSubtype.TIME_LORD, CardSubtype.DOCTOR), true);
        assertPair(companion, doctor(CardSubtype.TIME_LORD, CardSubtype.DOCTOR, CardSubtype.ROGUE), false);
        assertPair(companion, doctor(CardSubtype.HUMAN, CardSubtype.DOCTOR), false);
        assertPair(companion, legend("Companion 2", "Doctor's companion", CardColor.WHITE), false);
        Card changeling = doctor(CardSubtype.TIME_LORD, CardSubtype.DOCTOR); changeling.setKeywords(Set.of(Keyword.CHANGELING));
        assertPair(companion, changeling, false);
    }

    private Card noncreature(CardSubtype subtype, Integer power, Integer toughness, String text) {
        Card card = card("Noncreature", CardType.ARTIFACT); card.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        card.setSubtypes(List.of(subtype)); card.setPower(power); card.setToughness(toughness); card.setCardText(text);
        return card;
    }

    @Test
    @DisplayName("A legendary Vehicle, or a legendary Spacecraft with a power/toughness box, can be a commander")
    void acceptsVehiclesAndSpacecraftWithPowerAndToughness() {
        Card vehicle = noncreature(CardSubtype.VEHICLE, 4, 4, "Crew 3");
        assertThat(validator.eligibleCommander(vehicle)).isTrue();
        assertThat(validator.eligibleCommander(noncreature(CardSubtype.SPACECRAFT, 5, 5, "Station"))).isTrue();
        assertThat(validator.eligibleCommander(noncreature(CardSubtype.SPACECRAFT, null, null, "Station"))).isFalse();
        assertThat(validator.eligibleCommander(noncreature(CardSubtype.EQUIPMENT, null, null, "Equip {2}"))).isFalse();
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(99, card("Wastes", "A deck can have any number of cards named Wastes.")),
                List.of(), List.of(vehicle)), DeckFormat.COMMANDER).errors()).isEmpty();
        vehicle.setSupertypes(Set.of());
        assertThat(validator.eligibleCommander(vehicle)).isFalse();
    }
    private Card card(String name, String text) {
        Card card = card(name, CardType.ARTIFACT); card.setCardText(text); return card;
    }

    @Test
    @DisplayName("A Vehicle or Spacecraft with a partner ability can be one of two commanders")
    void vehiclesAndSpacecraftCanBePartners() {
        Card creature = legend("A", "Partner", CardColor.WHITE);
        assertPair(creature, noncreature(CardSubtype.VEHICLE, 4, 4, "Partner"), true);
        assertPair(creature, noncreature(CardSubtype.SPACECRAFT, 5, 5, "Partner"), true);
        assertPair(creature, noncreature(CardSubtype.SPACECRAFT, null, null, "Partner"), false);
        assertPair(creature, noncreature(CardSubtype.VEHICLE, 4, 4, "Crew 3"), false);
        assertPair(noncreature(CardSubtype.VEHICLE, 4, 4, "Choose a Background"), background("Background"), true);
    }

    @Test
    @DisplayName("The color chosen for a commander is part of the deck's color identity, and having chosen none is an error")
    void colorChosenForACommanderCountsForTheIdentity() {
        Card chooser = legend("Chooser", "If Chooser is your commander, choose a color before the game begins. Chooser is the chosen color.\nPartner",
                CardColor.WHITE);
        chooser.setColorIdentity(List.of());
        List<Card> plains = Collections.nCopies(99, land());
        assertThat(validator.validate(new DeckDefinition(plains, List.of(), List.of(chooser)), DeckFormat.COMMANDER).errors())
                .containsExactly("Choose a color for Chooser, your commander.", "Plains: outside the commander's color identity.");
        assertThat(validator.validate(new DeckDefinition(plains, List.of(), List.of(chooser), Map.of(chooser.getId(), CardColor.RED)),
                DeckFormat.COMMANDER).errors()).containsExactly("Plains: outside the commander's color identity.");
        assertThat(validator.validate(new DeckDefinition(plains, List.of(), List.of(chooser), Map.of(chooser.getId(), CardColor.WHITE)),
                DeckFormat.COMMANDER).errors()).isEmpty();

        Card partner = legend("Partner", "Partner", CardColor.BLUE);
        assertThat(validator.validate(new DeckDefinition(Collections.nCopies(98, land()), List.of(), List.of(partner, chooser),
                Map.of(chooser.getId(), CardColor.WHITE)), DeckFormat.COMMANDER).errors()).isEmpty();
    }
}
