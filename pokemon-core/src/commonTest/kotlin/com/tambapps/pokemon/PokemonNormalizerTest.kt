package com.tambapps.pokemon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PokemonNormalizerTest {

  @Test
  fun testNormalize() {
    // Test lowercase conversion
    assertEquals("pikachu", PokemonNormalizer.normalize("Pikachu"))
    assertEquals("pikachu", PokemonNormalizer.normalize("PIKACHU"))
    assertEquals("pikachu", PokemonNormalizer.normalize("pikachu"))

    // Test space replacement with dashes
    assertEquals("tapu-koko", PokemonNormalizer.normalize("Tapu Koko"))
    assertEquals("tapu-lele", PokemonNormalizer.normalize("TAPU LELE"))
    assertEquals("mr-mime", PokemonNormalizer.normalize("Mr Mime"))

    // Test combined transformations
    assertEquals("ho-oh", PokemonNormalizer.normalize("Ho Oh"))
    assertEquals("porygon-z", PokemonNormalizer.normalize("Porygon Z"))

    // Test edge cases
    assertEquals("", PokemonNormalizer.normalize(""))
    assertEquals("a", PokemonNormalizer.normalize("A"))
    assertEquals("-", PokemonNormalizer.normalize(" "))
  }

  @Test
  fun testNormalizeToBase_floetteEternalIsItsOwnPokemon() {
    assertEquals("floette", PokemonNormalizer.normalizeToBase("Floette"))
    assertEquals("floette-eternal", PokemonNormalizer.normalizeToBase("Floette-Eternal"))
    assertEquals("floette-eternal", PokemonNormalizer.normalizeToBase("Floette-Mega"))
    assertFalse(PokemonNormalizer.baseMatches("Floette", "Floette-Eternal"))
    assertFalse(PokemonNormalizer.baseMatches("Floette", "Floette-Mega"))
    assertTrue(PokemonNormalizer.baseMatches("Floette-Eternal", "Floette-Mega"))
  }

  @Test
  fun testNormalizeToBase_greninjaBondIsGreninja() {
    assertEquals("greninja", PokemonNormalizer.normalizeToBase("Greninja-Bond"))
    assertTrue(PokemonNormalizer.baseMatches("Greninja-Bond", "Greninja-Mega"))
  }

  @Test
  fun testNormalizeToBase_vivillonPatterns() {
    assertEquals("vivillon", PokemonNormalizer.normalizeToBase("Vivillon"))
    assertEquals("vivillon", PokemonNormalizer.normalizeToBase("Vivillon-Polar"))
    assertEquals("vivillon", PokemonNormalizer.normalizeToBase("Vivillon-Fancy"))
    assertEquals("vivillon", PokemonNormalizer.normalizeToBase("Vivillon-Pokeball"))
    assertEquals("vivillon", PokemonNormalizer.normalizeToBase("Vivillon-High-Plains"))
    assertEquals("vivillon", PokemonNormalizer.normalizeToBase("Vivillon Icy Snow"))
    assertTrue(PokemonNormalizer.baseMatches("Vivillon-Polar", "Vivillon-Garden"))
    assertTrue(PokemonNormalizer.baseMatches("Vivillon", "Vivillon-Marine"))
  }

  @Test
  fun testNormalizeToBase_PrefixMatching() {
    // Test Urshifu forms - should all return "urshifu"
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("Urshifu"))
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("Urshifu-Rapid-Strike"))
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("Urshifu-Single-Strike"))
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("URSHIFU-GMAX"))

    // Test Ogerpon forms - should all return "ogerpon"
    assertEquals("ogerpon", PokemonNormalizer.normalizeToBase("Ogerpon"))
    assertEquals("ogerpon", PokemonNormalizer.normalizeToBase("Ogerpon-Hearthflame"))
    assertEquals("ogerpon", PokemonNormalizer.normalizeToBase("Ogerpon-Wellspring"))
    assertEquals("ogerpon", PokemonNormalizer.normalizeToBase("Ogerpon-Cornerstone"))

    // Test Ursaluna forms - should all return "ursaluna"
    assertEquals("ursaluna", PokemonNormalizer.normalizeToBase("Ursaluna"))
    assertEquals("ursaluna", PokemonNormalizer.normalizeToBase("Ursaluna-Bloodmoon"))

    // Test Rotom forms - should all return "rotom"
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom"))
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Heat"))
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Wash"))
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Frost"))
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Fan"))
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Mow"))

    // forms changed during the battle
    assertEquals("palafin", PokemonNormalizer.normalizeToBase("Palafin"))
    assertEquals("palafin", PokemonNormalizer.normalizeToBase("Palafin-Hero"))
    assertEquals("mimikyu", PokemonNormalizer.normalizeToBase("Mimikyu-Busted"))
    assertEquals("eiscue", PokemonNormalizer.normalizeToBase("Eiscue-Noice"))
    assertEquals("groudon", PokemonNormalizer.normalizeToBase("Groudon-Primal"))
    assertEquals("kyogre", PokemonNormalizer.normalizeToBase("Kyogre-Primal"))
    assertEquals("zygarde", PokemonNormalizer.normalizeToBase("Zygarde-Complete"))
    assertEquals("zygarde", PokemonNormalizer.normalizeToBase("Zygarde-10%"))

    // forms hidden at team preview
    assertEquals("dudunsparce", PokemonNormalizer.normalizeToBase("Dudunsparce-Three-Segment"))
    assertEquals("gourgeist", PokemonNormalizer.normalizeToBase("Gourgeist-Super"))
    assertEquals("pumpkaboo", PokemonNormalizer.normalizeToBase("Pumpkaboo-Small"))

    // Test Legendary forms
    assertEquals("terapagos", PokemonNormalizer.normalizeToBase("Terapagos-Stellar"))
    assertEquals("zamazenta", PokemonNormalizer.normalizeToBase("Zamazenta-Crowned"))
    assertEquals("zacian", PokemonNormalizer.normalizeToBase("Zacian-Crowned"))
    assertEquals("necrozma", PokemonNormalizer.normalizeToBase("Necrozma-Dusk-Mane"))
    assertEquals("calyrex", PokemonNormalizer.normalizeToBase("Calyrex-Ice-Rider"))
    assertEquals("kyurem", PokemonNormalizer.normalizeToBase("Kyurem-Black"))
  }

  @Test
  fun testNormalizeToBase_SuffixMatching() {
    // Test Galar forms
    assertEquals("ponyta", PokemonNormalizer.normalizeToBase("Ponyta-Galar"))
    assertEquals("rapidash", PokemonNormalizer.normalizeToBase("Rapidash-Galar"))
    assertEquals("weezing", PokemonNormalizer.normalizeToBase("Weezing-Galar"))

    // Test Alola forms
    assertEquals("raichu", PokemonNormalizer.normalizeToBase("Raichu-Alola"))
    assertEquals("sandshrew", PokemonNormalizer.normalizeToBase("Sandshrew-Alola"))
    assertEquals("vulpix", PokemonNormalizer.normalizeToBase("Vulpix-Alola"))

    // Test Paldea forms (special case - stops at first "-paldea")
    assertEquals("tauros", PokemonNormalizer.normalizeToBase("Tauros-Paldea-Combat"))
    assertEquals("tauros", PokemonNormalizer.normalizeToBase("Tauros-Paldea-Blaze"))
    assertEquals("tauros", PokemonNormalizer.normalizeToBase("Tauros-Paldea-Aqua"))

    // Test Hisui forms
    assertEquals("typhlosion", PokemonNormalizer.normalizeToBase("Typhlosion Hisui"))
    // Test Incarnate forms
    assertEquals("tornadus", PokemonNormalizer.normalizeToBase("Tornadus-Incarnate"))
    assertEquals("thundurus", PokemonNormalizer.normalizeToBase("Thundurus-Incarnate"))
    assertEquals("landorus", PokemonNormalizer.normalizeToBase("Landorus-Incarnate"))

    // Test Mega forms (only "-mega" suffix is stripped; "-mega-x/y" variants are left as-is)
    assertEquals("venusaur", PokemonNormalizer.normalizeToBase("Venusaur-Mega"))
    assertEquals("gengar", PokemonNormalizer.normalizeToBase("Gengar-Mega"))
    assertEquals("lucario", PokemonNormalizer.normalizeToBase("Lucario-Mega"))
    assertEquals("charizard", PokemonNormalizer.normalizeToBase("Charizard-Mega-X"))
    assertEquals("charizard", PokemonNormalizer.normalizeToBase("Charizard-Mega-Y"))
    assertEquals("mewtwo", PokemonNormalizer.normalizeToBase("Mewtwo-Mega-X"))
    assertEquals("mewtwo", PokemonNormalizer.normalizeToBase("Mewtwo-Mega-Y"))
    assertEquals("raichu", PokemonNormalizer.normalizeToBase("Raichu-Mega-X"))
    assertEquals("raichu", PokemonNormalizer.normalizeToBase("Raichu-Mega-Y"))

    // other forms
    assertEquals("tatsugiri", PokemonNormalizer.normalizeToBase("Tatsugiri-Droopy"))
    assertEquals("indeedee", PokemonNormalizer.normalizeToBase("Indeedee-F"))
  }

  @Test
  fun testNormalizeToBase_NoMatching() {
    // Test regular Pokemon that shouldn't be transformed
    assertEquals("pikachu", PokemonNormalizer.normalizeToBase("Pikachu"))
    assertEquals("charizard", PokemonNormalizer.normalizeToBase("Charizard"))
    assertEquals("blastoise", PokemonNormalizer.normalizeToBase("Blastoise"))
    assertEquals("venusaur", PokemonNormalizer.normalizeToBase("Venusaur"))

    // Test Pokemon with forms that don't match our patterns
    assertEquals("deoxys-attack", PokemonNormalizer.normalizeToBase("Deoxys-Attack"))
    assertEquals("shaymin-sky", PokemonNormalizer.normalizeToBase("Shaymin-Sky"))
    assertEquals("giratina-origin", PokemonNormalizer.normalizeToBase("Giratina-Origin"))
  }

  @Test
  fun testNormalizeToBase_EdgeCases() {
    // Test empty string
    assertEquals("", PokemonNormalizer.normalizeToBase(""))

    // Test single character
    assertEquals("a", PokemonNormalizer.normalizeToBase("a"))

    // Test strings that start with prefix but are actually different
    assertEquals("rotate", PokemonNormalizer.normalizeToBase("Rotate"))

    // Test case sensitivity
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("URSHIFU-RAPID-STRIKE"))
    assertEquals("pikachu", PokemonNormalizer.normalizeToBase("PIKACHU-GALAR")) // No such form exists
  }

  @Test
  fun testNormalizeToBase_CombinedTransformations() {
    // Test that normalization (spaces to dashes, lowercase) works with base conversion
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("Urshifu Rapid Strike"))
    assertEquals("tapu-koko", PokemonNormalizer.normalizeToBase("Tapu Koko"))
    assertEquals("ponyta", PokemonNormalizer.normalizeToBase("Ponyta Galar")) // "Ponyta Galar" → "ponyta-galar" → "ponyta"
  }

  @Test
  fun testNormalizeToBase_LongestPrefixMatch() {
    // Test that the trie returns the longest matching prefix
    // If we had both "ur" and "urshifu" in the trie, it should return "urshifu"
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("Urshifu-Something-Else"))
    assertEquals("ursaluna", PokemonNormalizer.normalizeToBase("Ursaluna-Something-Else"))

    // Test that shorter prefixes don't interfere
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Heat"))
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Something-New"))
  }

  @Test
  fun testNormalizeToBase_PriorityOrder() {
    // Test that prefix matching takes priority over suffix matching
    // A Pokemon like "Urshifu-Galar" should match prefix "urshifu", not suffix "-galar"
    assertEquals("urshifu", PokemonNormalizer.normalizeToBase("Urshifu-Galar"))
    assertEquals("rotom", PokemonNormalizer.normalizeToBase("Rotom-Alola"))

    // But if no prefix matches, suffix should work
    assertEquals("pikachu", PokemonNormalizer.normalizeToBase("Pikachu-Galar"))
  }

  @Test
  fun testBaseMatches() {
    assertTrue(PokemonNormalizer.baseMatches("pikachu", "pikachu"))
    assertTrue(PokemonNormalizer.baseMatches("indeedee-f", "indeedee"))
    assertTrue(PokemonNormalizer.baseMatches("indeedee", "indeedee-f"))
    assertTrue(PokemonNormalizer.baseMatches("tatsugiri-droopy", "tatsugiri"))
  }

  @Test
  fun testCosmeticMatches_cosmeticFormsAreThePokemon() {
    assertTrue(PokemonNormalizer.cosmeticMatches("Alcremie-Ruby-Cream", "alcremie"))
    assertTrue(PokemonNormalizer.cosmeticMatches("vivillon-polar", "Vivillon"))
    assertTrue(PokemonNormalizer.cosmeticMatches("squawkabilly-white", "squawkabilly"))
    assertTrue(PokemonNormalizer.cosmeticMatches("sinistcha-masterpiece", "sinistcha"))
    assertTrue(PokemonNormalizer.cosmeticMatches("maushold-four", "maushold"))
    assertTrue(PokemonNormalizer.cosmeticMatches("Polteageist-Antique", "polteageist"))
  }

  // baseMatches merges these, a filter must not
  @Test
  fun testCosmeticMatches_differentPokemonOfASpecies() {
    assertFalse(PokemonNormalizer.cosmeticMatches("rotom-wash", "rotom-heat"))
    assertFalse(PokemonNormalizer.cosmeticMatches("rotom-wash", "rotom"))
    assertFalse(PokemonNormalizer.cosmeticMatches("indeedee-f", "indeedee"))
    assertFalse(PokemonNormalizer.cosmeticMatches("basculegion-f", "basculegion"))
    assertFalse(PokemonNormalizer.cosmeticMatches("tauros-paldea-aqua", "tauros-paldea-blaze"))
    assertFalse(PokemonNormalizer.cosmeticMatches("tauros-paldea-aqua", "tauros"))
    assertFalse(PokemonNormalizer.cosmeticMatches("gourgeist-large", "gourgeist"))
    assertFalse(PokemonNormalizer.cosmeticMatches("floette-eternal", "floette"))
  }

  @Test
  fun testCosmeticMatches_megaIsNotACosmeticForm() {
    assertFalse(PokemonNormalizer.cosmeticMatches("pyroar-mega", "pyroar"))
    assertEquals("magearna-mega", PokemonNormalizer.normalizeIgnoringCosmetics("magearna-mega"))
    assertEquals("magearna", PokemonNormalizer.normalizeIgnoringCosmetics("magearna-original"))
  }

  @Test
  fun testTeamPreviewMatches_hiddenForms() {
    // Showdown's "Gourgeist-*", with or without the "-*", is any size
    assertTrue(PokemonNormalizer.teamPreviewMatches("Gourgeist-*", "gourgeist-large"))
    assertTrue(PokemonNormalizer.teamPreviewMatches("gourgeist", "gourgeist-super"))
    assertTrue(PokemonNormalizer.teamPreviewMatches("gourgeist", "gourgeist"))
    assertTrue(PokemonNormalizer.teamPreviewMatches("urshifu", "urshifu-rapid-strike"))
    // a shown form is the form
    assertFalse(PokemonNormalizer.teamPreviewMatches("rotom-wash", "rotom-heat"))
    assertFalse(PokemonNormalizer.teamPreviewMatches("rotom", "rotom-wash"))
    assertTrue(PokemonNormalizer.teamPreviewMatches("vivillon-polar", "vivillon"))
    // the name must be the one whose form is hidden
    assertFalse(PokemonNormalizer.teamPreviewMatches("gourgeist-large", "gourgeist-small"))
  }
}