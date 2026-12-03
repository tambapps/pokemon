package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.Nature
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * A Dondozo commanded by a Tatsugiri is hit alone by a spread move in Champions: no spread reduction. Not in the source
 * calculator, so compared with the calc in singles rather than with oracle values
 */
class CommanderTest {

  private val garchomp = testPokemon("Garchomp", ability = "Rough Skin", nature = Nature.ADAMANT, hp = 20, attack = 32, speed = 14)
  private val dondozo = testPokemon("Dondozo", ability = "Unaware", nature = Nature.IMPISH, hp = 32, defense = 32)
  private val commanded = dondozo.copy(isCommanded = true)

  private fun calc(attacker: BattlePokemon, defender: BattlePokemon, move: String, field: Battlefield = Battlefield()) =
    DamageCalculator.calculateMove(attacker, defender, MoveUse(testMove(move)), field)

  private val MoveDamageResult.rolls get() = hits.map { it.rolls }

  @Test
  fun aSpreadMoveHitsACommandedDondozoAlone() {
    val result = calc(garchomp, commanded, "Rock Slide")
    assertFalse(result.facts.isSpread)
    assertEquals(calc(garchomp, dondozo, "Rock Slide", Battlefield(format = BattleFormat.SINGLES)).rolls, result.rolls)
    // the reduction otherwise
    assertTrue(calc(garchomp, dondozo, "Rock Slide").facts.isSpread)
    assertNotEquals(calc(garchomp, dondozo, "Rock Slide").rolls, result.rolls)
  }

  @Test
  fun screensStayTheDoublesOnes() {
    val reflect = Battlefield(defenderSide = SideConditions(hasReflect = true))
    val singlesReflect = Battlefield(format = BattleFormat.SINGLES, defenderSide = SideConditions(hasReflect = true))
    assertNotEquals(calc(garchomp, dondozo, "Rock Slide", singlesReflect).rolls, calc(garchomp, commanded, "Rock Slide", reflect).rolls)
  }

  @Test
  fun aCommandedDondozosOwnSpreadMoveIsStillReduced() {
    val target = testPokemon("Incineroar", ability = "Intimidate", hp = 32, defense = 20)
    assertTrue(calc(commanded, target, "Earthquake").facts.isSpread)
  }
}
