package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RankingTest {
    private data class Pic(val region: String, val size: Int, val name: String = "")

    @Test fun theFirstCriterionDecidesAndTheNextOnesBreakItsTies() {
        val pics = listOf(Pic("eu", 1), Pic("us", 5), Pic("us", 9), Pic("eu", 7))
        val ranking = Ranking<Pic>(Ranking.positionIn(listOf("us", "eu")) { it.region }, { -it.size })
        assertEquals(listOf(Pic("us", 9), Pic("us", 5), Pic("eu", 7), Pic("eu", 1)), ranking.order(pics))
    }

    @Test fun itemsThatTieOnEveryCriterionKeepTheirOrder() {
        val pics = listOf(Pic("us", 1, "a"), Pic("us", 1, "b"), Pic("us", 1, "c"))
        assertEquals(listOf("a", "b", "c"), Ranking<Pic>({ it.size }).order(pics).map { it.name })
    }

    @Test fun theBestOfSeveralEqualOnesIsTheFirst() {
        val pics = listOf(Pic("jp", 1, "a"), Pic("us", 1, "b"), Pic("us", 1, "c"))
        assertEquals("b", Ranking<Pic>(Ranking.positionIn(listOf("us")) { it.region }).best(pics)!!.name)
    }

    @Test fun aKeyOutsideTheOrderComesAfterEveryKeyInIt() {
        val place = Ranking.positionIn<Pic, String>(listOf("us", "eu")) { it.region }
        assertEquals(listOf(0, 1, 2), listOf(Pic("us", 0), Pic("eu", 0), Pic("kr", 0)).map(place))
        assertEquals(place(Pic("kr", 0)), place(Pic("au", 0)))
    }

    @Test fun nothingToRankHasNoBest() {
        assertNull(Ranking<Pic>({ it.size }).best(emptyList()))
        assertEquals(emptyList<Pic>(), Ranking<Pic>({ it.size }).order(emptyList()))
    }

    @Test fun withoutCriteriaTheOrderIsKept() {
        val pics = listOf(Pic("b", 2), Pic("a", 1))
        assertEquals(pics, Ranking<Pic>().order(pics))
    }
}
