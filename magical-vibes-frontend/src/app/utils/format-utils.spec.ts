import { describe, expect, it } from 'vitest';

import { distinctGrantedAbilityTexts, formatEnumName, formatKeywords, formatTypeLine } from './format-utils';

describe('formatEnumName', () => {
  it('formats an ordinary value in title case', () => {
    expect(formatEnumName('TIME_LORD')).toBe('Time Lord');
  });

  it('keeps the apostrophe or hyphen of a subtype', () => {
    expect(['CTAN', 'URZAS', 'ASSEMBLY_WORKER'].map(formatEnumName)).toEqual(["C'tan", "Urza's", 'Assembly-Worker']);
  });

  it('gives the creature type Locus the name of the land type', () => {
    expect(formatEnumName('LOCUS_CREATURE')).toBe('Locus');
  });
});

describe('formatTypeLine', () => {
  it('names every card type, not only the main one', () => {
    expect(formatTypeLine({ type: 'ARTIFACT', additionalTypes: ['CREATURE'], subtypes: ['PHYREXIAN', 'DRAGON'] }))
        .toBe('Artifact Creature — Phyrexian Dragon');
  });

  it('puts the types in printed order, whichever is the main one', () => {
    expect(formatTypeLine({ type: 'CREATURE', additionalTypes: ['ARTIFACT', 'ENCHANTMENT'], supertypes: ['LEGENDARY'] }))
        .toBe('Legendary Enchantment Artifact Creature');
    expect(formatTypeLine({ type: 'LAND', additionalTypes: ['CREATURE'] })).toBe('Land Creature');
    expect(formatTypeLine({ type: 'INSTANT', additionalTypes: ['KINDRED'], subtypes: ['GOBLIN'] }))
        .toBe('Kindred Instant — Goblin');
  });

  it('names a type once when an effect grants the card what it already is', () => {
    expect(formatTypeLine({ type: 'ARTIFACT', additionalTypes: ['ARTIFACT', 'CREATURE'] })).toBe('Artifact Creature');
  });

  it("keeps the halves of a split card apart, the first half's type first", () => {
    expect(formatTypeLine({ type: 'SORCERY', additionalTypes: ['INSTANT'] })).toBe('Sorcery // Instant');
  });

  it('leaves out what the card lacks', () => {
    expect(formatTypeLine({ type: 'INSTANT' })).toBe('Instant');
  });
});

describe('formatKeywords', () => {
  it('formats every separator in a multi-word keyword', () => {
    expect(formatKeywords(['HEXPROOF_FROM_BLACK'])).toBe('Hexproof from black');
  });
});

describe('distinctGrantedAbilityTexts', () => {
  it('shows one card-text line when multiple sources grant the same ability', () => {
    expect(distinctGrantedAbilityTexts([
      { text: 'Protection from red' },
      { text: 'Protection from red' },
      { text: "Can't be blocked" },
    ])).toEqual(['Protection from red', "Can't be blocked"]);
  });
});
