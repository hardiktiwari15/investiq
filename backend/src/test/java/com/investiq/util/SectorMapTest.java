package com.investiq.util;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SectorMapTest {
    @Test void usersSectorWins() { assertEquals("My Sector", SectorMap.resolve("My Sector", "RELIANCE")); }
    @Test void fallsBackForKnownSymbol() { assertEquals("Energy", SectorMap.resolve(null, "reliance")); assertEquals("IT", SectorMap.resolve(" ", "TCS.NS")); }
    @Test void unknownSymbolStaysNull() { assertNull(SectorMap.resolve(null, "NOSUCHSTOCK")); }
}
