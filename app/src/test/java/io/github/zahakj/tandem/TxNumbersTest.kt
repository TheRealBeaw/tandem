package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Test

class TxNumbersTest {
    @Test fun arabicGetsWesternDigitsAndWholePercentages() {
        // Arabic-Indic digits from the formatter become Western ones.
        assertEquals("المروحة \u206648%\u2069", Tx.rtlNumbers("المروحة ٤٨%"))
        // A percentage is kept whole (never "%48"), once.
        assertEquals("\u206687%\u2069 · \u20661%\u2069", Tx.rtlNumbers("87% · 1%"))
        assertEquals("\u206612.5 %\u2069", Tx.rtlNumbers("12.5 %"))
        // No percent: only the digits change.
        assertEquals("36 ي 0 س", Tx.rtlNumbers("٣٦ ي ٠ س"))
        // A file size as Android's Formatter writes it for Arabic (Tx.size), Arabic-Indic digits and the decimal sign.
        assertEquals("106 غيغابايت", Tx.rtlNumbers("١٠٦ غيغابايت"))
        assertEquals("12.5 غيغابايت", Tx.rtlNumbers("١٢٫٥ غيغابايت"))
        // An argument Tx.s isolated (a value, or "…" while there is none yet) keeps its sign: "…%", never "%…".
        assertEquals("كلفة \u2066…%\u2069، \u20661.2%\u2069", Tx.rtlNumbers("كلفة \u2068…\u2069%، \u20681.2\u2069%"))
        // A name isolated beside a percentage is left as it is.
        assertEquals("\u2068Zelda\u2069 \u206650%\u2069", Tx.rtlNumbers("\u2068Zelda\u2069 50%"))
    }

    @Test fun onlyTextWithLatinOrNoLettersIsIsolated() {
        // A Latin title, a path, a number: a first-strong isolate.
        assertEquals("\u2068Nintendo 3DS\u2069", Tx.isolate("Nintendo 3DS"))
        assertEquals("\u2068/ROMs/snes\u2069", Tx.isolate("/ROMs/snes"))
        assertEquals("\u20681.2\u2069", Tx.isolate("1.2"))
        assertEquals("\u2068لعبة Zelda\u2069", Tx.isolate("لعبة Zelda"))
        // An Arabic count or size stays as it is ("لعبة129" otherwise).
        assertEquals("129 لعبة", Tx.isolate("129 لعبة"))
        assertEquals("16 غيغابايت", Tx.isolate("16 غيغابايت"))
    }
}
