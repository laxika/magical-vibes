import { describe, expect, it } from 'vitest';

import { distinctGrantedAbilityTexts, formatEnumName, formatKeywords } from './format-utils';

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
